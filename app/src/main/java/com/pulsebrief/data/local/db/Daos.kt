package com.pulsebrief.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DailyBriefDao {
    @Query("SELECT * FROM daily_briefs ORDER BY dateKey DESC")
    fun observeAllBriefs(): Flow<List<DailyBriefEntity>>

    @Query("SELECT * FROM daily_briefs WHERE dateKey = :dateKey LIMIT 1")
    fun observeBrief(dateKey: String): Flow<DailyBriefEntity?>

    @Query("SELECT * FROM daily_briefs WHERE dateKey = :dateKey LIMIT 1")
    suspend fun getBrief(dateKey: String): DailyBriefEntity?

    @Query("SELECT COUNT(*) FROM daily_briefs")
    suspend fun countBriefs(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(brief: DailyBriefEntity)
}

@Dao
interface ArticleDao {
    @Query("SELECT * FROM articles WHERE dateKey = :dateKey AND isDisliked = 0 ORDER BY score DESC, createdAt DESC")
    fun observeArticlesByDate(dateKey: String): Flow<List<ArticleEntity>>

    @Query("SELECT * FROM articles WHERE id = :id LIMIT 1")
    fun observeArticle(id: String): Flow<ArticleEntity?>

    @Query("SELECT * FROM articles WHERE id = :id LIMIT 1")
    suspend fun getArticle(id: String): ArticleEntity?

    @Query("SELECT * FROM articles WHERE isBookmarked = 1 ORDER BY createdAt DESC")
    fun observeBookmarked(): Flow<List<ArticleEntity>>

    @Query("SELECT * FROM articles WHERE isRead = 1 ORDER BY createdAt DESC LIMIT 100")
    fun observeReadHistory(): Flow<List<ArticleEntity>>

    @Query("SELECT * FROM articles WHERE isDisliked = 0 AND (title LIKE '%' || :query || '%' OR summary LIKE '%' || :query || '%' OR sourceName LIKE '%' || :query || '%' OR category LIKE '%' || :query || '%') ORDER BY dateKey DESC, score DESC LIMIT 80")
    fun searchArticles(query: String): Flow<List<ArticleEntity>>

    @Query("SELECT sourceName FROM articles WHERE isDisliked = 1")
    suspend fun getDislikedSources(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(articles: List<ArticleEntity>)

    @Query("DELETE FROM articles WHERE dateKey = :dateKey AND isBookmarked = 0")
    suspend fun deleteUnbookmarkedByDate(dateKey: String)

    @Query("UPDATE articles SET isBookmarked = :bookmarked WHERE id = :id")
    suspend fun setBookmarked(id: String, bookmarked: Boolean)

    @Query("UPDATE articles SET isRead = 1 WHERE id = :id")
    suspend fun markRead(id: String)

    @Query("UPDATE articles SET isDisliked = 1 WHERE id = :id")
    suspend fun markDisliked(id: String)

    @Query("UPDATE articles SET fullContent = :content WHERE id = :id")
    suspend fun updateFullContent(id: String, content: String)

    @Query("UPDATE articles SET fullContent = NULL WHERE isBookmarked = 0")
    suspend fun clearCachedContent()
}

@Dao
interface RssSourceDao {
    @Query("SELECT * FROM rss_sources ORDER BY category ASC, name ASC")
    fun observeAll(): Flow<List<RssSourceEntity>>

    @Query("SELECT * FROM rss_sources WHERE enabled = 1")
    suspend fun getEnabled(): List<RssSourceEntity>

    @Query("SELECT * FROM rss_sources")
    suspend fun getAll(): List<RssSourceEntity>

    @Query("SELECT COUNT(*) FROM rss_sources")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(sources: List<RssSourceEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(source: RssSourceEntity)

    @Query("UPDATE rss_sources SET enabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: Long, enabled: Boolean)

    @Query("DELETE FROM rss_sources WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface HighlightDao {
    @Query("SELECT * FROM highlights ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<HighlightEntity>>

    @Query("SELECT * FROM highlights WHERE articleId = :articleId ORDER BY createdAt DESC")
    fun observeForArticle(articleId: String): Flow<List<HighlightEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(highlight: HighlightEntity)

    @Query("DELETE FROM highlights WHERE id = :id")
    suspend fun deleteById(id: Long)
}
