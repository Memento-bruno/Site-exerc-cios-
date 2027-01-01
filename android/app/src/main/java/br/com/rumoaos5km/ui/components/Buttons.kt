package br.com.rumoaos5km.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.rumoaos5km.ui.theme.Black
import br.com.rumoaos5km.ui.theme.BrandBlue
import br.com.rumoaos5km.ui.theme.CardHighest
import br.com.rumoaos5km.ui.theme.Danger
import br.com.rumoaos5km.ui.theme.Dimens
import br.com.rumoaos5km.ui.theme.OutlineColor
import br.com.rumoaos5km.ui.theme.PillShape
import br.com.rumoaos5km.ui.theme.Spacing
import br.com.rumoaos5km.ui.theme.TextPrimary
import br.com.rumoaos5km.ui.theme.TextTertiary
import br.com.rumoaos5km.ui.theme.glow

/**
 * Botão da ação principal (Powder Blue com texto Raven Black — 14,3:1 —, pílula, 56 dp; `hero = true` deixa com 64 dp).
 * Com ícone: texto à esquerda e o ícone num círculo preto à direita, com brilho na cor do botão.
 * `destructive = true` pinta de vermelho (Danger, texto preto 6,0:1). Dá um toque tátil forte ao clicar.
 */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    hero: Boolean = false,
    destructive: Boolean = false,
) {
    val haptic = LocalHapticFeedback.current
    val container = if (destructive) Danger else BrandBlue
    val content = Black
    val shape = PillShape
    Button(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onClick()
        },
        modifier = modifier
            .then(if (enabled) Modifier.glow(container, shape, elevation = if (hero) 18.dp else 10.dp, alpha = 0.5f) else Modifier)
            .heightIn(min = if (hero) Dimens.buttonHero else Dimens.button),
        enabled = enabled,
        shape = shape,
        colors = ButtonDefaults.buttonColors(
            containerColor = container,
            contentColor = content,
            disabledContainerColor = CardHighest,
            disabledContentColor = TextTertiary,
        ),
        contentPadding = if (icon != null) {
            PaddingValues(start = Spacing.lg, end = Spacing.sm, top = Spacing.xs, bottom = Spacing.xs)
        } else {
            PaddingValues(horizontal = Spacing.lg, vertical = Spacing.sm)
        },
    ) {
        if (icon != null) {
            // Texto à esquerda e o ícone num círculo preto à direita (botão da direção de jan/2027).
            Text(
                text,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = if (hero) 18.sp else 16.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Box(
                Modifier
                    .padding(start = Spacing.sm)
                    .size(if (hero) Dimens.buttonOrb else 38.dp)
                    .clip(CircleShape)
                    .background(if (enabled) Black else Color.Transparent),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = if (enabled) container else TextTertiary,
                    modifier = Modifier.size(if (hero) 22.dp else 20.dp),
                )
            }
        } else {
            ButtonContent(text, null, hero)
        }
    }
}

/** Botão secundário (contorno, mesma altura do principal). Para ações alternativas ao lado do principal. */
@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    hero: Boolean = false,
    contentColor: Color = TextPrimary,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = if (hero) Dimens.buttonHero else Dimens.button),
        enabled = enabled,
        shape = PillShape,
        border = BorderStroke(Dimens.stroke, if (enabled) Color(0x38FFFFFF) else OutlineColor.copy(alpha = 0.5f)),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = Color(0x0DFFFFFF),
            contentColor = contentColor,
            disabledContentColor = TextTertiary,
        ),
        contentPadding = PaddingValues(horizontal = Spacing.lg, vertical = Spacing.sm),
    ) {
        ButtonContent(text, icon, hero)
    }
}

@Composable
private fun ButtonContent(text: String, icon: ImageVector?, hero: Boolean) {
    if (icon != null) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(if (hero) 26.dp else 22.dp))
        Spacer(Modifier.width(Spacing.sm))
    }
    Text(
        text,
        style = MaterialTheme.typography.labelLarge.copy(fontSize = if (hero) 18.sp else 16.sp),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}
