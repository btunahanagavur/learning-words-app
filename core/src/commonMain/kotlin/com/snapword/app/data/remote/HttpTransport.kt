package com.snapword.app.data.remote

class HttpRequest(
    val url: String,
    val method: String = "GET",
    val headers: Map<String, String> = emptyMap(),
    val body: String? = null
)

class HttpResponse(
    val code: Int,
    val body: String,
    val headers: Map<String, String> = emptyMap()
) {
    val isSuccessful: Boolean get() = code in 200..299
}

class NetworkException(
    val kind: Kind,
    cause: Throwable? = null,
    override val message: String? = cause?.message
) : Exception(message, cause) {
    enum class Kind { OFFLINE, TIMEOUT, OTHER }
}

interface HttpTransport {
    suspend fun execute(request: HttpRequest, timeoutMs: Long = 25_000L): HttpResponse
}

expect fun defaultHttpTransport(): HttpTransport
