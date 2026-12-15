package br.com.rumoaos5km.ui.dashboard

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
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import br.com.rumoaos5km.data.health.BodyRanges
import br.com.rumoaos5km.data.health.Format
import br.com.rumoaos5km.data.health.HealthMath
import br.com.rumoaos5km.data.health.WeightPoint
import br.com.rumoaos5km.data.scale.Profile
import br.com.rumoaos5km.data.scale.ProfileStore
import br.com.rumoaos5km.data.scale.Sex
import br.com.rumoaos5km.data.scale.Weighing
import br.com.rumoaos5km.data.scale.WeighingStore
import br.com.rumoaos5km.ui.charts.AreaChart
import br.com.rumoaos5km.ui.charts.RangeBar
import br.com.rumoaos5km.ui.charts.Sparkline
import br.com.rumoaos5km.ui.theme.BrandBlue
import br.com.rumoaos5km.ui.theme.BrandBlueDark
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

/** Tela 1: peso e composição corporal da Mi Body Composition Scale 2, guardados no app. */
@Composable
fun DashboardScreen(
    onOpenExercises: () -> Unit,
    onWeigh: () -> Unit = {},
) {
    val context = LocalContext.current
    val store = remember { WeighingStore(context.applicationContext) }
    val profileStore = remember { ProfileStore(context) }
    var reload by remember { mutableIntStateOf(0) }
    // Só lê um arquivo do próprio app: barato, pode reler sempre que a tela volta.
    LifecycleResumeEffect(Unit) {
        reload++
        onPauseOrDispose { }
    }
    val all = remember(reload) { store.all() }
    val profile = remember(reload) { profileStore.profile() }
    val latest = all.lastOrNull()
    val recent = all.filter { Duration.between(it.time, Instant.now()).toDays() <= 90 }
    val daily = HealthMath.dailyWeights(recent.map { it.time to it.kg }, zone)

    val date = LocalDate.now()
    val dateLabel = date.dayOfWeek.getDisplayName(TextStyle.FULL, ptBR).replaceFirstChar { it.titlecase(ptBR) } +
        ", " + date.format(DateTimeFormatter.ofPattern("d 'de' MMMM", ptBR))

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column {
            Text(dateLabel, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Hoje", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
        }

        HeroCard(latest, daily, onWeigh)
        if (latest == null) {
            WelcomeCard(profile == null)
        } else {
            if (daily.size >= 2) WeightChartCard(daily)
            latest.composition?.let { CompositionCard(latest, all, profile) }
                ?: NoCompositionCard(profile == null)
            HistoryCard(all.takeLast(6).reversed())
        }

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
                    Text("Ver na aba Exercícios", fontWeight = FontWeight.Bold)
                }
                Icon(Icons.Filled.ChevronRight, contentDescription = null)
            }
        }
    }
}

// ── Blocos ──────────────────────────────────────────────────────────

@Composable
private fun DashCard(brush: Brush? = null, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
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

/** Variação do peso nos últimos `days` dias (compara com a pesagem mais antiga dentro da janela). */
private fun deltaOver(daily: List<WeightPoint>, days: Long): Double? {
    val from = LocalDate.now().minusDays(days)
    return HealthMath.weightDelta(daily.filter { !it.date.isBefore(from) })
}

@Composable
private fun HeroCard(latest: Weighing?, daily: List<WeightPoint>, onWeigh: () -> Unit) {
    DashCard(brush = Brush.linearGradient(listOf(BrandBlueDark, Color(0xFF101A3A), Color(0xFF0D0F14)))) {
        Text("PESO", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(latest?.let { Format.oneDecimal(it.kg) } ?: "—", fontSize = 56.sp, fontWeight = FontWeight.Black)
            Text(" kg", fontSize = 20.sp, color = Color.White.copy(alpha = 0.7f), modifier = Modifier.padding(bottom = 12.dp))
        }
        if (latest != null) {
            Text(whenLabel(latest.time), style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.75f))
            Row {
                listOf(7L to "7 dias", 30L to "30 dias", 90L to "90 dias").forEach { (d, label) ->
                    val delta = deltaOver(daily, d)
                    Metric(
                        label,
                        delta?.let { "${Format.signedOneDecimal(it)} kg" } ?: "—",
                        Modifier.weight(1f),
                        delta?.let { if (it <= 0) Great else Meh },
                    )
                }
            }
        }
        Button(
            onClick = onWeigh,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = BrandBlueDark),
        ) {
            Icon(Icons.Filled.MonitorWeight, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text("Pesar agora", fontWeight = FontWeight.Black)
        }
    }
}

@Composable
private fun WelcomeCard(needsProfile: Boolean) {
    DashCard {
        CardTitle(Icons.Filled.MonitorWeight, "Primeira pesagem", Weight)
        Text(
            "Toque em Pesar agora e suba descalço na Mi Body Composition Scale 2. O app lê a balança pelo Bluetooth " +
                "só durante a pesagem e guarda o resultado aqui, no celular.",
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (needsProfile) {
            Text(
                "Antes, preencha altura, ano de nascimento e sexo em Configurações para ver gordura, músculo e o resto.",
                style = MaterialTheme.typography.bodySmall, color = Meh,
            )
        }
    }
}

@Composable
private fun WeightChartCard(daily: List<WeightPoint>) {
    val first = daily.first().date.toEpochDay()
    val span = (daily.last().date.toEpochDay() - first).toFloat()
    DashCard {
        CardTitle(Icons.Filled.ShowChart, "Evolução do peso", Weight, "${daily.size} pesagens")
        AreaChart(
            xs = daily.map { (it.date.toEpochDay() - first).toFloat() },
            ys = daily.map { it.kg.toFloat() },
            color = Weight,
            yMin = daily.minOf { it.kg }.toFloat() - 1f,
            yMax = daily.maxOf { it.kg }.toFloat() + 1f,
            xLabels = listOf(0f to ddMM.format(daily.first().date), span to ddMM.format(daily.last().date)),
            height = 150.dp,
        )
        Row {
            Metric("Mínimo", "${Format.oneDecimal(daily.minOf { it.kg })} kg", Modifier.weight(1f), Great)
            Metric("Máximo", "${Format.oneDecimal(daily.maxOf { it.kg })} kg", Modifier.weight(1f), Meh)
            Metric("Média", "${Format.oneDecimal(daily.map { it.kg }.average())} kg", Modifier.weight(1f))
        }
    }
}

@Composable
private fun CompositionCard(latest: Weighing, all: List<Weighing>, profile: Profile?) {
    val c = latest.composition ?: return
    val male = profile?.sex != Sex.Feminino
    val age = profile?.age ?: 35
    fun bars(list: List<BodyRanges.Range>) = list.map { Triple(it.from.toFloat(), it.to.toFloat(), levelColor(it.level).copy(alpha = 0.75f)) }
    val withComp = all.filter { it.composition != null }.takeLast(14)

    DashCard {
        CardTitle(Icons.Filled.PieChart, "Composição corporal", BrandBlue, whenLabel(latest.time))
        RangeRow("Gordura corporal", "${Format.oneDecimal(c.bodyFatPct)}%", c.bodyFatPct, BodyRanges.fat(male, age), ::bars)
        RangeRow("IMC", Format.oneDecimal(c.bmi), c.bmi, BodyRanges.bmi(), ::bars)
        RangeRow("Gordura visceral", Format.oneDecimal(c.visceralFat), c.visceralFat, BodyRanges.visceral(), ::bars)
        RangeRow("Água", "${Format.oneDecimal(c.waterPct)}%", c.waterPct, BodyRanges.water(male), ::bars)
        Row {
            Metric("Músculo", "${Format.oneDecimal(c.muscleKg)} kg", Modifier.weight(1f), Great)
            Metric("Massa magra", "${Format.oneDecimal(c.leanKg)} kg", Modifier.weight(1f))
            Metric("Ossos", "${Format.oneDecimal(c.boneKg)} kg", Modifier.weight(1f))
            Metric("TMB", Format.int(c.bmrKcal.toLong()), Modifier.weight(1f))
        }
        if (withComp.size >= 2) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Trend("Gordura", withComp.map { it.composition!!.bodyFatPct.toFloat() }, Meh, Modifier.weight(1f))
                Trend("Músculo", withComp.map { it.composition!!.muscleKg.toFloat() }, Great, Modifier.weight(1f))
            }
        }
        Text(
            "Calculado pelo app com peso e impedância da balança. Pode diferir um pouco do Zepp Life.",
            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun Trend(label: String, values: List<Float>, color: Color, modifier: Modifier) {
    Column(modifier) {
        Text("$label · últimas ${values.size}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Sparkline(values, color, Modifier.fillMaxWidth().height(32.dp))
    }
}

@Composable
private fun NoCompositionCard(needsProfile: Boolean) {
    DashCard {
        CardTitle(Icons.Filled.PieChart, "Composição corporal", BrandBlue)
        Text(
            if (needsProfile) "Preencha seu perfil em Configurações e pese de novo para ver gordura, músculo, água e ossos."
            else "A última pesagem não mediu a impedância. Suba descalço, com os pés secos, e fique parado até o fim.",
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun RangeRow(
    label: String,
    value: String,
    v: Double,
    ranges: List<BodyRanges.Range>,
    bars: (List<BodyRanges.Range>) -> List<Triple<Float, Float, Color>>,
) {
    val range = BodyRanges.of(v, ranges)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            Text(value, fontWeight = FontWeight.Bold)
            Text("  ${range.label}", style = MaterialTheme.typography.labelSmall, color = levelColor(range.level), fontWeight = FontWeight.SemiBold)
        }
        RangeBar(v.toFloat(), bars(ranges))
    }
}

@Composable
private fun HistoryCard(items: List<Weighing>) {
    DashCard {
        CardTitle(Icons.Filled.History, "Últimas pesagens", Weight)
        items.forEachIndexed { i, w ->
            val prev = items.getOrNull(i + 1)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(whenLabel(w.time), style = MaterialTheme.typography.bodyMedium)
                    w.composition?.let {
                        Text(
                            "Gordura ${Format.oneDecimal(it.bodyFatPct)}% · Músculo ${Format.oneDecimal(it.muscleKg)} kg",
                            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Text("${Format.oneDecimal(w.kg)} kg", fontWeight = FontWeight.Bold)
                prev?.let {
                    val d = w.kg - it.kg
                    Text(
                        "  ${Format.signedOneDecimal(d)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (d <= 0) Great else Meh,
                        modifier = Modifier.width(44.dp),
                    )
                } ?: Spacer(Modifier.width(44.dp))
            }
        }
    }
}

private fun whenLabel(t: Instant): String {
    val z = t.atZone(zone)
    val d = z.toLocalDate()
    val day = when (d) {
        LocalDate.now() -> "Hoje"
        LocalDate.now().minusDays(1) -> "Ontem"
        else -> ddMM.format(z)
    }
    return "$day às ${hhmm.format(z)}"
}
