package br.com.rumoaos5km.kmp

import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToLong

/*
 * String.format do Java, só com o que o app usa: %d, %s, %f com largura, zeros, casas decimais e
 * separador de milhares (%,d). Com Locale pt-BR, decimais com vírgula e milhares com ponto.
 */

fun String.format(vararg args: Any?): String = formatJava(Locale.ROOT, this, args)
fun String.format(locale: Locale, vararg args: Any?): String = formatJava(locale, this, args)
fun String.Companion.format(format: String, vararg args: Any?): String = formatJava(Locale.ROOT, format, args)
fun String.Companion.format(locale: Locale, format: String, vararg args: Any?): String = formatJava(locale, format, args)

private val SPEC = Regex("%([-0,+ ]*)(\\d+)?(?:\\.(\\d+))?([dsfx%n])")

private fun formatJava(locale: Locale, fmt: String, args: Array<out Any?>): String {
    var next = 0
    return SPEC.replace(fmt) { m ->
        val flags = m.groupValues[1]
        val width = m.groupValues[2].toIntOrNull() ?: 0
        val precision = m.groupValues[3].toIntOrNull()
        val conv = m.groupValues[4]
        if (conv == "%") return@replace "%"
        if (conv == "n") return@replace "\n"
        val arg = args.getOrNull(next++)
        val decimalSep = if (locale.brazilian) ',' else '.'
        val groupSep = if (locale.brazilian) '.' else ','
        var body = when (conv) {
            "d" -> {
                val n = when (arg) { is Number -> arg.toLong(); else -> arg.toString().toLong() }
                val digits = abs(n).toString()
                val grouped = if (',' in flags) groupThousands(digits, groupSep) else digits
                (if (n < 0) "-" else if ('+' in flags) "+" else "") + grouped
            }
            "x" -> (arg as Number).toLong().toString(16)
            "f" -> {
                val v = (arg as Number).toDouble()
                fixed(v, precision ?: 6, decimalSep, if (',' in flags) groupSep else null).let { if ('+' in flags && v >= 0) "+$it" else it }
            }
            else -> arg.toString()
        }
        if (body.length < width) {
            body = when {
                '-' in flags -> body.padEnd(width)
                '0' in flags && conv != "s" -> {
                    val neg = body.startsWith("-") || body.startsWith("+")
                    if (neg) body[0] + body.drop(1).padStart(width - 1, '0') else body.padStart(width, '0')
                }
                else -> body.padStart(width)
            }
        }
        body
    }
}

/** Número com [decimals] casas (arredondamento "half up", como o Java). */
fun fixed(v: Double, decimals: Int, decimalSep: Char = '.', groupSep: Char? = null): String {
    if (v.isNaN()) return "NaN"
    if (v.isInfinite()) return if (v > 0) "Infinity" else "-Infinity"
    val factor = 10.0.pow(decimals)
    val scaled = (abs(v) * factor + 1e-9).let { kotlin.math.floor(it + 0.5) }
    val neg = v < 0 && scaled > 0
    val whole = (scaled / factor).toLong()
    val frac = (scaled - whole * factor).roundToLong()
    val wholeText = whole.toString().let { if (groupSep != null) groupThousands(it, groupSep) else it }
    val text = if (decimals > 0) wholeText + decimalSep + frac.toString().padStart(decimals, '0') else wholeText
    return if (neg) "-$text" else text
}

/** Tira acentos ("tríceps" → "triceps"), como Normalizer.NFD + remover marcas. */
fun stripAccents(s: String): String {
    val sb = StringBuilder(s.length)
    for (c in s) sb.append(ACCENTS[c] ?: c)
    return sb.toString()
}

private val ACCENTS: Map<Char, Char> = buildMap {
    fun add(chars: String, base: Char) = chars.forEach { put(it, base) }
    add("áàâãäåā", 'a'); add("ÁÀÂÃÄÅĀ", 'A')
    add("éèêëē", 'e'); add("ÉÈÊËĒ", 'E')
    add("íìîïī", 'i'); add("ÍÌÎÏĪ", 'I')
    add("óòôõöō", 'o'); add("ÓÒÔÕÖŌ", 'O')
    add("úùûüū", 'u'); add("ÚÙÛÜŪ", 'U')
    add("ç", 'c'); add("Ç", 'C'); add("ñ", 'n'); add("Ñ", 'N')
    add("ýÿ", 'y'); add("Ý", 'Y')
}

