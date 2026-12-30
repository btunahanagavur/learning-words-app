package com.snapword.app.data.remote

import com.snapword.app.domain.sync.DEFAULT_MAX_GZIP_BYTES
import com.snapword.app.domain.sync.DriveAppDataPort
import com.snapword.app.domain.sync.DriveListResult
import com.snapword.app.domain.sync.RemoteFileInfo
import com.snapword.app.domain.sync.SyncPayload
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.URLEncoder
import kotlin.coroutines.resumeWithException

@Serializable
private data class DriveFileDto(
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
private data class DriveListDto(
    val files: List<DriveFileDto> = emptyList()
)

/**
 * Google Drive v3 `appDataFolder` REST istemcisi.
 * Yalnızca `AllowedRemoteHosts.DRIVE_SYNC_HOSTS` alan adlarına HTTPS çağrısı yapar;
 * ikili `.json.gz` baytlarını asla String'e çevirmeden taşır.
 */
class DriveAppDataClient(
    private val accessTokenProvider: suspend () -> String,
    private val client: OkHttpClient = HttpClientFactory.client,
    private val baseUrl: String = "https://www.googleapis.com",
    private val allowLocalHttpForTests: Boolean = false
) : DriveAppDataPort {

    private val json = Json { ignoreUnknownKeys = true }

    private fun validate(url: String) {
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
        val req = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $token")
            .get()
            .build()
        return executeBytes(req, MAX_META_BYTES) { code, body, dateHeader ->
            if (code !in 200..299) {
                throw IOException("Drive dosya listesi alınamadı (HTTP $code)")
            }
            val parsed = json.decodeFromString<DriveListDto>(body.decodeToString())
            val serverTime = dateHeader?.let { SyncPayload.parseHttpDateMillis(it) }
            DriveListResult(files = parsed.files.map { it.toRemote() }, serverTimeMillis = serverTime)
        }
    }

    override suspend fun downloadBytes(fileId: String, maxBytes: Long): ByteArray {
        val safeId = URLEncoder.encode(fileId, Charsets.UTF_8.name())
        val url = "$baseUrl/drive/v3/files/$safeId?alt=media"
        validate(url)
        val token = accessTokenProvider()
        val req = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $token")
            .get()
            .build()
        return executeBytes(req, maxBytes) { code, body, _ ->
            if (code !in 200..299) {
                throw IOException("Drive dosyası indirilemedi (HTTP $code)")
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
            val boundary = "vocabolt_boundary_${System.nanoTime()}"
            val escapedName = fileName.replace("\\", "\\\\").replace("\"", "\\\"")
            val metadata = """{"name":"$escapedName","parents":["appDataFolder"]}"""
            val out = ByteArrayOutputStream()
            out.write("--$boundary\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n$metadata\r\n".toByteArray(Charsets.UTF_8))
            out.write("--$boundary\r\nContent-Type: $contentType\r\n\r\n".toByteArray(Charsets.UTF_8))
            out.write(bytes)
            out.write("\r\n--$boundary--\r\n".toByteArray(Charsets.UTF_8))
            Request.Builder()
                .url(url)
                .header("Authorization", "Bearer $token")
                .post(out.toByteArray().toRequestBody("multipart/related; boundary=$boundary".toMediaType()))
                .build()
        } else {
            val safeId = URLEncoder.encode(existingFileId, Charsets.UTF_8.name())
            val url = "$baseUrl/upload/drive/v3/files/$safeId?uploadType=media&fields=id,name,md5Checksum,modifiedTime,size"
            validate(url)
            Request.Builder()
                .url(url)
                .header("Authorization", "Bearer $token")
                .patch(bytes.toRequestBody(contentType.toMediaType()))
                .build()
        }
        return executeBytes(req, MAX_META_BYTES) { code, body, _ ->
            if (code !in 200..299) {
                throw IOException("Drive yükleme başarısız (HTTP $code)")
            }
            json.decodeFromString<DriveFileDto>(body.decodeToString()).toRemote()
        }
    }

    override suspend fun deleteFile(fileId: String) {
        val safeId = URLEncoder.encode(fileId, Charsets.UTF_8.name())
        val url = "$baseUrl/drive/v3/files/$safeId"
        validate(url)
        val token = accessTokenProvider()
        val req = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $token")
            .delete()
            .build()
        executeBytes(req, MAX_META_BYTES) { code, _, _ ->
            if (code !in 200..299 && code != 404) {
                throw IOException("Drive dosyası silinemedi (HTTP $code)")
            }
        }
    }

    private suspend fun <T> executeBytes(
        request: Request,
        maxBytes: Long,
        handle: (Int, ByteArray, String?) -> T
    ): T = suspendCancellableCoroutine { cont ->
        val call = client.newCall(request)
        cont.invokeOnCancellation { call.cancel() }
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (!cont.isCancelled) cont.resumeWithException(e)
            }

            override fun onResponse(call: Call, response: Response) {
                if (cont.isCancelled) {
                    response.close()
                    return
                }
                val result = runCatching {
                    response.use { r ->
                        val data = readBoundedBytes(r, maxBytes)
                        handle(r.code, data, r.header("Date"))
                    }
                }
                cont.resumeWith(result)
            }
        })
    }

    private fun readBoundedBytes(response: Response, maxBytes: Long): ByteArray {
        val stream = response.body?.byteStream() ?: return ByteArray(0)
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0L
        stream.use { input ->
            while (true) {
                val n = input.read(buf)
                if (n <= 0) break
                total += n
                if (total > maxBytes) {
                    throw IOException("Drive yanıtı boyut sınırını aşıyor.")
                }
                out.write(buf, 0, n)
            }
        }
        return out.toByteArray()
    }

    companion object {
        private const val MAX_META_BYTES: Long = 2L * 1024L * 1024L
        const val MAX_SYNC_GZIP_BYTES: Long = DEFAULT_MAX_GZIP_BYTES
    }
}
