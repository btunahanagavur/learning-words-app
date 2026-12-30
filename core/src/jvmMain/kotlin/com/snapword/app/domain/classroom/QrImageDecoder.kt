package com.snapword.app.domain.classroom

import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.GlobalHistogramBinarizer
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader

object QrImageDecoder {
    fun decodeRgb(width: Int, height: Int, argbPixels: IntArray): String? {
        if (width <= 0 || height <= 0 || argbPixels.size < width * height) return null
        val source = RGBLuminanceSource(width, height, argbPixels)
        val hints = mapOf(
            DecodeHintType.CHARACTER_SET to "UTF-8",
            DecodeHintType.TRY_HARDER to true,
            DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE)
        )
        val reader = QRCodeReader()
        val hybrid = runCatching { reader.decode(BinaryBitmap(HybridBinarizer(source)), hints).text }.getOrNull()
        if (!hybrid.isNullOrEmpty()) return hybrid
        reader.reset()
        val global = runCatching { reader.decode(BinaryBitmap(GlobalHistogramBinarizer(source)), hints).text }.getOrNull()
        if (!global.isNullOrEmpty()) return global
        reader.reset()
        val pureHints = hints + (DecodeHintType.PURE_BARCODE to true)
        return runCatching { reader.decode(BinaryBitmap(HybridBinarizer(source)), pureHints).text }.getOrNull()
    }
}
