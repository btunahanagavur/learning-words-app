package com.snapword.app.data.remote

import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.IOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resumeWithException

class OkHttpTransport(
    private val client: OkHttpClient = HttpClientFactory.client,
    private val allowedHosts: Set<String> = AllowedRemoteHosts.ALLOWED_HOSTS,
    private val allowLocalHttpForTests: Boolean = false,
    private val maxResponseBytes: Long = MAX_RESPONSE_BYTES
) : HttpTransport {

    override suspend fun execute(request: HttpRequest, timeoutMs: Long): HttpResponse {
        try {
            AllowedRemoteHosts.validateUrl(
                rawUrl = request.url,
                allowedHosts = allowedHosts,
                allowHttpForLocalTests = allowLocalHttpForTests
            )
        } catch (e: IllegalArgumentException) {
            throw NetworkException(NetworkException.Kind.OTHER, e)
        }

        val builder = Request.Builder().url(request.url)
        request.headers.forEach { (k, v) -> builder.addHeader(k, v) }
        val reqBody = request.body?.let { body ->
            val ct = request.headers.entries
                .firstOrNull { it.key.equals("Content-Type", ignoreCase = true) }
                ?.value
                ?: "application/json; charset=UTF-8"
            body.toRequestBody(ct.toMediaType())
        }
        when (request.method.uppercase()) {
            "GET" -> builder.get()
            "POST" -> builder.post(reqBody ?: "".toRequestBody(null))
            "PUT" -> builder.put(reqBody ?: "".toRequestBody(null))
            "DELETE" -> if (reqBody != null) builder.delete(reqBody) else builder.delete()
            else -> builder.method(request.method.uppercase(), reqBody)
        }
        val effectiveClient = if (timeoutMs > 0L) {
            client.newBuilder().callTimeout(timeoutMs, TimeUnit.MILLISECONDS).build()
        } else {
            client
        }
        return suspendCancellableCoroutine { cont ->
            val call = effectiveClient.newCall(builder.build())
            cont.invokeOnCancellation { call.cancel() }
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    if (cont.isCancelled) return
                    val kind = when (e) {
                        is SocketTimeoutException -> NetworkException.Kind.TIMEOUT
                        is UnknownHostException,
                        is ConnectException,
                        is NoRouteToHostException,
                        is SocketException -> NetworkException.Kind.OFFLINE
                        else -> NetworkException.Kind.OFFLINE
                    }
                    cont.resumeWithException(NetworkException(kind, e))
                }

                override fun onResponse(call: Call, response: Response) {
                    if (cont.isCancelled) {
                        response.close()
                        return
                    }
                    val result = runCatching {
                        response.use { r ->
                            val hdrs = r.header("Date")?.let { mapOf("date" to it) }.orEmpty()
                            HttpResponse(r.code, r.boundedString(maxResponseBytes), hdrs)
                        }
                    }
                    cont.resumeWith(result)
                }
            })
        }
    }

    private fun Response.boundedString(max: Long): String {
        val source = body?.source() ?: return ""
        if (source.request(max + 1)) {
            throw IOException("Cevap çok büyük")
        }
        return source.buffer.readUtf8()
    }

    companion object {
        const val MAX_RESPONSE_BYTES: Long = 1_000_000L
    }
}

actual fun defaultHttpTransport(): HttpTransport = OkHttpTransport(HttpClientFactory.client)
