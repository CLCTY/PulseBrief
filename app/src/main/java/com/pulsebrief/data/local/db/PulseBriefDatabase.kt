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

        // Live-verified authoritative RSS/Atom sources across 6 domains
        val defaultRssSources = listOf(
            // AI 与大模型
            RssSourceEntity(name = "OpenAI News", url = "https://openai.com/news/rss.xml", category = "AI 与大模型", enabled = true),
            RssSourceEntity(name = "Google DeepMind", url = "https://deepmind.google/blog/rss.xml", category = "AI 与大模型", enabled = true),
            RssSourceEntity(name = "Hugging Face Blog", url = "https://huggingface.co/blog/feed.xml", category = "AI 与大模型", enabled = true),
            RssSourceEntity(name = "Simon Willison", url = "https://simonwillison.net/atom/everything/", category = "AI 与大模型", enabled = true),
            RssSourceEntity(name = "Hacker News", url = "https://hnrss.org/frontpage?points=120", category = "AI 与大模型", enabled = true),
            RssSourceEntity(name = "MIT Tech Review", url = "https://www.technologyreview.com/feed/", category = "AI 与大模型", enabled = true),
            // 科技前沿
            RssSourceEntity(name = "少数派", url = "https://sspai.com/feed", category = "科技前沿", enabled = true),
            RssSourceEntity(name = "爱范儿", url = "https://www.ifanr.com/feed", category = "科技前沿", enabled = true),
            RssSourceEntity(name = "IT之家", url = "https://www.ithome.com/rss/", category = "科技前沿", enabled = true),
            RssSourceEntity(name = "The Verge", url = "https://www.theverge.com/rss/index.xml", category = "科技前沿", enabled = true),
            RssSourceEntity(name = "Ars Technica", url = "https://feeds.arstechnica.com/arstechnica/index", category = "科技前沿", enabled = true),
            // 商业财经
            RssSourceEntity(name = "BBC Business", url = "https://feeds.bbci.co.uk/news/business/rss.xml", category = "商业财经", enabled = true),
            RssSourceEntity(name = "CNBC Top News", url = "https://search.cnbc.com/rs/search/combinedcms/view.xml?partnerId=wrss01&id=100003114", category = "商业财经", enabled = true),
            // 深度长文与工程
            RssSourceEntity(name = "InfoQ 中文", url = "https://www.infoq.cn/feed", category = "深度长文", enabled = true),
            RssSourceEntity(name = "美团技术团队", url = "https://tech.meituan.com/feed/", category = "深度长文", enabled = true),
            RssSourceEntity(name = "阮一峰的网络日志", url = "https://www.ruanyifeng.com/blog/atom.xml", category = "深度长文", enabled = true),
            RssSourceEntity(name = "Aeon Essays", url = "https://aeon.co/feed.rss", category = "深度长文", enabled = false),
            // 全球时事与科学
            RssSourceEntity(name = "BBC World", url = "https://feeds.bbci.co.uk/news/world/rss.xml", category = "全球时事", enabled = true),
            RssSourceEntity(name = "NPR News", url = "https://feeds.npr.org/1001/rss.xml", category = "全球时事", enabled = false),
            RssSourceEntity(name = "ScienceDaily", url = "https://www.sciencedaily.com/rss/top/science.xml", category = "科学探索", enabled = true)
        )
    }
}
