package app.sinceus.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull

/*
 * Lesen von JSON auf allen Plattformen. Die Helfer verhalten sich wie org.json, das die App
 * bis Version 3.6 benutzt hat: Fehlt ein Wert oder ist er null, gilt der Standardwert;
 * "get…" bricht bei fehlenden oder falschen Werten ab. So lesen alle Versionen dieselben Dateien.
 */

internal fun parseArray(text: String): JsonArray = Json.parseToJsonElement(text) as JsonArray
internal fun parseObject(text: String): JsonObject = Json.parseToJsonElement(text) as JsonObject

private fun JsonElement?.isMissing(): Boolean = this == null || this is JsonNull

/** Fehlt der Wert oder ist er null? */
internal fun JsonObject.isNull(key: String): Boolean = this[key].isMissing()
internal fun JsonObject.has(key: String): Boolean = key in this

internal fun JsonObject.getString(key: String): String {
    val p = this[key] as? JsonPrimitive
    require(p != null && p.isString) { "$key ist kein Text" }
    return p.content
}

internal fun JsonObject.optString(key: String, fallback: String = ""): String = this[key].text(fallback)

internal fun JsonObject.getLong(key: String): Long = this[key].number() ?: throw IllegalArgumentException("$key ist keine Zahl")
internal fun JsonObject.optLong(key: String, fallback: Long = 0): Long = this[key].number() ?: fallback
internal fun JsonObject.optInt(key: String, fallback: Int = 0): Int = this[key].number()?.toInt() ?: fallback

internal fun JsonObject.optDouble(key: String, fallback: Double): Double =
    (this[key] as? JsonPrimitive)?.takeIf { it !is JsonNull }?.let { it.doubleOrNull ?: it.content.toDoubleOrNull() } ?: fallback

internal fun JsonObject.optBoolean(key: String, fallback: Boolean): Boolean =
    (this[key] as? JsonPrimitive)?.takeIf { it !is JsonNull }?.let { it.booleanOrNull ?: it.content.lowercase().toBooleanStrictOrNull() } ?: fallback

internal fun JsonObject.getArray(key: String): JsonArray = this[key] as? JsonArray ?: throw IllegalArgumentException("$key ist keine Liste")
internal fun JsonObject.optArray(key: String): JsonArray? = this[key] as? JsonArray
internal fun JsonObject.optObject(key: String): JsonObject? = this[key] as? JsonObject

internal fun JsonArray.getObject(index: Int): JsonObject = this[index] as? JsonObject ?: throw IllegalArgumentException("Eintrag $index ist kein Objekt")
internal fun JsonArray.optObject(index: Int): JsonObject? = getOrNull(index) as? JsonObject

internal fun JsonArray.getString(index: Int): String {
    val p = this[index] as? JsonPrimitive
    require(p != null && p.isString) { "Eintrag $index ist kein Text" }
    return p.content
}

internal fun JsonArray.optString(index: Int): String = getOrNull(index).text("")

/** Text wie org.json: Zahlen und Wahrheitswerte als Text, null und Fehlendes als [fallback] */
private fun JsonElement?.text(fallback: String): String = when {
    isMissing() -> fallback
    this is JsonPrimitive -> content
    else -> toString()
}

/** Ganze Zahl, auch aus Text oder Kommazahl (wird abgeschnitten), wie org.json */
private fun JsonElement?.number(): Long? {
    val p = this as? JsonPrimitive ?: return null
    if (p is JsonNull) return null
    return p.longOrNull ?: (p.doubleOrNull ?: p.content.toDoubleOrNull())?.takeIf { it.isFinite() }?.toLong()
}

/** Liste von Texten als JSON */
internal fun stringArray(values: List<String>): JsonArray = JsonArray(values.map { JsonPrimitive(it) })
