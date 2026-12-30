package com.snapword.app.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import com.snapword.app.domain.classroom.QrImageDecoder
import com.snapword.app.domain.classroom.QrMatrix

@Composable
fun QrCodeBox(
    matrix: QrMatrix,
    modifier: Modifier = Modifier
) {
    val quiet = 4
    Canvas(
        modifier = modifier
            .aspectRatio(1f)
            .background(Color.White)
    ) {
        val total = matrix.size + quiet * 2
        val cell = size.width / total.toFloat()
        drawRect(Color.White)
        for (y in 0 until matrix.size) {
            for (x in 0 until matrix.size) {
                if (matrix.get(x, y)) {
                    drawRect(
                        color = Color.Black,
                        topLeft = Offset((x + quiet) * cell, (y + quiet) * cell),
                        size = Size(cell + 0.35f, cell + 0.35f)
                    )
                }
            }
        }
    }
}

object AndroidQrScanner {
    fun scanQrCode(
        context: Context,
        onResult: (String) -> Unit,
        onCancelled: () -> Unit = {},
        onUnavailable: (String) -> Unit
    ) {
        runCatching {
            val options = GmsBarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                .enableAutoZoom()
                .build()
            val scanner = GmsBarcodeScanning.getClient(context, options)
            scanner.startScan()
                .addOnSuccessListener { barcode ->
                    val raw = barcode.rawValue?.trim()
                    if (!raw.isNullOrEmpty()) onResult(raw) else onCancelled()
                }
                .addOnCanceledListener { onCancelled() }
                .addOnFailureListener { err ->
                    onUnavailable(err.localizedMessage ?: "QR tarayıcı kullanılamıyor.")
                }
        }.onFailure { err ->
            onUnavailable(err.localizedMessage ?: "QR tarayıcı kullanılamıyor.")
        }
    }

    fun decodeQrFromUri(context: Context, uri: Uri): String? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, bounds)
        } ?: return null
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / sample > 1800 || bounds.outHeight / sample > 1800) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val bmp = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, opts)
        } ?: return null
        try {
            val pixels = IntArray(bmp.width * bmp.height)
            bmp.getPixels(pixels, 0, bmp.width, 0, 0, bmp.width, bmp.height)
            QrImageDecoder.decodeRgb(bmp.width, bmp.height, pixels)
        } finally {
            bmp.recycle()
        }
    }.getOrNull()
}
