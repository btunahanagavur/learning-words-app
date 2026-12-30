package com.snapword.app.domain.sync

expect object GzipCodec {
    fun compress(data: ByteArray): ByteArray
    fun decompress(gzipBytes: ByteArray, maxBytes: Long = DEFAULT_MAX_GZIP_BYTES): ByteArray
}

const val DEFAULT_MAX_GZIP_BYTES: Long = 20L * 1024L * 1024L
