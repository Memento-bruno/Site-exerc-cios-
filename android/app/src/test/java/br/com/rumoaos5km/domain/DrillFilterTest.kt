package br.com.rumoaos5km.domain

import br.com.rumoaos5km.data.catalog.Category
import br.com.rumoaos5km.data.catalog.Equipment
import br.com.rumoaos5km.data.catalog.EquipmentMode
import br.com.rumoaos5km.data.catalog.Exercise
import br.com.rumoaos5km.data.catalog.ExerciseCatalog
import br.com.rumoaos5km.data.catalog.ExerciseFilter
import br.com.rumoaos5km.data.catalog.Level
import br.com.rumoaos5km.data.catalog.Muscle
import br.com.rumoaos5km.data.catalog.Position
import br.com.rumoaos5km.data.catalog.Sport
import br.com.rumoaos5km.data.catalog.Tracking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class DrillFilterTest {
    private fun ex(
        id: String,
        sport: Sport? = null,
        positions: List<Position> = emptyList(),
        equipment: List<Equipment> = listOf(Equipment.PESO_CORPORAL),
        variationOf: String? = null,
    ) = Exercise(
        id = id, name = id, category = if (sport != null) Category.DRILL else Category.CALISTENIA,
        primary = listOf(Muscle.QUADRICEPS), secondary = emptyList(), equipment = equipment,
        level = Level.INICIANTE, mechanic = null, tracking = Tracking.REPS, met = 5.0, unilateral = false,
        steps = listOf("a", "b", "c"), tips = listOf("t"), mistakes = listOf("m"), aliases = emptyList(),
        variationOf = variationOf, defaultSets = 3, defaultReps = 10, defaultSeconds = null, defaultRestSec = 45,
        sport = sport, positions = positions,
    )

    private val all = listOf(
        ex("agachamento"),
        ex("agachamento-halter", equipment = listOf(Equipment.HALTER)),
        ex("gol-queda", Sport.FUTEBOL, listOf(Position.GOLEIRO)),
        ex("gol-pegada-parede", Sport.FUTEBOL, listOf(Position.GOLEIRO), listOf(Equipment.BOLA_FUTEBOL, Equipment.PAREDE)),
        ex("gol-reflexo", Sport.FUTEBOL, listOf(Position.GOLEIRO), listOf(Equipment.PAREDE)),
        ex("atacante-chute", Sport.FUTEBOL, listOf(Position.ATACANTE), listOf(Equipment.BOLA_FUTEBOL, Equipment.GOL)),
        ex("futebol-aceleracao", Sport.FUTEBOL),
        ex("futebol-conducao", Sport.FUTEBOL, equipment = listOf(Equipment.BOLA_FUTEBOL, Equipment.CONES)),
        ex("boxe-sombra", Sport.BOXE),
    )

    @Before fun setUp() = ExerciseCatalog.setCustom(all)
    @After fun tearDown() = ExerciseCatalog.setCustom(emptyList())

    private fun ids(f: ExerciseFilter) = ExerciseCatalog.search(f).map { it.id }.toSet()

    @Test
    fun paredeContaComoSemEquipamento() {
        val sem = ids(ExerciseFilter(equipmentMode = EquipmentMode.SEM))
        assertTrue("gol-reflexo" in sem)
        assertTrue("agachamento" in sem)
        assertTrue("agachamento-halter" !in sem)
        assertTrue("gol-pegada-parede" !in sem)
        val com = ids(ExerciseFilter(equipmentMode = EquipmentMode.COM))
        assertEquals(setOf("agachamento-halter", "gol-pegada-parede", "atacante-chute", "futebol-conducao"), com)
    }

    @Test
    fun esporteEPosicaoIncluemOsGerais() {
        val goleiro = ids(ExerciseFilter(sports = setOf(Sport.FUTEBOL), positions = setOf(Position.GOLEIRO)))
        assertEquals(setOf("gol-queda", "gol-pegada-parede", "gol-reflexo", "futebol-aceleracao", "futebol-conducao"), goleiro)
        assertEquals(setOf("boxe-sombra"), ids(ExerciseFilter(sports = setOf(Sport.BOXE))))
        val goleiroSem = ExerciseCatalog.drills(Sport.FUTEBOL, Position.GOLEIRO, EquipmentMode.SEM).map { it.id }.toSet()
        assertEquals(setOf("gol-queda", "gol-reflexo", "futebol-aceleracao"), goleiroSem)
    }

    @Test
    fun buscaAchaPeloEsporteEPosicao() {
        assertTrue("gol-queda" in ids(ExerciseFilter(query = "goleiro")))
        assertTrue("boxe-sombra" in ids(ExerciseFilter(query = "boxe")))
    }

    @Test
    fun treinoDeDrillsPriorizaAPosicao() {
        val drills = ExerciseCatalog.drills(Sport.FUTEBOL, Position.GOLEIRO)
        val w = DrillWorkout.build(Sport.FUTEBOL, Position.GOLEIRO, EquipmentMode.TODOS, drills, 90)!!
        assertEquals("Drills · Futebol · Goleiro", w.name)
        val chosen = w.items.map { it.exerciseId }
        assertTrue(chosen.containsAll(listOf("gol-queda", "gol-pegada-parede", "gol-reflexo")))
        assertTrue(chosen.count { it.startsWith("futebol-") } <= 2)
        assertTrue(w.items.all { it.sets.size == 3 && it.sets.all { s -> s.reps == 10 } })
        assertEquals("Drills · Boxe (sem equipamento)", DrillWorkout.name(Sport.BOXE, null, EquipmentMode.SEM))
        assertEquals(null, DrillWorkout.build(Sport.KARATE, null, EquipmentMode.TODOS, emptyList(), 90))
    }

    @Test
    fun jsonIdaEVoltaComEsporte() {
        val e = all[2]
        val back = ExerciseCatalog.fromJson(ExerciseCatalog.toJson(e))
        assertEquals(Sport.FUTEBOL, back.sport)
        assertEquals(listOf(Position.GOLEIRO), back.positions)
    }
}
