package br.com.rumoaos5km.notify

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import java.time.Instant

/**
 * Descanso em segundo plano, sem foreground service (decisão da v1):
 * - uma notificação comum com contagem regressiva animada pelo próprio sistema
 *   (`setUsesChronometer` + `setChronometerCountDown`), visível na tela bloqueada;
 * - um alarme (`AlarmManager`) que dispara o [RestAlarmReceiver] no fim, que vibra e avisa "Descanso acabou".
 *
 * Tudo aqui tolera a permissão de notificação negada e a falta de alarme exato: nada lança exceção.
 */
object RestAlarm {
    /** Canal silencioso da contagem regressiva. */
    const val CHANNEL_COUNTDOWN = "descanso_contagem"
    /** Canal de alta prioridade do fim do descanso (vibra). */
    const val CHANNEL_END = "descanso_fim"
    const val NOTIFICATION_COUNTDOWN = 4101
    const val NOTIFICATION_END = 4102
    private const val REQUEST_ALARM = 4103
    private const val REQUEST_OPEN = 4104

    const val EXTRA_TITLE = "br.com.rumoaos5km.extra.TITULO"
    const val EXTRA_TEXT = "br.com.rumoaos5km.extra.TEXTO"

    /** Padrão de vibração do fim do descanso: três pulsos fortes. */
    val VIBRATION: LongArray = longArrayOf(0, 450, 180, 450, 180, 650)

    /** Cria os canais (idempotente). */
    fun ensureChannels(context: Context) {
        runCatching {
            val nm = context.getSystemService(NotificationManager::class.java) ?: return
            val countdown = NotificationChannel(CHANNEL_COUNTDOWN, "Contagem do descanso", NotificationManager.IMPORTANCE_LOW).apply {
                description = "Mostra o tempo de descanso restante durante o treino."
                setShowBadge(false)
                enableVibration(false)
                setSound(null, null)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            }
            val end = NotificationChannel(CHANNEL_END, "Fim do descanso", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Avisa com vibração quando o descanso acaba."
                setShowBadge(false)
                enableVibration(true)
                vibrationPattern = VIBRATION
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            }
            nm.createNotificationChannel(countdown)
            nm.createNotificationChannel(end)
        }
    }

    /** true se o app pode mostrar notificações (permissão concedida e notificações ligadas). */
    fun canNotify(context: Context): Boolean =
        runCatching { NotificationManagerCompat.from(context).areNotificationsEnabled() }.getOrDefault(false)

    /**
     * Começa (ou reagenda) o descanso em segundo plano: mostra a contagem e agenda o alarme do fim.
     * [title] ex.: "Descanso · Supino reto"; [next] ex.: "Próxima: Série 3 · 62,5 kg × 10".
     */
    fun schedule(context: Context, endsAt: Instant, title: String, next: String?) {
        val ctx = context.applicationContext
        val millis = endsAt.toEpochMilli()
        if (millis <= System.currentTimeMillis()) { cancel(ctx); return }
        ensureChannels(ctx)
        showCountdown(ctx, millis, title, next)
        scheduleAlarm(ctx, millis, next)
    }

    /** Cancela o alarme e tira as notificações do descanso (pular, terminar ou descartar o treino). */
    fun cancel(context: Context) {
        val ctx = context.applicationContext
        runCatching {
            val am = ctx.getSystemService(AlarmManager::class.java)
            val pi = alarmIntent(ctx, null, PendingIntent.FLAG_NO_CREATE)
            if (am != null && pi != null) { am.cancel(pi); pi.cancel() }
        }
        clearCountdown(ctx)
    }

    /** Remove só a notificação da contagem. */
    fun clearCountdown(context: Context) {
        runCatching { NotificationManagerCompat.from(context).cancel(NOTIFICATION_COUNTDOWN) }
    }

    /** Remove o aviso "Descanso acabou" (ex.: a pessoa já voltou para o app). */
    fun clearEnd(context: Context) {
        runCatching { NotificationManagerCompat.from(context).cancel(NOTIFICATION_END) }
    }

    /** Vibra com o padrão do fim do descanso (funciona sem permissão de notificação). */
    fun vibrate(context: Context) {
        runCatching {
            val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                context.getSystemService(Vibrator::class.java)
            }
            if (vibrator != null && vibrator.hasVibrator()) {
                vibrator.vibrate(VibrationEffect.createWaveform(VIBRATION, -1))
            }
        }
    }

    /** Intent que abre o app (a sessão aparece pela barra "Treino em andamento"). */
    fun openAppIntent(context: Context): PendingIntent? = runCatching {
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            ?: return@runCatching null
        PendingIntent.getActivity(
            context, REQUEST_OPEN, launch,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }.getOrNull()

    private fun showCountdown(ctx: Context, endsAtMillis: Long, title: String, next: String?) {
        if (!canNotify(ctx)) return
        val remaining = (endsAtMillis - System.currentTimeMillis()).coerceAtLeast(1_000L)
        val builder = NotificationCompat.Builder(ctx, CHANNEL_COUNTDOWN)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText(next ?: "Toque para voltar ao treino")
            .setWhen(endsAtMillis)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            // Some sozinha no fim (o aviso "Descanso acabou" entra no lugar).
            .setTimeoutAfter(remaining + 500L)
        openAppIntent(ctx)?.let { builder.setContentIntent(it) }
        try {
            NotificationManagerCompat.from(ctx).notify(NOTIFICATION_COUNTDOWN, builder.build())
        } catch (_: SecurityException) {
            // Permissão negada no meio do caminho: o descanso segue só na tela.
        }
    }

    private fun scheduleAlarm(ctx: Context, endsAtMillis: Long, next: String?) {
        val am = runCatching { ctx.getSystemService(AlarmManager::class.java) }.getOrNull() ?: return
        val pi = alarmIntent(ctx, next, PendingIntent.FLAG_UPDATE_CURRENT) ?: return
        val exact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching { am.canScheduleExactAlarms() }.getOrDefault(false)
        } else {
            true
        }
        try {
            if (exact) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endsAtMillis, pi)
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endsAtMillis, pi)
        } catch (_: SecurityException) {
            runCatching { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endsAtMillis, pi) }
        } catch (_: RuntimeException) {
            // Nunca derruba o treino por causa do alarme.
        }
    }

    /**
     * PendingIntent do alarme. Usa o receiver declarado no manifesto: `notify.RestAlarmReceiver`
     * (preferido) ou, se o manifesto declarar o nome antigo, `ui.session.RestAlarmReceiver`.
     */
    private fun alarmIntent(ctx: Context, next: String?, flag: Int): PendingIntent? = runCatching {
        val intent = Intent().setComponent(receiverComponent(ctx))
            .setPackage(ctx.packageName)
            .putExtra(EXTRA_TITLE, "Descanso acabou")
            .putExtra(EXTRA_TEXT, next ?: "Hora da próxima série")
        PendingIntent.getBroadcast(ctx, REQUEST_ALARM, intent, PendingIntent.FLAG_IMMUTABLE or flag)
    }.getOrNull()

    private fun receiverComponent(ctx: Context): ComponentName {
        val preferred = ComponentName(ctx, RestAlarmReceiver::class.java)
        val legacy = ComponentName(ctx.packageName, "br.com.rumoaos5km.ui.session.RestAlarmReceiver")
        fun declared(c: ComponentName): Boolean = try {
            ctx.packageManager.getReceiverInfo(c, 0); true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        } catch (_: RuntimeException) {
            false
        }
        return if (declared(preferred) || !declared(legacy)) preferred else legacy
    }
}
