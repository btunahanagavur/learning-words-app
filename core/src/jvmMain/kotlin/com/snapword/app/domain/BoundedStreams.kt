package com.snapword.app.domain

import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream

/** Dışarıdan gelen dosyaları belleğe tamamen yüklemeden boyut sınırıyla okur. */
fun InputStream.readAtMost(max: Int): ByteArray {
    require(max >= 0) { "Geçersiz dosya sınırı" }
    val out = ByteArrayOutputStream()
    val buf = ByteArray(16 * 1024)
    while (true) {
        val n = read(buf)
        if (n < 0) return out.toByteArray()
        require(out.size() + n <= max) { "Dosya çok büyük" }
        out.write(buf, 0, n)
    }
}

fun File.readAtMost(max: Int): ByteArray {
    require(length() <= max.toLong()) { "Dosya çok büyük" }
    return inputStream().use { it.readAtMost(max) }
}
