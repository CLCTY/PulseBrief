package com.pulsebrief.data.remote.rss

import android.util.Xml
import com.pulsebrief.domain.model.CandidateArticle
import com.pulsebrief.domain.model.RssSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.text.SimpleDateFormat
import java.util.Locale

class RssFetcher(private val httpClient: OkHttpClient) {

    suspend fun fetchSources(
        sources: List<RssSource>,
        maxPerSource: Int = 8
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
            .header("User-Agent", "PulseBrief/1.0 (+Android RSS Reader)")
            .build()

        val body = httpClient.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) return emptyList()
            resp.body?.string().orEmpty()
        }
        if (body.isBlank()) return emptyList()
        return parseFeedXml(body, source, limit)
    }

    private fun parseFeedXml(xml: String, source: RssSource, limit: Int): List<CandidateArticle> {
        val results = mutableListOf<CandidateArticle>()
        val parser = Xml.newPullParser().apply {
            setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            setInput(StringReader(xml))
        }

        var insideEntry = false
        var title = ""
        var link = ""
        var description = ""
        var imageUrl: String? = null
        var pubDate = System.currentTimeMillis()

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT && results.size < limit) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    val tag = parser.name.lowercase(Locale.US)
                    if (tag == "item" || tag == "entry") {
                        insideEntry = true
                        title = ""
                        link = ""
                        description = ""
                        imageUrl = null
                        pubDate = System.currentTimeMillis()
                    } else if (insideEntry) {
                        when (tag) {
                            "title" -> title = readTextSafe(parser)
                            "link" -> {
                                val href = parser.getAttributeValue(null, "href")
                                val rel = parser.getAttributeValue(null, "rel")
                                if (!href.isNullOrBlank() && (rel.isNullOrBlank() || rel == "alternate")) {
                                    link = href.trim()
                                } else {
                                    val text = readTextSafe(parser).trim()
                                    if (text.startsWith("http")) link = text
                                }
                            }
                            "description", "summary", "content", "content:encoded" -> {
                                val raw = readTextSafe(parser)
                                if (raw.length > description.length) {
                                    description = raw
                                }
                            }
                            "enclosure", "media:content", "media:thumbnail" -> {
                                val url = parser.getAttributeValue(null, "url")
                                val type = parser.getAttributeValue(null, "type").orEmpty()
                                if (!url.isNullOrBlank() && (type.isBlank() || type.startsWith("image"))) {
                                    if (imageUrl == null) imageUrl = url
                                }
                            }
                            "pubdate", "published", "updated" -> {
                                pubDate = parseDate(readTextSafe(parser))
                            }
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    val tag = parser.name.lowercase(Locale.US)
                    if ((tag == "item" || tag == "entry") && insideEntry) {
                        insideEntry = false
                        val cleanTitle = Jsoup.parse(title).text().trim()
                        val doc = Jsoup.parse(description)
                        if (imageUrl == null) {
                            imageUrl = doc.selectFirst("img")?.absUrl("src")
                                ?.takeIf { it.startsWith("http") }
                                ?: doc.selectFirst("img")?.attr("src")?.takeIf { it.startsWith("http") }
                        }
                        val snippet = doc.text().trim().take(280)
                        if (cleanTitle.isNotBlank() && link.startsWith("http")) {
                            results += CandidateArticle(
                                tempId = "rss_${source.id}_${results.size}",
                                title = cleanTitle,
                                url = link,
                                sourceName = source.name,
                                category = source.category,
                                snippet = snippet,
                                imageUrl = imageUrl,
                                publishedAt = pubDate
                            )
                        }
                    }
                }
            }
            eventType = runCatching { parser.next() }.getOrDefault(XmlPullParser.END_DOCUMENT)
        }
        return results
    }

    private fun readTextSafe(parser: XmlPullParser): String {
        return runCatching {
            if (parser.next() == XmlPullParser.TEXT) parser.text.orEmpty() else ""
        }.getOrDefault("")
    }

    private fun parseDate(raw: String): Long {
        val trimmed = raw.trim()
        val formats = listOf(
            "EEE, dd MMM yyyy HH:mm:ss Z",
            "EEE, dd MMM yyyy HH:mm:ss zzz",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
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
