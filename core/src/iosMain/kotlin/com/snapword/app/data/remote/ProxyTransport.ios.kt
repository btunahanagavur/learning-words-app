package com.snapword.app.data.remote

actual fun createProxyHttpTransport(
    proxyBaseUrl: String,
    allowLocalHttpForTests: Boolean
): HttpTransport {
    val host = AllowedRemoteHosts.validateProxyUrl(proxyBaseUrl, allowHttpForLocalTests = allowLocalHttpForTests)
    return IosHttpTransport(
        allowedHosts = setOf(host),
        allowLocalHttpForTests = allowLocalHttpForTests
    )
}
