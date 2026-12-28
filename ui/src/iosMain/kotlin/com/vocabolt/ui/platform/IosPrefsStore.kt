package com.vocabolt.ui.platform

import com.snapword.app.data.remote.ModelCatalog
import com.snapword.app.domain.AppLanguage
import com.snapword.app.domain.SortMode
import com.snapword.app.domain.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import platform.Foundation.NSUserDefaults

data class IosSettings(
    val hasApiKey: Boolean = false,
    val model: String = ModelCatalog.DEFAULT_MODEL,
    val onlineEnrichment: Boolean = true,
    val autoSave: Boolean = true,
    val autoSpeak: Boolean = false,
    val sortMode: SortMode = SortMode.RECENT,
    val speechRate: Float = 0.5f,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val appLanguage: AppLanguage = AppLanguage.SYSTEM,
    val dailyGoal: Int = 10,
    val sessionSize: Int = 12,
    val dailyNewLimit: Int = 0,
    val typingQuestions: Boolean = true,
    val packRoundSize: Int = 10,
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 20,
    val lastAutoBackupAt: Long = 0L
)

class IosPrefsStore(
    private val secretStore: IosSecretStore,
    private val defaults: NSUserDefaults = NSUserDefaults.standardUserDefaults
) {
    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<IosSettings> = _settings.asStateFlow()

    private fun load(): IosSettings {
        val rawModel = defaults.stringForKey(KEY_MODEL)?.trim().orEmpty()
        val model = if (rawModel.isEmpty() || rawModel in ModelCatalog.DEPRECATED_MODELS) {
            ModelCatalog.DEFAULT_MODEL
        } else rawModel
        val sortMode = runCatching {
            SortMode.valueOf(defaults.stringForKey(KEY_SORT) ?: SortMode.RECENT.name)
        }.getOrDefault(SortMode.RECENT)
        val themeMode = runCatching {
            ThemeMode.valueOf(defaults.stringForKey(KEY_THEME) ?: ThemeMode.SYSTEM.name)
        }.getOrDefault(ThemeMode.SYSTEM)
        val appLanguage = AppLanguage.fromCode(defaults.stringForKey(KEY_LANG))
        val hasKey = secretStore.hasStoredKey()

        val hasGoal = defaults.objectForKey(KEY_DAILY_GOAL) != null
        val hasSession = defaults.objectForKey(KEY_SESSION_SIZE) != null
        val hasRate = defaults.objectForKey(KEY_SPEECH_RATE) != null
        val hasAutoSave = defaults.objectForKey(KEY_AUTO_SAVE) != null
        val hasOnline = defaults.objectForKey(KEY_ONLINE_ENRICH) != null
        val hasTyping = defaults.objectForKey(KEY_TYPING) != null
        val hasPackRound = defaults.objectForKey(KEY_PACK_ROUND) != null
        val hasRemHour = defaults.objectForKey(KEY_REMINDER_HOUR) != null

        return IosSettings(
            hasApiKey = hasKey,
            model = model,
            onlineEnrichment = if (hasOnline) defaults.boolForKey(KEY_ONLINE_ENRICH) else true,
            autoSave = if (hasAutoSave) defaults.boolForKey(KEY_AUTO_SAVE) else true,
            autoSpeak = defaults.boolForKey(KEY_AUTO_SPEAK),
            sortMode = sortMode,
            speechRate = (if (hasRate) defaults.floatForKey(KEY_SPEECH_RATE) else 0.5f).coerceIn(0.35f, 0.7f),
            themeMode = themeMode,
            appLanguage = appLanguage,
            dailyGoal = (if (hasGoal) defaults.integerForKey(KEY_DAILY_GOAL).toInt() else 10).coerceIn(5, 50),
            sessionSize = (if (hasSession) defaults.integerForKey(KEY_SESSION_SIZE).toInt() else 12).coerceIn(6, 30),
            dailyNewLimit = defaults.integerForKey(KEY_DAILY_NEW).toInt().coerceIn(0, 50),
            typingQuestions = if (hasTyping) defaults.boolForKey(KEY_TYPING) else true,
            packRoundSize = (if (hasPackRound) defaults.integerForKey(KEY_PACK_ROUND).toInt() else 10)
                .let { if (it == 0 || it == 10 || it == 20) it else 10 },
            reminderEnabled = defaults.boolForKey(KEY_REMINDER_ENABLED),
            reminderHour = (if (hasRemHour) defaults.integerForKey(KEY_REMINDER_HOUR).toInt() else 20).coerceIn(0, 23),
            lastAutoBackupAt = defaults.doubleForKey(KEY_LAST_BACKUP).toLong()
        )
    }

    fun getApiKey(): String = secretStore.getApiKey()
    fun setApiKey(key: String): Boolean {
        val ok = secretStore.setApiKey(key)
        _settings.update { it.copy(hasApiKey = secretStore.hasStoredKey()) }
        return ok
    }

    fun getModel(): String = _settings.value.model
    fun setModel(model: String) {
        val clean = model.trim().ifEmpty { ModelCatalog.DEFAULT_MODEL }
        defaults.setObject(clean, forKey = KEY_MODEL)
        _settings.update { it.copy(model = clean) }
    }

    fun setOnlineEnrichment(v: Boolean) {
        defaults.setBool(v, forKey = KEY_ONLINE_ENRICH)
        _settings.update { it.copy(onlineEnrichment = v) }
    }

    fun setAutoSave(v: Boolean) {
        defaults.setBool(v, forKey = KEY_AUTO_SAVE)
        _settings.update { it.copy(autoSave = v) }
    }

    fun setAutoSpeak(v: Boolean) {
        defaults.setBool(v, forKey = KEY_AUTO_SPEAK)
        _settings.update { it.copy(autoSpeak = v) }
    }

    fun setSortMode(mode: SortMode) {
        defaults.setObject(mode.name, forKey = KEY_SORT)
        _settings.update { it.copy(sortMode = mode) }
    }

    fun setSpeechRate(rate: Float) {
        val clamped = rate.coerceIn(0.35f, 0.7f)
        defaults.setFloat(clamped, forKey = KEY_SPEECH_RATE)
        _settings.update { it.copy(speechRate = clamped) }
    }

    fun setThemeMode(mode: ThemeMode) {
        defaults.setObject(mode.name, forKey = KEY_THEME)
        _settings.update { it.copy(themeMode = mode) }
    }

    fun setAppLanguage(lang: AppLanguage) {
        defaults.setObject(lang.code, forKey = KEY_LANG)
        _settings.update { it.copy(appLanguage = lang) }
    }

    fun setDailyGoal(goal: Int) {
        val v = goal.coerceIn(5, 50)
        defaults.setInteger(v.toLong(), forKey = KEY_DAILY_GOAL)
        _settings.update { it.copy(dailyGoal = v) }
    }

    fun setSessionSize(size: Int) {
        val v = size.coerceIn(6, 30)
        defaults.setInteger(v.toLong(), forKey = KEY_SESSION_SIZE)
        _settings.update { it.copy(sessionSize = v) }
    }

    fun setDailyNewLimit(limit: Int) {
        val v = limit.coerceIn(0, 50)
        defaults.setInteger(v.toLong(), forKey = KEY_DAILY_NEW)
        _settings.update { it.copy(dailyNewLimit = v) }
    }

    fun setTypingQuestions(v: Boolean) {
        defaults.setBool(v, forKey = KEY_TYPING)
        _settings.update { it.copy(typingQuestions = v) }
    }

    fun setPackRoundSize(size: Int) {
        val v = if (size == 0 || size == 10 || size == 20) size else 10
        defaults.setInteger(v.toLong(), forKey = KEY_PACK_ROUND)
        _settings.update { it.copy(packRoundSize = v) }
    }

    fun setReminderEnabled(v: Boolean) {
        defaults.setBool(v, forKey = KEY_REMINDER_ENABLED)
        _settings.update { it.copy(reminderEnabled = v) }
    }

    fun setReminderHour(hour: Int) {
        val v = hour.coerceIn(0, 23)
        defaults.setInteger(v.toLong(), forKey = KEY_REMINDER_HOUR)
        _settings.update { it.copy(reminderHour = v) }
    }

    fun setLastAutoBackupAt(ts: Long) {
        defaults.setDouble(ts.toDouble(), forKey = KEY_LAST_BACKUP)
        _settings.update { it.copy(lastAutoBackupAt = ts) }
    }

    companion object {
        private const val KEY_MODEL = "vb_model"
        private const val KEY_ONLINE_ENRICH = "vb_online_enrich"
        private const val KEY_AUTO_SAVE = "vb_auto_save"
        private const val KEY_AUTO_SPEAK = "vb_auto_speak"
        private const val KEY_SORT = "vb_sort"
        private const val KEY_SPEECH_RATE = "vb_speech_rate"
        private const val KEY_THEME = "vb_theme"
        private const val KEY_LANG = "vb_lang"
        private const val KEY_DAILY_GOAL = "vb_daily_goal"
        private const val KEY_SESSION_SIZE = "vb_session_size"
        private const val KEY_DAILY_NEW = "vb_daily_new"
        private const val KEY_TYPING = "vb_typing"
        private const val KEY_PACK_ROUND = "vb_pack_round"
        private const val KEY_REMINDER_ENABLED = "vb_reminder_enabled"
        private const val KEY_REMINDER_HOUR = "vb_reminder_hour"
        private const val KEY_LAST_BACKUP = "vb_last_backup"
    }
}
