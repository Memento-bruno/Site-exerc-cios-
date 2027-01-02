@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)

package br.com.rumoaos5km.ui.library

import br.com.rumoaos5km.kmp.format
import androidx.compose.foundation.border
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.rumoaos5km.data.catalog.Exercise
import br.com.rumoaos5km.data.catalog.ExerciseCatalog
import br.com.rumoaos5km.data.catalog.Tracking
import br.com.rumoaos5km.data.model.LoggedSet
import br.com.rumoaos5km.data.model.SetType
import br.com.rumoaos5km.data.model.Workout
import br.com.rumoaos5km.data.model.WorkoutSession
import br.com.rumoaos5km.data.store.AppRepository
import br.com.rumoaos5km.domain.Stats
import br.com.rumoaos5km.motion.library.MotionLibrary
import br.com.rumoaos5km.ui.motion.ExerciseAnimation
import br.com.rumoaos5km.ui.components.ConfirmDialog
import br.com.rumoaos5km.ui.components.EmptyState
import br.com.rumoaos5km.ui.components.PrimaryButton
import br.com.rumoaos5km.ui.components.SecondaryButton
import br.com.rumoaos5km.ui.components.SegmentedTabs
import br.com.rumoaos5km.ui.components.StatTile
import br.com.rumoaos5km.ui.components.Tag
import br.com.rumoaos5km.ui.components.TopBarBack
import br.com.rumoaos5km.ui.components.levelColor
import br.com.rumoaos5km.ui.muscle.MuscleMap
import br.com.rumoaos5km.ui.muscle.MuscleThumb
import br.com.rumoaos5km.ui.muscle.forExercise
import br.com.rumoaos5km.ui.builder.BuilderLogic
import br.com.rumoaos5km.ui.theme.Black
import br.com.rumoaos5km.ui.theme.BrandBlue
import br.com.rumoaos5km.ui.theme.CardBg
import br.com.rumoaos5km.ui.theme.Ember
import br.com.rumoaos5km.ui.theme.Ice
import br.com.rumoaos5km.ui.theme.OutlineColor
import br.com.rumoaos5km.ui.theme.PalePine
import br.com.rumoaos5km.ui.theme.PowderBlue
import br.com.rumoaos5km.ui.theme.Spacing
import br.com.rumoaos5km.ui.theme.TextPrimary
import br.com.rumoaos5km.ui.theme.TextSecondary
import br.com.rumoaos5km.ui.theme.TextTertiary
import br.com.rumoaos5km.ui.theme.Warning
import br.com.rumoaos5km.ui.theme.categoryColor
import br.com.rumoaos5km.ui.theme.sportColor
import br.com.rumoaos5km.ui.theme.workoutColor
import br.com.rumoaos5km.kmp.ZoneId
import br.com.rumoaos5km.kmp.DateTimeFormatter
import br.com.rumoaos5km.kmp.Locale

private enum class DetailTab(val label: String) { DICAS("Dicas"), HISTORICO("Histórico") }

/**
 * Ação do rodapé quando o detalhe é aberto de dentro do seletor de exercícios (montando um treino).
 * [selected] = o exercício já está na seleção; [onToggle] põe ou tira da seleção.
 * [swap] = modo "Trocar": o botão escolhe este exercício na hora.
 */
data class DetailPickAction(
    val selected: Boolean,
    val onToggle: () -> Unit,
    val swap: Boolean = false,
)

/**
 * Detalhe do exercício: animação do movimento, instruções, músculos, variações e histórico.
 * Com [pickAction], o rodapé seleciona o exercício para o treino que está sendo montado
 * em vez de abrir a lista de treinos salvos.
 */
@Composable
fun ExerciseDetailScreen(
    exerciseId: String,
    onBack: () -> Unit,
    onOpenExercise: (id: String) -> Unit,
    pickAction: DetailPickAction? = null,
) {
    val customs by AppRepository.customExercises.collectAsStateWithLifecycle()
    val exercise = remember(exerciseId, customs) { ExerciseCatalog.byId(exerciseId) }
    if (exercise == null) {
        Column(Modifier.fillMaxSize()) {
            TopBarBack(title = "Exercício", onBack = onBack)
            EmptyState(
                icon = Icons.Filled.SearchOff,
                title = "Exercício não encontrado",
                message = "Ele pode ter sido apagado. Volte e escolha outro na biblioteca.",
                actionLabel = "Voltar",
                onAction = onBack,
            )
        }
        return
    }
    ExerciseDetailContent(exercise, onBack, onOpenExercise, pickAction)
}

@Composable
private fun ExerciseDetailContent(
    ex: Exercise,
    onBack: () -> Unit,
    onOpenExercise: (id: String) -> Unit,
    pickAction: DetailPickAction?,
) {
    val profile by AppRepository.profile.collectAsStateWithLifecycle()
    val sessions by AppRepository.sessions.collectAsStateWithLifecycle()
    val workouts by AppRepository.workouts.collectAsStateWithLifecycle()
    val gym = profile.availableEquipment

    val intensity = remember(ex.id) { forExercise(ex.primary, ex.secondary) }
    val variations = remember(ex.id) { ExerciseCatalog.variationsOf(ex.id).take(12) }
    val alternatives = remember(ex.id, gym) {
        val ids = variations.map { it.id }.toSet()
        ExerciseCatalog.alternativesFor(ex.id, limit = 12, available = gym).filter { it.id !in ids }
    }
    val history = remember(ex.id, sessions) {
        AppRepository.historyFor(ex.id)
            .map { (s, sets) -> s to sets.filter { it.done } }
            .filter { it.second.isNotEmpty() }
    }
    val breathing = remember(ex.id) { ex.tips.filter { isBreathingTip(it) } }
    val otherTips = remember(ex.id) { ex.tips.filterNot { isBreathingTip(it) } }

    // Só aparecem as abas que têm conteúdo (o histórico sempre aparece, com o vazio explicado).
    val tabs = remember(ex.id) {
        buildList {
            if (otherTips.isNotEmpty() || ex.mistakes.isNotEmpty()) add(DetailTab.DICAS)
            add(DetailTab.HISTORICO)
        }
    }
    var tabIndex by rememberSaveable(ex.id) { mutableIntStateOf(0) }
    var showInstructions by rememberSaveable(ex.id) { mutableStateOf(false) }
    val hasMotion = remember(ex.id) { MotionLibrary.has(ex.id) }
    val hasInstructions = ex.steps.isNotEmpty() || breathing.isNotEmpty()
    val tab = tabs.getOrElse(tabIndex) { tabs.first() }

    var confirmDelete by remember { mutableStateOf(false) }
    var showAddSheet by remember { mutableStateOf(false) }
    var snackMessage by remember { mutableStateOf<String?>(null) }
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(snackMessage) {
        val m = snackMessage ?: return@LaunchedEffect
        snackbar.showSnackbar(m)
        snackMessage = null
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            TopBarBack(
                title = ex.sport?.let { "Drill de ${it.label.lowercase()}" } ?: ex.category.label,
                onBack = onBack,
                actions = {
                    if (ex.custom) {
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Apagar exercício")
                        }
                    }
                },
            )
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
            ) {
                // Animação do movimento em destaque (sem animação: mapa muscular).
                ExerciseAnimation(ex, Modifier.padding(horizontal = Spacing.screen))

                // Instruções em texto, fechadas por padrão.
                if (hasInstructions) {
                    InstructionsToggle(
                        expanded = showInstructions,
                        onToggle = { showInstructions = !showInstructions },
                        modifier = Modifier.padding(horizontal = Spacing.screen, vertical = Spacing.sm),
                    )
                    AnimatedVisibility(
                        visible = showInstructions,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut(),
                    ) {
                        Column(Modifier.padding(horizontal = Spacing.screen).padding(bottom = Spacing.sm)) {
                            HowTo(ex.steps, breathing)
                        }
                    }
                }

                // Nome grande e a ficha: nível, tipo e aparelho.
                Text(
                    ex.name,
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary,
                    modifier = Modifier
                        .padding(horizontal = Spacing.screen)
                        .padding(top = Spacing.md)
                        .semantics { heading() },
                )
                FactsGrid(ex, Modifier.padding(horizontal = Spacing.screen, vertical = Spacing.md))
                FlowRow(
                    modifier = Modifier.padding(horizontal = Spacing.screen).padding(bottom = Spacing.md),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                ) {
                    val sport = ex.sport
                    if (sport != null) Tag(if (ex.noEquipment) "Sem equipamento" else "Com equipamento")
                    ex.mechanic?.let { Tag(it.label) }
                    if (ex.unilateral) Tag("Unilateral")
                    if (ex.custom) Tag("Próprio", color = PalePine)
                }

                InfoBlock("Posições", visible = ex.sport != null && ex.sport.positions.isNotEmpty()) {
                    if (ex.positions.isEmpty()) Tag("Todas as posições", color = sportColor(ex.sport!!))
                    else ex.positions.forEach { Tag(it.label, color = sportColor(it.sport)) }
                }
                InfoBlock("Músculos principais", visible = ex.primary.isNotEmpty()) {
                    // Principal em vermelho (a mesma cor do boneco e do mapa muscular).
                    ex.primary.forEach { Tag(it.label, color = br.com.rumoaos5km.ui.theme.PoppyRed) }
                }
                InfoBlock("Músculos secundários", visible = ex.secondary.isNotEmpty()) {
                    ex.secondary.forEach { Tag(it.label, color = TextSecondary) }
                }
                InfoBlock("Equipamento", visible = ex.equipment.isNotEmpty()) {
                    ex.equipment.forEach { Tag(it.label, color = TextSecondary) }
                }

                if (tabs.size > 1) {
                    SegmentedTabs(
                        options = tabs.map { it.label },
                        selectedIndex = tabs.indexOf(tab),
                        onSelect = { tabIndex = it },
                        modifier = Modifier.padding(horizontal = Spacing.screen, vertical = Spacing.md),
                    )
                } else {
                    BlockTitle(tab.label)
                }

                Column(Modifier.padding(horizontal = Spacing.screen)) {
                    when (tab) {
                        DetailTab.DICAS -> Tips(otherTips, ex.mistakes)
                        DetailTab.HISTORICO -> HistoryPanel(ex, history)
                    }
                }

                // O mapa muscular continua na tela quando a animação ocupa o topo.
                if (hasMotion) {
                    BlockTitle("Mapa muscular")
                    Box(
                        Modifier
                            .padding(horizontal = Spacing.screen)
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.large)
                            .background(CardBg)
                            .padding(vertical = Spacing.md, horizontal = Spacing.sm),
                    ) {
                        MuscleMap(intensity, Modifier.fillMaxWidth().height(300.dp), showLegend = true)
                    }
                }

                if (variations.isNotEmpty()) {
                    BlockTitle("Variações")
                    ExerciseCarousel(variations, onOpenExercise)
                }
                if (alternatives.isNotEmpty()) {
                    BlockTitle(if (gym.isNotEmpty()) "Alternativas na sua academia" else "Alternativas")
                    Text(
                        "Mesmo músculo, outro equipamento. Útil quando o aparelho está ocupado.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        modifier = Modifier.padding(horizontal = Spacing.screen).padding(bottom = Spacing.sm),
                    )
                    ExerciseCarousel(alternatives, onOpenExercise)
                }
                Spacer(Modifier.height(Spacing.xl))
            }
            HorizontalDivider(color = OutlineColor)
            val footer = Modifier.fillMaxWidth().padding(horizontal = Spacing.screen, vertical = Spacing.md)
            when {
                pickAction == null -> PrimaryButton(
                    text = "Adicionar ao treino",
                    onClick = { showAddSheet = true },
                    icon = Icons.Filled.Add,
                    modifier = footer,
                )
                pickAction.swap -> PrimaryButton(
                    text = "Trocar por este",
                    onClick = pickAction.onToggle,
                    icon = Icons.Filled.SwapHoriz,
                    modifier = footer,
                )
                pickAction.selected -> SecondaryButton(
                    text = "Tirar do treino",
                    onClick = pickAction.onToggle,
                    icon = Icons.Filled.Close,
                    modifier = footer,
                )
                else -> PrimaryButton(
                    text = "Adicionar ao treino",
                    onClick = pickAction.onToggle,
                    icon = Icons.Filled.Add,
                    modifier = footer,
                )
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = 88.dp))
    }

    if (confirmDelete) {
        ConfirmDialog(
            title = "Apagar \"${ex.name}\"?",
            message = "Treinos e histórico que usam este exercício continuam salvos.",
            confirmLabel = "Apagar",
            onConfirm = {
                confirmDelete = false
                AppRepository.deleteCustomExercise(ex.id)
                onBack()
            },
            onDismiss = { confirmDelete = false },
            destructive = true,
        )
    }
    if (showAddSheet) {
        AddToWorkoutSheet(
            workouts = workouts,
            onDismiss = { showAddSheet = false },
            onPick = { w ->
                // Mesma regra de descanso do construtor (centralizada em BuilderLogic.newItem).
                val item = BuilderLogic.newItem(ex, profile.defaultRestSec)
                AppRepository.saveWorkout(w.copy(items = w.items + item))
                showAddSheet = false
                snackMessage = "Adicionado a ${w.name}"
            },
        )
    }
}

// ---------------------------------------------------------------- Blocos

@Composable
private fun BlockTitle(text: String) {
    br.com.rumoaos5km.ui.components.BracketLabel(
        text,
        heading = true,
        modifier = Modifier
            .padding(horizontal = Spacing.screen)
            .padding(top = Spacing.lg, bottom = Spacing.sm),
    )
}

/** Ficha em 3 células: nível (barras), tipo e aparelho. */
@Composable
private fun FactsGrid(ex: Exercise, modifier: Modifier = Modifier) {
    val eq = ex.equipment.firstOrNull { it != br.com.rumoaos5km.data.catalog.Equipment.PESO_CORPORAL } ?: ex.equipment.firstOrNull()
    Row(
        modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(CardBg)
            .padding(vertical = Spacing.md),
    ) {
        Fact("Nível", Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                br.com.rumoaos5km.ui.components.LevelBars(ex.level)
                Text(ex.level.label, style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 1)
            }
        }
        Fact("Tipo", Modifier.weight(1f)) {
            Text(ex.sport?.label ?: ex.category.label, style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
        }
        Fact("Aparelho", Modifier.weight(1f)) {
            Text(eq?.label ?: "Nenhum", style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 2,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun Fact(label: String, modifier: Modifier, content: @Composable () -> Unit) {
    Column(modifier.padding(horizontal = Spacing.md), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label.uppercase(), style = br.com.rumoaos5km.ui.theme.CapsLabel, color = TextTertiary)
        content()
    }
}

/** Título + etiquetas; não desenha nada quando não há conteúdo. */
@Composable
private fun InfoBlock(title: String, visible: Boolean, content: @Composable () -> Unit) {
    if (!visible) return
    Column(Modifier.padding(horizontal = Spacing.screen).padding(bottom = Spacing.md)) {
        br.com.rumoaos5km.ui.components.BracketLabel(title, heading = true, modifier = Modifier.padding(bottom = Spacing.sm))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) { content() }
    }
}

@Composable
private fun InstructionsToggle(expanded: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    val rotation by animateFloatAsState(if (expanded) 180f else 0f, label = "chevron")
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(CardBg)
            .clickable(
                onClickLabel = if (expanded) "Fechar instruções" else "Abrir instruções",
                role = Role.Button,
                onClick = onToggle,
            )
            .padding(horizontal = Spacing.md, vertical = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.AutoMirrored.Filled.Notes, contentDescription = null, tint = PowderBlue, modifier = Modifier.size(20.dp))
        Text(
            if (expanded) "Ocultar instruções em texto" else "Ver instruções em texto",
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimary,
            modifier = Modifier.padding(start = Spacing.sm).weight(1f),
        )
        Icon(
            Icons.Filled.KeyboardArrowDown,
            contentDescription = null,
            tint = TextSecondary,
            modifier = Modifier.rotate(rotation),
        )
    }
}

@Composable
private fun HowTo(steps: List<String>, breathing: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
        steps.forEachIndexed { i, step ->
            Row(verticalAlignment = Alignment.Top) {
                Box(
                    Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .border(1.dp, BrandBlue.copy(alpha = 0.6f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("%02d".format(i + 1), style = MaterialTheme.typography.labelMedium, color = BrandBlue)
                }
                Text(
                    step,
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextPrimary,
                    modifier = Modifier.padding(start = Spacing.md, top = 2.dp).weight(1f),
                )
            }
        }
        breathing.forEach { tip ->
            Callout(icon = Icons.Filled.Air, tint = Ice, title = "Respiração", text = tip)
        }
    }
}

@Composable
private fun Tips(tips: List<String>, mistakes: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        if (mistakes.isNotEmpty()) {
            Text(
                "Erros comuns",
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.semantics { heading() },
            )
            mistakes.forEach { BulletLine(Icons.Filled.WarningAmber, Warning, it) }
        }
        if (tips.isNotEmpty()) {
            Text(
                "Dicas de execução",
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier
                    .padding(top = if (mistakes.isNotEmpty()) Spacing.md else 0.dp)
                    .semantics { heading() },
            )
            tips.forEach { BulletLine(Icons.Filled.Lightbulb, Ice, it) }
        }
    }
}

@Composable
private fun BulletLine(icon: ImageVector, tint: Color, text: String) {
    Row(verticalAlignment = Alignment.Top) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.padding(top = 2.dp).size(20.dp))
        Text(
            text,
            style = MaterialTheme.typography.bodyLarge,
            color = TextPrimary,
            modifier = Modifier.padding(start = Spacing.sm).weight(1f),
        )
    }
}

@Composable
private fun Callout(
    icon: ImageVector,
    tint: Color,
    title: String,
    text: String,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .padding(Spacing.md),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Column(Modifier.padding(start = Spacing.sm).weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = tint)
            Text(text, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
        }
    }
}

// ---------------------------------------------------------------- Histórico

private val DateFmt: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEE, d 'de' MMM yyyy", Locale.forLanguageTag("pt-BR"))

@Composable
private fun HistoryPanel(ex: Exercise, history: List<Pair<WorkoutSession, List<LoggedSet>>>) {
    if (history.isEmpty()) {
        Text(
            "Você ainda não fez este exercício. Quando fizer, as últimas vezes aparecem aqui.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            modifier = Modifier.padding(vertical = Spacing.sm),
        )
        return
    }
    val all = remember(history) { history.flatMap { it.second }.filter { it.type != SetType.AQUECIMENTO } }
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        when (ex.tracking) {
            Tracking.REPS_PESO -> {
                val best = all.filter { (it.weightKg ?: 0.0) > 0 && (it.reps ?: 0) > 0 }
                    .maxWithOrNull(compareBy<LoggedSet>({ it.weightKg ?: 0.0 }, { it.reps ?: 0 }))
                val oneRm = all.maxOfOrNull { Stats.oneRepMax(it.weightKg ?: 0.0, it.reps ?: 0) } ?: 0.0
                StatTile(
                    label = "Melhor série",
                    value = best?.let { formatSet(it, ex.tracking) },
                    accent = Ember,
                    modifier = Modifier.weight(1f),
                )
                StatTile(
                    label = "1RM estimado",
                    value = if (oneRm > 0) Stats.formatKg(oneRm) else null,
                    unit = "kg",
                    modifier = Modifier.weight(1f),
                )
            }
            else -> {
                val best = all.maxWithOrNull(compareBy<LoggedSet>({ it.reps ?: 0 }, { it.seconds ?: 0 }, { it.distanceM ?: 0 }))
                StatTile(
                    label = "Melhor série",
                    value = best?.let { formatSet(it, ex.tracking) },
                    accent = Ember,
                    modifier = Modifier.weight(1f),
                )
                StatTile(label = "Vezes feito", value = "${history.size}", modifier = Modifier.weight(1f))
            }
        }
    }
    Text(
        "Últimas vezes",
        style = MaterialTheme.typography.titleSmall,
        modifier = Modifier.padding(top = Spacing.lg, bottom = Spacing.sm).semantics { heading() },
    )
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        history.take(5).forEach { (session, sets) ->
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .background(CardBg)
                    .padding(Spacing.md),
            ) {
                Text(
                    session.start.atZone(ZoneId.systemDefault()).format(DateFmt).replaceFirstChar { it.uppercase() },
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary,
                )
                Text(
                    session.name,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    sets.joinToString("  ·  ") { formatSet(it, ex.tracking) },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    modifier = Modifier.padding(top = Spacing.xs),
                )
            }
        }
    }
}

/** "60 × 10", "12 reps", "45 s", "1,2 km". Aquecimento ganha o prefixo "A". */
private fun formatSet(s: LoggedSet, tracking: Tracking): String {
    val body = when (tracking) {
        Tracking.REPS_PESO -> {
            val w = s.weightKg
            if (w != null && w > 0) "${Stats.formatKg(w)} × ${s.reps ?: 0}" else "${s.reps ?: 0} reps"
        }
        Tracking.REPS -> "${s.reps ?: 0} reps"
        Tracking.TEMPO -> formatSeconds(s.seconds ?: 0)
        Tracking.DISTANCIA_TEMPO -> {
            val d = s.distanceM
            val dist = when {
                d == null || d <= 0 -> null
                d >= 1000 -> String.format(Locale.forLanguageTag("pt-BR"), "%.1f km", d / 1000.0)
                else -> "$d m"
            }
            listOfNotNull(dist, s.seconds?.takeIf { it > 0 }?.let { formatSeconds(it) }).joinToString(" em ").ifEmpty { "—" }
        }
        else -> s.reps?.let { "$it reps" } ?: s.seconds?.let { formatSeconds(it) } ?: "—"
    }
    return if (s.type == SetType.AQUECIMENTO) "A $body" else body
}

private fun formatSeconds(sec: Int): String =
    if (sec >= 60) "%d:%02d".format(sec / 60, sec % 60) else "$sec s"

private fun isBreathingTip(t: String): Boolean {
    val n = ExerciseCatalog.normalize(t)
    return listOf("respir", "inspir", "expir", "solte o ar", "puxe o ar", "segure o ar").any { n.contains(it) }
}

// ---------------------------------------------------------------- Carrossel

@Composable
private fun ExerciseCarousel(list: List<Exercise>, onOpen: (String) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = Spacing.screen),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        items(list, key = { it.id }) { e ->
            Column(
                Modifier
                    .width(164.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .background(CardBg)
                    .clickable { onOpen(e.id) }
                    .padding(Spacing.md),
            ) {
                MuscleThumb(e.primary, e.secondary, Modifier.size(width = 44.dp, height = 60.dp))
                Text(
                    e.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = Spacing.sm).heightIn(min = 40.dp),
                )
                Text(
                    exerciseSubtitle(e),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

// ---------------------------------------------------------------- Adicionar ao treino

@Composable
private fun AddToWorkoutSheet(workouts: List<Workout>, onDismiss: () -> Unit, onPick: (Workout) -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = CardBg) {
        Column(
            Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(bottom = Spacing.lg),
        ) {
            Text(
                "Adicionar ao treino",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = Spacing.screen).semantics { heading() },
            )
            if (workouts.isEmpty()) {
                Text(
                    "Você ainda não tem treinos salvos. Crie um na aba Treinos e volte aqui.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    modifier = Modifier.padding(horizontal = Spacing.screen, vertical = Spacing.md),
                )
            } else {
                Spacer(Modifier.height(Spacing.sm))
                workouts.forEach { w ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clickable { onPick(w) }
                            .padding(horizontal = Spacing.screen, vertical = Spacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(workoutColor(w.colorIndex)),
                        )
                        Column(Modifier.padding(start = Spacing.md).weight(1f)) {
                            Text(w.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                exerciseCount(w.items.size),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                        Icon(Icons.Filled.Add, contentDescription = null, tint = Ice)
                    }
                }
            }
        }
    }
}
