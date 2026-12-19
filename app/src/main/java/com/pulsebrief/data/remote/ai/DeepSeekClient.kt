package com.pulsebrief.data.remote.ai

import com.pulsebrief.domain.model.AiChatMessage
import com.pulsebrief.domain.model.AppSettings
import com.pulsebrief.domain.model.CandidateArticle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject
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

class DeepSeekClient(private val httpClient: OkHttpClient) {

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private fun endpoint(settings: AppSettings): String {
        val base = settings.deepSeekBaseUrl.trimEnd('/')
        return if (base.endsWith("/chat/completions")) base else "$base/chat/completions"
    }

    suspend fun testConnection(settings: AppSettings): Result<String> = withContext(Dispatchers.IO) {
        if (settings.deepSeekApiKey.isBlank()) {
            return@withContext Result.failure(IllegalStateException("未配置 DeepSeek API Key"))
        }
        runCatching {
            val payload = buildJsonObject {
                put("model", settings.deepSeekModel.ifBlank { "deepseek-chat" })
                put("messages", buildJsonArray {
                    add(buildJsonObject {
                        put("role", "user")
                        put("content", "Reply with OK only.")
                    })
                })
                put("max_tokens", 16)
            }
            val start = System.currentTimeMillis()
            val responseJson = executePost(settings, payload.toString())
            val elapsed = System.currentTimeMillis() - start
            val text = extractText(responseJson).take(40)
            "连接成功 (${elapsed}ms): $text"
        }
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
        val model = settings.deepSeekModel.ifBlank { "deepseek-chat" }
        val payload = buildJsonObject {
            put("model", model)
            put("messages", buildJsonArray {
                add(buildJsonObject {
                    put("role", "system")
                    put("content", "你是一位严谨的中文科技与深度阅读主编，只输出合法 JSON。")
                })
                add(buildJsonObject {
                    put("role", "user")
                    put("content", prompt)
                })
            })
            if (!model.contains("reasoner", ignoreCase = true)) {
                put("response_format", buildJsonObject { put("type", "json_object") })
                put("temperature", 0.4)
            }
        }
        val responseJson = executePost(settings, payload.toString())
        val text = extractText(responseJson)
        val tokens = extractTotalTokens(responseJson)
        val parsed = AiJsonHelper.json.decodeFromString<CurationResponseDto>(
            AiJsonHelper.extractJsonBlock(text)
        )
        AiCurationResult(
            response = parsed,
            providerLabel = "DeepSeek ($model)",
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
        val model = settings.deepSeekModel.ifBlank { "deepseek-chat" }
        val messages = buildJsonArray {
            add(buildJsonObject {
                put("role", "system")
                put(
                    "content",
                    "你是 PulseBrief 的 AI 伴读助手。请基于以下文章内容用清晰、凝练的中文回答用户问题。\n文章标题：$articleTitle\n文章内容：\n${articleContent.take(12000)}"
                )
            })
            history.takeLast(6).forEach { msg ->
                add(buildJsonObject {
                    put("role", if (msg.isUser) "user" else "assistant")
                    put("content", msg.content)
                })
            }
            add(buildJsonObject {
                put("role", "user")
                put("content", userPrompt)
            })
        }
        val payload = buildJsonObject {
            put("model", model)
            put("messages", messages)
        }
        val responseJson = executePost(settings, payload.toString())
        AiTextResult(
            text = extractText(responseJson).ifBlank { "未收到模型回复，请重试。" },
            providerLabel = "DeepSeek",
            tokensUsed = extractTotalTokens(responseJson)
        )
    }

    private fun executePost(settings: AppSettings, jsonBody: String): JsonObject {
        val request = Request.Builder()
            .url(endpoint(settings))
            .header("Authorization", "Bearer ${settings.deepSeekApiKey.trim()}")
            .header("Content-Type", "application/json")
            .post(jsonBody.toRequestBody(jsonMediaType))
            .build()
        httpClient.newCall(request).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                error("DeepSeek API HTTP ${resp.code}: ${raw.take(240)}")
            }
            return AiJsonHelper.json.parseToJsonElement(raw).jsonObject
        }
    }

    private fun extractText(obj: JsonObject): String {
        return obj["choices"]?.jsonArray
            ?.firstOrNull()?.jsonObject
            ?.get("message")?.jsonObject
            ?.get("content")?.jsonPrimitive?.contentOrNull
            ?.trim()
            .orEmpty()
    }

    private fun extractTotalTokens(obj: JsonObject): Long {
        return obj["usage"]?.jsonObject
            ?.get("total_tokens")?.jsonPrimitive?.intOrNull?.toLong()
            ?: 0L
    }
}
