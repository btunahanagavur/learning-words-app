package com.snapword.app.data.remote

import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Separate credential-free HTTP download client exclusively for ready-made packs.
 * Never shares HttpClientFactory.client, never sends API keys/cookies/Authorization headers,
 * manually validates every redirect target against PACK_DOWNLOAD_HOSTS, and caps response bytes.
 */
class JvmPackDownloadTransport(
    private val allowedHosts: Set<String> = AllowedRemoteHosts.PACK_DOWNLOAD_HOSTS,
    private val allowLocalHttpForTests: Boolean = false
) : PackDownloadTransport {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .callTimeout(30, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .retryOnConnectionFailure(true)
        .build()

    override suspend fun downloadBytes(
        url: String,
        maxBytes: Long,
        timeoutMs: Long
    ): ByteArray {
        var currentUrl = url
        val effectiveClient = if (timeoutMs > 0L) {
            client.newBuilder().callTimeout(timeoutMs, TimeUnit.MILLISECONDS).build()
        } else {
            client
        }
        for (hop in 0..MAX_REDIRECTS) {
            AllowedRemoteHosts.validateUrl(
                rawUrl = currentUrl,
                allowedHosts = allowedHosts,
                allowHttpForLocalTests = allowLocalHttpForTests
            )
            val request = Request.Builder()
                .url(currentUrl)
                .get()
                .header("User-Agent", "VocaBolt")
                .build()
            val (code, location, bytes) = executeOnce(effectiveClient, request, maxBytes)
            if (code in REDIRECT_CODES) {
                if (hop == MAX_REDIRECTS) {
                    throw IOException("Çok fazla yönlendirme")
                }
                val loc = location?.trim().orEmpty()
                if (loc.isEmpty()) throw IOException("Yönlendirme adresi boş")
                val resolved = request.url.resolve(loc)?.toString()
                    ?: throw IOException("Geçersiz yönlendirme adresi")
                AllowedRemoteHosts.validateUrl(
                    rawUrl = resolved,
                    allowedHosts = allowedHosts,
                    allowHttpForLocalTests = allowLocalHttpForTests
                )
                currentUrl = resolved
                continue
            }
            if (code !in 200..299) {
                throw IOException("İndirme başarısız (HTTP $code)")
            }
            return bytes
        }
        throw IOException("Çok fazla yönlendirme")
    }

    private suspend fun executeOnce(
        httpClient: OkHttpClient,
        request: Request,
        maxBytes: Long
    ): Triple<Int, String?, ByteArray> = suspendCancellableCoroutine { cont ->
        val call = httpClient.newCall(request)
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
                        val code = r.code
                        val loc = r.header("Location")
                        val bytes = if (code in REDIRECT_CODES) {
                            ByteArray(0)
                        } else {
                            val source = r.body?.source() ?: return@use Triple(code, loc, ByteArray(0))
                            if (source.request(maxBytes + 1)) {
                                throw IOException("Dosya boyutu sınırı (5 MB) aşıldı")
                            }
                            source.buffer.readByteArray()
                        }
                        Triple(code, loc, bytes)
                    }
                }
                cont.resumeWith(result)
            }
        })
    }

    companion object {
        private const val MAX_REDIRECTS = 5
        private val REDIRECT_CODES = setOf(301, 302, 303, 307, 308)
    }
}

actual fun defaultPackDownloadTransport(): PackDownloadTransport = JvmPackDownloadTransport()
