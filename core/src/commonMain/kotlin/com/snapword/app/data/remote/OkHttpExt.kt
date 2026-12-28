package com.snapword.app.data.remote

import kotlinx.coroutines.CancellationException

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

inline fun <T> suspendRunCatching(block: () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        Result.failure(e)
    }

fun Throwable.isNetworkOfflineError(): Boolean =
    this is NetworkException && this.kind == NetworkException.Kind.OFFLINE

fun Throwable.isNetworkTimeoutError(): Boolean =
    this is NetworkException && this.kind == NetworkException.Kind.TIMEOUT
