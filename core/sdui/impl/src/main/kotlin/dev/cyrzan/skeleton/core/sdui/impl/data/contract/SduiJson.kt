package dev.cyrzan.skeleton.core.sdui.impl.data.contract

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.decodeFromJsonElement

/** Separate from the app's Json: SDUI needs `coerceInputValues` (unknown enum -> default). */
internal val SduiJson = Json {
    ignoreUnknownKeys = true
    coerceInputValues = true
    explicitNulls = false
}

// Helpers of the parsers: read one element without letting its errors escape.

/** [T] from [element], or `null` when it does not fit. */
internal inline fun <reified T> decodeOrNull(element: JsonElement): T? = try {
    SduiJson.decodeFromJsonElement<T>(element)
} catch (e: IllegalArgumentException) {
    // SerializationException is an IllegalArgumentException.
    null
}

/** [T] from [element]; throws [IllegalArgumentException] when it does not fit or is not an object. */
internal inline fun <reified T> decodeObject(element: JsonElement?): T =
    SduiJson.decodeFromJsonElement<T>(requireNotNull(element as? JsonObject) { "not an object" })

/** A string field; `null` when missing or not a string (numbers are not texts). */
internal fun JsonObject.string(key: String): String? =
    (this[key] as? JsonPrimitive)?.takeIf { it.isString }?.contentOrNull
