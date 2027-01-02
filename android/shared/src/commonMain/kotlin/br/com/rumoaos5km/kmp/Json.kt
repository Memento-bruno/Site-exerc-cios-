package br.com.rumoaos5km.kmp

import kotlinx.serialization.json.Json as KJson
import kotlinx.serialization.json.JsonArray as KArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject as KObject
import kotlinx.serialization.json.JsonPrimitive

/*
 * JSONObject / JSONArray com a mesma API (o pedaço que o app usa) do org.json do Android,
 * para o mesmo código rodar no Android e no navegador. Os arquivos salvos continuam iguais.
 */

class JSONException(message: String) : RuntimeException(message)

/** Valor nulo explícito do JSON (o `JSONObject.NULL` do org.json). */
private object JsonNullValue { override fun toString() = "null" }

private fun wrap(value: Any?): Any? = when (value) {
    null -> null
    is JSONObject, is JSONArray, is String, is Boolean -> value
    is Int, is Long, is Double, is Float, is Short, is Byte -> value
    is Number -> value.toDouble()
    is Char -> value.toString()
    is Collection<*> -> JSONArray(value)
    is Array<*> -> JSONArray(value.toList())
    is Enum<*> -> value.name
    else -> value.toString()
}

private fun fromElement(e: JsonElement): Any = when (e) {
    is JsonNull -> JsonNullValue
    is KObject -> JSONObject().also { o -> e.forEach { (k, v) -> o.map[k] = fromElement(v) } }
    is KArray -> JSONArray().also { a -> e.forEach { a.list.add(fromElement(it)) } }
    is JsonPrimitive -> when {
        e.isString -> e.content
        e.content == "true" -> true
        e.content == "false" -> false
        else -> e.content.toLongOrNull()?.let { if (it in Int.MIN_VALUE..Int.MAX_VALUE) it.toInt() else it }
            ?: e.content.toDoubleOrNull() ?: e.content
    }
}

private fun parseElement(text: String): JsonElement = try {
    KJson.parseToJsonElement(text)
} catch (e: Exception) {
    throw JSONException("JSON inválido: ${e.message}")
}

private fun quote(s: String, sb: StringBuilder) {
    sb.append('"')
    for (c in s) {
        when (c) {
            '"' -> sb.append("\\\"")
            '\\' -> sb.append("\\\\")
            '\n' -> sb.append("\\n")
            '\r' -> sb.append("\\r")
            '\t' -> sb.append("\\t")
            '\b' -> sb.append("\\b")
            '\u000C' -> sb.append("\\f")
            else -> if (c < ' ') {
                sb.append("\\u"); sb.append(c.code.toString(16).padStart(4, '0'))
            } else sb.append(c)
        }
    }
    sb.append('"')
}

private fun numberText(n: Number): String = when (n) {
    is Double -> if (n.isNaN() || n.isInfinite()) throw JSONException("Número inválido") else
        if (n == kotlin.math.floor(n) && kotlin.math.abs(n) < 1e15) n.toLong().toString() else n.toString()
    is Float -> numberText(n.toDouble())
    else -> n.toString()
}

private fun write(v: Any?, sb: StringBuilder, indent: Int, level: Int) {
    when (v) {
        null, JsonNullValue -> sb.append("null")
        is String -> quote(v, sb)
        is Boolean -> sb.append(v)
        is Number -> sb.append(numberText(v))
        is JSONObject -> v.writeTo(sb, indent, level)
        is JSONArray -> v.writeTo(sb, indent, level)
        else -> quote(v.toString(), sb)
    }
}

private fun newline(sb: StringBuilder, indent: Int, level: Int) {
    if (indent <= 0) return
    sb.append('\n'); repeat(indent * level) { sb.append(' ') }
}

private fun asInt(v: Any?): Int? = when (v) {
    is Int -> v
    is Number -> v.toDouble().let { if (it.isNaN()) null else it.toInt() }
    is String -> v.trim().toIntOrNull() ?: v.trim().toDoubleOrNull()?.toInt()
    else -> null
}

private fun asLong(v: Any?): Long? = when (v) {
    is Long -> v
    is Number -> v.toDouble().let { if (it.isNaN()) null else if (v is Int) v.toLong() else it.toLong() }
    is String -> v.trim().toLongOrNull() ?: v.trim().toDoubleOrNull()?.toLong()
    else -> null
}

private fun asDouble(v: Any?): Double? = when (v) {
    is Number -> v.toDouble()
    is String -> v.trim().toDoubleOrNull()
    else -> null
}

private fun asBoolean(v: Any?): Boolean? = when (v) {
    is Boolean -> v
    is String -> when (v.lowercase()) { "true" -> true; "false" -> false; else -> null }
    else -> null
}

private fun asString(v: Any?): String? = when (v) {
    null, JsonNullValue -> null
    is String -> v
    is Number -> numberText(v)
    else -> v.toString()
}

class JSONObject() {
    internal val map = LinkedHashMap<String, Any?>()

    constructor(text: String) : this() {
        val e = parseElement(text)
        if (e !is KObject) throw JSONException("Não é um objeto JSON")
        e.forEach { (k, v) -> map[k] = fromElement(v) }
    }

    fun put(key: String, value: Any?): JSONObject {
        if (value == null) map.remove(key) else map[key] = wrap(value)
        return this
    }

    fun has(key: String): Boolean = map.containsKey(key)
    fun isNull(key: String): Boolean = map[key].let { it == null || it === JsonNullValue }
    fun length(): Int = map.size
    fun keys(): Iterator<String> = map.keys.toList().iterator()
    fun remove(key: String): Any? = map.remove(key)
    fun opt(key: String): Any? = map[key]?.takeIf { it !== JsonNullValue }

    fun get(key: String): Any = opt(key) ?: throw JSONException("JSONObject[\"$key\"] não encontrado.")
    fun getString(key: String): String = asString(get(key)) ?: throw JSONException("JSONObject[\"$key\"] não é texto.")
    fun getInt(key: String): Int = asInt(get(key)) ?: throw JSONException("JSONObject[\"$key\"] não é um número.")
    fun getLong(key: String): Long = asLong(get(key)) ?: throw JSONException("JSONObject[\"$key\"] não é um número.")
    fun getDouble(key: String): Double = asDouble(get(key)) ?: throw JSONException("JSONObject[\"$key\"] não é um número.")
    fun getBoolean(key: String): Boolean = asBoolean(get(key)) ?: throw JSONException("JSONObject[\"$key\"] não é booleano.")
    fun getJSONArray(key: String): JSONArray = get(key) as? JSONArray ?: throw JSONException("JSONObject[\"$key\"] não é uma lista.")
    fun getJSONObject(key: String): JSONObject = get(key) as? JSONObject ?: throw JSONException("JSONObject[\"$key\"] não é um objeto.")

    fun optString(key: String, fallback: String = ""): String = asString(opt(key)) ?: fallback
    fun optInt(key: String, fallback: Int = 0): Int = asInt(opt(key)) ?: fallback
    fun optLong(key: String, fallback: Long = 0L): Long = asLong(opt(key)) ?: fallback
    fun optDouble(key: String, fallback: Double = Double.NaN): Double = asDouble(opt(key)) ?: fallback
    fun optBoolean(key: String, fallback: Boolean = false): Boolean = asBoolean(opt(key)) ?: fallback
    fun optJSONArray(key: String): JSONArray? = opt(key) as? JSONArray
    fun optJSONObject(key: String): JSONObject? = opt(key) as? JSONObject

    internal fun writeTo(sb: StringBuilder, indent: Int, level: Int) {
        if (map.isEmpty()) { sb.append("{}"); return }
        sb.append('{')
        var first = true
        for ((k, v) in map) {
            if (!first) sb.append(',')
            first = false
            newline(sb, indent, level + 1)
            quote(k, sb)
            sb.append(if (indent > 0) ": " else ":")
            write(v, sb, indent, level + 1)
        }
        newline(sb, indent, level)
        sb.append('}')
    }

    override fun toString(): String = StringBuilder().also { writeTo(it, 0, 0) }.toString()
    fun toString(indent: Int): String = StringBuilder().also { writeTo(it, indent, 0) }.toString()

    companion object {
        val NULL: Any = JsonNullValue
    }
}

class JSONArray() {
    internal val list = ArrayList<Any?>()

    constructor(text: String) : this() {
        val e = parseElement(text)
        if (e !is KArray) throw JSONException("Não é uma lista JSON")
        e.forEach { list.add(fromElement(it)) }
    }

    constructor(values: Collection<*>) : this() {
        values.forEach { list.add(wrap(it) ?: JsonNullValue) }
    }

    fun put(value: Any?): JSONArray { list.add(wrap(value) ?: JsonNullValue); return this }
    fun length(): Int = list.size
    fun opt(i: Int): Any? = list.getOrNull(i)?.takeIf { it !== JsonNullValue }
    fun isNull(i: Int): Boolean = opt(i) == null

    fun get(i: Int): Any = opt(i) ?: throw JSONException("JSONArray[$i] não encontrado.")
    fun getString(i: Int): String = asString(get(i)) ?: throw JSONException("JSONArray[$i] não é texto.")
    fun getInt(i: Int): Int = asInt(get(i)) ?: throw JSONException("JSONArray[$i] não é um número.")
    fun getLong(i: Int): Long = asLong(get(i)) ?: throw JSONException("JSONArray[$i] não é um número.")
    fun getDouble(i: Int): Double = asDouble(get(i)) ?: throw JSONException("JSONArray[$i] não é um número.")
    fun getBoolean(i: Int): Boolean = asBoolean(get(i)) ?: throw JSONException("JSONArray[$i] não é booleano.")
    fun getJSONObject(i: Int): JSONObject = get(i) as? JSONObject ?: throw JSONException("JSONArray[$i] não é um objeto.")
    fun getJSONArray(i: Int): JSONArray = get(i) as? JSONArray ?: throw JSONException("JSONArray[$i] não é uma lista.")

    fun optString(i: Int, fallback: String = ""): String = asString(opt(i)) ?: fallback
    fun optInt(i: Int, fallback: Int = 0): Int = asInt(opt(i)) ?: fallback
    fun optLong(i: Int, fallback: Long = 0L): Long = asLong(opt(i)) ?: fallback
    fun optDouble(i: Int, fallback: Double = Double.NaN): Double = asDouble(opt(i)) ?: fallback
    fun optBoolean(i: Int, fallback: Boolean = false): Boolean = asBoolean(opt(i)) ?: fallback
    fun optJSONObject(i: Int): JSONObject? = opt(i) as? JSONObject
    fun optJSONArray(i: Int): JSONArray? = opt(i) as? JSONArray

    internal fun writeTo(sb: StringBuilder, indent: Int, level: Int) {
        if (list.isEmpty()) { sb.append("[]"); return }
        sb.append('[')
        list.forEachIndexed { i, v ->
            if (i > 0) sb.append(',')
            newline(sb, indent, level + 1)
            write(v, sb, indent, level + 1)
        }
        newline(sb, indent, level)
        sb.append(']')
    }

    override fun toString(): String = StringBuilder().also { writeTo(it, 0, 0) }.toString()
    fun toString(indent: Int): String = StringBuilder().also { writeTo(it, indent, 0) }.toString()
}
