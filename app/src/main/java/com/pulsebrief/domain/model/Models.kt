package com.pulsebrief.domain.model

import com.pulsebrief.ui.theme.AppAccentPalette
import com.pulsebrief.ui.theme.AppThemeMode
import kotlinx.serialization.Serializable

enum class AiStrategy(val title: String, val description: String) {
    HYBRID("双模型协同", "优先由联网搜索与订阅源汇聚内容，DeepSeek 深度策展，失败自动切换"),
    GEMINI_ONLY("仅使用 Gemini", "由 Gemini 完成筛选、摘要与伴读"),
    DEEPSEEK_ONLY("仅使用 DeepSeek", "由 DeepSeek 完成中文策展、摘要与伴读")
}

enum class WebSearchProvider(val title: String, val subtitle: String, val defaultEndpoint: String) {
    NONE("仅使用 RSS 订阅源", "不调用额外搜索接口，零额外费用", ""),
    BOCHA("博查 Bocha 搜索 (国内推荐)", "国内直连，返回干净中文新闻与链接，完美搭配 DeepSeek", "https://api.bochaai.com/v1/web-search"),
    ZHIPU("智谱 Web Search (国内直连)", "智谱开放平台官方搜索接口，支持多引擎检索", "https://open.bigmodel.cn/api/paas/v4/web_search"),
    QWEN("通义千问联网搜索 (阿里云百炼)", "DashScope OpenAI 兼容接口 + enable_search", "https://dashscope.aliyuncs.com/compatible-mode/v1/chat/completions"),
    GEMINI("Gemini Google Search", "使用 Gemini 原生 Google Search Grounding", ""),
    TAVILY("Tavily Search", "中英文新闻搜索质量优秀，提供每月免费额度", "https://api.tavily.com/search")
}

enum class ReaderTheme(val title: String) {
    SYSTEM("跟随系统"),
    LIGHT("纯净白"),
    SEPIA("护眼纸张"),
    DARK("深邃暗黑")
}

@Serializable
data class AppSettings(
    val deepSeekApiKey: String = "",
    val deepSeekBaseUrl: String = "https://api.deepseek.com",
    val deepSeekModel: String = "deepseek-chat",
    val geminiApiKey: String = "",
    val geminiBaseUrl: String = "https://generativelanguage.googleapis.com",
    val geminiModel: String = "gemini-2.5-flash",
    val geminiSearchGrounding: Boolean = true,
    val webSearchProvider: WebSearchProvider = WebSearchProvider.NONE,
    val webSearchApiKey: String = "",
    val webSearchEndpoint: String = "",
    val webSearchModel: String = "qwen-plus",
    val aiStrategy: AiStrategy = AiStrategy.HYBRID,
    val dailyArticleCount: Int = 12,
    val autoUpdateEnabled: Boolean = true,
    val autoUpdateHour: Int = 8,
    val autoUpdateMinute: Int = 0,
    val interestTopics: List<String> = listOf("AI 与大模型", "科技前沿", "深度长文", "产品与设计", "商业洞察"),
    val blockedKeywords: List<String> = listOf("广告", "推广", "软文"),
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val useDynamicColor: Boolean = false,
    val accentPalette: AppAccentPalette = AppAccentPalette.FOREST_SAGE,
    val expressiveMotion: Boolean = true,
    val readerFontSizeSp: Float = 17f,
    val readerLineHeightMultiplier: Float = 1.65f,
    val readerTheme: ReaderTheme = ReaderTheme.SYSTEM,
    val totalTokensUsed: Long = 0L
)

data class DailyBrief(
    val dateKey: String,
    val issueNumber: Int,
    val headline: String,
    val summaryPoints: List<String>,
    val generatedBy: String,
    val createdAt: Long
)

data class Article(
    val id: String,
    val dateKey: String,
    val title: String,
    val originalTitle: String,
    val url: String,
    val sourceName: String,
    val category: String,
    val imageUrl: String?,
    val summary: String,
    val aiReason: String,
    val aiProvider: String,
    val score: Int,
    val readMinutes: Int,
    val publishedAt: Long,
    val fullContent: String?,
    val isBookmarked: Boolean,
    val isRead: Boolean,
    val isDisliked: Boolean,
    val createdAt: Long
)

@Serializable
data class RssSource(
    val id: Long = 0L,
    val name: String,
    val url: String,
    val category: String,
    val enabled: Boolean = true
)

data class HighlightNote(
    val id: Long = 0L,
    val articleId: String,
    val articleTitle: String,
    val quote: String,
    val note: String,
    val createdAt: Long
)

data class CandidateArticle(
    val tempId: String,
    val title: String,
    val url: String,
    val sourceName: String,
    val category: String,
    val snippet: String,
    val imageUrl: String?,
    val publishedAt: Long
)

data class AiChatMessage(
    val isUser: Boolean,
    val content: String,
    val provider: String = ""
)

@Serializable
data class BackupPayload(
    val exportedAt: Long,
    val settings: AppSettings,
    val rssSources: List<RssSource>
)
