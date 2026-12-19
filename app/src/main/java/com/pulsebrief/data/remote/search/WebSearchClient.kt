package com.pulsebrief.data.remote.search

import com.pulsebrief.data.remote.ai.AiJsonHelper
import com.pulsebrief.domain.model.AppSettings
import com.pulsebrief.domain.model.CandidateArticle
import com.pulsebrief.domain.model.WebSearchProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URI

/**
 * Domestic & international web search providers that pair seamlessly with DeepSeek:
 * - Bocha AI Web Search (国内直连推荐)
 * - Zhipu GLM Web Search (国内直连)
 * - Qwen DashScope enable_search (阿里云百炼)
 * - Tavily Search
 */
class WebSearchClient(private val httpClient: OkHttpClient) {

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun searchDailyNews(
        settings: AppSettings,
        topics: List<String>,
        count: Int = 10
    ): List<CandidateArticle> = withContext(Dispatchers.IO) {
        val provider = settings.webSearchProvider
        val key = settings.webSearchApiKey.trim()
        if (provider == WebSearchProvider.NONE || provider == WebSearchProvider.GEMINI || key.isBlank()) {
            return@withContext emptyList()
        }
        val query = "${topics.take(3).joinToString(" ")} 最新新闻 深度文章"
        val endpoint = settings.webSearchEndpoint.trim().ifBlank { provider.defaultEndpoint }

        when (provider) {
            WebSearchProvider.BOCHA -> searchBocha(endpoint, key, query, count)
            WebSearchProvider.ZHIPU -> searchZhipu(endpoint, key, query, count)
            WebSearchProvider.QWEN -> searchQwen(endpoint, key, settings.webSearchModel, topics, count)
            WebSearchProvider.TAVILY -> searchTavily(endpoint, key, query, count)
            else -> emptyList()
        }
    }

    suspend fun testConnection(settings: AppSettings): Result<String> = withContext(Dispatchers.IO) {
        val provider = settings.webSearchProvider
        if (provider == WebSearchProvider.NONE) {
            return@withContext Result.failure(IllegalStateException("当前未启用联网搜索引擎"))
        }
        if (provider == WebSearchProvider.GEMINI) {
            return@withContext Result.success("使用 Gemini API 联网搜索，请通过 Gemini 连通性测试验证")
        }
        if (settings.webSearchApiKey.isBlank()) {
            return@withContext Result.failure(IllegalStateException("未配置 ${provider.title} API Key"))
        }
        runCatching {
            val start = System.currentTimeMillis()
            val results = searchDailyNews(settings, listOf("科技", "AI"), count = 3)
            val elapsed = System.currentTimeMillis() - start
            "检索成功 (${elapsed}ms)，返回 ${results.size} 条结果"
        }
    }

    private fun searchBocha(
        endpoint: String,
        apiKey: String,
        query: String,
        count: Int
    ): List<CandidateArticle> {
        val payload = buildJsonObject {
            put("query", query)
            put("freshness", "oneDay")
            put("summary", true)
            put("count", count.coerceIn(1, 20))
        }
        val obj = postJson(endpoint, apiKey, payload.toString())
        val pages = obj["data"]?.jsonObject
            ?.get("webPages")?.jsonObject
            ?.get("value")?.jsonArray
            ?: JsonArray(emptyList())

        return pages.mapIndexedNotNull { idx, el ->
            val item = el.jsonObject
            val url = item["url"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val title = item["name"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val snippet = item["summary"]?.jsonPrimitive?.contentOrNull
                ?: item["snippet"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val siteName = item["siteName"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                ?: hostOf(url)
            if (url.startsWith("http") && title.isNotBlank()) {
                CandidateArticle(
                    tempId = "bocha_$idx",
                    title = title,
                    url = url,
                    sourceName = siteName,
                    category = "实时热点",
                    snippet = snippet.take(260),
                    imageUrl = null,
                    publishedAt = System.currentTimeMillis()
                )
            } else null
        }
    }

    private fun searchZhipu(
        endpoint: String,
        apiKey: String,
        query: String,
        count: Int
    ): List<CandidateArticle> {
        val payload = buildJsonObject {
            put("search_query", query)
            put("search_engine", "search_std")
            put("count", count.coerceIn(1, 20))
            put("search_recency_filter", "oneDay")
        }
        val obj = postJson(endpoint, apiKey, payload.toString())
        val items = obj["search_result"]?.jsonArray ?: JsonArray(emptyList())
        return items.mapIndexedNotNull { idx, el ->
            val item = el.jsonObject
            val url = item["link"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val title = item["title"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val content = item["content"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val media = item["media"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                ?: hostOf(url)
            if (url.startsWith("http") && title.isNotBlank()) {
                CandidateArticle(
                    tempId = "zhipu_$idx",
                    title = title,
                    url = url,
                    sourceName = media,
                    category = "实时热点",
                    snippet = content.take(260),
                    imageUrl = null,
                    publishedAt = System.currentTimeMillis()
                )
            } else null
        }
    }

    private fun searchQwen(
        endpoint: String,
        apiKey: String,
        model: String,
        topics: List<String>,
        count: Int
    ): List<CandidateArticle> {
        val prompt = """
请联网搜索今天在 ${topics.joinToString("、")} 领域最值得关注的 $count 条真实新闻或文章，仅返回 JSON 数组，每项包含 title、url、source、snippet 字段，不要输出其他文字。
        """.trimIndent()
        val payload = buildJsonObject {
            put("model", model.ifBlank { "qwen-plus" })
            put("enable_search", true)
            put("search_options", buildJsonObject {
                put("enable_source", true)
                put("search_strategy", "turbo")
            })
            put("messages", buildJsonArray {
                add(buildJsonObject {
                    put("role", "user")
                    put("content", prompt)
                })
            })
        }
        val obj = postJson(endpoint, apiKey, payload.toString())
        val content = obj["choices"]?.jsonArray
            ?.firstOrNull()?.jsonObject
            ?.get("message")?.jsonObject
            ?.get("content")?.jsonPrimitive?.contentOrNull.orEmpty()

        val cleaned = AiJsonHelper.extractJsonBlock(content)
        val arr = runCatching {
            val start = cleaned.indexOf('[')
            val end = cleaned.lastIndexOf(']')
            val slice = if (start >= 0 && end > start) cleaned.substring(start, end + 1) else cleaned
            AiJsonHelper.json.parseToJsonElement(slice).jsonArray
        }.getOrDefault(JsonArray(emptyList()))

        return arr.mapIndexedNotNull { idx, el ->
            val item = el.jsonObject
            val url = item["url"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val title = item["title"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val source = item["source"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: hostOf(url)
            val snippet = item["snippet"]?.jsonPrimitive?.contentOrNull.orEmpty()
            if (url.startsWith("http") && title.isNotBlank()) {
                CandidateArticle(
                    tempId = "qwen_$idx",
                    title = title,
                    url = url,
                    sourceName = source,
                    category = "实时热点",
                    snippet = snippet.take(260),
                    imageUrl = null,
                    publishedAt = System.currentTimeMillis()
                )
            } else null
        }
    }

    private fun searchTavily(
        endpoint: String,
        apiKey: String,
        query: String,
        count: Int
    ): List<CandidateArticle> {
        val payload = buildJsonObject {
            put("api_key", apiKey)
            put("query", query)
            put("topic", "news")
            put("days", 2)
            put("max_results", count.coerceIn(1, 15))
        }
        val obj = postJson(endpoint, apiKey, payload.toString())
        val results = obj["results"]?.jsonArray ?: JsonArray(emptyList())
        return results.mapIndexedNotNull { idx, el ->
            val item = el.jsonObject
            val url = item["url"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val title = item["title"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val content = item["content"]?.jsonPrimitive?.contentOrNull.orEmpty()
            if (url.startsWith("http") && title.isNotBlank()) {
                CandidateArticle(
                    tempId = "tavily_$idx",
                    title = title,
                    url = url,
                    sourceName = hostOf(url),
                    category = "实时热点",
                    snippet = content.take(260),
                    imageUrl = null,
                    publishedAt = System.currentTimeMillis()
                )
            } else null
        }
    }

    private fun postJson(url: String, apiKey: String, body: String): JsonObject {
        val req = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $apiKey")
            .header("Content-Type", "application/json")
            .post(body.toRequestBody(jsonMediaType))
            .build()
        httpClient.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) error("Search API HTTP ${resp.code}: ${raw.take(200)}")
            return AiJsonHelper.json.parseToJsonElement(raw).jsonObject
        }
    }

    private fun hostOf(url: String): String =
        runCatching { URI(url).host?.removePrefix("www.") }.getOrNull() ?: "网络检索"
}
