package br.com.rumoaos5km.live

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.graphics.BitmapFactory
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import br.com.rumoaos5km.domain.SessionFlow
import br.com.rumoaos5km.notify.RestAlarm

/**
 * Aviso ao vivo do treino: nasce quando o treino começa e some quando termina.
 *
 * No Android 16 ele pede para ser "promovido" (Live Update): aparece como um chip com o tempo no topo da
 * tela, na tela bloqueada e, no Samsung com One UI 8+, na Now Bar. Versões antigas mostram o mesmo aviso
 * fixo na cortina. Notificação não anima: vai uma foto parada do boneco; os tempos andam sozinhos.
 */
object LiveNotification {
    const val CHANNEL = "treino_ao_vivo"
    const val ID = 4110

    /** `Notification.FLAG_PROMOTED_ONGOING` (API 36). */
    private const val FLAG_PROMOTED_ONGOING = 0x00040000

    fun ensureChannel(context: Context) {
        runCatching {
            val nm = context.getSystemService(NotificationManager::class.java) ?: return
            val ch = NotificationChannel(CHANNEL, "Treino ao vivo", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Tempo da série, descanso, exercício atual e próximo enquanto o treino está em andamento."
                setShowBadge(false)
                enableVibration(false)
                setSound(null, null)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            nm.createNotificationChannel(ch)
        }
    }

    /** Mostra (ou atualiza) o aviso; com [snap] null, tira. */
    fun show(context: Context, snap: LiveSnapshot?, frames: MannequinFrames.Frames?) {
        if (snap == null) { cancel(context); return }
        if (!RestAlarm.canNotify(context)) return
        ensureChannel(context)
        val cur = snap.current
        val rest = snap.phase == LiveSnapshot.Phase.DESCANSO
        val now = java.time.Instant.now()

        val title = when {
            cur == null -> "Todas as séries feitas"
            rest -> "Descanso · próximo: ${cur.name}"
            else -> cur.name
        }
        val detail = cur?.let { listOf(it.setLabel, it.values).filter { s -> s.isNotEmpty() }.joinToString(" · ") }.orEmpty()
        val after = if (rest) snap.next?.name?.takeIf { it != cur?.name } else snap.next?.name
        val text = listOfNotNull(
            detail.takeIf { it.isNotEmpty() },
            if (snap.pausedLeftMs != null) "pausado, faltam ${SessionFlow.clock((snap.pausedLeftMs + 999) / 1000)}" else null,
            after?.let { (if (rest) "depois: " else "próximo: ") + it },
        ).joinToString(" · ")

        val b = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle(title)
            .setContentText(text)
            .setSubText(when (snap.phase) {
                LiveSnapshot.Phase.DESCANSO -> "Descanso"
                LiveSnapshot.Phase.SERIE_TEMPO -> "Série por tempo"
                LiveSnapshot.Phase.EXERCICIO -> "Exercício"
            })
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(if (rest) NotificationCompat.CATEGORY_STOPWATCH else NotificationCompat.CATEGORY_WORKOUT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setProgress(snap.totalSets.coerceAtLeast(1), snap.doneSets, false)

        // Relógio: no descanso e na série por tempo conta para baixo; na série, há quanto tempo começou.
        val end = snap.phaseEnd
        when {
            snap.pausedLeftMs != null -> b.setShowWhen(false)
            end != null && end.isAfter(now) -> b.setWhen(end.toEpochMilli()).setShowWhen(true).setUsesChronometer(true).setChronometerCountDown(true)
            end != null -> b.setShowWhen(false)
            else -> b.setWhen(snap.phaseStart.toEpochMilli()).setShowWhen(true).setUsesChronometer(true)
        }

        frames?.poster?.takeIf { it.exists() }?.let { f ->
            runCatching { BitmapFactory.decodeFile(f.absolutePath) }.getOrNull()?.let { b.setLargeIcon(it) }
        }
        RestAlarm.openAppIntent(context)?.let { b.setContentIntent(it) }
        if (rest) {
            b.addAction(0, "+30 s", LiveWidgets.actionIntent(context, LiveWidgets.ACTION_ADD30, 4212))
            b.addAction(0, "Pular descanso", LiveWidgets.actionIntent(context, LiveWidgets.ACTION_SKIP, 4213))
        } else if (cur != null) {
            b.addAction(0, "Série feita", LiveWidgets.actionIntent(context, LiveWidgets.ACTION_DONE, 4211))
        }

        val n = b.build()
        // Android 16: pede o destaque de "Live Update" (chip no topo, tela bloqueada, Now Bar).
        if (Build.VERSION.SDK_INT >= 36) {
            n.flags = n.flags or FLAG_PROMOTED_ONGOING
            n.extras.putBoolean("android.requestPromotedOngoing", true)
        }
        try {
            NotificationManagerCompat.from(context).notify(ID, n)
        } catch (_: SecurityException) {
            // Sem permissão de notificação: os widgets seguem funcionando.
        }
    }

    fun cancel(context: Context) {
        runCatching { NotificationManagerCompat.from(context).cancel(ID) }
    }
}
