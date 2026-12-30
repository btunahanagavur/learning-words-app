package com.snapword.app.domain.sync

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

actual object GzipCodec {
    actual fun compress(data: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        GZIPOutputStream(out).use { gz -> gz.write(data) }
        return out.toByteArray()
    }

    actual fun decompress(gzipBytes: ByteArray, maxBytes: Long): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0L
        GZIPInputStream(ByteArrayInputStream(gzipBytes)).use { gz ->
            while (true) {
                val read = gz.read(buf)
                if (read <= 0) break
                total += read
                if (total > maxBytes) {
                    throw IllegalStateException("Eşitleme dosyası izin verilen boyutu aşıyor.")
                }
                out.write(buf, 0, read)
            }
        }
        return out.toByteArray()
    }
}
