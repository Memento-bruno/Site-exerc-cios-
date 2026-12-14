package br.com.rumoaos5km.ui.dashboard

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Watch
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.compose.LifecycleResumeEffect
import br.com.rumoaos5km.data.health.BodyReading
import br.com.rumoaos5km.data.health.Format
import br.com.rumoaos5km.data.health.HealthConnectRepository
import br.com.rumoaos5km.data.health.HealthMath
import br.com.rumoaos5km.data.health.HealthRepository
import br.com.rumoaos5km.data.health.HealthStatus
import br.com.rumoaos5km.data.health.HealthSummary
import br.com.rumoaos5km.data.health.SleepNight
import br.com.rumoaos5km.data.health.WeightPoint
import br.com.rumoaos5km.data.scale.LastWeighingStore
import br.com.rumoaos5km.ui.components.StatCard
import br.com.rumoaos5km.ui.theme.Burned
import br.com.rumoaos5km.ui.theme.Heart
import br.com.rumoaos5km.ui.theme.Oxygen
import br.com.rumoaos5km.ui.theme.Sleep
import br.com.rumoaos5km.ui.theme.Steps
import br.com.rumoaos5km.ui.theme.Weight
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val ptBR: Locale = Locale.forLanguageTag("pt-BR")
private val hhmm = DateTimeFormatter.ofPattern("HH:mm", ptBR)
private val ddMM = DateTimeFormatter.ofPattern("dd/MM", ptBR)

private data class DashboardState(
    val loading: Boolean = true,
    val status: HealthStatus? = null,
    val summary: HealthSummary = HealthSummary(),
)

/** Tela 1: sumário do Galaxy Ring e da balança. */
@Composable
fun DashboardScreen(
    onOpenExercises: () -> Unit,
    onWeigh: () -> Unit = {},
    repository: HealthRepository? = null,
) {
    val context = LocalContext.current
    val repo = repository ?: remember(context) { HealthConnectRepository(context.applicationContext) }
    var reload by remember { mutableIntStateOf(0) }

    val permissionLauncher = rememberLauncherForActivityResult(
        PermissionController.createRequestPermissionResultContract(),
    ) { reload++ }

    // Relê sempre que o app volta para a frente (ex.: depois de sincronizar o anel).
    LifecycleResumeEffect(Unit) {
        reload++
        onPauseOrDispose { }
    }

    val state by produceState(DashboardState(), repo, reload) {
        value = value.copy(loading = true)
        val status = repo.status()
        val summary = if (status == HealthStatus.Conectado) repo.readSummary() else HealthSummary()
        value = DashboardState(loading = false, status = status, summary = summary)
    }
    val s = state.summary
    val r = s.ring
    val date = LocalDate.now()
    val dateLabel = date.dayOfWeek.getDisplayName(TextStyle.FULL, ptBR).replaceFirstChar { it.titlecase(ptBR) } +
        ", " + date.format(DateTimeFormatter.ofPattern("d 'de' MMMM", ptBR))

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(dateLabel, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Resumo", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            }
            IconButton(onClick = { reload++ }, enabled = !state.loading) {
                Icon(Icons.Filled.Refresh, contentDescription = "Atualizar")
            }
        }

        val status = state.status
        if (status != null && status != HealthStatus.Conectado) {
            ConnectCard(status) {
                when (status) {
                    HealthStatus.SemPermissao -> permissionLauncher.launch(HealthConnectRepository.readPermissions)
                    else -> openHealthConnectInStore(context)
                }
            }
        }

        // ── Galaxy Ring ──────────────────────────────────────────
        SectionTitle(Icons.Filled.Watch, "Galaxy Ring · hoje", sourceLine(s))
        StatRow {
            StatCard(Icons.AutoMirrored.Filled.DirectionsWalk, "Passos", r.steps?.let(Format::int), Steps, it)
            StatCard(
                Icons.Filled.LocalFireDepartment, "Calorias", r.totalKcal?.let { k -> "${Format.int(k.toLong())} kcal" }, Burned, it,
                hint = r.activeKcal?.let { k -> "${Format.int(k.toLong())} em atividade" },
            )
        }
        StatRow {
            StatCard(
                Icons.Filled.Favorite, "FC repouso", r.restingHeartRate?.let { b -> "$b bpm" }, Heart, it,
                hint = if (r.heartRateMin != null && r.heartRateMax != null) "Hoje: ${r.heartRateMin}–${r.heartRateMax} bpm" else null,
            )
            StatCard(
                Icons.Filled.Air, "Oxigênio", r.spo2?.let { p -> "${p.toInt()}%" }, Oxygen, it,
                hint = r.hrvMs?.let { h -> "VFC ${h.toInt()} ms" },
            )
        }
        SleepCard(s.sleep)

        // ── Balança ──────────────────────────────────────────────
        SectionTitle(Icons.Filled.MonitorWeight, "Balança · Mi Body Composition Scale 2", s.body?.let { b -> bodyLine(b) })
        val extras = remember(s.body) { LastWeighingStore(context).load() }
        BodyCard(s.body, s.weightHistory, extras?.takeIf { e -> s.body?.time?.toEpochMilli() == e.timeMillis })
        Button(onClick = onWeigh, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.MonitorWeight, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Pesar agora")
        }

        Card(
            onClick = onOpenExercises,
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        ) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.FitnessCenter, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text("TREINO DE HOJE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Ver na aba Exercícios", fontWeight = FontWeight.Bold)
                }
                Icon(Icons.Filled.ChevronRight, contentDescription = null)
            }
        }

        if (state.status == HealthStatus.Conectado) {
            Text(
                "Atualizado às ${hhmm.format(s.fetchedAt.atZone(ZoneId.systemDefault()))}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
    }
}

private fun sourceLine(s: HealthSummary): String? =
    if (s.ringSources.isEmpty()) null else "Fonte: " + s.ringSources.sorted().joinToString(", ")

private fun bodyLine(b: BodyReading): String {
    val t = b.time.atZone(ZoneId.systemDefault())
    val day = if (t.toLocalDate() == LocalDate.now()) "hoje" else ddMM.format(t)
    return "Pesado $day às ${hhmm.format(t)}" + (b.source?.let { " · $it" } ?: "")
}

@Composable
private fun SectionTitle(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, subtitle: String?) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        Column(Modifier.padding(start = 8.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun StatRow(content: @Composable (Modifier) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        content(Modifier.weight(1f))
    }
}

// Cores das fases do sono.
private val Deep = Color(0xFF3B5BDB)
private val Light = Color(0xFF74A0FF)
private val Rem = Color(0xFFB197FC)
private val Awake = Color(0xFFFFA94D)

@Composable
private fun SleepCard(sleep: SleepNight?) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Filled.Bedtime, contentDescription = null, tint = Sleep, modifier = Modifier.size(20.dp))
                Text("SONO DA NOITE", style = MaterialTheme.typography.labelSmall, color = Sleep, fontWeight = FontWeight.SemiBold)
            }
            if (sleep == null) {
                Text("—", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(
                    "Durma com o anel e abra o Samsung Health de manhã para sincronizar.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                return@Column
            }
            val zone = ZoneId.systemDefault()
            Row(verticalAlignment = Alignment.Bottom) {
                Text(Format.sleep(sleep.asleepMinutes), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(
                    "  ${hhmm.format(sleep.start.atZone(zone))} – ${hhmm.format(sleep.end.atZone(zone))}",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            val parts = listOf(
                Triple("Profundo", sleep.deepMinutes, Deep),
                Triple("Leve", sleep.lightMinutes, Light),
                Triple("REM", sleep.remMinutes, Rem),
                Triple("Acordado", sleep.awakeMinutes, Awake),
            ).filter { it.second > 0 }
            if (parts.isNotEmpty()) {
                val total = parts.sumOf { it.second }.toFloat()
                Row(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp))) {
                    parts.forEach { (_, min, color) ->
                        Box(Modifier.weight(min / total).fillMaxSize().background(color))
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    parts.forEach { (label, min, color) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(8.dp).clip(CircleShape).background(color))
                            Text(
                                " $label ${Format.sleep(min)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BodyCard(body: BodyReading?, history: List<WeightPoint>, extras: LastWeighingStore.Extras?) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (body == null) {
                Text("—", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(
                    "Nenhuma pesagem nos últimos 30 dias. Toque em Pesar agora e suba na balança: " +
                        "o app lê a Mi Body Composition Scale 2 pelo Bluetooth e guarda no Health Connect.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                return@Column
            }
            Row(verticalAlignment = Alignment.Bottom) {
                Text("${Format.oneDecimal(body.kg)} kg", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                HealthMath.weightDelta(history)?.let { d ->
                    Text(
                        "  ${Format.signedOneDecimal(d)} kg em 30 dias",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (history.size >= 2) WeightChart(history)

            val items = listOfNotNull(
                body.bodyFatPct?.let { "Gordura" to "${Format.oneDecimal(it)}%" },
                extras?.let { "Músculo" to "${Format.oneDecimal(it.muscleKg)} kg" },
                body.leanKg?.takeIf { extras == null }?.let { "Massa magra" to "${Format.oneDecimal(it)} kg" },
                body.waterKg?.let { "Água" to "${Format.oneDecimal(it)} kg" },
                body.boneKg?.let { "Ossos" to "${Format.oneDecimal(it)} kg" },
                body.bmrKcal?.let { "Metabolismo basal" to "${Format.int(it.toLong())} kcal" },
                extras?.let { "Gordura visceral" to Format.oneDecimal(it.visceralFat) },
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
        }
    }
}

/** Linha simples do peso nos últimos 30 dias. */
@Composable
private fun WeightChart(points: List<WeightPoint>) {
    val min = points.minOf { it.kg }
    val max = points.maxOf { it.kg }
    val first = points.first().date
    val spanDays = (points.last().date.toEpochDay() - first.toEpochDay()).coerceAtLeast(1).toFloat()
    Column {
        Canvas(Modifier.fillMaxWidth().height(72.dp)) {
            val pad = 6.dp.toPx()
            val range = (max - min).takeIf { it > 0.05 } ?: 1.0
            fun at(p: WeightPoint) = Offset(
                pad + (p.date.toEpochDay() - first.toEpochDay()) / spanDays * (size.width - 2 * pad),
                pad + ((max - p.kg) / range).toFloat() * (size.height - 2 * pad),
            )
            val path = Path()
            points.forEachIndexed { i, p -> at(p).let { if (i == 0) path.moveTo(it.x, it.y) else path.lineTo(it.x, it.y) } }
            drawPath(path, Weight, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))
            drawCircle(Weight, radius = 4.dp.toPx(), center = at(points.last()))
        }
        Row(Modifier.fillMaxWidth()) {
            Text(ddMM.format(first), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.weight(1f))
            Text(
                "mín ${Format.oneDecimal(min)} · máx ${Format.oneDecimal(max)}",
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.weight(1f))
            Text(ddMM.format(points.last().date), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ConnectCard(status: HealthStatus, onAction: () -> Unit) {
    val (title, text, action) = when (status) {
        HealthStatus.PrecisaInstalar -> Triple(
            "Instale o Health Connect",
            "Ele é a ponte entre o Samsung Health (Galaxy Ring) e este app.",
            "Abrir na Play Store",
        )
        HealthStatus.Indisponivel -> Triple(
            "Health Connect indisponível",
            "Este aparelho não tem o Health Connect. Ele vem no Android 14 ou mais novo e pode ser instalado no Android 9 a 13.",
            "Procurar na Play Store",
        )
        else -> Triple(
            "Conecte o Galaxy Ring",
            "Toque em Permitir tudo na próxima tela. No Samsung Health, vá em Configurações → Health Connect e deixe a sincronização ligada.",
            "Conectar",
        )
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.MonitorHeart, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(title, fontWeight = FontWeight.Bold)
            }
            Text(text, style = MaterialTheme.typography.bodyMedium)
            Button(
                onClick = onAction,
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = Color.White, contentColor = MaterialTheme.colorScheme.primaryContainer,
                ),
            ) { Text(action) }
        }
    }
}

private fun openHealthConnectInStore(context: Context) {
    val pkg = HealthConnectRepository.PROVIDER
    val market = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg&url=healthconnect%3A%2F%2Fonboarding"))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        context.startActivity(market)
    } catch (e: ActivityNotFoundException) {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$pkg"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}

