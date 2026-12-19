package com.pulsebrief.data.local.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.pulsebrief.domain.model.Article
import com.pulsebrief.domain.model.DailyBrief
import com.pulsebrief.domain.model.HighlightNote
import com.pulsebrief.domain.model.RssSource

@Entity(tableName = "daily_briefs")
data class DailyBriefEntity(
    @PrimaryKey val dateKey: String,
    val issueNumber: Int,
    val headline: String,
    val summaryPointsSerialized: String,
    val generatedBy: String,
    val createdAt: Long
) {
    fun toDomain() = DailyBrief(
        dateKey = dateKey,
        issueNumber = issueNumber,
        headline = headline,
        summaryPoints = summaryPointsSerialized.split("\n").filter { it.isNotBlank() },
        generatedBy = generatedBy,
        createdAt = createdAt
    )
}

@Entity(
    tableName = "articles",
    indices = [Index(value = ["dateKey"]), Index(value = ["url"], unique = true)]
)
data class ArticleEntity(
    @PrimaryKey val id: String,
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
    val isBookmarked: Boolean = false,
    val isRead: Boolean = false,
    val isDisliked: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun toDomain() = Article(
        id = id,
        dateKey = dateKey,
        title = title,
        originalTitle = originalTitle,
        url = url,
        sourceName = sourceName,
        category = category,
        imageUrl = imageUrl,
        summary = summary,
        aiReason = aiReason,
        aiProvider = aiProvider,
        score = score,
        readMinutes = readMinutes,
        publishedAt = publishedAt,
        fullContent = fullContent,
        isBookmarked = isBookmarked,
        isRead = isRead,
        isDisliked = isDisliked,
        createdAt = createdAt
    )
}

@Entity(
    tableName = "rss_sources",
    indices = [Index(value = ["url"], unique = true)]
)
data class RssSourceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val url: String,
    val category: String,
    val enabled: Boolean = true
) {
    fun toDomain() = RssSource(id = id, name = name, url = url, category = category, enabled = enabled)
}

@Entity(tableName = "highlights")
data class HighlightEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val articleId: String,
    val articleTitle: String,
    val quote: String,
    val note: String,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun toDomain() = HighlightNote(
        id = id,
        articleId = articleId,
        articleTitle = articleTitle,
        quote = quote,
        note = note,
        createdAt = createdAt
    )
}
