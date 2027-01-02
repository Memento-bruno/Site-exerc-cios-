package br.com.rumoaos5km.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import br.com.rumoaos5km.data.catalog.Level
import br.com.rumoaos5km.ui.theme.CapsLabel
import br.com.rumoaos5km.ui.theme.CardHighest
import br.com.rumoaos5km.ui.theme.HairlineColor
import br.com.rumoaos5km.ui.theme.NumberStyles
import br.com.rumoaos5km.ui.theme.PowderBlue
import br.com.rumoaos5km.ui.theme.TextPrimary
import br.com.rumoaos5km.ui.theme.TextTertiary
import br.com.rumoaos5km.ui.theme.UnitTone
import br.com.rumoaos5km.ui.theme.bracket

/** Rótulo miúdo entre colchetes: "[ TREINO DE HOJE ]". */
@Composable
fun BracketLabel(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = TextTertiary,
    heading: Boolean = false,
) {
    Text(
        bracket(text),
        style = CapsLabel,
        color = color,
        maxLines = 1,
        modifier = modifier.then(if (heading) Modifier.semantics { heading() } else Modifier),
    )
}

/** Número grande com a unidade no segundo tom (ex.: "41" + " min"). */
@Composable
fun TwoToneNumber(
    value: String,
    unit: String?,
    modifier: Modifier = Modifier,
    style: TextStyle = NumberStyles.Stat,
    color: Color = TextPrimary,
    unitColor: Color = UnitTone,
) {
    Text(
        buildAnnotatedString {
            append(value)
            if (unit != null) withStyle(SpanStyle(color = unitColor, fontSize = style.fontSize * 0.5f)) { append(" $unit") }
        },
        style = style,
        color = color,
        maxLines = 1,
        modifier = modifier,
    )
}

/** Saudação em dois tons: "Boa tarde," apagado + nome em branco. */
@Composable
fun TwoToneTitle(dim: String, strong: String, modifier: Modifier = Modifier, style: TextStyle = MaterialTheme.typography.headlineLarge) {
    Text(
        buildAnnotatedString {
            withStyle(SpanStyle(color = UnitTone)) { append(dim) }
            append(" ")
            append(strong)
        },
        style = style,
        color = TextPrimary,
        modifier = modifier.semantics { heading() },
    )
}

/** Nível em 3 barras que sobem (1 acesa = iniciante, 3 = avançado). Substitui as tags verde/âmbar/vermelho. */
@Composable
fun LevelBars(level: Level, modifier: Modifier = Modifier, color: Color = PowderBlue, barWidth: Dp = 4.dp) {
    val lit = when (level) {
        Level.INICIANTE -> 1
        Level.INTERMEDIARIO -> 2
        Level.AVANCADO -> 3
    }
    Row(
        modifier = modifier.semantics { contentDescription = "Nível ${levelLabel(level)}" },
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        for (i in 1..3) {
            Box(
                Modifier
                    .width(barWidth)
                    .height((5 + i * 4).dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (i <= lit) color else CardHighest),
            )
        }
    }
}

fun levelLabel(level: Level): String = when (level) {
    Level.INICIANTE -> "iniciante"
    Level.INTERMEDIARIO -> "intermediário"
    Level.AVANCADO -> "avançado"
}

/** Barra de progresso em segmentos (uma fatia por série), com "14 / 20 séries" ao lado se [label]. */
@Composable
fun SegmentedProgress(
    done: Int,
    total: Int,
    modifier: Modifier = Modifier,
    color: Color = PowderBlue,
    label: String? = null,
) {
    Column(modifier) {
        if (label != null) {
            Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    buildAnnotatedString {
                        append("$done")
                        withStyle(SpanStyle(color = UnitTone)) { append(" / $total $label") }
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary,
                )
            }
        }
        val n = total.coerceIn(1, 40)
        val lit = if (total <= 40) done else (done * 40 / total.coerceAtLeast(1))
        Row(Modifier.fillMaxWidth().height(6.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            for (i in 0 until n) {
                Box(
                    Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (i < lit) color else CardHighest),
                )
            }
        }
    }
}

/** Botão redondo de ícone (contorno fino ou cheio). 48 dp de toque. */
@Composable
fun RoundIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    filled: Boolean = false,
    fill: Color = PowderBlue,
    tint: Color = if (filled) Color(0xFF0B0B0B) else TextPrimary,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(if (filled) fill else Color(0x14FFFFFF))
            .then(if (filled) Modifier else Modifier.border(1.dp, HairlineColor, CircleShape))
            .clickable(role = Role.Button, onClickLabel = contentDescription, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(size * 0.46f))
    }
}
