package com.snapword.app.platform

import kotlinx.coroutines.CoroutineDispatcher

expect fun nowMillis(): Long

expect fun String.lowercaseTr(): String

expect fun String.toNfkc(): String

expect fun defaultSystemLanguageCode(): String

expect val ioDispatcher: CoroutineDispatcher
