package com.vocabolt.desktop.data

import com.snapword.app.data.remote.ModelCatalog
import com.snapword.app.domain.SortMode
import com.snapword.app.domain.ThemeMode
import com.vocabolt.desktop.platform.HotkeySpec
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

@Serializable
private data class DesktopPrefsDto(
    val model: String = ModelCatalog.DEFAULT_MODEL,
    val onlineEnrichment: Boolean = false,
    val onlineConsentAsked: Boolean = false,
    val autoSave: Boolean = true,
    val autoSpeak: Boolean = false,
    val sortMode: String = SortMode.RECENT.name,
    val speechRate: Float = 0.9f,
    val themeMode: String = ThemeMode.SYSTEM.name,
    val dailyGoal: Int = 10,
    val sessionSize: Int = 12,
    val dailyNewLimit: Int = 0,
    val pausedPromptHandled: Boolean = false,
    val typingQuestions: Boolean = true,
    val backupFolder: String = "",
    val lastBackupAt: Long = 0L,
    val backupError: String = "",
    val hotkeySpec: String = HotkeySpec.DEFAULT,
    val writeHotkeySpec: String = HotkeySpec.DEFAULT_WRITE,
    val launchOnStartup: Boolean = false,
    val trayNoticeShown: Boolean = false,
    val packRoundSize: Int = 10,
    val appLanguage: String = com.snapword.app.domain.AppLanguage.SYSTEM.code,
    val recallGateEnabled: Boolean = true,
    val selectionBoltEnabled: Boolean = false,
    val recallGateIntroSeen: Boolean = false,
    val teacherMode: Boolean = false,
    val legacyBestStreak: Int = 0,
    val streakRuleNoticeSeen: Boolean = false,
    val recentStoryPlanKeys: List<String> = emptyList(),
    val miniCardEnabled: Boolean = false,
    val miniCardAlwaysOnTop: Boolean = true,
    val miniCardX: Int = -1,
    val miniCardY: Int = -1,
    val syncDeviceId: String = "",
    val syncEnabled: Boolean = false,
    val syncAccountEmail: String = "",
    val lastSyncAt: Long = 0L,
    val syncFirstConfirmed: Boolean = false,
    val syncCachedChecksums: Map<String, String> = emptyMap(),
    val aiProxyEnabled: Boolean = false,
    val aiProxyNoticeSeen: Boolean = false,
    val aiProxyUrl: String = "",
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 20,
    val lastReminderDate: String = "",
    val browserBridgeEnabled: Boolean = false,
    val onboardingSeen: Boolean = false,
    val customOAuthClientId: String = ""
)

data class DesktopSettings(
    val hasApiKey: Boolean = false,
    val apiKeyError: Boolean = false,
    val apiKeyMemoryOnly: Boolean = false,
    val model: String = ModelCatalog.DEFAULT_MODEL,
    val onlineEnrichment: Boolean = false,
    val onlineConsentAsked: Boolean = false,
    val autoSave: Boolean = true,
    val autoSpeak: Boolean = false,
    val sortMode: SortMode = SortMode.RECENT,
    val speechRate: Float = 0.9f,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dailyGoal: Int = 10,
    val sessionSize: Int = 12,
    val dailyNewLimit: Int = 0,
    val pausedPromptHandled: Boolean = false,
    val typingQuestions: Boolean = true,
    val backupFolder: String = "",
    val lastBackupAt: Long = 0L,
    val backupError: String = "",
    val hotkeySpec: String = HotkeySpec.DEFAULT,
    val writeHotkeySpec: String = HotkeySpec.DEFAULT_WRITE,
    val launchOnStartup: Boolean = false,
    val trayNoticeShown: Boolean = false,
    val packRoundSize: Int = 10,
    val appLanguage: com.snapword.app.domain.AppLanguage = com.snapword.app.domain.AppLanguage.SYSTEM,
    val recallGateEnabled: Boolean = true,
    val selectionBoltEnabled: Boolean = false,
    val recallGateIntroSeen: Boolean = false,
    val teacherMode: Boolean = false,
    val legacyBestStreak: Int = 0,
    val streakRuleNoticeSeen: Boolean = false,
    val recentStoryPlanKeys: List<String> = emptyList(),
    val miniCardEnabled: Boolean = false,
    val miniCardAlwaysOnTop: Boolean = true,
    val miniCardX: Int = -1,
    val miniCardY: Int = -1,
    val syncDeviceId: String = "",
    val syncEnabled: Boolean = false,
    val syncAccountEmail: String = "",
    val lastSyncAt: Long = 0L,
    val syncFirstConfirmed: Boolean = false,
    val syncCachedChecksums: Map<String, String> = emptyMap(),
    val aiProxyEnabled: Boolean = false,
    val aiProxyNoticeSeen: Boolean = false,
    val aiProxyUrl: String = "",
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 20,
    val lastReminderDate: String = "",
    val browserBridgeEnabled: Boolean = false,
    val onboardingSeen: Boolean = false,
    val customOAuthClientId: String = ""
) {
    val effectiveOnlineEnrichment: Boolean get() = onlineConsentAsked && onlineEnrichment
}

class DesktopPrefsStore(
    private val settingsFile: File,
    private val secretStore: DesktopSecretStore
) {
    private val json = Json {
        prettyPrint = true
        encodeDefaults = true
        ignoreUnknownKeys = true
    }
    private val lock = Any()

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<DesktopSettings> = _settings.asStateFlow()

    private fun loadSettings(): DesktopSettings {
        val dto = runCatching {
            if (settingsFile.exists()) {
                json.decodeFromString<DesktopPrefsDto>(settingsFile.readText(Charsets.UTF_8))
            } else {
                DesktopPrefsDto()
            }
        }.getOrDefault(DesktopPrefsDto())

        val rawModel = dto.model.trim()
        val migratedModel = if (rawModel.isEmpty() || rawModel in ModelCatalog.DEPRECATED_MODELS) {
            ModelCatalog.DEFAULT_MODEL
        } else {
            rawModel
        }
        val sortMode = runCatching { SortMode.valueOf(dto.sortMode) }.getOrDefault(SortMode.RECENT)
        val themeMode = runCatching { ThemeMode.valueOf(dto.themeMode) }.getOrDefault(ThemeMode.SYSTEM)
        val parsedHotkey = HotkeySpec.parse(dto.hotkeySpec)?.takeIf { !it.isBlocked() }?.format()
            ?: HotkeySpec.DEFAULT
        val parsedWriteHotkey = HotkeySpec.parse(dto.writeHotkeySpec)
            ?.takeIf { !it.isBlocked() && it.format() != parsedHotkey }
            ?.format()
            ?: HotkeySpec.DEFAULT_WRITE.takeIf { it != parsedHotkey }
            ?: "Ctrl+Shift+W"

        val loaded = DesktopSettings(
            hasApiKey = secretStore.hasStoredKey(),
            apiKeyError = secretStore.hasDecryptError(),
            apiKeyMemoryOnly = secretStore.isMemoryOnly(),
            model = migratedModel,
            onlineEnrichment = dto.onlineEnrichment,
            onlineConsentAsked = dto.onlineConsentAsked,
            autoSave = dto.autoSave,
            autoSpeak = dto.autoSpeak,
            sortMode = sortMode,
            speechRate = dto.speechRate.coerceIn(0.6f, 1.4f),
            themeMode = themeMode,
            dailyGoal = dto.dailyGoal.coerceIn(5, 50),
            sessionSize = dto.sessionSize.coerceIn(6, 30),
            dailyNewLimit = dto.dailyNewLimit.coerceIn(0, 50),
            pausedPromptHandled = dto.pausedPromptHandled,
            typingQuestions = dto.typingQuestions,
            backupFolder = dto.backupFolder,
            lastBackupAt = dto.lastBackupAt,
            backupError = dto.backupError,
            hotkeySpec = parsedHotkey,
            writeHotkeySpec = parsedWriteHotkey,
            launchOnStartup = dto.launchOnStartup,
            trayNoticeShown = dto.trayNoticeShown,
            packRoundSize = if (dto.packRoundSize == 0 || dto.packRoundSize == 10 || dto.packRoundSize == 20 || dto.packRoundSize == 30) dto.packRoundSize else 10,
            appLanguage = com.snapword.app.domain.AppLanguage.fromCode(dto.appLanguage),
            recallGateEnabled = dto.recallGateEnabled,
            selectionBoltEnabled = dto.selectionBoltEnabled,
            recallGateIntroSeen = dto.recallGateIntroSeen,
            teacherMode = dto.teacherMode,
            legacyBestStreak = dto.legacyBestStreak.coerceAtLeast(0),
            streakRuleNoticeSeen = dto.streakRuleNoticeSeen,
            recentStoryPlanKeys = dto.recentStoryPlanKeys.takeLast(20),
            miniCardEnabled = dto.miniCardEnabled,
            miniCardAlwaysOnTop = dto.miniCardAlwaysOnTop,
            miniCardX = dto.miniCardX,
            miniCardY = dto.miniCardY,
            syncDeviceId = dto.syncDeviceId,
            syncEnabled = dto.syncEnabled,
            syncAccountEmail = dto.syncAccountEmail,
            lastSyncAt = dto.lastSyncAt,
            syncFirstConfirmed = dto.syncFirstConfirmed,
            syncCachedChecksums = dto.syncCachedChecksums,
            aiProxyEnabled = dto.aiProxyEnabled,
            aiProxyNoticeSeen = dto.aiProxyNoticeSeen,
            aiProxyUrl = dto.aiProxyUrl.trim(),
            reminderEnabled = dto.reminderEnabled,
            reminderHour = dto.reminderHour.coerceIn(0, 23),
            lastReminderDate = dto.lastReminderDate,
            browserBridgeEnabled = dto.browserBridgeEnabled,
            onboardingSeen = dto.onboardingSeen,
            customOAuthClientId = dto.customOAuthClientId.trim()
        )

        if (migratedModel != rawModel && settingsFile.exists()) {
            persist(loaded)
        }
        return loaded
    }

    private fun updateAndPersist(transform: (DesktopSettings) -> DesktopSettings) {
        synchronized(lock) {
            val next = transform(_settings.value)
            _settings.value = next
            persist(next)
        }
    }

    private fun persist(s: DesktopSettings) {
        val dto = DesktopPrefsDto(
            model = s.model,
            onlineEnrichment = s.onlineEnrichment,
            onlineConsentAsked = s.onlineConsentAsked,
            autoSave = s.autoSave,
            autoSpeak = s.autoSpeak,
            sortMode = s.sortMode.name,
            speechRate = s.speechRate,
            themeMode = s.themeMode.name,
            dailyGoal = s.dailyGoal,
            sessionSize = s.sessionSize,
            dailyNewLimit = s.dailyNewLimit,
            pausedPromptHandled = s.pausedPromptHandled,
            typingQuestions = s.typingQuestions,
            backupFolder = s.backupFolder,
            lastBackupAt = s.lastBackupAt,
            backupError = s.backupError,
            hotkeySpec = s.hotkeySpec,
            writeHotkeySpec = s.writeHotkeySpec,
            launchOnStartup = s.launchOnStartup,
            trayNoticeShown = s.trayNoticeShown,
            packRoundSize = s.packRoundSize,
            appLanguage = s.appLanguage.code,
            recallGateEnabled = s.recallGateEnabled,
            selectionBoltEnabled = s.selectionBoltEnabled,
            recallGateIntroSeen = s.recallGateIntroSeen,
            teacherMode = s.teacherMode,
            legacyBestStreak = s.legacyBestStreak,
            streakRuleNoticeSeen = s.streakRuleNoticeSeen,
            recentStoryPlanKeys = s.recentStoryPlanKeys.takeLast(20),
            miniCardEnabled = s.miniCardEnabled,
            miniCardAlwaysOnTop = s.miniCardAlwaysOnTop,
            miniCardX = s.miniCardX,
            miniCardY = s.miniCardY,
            syncDeviceId = s.syncDeviceId,
            syncEnabled = s.syncEnabled,
            syncAccountEmail = s.syncAccountEmail,
            lastSyncAt = s.lastSyncAt,
            syncFirstConfirmed = s.syncFirstConfirmed,
            syncCachedChecksums = s.syncCachedChecksums,
            aiProxyEnabled = s.aiProxyEnabled,
            aiProxyNoticeSeen = s.aiProxyNoticeSeen,
            aiProxyUrl = s.aiProxyUrl.trim(),
            reminderEnabled = s.reminderEnabled,
            reminderHour = s.reminderHour.coerceIn(0, 23),
            lastReminderDate = s.lastReminderDate,
            browserBridgeEnabled = s.browserBridgeEnabled,
            onboardingSeen = s.onboardingSeen,
            customOAuthClientId = s.customOAuthClientId.trim()
        )
        runCatching {
            settingsFile.parentFile?.mkdirs()
            val tmp = File(settingsFile.parentFile, "${settingsFile.name}.tmp")
            tmp.writeText(json.encodeToString(dto), Charsets.UTF_8)
            try {
                Files.move(
                    tmp.toPath(),
                    settingsFile.toPath(),
                    StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING
                )
            } catch (_: Exception) {
                Files.move(tmp.toPath(), settingsFile.toPath(), StandardCopyOption.REPLACE_EXISTING)
            }
        }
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
    fun setModel(model: String) = updateAndPersist {
        it.copy(model = model.trim().ifEmpty { ModelCatalog.DEFAULT_MODEL })
    }
    fun setOnlineConsent(allow: Boolean) = updateAndPersist {
        it.copy(onlineConsentAsked = true, onlineEnrichment = allow)
    }
    fun setOnlineEnrichment(v: Boolean) = updateAndPersist {
        it.copy(onlineConsentAsked = true, onlineEnrichment = v)
    }
    fun setAutoSave(v: Boolean) = updateAndPersist { it.copy(autoSave = v) }
    fun setAutoSpeak(v: Boolean) = updateAndPersist { it.copy(autoSpeak = v) }
    fun setSortMode(mode: SortMode) = updateAndPersist { it.copy(sortMode = mode) }
    fun setSpeechRate(rate: Float) = updateAndPersist { it.copy(speechRate = rate.coerceIn(0.6f, 1.4f)) }
    fun setThemeMode(mode: ThemeMode) = updateAndPersist { it.copy(themeMode = mode) }
    fun setDailyGoal(goal: Int) = updateAndPersist { it.copy(dailyGoal = goal.coerceIn(5, 50)) }
    fun setSessionSize(size: Int) = updateAndPersist { it.copy(sessionSize = size.coerceIn(6, 30)) }
    fun setDailyNewLimit(count: Int) = updateAndPersist { it.copy(dailyNewLimit = count.coerceIn(0, 50)) }
    fun setPausedPromptHandled(handled: Boolean) = updateAndPersist { it.copy(pausedPromptHandled = handled) }
    fun setTypingQuestions(v: Boolean) = updateAndPersist { it.copy(typingQuestions = v) }
    fun setBackupFolder(path: String) = updateAndPersist { it.copy(backupFolder = path, backupError = "") }
    fun setBackupSuccess(at: Long) = updateAndPersist { it.copy(lastBackupAt = at, backupError = "") }
    fun setBackupError(message: String) = updateAndPersist { it.copy(backupError = message) }
    fun setHotkeySpec(spec: String) = updateAndPersist { it.copy(hotkeySpec = spec) }
    fun setWriteHotkeySpec(spec: String) = updateAndPersist { it.copy(writeHotkeySpec = spec) }
    fun setLaunchOnStartup(v: Boolean) = updateAndPersist { it.copy(launchOnStartup = v) }
    fun setTrayNoticeShown(v: Boolean) = updateAndPersist { it.copy(trayNoticeShown = v) }
    fun setPackRoundSize(size: Int) = updateAndPersist {
        it.copy(packRoundSize = if (size == 0 || size == 10 || size == 20 || size == 30) size else 10)
    }
    fun setBrowserBridgeEnabled(enabled: Boolean) = updateAndPersist {
        it.copy(browserBridgeEnabled = enabled)
    }
    fun setAppLanguage(language: com.snapword.app.domain.AppLanguage) = updateAndPersist {
        it.copy(appLanguage = language)
    }
    fun setSelectionBoltEnabled(v: Boolean) = updateAndPersist { it.copy(selectionBoltEnabled = v) }
    fun setRecallGateEnabled(v: Boolean) = updateAndPersist { it.copy(recallGateEnabled = v) }
    fun setRecallGateIntroSeen(v: Boolean) = updateAndPersist { it.copy(recallGateIntroSeen = v) }
    fun setTeacherMode(v: Boolean) = updateAndPersist { it.copy(teacherMode = v) }
    fun setLegacyBestStreak(best: Int) = updateAndPersist {
        it.copy(legacyBestStreak = maxOf(it.legacyBestStreak, best).coerceAtLeast(0))
    }
    fun setStreakRuleNoticeSeen(seen: Boolean) = updateAndPersist { it.copy(streakRuleNoticeSeen = seen) }
    fun addRecentStoryPlanKey(key: String) {
        val clean = key.trim()
        if (clean.isEmpty()) return
        updateAndPersist { it.copy(recentStoryPlanKeys = (it.recentStoryPlanKeys + clean).takeLast(20)) }
    }
    fun setMiniCardEnabled(enabled: Boolean) = updateAndPersist { it.copy(miniCardEnabled = enabled) }
    fun setMiniCardAlwaysOnTop(top: Boolean) = updateAndPersist { it.copy(miniCardAlwaysOnTop = top) }
    fun setMiniCardPosition(x: Int, y: Int) = updateAndPersist { it.copy(miniCardX = x, miniCardY = y) }

    fun getOrCreateSyncDeviceId(): String {
        val current = _settings.value.syncDeviceId.trim()
        if (current.isNotEmpty()) return current
        val bytes = ByteArray(6)
        java.security.SecureRandom().nextBytes(bytes)
        val generated = "pc-" + bytes.joinToString("") { "%02x".format(it) }
        updateAndPersist { it.copy(syncDeviceId = generated) }
        return generated
    }

    fun setSyncConnected(email: String) = updateAndPersist {
        it.copy(syncEnabled = true, syncAccountEmail = email.trim())
    }

    fun setSyncDisconnected() = updateAndPersist {
        it.copy(
            syncEnabled = false,
            syncAccountEmail = "",
            syncFirstConfirmed = false,
            syncCachedChecksums = emptyMap()
        )
    }

    fun setLastSyncSuccess(at: Long, checksums: Map<String, String>) = updateAndPersist {
        it.copy(lastSyncAt = at, syncCachedChecksums = checksums)
    }

    fun setSyncFirstConfirmed(confirmed: Boolean) = updateAndPersist {
        it.copy(syncFirstConfirmed = confirmed)
    }

    fun setAiProxyEnabled(enabled: Boolean) = updateAndPersist {
        it.copy(aiProxyEnabled = enabled)
    }

    fun setAiProxyNoticeSeen(seen: Boolean) = updateAndPersist {
        it.copy(aiProxyNoticeSeen = seen)
    }

    fun setAiProxyUrl(rawUrl: String): Result<String> {
        val clean = rawUrl.trim().trimEnd('/')
        if (clean.isNotEmpty()) {
            val check = runCatching { com.snapword.app.data.remote.AllowedRemoteHosts.validateProxyUrl(clean) }
            if (check.isFailure) return Result.failure(check.exceptionOrNull()!!)
        }
        updateAndPersist { it.copy(aiProxyUrl = clean) }
        return Result.success(clean)
    }

    fun effectiveAiProxyUrl(): String {
        val stored = _settings.value.aiProxyUrl.trim().trimEnd('/')
        if (stored.isNotEmpty()) return stored
        return System.getenv("VOCABOLT_AI_PROXY_URL")?.trim()?.trimEnd('/')
            .takeUnless { it.isNullOrEmpty() }
            ?: System.getProperty("vocabolt.ai.proxyUrl")?.trim()?.trimEnd('/').orEmpty()
    }

    fun setReminderEnabled(enabled: Boolean) = updateAndPersist {
        it.copy(reminderEnabled = enabled)
    }

    fun setReminderHour(hour: Int) = updateAndPersist {
        it.copy(reminderHour = hour.coerceIn(0, 23))
    }

    fun setLastReminderDate(dateIso: String) = updateAndPersist {
        it.copy(lastReminderDate = dateIso.trim())
    }

    fun setOnboardingSeen(seen: Boolean) = updateAndPersist {
        it.copy(onboardingSeen = seen)
    }

    fun setCustomOAuthClientId(clientId: String) = updateAndPersist {
        it.copy(customOAuthClientId = clientId.trim())
    }
}
