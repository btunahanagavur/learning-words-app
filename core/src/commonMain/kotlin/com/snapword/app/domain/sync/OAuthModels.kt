package com.snapword.app.domain.sync

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class OAuthTokenPayload(
    val access_token: String = "",
    val refresh_token: String = "",
    val id_token: String = "",
    val expires_in: Long = 3600L
)

/**
 * Pure Kotlin Multiplatform OAuth 2.0 / PKCE helpers shared between JVM and iOS.
 */
object OAuthHelper {
    private val json = Json { ignoreUnknownKeys = true }

    private const val BASE64_URL_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"

    fun parseTokenResponse(jsonText: String): OAuthTokenPayload =
        json.decodeFromString(jsonText)

    fun base64UrlNoPadding(bytes: ByteArray): String {
        if (bytes.isEmpty()) return ""
        val out = StringBuilder((bytes.size * 4 + 2) / 3)
        var i = 0
        while (i < bytes.size) {
            val b0 = bytes[i].toInt() and 0xFF
            val hasB1 = i + 1 < bytes.size
            val hasB2 = i + 2 < bytes.size
            val b1 = if (hasB1) bytes[i + 1].toInt() and 0xFF else 0
            val b2 = if (hasB2) bytes[i + 2].toInt() and 0xFF else 0

            out.append(BASE64_URL_ALPHABET[b0 ushr 2])
            out.append(BASE64_URL_ALPHABET[((b0 and 0x03) shl 4) or (b1 ushr 4)])
            if (hasB1) {
                out.append(BASE64_URL_ALPHABET[((b1 and 0x0F) shl 2) or (b2 ushr 6)])
            }
            if (hasB2) {
                out.append(BASE64_URL_ALPHABET[b2 and 0x3F])
            }
            i += 3
        }
        return out.toString()
    }

    fun percentEncode(value: String): String {
        val bytes = value.encodeToByteArray()
        val out = StringBuilder(bytes.size * 2)
        for (raw in bytes) {
            val b = raw.toInt() and 0xFF
            val unreserved = (b in 'A'.code..'Z'.code) ||
                (b in 'a'.code..'z'.code) ||
                (b in '0'.code..'9'.code) ||
                b == '-'.code || b == '_'.code || b == '.'.code || b == '~'.code
            if (unreserved) {
                out.append(b.toChar())
            } else {
                out.append('%')
                out.append(hexChar(b ushr 4))
                out.append(hexChar(b and 0x0F))
            }
        }
        return out.toString()
    }

    fun percentDecode(value: String): String {
        if ('%' !in value && '+' !in value) return value
        val out = ByteArray(value.length)
        var outLen = 0
        var i = 0
        while (i < value.length) {
            val ch = value[i]
            if (ch == '+') {
                out[outLen++] = ' '.code.toByte()
                i++
            } else if (ch == '%' && i + 2 < value.length) {
                val hi = fromHexChar(value[i + 1])
                val lo = fromHexChar(value[i + 2])
                if (hi >= 0 && lo >= 0) {
                    out[outLen++] = ((hi shl 4) or lo).toByte()
                    i += 3
                } else {
                    val bytes = ch.toString().encodeToByteArray()
                    bytes.copyInto(out, outLen)
                    outLen += bytes.size
                    i++
                }
            } else {
                val bytes = ch.toString().encodeToByteArray()
                if (outLen + bytes.size <= out.size) {
                    bytes.copyInto(out, outLen)
                    outLen += bytes.size
                } else {
                    return value
                }
                i++
            }
        }
        return out.copyOf(outLen).decodeToString()
    }

    fun parseQueryParams(query: String): Map<String, String> {
        val clean = query.trim().removePrefix("?")
        if (clean.isEmpty()) return emptyMap()
        val result = LinkedHashMap<String, String>()
        for (part in clean.split('&')) {
            if (part.isEmpty()) continue
            val idx = part.indexOf('=')
            if (idx <= 0) continue
            val key = percentDecode(part.substring(0, idx))
            val value = percentDecode(part.substring(idx + 1))
            result[key] = value
        }
        return result
    }

    /**
     * Converts an iOS Google OAuth client ID (e.g. `12345-abc.apps.googleusercontent.com`)
     * into its reversed URL scheme (`com.googleusercontent.apps.12345-abc`).
     */
    fun reversedIosClientScheme(clientId: String): String? {
        val clean = clientId.trim()
        val suffix = ".apps.googleusercontent.com"
        if (!clean.endsWith(suffix)) return null
        val prefix = clean.removeSuffix(suffix)
        if (prefix.isEmpty() || prefix.any { !(it.isLetterOrDigit() || it == '-' || it == '_') }) {
            return null
        }
        return "com.googleusercontent.apps.$prefix"
    }

    private fun hexChar(nibble: Int): Char =
        if (nibble < 10) ('0'.code + nibble).toChar() else ('A'.code + (nibble - 10)).toChar()

    private fun fromHexChar(ch: Char): Int = when (ch) {
        in '0'..'9' -> ch.code - '0'.code
        in 'A'..'F' -> ch.code - 'A'.code + 10
        in 'a'..'f' -> ch.code - 'a'.code + 10
        else -> -1
    }
}
