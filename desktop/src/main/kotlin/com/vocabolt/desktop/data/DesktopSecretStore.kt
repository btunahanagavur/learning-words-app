package com.vocabolt.desktop.data

import com.sun.jna.platform.win32.Crypt32Util
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

interface SecretCipher {
    val persistent: Boolean
    fun protect(plain: ByteArray): ByteArray
    fun unprotect(cipher: ByteArray): ByteArray
}

object WindowsDpapiCipher : SecretCipher {
    override val persistent: Boolean = true

    override fun protect(plain: ByteArray): ByteArray =
        Crypt32Util.cryptProtectData(plain)

    override fun unprotect(cipher: ByteArray): ByteArray =
        Crypt32Util.cryptUnprotectData(cipher)
}

object MemoryOnlyCipher : SecretCipher {
    override val persistent: Boolean = false
    override fun protect(plain: ByteArray): ByteArray = error("Persistent storage unavailable")
    override fun unprotect(cipher: ByteArray): ByteArray = error("Persistent storage unavailable")
}

/**
 * Windows'ta API anahtarını JNA `Crypt32Util` (DPAPI) ile şifreleyerek saklar.
 * DPAPI kullanılamayan platformlarda (Linux/CI) diske ASLA düz metin yazmaz; yalnızca bellekte tutar.
 */
class DesktopSecretStore(
    private val secretFile: File,
    private val cipher: SecretCipher = defaultCipher(),
    private val driveRefreshFile: File = File(secretFile.parentFile ?: File("."), "drive_refresh.bin"),
    private val aiProxyRefreshFile: File = File(secretFile.parentFile ?: File("."), "ai_proxy_refresh.bin"),
    private val driveOAuthSecretFile: File = File(secretFile.parentFile ?: File("."), "drive_oauth_secret.bin")
) {
    @Volatile
    private var memoryKey: String = ""

    @Volatile
    private var memoryDriveRefresh: String = ""

    @Volatile
    private var memoryAiProxyRefresh: String = ""

    @Volatile
    private var memoryCustomOAuthSecret: String = ""

    @Volatile
    private var decryptError: Boolean = false

    fun isMemoryOnly(): Boolean = !cipher.persistent

    fun hasDecryptError(): Boolean = decryptError

    fun hasStoredKey(): Boolean {
        if (memoryKey.isNotBlank()) return true
        return cipher.persistent && secretFile.exists() && secretFile.length() > 0L && !decryptError
    }

    fun getApiKey(): String {
        if (memoryKey.isNotBlank()) return memoryKey
        if (!cipher.persistent || !secretFile.exists() || secretFile.length() == 0L) return ""
        return runCatching {
            val raw = secretFile.readBytes()
            val plain = cipher.unprotect(raw).toString(Charsets.UTF_8)
            decryptError = false
            memoryKey = plain
            plain
        }.getOrElse {
            decryptError = true
            ""
        }
    }

    /** Diskte şifreli saklandıysa `true`, yalnızca bellek modundaysa `false` döner. */
    fun setApiKey(key: String): Boolean {
        val clean = key.trim()
        memoryKey = clean
        decryptError = false
        return writeSecret(secretFile, clean)
    }

    fun hasDriveRefreshToken(): Boolean {
        if (memoryDriveRefresh.isNotBlank()) return true
        return cipher.persistent && driveRefreshFile.exists() && driveRefreshFile.length() > 0L
    }

    fun getDriveRefreshToken(): String {
        if (memoryDriveRefresh.isNotBlank()) return memoryDriveRefresh
        if (!cipher.persistent || !driveRefreshFile.exists() || driveRefreshFile.length() == 0L) return ""
        return runCatching {
            val plain = cipher.unprotect(driveRefreshFile.readBytes()).toString(Charsets.UTF_8)
            memoryDriveRefresh = plain
            plain
        }.getOrDefault("")
    }

    fun setDriveRefreshToken(token: String): Boolean {
        val clean = token.trim()
        memoryDriveRefresh = clean
        return writeSecret(driveRefreshFile, clean)
    }

    fun hasAiProxyRefreshToken(): Boolean {
        if (memoryAiProxyRefresh.isNotBlank()) return true
        return cipher.persistent && aiProxyRefreshFile.exists() && aiProxyRefreshFile.length() > 0L
    }

    fun getAiProxyRefreshToken(): String {
        if (memoryAiProxyRefresh.isNotBlank()) return memoryAiProxyRefresh
        if (!cipher.persistent || !aiProxyRefreshFile.exists() || aiProxyRefreshFile.length() == 0L) return ""
        return runCatching {
            val plain = cipher.unprotect(aiProxyRefreshFile.readBytes()).toString(Charsets.UTF_8)
            memoryAiProxyRefresh = plain
            plain
        }.getOrDefault("")
    }

    fun setAiProxyRefreshToken(token: String): Boolean {
        val clean = token.trim()
        memoryAiProxyRefresh = clean
        return writeSecret(aiProxyRefreshFile, clean)
    }

    fun getCustomOAuthClientSecret(): String {
        if (memoryCustomOAuthSecret.isNotBlank()) return memoryCustomOAuthSecret
        if (!cipher.persistent || !driveOAuthSecretFile.exists() || driveOAuthSecretFile.length() == 0L) return ""
        return runCatching {
            val plain = cipher.unprotect(driveOAuthSecretFile.readBytes()).toString(Charsets.UTF_8)
            memoryCustomOAuthSecret = plain
            plain
        }.getOrDefault("")
    }

    fun setCustomOAuthClientSecret(secret: String): Boolean {
        val clean = secret.trim()
        memoryCustomOAuthSecret = clean
        return writeSecret(driveOAuthSecretFile, clean)
    }

    private fun writeSecret(target: File, clean: String): Boolean {
        if (clean.isEmpty()) {
            runCatching { target.delete() }
            return cipher.persistent
        }
        if (!cipher.persistent) return false
        return runCatching {
            target.parentFile?.mkdirs()
            val encrypted = cipher.protect(clean.toByteArray(Charsets.UTF_8))
            val tmp = File(target.parentFile, "${target.name}.tmp")
            tmp.writeBytes(encrypted)
            try {
                Files.move(
                    tmp.toPath(),
                    target.toPath(),
                    StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING
                )
            } catch (_: Exception) {
                Files.move(tmp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
            }
            true
        }.getOrDefault(false)
    }

    companion object {
        fun defaultCipher(): SecretCipher =
            if (DesktopPaths.isWindows()) WindowsDpapiCipher else MemoryOnlyCipher
    }
}
