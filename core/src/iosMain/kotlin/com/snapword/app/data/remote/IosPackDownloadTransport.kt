package com.snapword.app.data.remote

actual fun defaultPackDownloadTransport(): PackDownloadTransport = object : PackDownloadTransport {
    override suspend fun downloadBytes(url: String, maxBytes: Long, timeoutMs: Long): ByteArray {
        throw UnsupportedOperationException("iOS frozen")
    }
}
