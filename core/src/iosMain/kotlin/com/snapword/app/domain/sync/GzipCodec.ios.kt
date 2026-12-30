package com.snapword.app.domain.sync

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.UByteVar
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.sizeOf
import kotlinx.cinterop.usePinned
import platform.zlib.MAX_WBITS
import platform.zlib.ZLIB_VERSION
import platform.zlib.Z_BUF_ERROR
import platform.zlib.Z_DEFAULT_COMPRESSION
import platform.zlib.Z_DEFAULT_STRATEGY
import platform.zlib.Z_DEFLATED
import platform.zlib.Z_FINISH
import platform.zlib.Z_NO_FLUSH
import platform.zlib.Z_OK
import platform.zlib.Z_STREAM_END
import platform.zlib.deflate
import platform.zlib.deflateEnd
import platform.zlib.deflateInit2_
import platform.zlib.inflate
import platform.zlib.inflateEnd
import platform.zlib.inflateInit2_
import platform.zlib.z_stream

@OptIn(ExperimentalForeignApi::class)
actual object GzipCodec {
    private const val CHUNK_SIZE = 8192
    private const val GZIP_WINDOW_BITS = MAX_WBITS + 16

    actual fun compress(data: ByteArray): ByteArray = memScoped {
        val strm = alloc<z_stream>()
        strm.zalloc = null
        strm.zfree = null
        strm.opaque = null

        val initRes = deflateInit2_(
            strm.ptr,
            Z_DEFAULT_COMPRESSION,
            Z_DEFLATED,
            GZIP_WINDOW_BITS,
            8,
            Z_DEFAULT_STRATEGY,
            ZLIB_VERSION,
            sizeOf<z_stream>().toInt()
        )
        if (initRes != Z_OK) {
            throw IllegalStateException("Gzip başlatılamadı (kod=$initRes).")
        }

        val inputBuf = if (data.isEmpty()) ByteArray(1) else data
        val outChunk = ByteArray(CHUNK_SIZE)
        val chunks = ArrayList<ByteArray>()
        var totalOut = 0

        try {
            inputBuf.usePinned { inPinned ->
                outChunk.usePinned { outPinned ->
                    strm.next_in = inPinned.addressOf(0).reinterpret<UByteVar>()
                    strm.avail_in = data.size.toUInt()

                    var done = false
                    while (!done) {
                        strm.next_out = outPinned.addressOf(0).reinterpret<UByteVar>()
                        strm.avail_out = CHUNK_SIZE.toUInt()
                        val ret = deflate(strm.ptr, Z_FINISH)
                        if (ret != Z_OK && ret != Z_STREAM_END && ret != Z_BUF_ERROR) {
                            throw IllegalStateException("Gzip sıkıştırma hatası (kod=$ret).")
                        }
                        val produced = CHUNK_SIZE - strm.avail_out.toInt()
                        if (produced > 0) {
                            chunks.add(outChunk.copyOf(produced))
                            totalOut += produced
                        }
                        if (ret == Z_STREAM_END) {
                            done = true
                        } else if (produced == 0 && ret == Z_BUF_ERROR) {
                            throw IllegalStateException("Gzip sıkıştırma tamamlanamadı.")
                        }
                    }
                }
            }
        } finally {
            deflateEnd(strm.ptr)
        }

        val result = ByteArray(totalOut)
        var offset = 0
        for (c in chunks) {
            c.copyInto(result, destinationOffset = offset)
            offset += c.size
        }
        result
    }

    actual fun decompress(gzipBytes: ByteArray, maxBytes: Long): ByteArray = memScoped {
        if (gzipBytes.isEmpty()) {
            throw IllegalStateException("Geçersiz gzip verisi.")
        }
        val strm = alloc<z_stream>()
        strm.zalloc = null
        strm.zfree = null
        strm.opaque = null

        val initRes = inflateInit2_(
            strm.ptr,
            GZIP_WINDOW_BITS,
            ZLIB_VERSION,
            sizeOf<z_stream>().toInt()
        )
        if (initRes != Z_OK) {
            throw IllegalStateException("Gzip açıcı başlatılamadı (kod=$initRes).")
        }

        val outChunk = ByteArray(CHUNK_SIZE)
        val chunks = ArrayList<ByteArray>()
        var totalOut = 0L

        try {
            gzipBytes.usePinned { inPinned ->
                outChunk.usePinned { outPinned ->
                    strm.next_in = inPinned.addressOf(0).reinterpret<UByteVar>()
                    strm.avail_in = gzipBytes.size.toUInt()

                    var done = false
                    while (!done) {
                        strm.next_out = outPinned.addressOf(0).reinterpret<UByteVar>()
                        strm.avail_out = CHUNK_SIZE.toUInt()
                        val ret = inflate(strm.ptr, Z_NO_FLUSH)
                        val produced = CHUNK_SIZE - strm.avail_out.toInt()
                        if (produced > 0) {
                            totalOut += produced
                            if (totalOut > maxBytes) {
                                throw IllegalStateException("Eşitleme dosyası izin verilen boyutu aşıyor.")
                            }
                            chunks.add(outChunk.copyOf(produced))
                        }
                        when (ret) {
                            Z_STREAM_END -> done = true
                            Z_OK -> {
                                if (produced == 0 && strm.avail_in == 0u) {
                                    throw IllegalStateException("Eksik gzip verisi.")
                                }
                            }
                            Z_BUF_ERROR -> {
                                if (produced == 0) {
                                    throw IllegalStateException("Eksik veya bozuk gzip verisi.")
                                }
                            }
                            else -> throw IllegalStateException("Bozuk gzip verisi (kod=$ret).")
                        }
                    }
                }
            }
        } finally {
            inflateEnd(strm.ptr)
        }

        val result = ByteArray(totalOut.toInt())
        var offset = 0
        for (c in chunks) {
            c.copyInto(result, destinationOffset = offset)
            offset += c.size
        }
        result
    }
}
