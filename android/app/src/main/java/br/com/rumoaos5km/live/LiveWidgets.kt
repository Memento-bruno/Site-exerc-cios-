package br.com.rumoaos5km.live

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import br.com.rumoaos5km.R
import br.com.rumoaos5km.data.store.AppRepository
import br.com.rumoaos5km.domain.SessionFlow
import br.com.rumoaos5km.notify.RestAlarm
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import br.com.rumoaos5km.kmp.Instant

/** Widget pequeno (2×2). */
class LiveWidgetSmall : LiveWidgetProvider()
/** Widget médio (4×2). */
class LiveWidgetMedium : LiveWidgetProvider()
/** Widget grande (4×4). */
class LiveWidgetLarge : LiveWidgetProvider()

/** Base dos três widgets: ao ser colocado (ou o sistema pedir), desenha o estado atual. */
abstract class LiveWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val pending = goAsync()
        val app = context.applicationContext
        LiveWidgets.io.launch {
            try {
                LiveState.start(app)
                LiveState.refreshNow(app)
            } finally {
                pending.finish()
            }
        }
    }
}

/** Botões do widget e do aviso ao vivo: série feita, +30 s e pular descanso. */
class LiveActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val pending = goAsync()
        val app = context.applicationContext
        LiveWidgets.io.launch {
            try {
                br.com.rumoaos5km.AndroidApp.ensure(app)
                LiveState.start(app)
                when (action) {
                    LiveWidgets.ACTION_DONE -> LiveActions.completeCurrent()
                    LiveWidgets.ACTION_ADD30 -> LiveActions.adjustRest(30)
                    LiveWidgets.ACTION_SKIP -> LiveActions.skipRest()
                }
                RestAlarm.clearEnd(app)
                LiveState.refreshNow(app)
            } finally {
                pending.finish()
            }
        }
    }
}

object LiveWidgets {
    const val ACTION_DONE = "br.com.fullsterkur.widget.SERIE_FEITA"
    const val ACTION_ADD30 = "br.com.fullsterkur.widget.MAIS_30"
    const val ACTION_SKIP = "br.com.fullsterkur.widget.PULAR"

    /** Escopo dos receivers (na thread principal: o repositório e os StateFlow são usados de lá). */
    internal val io = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private enum class Size(val layout: Int, val provider: Class<*>) {
        SMALL(R.layout.widget_small, LiveWidgetSmall::class.java),
        MEDIUM(R.layout.widget_medium, LiveWidgetMedium::class.java),
        LARGE(R.layout.widget_large, LiveWidgetLarge::class.java),
    }

    /** Redesenha todos os widgets colocados na tela. */
    fun updateAll(context: Context, snap: LiveSnapshot?, frames: MannequinFrames.Frames?) {
        val manager = AppWidgetManager.getInstance(context) ?: return
        for (size in Size.entries) {
            val ids = runCatching { manager.getAppWidgetIds(ComponentName(context, size.provider)) }.getOrNull() ?: continue
            if (ids.isEmpty()) continue
            val views = build(context, size, snap, frames)
            runCatching { manager.updateAppWidget(ids, views) }
        }
    }

    fun actionIntent(context: Context, action: String, code: Int): PendingIntent =
        PendingIntent.getBroadcast(
            context, code,
            Intent(context, LiveActionReceiver::class.java).setAction(action),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    /** Base de um Chronometer (relógio de `elapsedRealtime`) para o instante [at]. */
    fun chronoBase(at: Instant, now: Instant = Instant.now()): Long =
        SystemClock.elapsedRealtime() + (at.toEpochMilli() - now.toEpochMilli())

    private fun build(context: Context, size: Size, snap: LiveSnapshot?, frames: MannequinFrames.Frames?): RemoteViews {
        val v = RemoteViews(context.packageName, size.layout)
        // Sem treino: tudo escondido; o widget fica transparente e não responde ao toque.
        if (snap == null) {
            v.setViewVisibility(R.id.content, View.GONE)
            return v
        }
        v.setViewVisibility(R.id.content, View.VISIBLE)
        RestAlarm.openAppIntent(context)?.let { v.setOnClickPendingIntent(R.id.content, it) }

        val now = Instant.now()
        val cur = snap.current
        val rest = snap.phase == LiveSnapshot.Phase.DESCANSO
        val tagColor = context.getColor(if (rest) R.color.w_poppy else R.color.w_powder)

        // ---- Animação (no descanso, a do exercício que vem)
        v.removeAllViews(R.id.flipper)
        frames?.uris?.forEach { uri ->
            val f = RemoteViews(context.packageName, R.layout.widget_frame)
            f.setImageViewUri(R.id.frame, uri)
            v.addView(R.id.flipper, f)
        }
        frames?.let { v.setInt(R.id.flipper, "setFlipInterval", it.intervalMs) }
        cur?.let { v.setContentDescription(R.id.flipper, "Movimento: ${it.name}") }

        // ---- Relógio principal
        bindClock(v, snap, now)

        // ---- Etiqueta da fase
        val setShort = cur?.setLabel?.replace("Série ", "")?.replace(" de ", "/")
        val tag = when (size) {
            Size.SMALL -> when {
                rest -> "● Descanso"
                cur?.setLabel == "Aquecimento" -> "● Aquecimento"
                setShort != null -> "● Série $setShort"
                else -> "● Exercício"
            }
            Size.MEDIUM -> if (rest) "● Descanso" else if (snap.phase == LiveSnapshot.Phase.SERIE_TEMPO) "● Série por tempo" else "● Exercício"
            Size.LARGE -> when {
                rest -> "● Descanso · prepare-se"
                cur != null -> "● ${if (snap.phase == LiveSnapshot.Phase.SERIE_TEMPO) "Por tempo" else "Exercício"} · ${cur.setLabel.lowercase()}"
                else -> "● Exercício"
            }
        }
        v.setTextViewText(R.id.tag, tag)
        v.setTextColor(R.id.tag, tagColor)

        // ---- Textos
        val title = when {
            cur == null -> "Todas as séries feitas"
            size == Size.SMALL && rest -> "Próximo: ${cur.name}"
            size == Size.LARGE && rest -> "${cur.name} · ${cur.setLabel.lowercase()}"
            else -> cur.name
        }
        v.setTextViewText(R.id.title, title)

        if (size != Size.SMALL) {
            v.setChronometer(R.id.total, chronoBase(snap.sessionStart, now), if (size == Size.MEDIUM) "Treino %s" else "⏱ %s", true)
            val sub = cur?.let { listOf(it.setLabel, it.values).filter { s -> s.isNotEmpty() }.joinToString(" · ") }.orEmpty()
            v.setTextViewText(R.id.subtitle, if (size == Size.LARGE && !rest) cur?.setLabel.orEmpty() else sub)
            if (size == Size.LARGE && rest) v.setTextViewText(R.id.subtitle, cur?.values.orEmpty())
            bindButtons(context, v, snap, size == Size.LARGE)
        }

        when (size) {
            Size.MEDIUM -> {
                v.setViewVisibility(R.id.anim_label, if (rest) View.VISIBLE else View.GONE)
                // No descanso o "atual" já é a série que vem; a linha de baixo mostra o que vem depois dela.
                v.setTextViewText(R.id.next, snap.next?.name?.let { (if (rest) "Depois: " else "Próximo: ") + it } ?: "Último exercício")
            }
            Size.LARGE -> {
                v.setViewVisibility(R.id.title_label, if (rest) View.VISIBLE else View.GONE)
                // Carga e repetições à direita do relógio (só na série; no descanso, "de 1:30").
                val values = cur?.values.orEmpty()
                val (load, loadSub) = splitLoad(values)
                if (rest) {
                    v.setTextViewText(R.id.load, "")
                    v.setTextViewText(R.id.load_sub, if (snap.phaseTotalSec > 0) "de ${SessionFlow.clock(snap.phaseTotalSec.toLong())}" else "")
                } else {
                    v.setTextViewText(R.id.load, load)
                    v.setTextViewText(R.id.load_sub, loadSub)
                }
                v.setTextViewText(R.id.progress_text, "${snap.doneSets} de ${snap.totalSets} séries")
                v.setTextViewText(R.id.progress_pct, "${snap.progressPercent}%")
                v.setProgressBar(R.id.progress, 100, snap.progressPercent, false)
                val next = if (rest) null else snap.next
                if (next != null) {
                    v.setViewVisibility(R.id.next, View.VISIBLE)
                    v.setTextViewText(R.id.next, "PRÓXIMO  ${next.name}" + (next.values.takeIf { it.isNotEmpty() }?.let { " · $it" } ?: ""))
                } else {
                    v.setViewVisibility(R.id.next, View.GONE)
                }
                val queue = if (rest) listOfNotNull(snap.next?.name?.takeIf { it != cur?.name }) + snap.queue else snap.queue
                if (queue.isEmpty()) v.setViewVisibility(R.id.queue, View.GONE)
                else {
                    v.setViewVisibility(R.id.queue, View.VISIBLE)
                    v.setTextViewText(R.id.queue, "Depois: " + queue.take(4).joinToString(" · "))
                }
            }
            Size.SMALL -> Unit
        }
        return v
    }

    /** "60 kg × 10" → ("60 kg", "× 10 reps"); outros formatos ficam inteiros à esquerda. */
    private fun splitLoad(values: String): Pair<String, String> {
        val i = values.indexOf(" × ")
        if (i < 0) return values to ""
        return values.substring(0, i) to "× ${values.substring(i + 3)} reps"
    }

    private fun bindClock(v: RemoteViews, snap: LiveSnapshot, now: Instant) {
        val end = snap.phaseEnd
        val paused = snap.pausedLeftMs
        when {
            paused != null -> staticClock(v, "${SessionFlow.clock((paused + 999) / 1000)} ❚❚")
            end != null && !end.isAfter(now) -> staticClock(v, "0:00")
            end != null -> {
                v.setViewVisibility(R.id.clock, View.VISIBLE)
                v.setViewVisibility(R.id.clock_static, View.GONE)
                v.setChronometer(R.id.clock, chronoBase(end, now), null, true)
                v.setChronometerCountDown(R.id.clock, true)
            }
            else -> {
                v.setViewVisibility(R.id.clock, View.VISIBLE)
                v.setViewVisibility(R.id.clock_static, View.GONE)
                v.setChronometerCountDown(R.id.clock, false)
                v.setChronometer(R.id.clock, chronoBase(snap.phaseStart, now), null, true)
            }
        }
    }

    private fun staticClock(v: RemoteViews, text: String) {
        v.setChronometer(R.id.clock, SystemClock.elapsedRealtime(), null, false)
        v.setViewVisibility(R.id.clock, View.GONE)
        v.setViewVisibility(R.id.clock_static, View.VISIBLE)
        v.setTextViewText(R.id.clock_static, text)
    }

    private fun bindButtons(context: Context, v: RemoteViews, snap: LiveSnapshot, withOpen: Boolean) {
        val rest = snap.phase == LiveSnapshot.Phase.DESCANSO
        val canDone = !rest && snap.current != null
        v.setViewVisibility(R.id.btn_done, if (canDone) View.VISIBLE else View.GONE)
        v.setViewVisibility(R.id.btn_add, if (rest) View.VISIBLE else View.GONE)
        v.setViewVisibility(R.id.btn_gap, if (rest) View.VISIBLE else View.GONE)
        v.setViewVisibility(R.id.btn_skip, if (rest) View.VISIBLE else View.GONE)
        val open = withOpen && !rest || snap.current == null
        v.setViewVisibility(R.id.btn_open, if (open) View.VISIBLE else View.GONE)
        v.setViewVisibility(R.id.btn_gap_open, if (open && canDone) View.VISIBLE else View.GONE)
        v.setTextViewText(R.id.btn_skip, if (withOpen) "Pular descanso" else "Pular")
        v.setOnClickPendingIntent(R.id.btn_done, actionIntent(context, ACTION_DONE, 4201))
        v.setOnClickPendingIntent(R.id.btn_add, actionIntent(context, ACTION_ADD30, 4202))
        v.setOnClickPendingIntent(R.id.btn_skip, actionIntent(context, ACTION_SKIP, 4203))
        RestAlarm.openAppIntent(context)?.let { v.setOnClickPendingIntent(R.id.btn_open, it) }
    }
}
