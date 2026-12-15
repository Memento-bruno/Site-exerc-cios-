package br.com.rumoaos5km.ui.settings

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.KeyboardType
import br.com.rumoaos5km.data.scale.ProfileStore
import br.com.rumoaos5km.data.scale.Sex
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Watch
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.HealthConnectClient
import br.com.rumoaos5km.ui.components.Section
import br.com.rumoaos5km.ui.components.SectionRow

/** Tela 3: conexões, metas, foto do prato e preferências. */
@Composable
fun SettingsScreen(onOpenDiagnostics: () -> Unit = {}) {
    val context = LocalContext.current
    val version = runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName
    }.getOrNull() ?: "?"

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Configurações", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)

        Section("Conexões") {
            SectionRow(
                Icons.Filled.Favorite, "Health Connect", "Ver e mudar o que o app pode ler",
                onClick = {
                    runCatching {
                        context.startActivity(Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS))
                    }
                },
            )
            SectionRow(
                Icons.Filled.Watch, "Samsung Galaxy Ring", "Diagnóstico: ver o que o anel mandou nas últimas 48 h",
                onClick = onOpenDiagnostics,
            )
            SectionRow(Icons.Filled.MonitorWeight, "Mi Body Composition Scale 2", "Leitura direta pelo Bluetooth · próxima etapa")
        }

        ProfileSection()

        Section("Metas do dia") {
            StepsGoalRow()
            SectionRow(Icons.Filled.LocalFireDepartment, "Calorias consumidas", "A definir")
        }

        Section("Foto do prato") {
            SectionRow(Icons.Filled.Key, "Chave da IA de visão", "Usada para estimar as calorias pela foto · próxima etapa")
        }

        Section("Preferências") {
            SectionRow(Icons.Filled.Notifications, "Lembretes", "Mobilidade, sono e pesagem")
            SectionRow(Icons.Filled.DarkMode, "Tema", "Preto, azul e branco")
        }

        Section("Sobre") {
            SectionRow(Icons.Filled.Info, "Fullsterkur", "Versão $version")
        }
    }
}

/** Perfil usado no cálculo da composição corporal pela balança. Salva a cada mudança. */
@Composable
private fun ProfileSection() {
    val context = LocalContext.current
    val store = remember { ProfileStore(context) }
    var height by remember { mutableStateOf(store.heightCm?.toString() ?: "") }
    var year by remember { mutableStateOf(store.birthYear?.toString() ?: "") }
    var sex by remember { mutableStateOf(store.sex) }

    Section("Seu perfil (para a balança)") {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = height,
                    onValueChange = { v ->
                        height = v.filter(Char::isDigit).take(3)
                        store.heightCm = height.toIntOrNull()?.takeIf { it in 100..250 }
                    },
                    label = { Text("Altura (cm)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = year,
                    onValueChange = { v ->
                        year = v.filter(Char::isDigit).take(4)
                        store.birthYear = year.toIntOrNull()?.takeIf { it in 1900..2020 }
                    },
                    label = { Text("Ano de nascimento") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Sex.entries.forEach { option ->
                    FilterChip(
                        selected = sex == option,
                        onClick = { sex = option; store.sex = option },
                        label = { Text(option.name) },
                    )
                }
            }
            Text(
                "Fica só no seu celular. A balança mede peso e impedância; o resto é calculado com esses dados.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun StepsGoalRow() {
    val context = LocalContext.current
    val store = remember { ProfileStore(context) }
    var goal by remember { mutableStateOf(store.stepsGoal.toString()) }
    Row(Modifier.padding(16.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        OutlinedTextField(
            value = goal,
            onValueChange = { v ->
                goal = v.filter(Char::isDigit).take(5)
                goal.toIntOrNull()?.takeIf { it in 1000..50000 }?.let { store.stepsGoal = it }
            },
            label = { Text("Meta de passos por dia") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
