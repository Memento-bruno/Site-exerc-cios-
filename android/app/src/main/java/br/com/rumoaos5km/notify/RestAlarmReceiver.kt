package br.com.rumoaos5km.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import br.com.rumoaos5km.data.store.AppRepository

/**
 * Disparado pelo alarme no fim do descanso: tira a contagem, vibra e avisa "Descanso acabou".
 * Precisa estar no manifesto: `<receiver android:name=".notify.RestAlarmReceiver" android:exported="false" />`.
 * É `open` só para o nome alternativo `ui.session.RestAlarmReceiver` funcionar também.
 */
open class RestAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val ctx = context.applicationContext
        RestAlarm.clearCountdown(ctx)
        // O processo pode ter sido morto: carrega o perfil (idempotente) para respeitar "vibrar no fim".
        val vibrateOn = runCatching { AppRepository.init(ctx); AppRepository.profile.value.restAlertVibrate }.getOrDefault(true)
        val title = intent?.getStringExtra(RestAlarm.EXTRA_TITLE) ?: "Descanso acabou"
        val text = intent?.getStringExtra(RestAlarm.EXTRA_TEXT) ?: "Hora da próxima série"

        var notified = false
        if (RestAlarm.canNotify(ctx)) {
            RestAlarm.ensureChannels(ctx)
            val builder = NotificationCompat.Builder(ctx, RestAlarm.CHANNEL_END)
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle(title)
                .setContentText(text)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setAutoCancel(true)
                .setTimeoutAfter(2 * 60 * 1000L)
            if (vibrateOn) builder.setVibrate(RestAlarm.VIBRATION) else builder.setSilent(true)
            RestAlarm.openAppIntent(ctx)?.let { builder.setContentIntent(it) }
            notified = try {
                NotificationManagerCompat.from(ctx).notify(RestAlarm.NOTIFICATION_END, builder.build())
                true
            } catch (_: SecurityException) {
                false
            }
        }
        // Sem notificação (permissão negada), ou para garantir a vibração mesmo com o canal silenciado.
        if (vibrateOn && !notified) RestAlarm.vibrate(ctx)
    }
}
