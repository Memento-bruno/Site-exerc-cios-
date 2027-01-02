package br.com.rumoaos5km.domain.run

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import br.com.rumoaos5km.kmp.LocalDate

class RunPlanGeneratorTest {
    private val start = LocalDate.of(2027, 1, 4)

    private fun req(current: Double, target: Double, days: Set<Int> = setOf(2, 4, 7), weeks: Int? = null, pace: Int? = null) =
        RunPlanRequest(
            currentKm = current, targetKm = target, weekdays = days, easyPaceSec = pace, startDate = start,
            weeks = weeks ?: RunPlanGenerator.minWeeks(current, target),
        )

    private val cases = listOf(
        req(0.0, 5.0), req(3.0, 10.0), req(5.0, 10.0, setOf(1, 3, 5, 7)), req(8.0, 21.1, setOf(1, 2, 4, 6, 7), pace = 360),
        req(12.0, 42.2, setOf(1, 2, 3, 4, 6, 7)), req(10.0, 42.2, setOf(2, 4, 6, 7), weeks = 12), req(6.0, 15.0),
    )

    @Test
    fun longaoSobeNoMaximo10PorCentoFora() {
        for (r in cases) {
            val p = RunPlanGenerator.generate(r)
            var lastBase: Double? = null
            for (w in p.weeks.filter { it.kind == WeekKind.BASE && it.sessions.none { s -> s.type == RunType.CAMINHADA_TROTE } }) {
                val l = w.sessions.first { it.weekday == r.weekdays.max() }.distanceKm
                lastBase?.let { prev -> assertTrue("${r.targetKm}: $prev -> $l", l <= prev * 1.12 + 0.11) }
                lastBase = l
            }
        }
    }

    @Test
    fun semanaLeveACada4EPolimento() {
        val p = RunPlanGenerator.generate(req(5.0, 21.1, weeks = 16))
        assertEquals(16, p.weeks.size)
        assertEquals(WeekKind.ALIVIO, p.weeks[3].kind)
        assertEquals(WeekKind.ALIVIO, p.weeks[7].kind)
        assertTrue(p.weeks[3].longKm < p.weeks[2].longKm * 0.8)
        // Meia: 2 semanas de polimento (1 + prova).
        assertEquals(WeekKind.POLIMENTO, p.weeks[14].kind)
        assertEquals(WeekKind.PROVA, p.weeks[15].kind)
        assertTrue(p.weeks[14].totalKm < p.weeks[12].totalKm)
        val race = p.weeks.last().sessions.last()
        assertEquals(RunType.PROVA, race.type)
        assertEquals(21.1, race.distanceKm, 0.01)
        val m = RunPlanGenerator.generate(req(12.0, 42.2))
        assertEquals(3, m.weeks.count { it.kind == WeekKind.POLIMENTO || it.kind == WeekKind.PROVA })
    }

    @Test
    fun longaoMaximoCoerenteComAlvo() {
        assertEquals(6.0, RunPlanGenerator.peakLong(5.0), 0.01)
        assertEquals(12.0, RunPlanGenerator.peakLong(10.0), 0.01)
        assertTrue(RunPlanGenerator.peakLong(21.1) in 18.0..20.0)
        assertTrue(RunPlanGenerator.peakLong(42.2) in 30.0..32.0)
        val p = RunPlanGenerator.generate(req(3.0, 10.0))
        assertTrue(p.peakLongKm >= 11.5 && p.peakLongKm <= 12.0)
        val long = p.weeks.flatMap { it.sessions }.filter { it.type == RunType.LONGAO }.maxOf { it.distanceKm }
        assertTrue(long <= 12.0)
    }

    @Test
    fun prazoCurtoAvisaENaoPassaDos10PorCento() {
        val min = RunPlanGenerator.minWeeks(3.0, 42.2)
        assertTrue(min > 20)
        val p = RunPlanGenerator.generate(req(3.0, 42.2, weeks = 8))
        assertTrue(p.warnings.any { it.startsWith("Prazo curto") })
        assertTrue(p.peakLongKm < RunPlanGenerator.peakLong(42.2))
        assertTrue(RunPlanGenerator.minWeeks(20.0, 21.1) <= RunPlanGenerator.minWeeks(5.0, 21.1))
        assertTrue(RunPlanGenerator.minWeeks(0.0, 5.0) >= RunPlanRequest.MIN_WEEKS)
    }

    @Test
    fun inicianteComecaComCaminhadaETrote() {
        val p = RunPlanGenerator.generate(req(0.0, 5.0))
        assertTrue(p.weeks.first().sessions.all { it.type == RunType.CAMINHADA_TROTE })
        assertTrue(p.weeks.first().sessions.none { it.type.quality })
        assertTrue(p.weeks.any { w -> w.sessions.any { it.type == RunType.LONGAO } })
        assertEquals(6, p.weeks.count { w -> w.sessions.all { it.type == RunType.CAMINHADA_TROTE } })
        assertTrue(p.weeks.size <= 14) // do zero aos 5 km em ~3 meses
        val quase = RunPlanGenerator.generate(req(2.5, 5.0))
        assertEquals(2, quase.weeks.count { w -> w.sessions.all { it.type == RunType.CAMINHADA_TROTE } })
        val exp = RunPlanGenerator.generate(req(8.0, 21.1))
        assertTrue(exp.weeks.flatMap { it.sessions }.none { it.type == RunType.CAMINHADA_TROTE })
    }

    @Test
    fun volumeMajoritariamenteLeveEQualidadesPorDias() {
        for (r in cases) {
            val p = RunPlanGenerator.generate(r)
            val total = p.weeks.sumOf { it.totalKm }
            val hard = p.weeks.sumOf { w -> w.sessions.sumOf { it.hardKm } }
            assertTrue("${r.targetKm}: ${hard / total}", hard / total <= 0.25)
            val base = p.weeks.filter { it.kind == WeekKind.BASE && it.sessions.none { s -> s.type == RunType.CAMINHADA_TROTE } }
            val expected = if (r.days >= 4) 2 else 1
            base.forEach { w -> assertEquals(expected, w.sessions.count { it.type.quality }) }
            p.weeks.forEach { w -> assertEquals(r.days, w.sessions.size) }
        }
    }

    @Test
    fun treinoDaSessaoTemTirosComoSeries() {
        val p = RunPlanGenerator.generate(req(5.0, 10.0, setOf(1, 3, 5, 7)))
        val tiros = p.weeks.flatMap { it.sessions }.first { it.type == RunType.TIROS_400 }
        val w = RunWorkout.build(p, tiros) { true }!!
        assertEquals(p.sessionId(tiros), w.id)
        val main = w.items.first { it.exerciseId == "corrida-tiros-400m" }
        assertEquals(tiros.reps, main.sets.size)
        assertTrue(main.sets.all { it.distanceM == 400 })
        assertEquals(3, w.items.size) // aquecimento, tiros, desaquecimento
        // Sem os drills de corrida na biblioteca, não dá para montar.
        assertEquals(null, RunWorkout.build(p, tiros) { false })
        val longo = p.weeks[1].sessions.last()
        val lw = RunWorkout.build(p, longo) { true }!!
        assertEquals((longo.distanceKm * 1000).toInt(), lw.items.single().sets.single().distanceM)
    }

    @Test
    fun jsonGuardaAsRespostas() {
        val r = req(4.5, 15.0, setOf(1, 3, 6), weeks = 14, pace = 390)
        val (id, back) = RunPlanJson.fromJson(RunPlanJson.toJson("abc", r))!!
        assertEquals("abc", id)
        assertEquals(r, back)
    }
}
