package br.com.rumoaos5km

import android.content.Context
import br.com.rumoaos5km.data.AppStartup
import br.com.rumoaos5km.kmp.Instant
import br.com.rumoaos5km.live.LiveState
import br.com.rumoaos5km.notify.RestAlarm
import br.com.rumoaos5km.platform.AndroidPlatform
import br.com.rumoaos5km.platform.Platform
import br.com.rumoaos5km.platform.PlatformHooks
import kotlinx.coroutines.runBlocking

/**
 * Abertura das partes comuns no Android: contexto, biblioteca de exercícios, dados salvos e as ações
 * do sistema (alarme do descanso, aviso ao vivo). Serve para a MainActivity e para os widgets/avisos,
 * que podem acordar o app sem a tela aberta.
 */
object AndroidApp {
    @Volatile private var ready = false

    @Synchronized
    fun ensure(context: Context) {
        AndroidPlatform.init(context)
        if (ready) return
        val app = context.applicationContext
        Platform.hooks = Hooks(app)
        // Leitura rápida dos JSON que vêm no APK (antes lida direto dos assets, também na abertura).
        val json = runBlocking { AppStartup.loadBundledExercises() }
        AppStartup.init(json)
        ready = true
    }

    private class Hooks(private val app: Context) : PlatformHooks {
        override fun restSchedule(endsAt: Instant, title: String, next: String?, endTitle: String, endText: String?) =
            RestAlarm.schedule(app, endsAt, title, next, endTitle, endText)
        override fun restCancel() = RestAlarm.cancel(app)
        override fun restClearEnd() = RestAlarm.clearEnd(app)
        override fun vibrate() = RestAlarm.vibrate(app)
        override fun playSound() = RestAlarm.playSound(app)
        override fun canNotify(): Boolean = RestAlarm.canNotify(app)
        override fun openNotificationSettings() = RestAlarm.openNotificationSettings(app)
        override fun markExerciseStart() = LiveState.markExerciseStart()
        override fun toast(text: String) {
            android.widget.Toast.makeText(AndroidPlatform.activityOrApp(), text, android.widget.Toast.LENGTH_LONG).show()
        }
    }
}
