package br.com.rumoaos5km

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.ComposeViewport
import br.com.rumoaos5km.data.AppStartup
import br.com.rumoaos5km.data.store.AppRepository
import br.com.rumoaos5km.platform.Platform
import br.com.rumoaos5km.platform.WebHooks
import br.com.rumoaos5km.platform.WebToast
import br.com.rumoaos5km.platform.webUnlockAudio
import br.com.rumoaos5km.platform.webPersistStorage
import br.com.rumoaos5km.ui.FullsterkurApp
import br.com.rumoaos5km.ui.splash.SplashScreen
import br.com.rumoaos5km.ui.theme.FullsterkurTheme
import br.com.rumoaos5km.ui.theme.WebFonts
import kotlinx.browser.document
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import br.com.rumoaos5km.platform.webMarkReady
import br.com.rumoaos5km.platform.webReportFailure

private val FONT_FILES = listOf(
    "inter_tight_light", "inter_tight_regular", "inter_tight_medium",
    "inter_tight_semibold", "inter_tight_bold", "inter_tight_extrabold",
)

/** Versão web do Fullsterkur (a do iPhone): o mesmo app do Android, desenhado no navegador. */
fun main() {
    Platform.hooks = WebHooks
    webUnlockAudio()
    webPersistStorage()
    MainScope().launch {
        try {
            start()
        } catch (e: Throwable) {
            webReportFailure("abertura: " + (e.message ?: e.toString()))
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
private suspend fun start() = coroutineScope {
    run {
        val fonts = FONT_FILES.map { name ->
            async { name to runCatching { AppStartup.readResource("font/$name.ttf", attempts = 3) }.getOrNull() }
        }
        val exercises = async { AppStartup.loadBundledExercises() }
        WebFonts.files = fonts.awaitAll().mapNotNull { (n, b) -> b?.let { n to it } }.toMap()
        AppStartup.init(exercises.await())
        val host = document.getElementById("app") ?: document.body!!
        ComposeViewport(host) { WebApp() }
    }
}

@Composable
private fun WebApp() {
    FullsterkurTheme {
        // Com treino em andamento a pessoa está no meio da série: sem tela de início.
        var showSplash by remember { mutableStateOf(AppRepository.active.value == null) }
        val snackbar = remember { SnackbarHostState() }
        val scope = rememberCoroutineScope()
        DisposableEffect(Unit) {
            WebToast.listener = { text -> scope.launch { snackbar.currentSnackbarData?.dismiss(); snackbar.showSnackbar(text) } }
            onDispose { WebToast.listener = null }
        }
        // A tela "Abrindo…" só sai depois que o app desenhou de verdade.
        LaunchedEffect(Unit) {
            withFrameNanos { }
            withFrameNanos { }
            webMarkReady()
        }
        Box(Modifier.fillMaxSize()) {
            FullsterkurApp()
            SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = 96.dp)) { Snackbar(it) }
            AnimatedVisibility(visible = showSplash, exit = fadeOut(tween(350))) {
                SplashScreen(onEnter = { showSplash = false })
            }
        }
    }
}
