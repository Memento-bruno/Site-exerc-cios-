package br.com.rumoaos5km.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddToHomeScreen
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import br.com.rumoaos5km.kmp.currentTimeMillis
import br.com.rumoaos5km.platform.Prefs
import br.com.rumoaos5km.platform.runsInMobileBrowserTab
import br.com.rumoaos5km.ui.theme.CardHigh
import br.com.rumoaos5km.ui.theme.PowderBlue
import br.com.rumoaos5km.ui.theme.Spacing
import br.com.rumoaos5km.ui.theme.TextPrimary
import br.com.rumoaos5km.ui.theme.TextSecondary

private const val PREFS = "interface"
private const val KEY_UNTIL = "aviso_instalar_ate"
private const val SNOOZE_MS = 3L * 24 * 60 * 60 * 1000

/** Se o aviso de instalar deve aparecer agora (só no navegador do celular, fora do ícone). */
fun shouldShowInstallHint(): Boolean {
    if (!runsInMobileBrowserTab) return false
    val until = Prefs.getString(PREFS, KEY_UNTIL)?.toLongOrNull() ?: 0L
    return currentTimeMillis() >= until
}

/**
 * Aberto pelo Safari, o iPhone pode apagar os dados do site depois de alguns dias sem uso, e o
 * que foi salvo ali não aparece no app instalado. Pelo ícone os dados ficam guardados de vez.
 */
@Composable
fun InstallHintCard(modifier: Modifier = Modifier) {
    var visible by remember { mutableStateOf(shouldShowInstallHint()) }
    if (!visible) return
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = CardHigh),
        shape = MaterialTheme.shapes.large,
    ) {
        Column(Modifier.padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                Icon(Icons.Filled.AddToHomeScreen, contentDescription = null, tint = PowderBlue)
                Text("Instale para não perder seus treinos", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            }
            Text(
                "No Safari, toque em Compartilhar e depois em \"Adicionar à Tela de Início\". Use sempre pelo ícone: " +
                    "aberto só pelo navegador, o iPhone pode apagar os dados depois de alguns dias, e o que você " +
                    "salvar aqui não aparece no ícone (para levar, salve um backup no Perfil).",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
            )
            TextButton(
                onClick = {
                    Prefs.putString(PREFS, KEY_UNTIL, (currentTimeMillis() + SNOOZE_MS).toString())
                    visible = false
                },
                modifier = Modifier.align(Alignment.End),
            ) { Text("Agora não", color = PowderBlue) }
        }
    }
}
