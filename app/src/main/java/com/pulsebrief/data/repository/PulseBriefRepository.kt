package com.pulsebrief.data.repository

import com.pulsebrief.data.local.db.ArticleEntity
import com.pulsebrief.data.local.db.DailyBriefEntity
import com.pulsebrief.data.local.db.HighlightEntity
import com.pulsebrief.data.local.db.PulseBriefDatabase
import com.pulsebrief.data.local.db.RssSourceEntity
import com.pulsebrief.data.local.prefs.SettingsStore
import com.pulsebrief.data.remote.ai.AiCurationResult
import com.pulsebrief.data.remote.ai.AiJsonHelper
import com.pulsebrief.data.remote.ai.AiTextResult
import com.pulsebrief.data.remote.ai.DeepSeekClient
import com.pulsebrief.data.remote.ai.GeminiClient
import com.pulsebrief.data.remote.extractor.ArticleExtractor
import com.pulsebrief.data.remote.rss.RssFetcher
import com.pulsebrief.data.remote.search.WebSearchClient
import com.pulsebrief.domain.model.AiChatMessage
import com.pulsebrief.domain.model.AiStrategy
import com.pulsebrief.domain.model.AppSettings
import com.pulsebrief.domain.model.Article
import com.pulsebrief.domain.model.BackupPayload
import com.pulsebrief.domain.model.CandidateArticle
import com.pulsebrief.domain.model.DailyBrief
import com.pulsebrief.domain.model.HighlightNote
import com.pulsebrief.domain.model.RssSource
import com.pulsebrief.domain.model.WebSearchProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.security.MessageDigest
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class PulseBriefRepository(
    private val database: PulseBriefDatabase,
    private val settingsStore: SettingsStore,
    private val rssFetcher: RssFetcher,
    private val articleExtractor: ArticleExtractor,
    private val geminiClient: GeminiClient,
    private val deepSeekClient: DeepSeekClient,
    private val webSearchClient: WebSearchClient
) {
    private val briefDao = database.dailyBriefDao()
    private val articleDao = database.articleDao()
    private val rssDao = database.rssSourceDao()
    private val highlightDao = database.highlightDao()

    val settingsFlow: Flow<AppSettings> = settingsStore.settingsFlow

    fun todayDateKey(): String = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)

    suspend fun ensureDefaultRssSources() {
        // Insert any missing verified authoritative sources (existing URLs are ignored by unique index)
        rssDao.insertAll(PulseBriefDatabase.defaultRssSources)
    }

    suspend fun resetToVerifiedRssSources() {
        rssDao.insertAll(PulseBriefDatabase.defaultRssSources)
    }

    fun observeAllBriefs(): Flow<List<DailyBrief>> =
        briefDao.observeAllBriefs().map { list -> list.map { it.toDomain() } }

    fun observeBrief(dateKey: String): Flow<DailyBrief?> =
        briefDao.observeBrief(dateKey).map { it?.toDomain() }

    fun observeArticles(dateKey: String): Flow<List<Article>> =
        articleDao.observeArticlesByDate(dateKey).map { list -> list.map { it.toDomain() } }

    fun observeArticle(articleId: String): Flow<Article?> =
        articleDao.observeArticle(articleId).map { it?.toDomain() }

    fun observeBookmarked(): Flow<List<Article>> =
        articleDao.observeBookmarked().map { list -> list.map { it.toDomain() } }

    fun observeReadHistory(): Flow<List<Article>> =
        articleDao.observeReadHistory().map { list -> list.map { it.toDomain() } }

    fun searchArticles(query: String): Flow<List<Article>> =
        articleDao.searchArticles(query).map { list -> list.map { it.toDomain() } }

    fun observeRssSources(): Flow<List<RssSource>> =
        rssDao.observeAll().map { list -> list.map { it.toDomain() } }

    fun observeAllHighlights(): Flow<List<HighlightNote>> =
        highlightDao.observeAll().map { list -> list.map { it.toDomain() } }

    fun observeHighlightsForArticle(articleId: String): Flow<List<HighlightNote>> =
        highlightDao.observeForArticle(articleId).map { list -> list.map { it.toDomain() } }

    suspend fun updateSettings(transform: (AppSettings) -> AppSettings) =
        settingsStore.updateSettings(transform)

    suspend fun testGemini(settings: AppSettings): Result<String> = geminiClient.testConnection(settings)
    suspend fun testDeepSeek(settings: AppSettings): Result<String> = deepSeekClient.testConnection(settings)
    suspend fun testWebSearch(settings: AppSettings): Result<String> = webSearchClient.testConnection(settings)

    suspend fun toggleBookmark(articleId: String, current: Boolean) =
        articleDao.setBookmarked(articleId, !current)

    suspend fun markRead(articleId: String) = articleDao.markRead(articleId)
    suspend fun markDisliked(articleId: String) = articleDao.markDisliked(articleId)

    suspend fun addHighlight(articleId: String, articleTitle: String, quote: String, note: String) {
        highlightDao.insert(
            HighlightEntity(
                articleId = articleId,
                articleTitle = articleTitle,
                quote = quote.trim(),
                note = note.trim()
            )
        )
    }

    suspend fun deleteHighlight(id: Long) = highlightDao.deleteById(id)

    suspend fun addRssSource(name: String, url: String, category: String) {
        rssDao.upsert(
            RssSourceEntity(
                name = name.trim(),
                url = url.trim(),
                category = category.trim().ifBlank { "科技前沿" },
                enabled = true
            )
        )
    }

    suspend fun toggleRssSource(id: Long, enabled: Boolean) = rssDao.setEnabled(id, enabled)
    suspend fun deleteRssSource(id: Long) = rssDao.deleteById(id)
    suspend fun clearCachedArticleBodies() = articleDao.clearCachedContent()

    suspend fun loadOrFetchFullContent(articleId: String): Result<String> {
        val article = articleDao.getArticle(articleId)
            ?: return Result.failure(IllegalArgumentException("文章不存在"))
        if (!article.fullContent.isNullOrBlank()) {
            return Result.success(article.fullContent)
        }
        return runCatching {
            val extracted = articleExtractor.extractReadableText(article.url)
            val finalContent = extracted.ifBlank { article.summary }
            articleDao.updateFullContent(articleId, finalContent)
            finalContent
        }
    }

    suspend fun askAiAboutArticle(
        article: Article,
        content: String,
        prompt: String,
        history: List<AiChatMessage>,
        preferDeepSeek: Boolean
    ): Result<AiTextResult> {
        val settings = settingsStore.getSettings()
        val useDeepSeek = if (preferDeepSeek) {
            settings.deepSeekApiKey.isNotBlank()
        } else {
            settings.geminiApiKey.isBlank() && settings.deepSeekApiKey.isNotBlank()
        }
        val useGemini = !useDeepSeek && settings.geminiApiKey.isNotBlank()

        return runCatching {
            val result = when {
                useDeepSeek -> deepSeekClient.askAboutArticle(
                    settings, article.title, content, prompt, history
                )
                useGemini -> geminiClient.askAboutArticle(
                    settings, article.title, content, prompt, history
                )
                else -> error("请先在「设置 → AI 引擎」中配置 DeepSeek 或 Gemini API Key")
            }
            settingsStore.addTokenUsage(result.tokensUsed)
            result
        }
    }

    /**
     * Core Daily Recommendation Pipeline:
     * 1. Fetch RSS feeds + optional Gemini Search Grounding
     * 2. Deduplicate & apply blocked keywords
     * 3. Curate with DeepSeek / Gemini (or smart local fallback when no API key is configured)
     * 4. Persist DailyBrief & Articles to Room
     */
    suspend fun generateDailyBrief(dateKey: String = todayDateKey()): Result<DailyBrief> = runCatching {
        ensureDefaultRssSources()
        val settings = settingsStore.getSettings()
        val enabledSources = rssDao.getEnabled().map { it.toDomain() }
        val dislikedSources = articleDao.getDislikedSources()

        var totalTokens = 0L
        val rawCandidates = mutableListOf<CandidateArticle>()

        // Step 1: RSS fetch
        rawCandidates += rssFetcher.fetchSources(enabledSources, maxPerSource = 7)

        // Step 2a: Domestic / External Web Search Provider (Bocha, Zhipu, Qwen, Tavily)
        val hasDomesticSearch = settings.webSearchProvider != WebSearchProvider.NONE &&
            settings.webSearchProvider != WebSearchProvider.GEMINI &&
            settings.webSearchApiKey.isNotBlank()
        if (hasDomesticSearch) {
            runCatching {
                rawCandidates += webSearchClient.searchDailyNews(
                    settings = settings,
                    topics = settings.interestTopics,
                    count = 10
                )
            }
        }

        // Step 2b: Gemini Google Search Grounding (if enabled & key present)
        val shouldUseGeminiSearch = settings.geminiApiKey.isNotBlank() &&
            (settings.webSearchProvider == WebSearchProvider.GEMINI ||
                (settings.webSearchProvider == WebSearchProvider.NONE && settings.geminiSearchGrounding)) &&
            settings.aiStrategy != AiStrategy.DEEPSEEK_ONLY
        if (shouldUseGeminiSearch) {
            runCatching {
                val (hotItems, tokens) = geminiClient.discoverHotNews(
                    settings = settings,
                    topics = settings.interestTopics,
                    count = 8
                )
                rawCandidates += hotItems
                totalTokens += tokens
            }
        }

        // Step 3: Deduplicate + filter blocked keywords
        val blocked = settings.blockedKeywords.map { it.lowercase() }
        val candidates = rawCandidates
            .distinctBy { normalizeUrl(it.url) }
            .filter { candidate ->
                val text = "${candidate.title} ${candidate.snippet}".lowercase()
                blocked.none { kw -> kw.isNotBlank() && text.contains(kw) }
            }
            .sortedByDescending { it.publishedAt }
            .take(50)

        if (candidates.isEmpty()) {
            error("未能获取到任何候选文章，请检查网络连接或 RSS 源配置")
        }

        val candidateMap = candidates.associateBy { it.tempId }

        // Step 4: AI Curation with automatic fallback
        val curation: AiCurationResult? = runCurationWithFallback(settings, candidates, dislikedSources)
        if (curation != null) {
            totalTokens += curation.tokensUsed
        }
        settingsStore.addTokenUsage(totalTokens)

        val existingBrief = briefDao.getBrief(dateKey)
        val issueNum = existingBrief?.issueNumber ?: (briefDao.countBriefs() + 1)
        val now = System.currentTimeMillis()

        val entities: List<ArticleEntity>
        val briefEntity: DailyBriefEntity

        if (curation != null && curation.response.items.isNotEmpty()) {
            entities = curation.response.items.mapNotNull { item ->
                val src = candidateMap[item.id] ?: return@mapNotNull null
                ArticleEntity(
                    id = hashUrl(src.url),
                    dateKey = dateKey,
                    title = item.title.ifBlank { src.title },
                    originalTitle = src.title,
                    url = src.url,
                    sourceName = src.sourceName,
                    category = item.category.ifBlank { src.category },
                    imageUrl = src.imageUrl,
                    summary = item.summary.ifBlank { src.snippet },
                    aiReason = item.reason.ifBlank { "符合你的关注领域" },
                    aiProvider = curation.providerLabel,
                    score = item.score.coerceIn(1, 100),
                    readMinutes = item.readMinutes.coerceIn(1, 30),
                    publishedAt = src.publishedAt,
                    fullContent = null,
                    createdAt = now
                )
            }
            val usedLabel = if (shouldUseGeminiSearch && curation.providerLabel.startsWith("DeepSeek")) {
                "Gemini 联网 + ${curation.providerLabel}"
            } else {
                curation.providerLabel
            }
            briefEntity = DailyBriefEntity(
                dateKey = dateKey,
                issueNumber = issueNum,
                headline = curation.response.headline.ifBlank { "今日精选 ${entities.size} 篇资讯" },
                summaryPointsSerialized = curation.response.briefPoints.joinToString("\n"),
                generatedBy = usedLabel,
                createdAt = now
            )
        } else {
            // Smart local fallback when user hasn't entered API keys yet
            val topLocal = candidates.take(settings.dailyArticleCount)
            entities = topLocal.mapIndexed { idx, src ->
                ArticleEntity(
                    id = hashUrl(src.url),
                    dateKey = dateKey,
                    title = src.title,
                    originalTitle = src.title,
                    url = src.url,
                    sourceName = src.sourceName,
                    category = src.category,
                    imageUrl = src.imageUrl,
                    summary = src.snippet.ifBlank { "点击进入阅读页查看完整正文内容。" },
                    aiReason = "",
                    aiProvider = "RSS",
                    score = (95 - idx * 3).coerceAtLeast(60),
                    readMinutes = 4,
                    publishedAt = src.publishedAt,
                    fullContent = null,
                    createdAt = now
                )
            }
            briefEntity = DailyBriefEntity(
                dateKey = dateKey,
                issueNumber = issueNum,
                headline = "今日已聚合 ${entities.size} 篇精选订阅",
                summaryPointsSerialized = listOf(
                    "来源涵盖 ${entities.map { it.sourceName }.distinct().take(5).joinToString("、")} 等",
                    "前往「设置」填入 DeepSeek 或 Gemini API Key，可自动生成中文摘要与深度解读"
                ).joinToString("\n"),
                generatedBy = "RSS 实时聚合",
                createdAt = now
            )
        }

        articleDao.deleteUnbookmarkedByDate(dateKey)
        articleDao.upsertAll(entities)
        briefDao.upsert(briefEntity)
        briefEntity.toDomain()
    }

    private suspend fun runCurationWithFallback(
        settings: AppSettings,
        candidates: List<CandidateArticle>,
        dislikedSources: List<String>
    ): AiCurationResult? {
        val hasDeepSeek = settings.deepSeekApiKey.isNotBlank()
        val hasGemini = settings.geminiApiKey.isNotBlank()
        if (!hasDeepSeek && !hasGemini) return null

        return when (settings.aiStrategy) {
            AiStrategy.HYBRID -> {
                if (hasDeepSeek) {
                    runCatching { deepSeekClient.curateCandidates(settings, candidates, dislikedSources) }
                        .getOrElse {
                            if (hasGemini) {
                                runCatching { geminiClient.curateCandidates(settings, candidates, dislikedSources) }.getOrNull()
                            } else null
                        }
                } else {
                    runCatching { geminiClient.curateCandidates(settings, candidates, dislikedSources) }.getOrNull()
                }
            }
            AiStrategy.GEMINI_ONLY -> {
                if (hasGemini) {
                    runCatching { geminiClient.curateCandidates(settings, candidates, dislikedSources) }.getOrNull()
                } else null
            }
            AiStrategy.DEEPSEEK_ONLY -> {
                if (hasDeepSeek) {
                    runCatching { deepSeekClient.curateCandidates(settings, candidates, dislikedSources) }.getOrNull()
                } else null
            }
        }
    }

    suspend fun exportBackupJson(includeApiKeys: Boolean = false): String {
        val settings = settingsStore.getSettings()
        val safeSettings = if (includeApiKeys) settings else settings.copy(
            deepSeekApiKey = "",
            geminiApiKey = "",
            webSearchApiKey = ""
        )
        val sources = rssDao.getAll().map { it.toDomain() }
        return AiJsonHelper.json.encodeToString(
            BackupPayload.serializer(),
            BackupPayload(
                exportedAt = System.currentTimeMillis(),
                settings = safeSettings,
                rssSources = sources
            )
        )
    }

    suspend fun importBackupJson(jsonText: String): Result<Unit> = runCatching {
        val payload = AiJsonHelper.json.decodeFromString(BackupPayload.serializer(), jsonText)
        val current = settingsStore.getSettings()
        val merged = payload.settings.copy(
            deepSeekApiKey = payload.settings.deepSeekApiKey.ifBlank { current.deepSeekApiKey },
            geminiApiKey = payload.settings.geminiApiKey.ifBlank { current.geminiApiKey },
            webSearchApiKey = payload.settings.webSearchApiKey.ifBlank { current.webSearchApiKey }
        )
        settingsStore.saveSettings(merged)
        rssDao.insertAll(payload.rssSources.map {
            RssSourceEntity(name = it.name, url = it.url, category = it.category, enabled = it.enabled)
        })
    }

    private fun normalizeUrl(url: String): String =
        url.trim().substringBefore('#').trimEnd('/').lowercase()

    private fun hashUrl(url: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(normalizeUrl(url).toByteArray())
        return bytes.take(12).joinToString("") { "%02x".format(it) }
    }
}
