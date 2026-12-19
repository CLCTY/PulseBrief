package com.pulsebrief.data.remote.ai

import com.pulsebrief.domain.model.AiChatMessage
import com.pulsebrief.domain.model.AppSettings
import com.pulsebrief.domain.model.CandidateArticle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

class GeminiClient(private val httpClient: OkHttpClient) {

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private fun endpoint(settings: AppSettings): String {
        val base = settings.geminiBaseUrl.trimEnd('/')
        val model = settings.geminiModel.trim().ifBlank { "gemini-2.5-flash" }
        return "$base/v1beta/models/$model:generateContent?key=${settings.geminiApiKey.trim()}"
    }

    suspend fun testConnection(settings: AppSettings): Result<String> = withContext(Dispatchers.IO) {
        if (settings.geminiApiKey.isBlank()) {
            return@withContext Result.failure(IllegalStateException("未配置 Gemini API Key"))
        }
        runCatching {
            val payload = buildJsonObject {
                put("contents", buildJsonArray {
                    add(buildJsonObject {
                        put("parts", buildJsonArray {
                            add(buildJsonObject { put("text", "Reply with OK only.") })
                        })
                    })
                })
            }
            val start = System.currentTimeMillis()
            val responseJson = executePost(endpoint(settings), payload.toString())
            val elapsed = System.currentTimeMillis() - start
            val text = extractText(responseJson).take(40)
            "连接成功 (${elapsed}ms): $text"
        }
    }

    /**
     * Uses Gemini Google Search Grounding (`google_search` tool) to discover live daily news
     * with verifiable URLs from `groundingMetadata.groundingChunks`.
     */
    suspend fun discoverHotNews(
        settings: AppSettings,
        topics: List<String>,
        count: Int = 8
    ): Pair<List<CandidateArticle>, Long> = withContext(Dispatchers.IO) {
        if (settings.geminiApiKey.isBlank() || !settings.geminiSearchGrounding) {
            return@withContext Pair(emptyList(), 0L)
        }
        val prompt = """
请使用 Google 搜索查找今天或最近 24 小时内在以下领域最值得关注的 $count 条真实新闻或深度文章：
领域：${topics.joinToString("、")}
请简要列出每条新闻的中文标题、所属领域和核心摘要。
        """.trimIndent()

        val payload = buildJsonObject {
            put("contents", buildJsonArray {
                add(buildJsonObject {
                    put("parts", buildJsonArray {
                        add(buildJsonObject { put("text", prompt) })
                    })
                })
            })
            put("tools", buildJsonArray {
                add(buildJsonObject {
                    put("google_search", buildJsonObject {})
                })
            })
        }

        val responseJson = executePost(endpoint(settings), payload.toString())
        val tokens = extractTotalTokens(responseJson)
        val summaryText = extractText(responseJson)

        val candidates = mutableListOf<CandidateArticle>()
        val groundingChunks = responseJson["candidates"]?.jsonArray
            ?.firstOrNull()?.jsonObject
            ?.get("groundingMetadata")?.jsonObject
            ?.get("groundingChunks")?.jsonArray
            ?: JsonArray(emptyList())

        groundingChunks.forEachIndexed { idx, chunk ->
            val web = chunk.jsonObject["web"]?.jsonObject ?: return@forEachIndexed
            val uri = web["uri"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val title = web["title"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            if (uri.startsWith("http") && title.isNotBlank()) {
                val host = runCatching { java.net.URI(uri).host?.removePrefix("www.") }.getOrNull() ?: "Google Search"
                candidates += CandidateArticle(
                    tempId = "gem_search_$idx",
                    title = title,
                    url = uri,
                    sourceName = host,
                    category = topics.firstOrNull() ?: "科技前沿",
                    snippet = summaryText.take(200),
                    imageUrl = null,
                    publishedAt = System.currentTimeMillis()
                )
            }
        }
        Pair(candidates.distinctBy { it.url }.take(count), tokens)
    }

    suspend fun curateCandidates(
        settings: AppSettings,
        candidates: List<CandidateArticle>,
        dislikedSources: List<String>
    ): AiCurationResult = withContext(Dispatchers.IO) {
        val prompt = AiJsonHelper.buildCurationPrompt(
            candidates = candidates,
            interests = settings.interestTopics,
            blocked = settings.blockedKeywords,
            dislikedSources = dislikedSources,
            targetCount = settings.dailyArticleCount
        )
        val payload = buildJsonObject {
            put("contents", buildJsonArray {
                add(buildJsonObject {
                    put("parts", buildJsonArray {
                        add(buildJsonObject { put("text", prompt) })
                    })
                })
            })
            put("generationConfig", buildJsonObject {
                put("responseMimeType", "application/json")
                put("temperature", 0.4)
            })
        }
        val responseJson = executePost(endpoint(settings), payload.toString())
        val text = extractText(responseJson)
        val tokens = extractTotalTokens(responseJson)
        val parsed = AiJsonHelper.json.decodeFromString<CurationResponseDto>(
            AiJsonHelper.extractJsonBlock(text)
        )
        AiCurationResult(
            response = parsed,
            providerLabel = "Gemini (${settings.geminiModel})",
            tokensUsed = tokens
        )
    }

    suspend fun askAboutArticle(
        settings: AppSettings,
        articleTitle: String,
        articleContent: String,
        userPrompt: String,
        history: List<AiChatMessage>
    ): AiTextResult = withContext(Dispatchers.IO) {
        val systemInstruction = """
你是 PulseBrief 的 AI 伴读助手。请基于以下文章内容用清晰、凝练的中文回答用户问题：
文章标题：$articleTitle
文章内容：
${articleContent.take(12000)}
        """.trimIndent()

        val contents = buildJsonArray {
            history.takeLast(6).forEach { msg ->
                add(buildJsonObject {
                    put("role", if (msg.isUser) "user" else "model")
                    put("parts", buildJsonArray {
                        add(buildJsonObject { put("text", msg.content) })
                    })
                })
            }
            add(buildJsonObject {
                put("role", "user")
                put("parts", buildJsonArray {
                    add(buildJsonObject { put("text", userPrompt) })
                })
            })
        }

        val payload = buildJsonObject {
            put("systemInstruction", buildJsonObject {
                put("parts", buildJsonArray {
                    add(buildJsonObject { put("text", systemInstruction) })
                })
            })
            put("contents", contents)
        }

        val responseJson = executePost(endpoint(settings), payload.toString())
        AiTextResult(
            text = extractText(responseJson).ifBlank { "未收到模型回复，请重试。" },
            providerLabel = "Gemini",
            tokensUsed = extractTotalTokens(responseJson)
        )
    }

    private fun executePost(url: String, jsonBody: String): JsonObject {
        val request = Request.Builder()
            .url(url)
            .post(jsonBody.toRequestBody(jsonMediaType))
            .build()
        httpClient.newCall(request).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                error("Gemini API HTTP ${resp.code}: ${raw.take(240)}")
            }
            return AiJsonHelper.json.parseToJsonElement(raw).jsonObject
        }
    }

    private fun extractText(obj: JsonObject): String {
        val parts = obj["candidates"]?.jsonArray
            ?.firstOrNull()?.jsonObject
            ?.get("content")?.jsonObject
            ?.get("parts")?.jsonArray
            ?: return ""
        return parts.mapNotNull { it.jsonObject["text"]?.jsonPrimitive?.contentOrNull }
            .joinToString("\n")
            .trim()
    }

    private fun extractTotalTokens(obj: JsonObject): Long {
        return obj["usageMetadata"]?.jsonObject
            ?.get("totalTokenCount")?.jsonPrimitive?.intOrNull?.toLong()
            ?: 0L
    }
}
