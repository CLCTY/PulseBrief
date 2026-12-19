package com.pulsebrief.domain.model

import com.pulsebrief.ui.theme.AppAccentPalette
import com.pulsebrief.ui.theme.AppThemeMode
import kotlinx.serialization.Serializable

enum class AiStrategy(val title: String, val description: String) {
    HYBRID("双模型协同 (推荐)", "Gemini 联网发现热点 + DeepSeek 中文深度策展，自动降级"),
    GEMINI_ONLY("仅使用 Gemini", "由 Gemini 完成联网发现、筛选与摘要生成"),
    DEEPSEEK_ONLY("仅使用 DeepSeek", "由 DeepSeek 基于 RSS 订阅源进行深度筛选与摘要")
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
