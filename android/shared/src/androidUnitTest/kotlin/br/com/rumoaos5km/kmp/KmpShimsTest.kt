package br.com.rumoaos5km.kmp

import br.com.rumoaos5km.data.EXERCISE_FILES
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** As versões comuns de java.time, org.json e String.format dão o mesmo resultado que as do Java. */
class KmpShimsTest {
    private val ptBr = Locale.forLanguageTag("pt-BR")
    private val jPtBr = java.util.Locale.forLanguageTag("pt-BR")

    @Test
    fun formatIgualAoJava() {
        val cases = listOf<Pair<String, Array<Any>>>(
            "%d:%02d" to arrayOf(3, 7),
            "%d:%02d:%02d" to arrayOf(1, 2, 3),
            "%02d" to arrayOf(9),
            "%dh%02d" to arrayOf(2, 5),
            "%d min" to arrayOf(45),
            "%.1f" to arrayOf(62.25),
            "%.1f" to arrayOf(0.05),
            "%.1f t" to arrayOf(12.345),
            "%.1f km" to arrayOf(5.0),
            "%d:%02d/km" to arrayOf(5, 30),
        )
        for ((fmt, args) in cases) {
            assertEquals(fmt, java.lang.String.format(java.util.Locale.ROOT, fmt, *args), fmt.format(*args))
            assertEquals(fmt, java.lang.String.format(jPtBr, fmt, *args), fmt.format(ptBr, *args))
        }
        assertEquals(java.lang.String.format(jPtBr, "%,d", 1234567), String.format(ptBr, "%,d", 1234567))
        assertEquals("1.234", NumberFormat.getIntegerInstance(ptBr).format(1234L))
    }

    @Test
    fun datasEmPortugues() {
        val zone = ZoneId.of("America/Sao_Paulo")
        val jZone = java.time.ZoneId.of("America/Sao_Paulo")
        val ms = 1_767_312_000_000L // 2026-01-02
        val patterns = listOf("EEEE, d 'de' MMMM", "d 'de' MMMM 'de' yyyy", "EEE, d 'de' MMM", "d MMM yyyy", "HH:mm", "MMMM yyyy", "d MMM", "EEE, d MMM")
        for (p in patterns) {
            val mine = Instant.ofEpochMilli(ms).atZone(zone).format(DateTimeFormatter.ofPattern(p, ptBr))
            val java = java.time.Instant.ofEpochMilli(ms).atZone(jZone).format(java.time.format.DateTimeFormatter.ofPattern(p, jPtBr))
            assertEquals(p, java, mine)
        }
    }

    @Test
    fun calendario() {
        val d = LocalDate.parse("2027-01-01")
        assertEquals(DayOfWeek.FRIDAY, d.dayOfWeek)
        assertEquals(5, d.dayOfWeek.value)
        assertEquals("2026-12-28", d.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).toString())
        assertEquals("2027-02-28", LocalDate.parse("2027-01-31").plusMonths(1).toString())
        assertEquals(31L, ChronoUnit.DAYS.between(d, LocalDate.parse("2027-02-01")))
        val ym = YearMonth.from(LocalDate.parse("2028-02-10"))
        assertEquals(29, ym.lengthOfMonth())
        assertEquals("2028-01", ym.minusMonths(1).toString())
        assertEquals(YearMonth.parse("2027-12"), YearMonth.of(2028, 1).minusMonths(1))
        assertTrue(YearMonth.of(2026, 12).isBefore(YearMonth.of(2027, 1)))
    }

    @Test
    fun jsonIdaEVolta() {
        val o = JSONObject().put("a", 1).put("b", 62.5).put("c", "x\"y\nz").put("d", true).put("e", JSONArray(listOf(1, 2)))
            .put("big", 1_767_312_000_000L).put("inteiro", 3.0)
        val back = JSONObject(o.toString())
        assertEquals(1, back.getInt("a"))
        assertEquals(62.5, back.getDouble("b"), 0.0)
        assertEquals("x\"y\nz", back.getString("c"))
        assertTrue(back.getBoolean("d"))
        assertEquals(2, back.getJSONArray("e").length())
        assertEquals(1_767_312_000_000L, back.getLong("big"))
        assertEquals(3.0, back.getDouble("inteiro"), 0.0)
        assertEquals("", back.optString("falta"))
        assertTrue(back.optDouble("falta").isNaN())
        assertFalse(back.has("falta"))
        // Mesmo texto que o org.json gravava (arquivos antigos e backups continuam compatíveis).
        val org = org.json.JSONObject(o.toString())
        assertEquals(org.getDouble("b"), back.getDouble("b"), 0.0)
        val fromOrg = JSONObject(org.toString())
        for (k in back.keys()) assertEquals(k, back.get(k).toString(), fromOrg.get(k).toString())
    }

    @Test
    fun acentos() {
        assertEquals("triceps abducao panturrilha", stripAccents("tríceps abdução panturrilha"))
    }

    @Test
    fun listaDeArquivosDaBibliotecaCompleta() {
        val dir = listOf(File("src/commonMain/composeResources/files/exercicios"), File("shared/src/commonMain/composeResources/files/exercicios")).first { it.isDirectory }
        val files = dir.listFiles { f -> f.name.endsWith(".json") }!!.map { it.name }.sorted()
        assertEquals("Atualize EXERCISE_FILES em data/AppStartup.kt", files, EXERCISE_FILES.sorted())
    }
}
