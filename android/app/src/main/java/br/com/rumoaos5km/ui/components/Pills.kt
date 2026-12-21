package br.com.rumoaos5km.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.rumoaos5km.data.catalog.Level
import br.com.rumoaos5km.ui.theme.BrandBlueLight
import br.com.rumoaos5km.ui.theme.CardHigh
import br.com.rumoaos5km.ui.theme.Danger
import br.com.rumoaos5km.ui.theme.Dimens
import br.com.rumoaos5km.ui.theme.PillShape
import br.com.rumoaos5km.ui.theme.Spacing
import br.com.rumoaos5km.ui.theme.Success
import br.com.rumoaos5km.ui.theme.TextPrimary
import br.com.rumoaos5km.ui.theme.TextSecondary
import br.com.rumoaos5km.ui.theme.Warning
import br.com.rumoaos5km.ui.theme.legibleAccent

/**
 * Pílula de filtro/seleção (36 dp visíveis, 48 dp de toque quando clicável).
 * Selecionada: fundo e borda na cor `color`; sem `onClick` vira um rótulo estático.
 */
@Composable
fun Pill(
    text: String,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    color: Color = BrandBlueLight,
    icon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
) {
    val bg by animateColorAsState(if (selected) color.copy(alpha = 0.18f) else CardHigh, label = "pillBg")
    val border by animateColorAsState(if (selected) color else Color.Transparent, label = "pillBorder")
    val fg = if (selected) legibleAccent(color) else TextPrimary
    val base = if (onClick != null) modifier.minimumInteractiveComponentSize() else modifier
    Row(
        modifier = base
            .heightIn(min = 36.dp)
            .clip(PillShape)
            .background(bg)
            .border(Dimens.stroke, border, PillShape)
            .semantics { this.selected = selected }
            .then(if (onClick != null) Modifier.clickable(role = Role.Checkbox, onClick = onClick) else Modifier)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
        Text(text, style = MaterialTheme.typography.labelLarge, color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (trailingIcon != null) Icon(trailingIcon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
    }
}

/** Etiqueta pequena e estática (músculo, equipamento, nível, "PR"). Fundo translúcido na cor `color`. */
@Composable
fun Tag(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = TextSecondary,
    icon: ImageVector? = null,
) {
    val fg = legibleAccent(color)
    Row(
        modifier = modifier
            .clip(MaterialTheme.shapes.extraSmall)
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = Spacing.sm, vertical = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(14.dp))
        Text(text, style = MaterialTheme.typography.labelMedium, color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Cor do nível do exercício: iniciante verde, intermediário âmbar, avançado vermelho. */
fun levelColor(level: Level): Color = when (level) {
    Level.INICIANTE -> Success
    Level.INTERMEDIARIO -> Warning
    Level.AVANCADO -> Danger
}
