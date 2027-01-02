package br.com.rumoaos5km.domain

import br.com.rumoaos5km.kmp.format
import br.com.rumoaos5km.data.model.LoggedSet
import br.com.rumoaos5km.data.model.PlannedSet
import br.com.rumoaos5km.data.model.SessionEntry
import br.com.rumoaos5km.data.model.SetType
import br.com.rumoaos5km.kmp.Instant

/** Aponta uma série do treino ao vivo: exercício [entry] (índice em `entries`) e série [set]. */
data class SetRef(val entry: Int, val set: Int)

/**
 * Regras puras do treino ao vivo (sem Compose nem Android), testáveis fora do celular.
 *
 * - **Bloco**: exercícios seguidos com o mesmo `supersetGroup` não nulo formam um bi-set/tri-set; um
 *   exercício sozinho é um bloco de um.
 * - **Rodada**: dentro de um bloco, a série `r` de cada exercício. A ordem de execução é
 *   A1 → B1 → (descanso) → A2 → B2 → (descanso) …
 * - **Descanso**: só começa quando a rodada do bloco termina (todas as séries `r` do bloco feitas).
 */
object SessionFlow {

    /** Faixas de índices de `entries` que formam cada bloco, na ordem. */
    fun blocks(entries: List<SessionEntry>): List<IntRange> {
        val out = mutableListOf<IntRange>()
        var i = 0
        while (i < entries.size) {
            val g = entries[i].supersetGroup
            var j = i
            if (g != null) while (j + 1 < entries.size && entries[j + 1].supersetGroup == g) j++
            out += i..j
            i = j + 1
        }
        return out
    }

    /** O bloco que contém o exercício [entryIndex] (ou só ele, se o índice for inválido). */
    fun blockOf(entries: List<SessionEntry>, entryIndex: Int): IntRange =
        blocks(entries).firstOrNull { entryIndex in it } ?: entryIndex..entryIndex

    /** true se o exercício faz parte de um bi-set/tri-set (bloco com 2+ exercícios). */
    fun isSuperset(entries: List<SessionEntry>, entryIndex: Int): Boolean =
        blockOf(entries, entryIndex).let { it.last > it.first }

    /** Todas as séries na ordem de execução (bi-sets alternando por rodada). */
    fun order(entries: List<SessionEntry>): List<SetRef> {
        val out = mutableListOf<SetRef>()
        for (b in blocks(entries)) {
            val rounds = b.maxOfOrNull { entries[it].sets.size } ?: 0
            for (r in 0 until rounds) for (e in b) if (r < entries[e].sets.size) out += SetRef(e, r)
        }
        return out
    }

    /**
     * Próxima série a fazer: a primeira pendente depois de [after] na ordem de execução; se não houver
     * nenhuma depois, a primeira pendente desde o começo (a pessoa pulou alguma). Null = tudo feito.
     */
    fun nextPending(entries: List<SessionEntry>, after: SetRef? = null): SetRef? {
        val ord = order(entries)
        fun pending(r: SetRef) = !entries[r.entry].sets[r.set].done
        if (after != null) {
            val pos = ord.indexOf(after)
            if (pos >= 0) ord.drop(pos + 1).firstOrNull(::pending)?.let { return it }
        }
        return ord.firstOrNull(::pending)
    }

    /**
     * Segundos de descanso depois de concluir [done] (com `entries` já contendo a série marcada).
     * 0 = não descansar: ainda falta alguma série da mesma rodada do bi-set, ou o treino acabou.
     * No bi-set, usa o maior descanso configurado entre os exercícios do bloco.
     * - Próxima série do mesmo exercício é um drop set: 0 (o drop emenda na série anterior).
     * - Série feita era aquecimento: descanso curto (metade do configurado, entre 30 e 60 s).
     */
    fun restAfter(entries: List<SessionEntry>, done: SetRef): Int {
        if (done.entry !in entries.indices) return 0
        if (nextPending(entries) == null) return 0
        val block = blockOf(entries, done.entry)
        val roundOpen = block.any { e ->
            val s = entries[e].sets.getOrNull(done.set)
            s != null && !s.done
        }
        if (roundOpen) return 0
        val full = block.maxOf { entries[it].restSec }.coerceAtLeast(0)
        if (full == 0) return 0
        val nextHere = nextPending(entries, done)
        if (nextHere != null && nextHere.entry == done.entry &&
            entries[nextHere.entry].sets[nextHere.set].type == SetType.DROP
        ) return 0
        val doneSet = entries[done.entry].sets.getOrNull(done.set)
        if (doneSet?.type == SetType.AQUECIMENTO) return minOf(full, warmupRest(full))
        return full
    }

    /** Descanso depois de um aquecimento: metade do configurado, no mínimo 30 s e no máximo 60 s. */
    fun warmupRest(full: Int): Int = (full / 2).coerceIn(30, 60)

    /** (séries feitas, séries no total). */
    fun progress(entries: List<SessionEntry>): Pair<Int, Int> =
        entries.sumOf { e -> e.sets.count { it.done } } to entries.sumOf { it.sets.size }

    /** Número da série de trabalho (sem aquecimento) para `Progression.suggest(setIndex = …)`. */
    fun workIndex(entry: SessionEntry, setIndex: Int): Int =
        entry.sets.take(setIndex.coerceAtLeast(0)).count { it.type != SetType.AQUECIMENTO }

    /** A série da última vez que corresponde à série [setIndex] (aquecimento com aquecimento). */
    fun previousFor(entry: SessionEntry, setIndex: Int, last: List<LoggedSet>?): LoggedSet? {
        val lastSets = last ?: return null
        val s = entry.sets.getOrNull(setIndex) ?: return null
        val warm = s.type == SetType.AQUECIMENTO
        val k = entry.sets.take(setIndex).count { (it.type == SetType.AQUECIMENTO) == warm }
        return lastSets.filter { (it.type == SetType.AQUECIMENTO) == warm }.getOrNull(k)
    }

    // ---------------------------------------------------------------- Alterações (devolvem cópias)

    /** Marca ou desmarca uma série. */
    fun setDone(entries: List<SessionEntry>, ref: SetRef, done: Boolean, now: Instant = Instant.now()): List<SessionEntry> =
        updateSet(entries, ref) { it.copy(done = done, completedAt = if (done) now else null) }

    /** Troca uma série por outra versão dela. Índices inválidos não mudam nada. */
    fun updateSet(entries: List<SessionEntry>, ref: SetRef, f: (LoggedSet) -> LoggedSet): List<SessionEntry> {
        val e = entries.getOrNull(ref.entry) ?: return entries
        if (ref.set !in e.sets.indices) return entries
        val sets = e.sets.toMutableList().also { it[ref.set] = f(it[ref.set]) }
        return entries.toMutableList().also { it[ref.entry] = e.copy(sets = sets) }
    }

    /** Adiciona uma série ao exercício copiando os valores da última (ainda não feita). */
    fun addSet(entries: List<SessionEntry>, entryIndex: Int): List<SessionEntry> {
        val e = entries.getOrNull(entryIndex) ?: return entries
        val base = e.sets.lastOrNull { it.type != SetType.AQUECIMENTO } ?: e.sets.lastOrNull()
        val copy = base?.copy(done = false, completedAt = null, rpe = null,
            type = if (base.type == SetType.AQUECIMENTO) SetType.NORMAL else base.type) ?: LoggedSet()
        return entries.toMutableList().also { it[entryIndex] = e.copy(sets = e.sets + copy) }
    }

    /** Remove uma série (o exercício fica, mesmo sem séries). */
    fun removeSet(entries: List<SessionEntry>, ref: SetRef): List<SessionEntry> {
        val e = entries.getOrNull(ref.entry) ?: return entries
        if (ref.set !in e.sets.indices) return entries
        return entries.toMutableList().also { it[ref.entry] = e.copy(sets = e.sets.filterIndexed { i, _ -> i != ref.set }) }
    }

    /** Remove um exercício da sessão. */
    fun removeEntry(entries: List<SessionEntry>, entryIndex: Int): List<SessionEntry> =
        entries.filterIndexed { i, _ -> i != entryIndex }

    /**
     * Cria a entrada de um exercício adicionado durante o treino. Valores pré-preenchidos com a última
     * vez ([last]); sem histórico, com as séries padrão ([planned], ex.: `Progression.defaultSets`).
     */
    fun newEntry(exerciseId: String, planned: List<PlannedSet>, restSec: Int, last: List<LoggedSet>?): SessionEntry {
        val plan = planned.ifEmpty { listOf(PlannedSet()) }
        val e = SessionEntry(exerciseId = exerciseId, sets = emptyList(), restSec = restSec.coerceAtLeast(0), planned = plan)
        return e.copy(sets = plan.mapIndexed { i, p -> prefill(p, i, plan, last) })
    }

    /**
     * Troca o exercício [entryIndex] por [newExerciseId] mantendo o nº de séries planejadas.
     * - Nenhuma série feita: troca no lugar (os tipos de série e o descanso ficam; a carga vem da
     *   última vez do novo exercício, ou fica vazia, porque o aparelho é outro).
     * - Já há séries feitas: o exercício atual fica só com elas e o novo entra logo depois com as que
     *   faltavam, para o histórico não misturar os dois.
     */
    fun swapExercise(
        entries: List<SessionEntry>,
        entryIndex: Int,
        newExerciseId: String,
        last: List<LoggedSet>?,
        newId: () -> String,
    ): List<SessionEntry> {
        val e = entries.getOrNull(entryIndex) ?: return entries
        if (e.exerciseId == newExerciseId) return entries
        val doneSets = e.sets.filter { it.done }
        val pendingIdx = e.sets.indices.filter { !e.sets[it].done }
        val pendingPlan = pendingIdx.map { i ->
            e.planned.getOrNull(i)?.copy(weightKg = null) ?: PlannedSet(type = e.sets[i].type, reps = e.sets[i].reps, seconds = e.sets[i].seconds)
        }
        val refill = { plan: List<PlannedSet>, base: List<LoggedSet> ->
            plan.mapIndexed { k, p ->
                val prev = previousInPlan(plan, k, last)
                val b = base[k]
                LoggedSet(
                    type = b.type,
                    reps = p.reps ?: prev?.reps ?: b.reps,
                    weightKg = prev?.weightKg,
                    seconds = p.seconds ?: prev?.seconds ?: b.seconds,
                    distanceM = p.distanceM ?: prev?.distanceM,
                )
            }
        }
        val out = entries.toMutableList()
        if (doneSets.isEmpty()) {
            val plan = e.sets.indices.map { i ->
                e.planned.getOrNull(i)?.copy(weightKg = null) ?: PlannedSet(type = e.sets[i].type, reps = e.sets[i].reps, seconds = e.sets[i].seconds)
            }
            out[entryIndex] = e.copy(exerciseId = newExerciseId, planned = plan, sets = refill(plan, e.sets))
            return out
        }
        out[entryIndex] = e.copy(
            sets = doneSets,
            planned = e.sets.indices.filter { e.sets[it].done }.mapNotNull { e.planned.getOrNull(it) },
        )
        if (pendingIdx.isNotEmpty()) {
            val base = pendingIdx.map { e.sets[it] }
            out.add(
                entryIndex + 1,
                SessionEntry(
                    id = newId(),
                    exerciseId = newExerciseId,
                    sets = refill(pendingPlan, base),
                    restSec = e.restSec,
                    notes = "",
                    supersetGroup = e.supersetGroup,
                    planned = pendingPlan,
                ),
            )
        }
        return out
    }

    private fun previousInPlan(plan: List<PlannedSet>, i: Int, last: List<LoggedSet>?): LoggedSet? {
        val lastSets = last ?: return null
        val p = plan.getOrNull(i) ?: return null
        val warm = p.type == SetType.AQUECIMENTO
        val k = plan.take(i).count { (it.type == SetType.AQUECIMENTO) == warm }
        return lastSets.filter { (it.type == SetType.AQUECIMENTO) == warm }.getOrNull(k)
    }

    private fun prefill(p: PlannedSet, i: Int, plan: List<PlannedSet>, last: List<LoggedSet>?): LoggedSet {
        val prev = previousInPlan(plan, i, last)
        return LoggedSet(
            type = p.type,
            reps = p.reps ?: prev?.reps,
            weightKg = p.weightKg ?: prev?.weightKg,
            seconds = p.seconds ?: prev?.seconds,
            distanceM = p.distanceM ?: prev?.distanceM,
        )
    }

    // ---------------------------------------------------------------- Texto

    /** "1:30" para descanso; "1:02:05" acima de uma hora. Negativos viram "0:00". */
    fun clock(totalSec: Long): String {
        val s = totalSec.coerceAtLeast(0)
        val h = s / 3600; val m = (s % 3600) / 60; val r = s % 60
        return if (h > 0) "%d:%02d:%02d".format(h, m, r) else "%d:%02d".format(m, r)
    }
}
