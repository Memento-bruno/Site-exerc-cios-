package br.com.rumoaos5km.live

import android.content.Context
import br.com.rumoaos5km.data.catalog.ExerciseCatalog
import br.com.rumoaos5km.data.catalog.Tracking
import br.com.rumoaos5km.data.store.AppRepository
import br.com.rumoaos5km.data.store.RestState
import br.com.rumoaos5km.ui.session.SetTimer
import br.com.rumoaos5km.ui.session.SetTimerStore
import br.com.rumoaos5km.ui.session.describeSet
import br.com.rumoaos5km.ui.session.exerciseName
import br.com.rumoaos5km.ui.session.trackingOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import br.com.rumoaos5km.kmp.Instant

/**
 * Liga o treino em andamento aos widgets e ao aviso ao vivo: observa treino, descanso e cronômetro e,
 * a cada mudança, redesenha os widgets e posta (ou tira) o aviso.
 *
 * Sem treino iniciado, os widgets ficam vazios e transparentes e o aviso some.
 */
object LiveState {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val lock = Mutex()
    @Volatile private var started = false

    /** Quando a série atual começou, se o app sabe (fim do descanso, pular descanso). Só em memória. */
    @Volatile private var exerciseSince: Instant? = null

    fun markExerciseStart(at: Instant = Instant.now()) {
        exerciseSince = at
    }

    /** Começa a observar (idempotente). Chame com o app aberto e nos receivers dos widgets. */
    @OptIn(FlowPreview::class)
    fun start(context: Context) {
        if (started) return
        started = true
        val app = context.applicationContext
        br.com.rumoaos5km.AndroidApp.ensure(app)
        scope.launch {
            var lastRest: RestState? = null
            var lastTimer: SetTimer? = null
            var lastSessionId: String? = null
            combine(AppRepository.active, AppRepository.rest, SetTimerStore.timer) { a, r, t -> Triple(a, r, t) }
                .debounce(120)
                .collect { (active, rest, timer) ->
                    val now = Instant.now()
                    if (active?.id != lastSessionId) exerciseSince = null
                    // Fim do descanso (acabou, pulou ou a tela limpou): a série seguinte começa ali.
                    val prevEnd = lastRest?.endsAt
                    if (prevEnd != null && rest.endsAt == null) exerciseSince = minOf(prevEnd, now)
                    if (lastTimer != null && timer == null && rest.endsAt == null) exerciseSince = now
                    lastRest = rest; lastTimer = timer; lastSessionId = active?.id
                    refreshNow(app)
                }
        }
    }

    /** O que mostrar agora (null = sem treino em andamento). */
    fun snapshot(now: Instant = Instant.now()): LiveSnapshot? {
        val rest = AppRepository.rest.value
        val timer = SetTimerStore.timer.value
        return LiveSnapshot.of(
            session = AppRepository.active.value,
            restEndsAt = rest.endsAt,
            restTotalSec = rest.totalSec,
            timerEntryId = timer?.entryId,
            timerSet = timer?.setIndex ?: -1,
            timerEndsAt = timer?.endsAt,
            timerPausedLeftMs = timer?.pausedLeftMs ?: 0L,
            timerTotalSec = timer?.totalSec ?: 0,
            exerciseSince = exerciseSince,
            now = now,
            name = ::exerciseName,
            values = { e, i -> e.sets.getOrNull(i)?.let { describeSet(it, trackingOf(e.exerciseId)) } ?: "" },
            isTimed = { id -> ExerciseCatalog.byId(id)?.tracking == Tracking.TEMPO },
        )
    }

    /** Redesenha widgets e aviso já (de um receiver: chame dentro de `goAsync`). */
    suspend fun refreshNow(context: Context) {
        val app = context.applicationContext
        br.com.rumoaos5km.AndroidApp.ensure(app)
        lock.withLock {
            val snap = snapshot()
            val frames = withContext(Dispatchers.Default) {
                snap?.animationExerciseId?.let { MannequinFrames.forExercise(app, it) }
            }
            runCatching { LiveWidgets.updateAll(app, snap, frames) }
            runCatching { LiveNotification.show(app, snap, frames) }
        }
    }

    /** Versão sem esperar (da tela do app). */
    fun refresh(context: Context) {
        val app = context.applicationContext
        scope.launch { refreshNow(app) }
    }
}
