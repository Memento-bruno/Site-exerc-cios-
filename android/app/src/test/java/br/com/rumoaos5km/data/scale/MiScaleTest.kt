package br.com.rumoaos5km.data.scale

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class MiScaleTest {
    private fun bytes(vararg v: Int) = ByteArray(v.size) { v[it].toByte() }

    // 2026-12-14 07:30:15, impedância 500 Ω, 85,40 kg (17080 / 200), estável com impedância.
    private val final = bytes(0x02, 0x26, 0xEA, 0x07, 12, 14, 7, 30, 15, 0xF4, 0x01, 0xB8, 0x42)

    @Test
    fun lePesagemCompleta() {
        val f = MiScaleParser.parse(final)!!
        assertEquals(85.4, f.kg, 1e-9)
        assertEquals(500, f.impedance)
        assertTrue(f.stable)
        assertFalse(f.removed)
        assertEquals(LocalDateTime.of(2026, 12, 14, 7, 30, 15), f.measuredAt)
    }

    @Test
    fun semImpedanciaAinda() {
        val f = MiScaleParser.parse(bytes(0x02, 0x24, 0xEA, 0x07, 12, 14, 7, 30, 15, 0, 0, 0xB8, 0x42))!!
        assertNull(f.impedance)
        assertTrue(f.stable)
    }

    @Test
    fun pessoaDesceu() {
        val f = MiScaleParser.parse(bytes(0x02, 0xA6, 0xEA, 0x07, 12, 14, 7, 30, 15, 0xF4, 0x01, 0xB8, 0x42))!!
        assertTrue(f.removed)
    }

    @Test
    fun ignoraPacoteDeOutroTamanho() {
        assertNull(MiScaleParser.parse(ByteArray(10)))
    }

    @Test
    fun composicaoFicaEmFaixasPlausiveis() {
        val c = BodyCompositionCalc.compute(85.4, 500, Profile(heightCm = 178, age = 35, sex = Sex.Masculino))
        assertTrue("gordura ${c.bodyFatPct}", c.bodyFatPct in 10.0..35.0)
        assertTrue("músculo ${c.muscleKg}", c.muscleKg in 50.0..75.0)
        assertTrue("água ${c.waterPct}", c.waterPct in 45.0..65.0)
        assertTrue("ossos ${c.boneKg}", c.boneKg in 2.0..4.5)
        assertTrue("tmb ${c.bmrKcal}", c.bmrKcal in 1500.0..2300.0)
        assertEquals(85.4 / (1.78 * 1.78), c.bmi, 1e-9)
        assertEquals(85.4 * (1 - c.bodyFatPct / 100), c.leanKg, 1e-9)
    }

    @Test
    fun maisImpedanciaMaisGordura() {
        val p = Profile(178, 35, Sex.Masculino)
        assertTrue(BodyCompositionCalc.fatPct(85.0, 600, p) > BodyCompositionCalc.fatPct(85.0, 400, p))
    }
}
