package com.vocabolt.ui.platform

import com.snapword.app.data.remote.AllowedRemoteHosts
import com.snapword.app.data.remote.ModelCatalog
import com.snapword.app.domain.AppLanguage
import com.snapword.app.domain.SortMode
import com.snapword.app.domain.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import platform.Foundation.NSUserDefaults
import kotlin.random.Random

data class IosSettings(
    val hasApiKey: Boolean = false,
    val model: String = ModelCatalog.DEFAULT_MODEL,
    val onlineEnrichment: Boolean = false,
    val onlineConsentAsked: Boolean = false,
    val recallGateEnabled: Boolean = true,
    val recallGateIntroSeen: Boolean = false,
    val teacherMode: Boolean = false,
    val aiProxyEnabled: Boolean = false,
    val aiProxyNoticeSeen: Boolean = false,
    val aiProxyUrl: String = "",
    val hasAiProxySignIn: Boolean = false,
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
    val lastAutoBackupAt: Long = 0L,
    val recentStoryPlanKeys: List<String> = emptyList(),
    val syncDeviceId: String = "",
    val syncEnabled: Boolean = false,
    val syncAccountEmail: String = "",
    val lastSyncAt: Long = 0L,
    val syncFirstConfirmed: Boolean = false,
    val syncCachedChecksums: Map<String, String> = emptyMap()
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
        val hasConsentAsked = defaults.objectForKey(KEY_ONLINE_CONSENT_ASKED) != null
        val hasRecallGate = defaults.objectForKey(KEY_RECALL_GATE) != null
        val hasTyping = defaults.objectForKey(KEY_TYPING) != null
        val hasPackRound = defaults.objectForKey(KEY_PACK_ROUND) != null
        val hasRemHour = defaults.objectForKey(KEY_REMINDER_HOUR) != null

        val consentAsked = if (hasConsentAsked) {
            defaults.boolForKey(KEY_ONLINE_CONSENT_ASKED)
        } else {
            hasOnline || hasKey
        }
        val onlineEnabled = when {
            hasOnline -> defaults.boolForKey(KEY_ONLINE_ENRICH)
            consentAsked -> true
            else -> false
        }

        val storyKeys = defaults.stringForKey(KEY_RECENT_STORY_PLANS)
            ?.lines()
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?.takeLast(20)
            .orEmpty()

        val checksums = decodeStringMap(defaults.stringForKey(KEY_SYNC_CHECKSUMS))

        return IosSettings(
            hasApiKey = hasKey,
            model = model,
            onlineEnrichment = onlineEnabled,
            onlineConsentAsked = consentAsked,
            recallGateEnabled = if (hasRecallGate) defaults.boolForKey(KEY_RECALL_GATE) else true,
            recallGateIntroSeen = defaults.boolForKey(KEY_RECALL_INTRO_SEEN),
            teacherMode = defaults.boolForKey(KEY_TEACHER_MODE),
            aiProxyEnabled = defaults.boolForKey(KEY_AI_PROXY_ENABLED),
            aiProxyNoticeSeen = defaults.boolForKey(KEY_AI_PROXY_NOTICE_SEEN),
            aiProxyUrl = defaults.stringForKey(KEY_AI_PROXY_URL)?.trim().orEmpty(),
            hasAiProxySignIn = secretStore.hasAiProxyRefreshToken(),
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
                .let { if (it == 0 || it == 10 || it == 20 || it == 30) it else 10 },
            reminderEnabled = defaults.boolForKey(KEY_REMINDER_ENABLED),
            reminderHour = (if (hasRemHour) defaults.integerForKey(KEY_REMINDER_HOUR).toInt() else 20).coerceIn(0, 23),
            lastAutoBackupAt = defaults.doubleForKey(KEY_LAST_BACKUP).toLong(),
            recentStoryPlanKeys = storyKeys,
            syncDeviceId = defaults.stringForKey(KEY_SYNC_DEVICE_ID)?.trim().orEmpty(),
            syncEnabled = defaults.boolForKey(KEY_SYNC_ENABLED),
            syncAccountEmail = defaults.stringForKey(KEY_SYNC_EMAIL)?.trim().orEmpty(),
            lastSyncAt = defaults.doubleForKey(KEY_LAST_SYNC_AT).toLong(),
            syncFirstConfirmed = defaults.boolForKey(KEY_SYNC_FIRST_CONFIRMED),
            syncCachedChecksums = checksums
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

    fun completeOnlineConsent(allowOnline: Boolean) {
        defaults.setBool(true, forKey = KEY_ONLINE_CONSENT_ASKED)
        defaults.setBool(allowOnline, forKey = KEY_ONLINE_ENRICH)
        _settings.update { it.copy(onlineConsentAsked = true, onlineEnrichment = allowOnline) }
    }

    fun setOnlineEnrichment(v: Boolean) {
        defaults.setBool(true, forKey = KEY_ONLINE_CONSENT_ASKED)
        defaults.setBool(v, forKey = KEY_ONLINE_ENRICH)
        _settings.update { it.copy(onlineConsentAsked = true, onlineEnrichment = v) }
    }

    fun setRecallGateEnabled(v: Boolean) {
        defaults.setBool(v, forKey = KEY_RECALL_GATE)
        _settings.update { it.copy(recallGateEnabled = v) }
    }

    fun markRecallGateIntroSeen() {
        defaults.setBool(true, forKey = KEY_RECALL_INTRO_SEEN)
        _settings.update { it.copy(recallGateIntroSeen = true) }
    }

    fun setTeacherMode(v: Boolean) {
        defaults.setBool(v, forKey = KEY_TEACHER_MODE)
        _settings.update { it.copy(teacherMode = v) }
    }

    fun setAiProxyEnabled(v: Boolean) {
        defaults.setBool(v, forKey = KEY_AI_PROXY_ENABLED)
        _settings.update { it.copy(aiProxyEnabled = v) }
    }

    fun markAiProxyNoticeSeen() {
        defaults.setBool(true, forKey = KEY_AI_PROXY_NOTICE_SEEN)
        _settings.update { it.copy(aiProxyNoticeSeen = true) }
    }

    fun setAiProxyUrl(rawUrl: String): Result<String> {
        val clean = rawUrl.trim().trimEnd('/')
        if (clean.isNotEmpty()) {
            val check = runCatching { AllowedRemoteHosts.validateProxyUrl(clean) }
            if (check.isFailure) return Result.failure(check.exceptionOrNull()!!)
        }
        defaults.setObject(clean, forKey = KEY_AI_PROXY_URL)
        _settings.update { it.copy(aiProxyUrl = clean) }
        return Result.success(clean)
    }

    fun effectiveAiProxyUrl(infoPlistDefault: String): String =
        _settings.value.aiProxyUrl.ifBlank { infoPlistDefault }.trim().trimEnd('/')

    fun refreshAiProxySignIn() {
        _settings.update { it.copy(hasAiProxySignIn = secretStore.hasAiProxyRefreshToken()) }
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
        val v = if (size == 0 || size == 10 || size == 20 || size == 30) size else 10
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

    fun addRecentStoryPlanKey(key: String) {
        val clean = key.trim()
        if (clean.isEmpty()) return
        val updated = (_settings.value.recentStoryPlanKeys + clean).takeLast(20)
        defaults.setObject(updated.joinToString("\n"), forKey = KEY_RECENT_STORY_PLANS)
        _settings.update { it.copy(recentStoryPlanKeys = updated) }
    }

    fun getOrCreateSyncDeviceId(): String {
        val existing = _settings.value.syncDeviceId.trim()
        if (existing.isNotEmpty()) return existing
        val hexChars = "0123456789abcdef"
        val bytes = Random.nextBytes(6)
        val suffix = buildString(12) {
            for (b in bytes) {
                val v = b.toInt() and 0xFF
                append(hexChars[v ushr 4])
                append(hexChars[v and 0x0F])
            }
        }
        val generated = "ios-$suffix"
        defaults.setObject(generated, forKey = KEY_SYNC_DEVICE_ID)
        _settings.update { it.copy(syncDeviceId = generated) }
        return generated
    }

    fun setSyncConnected(email: String) {
        val clean = email.trim()
        defaults.setBool(true, forKey = KEY_SYNC_ENABLED)
        defaults.setObject(clean, forKey = KEY_SYNC_EMAIL)
        _settings.update { it.copy(syncEnabled = true, syncAccountEmail = clean) }
    }

    fun setSyncDisconnected() {
        defaults.setBool(false, forKey = KEY_SYNC_ENABLED)
        defaults.setObject("", forKey = KEY_SYNC_EMAIL)
        defaults.setBool(false, forKey = KEY_SYNC_FIRST_CONFIRMED)
        defaults.removeObjectForKey(KEY_SYNC_CHECKSUMS)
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
        defaults.setDouble(at.toDouble(), forKey = KEY_LAST_SYNC_AT)
        defaults.setObject(encodeStringMap(checksums), forKey = KEY_SYNC_CHECKSUMS)
        _settings.update { it.copy(lastSyncAt = at, syncCachedChecksums = checksums) }
    }

    fun setSyncFirstConfirmed(confirmed: Boolean) {
        defaults.setBool(confirmed, forKey = KEY_SYNC_FIRST_CONFIRMED)
        _settings.update { it.copy(syncFirstConfirmed = confirmed) }
    }

    private fun encodeStringMap(map: Map<String, String>): String {
        if (map.isEmpty()) return ""
        return JsonObject(map.mapValues { (_, v) -> JsonPrimitive(v) }).toString()
    }

    private fun decodeStringMap(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = Json.parseToJsonElement(raw).jsonObject
            val out = LinkedHashMap<String, String>()
            for ((k, v) in obj) {
                val str = v.jsonPrimitive.contentOrNull
                if (str != null) out[k] = str
            }
            out
        }.getOrDefault(emptyMap())
    }

    companion object {
        private const val KEY_MODEL = "vb_model"
        private const val KEY_ONLINE_ENRICH = "vb_online_enrich"
        private const val KEY_ONLINE_CONSENT_ASKED = "vb_online_consent_asked"
        private const val KEY_RECALL_GATE = "vb_recall_gate"
        private const val KEY_RECALL_INTRO_SEEN = "vb_recall_intro_seen"
        private const val KEY_TEACHER_MODE = "vb_teacher_mode"
        private const val KEY_AI_PROXY_ENABLED = "vb_ai_proxy_enabled"
        private const val KEY_AI_PROXY_NOTICE_SEEN = "vb_ai_proxy_notice_seen"
        private const val KEY_AI_PROXY_URL = "vb_ai_proxy_url"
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
        private const val KEY_RECENT_STORY_PLANS = "vb_recent_story_plans"
        private const val KEY_SYNC_DEVICE_ID = "vb_sync_device_id"
        private const val KEY_SYNC_ENABLED = "vb_sync_enabled"
        private const val KEY_SYNC_EMAIL = "vb_sync_email"
        private const val KEY_LAST_SYNC_AT = "vb_last_sync_at"
        private const val KEY_SYNC_FIRST_CONFIRMED = "vb_sync_first_confirmed"
        private const val KEY_SYNC_CHECKSUMS = "vb_sync_checksums"
    }
}
