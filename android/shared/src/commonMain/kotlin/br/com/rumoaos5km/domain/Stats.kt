package br.com.rumoaos5km.domain

import br.com.rumoaos5km.kmp.format
import br.com.rumoaos5km.data.catalog.ExerciseCatalog
import br.com.rumoaos5km.data.catalog.Muscle
import br.com.rumoaos5km.data.model.LoggedSet
import br.com.rumoaos5km.data.model.SetType
import br.com.rumoaos5km.data.model.WorkoutSession
import br.com.rumoaos5km.kmp.Duration
import br.com.rumoaos5km.kmp.Instant
import br.com.rumoaos5km.kmp.LocalDate
import br.com.rumoaos5km.kmp.ZoneId
import kotlin.math.roundToInt

/** Recorde pessoal batido numa sessão. */
data class PersonalRecord(val exerciseId: String, val kind: Kind, val value: Double, val previous: Double?) {
    /** Nas telas, use `kind.label` ou um `when` com `else`: novos tipos podem aparecer. */
    enum class Kind(val label: String) {
        CARGA("Maior carga"), UM_RM("1RM estimado"), REPS("Mais repetições"), VOLUME("Maior volume"), TEMPO("Maior tempo"),
    }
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
        val load = muscleLoad(listOf(session))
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

    /**
     * Séries efetivas por músculo (sem aquecimento) somadas em várias sessões: principal conta 1,
     * secundário 0,5. Para o mapa de calor semanal, passe as sessões da semana ([inRange]).
     */
    fun muscleLoad(sessions: List<WorkoutSession>): Map<Muscle, Double> {
        val load = HashMap<Muscle, Double>()
        for (s in sessions) for (e in s.entries) {
            val ex = ExerciseCatalog.byId(e.exerciseId) ?: continue
            val n = e.sets.count { it.done && it.type != SetType.AQUECIMENTO }.toDouble()
            if (n == 0.0) continue
            ex.primary.forEach { load[it] = (load[it] ?: 0.0) + n }
            ex.secondary.forEach { load[it] = (load[it] ?: 0.0) + n * 0.5 }
        }
        return load
    }

    /** Intensidade 0..1 para o MuscleMap (o músculo mais trabalhado = 1). */
    fun normalized(load: Map<Muscle, Double>): Map<Muscle, Float> {
        val max = load.values.maxOrNull() ?: return emptyMap()
        if (max <= 0.0) return emptyMap()
        return load.mapValues { (it.value / max).toFloat() }
    }

    /** Sessões cujo início cai entre [from] e [to], inclusive (datas no fuso do celular). */
    fun inRange(sessions: List<WorkoutSession>, from: LocalDate, to: LocalDate): List<WorkoutSession> =
        sessions.filter { val d = localDate(it.start); !d.isBefore(from) && !d.isAfter(to) }

    /** Segunda-feira da semana de [d]. */
    fun weekStart(d: LocalDate): LocalDate = d.minusDays((d.dayOfWeek.value - 1).toLong())

    /**
     * Semanas seguidas batendo a meta ([goal] treinos por semana, segunda a domingo). A semana atual
     * só conta se já bateu a meta; se ainda não bateu, não quebra a sequência.
     */
    fun streakWeeks(sessions: List<WorkoutSession>, goal: Int, today: LocalDate = LocalDate.now()): Int {
        if (goal <= 0) return 0
        // Conta dias distintos com treino em cada semana (dois treinos no mesmo dia contam 1).
        val perWeek: Map<LocalDate, Int> = sessions.map { localDate(it.start) }.toSet()
            .groupBy { weekStart(it) }
            .mapValues { it.value.size }
        val thisWeek = weekStart(today)
        var n = if ((perWeek[thisWeek] ?: 0) >= goal) 1 else 0
        var w = thisWeek.minusWeeks(1)
        while ((perWeek[w] ?: 0) >= goal) { n++; w = w.minusWeeks(1) }
        return n
    }

    /** Dias com treino na semana de [today] (para "2 de 3 nesta semana"). */
    fun daysThisWeek(sessions: List<WorkoutSession>, today: LocalDate = LocalDate.now()): Int {
        val from = weekStart(today)
        return inRange(sessions, from, from.plusDays(6)).map { localDate(it.start) }.toSet().size
    }

    /**
     * Comparação com a última vez que o mesmo treino salvo foi feito: (volume agora / volume antes) - 1.
     * Null se não houver sessão anterior do mesmo treino ou se o volume anterior for 0.
     */
    fun volumeChangeVsLast(session: WorkoutSession, history: List<WorkoutSession>): Double? {
        val wid = session.workoutId ?: return null
        val prev = history.filter { it.id != session.id && it.workoutId == wid && it.start.isBefore(session.start) }
            .maxByOrNull { it.start } ?: return null
        val before = prev.entries.sumOf { e -> e.sets.sumOf { setVolume(it) } }
        if (before <= 0.0) return null
        val now = session.entries.sumOf { e -> e.sets.sumOf { setVolume(it) } }
        return now / before - 1.0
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
                PersonalRecord.Kind.TEMPO to { s: LoggedSet -> (s.seconds ?: 0).toDouble() },
            )
            for ((kind, f) in checks) {
                val a = best(now, f); val b = best(prev, f)
                if (a > 0 && a > b + 1e-6) out += PersonalRecord(id, kind, a, b.takeIf { it > 0 })
            }
            // Volume do exercício nesta sessão contra o maior volume do exercício numa sessão anterior.
            val volNow = now.sumOf { setVolume(it) }
            val volPrev = before.maxOfOrNull { s ->
                s.entries.filter { it.exerciseId == id }.flatMap { it.sets }
                    .filter { it.type != SetType.AQUECIMENTO }.sumOf { setVolume(it) }
            } ?: 0.0
            if (volNow > 0 && volPrev > 0 && volNow > volPrev + 1e-6) {
                out += PersonalRecord(id, PersonalRecord.Kind.VOLUME, volNow, volPrev)
            }
        }
        return out
    }

    fun localDate(i: Instant, zone: ZoneId = ZoneId.systemDefault()): LocalDate = i.atZone(zone).toLocalDate()

    /** Sessões agrupadas por dia (fuso do celular). */
    fun byDay(sessions: List<WorkoutSession>): Map<LocalDate, List<WorkoutSession>> =
        sessions.groupBy { localDate(it.start) }

    /** Dias seguidos com treino até hoje (ontem conta se hoje ainda não treinou). Prefira [streakWeeks] na tela. */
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
