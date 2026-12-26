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
 * Deprecate edilmiş alpha security-crypto kütüphanesine ihtiyaç duymaz.
 */
class SecretStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getApiKey(): String {
        val raw = prefs.getString(KEY_API_ENCRYPTED, null)
        if (!raw.isNullOrBlank()) {
            val decrypted = runCatching { decrypt(raw) }.getOrNull()
            if (decrypted != null) return decrypted.trim()
        }
        return prefs.getString(KEY_API_FALLBACK, "")?.trim().orEmpty()
    }

    fun setApiKey(apiKey: String) {
        val clean = apiKey.trim()
        if (clean.isEmpty()) {
            prefs.edit()
                .remove(KEY_API_ENCRYPTED)
                .remove(KEY_API_FALLBACK)
                .apply()
            return
        }
        val encrypted = runCatching { encrypt(clean) }.getOrNull()
        if (encrypted != null) {
            prefs.edit()
                .putString(KEY_API_ENCRYPTED, encrypted)
                .remove(KEY_API_FALLBACK)
                .apply()
        } else {
            // Keystore bozuk olan çok nadir cihazlarda çökme yerine private prefs'e yaz
            prefs.edit()
                .putString(KEY_API_FALLBACK, clean)
                .remove(KEY_API_ENCRYPTED)
                .apply()
        }
    }

    private fun getOrCreateKey(): SecretKey {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = ks.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing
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
        val packed = Base64.decode(encoded, Base64.NO_WRAP)
        val ivLen = packed[0].toInt() and 0xFF
        val iv = packed.copyOfRange(1, 1 + ivLen)
        val ciphertext = packed.copyOfRange(1 + ivLen, packed.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
        return String(cipher.doFinal(ciphertext), Charsets.UTF_8)
    }

    companion object {
        const val PREFS_NAME = "snapword_secrets"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "snapword_gemini_key_v1"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val KEY_API_ENCRYPTED = "gemini_api_key_enc"
        private const val KEY_API_FALLBACK = "gemini_api_key_fb"
    }
}
