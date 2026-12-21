package br.com.rumoaos5km

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import br.com.rumoaos5km.data.store.AppRepository
import br.com.rumoaos5km.ui.RumoApp
import br.com.rumoaos5km.ui.splash.SplashScreen
import br.com.rumoaos5km.ui.theme.RumoTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        AppRepository.init(applicationContext)
        setContent {
            RumoTheme {
                // A tela de início aparece ao abrir o app e some com um toque (igual ao site).
                var showSplash by rememberSaveable { mutableStateOf(true) }
                Box {
                    RumoApp()
                    AnimatedVisibility(visible = showSplash, exit = fadeOut(tween(350))) {
                        SplashScreen(onEnter = { showSplash = false })
                    }
                }
            }
        }
    }
}
