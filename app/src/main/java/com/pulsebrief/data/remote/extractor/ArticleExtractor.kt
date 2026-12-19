package com.pulsebrief.data.remote.extractor

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup

class ArticleExtractor(private val httpClient: OkHttpClient) {

    suspend fun extractReadableText(url: String): String = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(url)
            .header(
                "User-Agent",
                "Mozilla/5.0 (Linux; Android 15; Pixel 9) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/134.0.0.0 Mobile Safari/537.36"
            )
            .build()

        val html = httpClient.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            resp.body?.string().orEmpty()
        }

        val doc = Jsoup.parse(html, url)
        doc.select("script, style, nav, footer, header, aside, iframe, form, noscript, .ad, .advertisement, .share, .comments").remove()

        val root = doc.selectFirst("article")
            ?: doc.selectFirst("main")
            ?: doc.selectFirst("[role=main]")
            ?: doc.selectFirst(".post-content, .article-content, .entry-content, .markdown-body")
            ?: doc.body()

        val blocks = mutableListOf<String>()
        root?.select("h1, h2, h3, p, blockquote, li, pre")?.forEach { el ->
            val text = el.text().trim()
            if (text.length < 12 && el.tagName() == "p") return@forEach
            if (text.isBlank()) return@forEach
            val formatted = when (el.tagName().lowercase()) {
                "h1", "h2" -> "## $text"
                "h3" -> "### $text"
                "blockquote" -> "> $text"
                "li" -> "• $text"
                "pre" -> "```\n$text\n```"
                else -> text
            }
            if (blocks.lastOrNull() != formatted) {
                blocks += formatted
            }
        }

        if (blocks.isEmpty()) {
            doc.body()?.text()?.trim().orEmpty()
        } else {
            blocks.joinToString("\n\n")
        }
    }
}
