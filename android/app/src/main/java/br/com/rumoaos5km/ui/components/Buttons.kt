package br.com.rumoaos5km.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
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

/**
 * Botão da ação principal (Powder Blue com texto Raven Black — 14,3:1 —, pílula, 56 dp; `hero = true` deixa com 64 dp).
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
    Button(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onClick()
        },
        modifier = modifier.heightIn(min = if (hero) Dimens.buttonHero else Dimens.button),
        enabled = enabled,
        shape = PillShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = container,
            contentColor = content,
            disabledContainerColor = CardHighest,
            disabledContentColor = TextTertiary,
        ),
        contentPadding = PaddingValues(horizontal = Spacing.lg, vertical = Spacing.sm),
    ) {
        ButtonContent(text, icon, hero)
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
        border = BorderStroke(Dimens.stroke, if (enabled) OutlineColor else OutlineColor.copy(alpha = 0.5f)),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = Color.Transparent,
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
