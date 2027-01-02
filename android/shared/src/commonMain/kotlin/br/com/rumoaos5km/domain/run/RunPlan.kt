package br.com.rumoaos5km.domain.run

import br.com.rumoaos5km.kmp.DayOfWeek
import br.com.rumoaos5km.kmp.LocalDate
import br.com.rumoaos5km.kmp.TemporalAdjusters

/** Tipos de treino de corrida. [exerciseId] = drill de corrida da biblioteca usado no treino ao vivo. */
enum class RunType(val label: String, val exerciseId: String, val quality: Boolean) {
    CAMINHADA_TROTE("Caminhada e trote", "corrida-caminhada-trote", false),
    LEVE("Rodagem leve", "corrida-rodagem-leve", false),
    REGENERATIVO("Trote regenerativo", "corrida-trote-regenerativo", false),
    LONGAO("Longão", "corrida-longao", false),
    PROGRESSIVO("Progressivo", "corrida-progressiva", true),
    LIMIAR("Ritmo de limiar", "corrida-ritmo-limiar", true),
    TIROS_400("Tiros de 400 m", "corrida-tiros-400m", true),
    TIROS_1000("Tiros de 1 km", "corrida-tiros-1000m", true),
    FARTLEK("Fartlek", "corrida-fartlek", true),
    SUBIDAS("Subidas", "corrida-subidas", true),
    PROVA("Dia da prova", "corrida-rodagem-leve", false),
}

/** Tipo da semana no plano. */
enum class WeekKind(val label: String) {
    BASE("Construção"),
    ALIVIO("Semana leve"),
    POLIMENTO("Polimento"),
    PROVA("Semana da prova"),
}

/** Distâncias-alvo sugeridas no questionário. */
val TARGET_OPTIONS = listOf(5.0, 10.0, 15.0, 21.1, 42.2)

/** Respostas do questionário do plano de corrida. */
data class RunPlanRequest(
    /** Maior distância que corre hoje sem parar (km). 0 = ainda não corre. */
    val currentKm: Double = 3.0,
    /** Ritmo confortável (segundos por km). Null = o plano fala em sensação de esforço. */
    val easyPaceSec: Int? = null,
    val targetKm: Double = 10.0,
    /** 1 = segunda … 7 = domingo. De 3 a 6 dias. */
    val weekdays: Set<Int> = setOf(2, 4, 7),
    val weeks: Int = 12,
    /** Segunda-feira da primeira semana. */
    val startDate: LocalDate = mondayOf(LocalDate.now()),
) {
    val days: Int get() = weekdays.size

    companion object {
        const val MIN_DAYS = 3
        const val MAX_DAYS = 6
        const val MIN_WEEKS = 4
        const val MAX_WEEKS = 40

        fun mondayOf(d: LocalDate): LocalDate = d.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

        fun defaultWeekdays(n: Int): Set<Int> = when (n.coerceIn(MIN_DAYS, MAX_DAYS)) {
            3 -> setOf(2, 4, 7)
            4 -> setOf(2, 3, 5, 7)
            5 -> setOf(1, 2, 4, 5, 7)
            else -> setOf(1, 2, 3, 4, 6, 7)
        }
    }
}

/**
 * Uma sessão do plano.
 * @param distanceKm distância total planejada (com aquecimento e desaquecimento).
 * @param hardKm quanto dela é forte (para conferir que ~75–80% do volume é leve).
 */
data class RunSession(
    val week: Int,
    val weekday: Int,
    val type: RunType,
    val distanceKm: Double,
    val minutes: Int,
    val hardKm: Double,
    val title: String,
    val description: String,
    /** Repetições do bloco principal (tiros/subidas). Null = contínuo. */
    val reps: Int? = null,
    /** Distância de cada repetição (m) ou duração (s) de cada repetição. */
    val repMeters: Int? = null,
    val repSeconds: Int? = null,
    val recoverySec: Int? = null,
)

data class RunWeek(
    val index: Int,
    val kind: WeekKind,
    val sessions: List<RunSession>,
) {
    val totalKm: Double get() = sessions.sumOf { it.distanceKm }
    val longKm: Double get() = sessions.filter { it.type == RunType.LONGAO || it.type == RunType.PROVA }.maxOfOrNull { it.distanceKm }
        ?: sessions.maxOfOrNull { it.distanceKm } ?: 0.0
}

data class RunPlan(
    val id: String,
    val request: RunPlanRequest,
    val weeks: List<RunWeek>,
    /** Semanas mínimas recomendadas para o alvo, partindo do nível atual. */
    val minWeeks: Int,
    val peakLongKm: Double,
    val warnings: List<String>,
) {
    /** Semana atual (1-based) em [today]; 0 = ainda não começou; > weeks.size = terminou. */
    fun weekAt(today: LocalDate): Int {
        val days = br.com.rumoaos5km.kmp.ChronoUnit.DAYS.between(request.startDate, today)
        return if (days < 0) 0 else (days / 7).toInt() + 1
    }

    fun sessionId(s: RunSession) = "corrida-$id-s${s.week}-d${s.weekday}"

    fun dateOf(s: RunSession): LocalDate = request.startDate.plusWeeks((s.week - 1).toLong()).plusDays((s.weekday - 1).toLong())
}
