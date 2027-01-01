package br.com.rumoaos5km.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/*
 * "Cena": o cartão azul-noite com uma luz Powder Blue em cima do boneco (direção de jan/2027).
 * Fundo em degradê do Midnight Navy ao quase preto, com um clarão radial na cor da luz.
 */

/** Degradê vertical da cena: navy em cima, quase preto embaixo. */
val SceneBrush: Brush = Brush.verticalGradient(
    0f to Color(0xFF0A3350),
    0.55f to Color(0xFF06202F),
    1f to Color(0xFF0A0F13),
)

/** Cena de cartão grande: raio 28 dp. */
val SceneShape: Shape = RoundedCornerShape(28.dp)

/**
 * Pinta o fundo de cena (degradê + luz). `glowX`/`glowY` são a posição da luz (0..1 da largura e da altura),
 * `glowAlpha` a força. Não recorta: combine com [clip] se precisar.
 */
fun Modifier.sceneBackground(
    glow: Color = PowderBlue,
    glowX: Float = 0.72f,
    glowY: Float = 0.38f,
    glowAlpha: Float = 0.26f,
    shape: Shape = SceneShape,
): Modifier = this
    .clip(shape)
    .background(SceneBrush)
    .drawBehind {
        val r = size.maxDimension * 0.62f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(glow.copy(alpha = glowAlpha), glow.copy(alpha = glowAlpha * 0.35f), Color.Transparent),
                center = Offset(size.width * glowX, size.height * glowY),
                radius = r,
            ),
            radius = r,
            center = Offset(size.width * glowX, size.height * glowY),
        )
    }

/** Fundo de cartão comum: superfície com um filete de luz no alto. */
val CardBrush: Brush = Brush.verticalGradient(listOf(Color(0xFF16212A), CardBg))

/** Sombra luminosa na cor do elemento (botão principal, pílula ativa). */
fun Modifier.glow(color: Color = PowderBlue, shape: Shape, elevation: Dp = 14.dp, alpha: Float = 0.55f): Modifier =
    this.shadow(elevation, shape, clip = false, ambientColor = color.copy(alpha = alpha), spotColor = color.copy(alpha = alpha))

/** Borda com transparência que serve sobre qualquer fundo. */
val HairlineColor = Color(0x1FFFFFFF)
