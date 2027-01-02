package br.com.rumoaos5km.live

import br.com.rumoaos5km.data.model.LoggedSet
import br.com.rumoaos5km.data.model.SessionEntry
import br.com.rumoaos5km.data.model.SetType
import br.com.rumoaos5km.data.model.WorkoutSession
import br.com.rumoaos5km.domain.SetRef
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import br.com.rumoaos5km.kmp.Instant

class LiveSnapshotTest {
    private val t0 = Instant.parse("2027-01-01T15:00:00Z")

    private fun set(done: Boolean = false, at: Instant? = null, type: SetType = SetType.NORMAL) =
        LoggedSet(type = type, reps = 10, weightKg = 60.0, done = done, completedAt = at)

    private fun session(vararg entries: SessionEntry, end: Instant? = null) =
        WorkoutSession(id = "s", name = "Peito e bíceps", start = t0, end = end, entries = entries.toList())

    private fun snap(
        s: WorkoutSession?,
        now: Instant,
        restEndsAt: Instant? = null,
        restTotal: Int = 90,
        timerEntry: String? = null,
        timerSet: Int = -1,
        timerEnds: Instant? = null,
        timerTotal: Int = 0,
        since: Instant? = null,
    ) = LiveSnapshot.of(
        s, restEndsAt, restTotal, timerEntry, timerSet, timerEnds, 0L, timerTotal, since, now,
        name = { mapOf("supino" to "Supino reto", "rosca" to "Rosca direta", "prancha" to "Prancha")[it] ?: it },
        values = { e, i -> "60 kg × ${e.sets[i].reps}" },
        isTimed = { it == "prancha" },
    )

    private val supino = SessionEntry(id = "a", exerciseId = "supino", restSec = 90,
        sets = listOf(set(true, t0.plusSeconds(60)), set(), set()))
    private val rosca = SessionEntry(id = "b", exerciseId = "rosca", restSec = 60, sets = listOf(set(), set()))
    private val prancha = SessionEntry(id = "c", exerciseId = "prancha", restSec = 60, sets = listOf(set()))

    @Test fun semTreinoOuTreinoEncerrado_naoMostraNada() {
        assertNull(snap(null, t0))
        assertNull(snap(session(supino, end = t0.plusSeconds(600)), t0.plusSeconds(700)))
    }

    @Test fun duranteODescanso_mostraAContagemEASerieQueVem() {
        val now = t0.plusSeconds(80)
        val s = snap(session(supino, rosca), now, restEndsAt = t0.plusSeconds(150))!!
        assertEquals(LiveSnapshot.Phase.DESCANSO, s.phase)
        assertEquals(t0.plusSeconds(150), s.phaseEnd)
        assertEquals("Supino reto", s.current!!.name)
        assertEquals("Série 2 de 3", s.current!!.setLabel)
        assertEquals("Supino reto", s.next!!.name)
        assertEquals(SetRef(0, 0), s.lastDone!!.ref)
        assertEquals(listOf("Rosca direta"), s.queue)
        assertEquals(1 to 5, s.doneSets to s.totalSets)
        assertEquals("supino", s.animationExerciseId)
    }

    @Test fun descansoQueJaAcabou_contaComoSerieDesdeOFimDoDescanso() {
        val now = t0.plusSeconds(200)
        val s = snap(session(supino, rosca), now, restEndsAt = t0.plusSeconds(150))!!
        assertEquals(LiveSnapshot.Phase.EXERCICIO, s.phase)
        assertEquals(t0.plusSeconds(150), s.phaseStart)
        assertNull(s.phaseEnd)
    }

    @Test fun semDescanso_contaDesdeAUltimaSerieOuOQueOAppSabe() {
        val now = t0.plusSeconds(300)
        assertEquals(t0.plusSeconds(60), snap(session(supino), now)!!.phaseStart)
        assertEquals(t0.plusSeconds(240), snap(session(supino), now, since = t0.plusSeconds(240))!!.phaseStart)
        // Nenhuma série feita: desde o começo do treino.
        assertEquals(t0, snap(session(rosca), now)!!.phaseStart)
    }

    @Test fun ultimaSerieDoExercicio_proximoEOutroExercicio() {
        val e = supino.copy(sets = listOf(set(true, t0.plusSeconds(60)), set(true, t0.plusSeconds(200)), set()))
        val s = snap(session(e, rosca, prancha), t0.plusSeconds(300))!!
        assertEquals("Série 3 de 3", s.current!!.setLabel)
        assertEquals("Rosca direta", s.next!!.name)
        assertEquals(listOf("Prancha"), s.queue)
    }

    @Test fun serieFeitaForaDeOrdem_atualEAPrimeiraPendenteDepoisDaUltimaFeita() {
        // A pessoa pulou o supino e fez a rosca: o atual é a 2ª série da rosca; o próximo não volta para trás.
        val s0 = supino.copy(sets = listOf(set(), set()))
        val r = rosca.copy(sets = listOf(set(true, t0.plusSeconds(100)), set()))
        val s = snap(session(s0, r), t0.plusSeconds(200))!!
        assertEquals(SetRef(1, 1), s.current!!.ref)
        assertNull(s.next)
    }

    @Test fun aquecimentoTemRotuloProprio() {
        val e = SessionEntry(id = "w", exerciseId = "supino", restSec = 90,
            sets = listOf(set(type = SetType.AQUECIMENTO), set(), set()))
        val s = snap(session(e), t0.plusSeconds(10))!!
        assertEquals("Aquecimento", s.current!!.setLabel)
        assertEquals("Série 1 de 2", s.next!!.setLabel)
    }

    @Test fun cronometroDaSeriePorTempo_temPrioridadeSobreODescanso() {
        val now = t0.plusSeconds(100)
        val s = snap(session(supino, prancha), now, restEndsAt = t0.plusSeconds(150),
            timerEntry = "c", timerSet = 0, timerEnds = t0.plusSeconds(130), timerTotal = 45)!!
        assertEquals(LiveSnapshot.Phase.SERIE_TEMPO, s.phase)
        assertEquals("Prancha", s.current!!.name)
        assertEquals(true, s.current!!.timed)
        assertEquals(t0.plusSeconds(130), s.phaseEnd)
        assertEquals(45, s.phaseTotalSec)
    }

    @Test fun tudoFeito_semAtualNemProximo() {
        val e = supino.copy(sets = listOf(set(true, t0.plusSeconds(60))))
        val s = snap(session(e), t0.plusSeconds(100))!!
        assertNull(s.current)
        assertNull(s.next)
        assertEquals(100, s.progressPercent)
    }
}
