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
    val onlineEnrichment: Boolean = false,
    val onlineConsentAsked: Boolean = false,
    val autoSave: Boolean = true,
    val autoSpeak: Boolean = false,
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 20,
    val sortMode: SortMode = SortMode.RECENT,
    val flashReverse: Boolean = false,
    val speechRate: Float = 0.9f,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dailyGoal: Int = 10,
    val freeBannerDismissed: Boolean = false,
    val sessionSize: Int = 12,
    val dailyNewLimit: Int = 0,
    val pausedPromptHandled: Boolean = false,
    val typingQuestions: Boolean = true,
    val backupFolder: String = "",
    val lastBackupAt: Long = 0L,
    val backupError: String = "",
    val mlKitOfflineTranslate: Boolean = false,
    val packRoundSize: Int = 10,
    val appLanguage: com.snapword.app.domain.AppLanguage = com.snapword.app.domain.AppLanguage.SYSTEM,
    val recallGateEnabled: Boolean = true,
    val recallGateIntroSeen: Boolean = false,
    val teacherMode: Boolean = false,
    val legacyBestStreak: Int = 0,
    val streakRuleNoticeSeen: Boolean = false,
    val recentStoryPlanKeys: List<String> = emptyList(),
    val syncDeviceId: String = "",
    val syncEnabled: Boolean = false,
    val syncAccountEmail: String = "",
    val lastSyncAt: Long = 0L,
    val syncFirstConfirmed: Boolean = false,
    val syncCachedChecksums: Map<String, String> = emptyMap(),
    val aiProxyEnabled: Boolean = false,
    val aiProxyNoticeSeen: Boolean = false,
    val aiProxyUrl: String = "",
    val hasAiProxySignIn: Boolean = false,
    val onboardingSeen: Boolean = false
) {
    val effectiveOnlineEnrichment: Boolean get() = onlineConsentAsked && onlineEnrichment
}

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

        val storyKeysRaw = sp.getString(KEY_RECENT_STORY_PLANS, "").orEmpty()
        val recentStoryKeys = storyKeysRaw.lines().map { it.trim() }.filter { it.isNotEmpty() }.takeLast(20)
        val checksumsRaw = sp.getString(KEY_SYNC_CHECKSUMS, "").orEmpty()
        val checksums = if (checksumsRaw.isBlank()) {
            emptyMap()
        } else {
            runCatching {
                kotlinx.serialization.json.Json.decodeFromString<Map<String, String>>(checksumsRaw)
            }.getOrDefault(emptyMap())
        }

        return AppSettings(
            hasApiKey = secretStore.hasStoredKey(),
            apiKeyError = secretStore.hasDecryptError(),
            apiKeyMemoryOnly = secretStore.isMemoryOnly(),
            model = model,
            onlineEnrichment = sp.getBoolean(KEY_ONLINE_ENRICHMENT, false),
            onlineConsentAsked = sp.getBoolean(KEY_ONLINE_CONSENT_ASKED, false),
            autoSave = sp.getBoolean(KEY_AUTO_SAVE, true),
            autoSpeak = sp.getBoolean(KEY_AUTO_SPEAK, false),
            reminderEnabled = sp.getBoolean(KEY_REMINDER_ENABLED, false),
            reminderHour = sp.getInt(KEY_REMINDER_HOUR, 20).coerceIn(0, 23),
            sortMode = sortMode,
            flashReverse = sp.getBoolean(KEY_FLASH_REVERSE, false),
            speechRate = sp.getFloat(KEY_SPEECH_RATE, 0.9f).coerceIn(0.6f, 1.4f),
            themeMode = themeMode,
            dailyGoal = sp.getInt(KEY_DAILY_GOAL, 10).coerceIn(5, 50),
            freeBannerDismissed = sp.getBoolean(KEY_FREE_BANNER_DISMISSED, false),
            sessionSize = sp.getInt(KEY_SESSION_SIZE, 12).coerceIn(6, 30),
            dailyNewLimit = sp.getInt(KEY_DAILY_NEW_LIMIT, 0).coerceIn(0, 50),
            pausedPromptHandled = sp.getBoolean(KEY_PAUSED_PROMPT_HANDLED, false),
            typingQuestions = sp.getBoolean(KEY_TYPING_QUESTIONS, true),
            backupFolder = sp.getString(KEY_BACKUP_FOLDER, "").orEmpty(),
            lastBackupAt = sp.getLong(KEY_LAST_BACKUP_AT, 0L),
            backupError = sp.getString(KEY_BACKUP_ERROR, "").orEmpty(),
            mlKitOfflineTranslate = sp.getBoolean(KEY_MLKIT_OFFLINE_TRANSLATE, false),
            packRoundSize = sp.getInt(KEY_PACK_ROUND_SIZE, 10).let { if (it == 0 || it == 10 || it == 20 || it == 30) it else 10 },
            appLanguage = com.snapword.app.domain.AppLanguage.fromCode(sp.getString(KEY_APP_LANGUAGE, null)),
            recallGateEnabled = sp.getBoolean(KEY_RECALL_GATE_ENABLED, true),
            recallGateIntroSeen = sp.getBoolean(KEY_RECALL_GATE_INTRO_SEEN, false),
            teacherMode = sp.getBoolean(KEY_TEACHER_MODE, false),
            legacyBestStreak = sp.getInt(KEY_LEGACY_BEST_STREAK, 0).coerceAtLeast(0),
            streakRuleNoticeSeen = sp.getBoolean(KEY_STREAK_RULE_NOTICE_SEEN, false),
            recentStoryPlanKeys = recentStoryKeys,
            syncDeviceId = sp.getString(KEY_SYNC_DEVICE_ID, "").orEmpty(),
            syncEnabled = sp.getBoolean(KEY_SYNC_ENABLED, false),
            syncAccountEmail = sp.getString(KEY_SYNC_EMAIL, "").orEmpty(),
            lastSyncAt = sp.getLong(KEY_LAST_SYNC_AT, 0L),
            syncFirstConfirmed = sp.getBoolean(KEY_SYNC_FIRST_CONFIRMED, false),
            syncCachedChecksums = checksums,
            aiProxyEnabled = sp.getBoolean(KEY_AI_PROXY_ENABLED, false),
            aiProxyNoticeSeen = sp.getBoolean(KEY_AI_PROXY_NOTICE_SEEN, false),
            aiProxyUrl = sp.getString(KEY_AI_PROXY_URL, "").orEmpty(),
            hasAiProxySignIn = secretStore.getAiProxyIdToken().isNotBlank(),
            onboardingSeen = sp.getBoolean(KEY_ONBOARDING_SEEN, false)
        )
    }

    fun getApiKey(): String {
        val key = secretStore.getApiKey()
        if (secretStore.hasDecryptError()) {
            _settings.update { it.copy(apiKeyError = true) }
        }
        return key
    }

    fun getMaskedApiKeyHint(): String {
        val key = secretStore.getApiKey().trim()
        return if (key.length >= 4) "••••${key.takeLast(4)}" else if (key.isNotEmpty()) "••••" else ""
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

    fun setOnlineConsent(allow: Boolean) {
        sp.edit()
            .putBoolean(KEY_ONLINE_CONSENT_ASKED, true)
            .putBoolean(KEY_ONLINE_ENRICHMENT, allow)
            .apply()
        _settings.update { it.copy(onlineConsentAsked = true, onlineEnrichment = allow) }
    }

    fun setOnlineEnrichment(v: Boolean) {
        sp.edit()
            .putBoolean(KEY_ONLINE_CONSENT_ASKED, true)
            .putBoolean(KEY_ONLINE_ENRICHMENT, v)
            .apply()
        _settings.update { it.copy(onlineConsentAsked = true, onlineEnrichment = v) }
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

    fun setSessionSize(size: Int) {
        val clamped = size.coerceIn(6, 30)
        sp.edit().putInt(KEY_SESSION_SIZE, clamped).apply()
        _settings.update { it.copy(sessionSize = clamped) }
    }

    fun setDailyNewLimit(count: Int) {
        val clamped = count.coerceIn(0, 50)
        sp.edit().putInt(KEY_DAILY_NEW_LIMIT, clamped).apply()
        _settings.update { it.copy(dailyNewLimit = clamped) }
    }

    fun setPausedPromptHandled(handled: Boolean) {
        sp.edit().putBoolean(KEY_PAUSED_PROMPT_HANDLED, handled).apply()
        _settings.update { it.copy(pausedPromptHandled = handled) }
    }

    fun setTypingQuestions(v: Boolean) {
        sp.edit().putBoolean(KEY_TYPING_QUESTIONS, v).apply()
        _settings.update { it.copy(typingQuestions = v) }
    }

    /** Boş metin otomatik yedeği kapatır. */
    fun setBackupFolder(uri: String) {
        sp.edit().putString(KEY_BACKUP_FOLDER, uri).remove(KEY_BACKUP_ERROR).apply()
        _settings.update { it.copy(backupFolder = uri, backupError = "") }
    }

    fun setBackupSuccess(at: Long) {
        sp.edit().putLong(KEY_LAST_BACKUP_AT, at).remove(KEY_BACKUP_ERROR).apply()
        _settings.update { it.copy(lastBackupAt = at, backupError = "") }
    }

    fun setBackupError(message: String) {
        sp.edit().putString(KEY_BACKUP_ERROR, message).apply()
        _settings.update { it.copy(backupError = message) }
    }

    fun setMlKitOfflineTranslate(enabled: Boolean) {
        sp.edit().putBoolean(KEY_MLKIT_OFFLINE_TRANSLATE, enabled).apply()
        _settings.update { it.copy(mlKitOfflineTranslate = enabled) }
    }

    fun setPackRoundSize(size: Int) {
        val valid = if (size == 0 || size == 10 || size == 20 || size == 30) size else 10
        sp.edit().putInt(KEY_PACK_ROUND_SIZE, valid).apply()
        _settings.update { it.copy(packRoundSize = valid) }
    }

    fun setAppLanguage(language: com.snapword.app.domain.AppLanguage) {
        sp.edit().putString(KEY_APP_LANGUAGE, language.code).apply()
        _settings.update { it.copy(appLanguage = language) }
    }

    fun setRecallGateEnabled(enabled: Boolean) {
        sp.edit().putBoolean(KEY_RECALL_GATE_ENABLED, enabled).apply()
        _settings.update { it.copy(recallGateEnabled = enabled) }
    }

    fun setRecallGateIntroSeen(seen: Boolean) {
        sp.edit().putBoolean(KEY_RECALL_GATE_INTRO_SEEN, seen).apply()
        _settings.update { it.copy(recallGateIntroSeen = seen) }
    }

    fun setTeacherMode(enabled: Boolean) {
        sp.edit().putBoolean(KEY_TEACHER_MODE, enabled).apply()
        _settings.update { it.copy(teacherMode = enabled) }
    }

    fun setLegacyBestStreak(best: Int) {
        val safe = maxOf(best, _settings.value.legacyBestStreak).coerceAtLeast(0)
        sp.edit().putInt(KEY_LEGACY_BEST_STREAK, safe).apply()
        _settings.update { it.copy(legacyBestStreak = safe) }
    }

    fun setStreakRuleNoticeSeen(seen: Boolean) {
        sp.edit().putBoolean(KEY_STREAK_RULE_NOTICE_SEEN, seen).apply()
        _settings.update { it.copy(streakRuleNoticeSeen = seen) }
    }

    fun addRecentStoryPlanKey(key: String) {
        val clean = key.trim()
        if (clean.isEmpty()) return
        val updated = (_settings.value.recentStoryPlanKeys + clean).takeLast(20)
        sp.edit().putString(KEY_RECENT_STORY_PLANS, updated.joinToString("\n")).apply()
        _settings.update { it.copy(recentStoryPlanKeys = updated) }
    }

    fun getOrCreateSyncDeviceId(): String {
        val current = _settings.value.syncDeviceId.trim()
        if (current.isNotEmpty()) return current
        val bytes = ByteArray(6)
        java.security.SecureRandom().nextBytes(bytes)
        val generated = "and-" + bytes.joinToString("") { "%02x".format(it) }
        sp.edit().putString(KEY_SYNC_DEVICE_ID, generated).apply()
        _settings.update { it.copy(syncDeviceId = generated) }
        return generated
    }

    fun setSyncConnected(email: String) {
        val clean = email.trim()
        sp.edit()
            .putBoolean(KEY_SYNC_ENABLED, true)
            .putString(KEY_SYNC_EMAIL, clean)
            .apply()
        _settings.update { it.copy(syncEnabled = true, syncAccountEmail = clean) }
    }

    fun setSyncDisconnected() {
        sp.edit()
            .putBoolean(KEY_SYNC_ENABLED, false)
            .putString(KEY_SYNC_EMAIL, "")
            .putBoolean(KEY_SYNC_FIRST_CONFIRMED, false)
            .remove(KEY_SYNC_CHECKSUMS)
            .apply()
        _settings.update {
            it.copy(
                syncEnabled = false,
                syncAccountEmail = "",
                syncFirstConfirmed = false,
                syncCachedChecksums = emptyMap()
            )
        }
    }

    fun setLastSyncSuccess(at: Long, checksums: Map<String, String>) {
        val encoded = runCatching {
            kotlinx.serialization.json.Json.encodeToString(
                kotlinx.serialization.serializer<Map<String, String>>(),
                checksums
            )
        }.getOrDefault("")
        sp.edit()
            .putLong(KEY_LAST_SYNC_AT, at)
            .putString(KEY_SYNC_CHECKSUMS, encoded)
            .apply()
        _settings.update { it.copy(lastSyncAt = at, syncCachedChecksums = checksums) }
    }

    fun setSyncFirstConfirmed(confirmed: Boolean) {
        sp.edit().putBoolean(KEY_SYNC_FIRST_CONFIRMED, confirmed).apply()
        _settings.update { it.copy(syncFirstConfirmed = confirmed) }
    }

    fun setAiProxyEnabled(enabled: Boolean) {
        sp.edit().putBoolean(KEY_AI_PROXY_ENABLED, enabled).apply()
        _settings.update { it.copy(aiProxyEnabled = enabled) }
    }

    fun setAiProxyNoticeSeen(seen: Boolean) {
        sp.edit().putBoolean(KEY_AI_PROXY_NOTICE_SEEN, seen).apply()
        _settings.update { it.copy(aiProxyNoticeSeen = seen) }
    }

    fun setAiProxyUrl(rawUrl: String): Result<String> {
        val clean = rawUrl.trim().trimEnd('/')
        if (clean.isNotEmpty()) {
            val check = runCatching { com.snapword.app.data.remote.AllowedRemoteHosts.validateProxyUrl(clean) }
            if (check.isFailure) return Result.failure(check.exceptionOrNull()!!)
        }
        sp.edit().putString(KEY_AI_PROXY_URL, clean).apply()
        _settings.update { it.copy(aiProxyUrl = clean) }
        return Result.success(clean)
    }

    fun effectiveAiProxyUrl(defaultFromBuild: String): String =
        _settings.value.aiProxyUrl.ifBlank { defaultFromBuild }.trim().trimEnd('/')

    fun refreshAiProxyAuthState() {
        _settings.update { it.copy(hasAiProxySignIn = secretStore.getAiProxyIdToken().isNotBlank()) }
    }

    fun setOnboardingSeen(seen: Boolean) {
        sp.edit().putBoolean(KEY_ONBOARDING_SEEN, seen).apply()
        _settings.update { it.copy(onboardingSeen = seen) }
    }

    companion object {
        const val PREF_NAME = "snapword_prefs"
        private const val KEY_MODEL = "gemini_model"
        private const val KEY_ONLINE_ENRICHMENT = "online_enrichment"
        private const val KEY_ONLINE_CONSENT_ASKED = "online_consent_asked"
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
        private const val KEY_SESSION_SIZE = "session_size"
        private const val KEY_DAILY_NEW_LIMIT = "daily_new_limit"
        private const val KEY_PAUSED_PROMPT_HANDLED = "paused_prompt_handled"
        private const val KEY_TYPING_QUESTIONS = "typing_questions"
        private const val KEY_BACKUP_FOLDER = "backup_folder"
        private const val KEY_LAST_BACKUP_AT = "last_backup_at"
        private const val KEY_BACKUP_ERROR = "backup_error"
        private const val KEY_MLKIT_OFFLINE_TRANSLATE = "mlkit_offline_translate"
        private const val KEY_PACK_ROUND_SIZE = "pack_round_size"
        private const val KEY_APP_LANGUAGE = "app_language"
        private const val KEY_RECALL_GATE_ENABLED = "recall_gate_enabled"
        private const val KEY_RECALL_GATE_INTRO_SEEN = "recall_gate_intro_seen"
        private const val KEY_TEACHER_MODE = "teacher_mode"
        private const val KEY_LEGACY_BEST_STREAK = "legacy_best_streak"
        private const val KEY_STREAK_RULE_NOTICE_SEEN = "streak_rule_notice_seen"
        private const val KEY_RECENT_STORY_PLANS = "recent_story_plans"
        private const val KEY_SYNC_DEVICE_ID = "sync_device_id"
        private const val KEY_SYNC_ENABLED = "sync_enabled"
        private const val KEY_SYNC_EMAIL = "sync_email"
        private const val KEY_LAST_SYNC_AT = "last_sync_at"
        private const val KEY_SYNC_FIRST_CONFIRMED = "sync_first_confirmed"
        private const val KEY_SYNC_CHECKSUMS = "sync_checksums"
        private const val KEY_AI_PROXY_ENABLED = "ai_proxy_enabled"
        private const val KEY_AI_PROXY_NOTICE_SEEN = "ai_proxy_notice_seen"
        private const val KEY_AI_PROXY_URL = "ai_proxy_url"
        private const val KEY_ONBOARDING_SEEN = "onboarding_seen"

        const val DEFAULT_MODEL = com.snapword.app.data.remote.ModelCatalog.DEFAULT_MODEL
        val SUGGESTED_MODELS = com.snapword.app.data.remote.ModelCatalog.SUGGESTED_MODELS
        val FALLBACK_MODELS = com.snapword.app.data.remote.ModelCatalog.FALLBACK_MODELS

        private val DEPRECATED_MODELS = com.snapword.app.data.remote.ModelCatalog.DEPRECATED_MODELS
    }
}
