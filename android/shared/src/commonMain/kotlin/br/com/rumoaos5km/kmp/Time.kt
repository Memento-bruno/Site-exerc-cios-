@file:OptIn(kotlin.time.ExperimentalTime::class)

package br.com.rumoaos5km.kmp

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.daysUntil
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.number
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.LocalDate as KDate
import kotlinx.datetime.LocalDateTime as KDateTime
import kotlin.time.Clock
import kotlin.time.Instant as KInstant

/*
 * Pedaço do java.time que o app usa (Instant, LocalDate, Duration, YearMonth, formatação em pt-BR),
 * escrito sobre o kotlinx-datetime para rodar igual no Android e no navegador.
 * A precisão é de milissegundos (é o que os arquivos salvos guardam).
 */

class Instant private constructor(private val millis: Long) : Comparable<Instant> {
    fun toEpochMilli(): Long = millis
    val epochSecond: Long get() = millis.floorDiv(1000L)
    fun plusSeconds(s: Long): Instant = Instant(millis + s * 1000L)
    fun minusSeconds(s: Long): Instant = Instant(millis - s * 1000L)
    fun plusMillis(ms: Long): Instant = Instant(millis + ms)
    fun minusMillis(ms: Long): Instant = Instant(millis - ms)
    fun plus(d: Duration): Instant = Instant(millis + d.toMillis())
    fun minus(d: Duration): Instant = Instant(millis - d.toMillis())
    fun isBefore(o: Instant): Boolean = millis < o.millis
    fun isAfter(o: Instant): Boolean = millis > o.millis
    fun atZone(zone: ZoneId): ZonedDateTime = ZonedDateTime(this, zone)
    override fun compareTo(other: Instant): Int = millis.compareTo(other.millis)
    override fun equals(other: Any?): Boolean = other is Instant && other.millis == millis
    override fun hashCode(): Int = millis.hashCode()
    override fun toString(): String = KInstant.fromEpochMilliseconds(millis).toString()
    internal fun k(): KInstant = KInstant.fromEpochMilliseconds(millis)

    companion object {
        fun now(): Instant = Instant(Clock.System.now().toEpochMilliseconds())
        fun ofEpochMilli(ms: Long): Instant = Instant(ms)
        fun ofEpochSecond(s: Long): Instant = Instant(s * 1000L)
        /** Texto ISO-8601, ex.: "2027-01-01T10:00:00Z". */
        fun parse(text: CharSequence): Instant = Instant(KInstant.parse(text.toString()).toEpochMilliseconds())
        val EPOCH: Instant = Instant(0L)
        val MIN: Instant = Instant(Long.MIN_VALUE / 4)
        val MAX: Instant = Instant(Long.MAX_VALUE / 4)
    }
}

class Duration private constructor(private val millis: Long) : Comparable<Duration> {
    fun toMillis(): Long = millis
    val seconds: Long get() = millis.floorDiv(1000L)
    fun toSeconds(): Long = seconds
    fun toMinutes(): Long = millis / 60_000L
    fun toHours(): Long = millis / 3_600_000L
    fun toDays(): Long = millis / 86_400_000L
    val isNegative: Boolean get() = millis < 0
    val isZero: Boolean get() = millis == 0L
    fun plus(o: Duration) = Duration(millis + o.millis)
    fun minus(o: Duration) = Duration(millis - o.millis)
    fun plusSeconds(s: Long) = Duration(millis + s * 1000L)
    override fun compareTo(other: Duration): Int = millis.compareTo(other.millis)
    override fun equals(other: Any?): Boolean = other is Duration && other.millis == millis
    override fun hashCode(): Int = millis.hashCode()

    companion object {
        fun between(a: Instant, b: Instant): Duration = Duration(b.toEpochMilli() - a.toEpochMilli())
        fun ofSeconds(s: Long): Duration = Duration(s * 1000L)
        fun ofMillis(ms: Long): Duration = Duration(ms)
        fun ofMinutes(m: Long): Duration = Duration(m * 60_000L)
        val ZERO: Duration = Duration(0L)
    }
}

class ZoneId private constructor(internal val tz: TimeZone) {
    override fun equals(other: Any?) = other is ZoneId && other.tz == tz
    override fun hashCode() = tz.hashCode()
    override fun toString() = tz.id
    companion object {
        fun systemDefault(): ZoneId = ZoneId(TimeZone.currentSystemDefault())
        fun of(id: String): ZoneId = ZoneId(TimeZone.of(id))
        val UTC: ZoneId = ZoneId(TimeZone.UTC)
    }
}

enum class DayOfWeek {
    MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY, SATURDAY, SUNDAY;

    /** 1 = segunda ... 7 = domingo (igual ao java.time). */
    val value: Int get() = ordinal + 1
    fun plus(days: Long): DayOfWeek = entries[Math.floorMod((ordinal + days).toInt(), 7)]
    fun minus(days: Long): DayOfWeek = plus(-days)

    companion object {
        fun of(v: Int): DayOfWeek = entries[v - 1]
    }
}

fun interface TemporalAdjuster { fun adjustInto(d: LocalDate): LocalDate }

object TemporalAdjusters {
    fun previousOrSame(dow: DayOfWeek) = TemporalAdjuster { d -> d.minusDays(((d.dayOfWeek.value - dow.value + 7) % 7).toLong()) }
    fun nextOrSame(dow: DayOfWeek) = TemporalAdjuster { d -> d.plusDays(((dow.value - d.dayOfWeek.value + 7) % 7).toLong()) }
    fun previous(dow: DayOfWeek) = TemporalAdjuster { d ->
        val n = (d.dayOfWeek.value - dow.value + 7) % 7
        d.minusDays((if (n == 0) 7 else n).toLong())
    }
    fun next(dow: DayOfWeek) = TemporalAdjuster { d ->
        val n = (dow.value - d.dayOfWeek.value + 7) % 7
        d.plusDays((if (n == 0) 7 else n).toLong())
    }
    fun firstDayOfMonth() = TemporalAdjuster { d -> d.withDayOfMonth(1) }
    fun lastDayOfMonth() = TemporalAdjuster { d -> d.withDayOfMonth(d.lengthOfMonth()) }
}

class LocalDate private constructor(internal val d: KDate) : Comparable<LocalDate> {
    val year: Int get() = d.year
    val monthValue: Int get() = d.month.number
    val dayOfMonth: Int get() = d.day
    val dayOfWeek: DayOfWeek get() = DayOfWeek.of(d.dayOfWeek.isoDayNumber)
    val dayOfYear: Int get() = d.dayOfYear

    fun plusDays(n: Long) = LocalDate(d.plus(n, DateTimeUnit.DAY))
    fun minusDays(n: Long) = LocalDate(d.minus(n, DateTimeUnit.DAY))
    fun plusWeeks(n: Long) = plusDays(n * 7)
    fun minusWeeks(n: Long) = minusDays(n * 7)
    fun plusMonths(n: Long) = LocalDate(d.plus(n, DateTimeUnit.MONTH))
    fun minusMonths(n: Long) = LocalDate(d.minus(n, DateTimeUnit.MONTH))
    fun plusYears(n: Long) = LocalDate(d.plus(n * 12, DateTimeUnit.MONTH))
    fun minusYears(n: Long) = LocalDate(d.minus(n * 12, DateTimeUnit.MONTH))
    fun withDayOfMonth(day: Int) = LocalDate(KDate(d.year, d.month.number, day))
    fun with(adjuster: TemporalAdjuster): LocalDate = adjuster.adjustInto(this)
    fun lengthOfMonth(): Int = YearMonth.of(year, monthValue).lengthOfMonth()
    fun isLeapYear(): Boolean = (year % 4 == 0 && year % 100 != 0) || year % 400 == 0
    fun isBefore(o: LocalDate) = d < o.d
    fun isAfter(o: LocalDate) = d > o.d
    fun isEqual(o: LocalDate) = d == o.d
    fun toEpochDay(): Long = d.toEpochDays().toLong()
    fun atStartOfDay(zone: ZoneId): ZonedDateTime = ZonedDateTime(Instant.ofEpochMilli(d.atStartOfDayIn(zone.tz).toEpochMilliseconds()), zone)
    fun format(f: DateTimeFormatter): String = f.format(this)
    override fun compareTo(other: LocalDate): Int = d.compareTo(other.d)
    override fun equals(other: Any?) = other is LocalDate && other.d == d
    override fun hashCode() = d.hashCode()
    override fun toString() = d.toString()

    companion object {
        fun now(): LocalDate = Instant.now().atZone(ZoneId.systemDefault()).toLocalDate()
        fun now(zone: ZoneId): LocalDate = Instant.now().atZone(zone).toLocalDate()
        fun of(year: Int, month: Int, day: Int) = LocalDate(KDate(year, month, day))
        fun parse(text: CharSequence): LocalDate = LocalDate(KDate.parse(text.toString()))
        fun ofEpochDay(day: Long) = LocalDate(KDate.fromEpochDays(day.toInt()))
        internal fun of(k: KDate) = LocalDate(k)
        val MIN: LocalDate = of(-9999, 1, 1)
        val MAX: LocalDate = of(9999, 12, 31)
    }
}

class YearMonth private constructor(val year: Int, val monthValue: Int) : Comparable<YearMonth> {
    fun atDay(day: Int): LocalDate = LocalDate.of(year, monthValue, day)
    fun lengthOfMonth(): Int = when (monthValue) {
        2 -> if ((year % 4 == 0 && year % 100 != 0) || year % 400 == 0) 29 else 28
        4, 6, 9, 11 -> 30
        else -> 31
    }
    fun atEndOfMonth(): LocalDate = atDay(lengthOfMonth())
    fun plusMonths(n: Long): YearMonth {
        val total = year * 12L + (monthValue - 1) + n
        return YearMonth(total.floorDiv(12L).toInt(), Math.floorMod(total, 12L).toInt() + 1)
    }
    fun minusMonths(n: Long) = plusMonths(-n)
    fun plusYears(n: Long) = plusMonths(n * 12)
    fun minusYears(n: Long) = plusMonths(-n * 12)
    fun isBefore(o: YearMonth) = compareTo(o) < 0
    fun isAfter(o: YearMonth) = compareTo(o) > 0
    fun format(f: DateTimeFormatter): String = f.format(this)
    override fun compareTo(other: YearMonth): Int = compareValuesBy(this, other, { it.year }, { it.monthValue })
    override fun equals(other: Any?) = other is YearMonth && other.year == year && other.monthValue == monthValue
    override fun hashCode() = year * 31 + monthValue
    override fun toString() = "${year.toString().padStart(4, '0')}-${monthValue.toString().padStart(2, '0')}"

    companion object {
        fun of(year: Int, month: Int) = YearMonth(year, month)
        fun from(d: LocalDate) = YearMonth(d.year, d.monthValue)
        fun from(z: ZonedDateTime) = YearMonth(z.year, z.monthValue)
        fun now(): YearMonth = from(LocalDate.now())
        fun parse(text: CharSequence): YearMonth {
            val m = Regex("^(-?\\d{4,})-(\\d{2})$").find(text.trim()) ?: throw IllegalArgumentException("Mês inválido: $text")
            val month = m.groupValues[2].toInt()
            require(month in 1..12) { "Mês inválido: $text" }
            return YearMonth(m.groupValues[1].toInt(), month)
        }
    }
}

class ZonedDateTime internal constructor(private val instant: Instant, val zone: ZoneId) {
    private val local: KDateTime = instant.k().toLocalDateTime(zone.tz)
    val year: Int get() = local.year
    val monthValue: Int get() = local.month.number
    val dayOfMonth: Int get() = local.day
    val hour: Int get() = local.hour
    val minute: Int get() = local.minute
    val second: Int get() = local.second
    val dayOfWeek: DayOfWeek get() = DayOfWeek.of(local.dayOfWeek.isoDayNumber)
    fun toLocalDate(): LocalDate = LocalDate.of(local.date)
    fun toInstant(): Instant = instant
    fun format(f: DateTimeFormatter): String = f.format(this)
    override fun toString() = "$local[$zone]"
}

class ChronoUnit private constructor(private val kind: Int) {
    fun between(a: LocalDate, b: LocalDate): Long = when (kind) {
        0 -> a.d.daysUntil(b.d).toLong()
        else -> a.d.daysUntil(b.d).toLong() / 7
    }
    fun between(a: Instant, b: Instant): Long = when (kind) {
        0 -> (b.toEpochMilli() - a.toEpochMilli()) / 86_400_000L
        else -> (b.toEpochMilli() - a.toEpochMilli()) / (7 * 86_400_000L)
    }
    companion object {
        val DAYS = ChronoUnit(0)
        val WEEKS = ChronoUnit(1)
    }
}

/** Só pt-BR (e "raiz", para números com ponto). */
class Locale private constructor(val tag: String) {
    /** Usa vírgula nos decimais e ponto nos milhares. */
    internal val brazilian: Boolean get() = tag.startsWith("pt")
    override fun equals(other: Any?) = other is Locale && other.tag == tag
    override fun hashCode() = tag.hashCode()
    override fun toString() = tag
    companion object {
        fun forLanguageTag(tag: String) = Locale(tag)
        val ROOT = Locale("")
        val US = Locale("en-US")
        fun getDefault() = Locale("pt-BR")
    }
}

fun String.lowercase(@Suppress("UNUSED_PARAMETER") locale: Locale): String = lowercase()
fun Char.titlecase(@Suppress("UNUSED_PARAMETER") locale: Locale): String = titlecase()
fun Char.uppercase(@Suppress("UNUSED_PARAMETER") locale: Locale): String = uppercase()
fun Char.lowercase(@Suppress("UNUSED_PARAMETER") locale: Locale): String = lowercase()
fun String.uppercase(@Suppress("UNUSED_PARAMETER") locale: Locale): String = uppercase()

class NumberFormat private constructor(private val locale: Locale) {
    fun format(n: Long): String = groupThousands(n.toString(), if (locale.brazilian) '.' else ',')
    fun format(n: Int): String = format(n.toLong())
    companion object {
        fun getIntegerInstance(locale: Locale) = NumberFormat(locale)
        fun getInstance(locale: Locale) = NumberFormat(locale)
    }
}

internal fun groupThousands(digits: String, sep: Char): String {
    val neg = digits.startsWith("-")
    val d = if (neg) digits.drop(1) else digits
    val sb = StringBuilder()
    d.forEachIndexed { i, c ->
        if (i > 0 && (d.length - i) % 3 == 0) sb.append(sep)
        sb.append(c)
    }
    return (if (neg) "-" else "") + sb
}

private val MONTHS = listOf("janeiro", "fevereiro", "março", "abril", "maio", "junho", "julho", "agosto", "setembro", "outubro", "novembro", "dezembro")
private val MONTHS_SHORT = listOf("jan.", "fev.", "mar.", "abr.", "mai.", "jun.", "jul.", "ago.", "set.", "out.", "nov.", "dez.")
private val DAYS = listOf("segunda-feira", "terça-feira", "quarta-feira", "quinta-feira", "sexta-feira", "sábado", "domingo")
private val DAYS_SHORT = listOf("seg.", "ter.", "qua.", "qui.", "sex.", "sáb.", "dom.")

/**
 * Formatação de datas com padrões do java.time (em pt-BR): d, dd, M, MM, MMM, MMMM, yy, yyyy, EEE, EEEE,
 * H, HH, m, mm, s, ss e texto entre aspas simples.
 */
class DateTimeFormatter private constructor(private val pattern: String) {
    private class F(val year: Int?, val month: Int?, val day: Int?, val dow: DayOfWeek?, val hour: Int?, val minute: Int?, val second: Int?)

    fun format(z: ZonedDateTime): String = render(F(z.year, z.monthValue, z.dayOfMonth, z.dayOfWeek, z.hour, z.minute, z.second))
    fun format(d: LocalDate): String = render(F(d.year, d.monthValue, d.dayOfMonth, d.dayOfWeek, null, null, null))
    fun format(m: YearMonth): String = render(F(m.year, m.monthValue, null, null, null, null, null))

    private fun render(f: F): String {
        val sb = StringBuilder()
        var i = 0
        val p = pattern
        while (i < p.length) {
            val c = p[i]
            if (c == '\'') {
                val end = p.indexOf('\'', i + 1).let { if (it < 0) p.length else it }
                if (end == i + 1) sb.append('\'') else sb.append(p, i + 1, end)
                i = end + 1
                continue
            }
            if (!c.isLetter()) { sb.append(c); i++; continue }
            var n = 1
            while (i + n < p.length && p[i + n] == c) n++
            fun need(v: Int?): Int = v ?: throw IllegalArgumentException("Campo '$c' indisponível para este valor")
            fun num(v: Int?, width: Int) = need(v).toString().padStart(width, '0')
            when (c) {
                'd' -> sb.append(num(f.day, n))
                'M', 'L' -> when {
                    n >= 4 -> sb.append(MONTHS[need(f.month) - 1])
                    n == 3 -> sb.append(MONTHS_SHORT[need(f.month) - 1])
                    else -> sb.append(num(f.month, n))
                }
                'y', 'u' -> if (n == 2) sb.append((need(f.year) % 100).toString().padStart(2, '0')) else sb.append(num(f.year, n))
                'E' -> {
                    val dow = f.dow ?: throw IllegalArgumentException("Sem dia da semana")
                    sb.append(if (n >= 4) DAYS[dow.ordinal] else DAYS_SHORT[dow.ordinal])
                }
                'H' -> sb.append(num(f.hour, n))
                'm' -> sb.append(num(f.minute, n))
                's' -> sb.append(num(f.second, n))
                else -> throw IllegalArgumentException("Padrão não suportado: $c")
            }
            i += n
        }
        return sb.toString()
    }

    companion object {
        fun ofPattern(pattern: String): DateTimeFormatter = DateTimeFormatter(pattern)
        fun ofPattern(pattern: String, @Suppress("UNUSED_PARAMETER") locale: Locale): DateTimeFormatter = DateTimeFormatter(pattern)
        val ISO_LOCAL_DATE: DateTimeFormatter = DateTimeFormatter("yyyy-MM-dd")
    }
}

/** Milissegundos desde 1970 (o System.currentTimeMillis do Java). */
fun currentTimeMillis(): Long = Clock.System.now().toEpochMilliseconds()

@Suppress("unused")
private val keepPeriod = DatePeriod()
