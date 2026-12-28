@file:OptIn(kotlinx.cinterop.BetaInteropApi::class)

package com.snapword.app.platform

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import platform.Foundation.NSDate
import platform.Foundation.NSLocale
import platform.Foundation.NSString
import platform.Foundation.create
import platform.Foundation.preferredLanguages
import platform.Foundation.precomposedStringWithCompatibilityMapping
import platform.Foundation.timeIntervalSince1970

actual fun nowMillis(): Long = (NSDate().timeIntervalSince1970 * 1000.0).toLong()

actual fun String.lowercaseTr(): String {
    if (isEmpty()) return this
    val sb = StringBuilder(length)
    for (ch in this) {
        when (ch) {
            'I' -> sb.append('ı')
            'İ' -> sb.append('i')
            else -> sb.append(ch.lowercaseChar())
        }
    }
    return sb.toString()
}

actual fun String.toNfkc(): String =
    NSString.create(string = this).precomposedStringWithCompatibilityMapping

actual fun defaultSystemLanguageCode(): String {
    val preferred = NSLocale.preferredLanguages.firstOrNull() as? String
    return preferred?.substringBefore('-')?.substringBefore('_')?.lowercase() ?: "en"
}

actual val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
