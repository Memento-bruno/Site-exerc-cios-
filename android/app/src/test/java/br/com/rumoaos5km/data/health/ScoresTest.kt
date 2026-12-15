package br.com.rumoaos5km.data.health

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class ScoresTest {
    private val t0 = Instant.parse("2026-12-14T02:00:00Z")
    private fun night(asleep: Long, awake: Long, deep: Long, rem: Long, light: Long) =
        SleepNight(t0, t0.plusSeconds((asleep + awake) * 60), asleep, awake, light, deep, rem)

    @Test
    fun noiteIdealDaNotaAlta() {
        assertEquals(100, Scores.sleep(night(480, 20, 90, 110, 280)))
    }

    @Test
    fun noiteCurtaDaNotaBaixa() {
        val s = Scores.sleep(night(300, 60, 30, 40, 230))
        assertTrue("nota $s", s < 60)
    }

    @Test
    fun estressePelaVfc() {
        // VFC abaixo da média pessoal → estresse maior.
        val baixo = Scores.stress(hrvMs = 60.0, hrvBaseline = 50.0, hrNow = null, rhr = null)!!
        val alto = Scores.stress(hrvMs = 30.0, hrvBaseline = 50.0, hrNow = null, rhr = null)!!
        assertTrue(baixo < alto)
        assertNull(Scores.stress(null, null, null, null))
    }

    @Test
    fun repousoPelaNoite() {
        val base = Instant.parse("2026-12-14T03:00:00Z")
        val bpms = listOf(62L, 58, 55, 54, 53, 54, 56, 60, 70)
        val night = bpms.mapIndexed { i, b -> HrSample(base.plusSeconds(i * 600L), b) }
        assertEquals((55 + 54 + 53 + 54 + 56) / 5.0, Scores.restingFromSamples(night, emptyList())!!, 1e-9)
    }

    @Test
    fun linhaDeBaseIgnoraHoje() {
        val d = LocalDate.of(2026, 12, 10)
        val h = listOf(40.0, 50.0, 60.0, 10.0).mapIndexed { i, v -> DayValue(d.plusDays(i.toLong()), v) }
        assertEquals(50.0, Scores.baseline(h)!!, 1e-9)
    }

    @Test
    fun faixas() {
        assertEquals("Saudável", BodyRanges.of(22.0, BodyRanges.bmi()).label)
        assertEquals("Alto", BodyRanges.of(22.0, BodyRanges.fat(male = true, age = 35)).label)
    }
}
