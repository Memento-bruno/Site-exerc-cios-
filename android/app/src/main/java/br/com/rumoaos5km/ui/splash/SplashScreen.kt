package br.com.rumoaos5km.ui.splash

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import br.com.rumoaos5km.ui.theme.Black
import br.com.rumoaos5km.ui.theme.TextPrimary
import br.com.rumoaos5km.ui.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.cos

private val Slam = CubicBezierEasing(0.2f, 1.4f, 0.4f, 1f)
private val EaseOut = CubicBezierEasing(0f, 0f, 0.58f, 1f)

private fun progress(ms: Float, delay: Float, dur: Float) = ((ms - delay) / dur).coerceIn(0f, 1f)

/**
 * Tela de início do Fullsterkur, igual à do site: o atleta tira a pedra de Atlas do chão
 * e trava no alto, o nome aparece e "Toque para começar" pulsa. Um toque abre o app.
 */
@Composable
fun SplashScreen(onEnter: () -> Unit) {
    var ms by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var start = -1L
        while (true) {
            withFrameMillis { now ->
                if (start < 0) start = now
                ms = (now - start).toFloat()
            }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Black)
            // Luz Powder Blue atrás da marca (a mesma luz das cenas do app).
            .background(
                androidx.compose.ui.graphics.Brush.radialGradient(
                    listOf(br.com.rumoaos5km.ui.theme.PowderBlue.copy(alpha = 0.16f), androidx.compose.ui.graphics.Color.Transparent),
                    radius = 900f,
                ),
            )
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onEnter)
            .semantics { contentDescription = "Fullsterkur. Toque para abrir o app" }
            .systemBarsPadding()
            .padding(horizontal = 24.dp, vertical = 32.dp)
            .graphicsLayer { alpha = progress(ms, 0f, 400f) },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        HighlandsLogo(
            ms = ms,
            modifier = Modifier.fillMaxWidth(0.64f).widthIn(max = 288.dp).aspectRatio(248f / 270f),
        )
        Spacer(Modifier.height(24.dp))

        val slam = Slam.transform(progress(ms, 2950f, 450f))
        Text(
            "FULLSTERKUR",
            color = TextPrimary,
            fontWeight = FontWeight.Black,
            fontSize = 26.sp,
            letterSpacing = (0.5f - 0.28f * slam).em,
            modifier = Modifier.graphicsLayer {
                alpha = progress(ms, 2950f, 450f)
                val sc = 1.5f - 0.5f * slam
                scaleX = sc
                scaleY = sc
            },
        )

        Spacer(Modifier.height(56.dp))
        val rise = EaseOut.transform(progress(ms, 3500f, 600f))
        // Pulso suave a partir de 4,2 s (opacidade 1 → 0,45 → 1 a cada 2,4 s).
        val pulse = if (ms < 4200f) 1f else {
            val c = ((ms - 4200f) % 2400f) / 2400f
            1f - 0.55f * FastOutSlowInEasing.transform(((1 - cos(2 * PI * c)) / 2).toFloat())
        }
        Text(
            "TOQUE PARA COMEÇAR",
            color = TextSecondary,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            letterSpacing = 0.12.em,
            modifier = Modifier.graphicsLayer {
                alpha = rise * pulse
                translationY = (1 - rise) * 12.dp.toPx()
            },
        )
    }
}
