package com.pulsebrief.data.remote.rss

import com.pulsebrief.domain.model.CandidateArticle
import com.pulsebrief.domain.model.RssSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import org.jsoup.parser.Parser
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Resilient RSS 2.0 / Atom / RDF fetcher using Jsoup's forgiving XML parser,
 * cleanly handling unescaped entities and diverse image/content tags.
 */
class RssFetcher(private val httpClient: OkHttpClient) {

    suspend fun fetchSources(
        sources: List<RssSource>,
        maxPerSource: Int = 6
    ): List<CandidateArticle> = coroutineScope {
        sources.filter { it.enabled }.map { source ->
            async(Dispatchers.IO) {
                runCatching { fetchSingleSource(source, maxPerSource) }
                    .getOrDefault(emptyList())
            }
        }.awaitAll().flatten()
    }

    private fun fetchSingleSource(source: RssSource, limit: Int): List<CandidateArticle> {
        val request = Request.Builder()
            .url(source.url)
            .header("User-Agent", "Mozilla/5.0 (compatible; PulseBrief/1.0; +https://github.com/CLCTY/PulseBrief)")
            .build()

        val body = httpClient.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) return emptyList()
            resp.body?.string().orEmpty()
        }
        if (body.isBlank()) return emptyList()
        return parseFeedXml(body, source, limit)
    }

    private fun parseFeedXml(xml: String, source: RssSource, limit: Int): List<CandidateArticle> {
        val doc = Jsoup.parse(xml, source.url, Parser.xmlParser())
        val items = doc.select("item").ifEmpty { doc.select("entry") }
        val results = mutableListOf<CandidateArticle>()

        for (el in items) {
            if (results.size >= limit) break

            val rawTitle = el.selectFirst("title")?.text().orEmpty()
            val cleanTitle = Jsoup.parse(rawTitle).text().trim()

            // Link extraction for both RSS (<link>url</link>) and Atom (<link rel="alternate" href="url"/>)
            val linkEl = el.select("link").firstOrNull { link ->
                val rel = link.attr("rel")
                rel.isBlank() || rel == "alternate"
            } ?: el.selectFirst("link")
            val link = linkEl?.attr("href")?.takeIf { it.startsWith("http") }
                ?: linkEl?.text()?.trim()?.takeIf { it.startsWith("http") }
                ?: el.selectFirst("guid")?.text()?.trim()?.takeIf { it.startsWith("http") }
                ?: ""

            if (cleanTitle.isBlank() || !link.startsWith("http")) continue

            val rawDesc = listOfNotNull(
                el.selectFirst("content|encoded")?.text(),
                el.selectFirst("content")?.text(),
                el.selectFirst("description")?.text(),
                el.selectFirst("summary")?.text()
            ).maxByOrNull { it.length }.orEmpty()

            val descDoc = Jsoup.parse(rawDesc)
            var imageUrl: String? = el.select("enclosure, media|content, media|thumbnail")
                .firstOrNull { media ->
                    val u = media.attr("url")
                    val type = media.attr("type")
                    u.startsWith("http") && (type.isBlank() || type.startsWith("image"))
                }?.attr("url")

            if (imageUrl == null) {
                imageUrl = descDoc.selectFirst("img")?.attr("src")?.takeIf { it.startsWith("http") }
            }

            val snippet = descDoc.text().trim().take(260)
            val rawDate = el.selectFirst("pubDate, published, updated, dc|date")?.text().orEmpty()

            results += CandidateArticle(
                tempId = "rss_${source.id}_${results.size}",
                title = cleanTitle,
                url = link,
                sourceName = source.name,
                category = source.category,
                snippet = snippet,
                imageUrl = imageUrl,
                publishedAt = parseDate(rawDate)
            )
        }
        return results
    }

    private fun parseDate(raw: String): Long {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return System.currentTimeMillis()
        val formats = listOf(
            "EEE, dd MMM yyyy HH:mm:ss Z",
            "EEE, dd MMM yyyy HH:mm:ss zzz",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd HH:mm:ss"
        )
        for (pattern in formats) {
            runCatching {
                SimpleDateFormat(pattern, Locale.US).parse(trimmed)?.time?.let { return it }
            }
        }
        return System.currentTimeMillis()
    }
}
