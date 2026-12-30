package com.snapword.app.data.remote

import com.snapword.app.domain.sync.DEFAULT_MAX_GZIP_BYTES
import com.snapword.app.domain.sync.DriveAppDataPort
import com.snapword.app.domain.sync.DriveListResult
import com.snapword.app.domain.sync.OAuthHelper
import com.snapword.app.domain.sync.RemoteFileInfo
import com.snapword.app.domain.sync.SyncPayload
import com.snapword.app.platform.nowMillis
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import platform.Foundation.NSData
import platform.Foundation.NSHTTPURLResponse
import platform.Foundation.NSMutableData
import platform.Foundation.NSMutableURLRequest
import platform.Foundation.NSURL
import platform.Foundation.NSURLSession
import platform.Foundation.appendData
import platform.Foundation.create
import platform.Foundation.dataTaskWithRequest
import platform.Foundation.setHTTPBody
import platform.Foundation.setHTTPMethod
import platform.Foundation.setValue
import platform.posix.memcpy
import kotlin.coroutines.resumeWithException

@Serializable
private data class IosDriveFileDto(
    val id: String = "",
    val name: String = "",
    val md5Checksum: String = "",
    val modifiedTime: String = "",
    val size: String = "0"
) {
    fun toRemote(): RemoteFileInfo = RemoteFileInfo(
        id = id,
        name = name,
        md5Checksum = md5Checksum,
        modifiedTime = modifiedTime,
        size = size.toLongOrNull() ?: 0L
    )
}

@Serializable
private data class IosDriveListDto(
    val files: List<IosDriveFileDto> = emptyList()
)

/**
 * iOS Google Drive v3 `appDataFolder` REST istemcisi.
 * Yalnızca `AllowedRemoteHosts.DRIVE_SYNC_HOSTS` alan adlarına HTTPS çağrısı yapar;
 * ikili `.json.gz` baytlarını String'e çevirmeden taşır.
 */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
class IosDriveAppDataClient(
    private val accessTokenProvider: suspend () -> String,
    private val session: NSURLSession = NSURLSession.sharedSession,
    private val baseUrl: String = "https://www.googleapis.com",
    private val allowLocalHttpForTests: Boolean = false
) : DriveAppDataPort {

    private val json = Json { ignoreUnknownKeys = true }

    internal fun validate(url: String) {
        val hosts = if (allowLocalHttpForTests) {
            AllowedRemoteHosts.DRIVE_SYNC_HOSTS + setOf("127.0.0.1", "localhost")
        } else {
            AllowedRemoteHosts.DRIVE_SYNC_HOSTS
        }
        AllowedRemoteHosts.validateUrl(
            rawUrl = url,
            allowedHosts = hosts,
            allowHttpForLocalTests = allowLocalHttpForTests
        )
    }

    override suspend fun listFiles(): DriveListResult {
        val url = "$baseUrl/drive/v3/files?spaces=appDataFolder&fields=files(id,name,md5Checksum,modifiedTime,size)&pageSize=100"
        validate(url)
        val token = accessTokenProvider()
        val req = buildRequest(url = url, method = "GET", token = token, timeoutSec = 25.0)
        return executeBytes(req, MAX_META_BYTES) { code, body, dateHeader ->
            if (code !in 200..299) {
                throw IllegalStateException("Drive dosya listesi alınamadı (HTTP $code)")
            }
            val parsed = json.decodeFromString<IosDriveListDto>(body.decodeToString())
            val serverTime = dateHeader?.let { SyncPayload.parseHttpDateMillis(it) }
            DriveListResult(files = parsed.files.map { it.toRemote() }, serverTimeMillis = serverTime)
        }
    }

    override suspend fun downloadBytes(fileId: String, maxBytes: Long): ByteArray {
        val safeId = OAuthHelper.percentEncode(fileId)
        val url = "$baseUrl/drive/v3/files/$safeId?alt=media"
        validate(url)
        val token = accessTokenProvider()
        val req = buildRequest(url = url, method = "GET", token = token, timeoutSec = 30.0)
        return executeBytes(req, maxBytes) { code, body, _ ->
            if (code !in 200..299) {
                throw IllegalStateException("Drive dosyası indirilemedi (HTTP $code)")
            }
            body
        }
    }

    override suspend fun uploadBytes(
        existingFileId: String?,
        fileName: String,
        contentType: String,
        bytes: ByteArray
    ): RemoteFileInfo {
        val token = accessTokenProvider()
        val req = if (existingFileId.isNullOrBlank()) {
            val url = "$baseUrl/upload/drive/v3/files?uploadType=multipart&fields=id,name,md5Checksum,modifiedTime,size"
            validate(url)
            val boundary = "vocabolt_boundary_${nowMillis()}"
            val escapedName = fileName.replace("\\", "\\\\").replace("\"", "\\\"")
            val metadata = """{"name":"$escapedName","parents":["appDataFolder"]}"""
            val bodyData = NSMutableData()
            bodyData.appendData(
                bytesToNsData(
                    "--$boundary\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n$metadata\r\n"
                        .encodeToByteArray()
                )
            )
            bodyData.appendData(
                bytesToNsData(
                    "--$boundary\r\nContent-Type: $contentType\r\n\r\n".encodeToByteArray()
                )
            )
            bodyData.appendData(bytesToNsData(bytes))
            bodyData.appendData(bytesToNsData("\r\n--$boundary--\r\n".encodeToByteArray()))
            buildRequest(
                url = url,
                method = "POST",
                token = token,
                contentType = "multipart/related; boundary=$boundary",
                body = bodyData,
                timeoutSec = 30.0
            )
        } else {
            val safeId = OAuthHelper.percentEncode(existingFileId)
            val url = "$baseUrl/upload/drive/v3/files/$safeId?uploadType=media&fields=id,name,md5Checksum,modifiedTime,size"
            validate(url)
            buildRequest(
                url = url,
                method = "PATCH",
                token = token,
                contentType = contentType,
                body = bytesToNsData(bytes),
                timeoutSec = 30.0
            )
        }
        return executeBytes(req, MAX_META_BYTES) { code, body, _ ->
            if (code !in 200..299) {
                throw IllegalStateException("Drive yükleme başarısız (HTTP $code)")
            }
            json.decodeFromString<IosDriveFileDto>(body.decodeToString()).toRemote()
        }
    }

    override suspend fun deleteFile(fileId: String) {
        val safeId = OAuthHelper.percentEncode(fileId)
        val url = "$baseUrl/drive/v3/files/$safeId"
        validate(url)
        val token = accessTokenProvider()
        val req = buildRequest(url = url, method = "DELETE", token = token, timeoutSec = 20.0)
        executeBytes(req, MAX_META_BYTES) { code, _, _ ->
            if (code !in 200..299 && code != 404) {
                throw IllegalStateException("Drive dosyası silinemedi (HTTP $code)")
            }
        }
    }

    private fun buildRequest(
        url: String,
        method: String,
        token: String,
        contentType: String? = null,
        body: NSData? = null,
        timeoutSec: Double
    ): NSMutableURLRequest {
        val nsUrl = NSURL.URLWithString(url) ?: throw IllegalArgumentException("Geçersiz Drive adresi")
        val req = NSMutableURLRequest.requestWithURL(
            URL = nsUrl,
            cachePolicy = 0u,
            timeoutInterval = timeoutSec
        )
        req.setHTTPMethod(method)
        req.setValue("Bearer $token", forHTTPHeaderField = "Authorization")
        if (contentType != null) {
            req.setValue(contentType, forHTTPHeaderField = "Content-Type")
        }
        if (body != null) {
            req.setHTTPBody(body)
        }
        return req
    }

    private suspend fun <T> executeBytes(
        request: NSMutableURLRequest,
        maxBytes: Long,
        handle: (Int, ByteArray, String?) -> T
    ): T = suspendCancellableCoroutine { cont ->
        val task = session.dataTaskWithRequest(request) { data, response, error ->
            if (cont.isCancelled) return@dataTaskWithRequest
            if (error != null) {
                cont.resumeWithException(IllegalStateException(error.localizedDescription))
                return@dataTaskWithRequest
            }
            val httpResp = response as? NSHTTPURLResponse
            if (httpResp == null) {
                cont.resumeWithException(IllegalStateException("Geçersiz Drive sunucu yanıtı."))
                return@dataTaskWithRequest
            }
            val finalUrl = httpResp.URL?.absoluteString
            if (!finalUrl.isNullOrBlank()) {
                try {
                    validate(finalUrl)
                } catch (e: IllegalArgumentException) {
                    cont.resumeWithException(IllegalStateException("İzin verilmeyen Drive yönlendirmesi.", e))
                    return@dataTaskWithRequest
                }
            }
            val expected = httpResp.expectedContentLength
            if (expected > 0L && expected > maxBytes) {
                cont.resumeWithException(IllegalStateException("Drive yanıtı boyut sınırını aşıyor."))
                return@dataTaskWithRequest
            }
            if (data != null && data.length > maxBytes.toULong()) {
                cont.resumeWithException(IllegalStateException("Drive yanıtı boyut sınırını aşıyor."))
                return@dataTaskWithRequest
            }
            val out = nsDataToBytes(data)
            var dateHeader: String? = null
            httpResp.allHeaderFields.forEach { (k, v) ->
                val key = k as? String
                val value = v as? String
                if (key != null && value != null && key.equals("Date", ignoreCase = true)) {
                    dateHeader = value
                }
            }
            val result = runCatching { handle(httpResp.statusCode.toInt(), out, dateHeader) }
            cont.resumeWith(result)
        }
        cont.invokeOnCancellation { task.cancel() }
        task.resume()
    }

    private fun bytesToNsData(bytes: ByteArray): NSData =
        if (bytes.isEmpty()) {
            NSData()
        } else {
            bytes.usePinned { pinned ->
                NSData.create(bytes = pinned.addressOf(0), length = bytes.size.toULong())
            }
        }

    private fun nsDataToBytes(data: NSData?): ByteArray {
        if (data == null || data.length == 0uL) return ByteArray(0)
        val len = data.length.toInt()
        val out = ByteArray(len)
        out.usePinned { pinned ->
            memcpy(pinned.addressOf(0), data.bytes, data.length)
        }
        return out
    }

    companion object {
        private const val MAX_META_BYTES: Long = 2L * 1024L * 1024L
        const val MAX_SYNC_GZIP_BYTES: Long = DEFAULT_MAX_GZIP_BYTES
    }
}
