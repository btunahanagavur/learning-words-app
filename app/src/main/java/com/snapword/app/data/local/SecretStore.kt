package com.snapword.app.data.local

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Gemini API anahtarını Android Keystore AES-256-GCM ile şifreleyerek saklar.
 * - Düz metin yedeği tutmaz; Keystore arızasında anahtarı yalnızca bellekte tutar ve kullanıcıyı uyarır.
 * - decrypt() asla yeni anahtar üretmez.
 * - hasStoredKey() Keystore IPC yapmadan anında yanıt verir.
 */
class SecretStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    @Volatile
    private var cachedKey: String? = null

    @Volatile
    private var decryptError: Boolean = false

    @Volatile
    private var memoryOnly: Boolean = false

    fun hasStoredKey(): Boolean =
        !cachedKey.isNullOrBlank() ||
            !prefs.getString(KEY_API_ENCRYPTED, null).isNullOrBlank() ||
            !prefs.getString(KEY_API_LEGACY_FALLBACK, null).isNullOrBlank()

    fun hasDecryptError(): Boolean = decryptError

    fun isMemoryOnly(): Boolean = memoryOnly

    fun getApiKey(): String {
        cachedKey?.let { return it }

        // Eski sürümlerden kalan düz metin anahtarı varsa şifreleyip hemen sil
        val legacy = prefs.getString(KEY_API_LEGACY_FALLBACK, null)?.trim().orEmpty()
        if (legacy.isNotEmpty()) {
            setApiKey(legacy)
            return legacy
        }

        val raw = prefs.getString(KEY_API_ENCRYPTED, null)
        if (raw.isNullOrBlank()) {
            decryptError = false
            return ""
        }
        return runCatching { decrypt(raw).trim() }
            .onSuccess { decrypted ->
                cachedKey = decrypted
                decryptError = false
            }
            .getOrElse {
                decryptError = true
                ""
            }
    }

    /**
     * @return true if encrypted and persisted (or cleared); false if Keystore failed and key is kept memory-only.
     */
    fun setApiKey(apiKey: String): Boolean {
        val clean = apiKey.trim()
        if (clean.isEmpty()) {
            cachedKey = ""
            decryptError = false
            memoryOnly = false
            prefs.edit()
                .remove(KEY_API_ENCRYPTED)
                .remove(KEY_API_LEGACY_FALLBACK)
                .apply()
            return true
        }
        cachedKey = clean
        decryptError = false
        val encrypted = runCatching { encrypt(clean) }.getOrNull()
        return if (encrypted != null) {
            memoryOnly = false
            prefs.edit()
                .putString(KEY_API_ENCRYPTED, encrypted)
                .remove(KEY_API_LEGACY_FALLBACK)
                .apply()
            true
        } else {
            // Düz metin olarak diske ASLA yazma: yalnızca bellekte tut ve UI'da uyar
            memoryOnly = true
            prefs.edit()
                .remove(KEY_API_LEGACY_FALLBACK)
                .remove(KEY_API_ENCRYPTED)
                .apply()
            false
        }
    }

    private fun getExistingKey(): SecretKey? {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        return ks.getKey(KEY_ALIAS, null) as? SecretKey
    }

    private fun getOrCreateKey(): SecretKey {
        getExistingKey()?.let { return it }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        gen.init(spec)
        return gen.generateKey()
    }

    private fun encrypt(plaintext: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        val packed = ByteArray(1 + iv.size + ciphertext.size)
        packed[0] = iv.size.toByte()
        System.arraycopy(iv, 0, packed, 1, iv.size)
        System.arraycopy(ciphertext, 0, packed, 1 + iv.size, ciphertext.size)
        return Base64.encodeToString(packed, Base64.NO_WRAP)
    }

    private fun decrypt(encoded: String): String {
        val key = getExistingKey() ?: error("Keystore key missing")
        val packed = Base64.decode(encoded, Base64.NO_WRAP)
        require(packed.size > 2) { "Encrypted payload too short" }
        val ivLen = packed[0].toInt() and 0xFF
        require(1 + ivLen < packed.size) { "Invalid IV length" }
        val iv = packed.copyOfRange(1, 1 + ivLen)
        val ciphertext = packed.copyOfRange(1 + ivLen, packed.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        return String(cipher.doFinal(ciphertext), Charsets.UTF_8)
    }

    @Volatile
    private var cachedDriveToken: String? = null

    fun getDriveToken(): String {
        cachedDriveToken?.let { return it }
        val raw = prefs.getString(KEY_DRIVE_TOKEN_ENCRYPTED, null)
        if (raw.isNullOrBlank()) return ""
        return runCatching { decrypt(raw).trim() }
            .onSuccess { cachedDriveToken = it }
            .getOrDefault("")
    }

    fun setDriveToken(token: String): Boolean {
        val clean = token.trim()
        if (clean.isEmpty()) {
            cachedDriveToken = ""
            prefs.edit().remove(KEY_DRIVE_TOKEN_ENCRYPTED).apply()
            return true
        }
        cachedDriveToken = clean
        val encrypted = runCatching { encrypt(clean) }.getOrNull()
        return if (encrypted != null) {
            prefs.edit().putString(KEY_DRIVE_TOKEN_ENCRYPTED, encrypted).apply()
            true
        } else {
            prefs.edit().remove(KEY_DRIVE_TOKEN_ENCRYPTED).apply()
            false
        }
    }

    @Volatile
    private var cachedAiProxyIdToken: String? = null

    fun getAiProxyIdToken(): String {
        cachedAiProxyIdToken?.let { return it }
        val raw = prefs.getString(KEY_AI_PROXY_ID_TOKEN_ENCRYPTED, null)
        if (raw.isNullOrBlank()) return ""
        return runCatching { decrypt(raw).trim() }
            .onSuccess { cachedAiProxyIdToken = it }
            .getOrDefault("")
    }

    fun setAiProxyIdToken(token: String): Boolean {
        val clean = token.trim()
        if (clean.isEmpty()) {
            cachedAiProxyIdToken = ""
            prefs.edit().remove(KEY_AI_PROXY_ID_TOKEN_ENCRYPTED).apply()
            return true
        }
        cachedAiProxyIdToken = clean
        val encrypted = runCatching { encrypt(clean) }.getOrNull()
        return if (encrypted != null) {
            prefs.edit().putString(KEY_AI_PROXY_ID_TOKEN_ENCRYPTED, encrypted).apply()
            true
        } else {
            prefs.edit().remove(KEY_AI_PROXY_ID_TOKEN_ENCRYPTED).apply()
            false
        }
    }

    companion object {
        const val PREFS_NAME = "snapword_secrets"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "snapword_gemini_key_v1"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val KEY_API_ENCRYPTED = "gemini_api_key_enc"
        private const val KEY_API_LEGACY_FALLBACK = "gemini_api_key_fb"
        private const val KEY_DRIVE_TOKEN_ENCRYPTED = "drive_token_enc"
        private const val KEY_AI_PROXY_ID_TOKEN_ENCRYPTED = "ai_proxy_id_token_enc"
    }
}
