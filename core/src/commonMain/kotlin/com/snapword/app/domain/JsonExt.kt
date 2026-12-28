package com.snapword.app.domain

import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull

fun JsonObject.optString(key: String): String =
    (this[key] as? JsonPrimitive)
        ?.takeIf { it !is JsonNull }
        ?.content
        ?.trim()
        ?.takeIf { it != "null" }
        .orEmpty()

/** Preserves literal `"null"` string values (e.g., the English word "null") while skipping JSON `null`. */
fun JsonObject.optRawString(key: String): String =
    (this[key] as? JsonPrimitive)
        ?.takeIf { it !is JsonNull }
        ?.content
        ?.trim()
        .orEmpty()

fun JsonObject.optBoolean(key: String, default: Boolean): Boolean =
    (this[key] as? JsonPrimitive)?.booleanOrNull ?: default

fun JsonObject.optInt(key: String, default: Int): Int =
    (this[key] as? JsonPrimitive)?.intOrNull ?: default

fun JsonObject.optLong(key: String, default: Long): Long =
    (this[key] as? JsonPrimitive)?.longOrNull ?: default

fun JsonObject.optDouble(key: String, default: Double): Double =
    (this[key] as? JsonPrimitive)?.doubleOrNull ?: default
