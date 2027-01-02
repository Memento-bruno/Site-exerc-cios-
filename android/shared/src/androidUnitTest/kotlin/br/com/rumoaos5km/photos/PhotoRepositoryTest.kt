package br.com.rumoaos5km.photos

import br.com.rumoaos5km.data.model.ProgressPhoto
import br.com.rumoaos5km.data.store.PhotoRepository
import br.com.rumoaos5km.kmp.LocalDate
import br.com.rumoaos5km.ui.photos.initialsOf
import br.com.rumoaos5km.ui.photos.summary
import org.junit.Assert.assertEquals
import org.junit.Test

class PhotoRepositoryTest {
    private val a = ProgressPhoto("corpo-1", LocalDate.of(2026, 10, 1), 82.5, "")
    private val b = ProgressPhoto("corpo-2", LocalDate.of(2026, 12, 30), 79.0, "pós-treino")
    private val c = ProgressPhoto("corpo-3", LocalDate.of(2026, 11, 15))

    @Test
    fun jsonRoundTripKeepsFieldsAndOrdersNewestFirst() {
        val text = PhotoRepository.toJson(listOf(a, b, c))
        val back = PhotoRepository.parseList(text)
        assertEquals(listOf(b, c, a), back)
    }

    @Test
    fun brokenItemIsSkipped() {
        val text = """[{"id":"x","date":"não é data"},{"id":"corpo-1","date":"2026-10-01","weightKg":82.5}]"""
        assertEquals(listOf(a), PhotoRepository.parseList(text))
        assertEquals(emptyList<ProgressPhoto>(), PhotoRepository.parseList(null))
    }

    @Test
    fun summaryShowsDaysAndWeight() {
        assertEquals("90 dias entre as fotos · −3,5 kg", summary(b, a))
        assertEquals("45 dias entre as fotos", summary(a, c))
        assertEquals("No mesmo dia · mesmo peso", summary(a, a))
    }

    @Test
    fun initials() {
        assertEquals("BF", initialsOf(" Bruno  Felix "))
        assertEquals("A", initialsOf("ana"))
        assertEquals("?", initialsOf(""))
    }
}
