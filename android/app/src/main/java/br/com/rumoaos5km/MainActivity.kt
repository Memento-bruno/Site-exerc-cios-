package br.com.rumoaos5km

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import br.com.rumoaos5km.data.store.AppRepository
import br.com.rumoaos5km.live.LiveState
import br.com.rumoaos5km.notify.RestAlarm
import br.com.rumoaos5km.ui.FullsterkurApp
import br.com.rumoaos5km.ui.splash.SplashScreen
import br.com.rumoaos5km.ui.theme.FullsterkurTheme

class MainActivity : ComponentActivity() {

    /** Conta os pedidos de "abrir o treino" vindos da notificação do descanso (cada um navega uma vez). */
    private val openSessionRequests = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        AppRepository.init(applicationContext)
        br.com.rumoaos5km.data.store.RunPlanStore.init(applicationContext)
        // Widgets e aviso ao vivo acompanham o treino em andamento.
        LiveState.start(applicationContext)
        // Ao recriar a Activity (ex.: girar a tela), o intent antigo não navega de novo.
        val fromNotification = savedInstanceState == null && consumeOpenSession(intent)
        if (fromNotification) openSessionRequests.intValue += 1
        // Com treino em andamento (ou vindo da notificação), a pessoa está no meio da série: sem splash.
        val startWithSplash = !fromNotification && AppRepository.active.value == null
        setContent {
            FullsterkurTheme {
                // A tela de início aparece ao abrir o app e some com um toque (igual ao site).
                var showSplash by rememberSaveable { mutableStateOf(startWithSplash) }
                val requests = openSessionRequests.intValue
                LaunchedEffect(requests) { if (requests > 0) showSplash = false }
                Box {
                    FullsterkurApp(openSessionRequest = requests)
                    AnimatedVisibility(visible = showSplash, exit = fadeOut(tween(350))) {
                        SplashScreen(onEnter = { showSplash = false })
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (consumeOpenSession(intent)) openSessionRequests.intValue += 1
    }

    /** true se o intent pede para abrir o treino; tira o extra para não repetir. */
    private fun consumeOpenSession(intent: Intent?): Boolean {
        if (intent?.getStringExtra(RestAlarm.EXTRA_OPEN) != RestAlarm.OPEN_SESSION) return false
        intent.removeExtra(RestAlarm.EXTRA_OPEN)
        return true
    }
}
