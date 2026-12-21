package br.com.rumoaos5km.domain

import br.com.rumoaos5km.data.catalog.Category
import br.com.rumoaos5km.data.catalog.ExerciseCatalog
import br.com.rumoaos5km.data.model.UserProfile
import br.com.rumoaos5km.data.model.WorkoutSession
import java.time.Duration
import java.time.Instant

/**
 * Estimativa de calorias pelo método MET (Compendium of Physical Activities):
 * kcal = MET × peso (kg) × horas.
 *
 * - Exercícios de cardio com tempo (esteira, bike, corda…) usam o MET deles durante o tempo registrado.
 * - O resto da duração do treino (séries de força + descansos) usa a média dos METs dos exercícios
 *   de força feitos, ponderada pelo número de séries. Os METs de musculação do Compendium já
 *   consideram os intervalos, então não descontamos o descanso.
 * - Sem peso no perfil, usa [DEFAULT_WEIGHT_KG].
 */
object Calories {
    const val DEFAULT_WEIGHT_KG = 75.0
    private const val FALLBACK_MET = 3.5

    fun estimate(session: WorkoutSession, profile: UserProfile, now: Instant = Instant.now()): Double {
        val kg = session.bodyWeightKg ?: profile.weightKg ?: DEFAULT_WEIGHT_KG
        val totalSec = Duration.between(session.start, session.end ?: now).seconds.coerceAtLeast(0)
        if (totalSec == 0L) return 0.0

        var timedSec = 0L
        var timedKcal = 0.0
        var metWeighted = 0.0
        var setsCount = 0
        for (e in session.entries) {
            val ex = ExerciseCatalog.byId(e.exerciseId)
            val met = ex?.met ?: FALLBACK_MET
            val done = e.sets.filter { it.done }
            val isTimedCardio = ex != null && (ex.category == Category.CARDIO) && done.any { (it.seconds ?: 0) > 0 }
            if (isTimedCardio) {
                val sec = done.sumOf { (it.seconds ?: 0).toLong() }
                timedSec += sec
                timedKcal += met * kg * sec / 3600.0
            } else if (done.isNotEmpty()) {
                metWeighted += met * done.size
                setsCount += done.size
            }
        }
        val restMet = if (setsCount > 0) metWeighted / setsCount else FALLBACK_MET
        val otherSec = (totalSec - timedSec).coerceAtLeast(0)
        val kcal = timedKcal + restMet * kg * otherSec / 3600.0
        return if (session.entries.all { e -> e.sets.none { it.done } }) 0.0 else kcal
    }
}
