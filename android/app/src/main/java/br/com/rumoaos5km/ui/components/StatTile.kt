package br.com.rumoaos5km.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.rumoaos5km.ui.theme.BrandBlueLight
import br.com.rumoaos5km.ui.theme.NumberStyles
import br.com.rumoaos5km.ui.theme.Spacing
import br.com.rumoaos5km.ui.theme.legibleAccent

/**
 * Bloco de número: rótulo em caixa alta, número grande tabular e unidade (ex.: "CALORIAS · 412 kcal").
 * `value == null` mostra "—". Use 2 ou 3 por linha com `Modifier.weight(1f)`.
 */
@Composable
fun StatTile(
    label: String,
    value: String?,
    modifier: Modifier = Modifier,
    unit: String? = null,
    icon: ImageVector? = null,
    accent: Color = BrandBlueLight,
    hint: String? = null,
    onClick: (() -> Unit)? = null,
) {
    val accentFg = legibleAccent(accent)
    val colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    val body: @Composable () -> Unit = {
        Column(Modifier.padding(Spacing.md)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (icon != null) Icon(icon, contentDescription = null, tint = accentFg, modifier = Modifier.size(18.dp))
                Text(
                    label.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = accentFg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(Modifier.padding(top = Spacing.sm)) {
                Text(
                    value ?: "—",
                    style = NumberStyles.Stat,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    modifier = Modifier.alignByBaseline(),
                )
                if (unit != null && value != null) {
                    Text(
                        unit,
                        style = NumberStyles.UnitLabel,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        modifier = Modifier.alignByBaseline().padding(start = Spacing.xs),
                    )
                }
            }
            if (hint != null) {
                Text(
                    hint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = Spacing.xs),
                )
            }
        }
    }
    if (onClick != null) {
        Card(onClick = onClick, modifier = modifier.semantics(mergeDescendants = true) {}, colors = colors) { body() }
    } else {
        Card(modifier = modifier.semantics(mergeDescendants = true) {}, colors = colors) { body() }
    }
}
