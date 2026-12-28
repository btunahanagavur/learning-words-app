package com.snapword.app.data.remote

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.Foundation.NSData
import platform.Foundation.NSError
import platform.Foundation.NSHTTPURLResponse
import platform.Foundation.NSMutableURLRequest
import platform.Foundation.NSString
import platform.Foundation.NSURL
import platform.Foundation.NSURLSession
import platform.Foundation.NSURLErrorCannotConnectToHost
import platform.Foundation.NSURLErrorCannotFindHost
import platform.Foundation.NSURLErrorNetworkConnectionLost
import platform.Foundation.NSURLErrorNotConnectedToInternet
import platform.Foundation.NSURLErrorTimedOut
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.Foundation.dataTaskWithRequest
import platform.Foundation.setHTTPBody
import platform.Foundation.setHTTPMethod
import platform.Foundation.setValue
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
class IosHttpTransport(
    private val session: NSURLSession = NSURLSession.sharedSession
) : HttpTransport {

    override suspend fun execute(request: HttpRequest, timeoutMs: Long): HttpResponse {
        val nsUrl = NSURL.URLWithString(request.url)
            ?: throw NetworkException(NetworkException.Kind.OTHER, message = "Invalid URL")
        val urlRequest = NSMutableURLRequest.requestWithURL(
            URL = nsUrl,
            cachePolicy = 0u,
            timeoutInterval = if (timeoutMs > 0L) timeoutMs / 1000.0 else 25.0
        )
        urlRequest.setHTTPMethod(request.method.uppercase())
        request.headers.forEach { (k, v) ->
            urlRequest.setValue(v, forHTTPHeaderField = k)
        }
        request.body?.let { bodyStr ->
            val bytes = bodyStr.encodeToByteArray()
            val data = if (bytes.isEmpty()) {
                NSData()
            } else {
                bytes.usePinned { pinned ->
                    NSData.create(bytes = pinned.addressOf(0), length = bytes.size.toULong())
                }
            }
            urlRequest.setHTTPBody(data)
        }

        return suspendCancellableCoroutine { cont ->
            val task = session.dataTaskWithRequest(urlRequest) { data, response, error ->
                if (cont.isCancelled) return@dataTaskWithRequest
                if (error != null) {
                    cont.resumeWithException(mapError(error))
                    return@dataTaskWithRequest
                }
                val httpResp = response as? NSHTTPURLResponse
                if (httpResp == null) {
                    cont.resumeWithException(NetworkException(NetworkException.Kind.OTHER, message = "Non-HTTP response"))
                    return@dataTaskWithRequest
                }
                val bodyText = if (data != null && data.length > 0u) {
                    NSString.create(data = data, encoding = NSUTF8StringEncoding)?.toString().orEmpty()
                } else {
                    ""
                }
                cont.resume(HttpResponse(code = httpResp.statusCode.toInt(), body = bodyText))
            }
            cont.invokeOnCancellation { task.cancel() }
            task.resume()
        }
    }

    private fun mapError(error: NSError): NetworkException {
        val kind = when (error.code) {
            NSURLErrorTimedOut -> NetworkException.Kind.TIMEOUT
            NSURLErrorNotConnectedToInternet,
            NSURLErrorCannotFindHost,
            NSURLErrorCannotConnectToHost,
            NSURLErrorNetworkConnectionLost -> NetworkException.Kind.OFFLINE
            else -> NetworkException.Kind.OTHER
        }
        return NetworkException(kind = kind, message = error.localizedDescription)
    }
}

actual fun defaultHttpTransport(): HttpTransport = IosHttpTransport()
