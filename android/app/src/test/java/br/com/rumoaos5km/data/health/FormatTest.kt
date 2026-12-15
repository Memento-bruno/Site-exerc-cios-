package br.com.rumoaos5km.data.health

import org.junit.Assert.assertEquals
import org.junit.Test

class FormatTest {
    @Test
    fun variacaoComSinal() {
        assertEquals("+0,4", Format.signedOneDecimal(0.42))
        assertEquals("−1,3", Format.signedOneDecimal(-1.26))
        assertEquals("0,0", Format.signedOneDecimal(-0.01))
    }

    @Test
    fun numerosEmPortugues() {
        assertEquals("8.432", Format.int(8432))
        assertEquals("82,4", Format.oneDecimal(82.36))
    }

    @Test
    fun faixas() {
        assertEquals("Saudável", BodyRanges.of(22.0, BodyRanges.bmi()).label)
        assertEquals("Alto", BodyRanges.of(22.0, BodyRanges.fat(male = true, age = 35)).label)
        assertEquals("Normal", BodyRanges.of(6.0, BodyRanges.visceral()).label)
    }
}
