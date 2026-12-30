package com.snapword.app.domain.sync

actual object GzipCodec {
    actual fun compress(data: ByteArray): ByteArray =
        throw UnsupportedOperationException("iOS gzip sync pending")

    actual fun decompress(gzipBytes: ByteArray, maxBytes: Long): ByteArray =
        throw UnsupportedOperationException("iOS gzip sync pending")
}
