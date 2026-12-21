package br.com.rumoaos5km.domain

import br.com.rumoaos5km.data.model.LoggedSet
import br.com.rumoaos5km.data.model.SessionEntry
import br.com.rumoaos5km.data.model.SetType
import org.junit.Assert.assertEquals
import org.junit.Test

class SessionFlowRestTest {

    private fun entry(id: String, rest: Int, vararg types: SetType, group: Int? = null) =
        SessionEntry(id = id, exerciseId = id, sets = types.map { LoggedSet(type = it, reps = 10) }, restSec = rest, supersetGroup = group)

    private fun doneUpTo(entries: List<SessionEntry>, ref: SetRef): List<SessionEntry> =
        SessionFlow.setDone(entries, ref, true)

    @Test
    fun normalSetGetsFullRest() {
        val e = listOf(entry("a", 120, SetType.NORMAL, SetType.NORMAL))
        val after = doneUpTo(e, SetRef(0, 0))
        assertEquals(120, SessionFlow.restAfter(after, SetRef(0, 0)))
    }

    @Test
    fun noRestBeforeDropSet() {
        val e = listOf(entry("a", 120, SetType.NORMAL, SetType.DROP, SetType.NORMAL))
        val after = doneUpTo(e, SetRef(0, 0))
        assertEquals(0, SessionFlow.restAfter(after, SetRef(0, 0)))
        // Depois do drop, descanso cheio.
        val afterDrop = doneUpTo(after, SetRef(0, 1))
        assertEquals(120, SessionFlow.restAfter(afterDrop, SetRef(0, 1)))
    }

    @Test
    fun shortRestAfterWarmup() {
        val e = listOf(entry("a", 120, SetType.AQUECIMENTO, SetType.NORMAL))
        assertEquals(60, SessionFlow.restAfter(doneUpTo(e, SetRef(0, 0)), SetRef(0, 0)))
        val e2 = listOf(entry("b", 90, SetType.AQUECIMENTO, SetType.NORMAL))
        assertEquals(45, SessionFlow.restAfter(doneUpTo(e2, SetRef(0, 0)), SetRef(0, 0)))
        val e3 = listOf(entry("c", 40, SetType.AQUECIMENTO, SetType.NORMAL))
        assertEquals(30, SessionFlow.restAfter(doneUpTo(e3, SetRef(0, 0)), SetRef(0, 0)))
        val e4 = listOf(entry("d", 20, SetType.AQUECIMENTO, SetType.NORMAL))
        assertEquals(20, SessionFlow.restAfter(doneUpTo(e4, SetRef(0, 0)), SetRef(0, 0)))
    }

    @Test
    fun supersetStillRestsOnlyAtEndOfRound() {
        val e = listOf(
            entry("a", 90, SetType.NORMAL, SetType.NORMAL, group = 1),
            entry("b", 60, SetType.NORMAL, SetType.NORMAL, group = 1),
        )
        val a1 = doneUpTo(e, SetRef(0, 0))
        assertEquals(0, SessionFlow.restAfter(a1, SetRef(0, 0)))
        val b1 = doneUpTo(a1, SetRef(1, 0))
        assertEquals(90, SessionFlow.restAfter(b1, SetRef(1, 0)))
    }
}
