package com.snapword.app.data.remote

actual fun createProxyHttpTransport(
    proxyBaseUrl: String,
    allowLocalHttpForTests: Boolean
): HttpTransport {
    val host = AllowedRemoteHosts.validateProxyUrl(proxyBaseUrl, allowHttpForLocalTests = allowLocalHttpForTests)
    return OkHttpTransport(
        client = HttpClientFactory.client,
        allowedHosts = setOf(host),
        allowLocalHttpForTests = allowLocalHttpForTests
    )
}
