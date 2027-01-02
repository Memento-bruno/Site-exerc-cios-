package br.com.rumoaos5km.ui.report

import br.com.rumoaos5km.kmp.uppercase
import br.com.rumoaos5km.kmp.titlecase
import br.com.rumoaos5km.kmp.format
import br.com.rumoaos5km.data.catalog.ExerciseCatalog
import br.com.rumoaos5km.data.model.LoggedSet
import br.com.rumoaos5km.data.model.SetType
import br.com.rumoaos5km.data.model.WorkoutSession
import br.com.rumoaos5km.domain.PersonalRecord
import br.com.rumoaos5km.domain.Stats
import br.com.rumoaos5km.kmp.NumberFormat
import br.com.rumoaos5km.kmp.Duration
import br.com.rumoaos5km.kmp.Instant
import br.com.rumoaos5km.kmp.LocalDate
import br.com.rumoaos5km.kmp.ZoneId
import br.com.rumoaos5km.kmp.DateTimeFormatter
import br.com.rumoaos5km.kmp.Locale
import kotlin.math.roundToLong

/*
 * Formatação em pt-BR compartilhada pelo Histórico e pelo Relatório (lógica sem Compose).
 */

internal val PtBr: Locale = Locale.forLanguageTag("pt-BR")

private val LongDate: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", PtBr)
private val LongDateYear: DateTimeFormatter = DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", PtBr)
private val ShortDate: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, d 'de' MMM", PtBr)
private val CardDate: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", PtBr)
private val Hour: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", PtBr)

internal fun String.capitalizePt(): String =
    replaceFirstChar { if (it.isLowerCase()) it.titlecase(PtBr) else it.toString() }

internal fun localDateOf(i: Instant): LocalDate = Stats.localDate(i)

/** "Sábado, 20 de dezembro". */
internal fun formatLongDate(d: LocalDate): String = d.format(LongDate).capitalizePt()

/** "20 de dezembro de 2026". */
internal fun formatLongDateYear(d: LocalDate): String = d.format(LongDateYear)

/** "Sáb., 20 de dez." */
internal fun formatShortDate(d: LocalDate): String = d.format(ShortDate).capitalizePt()

/** "20 DEZ 2026" (cards de imagem). */
internal fun formatCardDate(d: LocalDate): String = d.format(CardDate).replace(".", "").uppercase(PtBr)

/** "18:30". */
internal fun formatHour(i: Instant): String = i.atZone(ZoneId.systemDefault()).format(Hour)

/** Inteiro com separador de milhar pt-BR ("12.450"). */
internal fun formatInt(n: Long): String = NumberFormat.getIntegerInstance(PtBr).format(n)

/** Volume só o número ("12.450"), a unidade "kg" vai à parte. */
internal fun formatVolumeNumber(kg: Double): String =
    formatInt(if (kg.isFinite()) kg.roundToLong().coerceAtLeast(0) else 0L)

/** "0:45", "1:30", "12:05". */
internal fun formatClock(sec: Int): String {
    val s = sec.coerceAtLeast(0)
    return "%d:%02d".format(s / 60, s % 60)
}

/** Duração do treino ("52 min", "1h05"). */
internal fun sessionDurationSec(s: WorkoutSession, now: Instant = Instant.now()): Long =
    Duration.between(s.start, s.end ?: now).seconds.coerceAtLeast(0)

/** Números rápidos de uma sessão para listas (sem calcular recordes). */
internal data class QuickStats(val durationSec: Long, val sets: Int, val volumeKg: Double, val exercises: Int)

internal fun quickStats(s: WorkoutSession): QuickStats {
    val done = s.entries.map { e -> e.sets.filter { it.done } }.filter { it.isNotEmpty() }
    return QuickStats(
        durationSec = sessionDurationSec(s),
        sets = done.sumOf { it.size },
        volumeKg = done.sumOf { l -> l.sumOf { Stats.setVolume(it) } },
        exercises = done.size,
    )
}

internal fun exerciseName(id: String): String = ExerciseCatalog.byId(id)?.name ?: "Exercício removido"

/** Uma série em texto: "62,5 kg × 10", "12 reps", "0:45", "1.200 m · 6:00". */
internal fun formatSet(s: LoggedSet): String {
    val parts = mutableListOf<String>()
    val w = s.weightKg?.takeIf { it.isFinite() && it > 0.0 }
    val r = s.reps?.takeIf { it > 0 }
    when {
        w != null && r != null -> parts += "${Stats.formatKg(w)} kg × $r"
        w != null -> parts += "${Stats.formatKg(w)} kg"
        r != null -> parts += if (r == 1) "1 rep" else "$r reps"
    }
    s.distanceM?.takeIf { it > 0 }?.let { parts += "${formatInt(it.toLong())} m" }
    s.seconds?.takeIf { it > 0 }?.let { parts += formatClock(it) }
    return if (parts.isEmpty()) "Feita" else parts.joinToString(" · ")
}

/** Rótulo curto do tipo de série ("Aquecimento", "Drop set"…). Null para a série normal. */
internal fun setTypeLabel(t: SetType): String? = when (t) {
    SetType.NORMAL -> null
    else -> t.label
}

/** A melhor série de um exercício (maior carga, depois mais reps, depois mais tempo). */
internal fun bestSet(sets: List<LoggedSet>): LoggedSet? =
    sets.filter { it.done && it.type != SetType.AQUECIMENTO }.ifEmpty { sets.filter { it.done } }
        .maxWithOrNull(
            compareBy<LoggedSet>({ it.weightKg ?: 0.0 }, { it.reps ?: 0 }, { it.seconds ?: 0 }, { it.distanceM ?: 0 }),
        )

/** Valor de um recorde formatado de acordo com o tipo. */
internal fun formatRecordValue(kind: PersonalRecord.Kind, v: Double): String = when (kind) {
    PersonalRecord.Kind.CARGA, PersonalRecord.Kind.UM_RM -> "${Stats.formatKg(v)} kg"
    PersonalRecord.Kind.REPS -> "${v.roundToLong()} reps"
    PersonalRecord.Kind.VOLUME -> "${formatVolumeNumber(v)} kg"
    PersonalRecord.Kind.TEMPO -> formatClock(v.roundToLong().toInt())
    else -> Stats.formatKg(v)
}

/** "+12%" / "−8%" / "0%". */
internal fun formatPercentChange(change: Double): String {
    val p = (change * 100).roundToLong()
    return when {
        p > 0 -> "+$p%"
        p < 0 -> "−${-p}%"
        else -> "0%"
    }
}
