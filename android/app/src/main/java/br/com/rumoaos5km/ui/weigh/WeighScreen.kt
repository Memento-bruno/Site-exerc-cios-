package br.com.rumoaos5km.ui.weigh

import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.health.connect.client.PermissionController
import br.com.rumoaos5km.data.health.Format
import br.com.rumoaos5km.data.health.HealthConnectRepository
import br.com.rumoaos5km.data.scale.BodyCompositionCalc
import br.com.rumoaos5km.data.scale.Composition
import br.com.rumoaos5km.data.scale.LastWeighingStore
import br.com.rumoaos5km.data.scale.ProfileStore
import br.com.rumoaos5km.data.scale.ScaleFrame
import br.com.rumoaos5km.data.scale.ScaleScanner
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.takeWhile
import java.time.Instant
import java.time.format.DateTimeFormatter

/** Uma pesagem pronta: o peso parou e, se deu tempo, a impedância chegou. */
private data class Result(val frame: ScaleFrame, val composition: Composition?, val at: Instant)

private sealed interface SaveState {
    data object Idle : SaveState
    data object Saving : SaveState
    data object Saved : SaveState
    data object NeedsPermission : SaveState
    data class Failed(val message: String) : SaveState
}

/** Tela "Pesar agora": escuta a Mi Body Composition Scale 2 e salva no Health Connect. */
@Composable
fun WeighScreen(onBack: () -> Unit, onOpenSettings: () -> Unit) {
    val context = LocalContext.current
    val profile = remember { ProfileStore(context).profile() }
    val repo = remember { HealthConnectRepository(context.applicationContext) }
    val lastStore = remember { LastWeighingStore(context) }

    fun hasBtPermission() = ScaleScanner.permissions.all {
        ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
    }
    var btGranted by remember { mutableStateOf(hasBtPermission()) }
    var attempt by remember { mutableIntStateOf(0) }
    val btLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        btGranted = hasBtPermission()
    }

    var live by remember { mutableStateOf<ScaleFrame?>(null) }
    var result by remember { mutableStateOf<Result?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var save by remember { mutableStateOf<SaveState>(SaveState.Idle) }

    suspend fun doSave(r: Result) {
        if (!repo.hasWritePermissions()) {
            save = SaveState.NeedsPermission
            return
        }
        save = SaveState.Saving
        save = try {
            val id = (r.frame.measuredAt ?: r.at).toString()
            repo.saveWeighing(r.at, r.frame.kg, r.composition, id)
            r.composition?.let { lastStore.save(r.at.toEpochMilli(), it) }
            SaveState.Saved
        } catch (e: Exception) {
            SaveState.Failed(e.message ?: "erro desconhecido")
        }
    }

    var retrySave by remember { mutableIntStateOf(0) }
    val hcLauncher = rememberLauncherForActivityResult(PermissionController.createRequestPermissionResultContract()) {
        retrySave++
    }

    LaunchedEffect(btGranted, attempt) {
        if (!btGranted) return@LaunchedEffect
        if (!ScaleScanner.isBluetoothOn(context)) {
            error = "Ligue o Bluetooth do celular e toque em Tentar de novo."
            return@LaunchedEffect
        }
        error = null
        var stableSince: Long? = null
        // Escuta no máximo 2 minutos; depois para e pede um toque para tentar de novo.
        val stopped = withTimeoutOrNull(120_000) {
        ScaleScanner.frames(context)
            .takeWhile { result == null } // pesagem pronta: para de escutar
            .catch { error = it.message }
            .collect { f ->
                if (result != null) return@collect
                live = f
                val now = System.currentTimeMillis()
                if (f.stable && !f.removed) stableSince = stableSince ?: now else if (!f.stable) stableSince = null
                // Pesagem completa com impedância, ou só o peso se a pessoa desceu antes da impedância.
                val done = (f.stable && f.impedance != null) ||
                    (f.removed && stableSince != null) ||
                    (stableSince != null && now - stableSince!! > 12_000)
                if (done) {
                    val comp = if (f.impedance != null && profile != null) {
                        BodyCompositionCalc.compute(f.kg, f.impedance, profile)
                    } else {
                        null
                    }
                    result = Result(f, comp, Instant.now())
                }
            }
        }
        if (stopped == null && result == null) {
            error = "Parei de procurar a balança depois de 2 minutos para poupar bateria. Suba nela e toque em Tentar de novo."
        }
    }

    LaunchedEffect(result, retrySave) {
        val r = result ?: return@LaunchedEffect
        delay(300)
        doSave(r)
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar") }
            Text("Pesar agora", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }

        if (profile == null) {
            InfoCard(
                "Preencha seu perfil",
                "Sem altura, ano de nascimento e sexo, só o peso é salvo. Com eles, o app calcula gordura, músculo, água, ossos e metabolismo.",
                "Abrir Configurações", onOpenSettings,
            )
        }

        when {
            !btGranted -> InfoCard(
                "Permitir Bluetooth",
                "O app escuta a balança pelo Bluetooth enquanto esta tela está aberta. Não precisa parear.",
                "Permitir",
            ) { btLauncher.launch(ScaleScanner.permissions) }

            error != null -> InfoCard("Não deu para ouvir a balança", error!!, "Tentar de novo") { attempt++ }

            result == null -> Card(
                Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    val f = live
                    if (f == null) {
                        Icon(Icons.Filled.Bluetooth, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(40.dp))
                        Text("Suba na balança descalço", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "Fique parado até o número piscar e a balança medir a composição.",
                            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        CircularProgressIndicator()
                    } else {
                        Text("${Format.oneDecimal(f.kg)} kg", style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Bold)
                        Text(
                            if (f.stable) "Medindo a composição… fique parado" else "Estabilizando…",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        CircularProgressIndicator()
                    }
                }
            }

            else -> ResultCard(result!!, save, onPermission = {
                hcLauncher.launch(HealthConnectRepository.writePermissions)
            }, onRetry = { retrySave++ }, onAgain = {
                result = null; live = null; save = SaveState.Idle; attempt++
            })
        }
    }
}

@Composable
private fun InfoCard(title: String, text: String, action: String, onAction: () -> Unit) {
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, fontWeight = FontWeight.Bold)
            Text(text, style = MaterialTheme.typography.bodyMedium)
            Button(onClick = onAction) { Text(action) }
        }
    }
}

@Composable
private fun ResultCard(r: Result, save: SaveState, onPermission: () -> Unit, onRetry: () -> Unit, onAgain: () -> Unit) {
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("${Format.oneDecimal(r.frame.kg)} kg", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
            r.frame.measuredAt?.let {
                Text(
                    "Medido pela balança em ${it.format(DateTimeFormatter.ofPattern("dd/MM 'às' HH:mm"))}",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            val c = r.composition
            if (c != null) {
                val items = listOf(
                    "Gordura" to "${Format.oneDecimal(c.bodyFatPct)}%",
                    "Músculo" to "${Format.oneDecimal(c.muscleKg)} kg",
                    "Água" to "${Format.oneDecimal(c.waterPct)}%",
                    "Ossos" to "${Format.oneDecimal(c.boneKg)} kg",
                    "Gordura visceral" to Format.oneDecimal(c.visceralFat),
                    "Metabolismo basal" to "${Format.int(c.bmrKcal.toLong())} kcal",
                    "IMC" to Format.oneDecimal(c.bmi),
                )
                items.chunked(2).forEach { row ->
                    Row(Modifier.fillMaxWidth()) {
                        row.forEach { (label, value) ->
                            Column(Modifier.weight(1f)) {
                                Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            } else if (r.frame.impedance == null) {
                Text(
                    "Só o peso: a balança não mediu a impedância (pés descalços e secos, parado até o fim).",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            when (save) {
                SaveState.Saved -> Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("  Salvo no Health Connect e no Samsung Health")
                }
                SaveState.Saving -> Text("Salvando…")
                SaveState.NeedsPermission -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Para guardar a pesagem, permita que o app grave peso e composição no Health Connect.")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onPermission) { Text("Permitir") }
                        OutlinedButton(onClick = onRetry) { Text("Salvar") }
                    }
                }
                is SaveState.Failed -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Não salvou: ${save.message}")
                    OutlinedButton(onClick = onRetry) { Text("Tentar de novo") }
                }
                SaveState.Idle -> {}
            }
            OutlinedButton(onClick = onAgain, modifier = Modifier.fillMaxWidth()) { Text("Pesar de novo") }
        }
    }
}
