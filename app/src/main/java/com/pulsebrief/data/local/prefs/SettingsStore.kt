package com.pulsebrief.data.local.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.pulsebrief.domain.model.AiStrategy
import com.pulsebrief.domain.model.AppSettings
import com.pulsebrief.domain.model.ReaderTheme
import com.pulsebrief.domain.model.WebSearchProvider
import com.pulsebrief.ui.theme.AppAccentPalette
import com.pulsebrief.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "pulsebrief_settings")

class SettingsStore(private val context: Context) {

    private object Keys {
        val DEEPSEEK_KEY = stringPreferencesKey("deepseek_key_enc")
        val DEEPSEEK_BASE_URL = stringPreferencesKey("deepseek_base_url")
        val DEEPSEEK_MODEL = stringPreferencesKey("deepseek_model")
        val GEMINI_KEY = stringPreferencesKey("gemini_key_enc")
        val GEMINI_BASE_URL = stringPreferencesKey("gemini_base_url")
        val GEMINI_MODEL = stringPreferencesKey("gemini_model")
        val GEMINI_GROUNDING = booleanPreferencesKey("gemini_grounding")
        val SEARCH_PROVIDER = stringPreferencesKey("web_search_provider")
        val SEARCH_KEY = stringPreferencesKey("web_search_key_enc")
        val SEARCH_ENDPOINT = stringPreferencesKey("web_search_endpoint")
        val SEARCH_MODEL = stringPreferencesKey("web_search_model")
        val AI_STRATEGY = stringPreferencesKey("ai_strategy")
        val DAILY_COUNT = intPreferencesKey("daily_count")
        val AUTO_UPDATE_ENABLED = booleanPreferencesKey("auto_update_enabled")
        val AUTO_UPDATE_HOUR = intPreferencesKey("auto_update_hour")
        val AUTO_UPDATE_MINUTE = intPreferencesKey("auto_update_minute")
        val INTEREST_TOPICS = stringPreferencesKey("interest_topics")
        val BLOCKED_KEYWORDS = stringPreferencesKey("blocked_keywords")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val USE_DYNAMIC_COLOR = booleanPreferencesKey("use_dynamic_color")
        val ACCENT_PALETTE = stringPreferencesKey("accent_palette")
        val EXPRESSIVE_MOTION = booleanPreferencesKey("expressive_motion")
        val READER_FONT_SIZE = floatPreferencesKey("reader_font_size")
        val READER_LINE_HEIGHT = floatPreferencesKey("reader_line_height")
        val READER_THEME = stringPreferencesKey("reader_theme")
        val TOTAL_TOKENS = longPreferencesKey("total_tokens")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        val defaults = AppSettings()
        AppSettings(
            deepSeekApiKey = prefs[Keys.DEEPSEEK_KEY]?.let { SecureCrypto.decrypt(it) } ?: "",
            deepSeekBaseUrl = prefs[Keys.DEEPSEEK_BASE_URL] ?: defaults.deepSeekBaseUrl,
            deepSeekModel = prefs[Keys.DEEPSEEK_MODEL] ?: defaults.deepSeekModel,
            geminiApiKey = prefs[Keys.GEMINI_KEY]?.let { SecureCrypto.decrypt(it) } ?: "",
            geminiBaseUrl = prefs[Keys.GEMINI_BASE_URL] ?: defaults.geminiBaseUrl,
            geminiModel = prefs[Keys.GEMINI_MODEL] ?: defaults.geminiModel,
            geminiSearchGrounding = prefs[Keys.GEMINI_GROUNDING] ?: defaults.geminiSearchGrounding,
            webSearchProvider = prefs[Keys.SEARCH_PROVIDER]?.let { runCatching { WebSearchProvider.valueOf(it) }.getOrNull() }
                ?: defaults.webSearchProvider,
            webSearchApiKey = prefs[Keys.SEARCH_KEY]?.let { SecureCrypto.decrypt(it) } ?: "",
            webSearchEndpoint = prefs[Keys.SEARCH_ENDPOINT] ?: defaults.webSearchEndpoint,
            webSearchModel = prefs[Keys.SEARCH_MODEL] ?: defaults.webSearchModel,
            aiStrategy = prefs[Keys.AI_STRATEGY]?.let { runCatching { AiStrategy.valueOf(it) }.getOrNull() }
                ?: defaults.aiStrategy,
            dailyArticleCount = prefs[Keys.DAILY_COUNT] ?: defaults.dailyArticleCount,
            autoUpdateEnabled = prefs[Keys.AUTO_UPDATE_ENABLED] ?: defaults.autoUpdateEnabled,
            autoUpdateHour = prefs[Keys.AUTO_UPDATE_HOUR] ?: defaults.autoUpdateHour,
            autoUpdateMinute = prefs[Keys.AUTO_UPDATE_MINUTE] ?: defaults.autoUpdateMinute,
            interestTopics = prefs[Keys.INTEREST_TOPICS]?.split("|")?.filter { it.isNotBlank() }
                ?: defaults.interestTopics,
            blockedKeywords = prefs[Keys.BLOCKED_KEYWORDS]?.split("|")?.filter { it.isNotBlank() }
                ?: defaults.blockedKeywords,
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { AppThemeMode.valueOf(it) }.getOrNull() }
                ?: defaults.themeMode,
            useDynamicColor = prefs[Keys.USE_DYNAMIC_COLOR] ?: defaults.useDynamicColor,
            accentPalette = prefs[Keys.ACCENT_PALETTE]?.let { runCatching { AppAccentPalette.valueOf(it) }.getOrNull() }
                ?: defaults.accentPalette,
            expressiveMotion = prefs[Keys.EXPRESSIVE_MOTION] ?: defaults.expressiveMotion,
            readerFontSizeSp = prefs[Keys.READER_FONT_SIZE] ?: defaults.readerFontSizeSp,
            readerLineHeightMultiplier = prefs[Keys.READER_LINE_HEIGHT] ?: defaults.readerLineHeightMultiplier,
            readerTheme = prefs[Keys.READER_THEME]?.let { runCatching { ReaderTheme.valueOf(it) }.getOrNull() }
                ?: defaults.readerTheme,
            totalTokensUsed = prefs[Keys.TOTAL_TOKENS] ?: 0L
        )
    }

    suspend fun getSettings(): AppSettings = settingsFlow.first()

    suspend fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val current = getSettings()
        val updated = transform(current)
        saveSettings(updated)
    }

    suspend fun saveSettings(s: AppSettings) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DEEPSEEK_KEY] = SecureCrypto.encrypt(s.deepSeekApiKey.trim())
            prefs[Keys.DEEPSEEK_BASE_URL] = s.deepSeekBaseUrl.trim().ifBlank { "https://api.deepseek.com" }
            prefs[Keys.DEEPSEEK_MODEL] = s.deepSeekModel.trim().ifBlank { "deepseek-chat" }
            prefs[Keys.GEMINI_KEY] = SecureCrypto.encrypt(s.geminiApiKey.trim())
            prefs[Keys.GEMINI_BASE_URL] = s.geminiBaseUrl.trim().ifBlank { "https://generativelanguage.googleapis.com" }
            prefs[Keys.GEMINI_MODEL] = s.geminiModel.trim().ifBlank { "gemini-2.5-flash" }
            prefs[Keys.GEMINI_GROUNDING] = s.geminiSearchGrounding
            prefs[Keys.SEARCH_PROVIDER] = s.webSearchProvider.name
            prefs[Keys.SEARCH_KEY] = SecureCrypto.encrypt(s.webSearchApiKey.trim())
            prefs[Keys.SEARCH_ENDPOINT] = s.webSearchEndpoint.trim()
            prefs[Keys.SEARCH_MODEL] = s.webSearchModel.trim().ifBlank { "qwen-plus" }
            prefs[Keys.AI_STRATEGY] = s.aiStrategy.name
            prefs[Keys.DAILY_COUNT] = s.dailyArticleCount.coerceIn(5, 30)
            prefs[Keys.AUTO_UPDATE_ENABLED] = s.autoUpdateEnabled
            prefs[Keys.AUTO_UPDATE_HOUR] = s.autoUpdateHour.coerceIn(0, 23)
            prefs[Keys.AUTO_UPDATE_MINUTE] = s.autoUpdateMinute.coerceIn(0, 59)
            prefs[Keys.INTEREST_TOPICS] = s.interestTopics.joinToString("|")
            prefs[Keys.BLOCKED_KEYWORDS] = s.blockedKeywords.joinToString("|")
            prefs[Keys.THEME_MODE] = s.themeMode.name
            prefs[Keys.USE_DYNAMIC_COLOR] = s.useDynamicColor
            prefs[Keys.ACCENT_PALETTE] = s.accentPalette.name
            prefs[Keys.EXPRESSIVE_MOTION] = s.expressiveMotion
            prefs[Keys.READER_FONT_SIZE] = s.readerFontSizeSp.coerceIn(13f, 26f)
            prefs[Keys.READER_LINE_HEIGHT] = s.readerLineHeightMultiplier.coerceIn(1.3f, 2.2f)
            prefs[Keys.READER_THEME] = s.readerTheme.name
            prefs[Keys.TOTAL_TOKENS] = s.totalTokensUsed
        }
    }

    suspend fun addTokenUsage(delta: Long) {
        if (delta <= 0L) return
        context.dataStore.edit { prefs ->
            prefs[Keys.TOTAL_TOKENS] = (prefs[Keys.TOTAL_TOKENS] ?: 0L) + delta
        }
    }
}
