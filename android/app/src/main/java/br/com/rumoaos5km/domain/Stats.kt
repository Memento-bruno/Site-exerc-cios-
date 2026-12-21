package br.com.rumoaos5km.domain

import br.com.rumoaos5km.data.catalog.ExerciseCatalog
import br.com.rumoaos5km.data.catalog.Muscle
import br.com.rumoaos5km.data.model.LoggedSet
import br.com.rumoaos5km.data.model.SetType
import br.com.rumoaos5km.data.model.WorkoutSession
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

/** Recorde pessoal batido numa sessão. */
data class PersonalRecord(val exerciseId: String, val kind: Kind, val value: Double, val previous: Double?) {
    enum class Kind(val label: String) { CARGA("Maior carga"), UM_RM("1RM estimado"), REPS("Mais repetições"), VOLUME("Maior volume") }
}

/** Resumo calculado de uma sessão, usado no relatório, calendário e histórico. */
data class SessionSummary(
    val durationSec: Long,
    val exercises: Int,
    val sets: Int,
    val reps: Int,
    val volumeKg: Double,
    val kcal: Double,
    /** Séries por músculo: principal conta 1, secundário conta 0,5. */
    val muscleLoad: Map<Muscle, Double>,
    val records: List<PersonalRecord>,
)

object Stats {
    /** 1RM estimado pela fórmula de Epley. */
    fun oneRepMax(weightKg: Double, reps: Int): Double =
        if (reps <= 0) 0.0 else if (reps == 1) weightKg else weightKg * (1 + reps / 30.0)

    fun setVolume(s: LoggedSet): Double = if (s.done) (s.weightKg ?: 0.0) * (s.reps ?: 0) else 0.0

    fun summary(session: WorkoutSession, history: List<WorkoutSession>, now: Instant = Instant.now()): SessionSummary {
        val done = session.entries.map { it to it.sets.filter { s -> s.done } }.filter { it.second.isNotEmpty() }
        val load = HashMap<Muscle, Double>()
        for ((e, sets) in done) {
            val ex = ExerciseCatalog.byId(e.exerciseId) ?: continue
            val n = sets.count { it.type != SetType.AQUECIMENTO }.toDouble()
            ex.primary.forEach { load[it] = (load[it] ?: 0.0) + n }
            ex.secondary.forEach { load[it] = (load[it] ?: 0.0) + n * 0.5 }
        }
        return SessionSummary(
            durationSec = Duration.between(session.start, session.end ?: now).seconds.coerceAtLeast(0),
            exercises = done.size,
            sets = done.sumOf { it.second.size },
            reps = done.sumOf { p -> p.second.sumOf { it.reps ?: 0 } },
            volumeKg = done.sumOf { p -> p.second.sumOf { setVolume(it) } },
            kcal = session.kcal,
            muscleLoad = load,
            records = records(session, history.filter { it.id != session.id && it.start.isBefore(session.start) }),
        )
    }

    /** Recordes desta sessão comparados com todas as sessões anteriores. */
    fun records(session: WorkoutSession, before: List<WorkoutSession>): List<PersonalRecord> {
        val out = mutableListOf<PersonalRecord>()
        val ids = session.entries.map { it.exerciseId }.distinct()
        for (id in ids) {
            val now = session.entries.filter { it.exerciseId == id }.flatMap { it.sets }
                .filter { it.done && it.type != SetType.AQUECIMENTO }
            if (now.isEmpty()) continue
            val prev = before.flatMap { s -> s.entries.filter { it.exerciseId == id }.flatMap { it.sets } }
                .filter { it.done && it.type != SetType.AQUECIMENTO }
            if (prev.isEmpty()) continue // primeira vez não conta como recorde
            fun best(list: List<LoggedSet>, f: (LoggedSet) -> Double) = list.maxOfOrNull(f) ?: 0.0
            val checks = listOf(
                PersonalRecord.Kind.CARGA to { s: LoggedSet -> s.weightKg ?: 0.0 },
                PersonalRecord.Kind.UM_RM to { s: LoggedSet -> oneRepMax(s.weightKg ?: 0.0, s.reps ?: 0) },
                PersonalRecord.Kind.REPS to { s: LoggedSet -> if ((s.weightKg ?: 0.0) == 0.0) (s.reps ?: 0).toDouble() else 0.0 },
            )
            for ((kind, f) in checks) {
                val a = best(now, f); val b = best(prev, f)
                if (a > 0 && a > b + 1e-6) out += PersonalRecord(id, kind, a, b.takeIf { it > 0 })
            }
        }
        return out
    }

    fun localDate(i: Instant, zone: ZoneId = ZoneId.systemDefault()): LocalDate = i.atZone(zone).toLocalDate()

    /** Sessões agrupadas por dia (fuso do celular). */
    fun byDay(sessions: List<WorkoutSession>): Map<LocalDate, List<WorkoutSession>> =
        sessions.groupBy { localDate(it.start) }

    /** Dias seguidos (ou semanas, se `weekly`) com treino até hoje. */
    fun streakDays(sessions: List<WorkoutSession>, today: LocalDate = LocalDate.now()): Int {
        val days = sessions.map { localDate(it.start) }.toSet()
        var d = if (today in days) today else today.minusDays(1)
        var n = 0
        while (d in days) { n++; d = d.minusDays(1) }
        return n
    }

    fun formatDuration(sec: Long): String {
        val h = sec / 3600; val m = (sec % 3600) / 60; val s = sec % 60
        return if (h > 0) "%dh%02d".format(h, m) else if (m > 0) "%d min".format(m) else "%ds".format(s)
    }

    fun formatKg(kg: Double): String =
        if (kg == kg.roundToInt().toDouble()) "%d".format(kg.roundToInt()) else "%.1f".format(kg).replace('.', ',')

    fun formatVolume(kg: Double): String =
        if (kg >= 1000) "%.1f t".format(kg / 1000).replace('.', ',') else "${kg.roundToInt()} kg"
}
