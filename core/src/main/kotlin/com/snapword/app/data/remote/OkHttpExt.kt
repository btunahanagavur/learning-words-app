package com.snapword.app.data.remote

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import kotlin.coroutines.resumeWithException

class LookupException(
    message: String,
    val isConfigError: Boolean = false,
    val isNetworkOffline: Boolean = false,
    val isRateLimit: Boolean = false,
    val isTransient: Boolean = false,
    val uiMessage: com.snapword.app.i18n.UiMessage? = null
) : Exception(message)

data class KeyWordHint(
    val word: String,
    val turkish: String
)

data class SentenceTranslation(
    val original: String,
    val translation: String,
    val keyWords: List<KeyWordHint> = emptyList(),
    val wasTruncated: Boolean = false
)

suspend fun <T> OkHttpClient.await(request: Request, read: (Response) -> T): T =
    suspendCancellableCoroutine { cont ->
        val call = newCall(request)
        cont.invokeOnCancellation { call.cancel() }
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (cont.isCancelled) return
                cont.resumeWithException(e)
            }

            override fun onResponse(call: Call, response: Response) {
                if (cont.isCancelled) {
                    response.close()
                    return
                }
                val result = runCatching { response.use(read) }
                cont.resumeWith(result)
            }
        })
    }

inline fun <T> suspendRunCatching(block: () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        Result.failure(e)
    }

fun Throwable.isNetworkOfflineError(): Boolean = when (this) {
    is UnknownHostException,
    is ConnectException,
    is NoRouteToHostException,
    is SocketException -> true
    is SocketTimeoutException -> false
    is IOException -> true
    else -> false
}
