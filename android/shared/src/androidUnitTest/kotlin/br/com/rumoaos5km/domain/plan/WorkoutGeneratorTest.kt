package br.com.rumoaos5km.domain.plan

import br.com.rumoaos5km.data.catalog.Equipment
import br.com.rumoaos5km.data.catalog.Exercise
import br.com.rumoaos5km.data.catalog.ExerciseCatalog
import br.com.rumoaos5km.data.catalog.Level
import br.com.rumoaos5km.data.model.SetType
import br.com.rumoaos5km.data.model.Sex
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WorkoutGeneratorTest {
    private val catalog: List<Exercise> by lazy {
        val dir = listOf(File("src/commonMain/composeResources/files/exercicios"), File("shared/src/commonMain/composeResources/files/exercicios")).first { it.isDirectory }
        dir.listFiles { f -> f.name.endsWith(".json") }!!.sortedBy { it.name }.flatMap { ExerciseCatalog.parse(it.readText()) }
    }
    private val byId by lazy { catalog.associateBy { it.id } }

    private fun request(
        goal: Goal = Goal.HIPERTROFIA,
        exp: Experience = Experience.INTERMEDIARIO,
        days: Int = 4,
        minutes: Int = 60,
        preset: EquipmentPreset = EquipmentPreset.ACADEMIA_COMPLETA,
        limitations: Set<Limitation> = emptySet(),
        focus: Focus = Focus.EQUILIBRADO,
        variant: Int = 0,
    ) = PlanRequest(
        goal = goal,
        experience = exp,
        focus = focus,
        weekdays = PlanRequest.defaultWeekdays(days),
        minutes = minutes,
        preset = preset,
        equipment = preset.equipment(emptySet()),
        limitations = limitations,
        weightKg = 80.0,
        heightCm = 178,
        sex = Sex.MASCULINO,
        age = 32,
        targetWeightKg = null,
        weeks = 12,
        variant = variant,
    )

    @Test
    fun todasAsCombinacoesGeramTreinosValidos() {
        val problems = mutableListOf<String>()
        for (goal in Goal.entries) for (exp in Experience.entries) for (days in 2..6) for (minutes in PlanRequest.MINUTE_OPTIONS)
            for (preset in EquipmentPreset.entries) for (focus in Focus.entries) {
                if (preset == EquipmentPreset.MINHA_ACADEMIA) continue
                val r = request(goal, exp, days, minutes, preset, focus = focus, variant = (days + minutes) % 3)
                val plan = WorkoutGenerator.generate(r, catalog)
                val tag = "$goal/$exp/$days/$minutes/$preset/$focus"
                if (plan.days.isEmpty()) problems += "$tag: sem treinos"
                val expectedDays = if (goal == Goal.MOBILIDADE) minOf(days, 3) else days
                if (plan.days.size != expectedDays) problems += "$tag: ${plan.days.size} treinos"
                val allDays = plan.days.flatMap { it.weekdays }
                if (allDays.toSet() != r.weekdays) problems += "$tag: dias da semana $allDays"
                for (d in plan.days) {
                    if (d.items.size < 3) problems += "$tag/${d.name}: só ${d.items.size} exercícios"
                    if (d.estimatedMinutes > minutes + 8) problems += "$tag/${d.name}: ${d.estimatedMinutes} min"
                    if (d.items.map { it.exerciseId }.toSet().size != d.items.size) problems += "$tag/${d.name}: exercício repetido"
                    for (item in d.items) {
                        val e = byId[item.exerciseId]
                        if (e == null) { problems += "$tag: id ${item.exerciseId}"; continue }
                        if (!e.equipment.all { it in r.equipment || it == Equipment.PESO_CORPORAL }) problems += "$tag: ${e.id} sem equipamento"
                        if (exp == Experience.INICIANTE && e.level != Level.INICIANTE) problems += "$tag: ${e.id} difícil"
                        if (item.sets.none { it.type != SetType.AQUECIMENTO }) problems += "$tag: ${e.id} sem séries"
                    }
                }
            }
        assertTrue(problems.take(40).joinToString("\n"), problems.isEmpty())
    }

    @Test
    fun limitacoesTiramExerciciosDeRisco() {
        val r = request(goal = Goal.FORCA, exp = Experience.AVANCADO, days = 4, limitations = setOf(Limitation.LOMBAR, Limitation.JOELHO, Limitation.OMBRO))
        val ids = WorkoutGenerator.generate(r, catalog).days.flatMap { d -> d.items.map { it.exerciseId } }
        val bad = ids.filter {
            it.startsWith("levantamento-terra-convencional") || it == "agachamento-livre-barra" ||
                it == "desenvolvimento-militar-barra" || it.contains("paralelas") || it.contains("salto")
        }
        assertTrue("Exercícios de risco: $bad", bad.isEmpty())
    }

    @Test
    fun casaSoComCorpoAvisaQueFaltaPuxar() {
        val plan = WorkoutGenerator.generate(request(preset = EquipmentPreset.CASA_CORPO, days = 3), catalog)
        assertTrue(plan.warnings.any { it.contains("puxar") })
    }

    @Test
    fun variacaoTrocaExercicios() {
        val a = WorkoutGenerator.generate(request(variant = 0), catalog).days.flatMap { d -> d.items.map { it.exerciseId } }
        val b = WorkoutGenerator.generate(request(variant = 1), catalog).days.flatMap { d -> d.items.map { it.exerciseId } }
        assertTrue(a != b)
    }

    @Test
    fun prazoDePerdaRapidoDemaisSugereOutro() {
        val r = request(goal = Goal.EMAGRECER).copy(weightKg = 90.0, targetWeightKg = 75.0, weeks = 6)
        val a = GoalCheck.analyze(r)
        assertEquals(Feasibility.IRREAL, a.feasibility)
        assertNotNull(a.suggestedWeeks)
        val s = a.suggestedWeeks!!
        assertTrue("sugeriu $s", s in 20..26)
        assertTrue((a.kcalPerDay ?: 0) >= 1500)
        // Com o prazo sugerido fica realista.
        assertEquals(Feasibility.REALISTA, GoalCheck.analyze(r.copy(weeks = s)).feasibility)
    }

    @Test
    fun metaAbaixoDoPesoSaudavelNaoERecomendada() {
        val r = request(goal = Goal.EMAGRECER).copy(weightKg = 60.0, heightCm = 175, targetWeightKg = 52.0, weeks = 30)
        val a = GoalCheck.analyze(r)
        assertEquals(Feasibility.NAO_RECOMENDADO, a.feasibility)
        assertTrue((a.suggestedTargetKg ?: 0.0) >= 56.0)
    }

    @Test
    fun ganhoDeMassaRapidoDemaisEIrreal() {
        val r = request(goal = Goal.HIPERTROFIA, exp = Experience.AVANCADO).copy(weightKg = 80.0, targetWeightKg = 90.0, weeks = 12)
        assertEquals(Feasibility.IRREAL, GoalCheck.analyze(r).feasibility)
    }

    /** Imprime planos de exemplo (útil para revisar à mão: `./gradlew testDebugUnitTest -i`). */
    @Test
    fun exemplos() {
        listOf(
            request(goal = Goal.EMAGRECER, exp = Experience.INICIANTE, days = 3, minutes = 60).copy(weightKg = 92.0, targetWeightKg = 82.0, weeks = 10),
            request(goal = Goal.FORCA, exp = Experience.AVANCADO, days = 4, minutes = 75),
            request(goal = Goal.HIPERTROFIA, exp = Experience.INTERMEDIARIO, days = 3, minutes = 45, preset = EquipmentPreset.CASA_HALTERES),
            request(goal = Goal.HIPERTROFIA, exp = Experience.INTERMEDIARIO, days = 5, minutes = 60, focus = Focus.INFERIORES, limitations = setOf(Limitation.JOELHO)),
            request(goal = Goal.MOBILIDADE, exp = Experience.INICIANTE, days = 3, minutes = 30),
        ).forEach { print(it) }
    }

    private fun print(r: PlanRequest) {
        val plan = WorkoutGenerator.generate(r, catalog)
        println("=== ${r.goal} ${r.experience} ${r.daysPerWeek}x ${r.minutes}min ${r.preset} ${r.focus} ${r.limitations}")
        println("${plan.splitName}: ${plan.splitWhy}")
        println("${plan.analysis.feasibility} · ${plan.analysis.headline} · ${plan.analysis.kcalPerDay} kcal · ${plan.analysis.proteinG} g")
        plan.analysis.details.forEach { println("  - $it") }
        plan.analysis.phases.forEach { println("  > ${it.title}: ${it.text}") }
        for (d in plan.days) {
            println("${d.name} (${d.estimatedMinutes} min, dias ${d.weekdays})")
            for (i in d.items) {
                val work = i.sets.filter { it.type != SetType.AQUECIMENTO }
                val warm = i.sets.size - work.size
                val s = work.first()
                val dose = s.seconds?.let { "${it}s" } ?: "${s.reps}-${s.repsMax}"
                println("   ${byId[i.exerciseId]?.name}: ${if (warm > 0) "${warm}A+" else ""}${work.size}x$dose, ${i.restSec}s${i.supersetGroup?.let { " [bi-set $it]" } ?: ""}")
            }
        }
        plan.warnings.forEach { println("! $it") }
    }
}
