package com.snapword.app.data.remote

const val MAX_PACK_BYTES: Long = 5L * 1024L * 1024L

interface PackDownloadTransport {
    suspend fun downloadBytes(
        url: String,
        maxBytes: Long = MAX_PACK_BYTES,
        timeoutMs: Long = 30_000L
    ): ByteArray
}

expect fun defaultPackDownloadTransport(): PackDownloadTransport
