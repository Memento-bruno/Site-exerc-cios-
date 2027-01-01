package br.com.rumoaos5km.live

import android.content.Context
import br.com.rumoaos5km.data.store.AppRepository
import br.com.rumoaos5km.domain.SessionFlow
import br.com.rumoaos5km.domain.SetRef
import br.com.rumoaos5km.notify.RestAlarm
import br.com.rumoaos5km.ui.session.SetTimerStore
import br.com.rumoaos5km.ui.session.describeRef
import br.com.rumoaos5km.ui.session.exerciseName

/**
 * Ações do treino ao vivo que valem igual na tela do treino, nos widgets e no aviso ao vivo:
 * concluir uma série (e começar o descanso), somar tempo ao descanso e pular o descanso.
 */
object LiveActions {

    /**
     * Marca ou desmarca a série [ref]. Ao marcar, começa o descanso que as regras pedem
     * ([SessionFlow.restAfter]) e agenda o aviso do fim. Devolve true se a série mudou.
     */
    fun complete(context: Context, ref: SetRef, done: Boolean): Boolean {
        val cur = AppRepository.active.value ?: return false
        if (ref.entry !in cur.entries.indices) return false
        val updated = SessionFlow.setDone(cur.entries, ref, done)
        AppRepository.updateActive { it.copy(entries = updated) }
        if (!done) return true
        // Com o cronômetro de outra série correndo, não começa descanso (o alarme é o do cronômetro).
        if (SetTimerStore.timer.value != null) return true
        // Uma série nova encerra o descanso anterior; o novo só começa no fim da rodada do bi-set.
        val secs = SessionFlow.restAfter(updated, ref)
        if (secs > 0) {
            AppRepository.startRest(secs, updated[ref.entry].id)
            val ends = AppRepository.rest.value.endsAt
            val nextText = describeRef(updated, SessionFlow.nextPending(updated, ref))?.let { "Próxima: $it" }
            if (ends != null) RestAlarm.schedule(context, ends, "Descanso · ${exerciseName(updated[ref.entry].exerciseId)}", nextText)
        } else {
            if (AppRepository.rest.value.endsAt != null) {
                AppRepository.skipRest()
                RestAlarm.cancel(context)
            }
            LiveState.markExerciseStart()
        }
        return true
    }

    /** Conclui a próxima série pendente (botão "Série feita" do widget e do aviso). */
    fun completeCurrent(context: Context): Boolean {
        val timer = SetTimerStore.timer.value
        val cur = AppRepository.active.value ?: return false
        if (timer != null) {
            // Série por tempo correndo: grava o tempo feito até agora e conclui.
            val i = cur.entries.indexOfFirst { it.id == timer.entryId }
            SetTimerStore.clear()
            RestAlarm.cancel(context)
            if (i < 0 || timer.setIndex !in cur.entries[i].sets.indices) return false
            val ref = SetRef(i, timer.setIndex)
            val secs = timer.elapsedSec().coerceAtLeast(1)
            AppRepository.updateActive { s -> s.copy(entries = SessionFlow.updateSet(s.entries, ref) { it.copy(seconds = secs) }) }
            return complete(context, ref, true)
        }
        val ref = SessionFlow.nextPending(cur.entries, LiveSnapshot.lastDoneRef(cur.entries)) ?: return false
        return complete(context, ref, true)
    }

    /** Soma (ou tira) segundos do descanso e reagenda o aviso. */
    fun adjustRest(context: Context, delta: Int) {
        AppRepository.addRest(delta)
        val ends = AppRepository.rest.value.endsAt
        if (ends == null) {
            RestAlarm.cancel(context)
            LiveState.markExerciseStart()
        } else {
            val cur = AppRepository.active.value?.entries.orEmpty()
            val nextText = describeRef(cur, SessionFlow.nextPending(cur, LiveSnapshot.lastDoneRef(cur)))?.let { "Próxima: $it" }
            val entryName = AppRepository.rest.value.entryId?.let { id -> cur.firstOrNull { it.id == id } }?.let { exerciseName(it.exerciseId) }
            RestAlarm.schedule(context, ends, entryName?.let { "Descanso · $it" } ?: "Descanso", nextText)
        }
    }

    /** Pula o descanso: a próxima série começa agora. */
    fun skipRest(context: Context) {
        AppRepository.skipRest()
        RestAlarm.cancel(context)
        LiveState.markExerciseStart()
    }
}
