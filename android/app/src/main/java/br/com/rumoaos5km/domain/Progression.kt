package br.com.rumoaos5km.domain

import br.com.rumoaos5km.data.catalog.Exercise
import br.com.rumoaos5km.data.catalog.Tracking
import br.com.rumoaos5km.data.model.LoggedSet
import br.com.rumoaos5km.data.model.PlannedSet
import br.com.rumoaos5km.data.model.SetType

/** Sugestão para a próxima série, com o motivo em uma frase para mostrar na tela. */
data class Suggestion(val reps: Int?, val weightKg: Double?, val seconds: Int?, val reason: String)

/**
 * Sugestões de séries por progressão dupla: enquanto não bater o topo da faixa de repetições,
 * mantém a carga e busca mais repetições; ao bater o topo em todas as séries, sobe a carga
 * em `stepKg` e volta para o início da faixa.
 */
object Progression {
    fun suggest(
        exercise: Exercise,
        planned: PlannedSet?,
        lastTime: List<LoggedSet>?,
        setIndex: Int,
        stepKg: Double,
    ): Suggestion {
        val repsMin = planned?.reps ?: exercise.defaultReps ?: 10
        val repsMax = planned?.repsMax ?: repsMin
        val work = lastTime?.filter { it.done && it.type != SetType.AQUECIMENTO }.orEmpty()
        val prev = work.getOrNull(setIndex) ?: work.lastOrNull()

        when (exercise.tracking) {
            Tracking.TEMPO, Tracking.DISTANCIA_TEMPO -> {
                val base = prev?.seconds ?: planned?.seconds ?: exercise.defaultSeconds ?: 30
                val hitAll = work.isNotEmpty() && work.all { (it.seconds ?: 0) >= base }
                return if (hitAll && exercise.tracking == Tracking.TEMPO)
                    Suggestion(null, null, base + 5, "Você sustentou ${base}s em todas. Tente +5s.")
                else Suggestion(null, null, base, if (prev == null) "Tempo sugerido para começar." else "Repita o tempo da última vez.")
            }
            Tracking.REPS -> {
                if (prev?.reps == null) return Suggestion(repsMin, null, null, "Comece com $repsMin repetições.")
                val hitTop = work.all { (it.reps ?: 0) >= repsMax }
                return if (hitTop) Suggestion(repsMax + 1, null, null, "Bateu $repsMax em todas da última vez. Tente ${repsMax + 1}.")
                else Suggestion(((prev.reps ?: repsMin) + 1).coerceAtMost(repsMax.coerceAtLeast(repsMin)), null, null, "Busque uma repetição a mais que da última vez.")
            }
            Tracking.REPS_PESO -> {
                val kg = prev?.weightKg
                if (prev == null || kg == null) {
                    return Suggestion(repsMin, planned?.weightKg, null, "Primeira vez: escolha uma carga que deixe 2 repetições na reserva.")
                }
                val hitTop = work.isNotEmpty() && work.all { (it.reps ?: 0) >= repsMax }
                return if (hitTop) {
                    val next = kg + stepKg
                    Suggestion(repsMin, next, null, "Bateu $repsMax repetições em todas. Suba para ${Stats.formatKg(next)} kg.")
                } else {
                    val reps = ((prev.reps ?: repsMin) + 1).coerceIn(repsMin, repsMax.coerceAtLeast(repsMin))
                    Suggestion(reps, kg, null, "Mantenha ${Stats.formatKg(kg)} kg e busque $reps repetições.")
                }
            }
        }
    }

    /** Séries padrão ao adicionar um exercício ao treino. */
    fun defaultSets(exercise: Exercise): List<PlannedSet> = List(exercise.defaultSets.coerceIn(1, 10)) {
        when (exercise.tracking) {
            Tracking.TEMPO, Tracking.DISTANCIA_TEMPO -> PlannedSet(seconds = exercise.defaultSeconds ?: 30)
            else -> PlannedSet(reps = exercise.defaultReps ?: 10)
        }
    }

    /** Séries de aquecimento sugeridas para a carga de trabalho (50% e 70%). */
    fun warmups(workKg: Double, stepKg: Double = 2.5): List<PlannedSet> {
        if (workKg < 20) return emptyList()
        fun round(x: Double) = (Math.round(x / stepKg) * stepKg)
        return listOf(
            PlannedSet(SetType.AQUECIMENTO, reps = 10, weightKg = round(workKg * 0.5)),
            PlannedSet(SetType.AQUECIMENTO, reps = 5, weightKg = round(workKg * 0.7)),
        )
    }
}
