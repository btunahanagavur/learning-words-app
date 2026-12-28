package com.snapword.app.data.remote

object ModelCatalog {
    const val DEFAULT_MODEL = "gemini-3.5-flash-lite"
    val SUGGESTED_MODELS = listOf("gemini-3.5-flash-lite", "gemini-3.6-flash", "gemma-4-31b-it")
    val FALLBACK_MODELS = listOf("gemini-3.5-flash-lite", "gemma-4-31b-it", "gemini-3.6-flash")

    val DEPRECATED_MODELS = setOf(
        "gemini-2.5-flash",
        "gemini-2.5-pro",
        "gemini-2.5-flash-lite",
        "gemini-2.0-flash",
        "gemini-2.0-flash-lite",
        "gemini-3.5-flash"
    )
}
