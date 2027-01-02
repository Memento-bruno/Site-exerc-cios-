package br.com.rumoaos5km.domain

import br.com.rumoaos5km.data.catalog.EquipmentMode
import br.com.rumoaos5km.data.catalog.Exercise
import br.com.rumoaos5km.data.catalog.Position
import br.com.rumoaos5km.data.catalog.Sport
import br.com.rumoaos5km.data.model.Workout
import br.com.rumoaos5km.data.model.WorkoutItem

/** Monta um treino a partir dos drills de um esporte (tela "Esportes e lutas"). Sem Android: testável. */
object DrillWorkout {
    const val MAX_ITEMS = 8
    private const val MAX_GENERAL = 2

    /** "Drills · Futebol · Goleiro (sem equipamento)". */
    fun name(sport: Sport, position: Position?, mode: EquipmentMode): String {
        val parts = listOfNotNull("Drills", sport.label, position?.label).joinToString(" · ")
        return when (mode) {
            EquipmentMode.TODOS -> parts
            EquipmentMode.SEM -> "$parts (sem equipamento)"
            EquipmentMode.COM -> "$parts (com equipamento)"
        }
    }

    /**
     * Escolhe até [MAX_ITEMS] drills: com posição, começa com até 2 gerais (aquecimento/base) e completa
     * com os da posição; sem posição, pega variedade (uma variação por movimento antes de repetir).
     */
    fun pick(drills: List<Exercise>, position: Position?): List<Exercise> {
        if (drills.isEmpty()) return emptyList()
        fun root(e: Exercise) = e.variationOf ?: e.id
        val firsts = drills.distinctBy { root(it) }
        val firstIds = firsts.map { it.id }.toSet()
        val varied = firsts + drills.filter { it.id !in firstIds }
        if (position == null) return varied.take(MAX_ITEMS)
        val specific = varied.filter { position in it.positions }
        val general = varied.filter { it.positions.isEmpty() }
        val chosenGeneral = general.take(if (specific.isEmpty()) MAX_ITEMS else MAX_GENERAL)
        return (chosenGeneral + specific).take(MAX_ITEMS).let { picked ->
            if (picked.size >= MAX_ITEMS) picked else (picked + general.drop(chosenGeneral.size)).take(MAX_ITEMS)
        }
    }

    fun build(sport: Sport, position: Position?, mode: EquipmentMode, drills: List<Exercise>, profileRestSec: Int): Workout? {
        val chosen = pick(drills, position)
        if (chosen.isEmpty()) return null
        return Workout(
            name = name(sport, position, mode),
            notes = "Montado a partir dos drills de ${sport.label.lowercase()}. Ajuste séries e descanso à vontade.",
            items = chosen.map { ex ->
                WorkoutItem(
                    exerciseId = ex.id,
                    sets = Progression.defaultSets(ex),
                    restSec = if (profileRestSec > 0 && profileRestSec != 90) profileRestSec else ex.defaultRestSec.takeIf { it > 0 } ?: 60,
                )
            },
        )
    }
}
