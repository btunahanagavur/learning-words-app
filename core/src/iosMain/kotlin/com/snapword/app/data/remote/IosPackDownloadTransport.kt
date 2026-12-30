package com.snapword.app.data.remote

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.Foundation.NSHTTPURLResponse
import platform.Foundation.NSMutableURLRequest
import platform.Foundation.NSURL
import platform.Foundation.NSURLSession
import platform.Foundation.dataTaskWithRequest
import platform.Foundation.setHTTPMethod
import platform.posix.memcpy
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

@OptIn(ExperimentalForeignApi::class)
actual fun defaultPackDownloadTransport(): PackDownloadTransport = object : PackDownloadTransport {
    override suspend fun downloadBytes(url: String, maxBytes: Long, timeoutMs: Long): ByteArray {
        val nsUrl = NSURL.URLWithString(url)
            ?: throw PackCatalogException("Geçersiz paket adresi.")
        val urlRequest = NSMutableURLRequest.requestWithURL(
            URL = nsUrl,
            cachePolicy = 0u,
            timeoutInterval = if (timeoutMs > 0L) timeoutMs / 1000.0 else 25.0
        )
        urlRequest.setHTTPMethod("GET")

        return suspendCancellableCoroutine { cont ->
            val task = NSURLSession.sharedSession.dataTaskWithRequest(urlRequest) { data, response, error ->
                if (cont.isCancelled) return@dataTaskWithRequest
                if (error != null) {
                    cont.resumeWithException(PackCatalogException(error.localizedDescription))
                    return@dataTaskWithRequest
                }
                val httpResp = response as? NSHTTPURLResponse
                if (httpResp == null) {
                    cont.resumeWithException(PackCatalogException("Geçersiz sunucu yanıtı."))
                    return@dataTaskWithRequest
                }
                val finalUrl = httpResp.URL?.absoluteString
                if (!finalUrl.isNullOrBlank()) {
                    try {
                        AllowedRemoteHosts.validateUrl(finalUrl, AllowedRemoteHosts.PACK_DOWNLOAD_HOSTS)
                    } catch (e: IllegalArgumentException) {
                        cont.resumeWithException(PackCatalogException("İzin verilmeyen yönlendirme adresi.", e))
                        return@dataTaskWithRequest
                    }
                }
                val code = httpResp.statusCode.toInt()
                if (code !in 200..299) {
                    cont.resumeWithException(PackCatalogException("İndirme başarısız (HTTP $code)."))
                    return@dataTaskWithRequest
                }
                val expected = httpResp.expectedContentLength
                if (expected > 0L && expected > maxBytes) {
                    cont.resumeWithException(PackCatalogException("Paket dosyası izin verilen boyutu aşıyor."))
                    return@dataTaskWithRequest
                }
                if (data == null || data.length == 0uL) {
                    cont.resume(ByteArray(0))
                    return@dataTaskWithRequest
                }
                if (data.length > maxBytes.toULong()) {
                    cont.resumeWithException(PackCatalogException("Paket dosyası izin verilen boyutu aşıyor."))
                    return@dataTaskWithRequest
                }
                val len = data.length.toInt()
                val out = ByteArray(len)
                out.usePinned { pinned ->
                    memcpy(pinned.addressOf(0), data.bytes, data.length)
                }
                cont.resume(out)
            }
            cont.invokeOnCancellation { task.cancel() }
            task.resume()
        }
    }
}
