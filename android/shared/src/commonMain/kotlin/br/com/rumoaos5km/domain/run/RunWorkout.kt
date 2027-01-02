package br.com.rumoaos5km.domain.run

import br.com.rumoaos5km.data.model.PlannedSet
import br.com.rumoaos5km.data.model.Workout
import br.com.rumoaos5km.data.model.WorkoutItem
import kotlin.math.roundToInt

/**
 * Treino de uma sessão do plano, montado na hora (não fica salvo em Treinos).
 * [exists] diz se o drill de corrida está na biblioteca; itens sem drill ficam de fora.
 */
object RunWorkout {
    private const val WARM_ID = "corrida-trote-regenerativo"
    private const val STRIDES_ID = "corrida-aceleracoes"

    fun build(plan: RunPlan, s: RunSession, exists: (String) -> Boolean): Workout? {
        val pace = plan.request.easyPaceSec ?: RunPlanGenerator.DEFAULT_PACE
        val items = mutableListOf<WorkoutItem>()
        fun add(id: String, sets: List<PlannedSet>, rest: Int, notes: String) {
            if (exists(id)) items += WorkoutItem(exerciseId = id, sets = sets, restSec = rest, notes = notes)
        }
        val reps = s.reps
        if (s.type.quality) add(WARM_ID, listOf(PlannedSet(seconds = 600)), 60, "Aquecimento: 10 min de trote leve.")
        when {
            s.type.quality && reps != null -> add(
                s.type.exerciseId,
                List(reps) {
                    PlannedSet(
                        distanceM = s.repMeters,
                        seconds = s.repSeconds ?: s.repMeters?.let { m -> (m / 1000.0 * (pace - 60)).roundToInt() },
                    )
                },
                s.recoverySec ?: 90,
                s.title,
            )
            else -> {
                val mainKm = if (s.type.quality) s.distanceKm - 3.0 else s.distanceKm
                val meters = (mainKm.coerceAtLeast(0.5) * 1000).roundToInt()
                add(
                    s.type.exerciseId,
                    listOf(
                        if (s.type == RunType.CAMINHADA_TROTE) PlannedSet(seconds = s.minutes * 60)
                        else PlannedSet(distanceM = meters, seconds = (mainKm * pace).roundToInt()),
                    ),
                    60,
                    s.title,
                )
                if (s.type == RunType.LEVE && reps != null) {
                    add(STRIDES_ID, List(reps) { PlannedSet(seconds = s.repSeconds ?: 20) }, s.recoverySec ?: 60, "Acelerações soltas no fim.")
                }
            }
        }
        if (s.type.quality) add(WARM_ID, listOf(PlannedSet(seconds = 600)), 0, "Desaquecimento: 10 min de trote e caminhada.")
        if (items.isEmpty()) return null
        return Workout(
            id = plan.sessionId(s),
            name = "Corrida · S${s.week} · ${s.title}",
            notes = s.description,
            items = items,
        )
    }
}
