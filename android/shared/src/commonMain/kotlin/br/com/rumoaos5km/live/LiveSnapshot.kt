package br.com.rumoaos5km.live

import br.com.rumoaos5km.data.model.SessionEntry
import br.com.rumoaos5km.data.model.SetType
import br.com.rumoaos5km.data.model.WorkoutSession
import br.com.rumoaos5km.domain.SessionFlow
import br.com.rumoaos5km.domain.SetRef
import br.com.rumoaos5km.kmp.Instant

/**
 * O que os widgets e o aviso ao vivo mostram do treino em andamento, num instante.
 * Calculado por [LiveSnapshot.of] a partir do treino, do descanso e do cronômetro da série (regras puras,
 * testáveis fora do celular). Os relógios andam sozinhos na tela: aqui só vão os instantes de início/fim.
 */
data class LiveSnapshot(
    val phase: Phase,
    val workoutName: String,
    val sessionStart: Instant,
    /** EXERCICIO: desde quando a série atual está correndo (conta para cima). */
    val phaseStart: Instant,
    /** DESCANSO e SERIE_TEMPO: quando acaba (conta para baixo). Null nas outras fases. */
    val phaseEnd: Instant?,
    /** Duração total do descanso ou da série por tempo (s), para "de 1:30". */
    val phaseTotalSec: Int,
    /** Série por tempo pausada: restante congelado (ms). */
    val pausedLeftMs: Long?,
    /** A série a fazer agora (no descanso: a que vem depois do descanso). */
    val current: SetInfo?,
    /** A série que vem depois de [current]. */
    val next: SetInfo?,
    /** Última série feita (para "Feito: …" no descanso). */
    val lastDone: SetInfo?,
    /** Nomes dos exercícios seguintes, depois de [next] (sem repetir). */
    val queue: List<String>,
    val doneSets: Int,
    val totalSets: Int,
) {
    enum class Phase { EXERCICIO, DESCANSO, SERIE_TEMPO }

    /** Exercício cuja animação aparece: o atual (no descanso, o que vem depois do descanso). */
    val animationExerciseId: String? get() = current?.exerciseId

    val progressPercent: Int get() = if (totalSets == 0) 0 else (doneSets * 100 / totalSets)

    data class SetInfo(
        val exerciseId: String,
        val name: String,
        /** "Série 2 de 4" ou "Aquecimento". */
        val setLabel: String,
        /** "60 kg × 10", "0:45"… ("" quando não há valores). */
        val values: String,
        val ref: SetRef,
        /** true se a série é por tempo (prancha, alongamento): o botão "Série feita" usa o tempo planejado. */
        val timed: Boolean,
    )

    companion object {
        /**
         * @param restEndsAt fim do descanso (null = sem descanso). Um fim já passado conta como descanso acabado.
         * @param timerEntryId/[timerSet]/[timerEndsAt]/[timerPausedLeftMs]/[timerTotalSec] cronômetro da série por tempo.
         * @param exerciseSince quando a série atual começou, se o app sabe (ex.: o descanso acabou às 15:40).
         * @param name nome do exercício pelo id; [values] texto dos valores da série; [isTimed] série por tempo.
         */
        fun of(
            session: WorkoutSession?,
            restEndsAt: Instant?,
            restTotalSec: Int,
            timerEntryId: String?,
            timerSet: Int,
            timerEndsAt: Instant?,
            timerPausedLeftMs: Long,
            timerTotalSec: Int,
            exerciseSince: Instant?,
            now: Instant,
            name: (String) -> String,
            values: (SessionEntry, Int) -> String,
            isTimed: (String) -> Boolean,
        ): LiveSnapshot? {
            val s = session ?: return null
            if (!s.isActive) return null
            val entries = s.entries
            val last = lastDoneRef(entries)

            fun info(ref: SetRef?): SetInfo? {
                val r = ref ?: return null
                val e = entries.getOrNull(r.entry) ?: return null
                val set = e.sets.getOrNull(r.set) ?: return null
                val label = if (set.type == SetType.AQUECIMENTO) "Aquecimento" else {
                    val works = e.sets.count { it.type != SetType.AQUECIMENTO }
                    "Série ${SessionFlow.workIndex(e, r.set) + 1} de $works"
                }
                return SetInfo(e.exerciseId, name(e.exerciseId), label, values(e, r.set).takeIf { it != "—" } ?: "", r, isTimed(e.exerciseId))
            }

            // Cronômetro da série por tempo tem prioridade: é a série que está sendo feita.
            val timerIdx = timerEntryId?.let { id -> entries.indexOfFirst { it.id == id } } ?: -1
            val timerRef = if (timerIdx >= 0 && timerSet in entries[timerIdx].sets.indices) SetRef(timerIdx, timerSet) else null

            val restOn = restEndsAt != null && restEndsAt.isAfter(now) && timerRef == null
            val currentRef = timerRef ?: SessionFlow.nextPending(entries, last)
            val nextRef = currentRef?.let { c -> SessionFlow.nextPending(entries, c).takeIf { it != c && it != null && !isBefore(entries, it, c) } }
            val current = info(currentRef)
            val next = info(nextRef)
            val (done, total) = SessionFlow.progress(entries)

            // Fila: exercícios depois do próximo, na ordem, sem repetir e sem o atual/próximo.
            val queue = run {
                val shown = setOfNotNull(current?.exerciseId, next?.exerciseId)
                val from = nextRef ?: currentRef
                val ord = SessionFlow.order(entries)
                val pos = from?.let { ord.indexOf(it) } ?: -1
                ord.drop(pos + 1)
                    .filter { !entries[it.entry].sets[it.set].done }
                    .map { entries[it.entry].exerciseId }
                    .distinct()
                    .filter { it !in shown }
                    .map(name)
            }

            val phase: Phase
            val start: Instant
            val end: Instant?
            val totalSec: Int
            var paused: Long? = null
            when {
                timerRef != null -> {
                    phase = Phase.SERIE_TEMPO
                    totalSec = timerTotalSec
                    end = timerEndsAt
                    if (timerEndsAt == null) paused = timerPausedLeftMs.coerceAtLeast(0L)
                    start = timerEndsAt?.minusSeconds(timerTotalSec.toLong()) ?: now
                }
                restOn -> {
                    phase = Phase.DESCANSO
                    end = restEndsAt
                    totalSec = restTotalSec
                    start = restEndsAt!!.minusSeconds(restTotalSec.toLong())
                }
                else -> {
                    phase = Phase.EXERCICIO
                    end = null
                    totalSec = 0
                    // Desde quando: o fim do descanso (se já passou), o que o app sabe, a última série ou o começo.
                    val lastAt = last?.let { entries[it.entry].sets[it.set].completedAt }
                    val candidates = listOfNotNull(
                        s.start,
                        lastAt,
                        restEndsAt?.takeIf { !it.isAfter(now) },
                        exerciseSince,
                    ).filter { !it.isAfter(now) }
                    start = candidates.maxOrNull() ?: now
                }
            }
            return LiveSnapshot(
                phase = phase,
                workoutName = s.name,
                sessionStart = s.start,
                phaseStart = start,
                phaseEnd = end,
                phaseTotalSec = totalSec,
                pausedLeftMs = paused,
                current = current,
                next = next,
                lastDone = info(last),
                queue = queue,
                doneSets = done,
                totalSets = total,
            )
        }

        /** A série feita mais recentemente (pelo horário; sem horário, a última feita na ordem). */
        fun lastDoneRef(entries: List<SessionEntry>): SetRef? {
            val ord = SessionFlow.order(entries)
            val done = ord.filter { entries[it.entry].sets[it.set].done }
            if (done.isEmpty()) return null
            return done.withIndex().maxWith(
                compareBy<IndexedValue<SetRef>> { entries[it.value.entry].sets[it.value.set].completedAt ?: Instant.MIN }
                    .thenBy { it.index },
            ).value
        }

        /** true se [a] vem antes de [b] na ordem de execução (o "próximo" não pode voltar para trás). */
        private fun isBefore(entries: List<SessionEntry>, a: SetRef, b: SetRef): Boolean {
            val ord = SessionFlow.order(entries)
            return ord.indexOf(a) < ord.indexOf(b)
        }
    }
}
