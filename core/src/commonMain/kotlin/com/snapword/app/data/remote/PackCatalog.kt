package com.snapword.app.data.remote

import com.snapword.app.domain.BackupManager
import com.snapword.app.domain.Ed25519
import com.snapword.app.domain.HexCodec
import com.snapword.app.domain.PackLine
import com.snapword.app.domain.PackTextParser
import com.snapword.app.domain.Sha256
import com.snapword.app.domain.VocaboltFile
import com.snapword.app.platform.ioDispatcher
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class CatalogExamDate(
    val exam: String,
    val label: String,
    val date: String
)

@Serializable
data class CatalogPackItem(
    val id: String,
    val name: String,
    val description: String,
    val wordCount: Int,
    val version: Int = 1,
    val sha256: String,
    val url: String,
    val disclaimer: String = PackCatalogClient.OSYM_DISCLAIMER,
    val examKey: String = ""
)

@Serializable
data class PackCatalogIndex(
    val version: Int = 1,
    val updatedAt: String = "",
    val examDates: List<CatalogExamDate> = emptyList(),
    val packs: List<CatalogPackItem> = emptyList()
)

class PackCatalogException(message: String, cause: Throwable? = null) : Exception(message, cause)

class PackCatalogClient(
    private val indexUrl: String = DEFAULT_INDEX_URL,
    private val sigUrl: String = DEFAULT_SIG_URL,
    private val publicKeyHex: String = CATALOG_PUBLIC_KEY_HEX,
    private val allowedHosts: Set<String> = AllowedRemoteHosts.PACK_DOWNLOAD_HOSTS,
    private val allowLocalHttpForTests: Boolean = false,
    private val transport: PackDownloadTransport = defaultPackDownloadTransport()
) {
    private val json = Json { ignoreUnknownKeys = true }

    var cachedIndex: PackCatalogIndex? = null
        private set

    suspend fun fetchCatalog(): PackCatalogIndex = withContext(ioDispatcher) {
        if (publicKeyHex.isBlank()) {
            throw PackCatalogException("Hazır paket kataloğu henüz yayınlanmadı veya doğrulama anahtarı yapılandırılmadı.")
        }
        val pubKey = HexCodec.decode(publicKeyHex)
            ?.takeIf { it.size == 32 }
            ?: throw PackCatalogException("Doğrulama anahtarı geçersiz.")
        validateDownloadUrl(indexUrl)
        validateDownloadUrl(sigUrl)

        val indexBytes = transport.downloadBytes(indexUrl, maxBytes = MAX_INDEX_BYTES)
        val sigBytes = transport.downloadBytes(sigUrl, maxBytes = MAX_SIG_BYTES)
        val sig64 = decodeSignature(sigBytes)
            ?: throw PackCatalogException("Paket kataloğu imza biçimi geçersiz.")

        if (!Ed25519.verify(pubKey, indexBytes, sig64)) {
            throw PackCatalogException("Paket kataloğu imzası doğrulanamadı.")
        }

        val indexText = indexBytes.decodeToString()
        val parsed = runCatching { json.decodeFromString<PackCatalogIndex>(indexText) }
            .getOrElse { throw PackCatalogException("Paket kataloğu okunamadı.", it) }

        for (item in parsed.packs) {
            validateDownloadUrl(item.url)
            val hash = item.sha256.trim()
            if (hash.length != 64 || HexCodec.decode(hash) == null) {
                throw PackCatalogException("Paket özeti geçersiz: ${item.name}")
            }
        }
        cachedIndex = parsed
        parsed
    }

    suspend fun downloadPackLines(item: CatalogPackItem): List<PackLine> = withContext(ioDispatcher) {
        validateDownloadUrl(item.url)
        val expectedHash = item.sha256.trim()
        if (expectedHash.length != 64 || HexCodec.decode(expectedHash) == null) {
            throw PackCatalogException("Paket SHA-256 özeti geçersiz.")
        }
        val bytes = transport.downloadBytes(item.url, maxBytes = MAX_PACK_BYTES)
        val actualHash = Sha256.hex(bytes)
        if (!actualHash.equals(expectedHash, ignoreCase = true)) {
            throw PackCatalogException("İndirilen paketin SHA-256 doğrulaması başarısız.")
        }
        val text = PackTextParser.decodePackBytes(bytes)
        if (text.trimStart().startsWith("{")) {
            when (val file = BackupManager.parseVocaboltFile(text)) {
                is VocaboltFile.PackFile -> file.words
                else -> throw PackCatalogException("İndirilen dosya bir kelime paketi değil.")
            }
        } else {
            PackTextParser.parse(text)
        }
    }

    private fun validateDownloadUrl(url: String) {
        try {
            AllowedRemoteHosts.validateUrl(
                rawUrl = url,
                allowedHosts = allowedHosts,
                allowHttpForLocalTests = allowLocalHttpForTests
            )
        } catch (e: IllegalArgumentException) {
            throw PackCatalogException(e.message ?: "İzin verilmeyen indirme adresi", e)
        }
    }

    private fun decodeSignature(raw: ByteArray): ByteArray? {
        if (raw.size == 64) return raw
        val asText = runCatching { raw.decodeToString().trim() }.getOrNull() ?: return null
        return HexCodec.decode(asText)?.takeIf { it.size == 64 }
    }

    companion object {
        const val DEFAULT_INDEX_URL = "https://raw.githubusercontent.com/btunahanagavur/learning-words-app/main/packs-catalog/index.json"
        const val DEFAULT_SIG_URL = "https://raw.githubusercontent.com/btunahanagavur/learning-words-app/main/packs-catalog/index.json.sig"
        const val CATALOG_PUBLIC_KEY_HEX = "86cb61ab0c733f492e22de51ac38fd43bcd5ee01c7c72e963da1ed573eade407"
        const val OSYM_DISCLAIMER = "Bu paket ÖSYM tarafından hazırlanmamış veya onaylanmamıştır."
        const val OSYM_DATE_CHECK = "Tarihi ÖSYM'den kontrol et"
        private const val MAX_INDEX_BYTES: Long = 512L * 1024L
        private const val MAX_SIG_BYTES: Long = 1024L
    }
}
