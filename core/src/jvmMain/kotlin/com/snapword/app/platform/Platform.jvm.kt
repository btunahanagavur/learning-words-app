package com.snapword.app.platform

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import java.text.Normalizer
import java.util.Locale

private val TR_LOCALE: Locale = Locale.forLanguageTag("tr-TR")

actual fun nowMillis(): Long = System.currentTimeMillis()

actual fun String.lowercaseTr(): String = this.lowercase(TR_LOCALE)

actual fun String.toNfkc(): String = Normalizer.normalize(this, Normalizer.Form.NFKC)

actual fun defaultSystemLanguageCode(): String = Locale.getDefault().language

actual val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
