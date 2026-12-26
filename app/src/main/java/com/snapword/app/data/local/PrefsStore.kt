package com.snapword.app.data.local

import android.content.Context
import com.snapword.app.domain.SortMode
import com.snapword.app.domain.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class AppSettings(
    val hasApiKey: Boolean = false,
    val apiKeyError: Boolean = false,
    val apiKeyMemoryOnly: Boolean = false,
    val model: String = PrefsStore.DEFAULT_MODEL,
    val onlineEnrichment: Boolean = true,
    val autoSave: Boolean = true,
    val autoSpeak: Boolean = false,
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 20,
    val sortMode: SortMode = SortMode.RECENT,
    val flashReverse: Boolean = false,
    val speechRate: Float = 0.9f,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dailyGoal: Int = 10,
    val freeBannerDismissed: Boolean = false
)

class PrefsStore(
    context: Context,
    private val secretStore: SecretStore
) {
    private val sp = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private fun loadSettings(): AppSettings {
        val rawModel = sp.getString(KEY_MODEL, DEFAULT_MODEL)?.trim().orEmpty()
        val model = if (rawModel.isEmpty() || rawModel in DEPRECATED_MODELS) {
            sp.edit().putString(KEY_MODEL, DEFAULT_MODEL).apply()
            DEFAULT_MODEL
        } else rawModel

        val sortMode = runCatching {
            SortMode.valueOf(sp.getString(KEY_SORT, SortMode.RECENT.name) ?: SortMode.RECENT.name)
        }.getOrDefault(SortMode.RECENT)

        val themeMode = runCatching {
            ThemeMode.valueOf(sp.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name) ?: ThemeMode.SYSTEM.name)
        }.getOrDefault(ThemeMode.SYSTEM)

        return AppSettings(
            hasApiKey = secretStore.hasStoredKey(),
            apiKeyError = secretStore.hasDecryptError(),
            apiKeyMemoryOnly = secretStore.isMemoryOnly(),
            model = model,
            onlineEnrichment = sp.getBoolean(KEY_ONLINE_ENRICHMENT, true),
            autoSave = sp.getBoolean(KEY_AUTO_SAVE, true),
            autoSpeak = sp.getBoolean(KEY_AUTO_SPEAK, false),
            reminderEnabled = sp.getBoolean(KEY_REMINDER_ENABLED, false),
            reminderHour = sp.getInt(KEY_REMINDER_HOUR, 20).coerceIn(0, 23),
            sortMode = sortMode,
            flashReverse = sp.getBoolean(KEY_FLASH_REVERSE, false),
            speechRate = sp.getFloat(KEY_SPEECH_RATE, 0.9f).coerceIn(0.6f, 1.4f),
            themeMode = themeMode,
            dailyGoal = sp.getInt(KEY_DAILY_GOAL, 10).coerceIn(5, 50),
            freeBannerDismissed = sp.getBoolean(KEY_FREE_BANNER_DISMISSED, false)
        )
    }

    fun getApiKey(): String {
        val key = secretStore.getApiKey()
        if (secretStore.hasDecryptError()) {
            _settings.update { it.copy(apiKeyError = true) }
        }
        return key
    }

    fun setApiKey(key: String): Boolean {
        val persisted = secretStore.setApiKey(key)
        _settings.update {
            it.copy(
                hasApiKey = key.isNotBlank(),
                apiKeyError = false,
                apiKeyMemoryOnly = secretStore.isMemoryOnly()
            )
        }
        return persisted
    }

    fun getModel(): String = _settings.value.model
    fun setModel(model: String) {
        val clean = model.trim().ifEmpty { DEFAULT_MODEL }
        sp.edit().putString(KEY_MODEL, clean).apply()
        _settings.update { it.copy(model = clean) }
    }

    fun setOnlineEnrichment(v: Boolean) {
        sp.edit().putBoolean(KEY_ONLINE_ENRICHMENT, v).apply()
        _settings.update { it.copy(onlineEnrichment = v) }
    }

    fun setAutoSave(v: Boolean) {
        sp.edit().putBoolean(KEY_AUTO_SAVE, v).apply()
        _settings.update { it.copy(autoSave = v) }
    }

    fun setAutoSpeak(v: Boolean) {
        sp.edit().putBoolean(KEY_AUTO_SPEAK, v).apply()
        _settings.update { it.copy(autoSpeak = v) }
    }

    fun setReminderEnabled(v: Boolean) {
        sp.edit().putBoolean(KEY_REMINDER_ENABLED, v).apply()
        _settings.update { it.copy(reminderEnabled = v) }
    }

    fun setReminderHour(hour: Int) {
        val clamped = hour.coerceIn(0, 23)
        sp.edit().putInt(KEY_REMINDER_HOUR, clamped).apply()
        _settings.update { it.copy(reminderHour = clamped) }
    }

    fun setSortMode(mode: SortMode) {
        sp.edit().putString(KEY_SORT, mode.name).apply()
        _settings.update { it.copy(sortMode = mode) }
    }

    fun setFlashReverse(v: Boolean) {
        sp.edit().putBoolean(KEY_FLASH_REVERSE, v).apply()
        _settings.update { it.copy(flashReverse = v) }
    }

    fun setSpeechRate(rate: Float) {
        val clamped = rate.coerceIn(0.6f, 1.4f)
        sp.edit().putFloat(KEY_SPEECH_RATE, clamped).apply()
        _settings.update { it.copy(speechRate = clamped) }
    }

    fun setThemeMode(mode: ThemeMode) {
        sp.edit().putString(KEY_THEME_MODE, mode.name).apply()
        _settings.update { it.copy(themeMode = mode) }
    }

    fun setDailyGoal(goal: Int) {
        val clamped = goal.coerceIn(5, 50)
        sp.edit().putInt(KEY_DAILY_GOAL, clamped).apply()
        _settings.update { it.copy(dailyGoal = clamped) }
    }

    fun setFreeBannerDismissed(v: Boolean) {
        sp.edit().putBoolean(KEY_FREE_BANNER_DISMISSED, v).apply()
        _settings.update { it.copy(freeBannerDismissed = v) }
    }

    companion object {
        const val PREF_NAME = "snapword_prefs"
        private const val KEY_MODEL = "gemini_model"
        private const val KEY_ONLINE_ENRICHMENT = "online_enrichment"
        private const val KEY_AUTO_SAVE = "auto_save"
        private const val KEY_AUTO_SPEAK = "auto_speak"
        private const val KEY_REMINDER_ENABLED = "reminder_enabled"
        private const val KEY_REMINDER_HOUR = "reminder_hour"
        private const val KEY_SORT = "sort_mode"
        private const val KEY_FLASH_REVERSE = "flash_reverse"
        private const val KEY_SPEECH_RATE = "speech_rate"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_DAILY_GOAL = "daily_goal"
        private const val KEY_FREE_BANNER_DISMISSED = "free_banner_dismissed"

        const val DEFAULT_MODEL = "gemini-3.5-flash-lite"
        val SUGGESTED_MODELS = listOf("gemini-3.5-flash-lite", "gemini-3.6-flash", "gemma-4-31b-it")
        val FALLBACK_MODELS = listOf("gemini-3.5-flash-lite", "gemma-4-31b-it", "gemini-3.6-flash")

        private val DEPRECATED_MODELS = setOf(
            "gemini-2.5-flash",
            "gemini-2.5-pro",
            "gemini-2.5-flash-lite",
            "gemini-2.0-flash",
            "gemini-2.0-flash-lite",
            "gemini-3.5-flash"
        )
    }
}
