package br.com.rumoaos5km.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import br.com.rumoaos5km.live.LiveState
import br.com.rumoaos5km.live.LiveWidgets
import kotlinx.coroutines.launch

/**
 * Disparado pelo alarme no fim do descanso (ou do cronômetro de uma série por tempo): tira a contagem,
 * avisa "Descanso acabou" e toca/vibra conforme o Perfil.
 * Precisa estar no manifesto: `<receiver android:name=".notify.RestAlarmReceiver" android:exported="false" />`.
 * É `open` só para o nome alternativo `ui.session.RestAlarmReceiver` funcionar também.
 *
 * As preferências de som e vibração chegam no próprio intent do alarme (gravadas ao agendar), então o
 * receiver não carrega o catálogo nem o histórico na thread principal.
 */
open class RestAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val ctx = context.applicationContext
        RestAlarm.clearCountdown(ctx)
        val soundOn = intent?.getBooleanExtra(RestAlarm.EXTRA_SOUND, true) ?: true
        val vibrateOn = intent?.getBooleanExtra(RestAlarm.EXTRA_VIBRATE, true) ?: true
        val title = intent?.getStringExtra(RestAlarm.EXTRA_TITLE) ?: "Descanso acabou"
        val text = intent?.getStringExtra(RestAlarm.EXTRA_TEXT) ?: "Hora da próxima série"

        var notified = false
        if (RestAlarm.canNotify(ctx)) {
            RestAlarm.ensureChannels(ctx)
            // O canal escolhido já define som e vibração (Android 8+); os ajustes abaixo valem como reforço.
            val builder = NotificationCompat.Builder(ctx, RestAlarm.endChannel(soundOn, vibrateOn))
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle(title)
                .setContentText(text)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setAutoCancel(true)
                .setTimeoutAfter(2 * 60 * 1000L)
            if (vibrateOn) builder.setVibrate(RestAlarm.VIBRATION)
            if (!soundOn && !vibrateOn) builder.setSilent(true)
            RestAlarm.openAppIntent(ctx)?.let { builder.setContentIntent(it) }
            notified = try {
                NotificationManagerCompat.from(ctx).notify(RestAlarm.NOTIFICATION_END, builder.build())
                true
            } catch (_: SecurityException) {
                false
            }
        }
        // Sem notificação (permissão negada): o próprio receiver toca e vibra.
        if (!notified) {
            if (vibrateOn) RestAlarm.vibrate(ctx)
            if (soundOn) RestAlarm.playSound(ctx)
        }
        // Widgets e aviso ao vivo: o descanso acabou, a próxima série começa agora.
        val pending = goAsync()
        LiveWidgets.io.launch {
            try {
                LiveState.start(ctx)
                LiveState.markExerciseStart()
                LiveState.refreshNow(ctx)
            } finally {
                pending.finish()
            }
        }
    }
}
