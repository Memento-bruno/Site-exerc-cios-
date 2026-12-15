package br.com.rumoaos5km.data.health

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class HealthMathTest {
    private val zone = ZoneId.of("America/Sao_Paulo")
    private fun t(s: String) = Instant.parse(s)

    @Test
    fun umaPesagemPorDiaAUltimaDoDia() {
        val pts = HealthMath.dailyWeights(
            listOf(
                t("2026-12-10T10:00:00Z") to 90.0,
                t("2026-12-10T22:00:00Z") to 89.6,
                // 01:00 UTC do dia 12 ainda é dia 11 em São Paulo.
                t("2026-12-12T01:00:00Z") to 89.2,
            ),
            zone,
        )
        assertEquals(listOf(LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 11)), pts.map { it.date })
        assertEquals(89.6, pts.first().kg, 0.0)
        assertEquals(-0.4, HealthMath.weightDelta(pts)!!, 1e-9)
    }

    @Test
    fun variacaoPrecisaDeDoisPontos() {
        assertNull(HealthMath.weightDelta(listOf(WeightPoint(LocalDate.of(2026, 12, 1), 90.0))))
    }
}
