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
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.compose.LifecycleResumeEffect
import br.com.rumoaos5km.data.health.BodyRanges
import br.com.rumoaos5km.data.health.BodyReading
import br.com.rumoaos5km.data.health.Format
import br.com.rumoaos5km.data.health.HealthConnectRepository
import br.com.rumoaos5km.data.health.HealthMath
import br.com.rumoaos5km.data.health.HealthRepository
import br.com.rumoaos5km.data.health.HealthStatus
import br.com.rumoaos5km.data.health.HealthSummary
import br.com.rumoaos5km.data.health.Scores
import br.com.rumoaos5km.data.health.SleepNight
import br.com.rumoaos5km.data.health.SleepStage
import br.com.rumoaos5km.data.scale.LastWeighingStore
import br.com.rumoaos5km.data.scale.Profile
import br.com.rumoaos5km.data.scale.ProfileStore
import br.com.rumoaos5km.data.scale.Sex
import br.com.rumoaos5km.ui.charts.ArcGauge
import br.com.rumoaos5km.ui.charts.AreaChart
import br.com.rumoaos5km.ui.charts.BarChart
import br.com.rumoaos5km.ui.charts.ChartColors
import br.com.rumoaos5km.ui.charts.RangeBar
import br.com.rumoaos5km.ui.charts.RingGauge
import br.com.rumoaos5km.ui.charts.Sparkline
import br.com.rumoaos5km.ui.charts.rememberReveal
import br.com.rumoaos5km.ui.theme.BrandBlue
import br.com.rumoaos5km.ui.theme.BrandBlueDark
import br.com.rumoaos5km.ui.theme.Burned
import br.com.rumoaos5km.ui.theme.Heart
import br.com.rumoaos5km.ui.theme.Oxygen
import br.com.rumoaos5km.ui.theme.Sleep
import br.com.rumoaos5km.ui.theme.Weight
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val ptBR: Locale = Locale.forLanguageTag("pt-BR")
private val hhmm = DateTimeFormatter.ofPattern("HH:mm", ptBR)
private val ddMM = DateTimeFormatter.ofPattern("dd/MM", ptBR)
private val zone: ZoneId get() = ZoneId.systemDefault()

// Cores das faixas: ruim → ótimo.
private val Bad = Color(0xFFF2545B)
private val Meh = Color(0xFFF5A524)
private val Ok = Color(0xFF5B8CFF)
private val Great = Color(0xFF34D399)
private fun levelColor(level: Int) = when (level) { 0 -> Bad; 1 -> Meh; 2 -> Ok; else -> Great }

private data class DashboardState(
    val loading: Boolean = true,
    val status: HealthStatus? = null,
    val missing: Set<String> = emptySet(),
    val summary: HealthSummary = HealthSummary(),
)

/** Tela 1: sumário do Galaxy Ring e da balança, com notas e gráficos. */
@Composable
fun DashboardScreen(
    onOpenExercises: () -> Unit,
    onWeigh: () -> Unit = {},
    repository: HealthRepository? = null,
) {
    val context = LocalContext.current
    val hc = remember(context) { HealthConnectRepository(context.applicationContext) }
    val repo = repository ?: hc
    val profileStore = remember { ProfileStore(context) }
    var reload by remember { mutableIntStateOf(0) }

    val permissionLauncher = rememberLauncherForActivityResult(
        PermissionController.createRequestPermissionResultContract(),
    ) { reload++ }

    // Relê ao voltar para o app, no máximo a cada 5 minutos (o botão Atualizar relê na hora).
    var lastAutoReload by remember { mutableStateOf(0L) }
    LifecycleResumeEffect(Unit) {
        val now = System.currentTimeMillis()
        if (now - lastAutoReload > 5 * 60_000) {
            lastAutoReload = now
            reload++
        }
        onPauseOrDispose { }
    }

    val state by produceState(DashboardState(), repo, reload) {
        value = value.copy(loading = true)
        val status = repo.status()
        val connected = status == HealthStatus.Conectado
        value = DashboardState(
            loading = false,
            status = status,
            missing = if (connected) hc.missingReadPermissions() else emptySet(),
            summary = if (connected) repo.readSummary() else HealthSummary(),
        )
    }
    val s = state.summary
    val profile = remember(reload) { profileStore.profile() }
    val goal = remember(reload) { profileStore.stepsGoal }
    val date = LocalDate.now()
    val dateLabel = date.dayOfWeek.getDisplayName(TextStyle.FULL, ptBR).replaceFirstChar { it.titlecase(ptBR) } +
        ", " + date.format(DateTimeFormatter.ofPattern("d 'de' MMMM", ptBR))

    // Notas calculadas.
    val sleepScore = s.sleep?.let(Scores::sleep)
    val rhr = s.ring.restingHeartRate?.toDouble() ?: Scores.restingFromSamples(s.hrNight, s.hrToday)
    val rhrBase = Scores.baseline(s.rhr7)
    val hrvNow = s.ring.hrvMs ?: s.hrv7.lastOrNull()?.value
    val hrvBase = Scores.baseline(s.hrv7)
    val readiness = Scores.readiness(sleepScore, hrvNow, hrvBase, rhr, rhrBase)
    val latestHr = s.hrToday.lastOrNull()
    val stress = Scores.stress(hrvNow, hrvBase, latestHr?.bpm, rhr)

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(dateLabel, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Hoje", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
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
        } else if (state.missing.isNotEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(Modifier.padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("O app agora lê mais dados do anel.", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    TextButton(onClick = { permissionLauncher.launch(HealthConnectRepository.readPermissions) }) {
                        Text("Permitir", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        HeroCard(s, goal, readiness)
        StepsWeekCard(s, goal)
        HeartCard(s, rhr, rhrBase, profile)
        SleepCard(s.sleep, sleepScore)
        StressCard(stress, hrvNow, hrvBase, s)
        BodyCard(s, profile, remember(s.body) { LastWeighingStore(context).load() }, onWeigh)

        Card(
            onClick = onOpenExercises,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        ) {
            Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.FitnessCenter, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text("TREINO DE HOJE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        readiness?.let { Scores.readinessBand(it).label } ?: "Ver na aba Exercícios",
                        fontWeight = FontWeight.Bold,
                    )
                }
                Icon(Icons.Filled.ChevronRight, contentDescription = null)
            }
        }

        if (state.status == HealthStatus.Conectado) {
            Text(
                "Atualizado às ${hhmm.format(s.fetchedAt.atZone(zone))}" +
                    (if (s.ringSources.isNotEmpty()) " · " + s.ringSources.sorted().joinToString(", ") else ""),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
    }
}

// ── Blocos ──────────────────────────────────────────────────────────

@Composable
private fun DashCard(
    modifier: Modifier = Modifier,
    brush: Brush? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = if (brush == null) MaterialTheme.colorScheme.surfaceContainer else Color.Transparent),
    ) {
        Column(
            (if (brush != null) Modifier.background(brush) else Modifier).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
    }
}

@Composable
private fun CardTitle(icon: ImageVector, title: String, accent: Color, trailing: String? = null) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(28.dp).clip(CircleShape).background(accent.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
        }
        Text(title, Modifier.padding(start = 10.dp).weight(1f), fontWeight = FontWeight.Bold)
        trailing?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

@Composable
private fun Metric(label: String, value: String, modifier: Modifier = Modifier, accent: Color? = null) {
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = accent ?: Color.Unspecified)
    }
}

@Composable
private fun HeroCard(s: HealthSummary, goal: Int, readiness: Int?) {
    val steps = s.ring.steps ?: 0L
    DashCard(brush = Brush.linearGradient(listOf(BrandBlueDark, Color(0xFF101A3A), Color(0xFF0D0F14)))) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RingGauge(
                progress = steps / goal.toFloat(),
                colors = listOf(Color(0xFF7FB0FF), BrandBlue, Color(0xFF7CF0B0)),
                modifier = Modifier.size(150.dp),
                stroke = 16.dp,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(if (s.ring.steps == null) "—" else Format.int(steps), fontSize = 28.sp, fontWeight = FontWeight.Black)
                    Text("de ${Format.int(goal.toLong())}", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.7f))
                    Text("passos", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
                }
            }
            Column(Modifier.padding(start = 18.dp).weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Column {
                    Text("PRONTIDÃO", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
                    if (readiness == null) {
                        Text("—", fontSize = 30.sp, fontWeight = FontWeight.Black)
                    } else {
                        val band = Scores.readinessBand(readiness)
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text("$readiness", fontSize = 34.sp, fontWeight = FontWeight.Black, color = levelColor(band.level))
                            Text(" /100", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.6f),
                                modifier = Modifier.padding(bottom = 6.dp))
                        }
                        Text(band.label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    }
                }
                Row {
                    Metric("Calorias", s.ring.totalKcal?.let { "${Format.int(it.toLong())}" } ?: "—", Modifier.weight(1f), Burned)
                    Metric("Ativas", s.ring.activeKcal?.let { "${Format.int(it.toLong())}" } ?: "—", Modifier.weight(1f))
                }
                val left = goal - steps
                Text(
                    if (s.ring.steps == null) "Sem passos de hoje ainda"
                    else if (left <= 0) "Meta batida! +${Format.int(-left)} passos"
                    else "Faltam ${Format.int(left)} passos",
                    style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.8f),
                )
            }
        }
    }
}

@Composable
private fun StepsWeekCard(s: HealthSummary, goal: Int) {
    if (s.steps7.isEmpty()) return
    val hit = s.steps7.count { it.value >= goal }
    DashCard {
        CardTitle(Icons.Filled.FitnessCenter, "Passos na semana", BrandBlue, "$hit de ${s.steps7.size} dias na meta")
        BarChart(
            values = s.steps7.map { it.value.toFloat() },
            labels = s.steps7.map { it.date.dayOfWeek.getDisplayName(TextStyle.NARROW, ptBR).uppercase(ptBR) },
            color = BrandBlue,
            goal = goal.toFloat(),
        )
        Row {
            Metric("Média", Format.int(s.steps7.map { it.value }.average().toLong()), Modifier.weight(1f))
            Metric("Melhor dia", Format.int(s.steps7.maxOf { it.value }.toLong()), Modifier.weight(1f))
            Metric("Total", Format.int(s.steps7.sumOf { it.value }.toLong()), Modifier.weight(1f))
        }
    }
}

@Composable
private fun HeartCard(s: HealthSummary, rhr: Double?, rhrBase: Double?, profile: Profile?) {
    val latest = s.hrToday.lastOrNull()
    DashCard {
        CardTitle(
            Icons.Filled.Favorite, "Frequência cardíaca", Heart,
            latest?.let { "agora há ${ago(it.time)}" },
        )
        Row(verticalAlignment = Alignment.Bottom) {
            Text(latest?.bpm?.toString() ?: "—", fontSize = 40.sp, fontWeight = FontWeight.Black)
            Text(" bpm", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 8.dp))
            Spacer(Modifier.weight(1f))
            if (s.rhr7.size >= 2) {
                Column(horizontalAlignment = Alignment.End) {
                    Text("Repouso, 7 dias", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Sparkline(s.rhr7.map { it.value.toFloat() }, Heart, Modifier.width(90.dp).height(28.dp))
                }
            }
        }
        if (s.hrToday.size >= 2) {
            val start = LocalDate.now().atStartOfDay(zone).toInstant()
            val xs = s.hrToday.map { Duration.between(start, it.time).toMinutes().toFloat() }
            val ys = s.hrToday.map { it.bpm.toFloat() }
            AreaChart(
                xs = xs, ys = ys, color = Heart,
                xMin = 0f, xMax = 1440f,
                yMin = (ys.min() - 8f).coerceAtLeast(30f), yMax = ys.max() + 8f,
                refLine = rhr?.toFloat(),
                xLabels = listOf(0f to "0h", 360f to "6h", 720f to "12h", 1080f to "18h", 1440f to "24h"),
                pointColor = { bpm -> zoneColor(Scores.zone(bpm.toLong(), profile?.age)) },
            )
            ZoneLegend()
        } else {
            Text(
                "Sem batimentos de hoje no Health Connect. Abra o Samsung Health para sincronizar o anel.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row {
            Metric("Repouso", rhr?.let { "${it.toInt()}" + trend(it, rhrBase, lowerIsBetter = true) } ?: "—", Modifier.weight(1f), Heart)
            Metric("Mínima", s.ring.heartRateMin?.toString() ?: s.hrToday.minOfOrNull { it.bpm }?.toString() ?: "—", Modifier.weight(1f))
            Metric("Máxima", s.ring.heartRateMax?.toString() ?: s.hrToday.maxOfOrNull { it.bpm }?.toString() ?: "—", Modifier.weight(1f))
            Metric("Média", if (s.hrToday.isEmpty()) "—" else s.hrToday.map { it.bpm }.average().toInt().toString(), Modifier.weight(1f))
        }
    }
}

private fun zoneColor(z: Int) = when (z) {
    0, 1 -> Color(0xFF8A919E)
    2 -> Color(0xFF5B8CFF)
    3 -> Color(0xFF34D399)
    4 -> Color(0xFFF5A524)
    else -> Color(0xFFF2545B)
}

@Composable
private fun ZoneLegend() {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        listOf(1 to "Leve", 2 to "Queima", 3 to "Aeróbico", 4 to "Limiar", 5 to "Máximo").forEach { (z, name) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(7.dp).clip(CircleShape).background(zoneColor(z)))
                Text(" $name", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private val DeepC = Color(0xFF3B5BDB)
private val LightC = Color(0xFF74A0FF)
private val RemC = Color(0xFFB197FC)
private val AwakeC = Color(0xFFFFA94D)

@Composable
private fun SleepCard(sleep: SleepNight?, score: Int?) {
    DashCard {
        CardTitle(Icons.Filled.Bedtime, "Sono", Sleep, sleep?.let { "${hhmm.format(it.start.atZone(zone))} – ${hhmm.format(it.end.atZone(zone))}" })
        if (sleep == null || score == null) {
            Text(
                "Sem sono da noite passada. Durma com o anel e abra o Samsung Health de manhã.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return@DashCard
        }
        val band = Scores.sleepBand(score)
        Row(verticalAlignment = Alignment.CenterVertically) {
            RingGauge(score / 100f, listOf(Color(0xFF9AA8FF), Sleep, Color(0xFFB197FC)), Modifier.size(92.dp), stroke = 10.dp) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$score", fontSize = 26.sp, fontWeight = FontWeight.Black)
                    Text("nota", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Column(Modifier.padding(start = 16.dp)) {
                Text(Format.sleep(sleep.asleepMinutes), fontSize = 26.sp, fontWeight = FontWeight.Black)
                Text(band.label, color = levelColor(band.level), fontWeight = FontWeight.SemiBold)
                val eff = sleep.asleepMinutes * 100 / (sleep.asleepMinutes + sleep.awakeMinutes).coerceAtLeast(1)
                Text("Eficiência $eff%", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (sleep.segments.isNotEmpty()) Hypnogram(sleep)
        Row {
            Metric("Profundo", Format.sleep(sleep.deepMinutes), Modifier.weight(1f), DeepC)
            Metric("Leve", Format.sleep(sleep.lightMinutes), Modifier.weight(1f), LightC)
            Metric("REM", Format.sleep(sleep.remMinutes), Modifier.weight(1f), RemC)
            Metric("Acordado", Format.sleep(sleep.awakeMinutes), Modifier.weight(1f), AwakeC)
        }
    }
}

/** Fases do sono ao longo da noite: acordado em cima, profundo embaixo. */
@Composable
private fun Hypnogram(sleep: SleepNight) {
    val reveal = rememberReveal(sleep.start)
    val total = Duration.between(sleep.start, sleep.end).toMillis().toFloat().coerceAtLeast(1f)
    Column {
        Canvas(Modifier.fillMaxWidth().height(96.dp)) {
            val rows = 4
            val rowH = size.height / rows
            for (i in 0 until rows) {
                drawLine(ChartColors.Grid, Offset(0f, rowH * i + rowH / 2), Offset(size.width, rowH * i + rowH / 2), 1f)
            }
            sleep.segments.forEach { seg ->
                val (row, color) = when (seg.stage) {
                    SleepStage.Acordado -> 0 to AwakeC
                    SleepStage.Rem -> 1 to RemC
                    SleepStage.Leve, SleepStage.Dormindo, SleepStage.Desconhecido -> 2 to LightC
                    SleepStage.Profundo -> 3 to DeepC
                }
                val x0 = Duration.between(sleep.start, seg.start).toMillis() / total * size.width
                val x1 = Duration.between(sleep.start, seg.end).toMillis() / total * size.width
                if (x0 > size.width * reveal) return@forEach
                val w = ((minOf(x1, size.width * reveal)) - x0).coerceAtLeast(2f)
                drawRoundRect(
                    color, Offset(x0, row * rowH + rowH * 0.18f), Size(w, rowH * 0.64f),
                    CornerRadius(4.dp.toPx()),
                )
            }
        }
        Row {
            Text(hhmm.format(sleep.start.atZone(zone)), style = MaterialTheme.typography.labelSmall, color = ChartColors.Label)
            Spacer(Modifier.weight(1f))
            Text(hhmm.format(sleep.end.atZone(zone)), style = MaterialTheme.typography.labelSmall, color = ChartColors.Label)
        }
    }
}

@Composable
private fun StressCard(stress: Int?, hrv: Double?, hrvBase: Double?, s: HealthSummary) {
    DashCard {
        CardTitle(Icons.Filled.Psychology, "Estresse e recuperação", Color(0xFFF5A524), "pela VFC")
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(150.dp).height(86.dp), contentAlignment = Alignment.BottomCenter) {
                ArcGauge(stress ?: 0, listOf(Great, Ok, Meh, Bad), Modifier.fillMaxSize())
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stress?.toString() ?: "—", fontSize = 26.sp, fontWeight = FontWeight.Black)
                    Text(stress?.let { Scores.stressBand(it).label } ?: "sem VFC", style = MaterialTheme.typography.labelSmall,
                        color = stress?.let { levelColor(Scores.stressBand(it).level) } ?: MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Column(Modifier.padding(start = 16.dp).weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Metric("VFC", hrv?.let { "${it.toInt()} ms" + trend(it, hrvBase, lowerIsBetter = false) } ?: "—", accent = Color(0xFF7CF0B0))
                if (s.hrv7.size >= 2) Sparkline(s.hrv7.map { it.value.toFloat() }, Color(0xFF7CF0B0), Modifier.fillMaxWidth().height(28.dp))
                hrvBase?.let {
                    Text("Sua média: ${it.toInt()} ms", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Row {
            Metric("Oxigênio", s.ring.spo2?.let { "${it.toInt()}%" } ?: "—", Modifier.weight(1f), Oxygen)
            Metric("Respiração", s.respiratoryRate?.let { "${Format.oneDecimal(it)} rpm" } ?: "—", Modifier.weight(1f))
            Metric("Calorias ativas", s.ring.activeKcal?.let { Format.int(it.toLong()) } ?: "—", Modifier.weight(1f))
        }
    }
}

@Composable
private fun BodyCard(s: HealthSummary, profile: Profile?, extras: LastWeighingStore.Extras?, onWeigh: () -> Unit) {
    val body = s.body
    val history = s.weightHistory
    DashCard {
        CardTitle(Icons.Filled.MonitorWeight, "Peso e composição", Weight, body?.let { bodyLine(it) })
        if (body == null) {
            Text(
                "Nenhuma pesagem nos últimos 30 dias. Toque em Pesar agora e suba na balança.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(Format.oneDecimal(body.kg), fontSize = 40.sp, fontWeight = FontWeight.Black)
                Text(" kg", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 8.dp))
                Spacer(Modifier.weight(1f))
                HealthMath.weightDelta(history)?.let { d ->
                    val color = if (d <= 0) Great else Meh
                    Text("${Format.signedOneDecimal(d)} kg", color = color, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 8.dp))
                    Text(" em ${Duration.between(history.first().date.atStartOfDay(), history.last().date.atStartOfDay()).toDays()} dias",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 9.dp))
                }
            }
            if (history.size >= 2) {
                val first = history.first().date.toEpochDay()
                AreaChart(
                    xs = history.map { (it.date.toEpochDay() - first).toFloat() },
                    ys = history.map { it.kg.toFloat() },
                    color = Weight,
                    yMin = history.minOf { it.kg }.toFloat() - 1f,
                    yMax = history.maxOf { it.kg }.toFloat() + 1f,
                    xLabels = listOf(0f to ddMM.format(history.first().date), (history.last().date.toEpochDay() - first).toFloat() to ddMM.format(history.last().date)),
                    height = 110.dp,
                )
            }
            CompositionList(body, profile, extras?.takeIf { it.timeMillis == body.time.toEpochMilli() })
        }
        Button(
            onClick = onWeigh,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Weight.copy(alpha = 0.2f), contentColor = Color.White),
        ) {
            Icon(Icons.Filled.MonitorWeight, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Pesar agora", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun CompositionList(body: BodyReading, profile: Profile?, extras: LastWeighingStore.Extras?) {
    val male = profile?.sex != Sex.Feminino
    val age = profile?.age ?: 35
    fun ranges(list: List<BodyRanges.Range>) = list.map { Triple(it.from.toFloat(), it.to.toFloat(), levelColor(it.level).copy(alpha = 0.75f)) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        body.bodyFatPct?.let { f ->
            RangeRow("Gordura corporal", "${Format.oneDecimal(f)}%", BodyRanges.of(f, BodyRanges.fat(male, age)), f, ranges(BodyRanges.fat(male, age)))
        }
        profile?.let { p ->
            val bmi = body.kg / ((p.heightCm / 100.0) * (p.heightCm / 100.0))
            RangeRow("IMC", Format.oneDecimal(bmi), BodyRanges.of(bmi, BodyRanges.bmi()), bmi, ranges(BodyRanges.bmi()))
        }
        extras?.let { e ->
            RangeRow("Gordura visceral", Format.oneDecimal(e.visceralFat), BodyRanges.of(e.visceralFat, BodyRanges.visceral()), e.visceralFat, ranges(BodyRanges.visceral()))
        }
        body.waterKg?.let { w ->
            val pct = w / body.kg * 100
            RangeRow("Água", "${Format.oneDecimal(pct)}%", BodyRanges.of(pct, BodyRanges.water(male)), pct, ranges(BodyRanges.water(male)))
        }
        Row {
            Metric("Músculo", extras?.let { "${Format.oneDecimal(it.muscleKg)} kg" } ?: "—", Modifier.weight(1f))
            Metric("Massa magra", body.leanKg?.let { "${Format.oneDecimal(it)} kg" } ?: "—", Modifier.weight(1f))
            Metric("Ossos", body.boneKg?.let { "${Format.oneDecimal(it)} kg" } ?: "—", Modifier.weight(1f))
            Metric("TMB", body.bmrKcal?.let { Format.int(it.toLong()) } ?: "—", Modifier.weight(1f))
        }
    }
}

@Composable
private fun RangeRow(label: String, value: String, range: BodyRanges.Range, v: Double, bars: List<Triple<Float, Float, Color>>) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            Text(value, fontWeight = FontWeight.Bold)
            Text(
                "  ${range.label}",
                style = MaterialTheme.typography.labelSmall,
                color = levelColor(range.level),
                fontWeight = FontWeight.SemiBold,
            )
        }
        RangeBar(v.toFloat(), bars)
    }
}

// ── Utilidades ─────────────────────────────────────────────────────

private fun ago(t: Instant): String {
    val m = Duration.between(t, Instant.now()).toMinutes().coerceAtLeast(0)
    return when {
        m < 1 -> "instantes"
        m < 60 -> "$m min"
        else -> "${m / 60} h"
    }
}

/** Seta comparando com a média pessoal: ↑/↓ e verde quando é bom. */
private fun trend(v: Double, base: Double?, lowerIsBetter: Boolean): String {
    if (base == null || base <= 0) return ""
    val diff = (v - base) / base
    return when {
        diff > 0.03 -> " ↑"
        diff < -0.03 -> " ↓"
        else -> " ="
    }
}

private fun bodyLine(b: BodyReading): String {
    val t = b.time.atZone(zone)
    val day = if (t.toLocalDate() == LocalDate.now()) "hoje" else ddMM.format(t)
    return "$day às ${hhmm.format(t)}"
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

