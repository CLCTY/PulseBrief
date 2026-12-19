package com.pulsebrief.data.local.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        DailyBriefEntity::class,
        ArticleEntity::class,
        RssSourceEntity::class,
        HighlightEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class PulseBriefDatabase : RoomDatabase() {
    abstract fun dailyBriefDao(): DailyBriefDao
    abstract fun articleDao(): ArticleDao
    abstract fun rssSourceDao(): RssSourceDao
    abstract fun highlightDao(): HighlightDao

    companion object {
        fun build(context: Context): PulseBriefDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                PulseBriefDatabase::class.java,
                "pulsebrief.db"
            ).fallbackToDestructiveMigration(dropAllTables = true).build()
        }

        val defaultRssSources = listOf(
            RssSourceEntity(name = "少数派", url = "https://sspai.com/feed", category = "产品与设计", enabled = true),
            RssSourceEntity(name = "爱范儿", url = "https://www.ifanr.com/feed", category = "科技前沿", enabled = true),
            RssSourceEntity(name = "36氪", url = "https://36kr.com/feed", category = "商业洞察", enabled = true),
            RssSourceEntity(name = "阮一峰的网络日志", url = "https://www.ruanyifeng.com/blog/atom.xml", category = "深度长文", enabled = true),
            RssSourceEntity(name = "Hacker News Front", url = "https://hnrss.org/frontpage?points=120", category = "AI 与大模型", enabled = true),
            RssSourceEntity(name = "The Verge", url = "https://www.theverge.com/rss/index.xml", category = "科技前沿", enabled = true),
            RssSourceEntity(name = "TechCrunch AI", url = "https://techcrunch.com/category/artificial-intelligence/feed/", category = "AI 与大模型", enabled = true),
            RssSourceEntity(name = "MIT Tech Review", url = "https://www.technologyreview.com/feed/", category = "深度长文", enabled = true)
        )
    }
}
