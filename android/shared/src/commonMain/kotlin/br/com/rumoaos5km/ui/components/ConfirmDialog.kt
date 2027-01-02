package br.com.rumoaos5km.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import br.com.rumoaos5km.ui.theme.BrandBlueLight
import br.com.rumoaos5km.ui.theme.Danger
import br.com.rumoaos5km.ui.theme.TextSecondary

/**
 * Diálogo de confirmação. Ao confirmar chama `onConfirm()` e depois `onDismiss()`.
 * `destructive = true` pinta o botão de vermelho (excluir, descartar treino).
 */
@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    dismissLabel: String = "Cancelar",
    destructive: Boolean = false,
    icon: ImageVector? = null,
) {
    val accent = if (destructive) Danger else BrandBlueLight
    val iconSlot: (@Composable () -> Unit)? = icon?.let { vector ->
        @Composable { Icon(vector, contentDescription = null, tint = accent) }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        icon = iconSlot,
        title = { Text(title) },
        text = { Text(message, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            TextButton(onClick = {
                onConfirm()
                onDismiss()
            }) {
                Text(confirmLabel, color = accent)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(dismissLabel, color = TextSecondary) }
        },
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        shape = MaterialTheme.shapes.large,
    )
}
