package br.com.rumoaos5km.ui.splash

import android.webkit.WebView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.viewinterop.AndroidView
import br.com.rumoaos5km.ui.theme.Black

/**
 * Tela de início do Fullsterkur: o mesmo logo animado do site (atleta erguendo a pedra
 * de Atlas), desenhado pelo `assets/splash.html` gerado de `scripts/highlands-logo/`.
 * Um toque em qualquer lugar abre o app.
 */
@Composable
fun SplashScreen(onEnter: () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Black)
            .semantics { contentDescription = "Fullsterkur. Toque para abrir o app" },
    ) {
        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    setBackgroundColor(android.graphics.Color.parseColor("#0A0B0D"))
                    isVerticalScrollBarEnabled = false
                    isHorizontalScrollBarEnabled = false
                    settings.javaScriptEnabled = false
                    loadUrl("file:///android_asset/splash.html")
                }
            },
            modifier = Modifier.fillMaxSize().systemBarsPadding(),
        )
        // Camada transparente por cima: o toque vai para o app, não para a página.
        Box(
            Modifier
                .fillMaxSize()
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onEnter),
        )
    }
}
