package br.com.rumoaos5km.ui.session

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import br.com.rumoaos5km.kmp.Duration
import br.com.rumoaos5km.kmp.Instant

/**
 * Cronômetro de uma série por tempo (prancha, alongamento, isometria, cardio): conta para baixo o
 * tempo planejado da série. Como o descanso, o restante sempre sai de [endsAt] (nunca de um contador).
 */
data class SetTimer(
    /** `SessionEntry.id` do exercício (o índice pode mudar se a pessoa reordenar ou remover). */
    val entryId: String,
    val setIndex: Int,
    val totalSec: Int,
    /** Fim previsto enquanto corre; null = pausado. */
    val endsAt: Instant?,
    /** Restante (ms) no momento da pausa. */
    val pausedLeftMs: Long = 0L,
) {
    val running: Boolean get() = endsAt != null

    fun leftMs(now: Instant = Instant.now()): Long {
        val end = endsAt ?: return pausedLeftMs.coerceAtLeast(0L)
        return Duration.between(now, end).toMillis().coerceAtLeast(0L)
    }

    /** Segundos já feitos (tempo real da série), entre 0 e o planejado. */
    fun elapsedSec(now: Instant = Instant.now()): Int =
        ((totalSec * 1000L - leftMs(now)) / 1000L).toInt().coerceIn(0, totalSec)
}

/**
 * Cronômetro da série em memória do processo (sobrevive a minimizar o treino e a girar a tela,
 * como o descanso em `AppRepository.rest`). Só um por vez.
 */
object SetTimerStore {
    private val _timer = MutableStateFlow<SetTimer?>(null)
    val timer: StateFlow<SetTimer?> = _timer.asStateFlow()

    fun start(entryId: String, setIndex: Int, totalSec: Int) {
        val secs = totalSec.coerceAtLeast(1)
        _timer.value = SetTimer(entryId, setIndex, secs, Instant.now().plusSeconds(secs.toLong()))
    }

    fun pause() {
        val t = _timer.value ?: return
        if (t.endsAt == null) return
        _timer.value = t.copy(endsAt = null, pausedLeftMs = t.leftMs())
    }

    fun resume() {
        val t = _timer.value ?: return
        if (t.endsAt != null) return
        _timer.value = t.copy(endsAt = Instant.now().plusMillis(t.pausedLeftMs.coerceAtLeast(1_000L)))
    }

    fun clear() {
        _timer.value = null
    }
}
