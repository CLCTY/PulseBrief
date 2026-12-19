package com.pulsebrief

import android.app.Application
import com.pulsebrief.data.local.db.PulseBriefDatabase
import com.pulsebrief.data.local.prefs.SettingsStore
import com.pulsebrief.data.remote.ai.DeepSeekClient
import com.pulsebrief.data.remote.ai.GeminiClient
import com.pulsebrief.data.remote.extractor.ArticleExtractor
import com.pulsebrief.data.remote.rss.RssFetcher
import com.pulsebrief.data.remote.search.WebSearchClient
import com.pulsebrief.data.repository.PulseBriefRepository
import com.pulsebrief.worker.DailyBriefScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class AppContainer(application: Application) {
    val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    val database: PulseBriefDatabase = PulseBriefDatabase.build(application)
    val settingsStore: SettingsStore = SettingsStore(application)
    val rssFetcher: RssFetcher = RssFetcher(httpClient)
    val articleExtractor: ArticleExtractor = ArticleExtractor(httpClient)
    val geminiClient: GeminiClient = GeminiClient(httpClient)
    val deepSeekClient: DeepSeekClient = DeepSeekClient(httpClient)
    val webSearchClient: WebSearchClient = WebSearchClient(httpClient)

    val repository: PulseBriefRepository = PulseBriefRepository(
        database = database,
        settingsStore = settingsStore,
        rssFetcher = rssFetcher,
        articleExtractor = articleExtractor,
        geminiClient = geminiClient,
        deepSeekClient = deepSeekClient,
        webSearchClient = webSearchClient
    )
}

class PulseBriefApp : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        appScope.launch {
            container.repository.ensureDefaultRssSources()
            val settings = container.settingsStore.getSettings()
            if (settings.autoUpdateEnabled) {
                DailyBriefScheduler.scheduleDaily(
                    this@PulseBriefApp,
                    settings.autoUpdateHour,
                    settings.autoUpdateMinute
                )
            }
        }
    }
}
