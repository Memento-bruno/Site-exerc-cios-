package br.com.rumoaos5km.ui.diagnostics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.rumoaos5km.data.health.DiagnosticRow
import br.com.rumoaos5km.data.health.HealthConnectRepository
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Mostra o que cada tipo de dado tem no Health Connect nas últimas 48 h, para achar o que falta. */
@Composable
fun DiagnosticsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { HealthConnectRepository(context.applicationContext) }
    val rows by produceState<List<DiagnosticRow>?>(null) { value = repo.diagnostics() }
    val fmt = DateTimeFormatter.ofPattern("dd/MM HH:mm")

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar") }
            Text("Diagnóstico do anel", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }
        Text(
            "O que chegou ao Health Connect nas últimas 48 horas. Se algo estiver zerado, tire um print e me mande.",
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        val list = rows
        if (list == null) {
            CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
            return@Column
        }
        list.forEach { r ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(r.label, fontWeight = FontWeight.Bold)
                        val detail = r.error ?: buildString {
                            append(if (r.sources.isEmpty()) "nenhuma fonte" else r.sources.sorted().joinToString(", "))
                            r.latest?.let { append(" · último ${fmt.format(it.atZone(ZoneId.systemDefault()))}") }
                        }
                        Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(
                        if (r.error != null) "!" else "${r.records}",
                        fontWeight = FontWeight.Black,
                        color = when {
                            r.error != null -> Color(0xFFF2545B)
                            r.records == 0 -> Color(0xFFF5A524)
                            else -> Color(0xFF34D399)
                        },
                    )
                }
            }
        }
    }
}
