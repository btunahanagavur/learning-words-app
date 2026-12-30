package com.snapword.app.data.remote

actual fun createProxyHttpTransport(
    proxyBaseUrl: String,
    allowLocalHttpForTests: Boolean
): HttpTransport {
    AllowedRemoteHosts.validateProxyUrl(proxyBaseUrl, allowHttpForLocalTests = allowLocalHttpForTests)
    return IosHttpTransport()
}
