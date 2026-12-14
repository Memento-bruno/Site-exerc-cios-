package br.com.rumoaos5km.data.health

import org.junit.Assert.assertEquals
import org.junit.Test

class FormatTest {
    @Test
    fun sono() {
        assertEquals("7 h 30", Format.sleep(450))
        assertEquals("7 h 05", Format.sleep(425))
        assertEquals("7 h", Format.sleep(420))
        assertEquals("45 min", Format.sleep(45))
    }

    @Test
    fun variacaoComSinal() {
        assertEquals("+0,4", Format.signedOneDecimal(0.42))
        assertEquals("−1,3", Format.signedOneDecimal(-1.26))
        assertEquals("0,0", Format.signedOneDecimal(-0.01))
    }

    @Test
    fun nomeDaFonte() {
        assertEquals("Samsung Health", Format.sourceName("com.sec.android.app.shealth"))
        assertEquals("com.outro.app", Format.sourceName("com.outro.app"))
    }

    @Test
    fun numerosEmPortugues() {
        assertEquals("8.432", Format.int(8432))
        assertEquals("82,4", Format.oneDecimal(82.36))
    }
}
