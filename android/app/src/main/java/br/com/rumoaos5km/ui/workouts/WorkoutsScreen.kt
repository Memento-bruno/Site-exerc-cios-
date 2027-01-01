@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)

package br.com.rumoaos5km.ui.workouts

import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.draw.clip
import br.com.rumoaos5km.ui.theme.sceneBackground
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.rumoaos5km.data.catalog.ExerciseCatalog
import br.com.rumoaos5km.data.model.Workout
import br.com.rumoaos5km.data.model.WorkoutSession
import br.com.rumoaos5km.data.store.AppRepository
import br.com.rumoaos5km.data.store.Json
import br.com.rumoaos5km.domain.Templates
import br.com.rumoaos5km.domain.WorkoutTemplate
import br.com.rumoaos5km.ui.builder.BuilderLogic
import br.com.rumoaos5km.ui.components.ConfirmDialog
import br.com.rumoaos5km.ui.components.EmptyState
import br.com.rumoaos5km.ui.components.ScreenHeader
import br.com.rumoaos5km.ui.components.SecondaryButton
import br.com.rumoaos5km.ui.components.SectionTitle
import br.com.rumoaos5km.ui.components.Tag
import br.com.rumoaos5km.ui.theme.Black
import br.com.rumoaos5km.ui.theme.BrandBlue
import br.com.rumoaos5km.ui.theme.BrandBlueDark
import br.com.rumoaos5km.ui.theme.BrandBlueLight
import br.com.rumoaos5km.ui.theme.CardBg
import br.com.rumoaos5km.ui.theme.CardHighest
import br.com.rumoaos5km.ui.theme.Danger
import br.com.rumoaos5km.ui.theme.OutlineColor
import br.com.rumoaos5km.ui.theme.Spacing
import br.com.rumoaos5km.ui.theme.TextPrimary
import br.com.rumoaos5km.ui.theme.TextSecondary
import br.com.rumoaos5km.ui.theme.TextTertiary
import br.com.rumoaos5km.ui.theme.workoutColor
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** Aba Treinos: treinos salvos. */
@Composable
fun WorkoutsScreen(
    onCreate: () -> Unit,
    onEdit: (workoutId: String) -> Unit,
    onStart: (workoutId: String?) -> Unit,
    onGenerate: () -> Unit = {},
    onRunPlan: () -> Unit = {},
) {
    val workouts by AppRepository.workouts.collectAsStateWithLifecycle()
    val planContext = androidx.compose.ui.platform.LocalContext.current
    val tailored = androidx.compose.runtime.remember(workouts) { br.com.rumoaos5km.ui.home.savedTailoredPlan(planContext, workouts) }
    val sessions by AppRepository.sessions.collectAsStateWithLifecycle()
    val host = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var searching by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var expandedTemplate by rememberSaveable { mutableStateOf<String?>(null) }

    val lastDone = remember(sessions) { lastDoneByWorkout(sessions) }
    val shown = remember(workouts, query) {
        val q = ExerciseCatalog.normalize(query).trim()
        if (q.isEmpty()) workouts else workouts.filter { ExerciseCatalog.normalize(it.name).contains(q) }
    }

    fun snack(message: String, action: String? = null, onAction: () -> Unit = {}) {
        scope.launch {
            host.currentSnackbarData?.dismiss()
            // 8 s para dar tempo de achar o "Desfazer".
            val result = withTimeoutOrNull(8_000L) {
                host.showSnackbar(message, actionLabel = action, duration = SnackbarDuration.Indefinite)
            }
            if (result == SnackbarResult.ActionPerformed) onAction()
        }
    }

    fun delete(w: Workout) {
        AppRepository.deleteWorkout(w.id)
        snack("“${w.name}” excluído", "Desfazer") { restoreWorkout(w) }
    }

    fun duplicate(w: Workout) {
        val copy = AppRepository.duplicateWorkout(w.id) ?: return
        snack("Cópia criada: “${copy.name}”", "Editar") { onEdit(copy.id) }
    }

    fun applyTemplate(t: WorkoutTemplate) {
        val created = t.toWorkouts()
        // Salva do último para o primeiro: o "A" fica no topo da lista.
        created.asReversed().forEach { AppRepository.saveWorkout(it) }
        query = ""
        if (created.size == 1) {
            onEdit(created.first().id)
        } else {
            val ids = created.map { it.id }
            snack("${created.size} treinos criados a partir de “${t.name}”", "Desfazer") {
                ids.forEach { AppRepository.deleteWorkout(it) }
            }
        }
    }

    // Modelo já usado (algum treino com o mesmo nome): pergunta antes de criar cópias repetidas.
    var confirmTemplateId by rememberSaveable { mutableStateOf<String?>(null) }

    fun useTemplate(t: WorkoutTemplate) {
        val names = workouts.map { it.name.trim() }.toSet()
        if (t.days.any { it.name.trim() in names }) confirmTemplateId = t.id else applyTemplate(t)
    }

    val confirmTemplate = confirmTemplateId?.let { id -> Templates.all.firstOrNull { it.id == id } }
    if (confirmTemplate != null) {
        val n = confirmTemplate.days.size
        ConfirmDialog(
            title = "Criar de novo?",
            message = if (n == 1) {
                "Você já tem um treino com o nome deste modelo. Usar de novo cria mais uma cópia."
            } else {
                "Você já tem treinos com os nomes deste modelo. Usar de novo cria mais $n treinos."
            },
            confirmLabel = "Criar de novo",
            onConfirm = {
                confirmTemplateId = null
                applyTemplate(confirmTemplate)
            },
            onDismiss = { confirmTemplateId = null },
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = {
            SnackbarHost(host) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = CardHighest,
                    contentColor = TextPrimary,
                    actionColor = BrandBlueLight,
                )
            }
        },
    ) { inner ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(inner),
            contentPadding = PaddingValues(bottom = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.list),
        ) {
            item(key = "header") {
                Column {
                    ScreenHeader(
                        title = "Treinos",
                        subtitle = when (workouts.size) {
                            0 -> "Monte do seu jeito ou comece por um modelo"
                            1 -> "1 treino salvo"
                            else -> "${workouts.size} treinos salvos"
                        },
                        eyebrow = "Seus treinos",
                        actions = {
                            // "Novo" fica no topo (o botão flutuante cobria o último cartão).
                            androidx.compose.material3.Button(
                                onClick = onCreate,
                                shape = br.com.rumoaos5km.ui.theme.PillShape,
                                colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = BrandBlue, contentColor = Black),
                                contentPadding = PaddingValues(start = 12.dp, end = 16.dp),
                                modifier = Modifier.heightIn(min = 40.dp),
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text("Novo", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(start = 4.dp))
                            }
                            if (workouts.isNotEmpty()) {
                                IconButton(onClick = {
                                    searching = !searching
                                    if (!searching) query = ""
                                }) {
                                    Icon(
                                        if (searching) Icons.Filled.Close else Icons.Filled.Search,
                                        contentDescription = if (searching) "Fechar busca" else "Buscar treino",
                                    )
                                }
                            }
                        },
                    )
                    AnimatedVisibility(visible = searching && workouts.isNotEmpty()) {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it.take(60) },
                            modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.screen),
                            singleLine = true,
                            placeholder = { Text("Buscar pelo nome") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            shape = MaterialTheme.shapes.small,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = BrandBlue,
                                unfocusedBorderColor = OutlineColor,
                                cursorColor = BrandBlue,
                            ),
                        )
                    }
                }
            }

            item(key = "generator") {
                if (tailored != null) {
                    br.com.rumoaos5km.ui.home.TailoredPlanSummaryCard(plan = tailored, onRedo = onGenerate, modifier = Modifier.padding(horizontal = Spacing.screen))
                } else {
                    GeneratorCard(onClick = onGenerate, modifier = Modifier.padding(horizontal = Spacing.screen))
                }
            }
            item(key = "run-plan") {
                br.com.rumoaos5km.ui.drills.RunPlanEntryCard(
                    onClick = onRunPlan,
                    modifier = Modifier.padding(horizontal = Spacing.screen).padding(top = Spacing.sm),
                )
            }

            if (workouts.isEmpty()) {
                item(key = "empty") {
                    EmptyState(
                        icon = Icons.AutoMirrored.Filled.List,
                        title = "Nenhum treino salvo",
                        message = "Crie treinos como “Peito e tríceps” ou “Pernas A” e inicie com um toque. Ou use um modelo pronto abaixo.",
                        actionLabel = "Criar treino",
                        onAction = onCreate,
                        actionIcon = Icons.Filled.Add,
                    )
                }
            } else if (shown.isEmpty()) {
                item(key = "nothing") {
                    EmptyState(
                        icon = Icons.Filled.SearchOff,
                        title = "Nenhum treino com esse nome",
                        message = "Tente outra palavra.",
                        actionLabel = "Limpar busca",
                        onAction = { query = "" },
                    )
                }
            } else {
                items(shown, key = { it.id }) { w ->
                    WorkoutCard(
                        workout = w,
                        lastDone = lastDone[w.id],
                        onOpen = { onEdit(w.id) },
                        onStart = { onStart(w.id) },
                        onEdit = { onEdit(w.id) },
                        onDuplicate = { duplicate(w) },
                        onDelete = { delete(w) },
                        modifier = Modifier.padding(horizontal = Spacing.screen).animateItem(),
                    )
                }
            }

            item(key = "templates-title") {
                Column(Modifier.padding(horizontal = Spacing.screen).padding(top = Spacing.md)) {
                    SectionTitle("Modelos prontos")
                    Text(
                        "Usar um modelo cria uma cópia só sua. O modelo continua igual.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                }
            }
            items(Templates.all, key = { "tpl-" + it.id }) { t ->
                TemplateCard(
                    template = t,
                    expanded = expandedTemplate == t.id,
                    onToggle = { expandedTemplate = if (expandedTemplate == t.id) null else t.id },
                    onUse = { useTemplate(t) },
                    modifier = Modifier.padding(horizontal = Spacing.screen),
                )
            }
        }
    }
}

/** Atalho para o "Treino sob medida": responde o questionário e o app monta os treinos. */
@Composable
private fun GeneratorCard(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().sceneBackground(shape = MaterialTheme.shapes.large, glowX = 0.1f, glowY = 0.5f, glowAlpha = 0.3f),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = androidx.compose.ui.graphics.Color.Transparent),
    ) {
        Row(
            modifier = Modifier.padding(Spacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(32.dp))
            Column(Modifier.weight(1f)) {
                Text("Treino sob medida", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text(
                    "Conte seu objetivo, seus dias, seu equipamento e seu prazo. O app monta os treinos para você.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
            }
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = BrandBlue)
        }
    }
}

/** Restaura o treino exatamente como era (mesmo id, datas e posição), via importação de um item. */
private fun restoreWorkout(w: Workout) {
    val ok = runCatching {
        val backup = JSONObject().put("workouts", JSONArray().put(Json.workout(w)))
        AppRepository.importAll(backup.toString())
    }.isSuccess
    if (!ok) AppRepository.saveWorkout(w)
}

/** Data da última vez (mais recente) que cada treino salvo foi feito. */
private fun lastDoneByWorkout(sessions: List<WorkoutSession>): Map<String, LocalDate> {
    val zone = ZoneId.systemDefault()
    val out = HashMap<String, LocalDate>()
    sessions.forEach { s ->
        val id = s.workoutId ?: return@forEach
        val d = s.start.atZone(zone).toLocalDate()
        val prev = out[id]
        if (prev == null || d.isAfter(prev)) out[id] = d
    }
    return out
}

private fun lastDoneText(d: LocalDate?): String {
    if (d == null) return "Ainda não feito"
    val days = ChronoUnit.DAYS.between(d, LocalDate.now())
    return when {
        days <= 0L -> "Feito hoje"
        days == 1L -> "Feito ontem"
        days < 30L -> "Feito há $days dias"
        days < 60L -> "Feito há 1 mês"
        else -> "Feito há ${days / 30} meses"
    }
}

@Composable
private fun WorkoutCard(
    workout: Workout,
    lastDone: LocalDate?,
    onOpen: () -> Unit,
    onStart: () -> Unit,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val color = workoutColor(workout.colorIndex)
    val groups = remember(workout) { BuilderLogic.topGroups(workout) }
    val overview = remember(workout) { BuilderLogic.overview(workout) }
    var menu by remember { mutableStateOf(false) }

    Card(
        onClick = onOpen,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = CardBg, contentColor = TextPrimary),
    ) {
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            // Bloco grande com a letra do treino, na cor escolhida.
            Box(
                Modifier
                    .padding(start = Spacing.md, top = Spacing.md)
                    .size(56.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .background(color),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    workoutLetter(workout.name),
                    style = MaterialTheme.typography.headlineMedium,
                    color = br.com.rumoaos5km.ui.theme.onFill(color),
                )
            }
            Column(
                Modifier.weight(1f).padding(start = Spacing.md, top = Spacing.md, bottom = Spacing.md, end = Spacing.xs),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                Text(
                    workout.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(overview, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                if (groups.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                        modifier = Modifier.padding(top = Spacing.xxs),
                    ) {
                        groups.forEach { g -> Tag(g.label, color = BrandBlueLight) }
                    }
                }
                Row(
                    Modifier.padding(top = Spacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    // Dias planejados: 7 quadradinhos, cheios nos dias do treino.
                    for (d in 1..7) {
                        Box(
                            Modifier
                                .size(10.dp)
                                .clip(androidx.compose.foundation.shape.RoundedCornerShape(3.dp))
                                .background(if (d in workout.weekdays) color else CardHighest),
                        )
                    }
                    Text(
                        lastDoneText(lastDone),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        modifier = Modifier.padding(start = Spacing.sm),
                    )
                }
            }
            Column(
                Modifier.padding(end = Spacing.xs, top = Spacing.sm, bottom = Spacing.sm),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                androidx.compose.material3.OutlinedIconButton(
                    onClick = onStart,
                    enabled = workout.items.isNotEmpty(),
                    modifier = Modifier.size(48.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, if (workout.items.isNotEmpty()) BrandBlue else CardHighest),
                    colors = IconButtonDefaults.outlinedIconButtonColors(contentColor = BrandBlue, disabledContentColor = TextTertiary),
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = "Iniciar ${workout.name}")
                }
                Box {
                    IconButton(onClick = { menu = true }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "Mais opções de ${workout.name}")
                    }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(
                            text = { Text("Editar") },
                            leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                            onClick = { menu = false; onEdit() },
                        )
                        DropdownMenuItem(
                            text = { Text("Duplicar") },
                            leadingIcon = { Icon(Icons.Filled.ContentCopy, contentDescription = null) },
                            onClick = { menu = false; onDuplicate() },
                        )
                        DropdownMenuItem(
                            text = { Text("Excluir", color = Danger) },
                            leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null, tint = Danger) },
                            onClick = { menu = false; onDelete() },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TemplateCard(
    template: WorkoutTemplate,
    expanded: Boolean,
    onToggle: () -> Unit,
    onUse: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val color = workoutColor(template.days.firstOrNull()?.colorIndex ?: 0)
    val days = template.days.size
    val info = (if (days == 1) "1 treino" else "$days treinos") + " · ${template.exerciseCount} exercícios"
    Card(
        onClick = onToggle,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = CardBg, contentColor = TextPrimary),
    ) {
        Column(Modifier.fillMaxWidth().padding(Spacing.md), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(12.dp).background(color, MaterialTheme.shapes.extraSmall))
                Spacer(Modifier.width(Spacing.sm))
                Text(
                    template.name,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Tag(template.level, color = BrandBlueLight)
                Icon(
                    if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.padding(start = Spacing.xs),
                )
            }
            Text(template.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            Text(info, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            AnimatedVisibility(visible = expanded) {
                Column(
                    Modifier.fillMaxWidth().padding(top = Spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    template.days.forEach { d ->
                        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
                            Text(d.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            d.exercises.forEach { e ->
                                val name = ExerciseCatalog.byId(e.exerciseId)?.name ?: e.exerciseId
                                val dose = when {
                                    e.seconds != null -> "${e.sets} × ${e.seconds} s"
                                    e.repsMax != null -> "${e.sets} × ${e.reps}–${e.repsMax}"
                                    else -> "${e.sets} × ${e.reps ?: "livre"}"
                                }
                                Text(
                                    "• $name  ·  $dose",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
            SecondaryButton(
                text = if (days == 1) "Usar modelo" else "Usar modelo ($days treinos)",
                onClick = onUse,
                icon = Icons.Filled.Add,
                contentColor = BrandBlueLight,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = Spacing.sm)
                    .semantics { contentDescription = "Usar o modelo ${template.name}" },
            )
        }
    }
}

/** Letra do bloco do cartão: "Treino A · Peito" → "A"; senão a primeira letra do nome. */
internal fun workoutLetter(name: String): String {
    val m = Regex("""(?i)^treino\s+([A-Z0-9])\b""").find(name.trim())
    if (m != null) return m.groupValues[1].uppercase()
    return name.trim().firstOrNull { it.isLetterOrDigit() }?.uppercase() ?: "•"
}
