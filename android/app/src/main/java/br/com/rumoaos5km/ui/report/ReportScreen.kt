@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)

package br.com.rumoaos5km.ui.report

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingFlat
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.rumoaos5km.data.catalog.ExerciseCatalog
import br.com.rumoaos5km.data.catalog.Muscle
import br.com.rumoaos5km.data.model.SessionEntry
import br.com.rumoaos5km.data.model.SetType
import br.com.rumoaos5km.data.model.WorkoutSession
import br.com.rumoaos5km.data.store.AppRepository
import br.com.rumoaos5km.domain.Calories
import br.com.rumoaos5km.domain.PersonalRecord
import br.com.rumoaos5km.domain.SessionSummary
import br.com.rumoaos5km.domain.Stats
import br.com.rumoaos5km.ui.components.EmptyState
import br.com.rumoaos5km.ui.components.PrimaryButton
import br.com.rumoaos5km.ui.components.SecondaryButton
import br.com.rumoaos5km.ui.components.SectionTitle
import br.com.rumoaos5km.ui.components.SegmentedTabs
import br.com.rumoaos5km.ui.components.StatTile
import br.com.rumoaos5km.ui.components.Tag
import br.com.rumoaos5km.ui.components.TopBarBack
import br.com.rumoaos5km.ui.muscle.MuscleMap
import br.com.rumoaos5km.ui.theme.BrandBlue
import br.com.rumoaos5km.ui.theme.BrandBlueLight
import br.com.rumoaos5km.ui.theme.Ember
import br.com.rumoaos5km.ui.theme.EmberText
import br.com.rumoaos5km.ui.theme.Ice
import br.com.rumoaos5km.ui.theme.MidnightNavy
import br.com.rumoaos5km.ui.theme.NumberStyles
import br.com.rumoaos5km.ui.theme.PoppyRed
import br.com.rumoaos5km.ui.theme.Spacing
import br.com.rumoaos5km.ui.theme.Success
import br.com.rumoaos5km.ui.theme.TextSecondary
import br.com.rumoaos5km.ui.theme.TextTertiary
import br.com.rumoaos5km.ui.theme.Warning
import br.com.rumoaos5km.ui.theme.workoutColor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/** Relatório final do treino, com vários layouts e compartilhamento como imagem. */
@Composable
fun ReportScreen(sessionId: String, onBack: () -> Unit, onOpenExercise: (id: String) -> Unit) {
    val sessions by AppRepository.sessions.collectAsStateWithLifecycle()
    val session = remember(sessions, sessionId) { sessions.firstOrNull { it.id == sessionId } }
    if (session == null) {
        NotFound(onBack)
    } else {
        ReportContent(session, sessions, onBack, onOpenExercise)
    }
}

@Composable
private fun NotFound(onBack: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        TopBarBack(title = "Relatório", onBack = onBack)
        EmptyState(
            icon = Icons.Outlined.ErrorOutline,
            title = "Treino não encontrado",
            message = "Este treino pode ter sido excluído do histórico.",
            actionLabel = "Voltar",
            onAction = onBack,
        )
    }
}

@Composable
private fun ReportContent(
    session: WorkoutSession,
    sessions: List<WorkoutSession>,
    onBack: () -> Unit,
    onOpenExercise: (String) -> Unit,
) {
    val workouts by AppRepository.workouts.collectAsStateWithLifecycle()
    val profile by AppRepository.profile.collectAsStateWithLifecycle()

    val summary = remember(session, sessions) { Stats.summary(session, sessions) }
    val previous = remember(session, sessions) {
        session.workoutId?.let { wid ->
            sessions.filter { it.id != session.id && it.workoutId == wid && it.start.isBefore(session.start) }
                .maxByOrNull { it.start }
        }
    }
    val change = remember(session, sessions) { Stats.volumeChangeVsLast(session, sessions) }
    val intensity = remember(session) { Stats.normalized(Stats.muscleLoad(listOf(session))) }
    val workout = session.workoutId?.let { id -> workouts.firstOrNull { it.id == id } }
    val accent = workout?.let { workoutColor(it.colorIndex) } ?: BrandBlue
    val date = localDateOf(session.start)
    // Mesma cadeia usada no cálculo das calorias (Calories.estimate): o peso mostrado é o peso da conta.
    val weightUsed: Double = session.bodyWeightKg ?: profile.weightKg ?: Calories.DEFAULT_WEIGHT_KG
    val weightKnown = session.bodyWeightKg != null || profile.weightKg != null
    val recordIds = remember(summary) { summary.records.map { it.exerciseId }.toSet() }

    val snackbar = remember { SnackbarHostState() }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            TopBarBack(
                title = "Treino concluído",
                onBack = onBack,
                subtitle = "${formatLongDate(date)} · ${formatHour(session.start)}",
            )
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = Spacing.screen),
                verticalArrangement = Arrangement.spacedBy(Spacing.lg),
            ) {
                Spacer(Modifier.height(Spacing.xs))
                HeroHeader(session.name, accent, summary, workout == null)
                CaloriesCard(summary, weightUsed, weightKnown)
                NumbersGrid(summary)
                if (session.workoutId != null) ComparisonCard(change, previous)
                RecordsSection(summary.records)
                ShareSection(session, summary, accent, snackbar)
                MuscleSection(intensity)
                ExercisesSection(session.entries, recordIds, onOpenExercise)
                if (session.notes.isNotBlank()) {
                    Column {
                        SectionTitle("Notas do treino")
                        Text(session.notes, style = MaterialTheme.typography.bodyLarge)
                    }
                }
                Spacer(Modifier.height(Spacing.xl))
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(Spacing.md))
    }
}

// ---------------------------------------------------------------- Contagem animada

/** Valor que sobe de 0 até [target] (~0,9 s) na primeira exibição: o número "conta" até o resultado. */
@Composable
private fun countUp(target: Double, durationMs: Int = 900): Double {
    val safe = if (target.isFinite()) target.coerceAtLeast(0.0) else 0.0
    val anim = remember { Animatable(0f) }
    LaunchedEffect(safe) {
        anim.animateTo(safe.toFloat(), tween(durationMs, easing = FastOutSlowInEasing))
    }
    return anim.value.toDouble()
}

// ---------------------------------------------------------------- Cabeçalho

@Composable
private fun HeroHeader(name: String, accent: Color, summary: SessionSummary, free: Boolean) {
    val trophy = remember { Animatable(0.6f) }
    LaunchedEffect(Unit) {
        trophy.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .drawBehind {
                    drawRect(
                        Brush.radialGradient(
                            colors = listOf(MidnightNavy, MidnightNavy.copy(alpha = 0f)),
                            center = Offset(size.width, 0f),
                            radius = size.maxDimension,
                        ),
                    )
                }
                .padding(Spacing.lg),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Box(Modifier.width(32.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(accent))
                    Text(
                        name,
                        style = MaterialTheme.typography.headlineMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = Spacing.sm).semantics { heading() },
                    )
                    Text(
                        buildString {
                            append(if (summary.exercises == 1) "1 exercício" else "${summary.exercises} exercícios")
                            if (free) append(" · Treino livre")
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        modifier = Modifier.padding(top = Spacing.xs),
                    )
                }
                Box(
                    Modifier
                        .size(64.dp)
                        .scale(trophy.value)
                        .clip(CircleShape)
                        .background(if (summary.records.isNotEmpty()) PoppyRed else MaterialTheme.colorScheme.secondaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (summary.records.isNotEmpty()) Icons.Filled.EmojiEvents else Icons.Filled.FitnessCenter,
                        contentDescription = if (summary.records.isNotEmpty()) "Treino com recorde" else null,
                        tint = if (summary.records.isNotEmpty()) MaterialTheme.colorScheme.onTertiary else Ice,
                        modifier = Modifier.size(32.dp),
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Calorias

@Composable
private fun CaloriesCard(summary: SessionSummary, weightUsed: Double, weightKnown: Boolean) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val animated = countUp(summary.kcal)
    val r = Calories.range(animated)
    val text = if (summary.kcal <= 0.0 || !summary.kcal.isFinite()) "—" else if (r.last <= 0) "0–0" else "${r.first}–${r.last}"
    val finalText = Calories.formatRange(summary.kcal)
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(Spacing.md)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, tint = EmberText, modifier = Modifier.size(20.dp))
                Text(
                    "CALORIAS · ESTIMATIVA",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmberText,
                    modifier = Modifier.padding(start = Spacing.xs),
                )
            }
            Column(
                Modifier
                    .padding(top = Spacing.sm)
                    .semantics(mergeDescendants = true) { contentDescription = "Calorias estimadas: $finalText" },
            ) {
                Text(
                    text,
                    style = if (text.length > 7) NumberStyles.Hero.copy(fontSize = 40.sp, lineHeight = 44.sp) else NumberStyles.Hero,
                    color = PoppyRed,
                    maxLines = 1,
                )
                Text("kcal gastas (faixa estimada)", style = NumberStyles.UnitLabel, color = TextSecondary)
            }
            if (!weightKnown) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = Spacing.sm),
                ) {
                    Icon(Icons.Outlined.Info, contentDescription = null, tint = Warning, modifier = Modifier.size(18.dp))
                    Text(
                        "Informe seu peso no Perfil para uma estimativa melhor. Usamos ${Stats.formatKg(Calories.DEFAULT_WEIGHT_KG)} kg.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        modifier = Modifier.padding(start = Spacing.xs),
                    )
                }
            }
            TextButton(onClick = { expanded = !expanded }, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Como calculamos", color = BrandBlueLight, style = MaterialTheme.typography.labelLarge)
                Icon(
                    if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) "Recolher explicação" else "Mostrar explicação",
                    tint = BrandBlueLight,
                )
            }
            AnimatedVisibility(visible = expanded, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
                val kg = weightUsed
                Text(
                    "Usamos o MET (equivalente metabólico) de cada exercício, do Compendium of Physical Activities: " +
                        "MET × peso (kg) × tempo de treino (horas). Neste treino: ${Stats.formatKg(kg)} kg e " +
                        "${Stats.formatDuration(summary.durationSec)}. Exercícios de cardio com tempo usam o próprio MET; " +
                        "o resto do treino, a média das séries.\n\n" +
                        "É uma estimativa: o gasto real muda com a intensidade, o descanso e o seu corpo. " +
                        "Por isso mostramos uma faixa (cerca de 12% para cada lado), nunca um número exato.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
            }
        }
    }
}

// ---------------------------------------------------------------- Números

@Composable
private fun NumbersGrid(summary: SessionSummary) {
    val dur = countUp(summary.durationSec.toDouble())
    val sets = countUp(summary.sets.toDouble())
    val reps = countUp(summary.reps.toDouble())
    val vol = countUp(summary.volumeKg)
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.list)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.list)) {
            StatTile(
                label = "Duração",
                value = Stats.formatDuration(dur.roundToLong()),
                icon = Icons.Filled.Timer,
                modifier = Modifier.weight(1f),
            )
            StatTile(
                label = "Volume",
                value = formatVolumeNumber(vol),
                unit = "kg",
                icon = Icons.Filled.FitnessCenter,
                modifier = Modifier.weight(1f),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.list)) {
            StatTile(
                label = "Séries",
                value = formatInt(sets.roundToLong()),
                icon = Icons.Filled.Layers,
                modifier = Modifier.weight(1f),
            )
            StatTile(
                label = "Repetições",
                value = formatInt(reps.roundToLong()),
                icon = Icons.Filled.Repeat,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

// ---------------------------------------------------------------- Comparação

@Composable
private fun ComparisonCard(change: Double?, previous: WorkoutSession?) {
    val (icon, tint, title) = when {
        previous == null -> Triple(Icons.AutoMirrored.Filled.TrendingFlat, Ice, "Primeira vez com este treino")
        change == null -> Triple(Icons.AutoMirrored.Filled.TrendingFlat, Ice, "Sem carga para comparar")
        change > 0.005 -> Triple(Icons.AutoMirrored.Filled.TrendingUp, Success, "${formatPercentChange(change)} de volume vs. a última vez")
        change < -0.005 -> Triple(Icons.AutoMirrored.Filled.TrendingDown, TextSecondary, "${formatPercentChange(change)} de volume vs. a última vez")
        else -> Triple(Icons.AutoMirrored.Filled.TrendingFlat, Ice, "Mesmo volume da última vez")
    }
    val sub = when {
        previous == null -> "Na próxima vez, mostramos aqui a comparação de volume."
        change == null -> "A última vez (${formatShortDate(localDateOf(previous.start))}) não teve séries com carga."
        else -> {
            val prevVol = quickStats(previous).volumeKg
            "Última vez: ${formatShortDate(localDateOf(previous.start))} · ${formatVolumeNumber(prevVol)} kg"
        }
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
    ) {
        Row(Modifier.padding(Spacing.md), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(28.dp))
            Column(Modifier.padding(start = Spacing.md)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(sub, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
        }
    }
}

// ---------------------------------------------------------------- Recordes

@Composable
private fun RecordsSection(records: List<PersonalRecord>) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        SectionTitle(if (records.isEmpty()) "Recordes" else "Recordes (${records.size})")
        if (records.isEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    "Nenhum recorde hoje, e tudo bem: consistência vale mais que recorde. Cada treino conta.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    modifier = Modifier.padding(Spacing.md),
                )
            }
        } else {
            records.forEach { rec ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
                ) {
                    Row(Modifier.padding(Spacing.md), verticalAlignment = Alignment.CenterVertically) {
                        Tag("PR", color = Ember, icon = Icons.Filled.EmojiEvents)
                        Column(Modifier.weight(1f).padding(start = Spacing.md)) {
                            Text(
                                exerciseName(rec.exerciseId),
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                buildString {
                                    append(rec.kind.label).append(": ").append(formatRecordValue(rec.kind, rec.value))
                                    rec.previous?.let { append(" (antes ").append(formatRecordValue(rec.kind, it)).append(")") }
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                            )
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Compartilhar

@Composable
private fun ShareSection(
    session: WorkoutSession,
    summary: SessionSummary,
    accent: Color,
    snackbar: SnackbarHostState,
) {
    var layoutIndex by rememberSaveable { mutableStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    val layout = ShareLayout.entries[layoutIndex.coerceIn(0, ShareLayout.entries.size - 1)]
    val layer = rememberGraphicsLayer()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val data = remember(session, summary, accent) { shareData(session, summary, accent) }
    val baseName = "fullsterkur-${localDateOf(session.start)}-${layout.fileKey}"

    fun export(save: Boolean) {
        if (busy) return
        scope.launch {
            busy = true
            try {
                val bmp = captureLayer(layer)
                if (save && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    saveToGallery(context, bmp, baseName)
                    snackbar.showSnackbar("Imagem salva em Imagens › Fullsterkur")
                } else {
                    sharePng(context, bmp, baseName)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                snackbar.showSnackbar(
                    if (save) "Não foi possível salvar a imagem. Tente de novo." else "Não foi possível compartilhar a imagem. Tente de novo.",
                )
            } finally {
                busy = false
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
        SectionTitle("Compartilhar")
        SegmentedTabs(
            options = ShareLayout.entries.map { it.label },
            selectedIndex = layoutIndex,
            onSelect = { layoutIndex = it },
        )
        Text(
            layout.hint,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            modifier = Modifier.fillMaxWidth(),
        )
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            ShareCardPreview(layout = layout, data = data, layer = layer)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), modifier = Modifier.fillMaxWidth()) {
            PrimaryButton(
                text = if (busy) "Gerando…" else "Compartilhar",
                onClick = { export(save = false) },
                icon = Icons.Filled.Share,
                enabled = !busy,
                modifier = Modifier.weight(1f),
            )
            if (canSaveToGallery) {
                SecondaryButton(
                    text = "Salvar",
                    onClick = { export(save = true) },
                    icon = Icons.Filled.Download,
                    enabled = !busy,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

private fun shareData(session: WorkoutSession, summary: SessionSummary, accent: Color): ShareData {
    val r = Calories.range(summary.kcal)
    val hasVolume = summary.volumeKg > 0.0
    return ShareData(
        name = session.name,
        date = formatCardDate(localDateOf(session.start)),
        duration = Stats.formatDuration(summary.durationSec),
        kcal = if (r.last <= 0) "—" else "${r.first}–${r.last}",
        thirdLabel = if (hasVolume) "VOLUME" else "REPETIÇÕES",
        thirdValue = if (hasVolume) formatVolumeNumber(summary.volumeKg) else formatInt(summary.reps.toLong()),
        thirdUnit = if (hasVolume) "kg" else "reps",
        sets = summary.sets,
        exercises = summary.exercises,
        records = summary.records.size,
        accent = accent,
        highlights = session.entries.mapNotNull { e ->
            bestSet(e.sets)?.let { "${exerciseName(e.exerciseId)} · ${formatSet(it)}" }
        }.take(3),
    )
}

// ---------------------------------------------------------------- Músculos

@Composable
private fun MuscleSection(intensity: Map<Muscle, Float>) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        SectionTitle("Músculos do dia")
        if (intensity.isEmpty()) {
            Text(
                "Os exercícios deste treino não têm músculos cadastrados.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
            )
        } else {
            MuscleMap(intensity = intensity, modifier = Modifier.fillMaxWidth(), showLegend = true)
            val top = intensity.entries.sortedByDescending { it.value }.take(8)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                top.forEach { (m, v) ->
                    Tag("${m.label} · ${(v * 100).roundToInt()}%", color = if (v >= 0.999f) Ember else Ice)
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Exercícios

@Composable
private fun ExercisesSection(entries: List<SessionEntry>, recordIds: Set<String>, onOpenExercise: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        SectionTitle("Exercícios")
        entries.forEach { entry ->
            val exists = ExerciseCatalog.byId(entry.exerciseId) != null
            val body: @Composable () -> Unit = {
                Column(Modifier.padding(Spacing.md)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            exerciseName(entry.exerciseId),
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (entry.exerciseId in recordIds) {
                            Tag("PR", color = Ember, icon = Icons.Filled.EmojiEvents, modifier = Modifier.padding(start = Spacing.sm))
                        }
                        if (exists) {
                            Icon(
                                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = TextTertiary,
                            )
                        }
                    }
                    entry.sets.forEachIndexed { i, s ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = Spacing.sm),
                        ) {
                            Text(
                                "${i + 1}",
                                style = NumberStyles.Inline,
                                color = TextTertiary,
                                modifier = Modifier.width(28.dp),
                            )
                            Text(formatSet(s), style = NumberStyles.Inline, modifier = Modifier.weight(1f))
                            setTypeLabel(s.type)?.let { label ->
                                Tag(label, color = if (s.type == SetType.AQUECIMENTO) Warning else Ice)
                            }
                        }
                    }
                }
            }
            val colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            if (exists) {
                Card(
                    onClick = { onOpenExercise(entry.exerciseId) },
                    colors = colors,
                    modifier = Modifier.fillMaxWidth(),
                ) { body() }
            } else {
                Card(colors = colors, modifier = Modifier.fillMaxWidth()) { body() }
            }
        }
    }
}
