@file:OptIn(ExperimentalLayoutApi::class)

package br.com.rumoaos5km.ui.run

import br.com.rumoaos5km.kmp.format
import br.com.rumoaos5km.ui.theme.sceneBackground
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.rumoaos5km.data.catalog.ExerciseCatalog
import br.com.rumoaos5km.data.model.Workout
import br.com.rumoaos5km.data.store.AppRepository
import br.com.rumoaos5km.data.store.RunPlanStore
import br.com.rumoaos5km.domain.run.RunPlan
import br.com.rumoaos5km.domain.run.RunPlanGenerator
import br.com.rumoaos5km.domain.run.RunPlanRequest
import br.com.rumoaos5km.domain.run.RunSession
import br.com.rumoaos5km.domain.run.RunWeek
import br.com.rumoaos5km.domain.run.RunWorkout
import br.com.rumoaos5km.domain.run.TARGET_OPTIONS
import br.com.rumoaos5km.domain.run.WeekKind
import br.com.rumoaos5km.ui.components.ConfirmDialog
import br.com.rumoaos5km.ui.components.NumberStepper
import br.com.rumoaos5km.ui.components.Pill
import br.com.rumoaos5km.ui.components.PrimaryButton
import br.com.rumoaos5km.ui.components.SecondaryButton
import br.com.rumoaos5km.ui.components.Tag
import br.com.rumoaos5km.ui.components.TopBarBack
import br.com.rumoaos5km.ui.theme.BrandBlue
import br.com.rumoaos5km.ui.theme.BrandBlueDark
import br.com.rumoaos5km.ui.theme.CardBg
import br.com.rumoaos5km.ui.theme.CardHigh
import br.com.rumoaos5km.ui.theme.Spacing
import br.com.rumoaos5km.ui.theme.Success
import br.com.rumoaos5km.ui.theme.TextPrimary
import br.com.rumoaos5km.ui.theme.TextSecondary
import br.com.rumoaos5km.ui.theme.TextTertiary
import br.com.rumoaos5km.ui.theme.Warning
import br.com.rumoaos5km.kmp.LocalDate
import br.com.rumoaos5km.kmp.DateTimeFormatter
import br.com.rumoaos5km.kmp.Locale

private val WEEKDAY_SHORT = listOf("Seg", "Ter", "Qua", "Qui", "Sex", "Sáb", "Dom")
private val DATE = DateTimeFormatter.ofPattern("d MMM", Locale.forLanguageTag("pt-BR"))

/** Plano de corrida: questionário (sem plano ou ao refazer) e as semanas do plano. */
@Composable
fun RunPlanScreen(
    onBack: () -> Unit,
    onStart: (Workout) -> Unit,
) {
    val plan by RunPlanStore.plan.collectAsStateWithLifecycle()
    var editing by rememberSaveable { mutableStateOf(false) }
    val current = plan
    if (current == null || editing) {
        RunPlanWizard(
            initial = current?.request,
            onBack = { if (editing) editing = false else onBack() },
            onDone = { r -> RunPlanStore.save(r); editing = false },
        )
    } else {
        RunPlanView(current, onBack = onBack, onEdit = { editing = true }, onStart = onStart)
    }
}

// ---------------------------------------------------------------- Questionário

private fun parsePace(text: String): Int? {
    val t = text.trim().replace('.', ':').replace(',', ':')
    if (t.isEmpty()) return null
    val parts = t.split(':')
    val m = parts.getOrNull(0)?.toIntOrNull() ?: return null
    val s = if (parts.size > 1) parts[1].toIntOrNull() ?: return null else 0
    if (s !in 0..59) return null
    val total = m * 60 + s
    return total.takeIf { it in 150..900 }
}

private fun paceText(sec: Int) = "%d:%02d".format(sec / 60, sec % 60)

@Composable
private fun RunPlanWizard(initial: RunPlanRequest?, onBack: () -> Unit, onDone: (RunPlanRequest) -> Unit) {
    var currentKm by rememberSaveable { mutableStateOf(initial?.currentKm ?: 3.0) }
    var paceText by rememberSaveable { mutableStateOf(initial?.easyPaceSec?.let { paceText(it) } ?: "") }
    var target by rememberSaveable { mutableStateOf(initial?.targetKm ?: 10.0) }
    var customTarget by rememberSaveable { mutableStateOf(initial?.targetKm?.takeIf { it !in TARGET_OPTIONS }?.let { RunPlanGenerator.km(it).removeSuffix(" km") } ?: "") }
    var days by rememberSaveable { mutableStateOf((initial?.weekdays ?: RunPlanRequest.defaultWeekdays(3)).sorted().joinToString(",")) }
    val weekdays = days.split(',').mapNotNull { it.toIntOrNull() }.toSet()
    val minWeeks = remember(currentKm, target) { RunPlanGenerator.minWeeks(currentKm, target) }
    var weeks by rememberSaveable { mutableStateOf(initial?.weeks ?: 0) }
    LaunchedEffect(minWeeks) { if (weeks == 0) weeks = minWeeks }
    val pace = parsePace(paceText)
    val paceInvalid = paceText.isNotBlank() && pace == null

    Column(Modifier.fillMaxSize()) {
        TopBarBack(title = "Plano de corrida", subtitle = "Para correr mais longe", onBack = onBack)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Spacing.screen),
        ) {
            Question("Quanto você corre hoje sem parar?", "0 = ainda não corro. Pode ser aproximado.")
            NumberStepper(
                value = currentKm,
                onValueChange = { currentKm = it; weeks = 0 },
                step = 0.5, min = 0.0, max = 50.0, unit = "km",
            )

            Question("Seu ritmo confortável (opcional)", "Minutos por km de uma corrida leve, ex.: 6:30. Sem ele, o plano usa a sensação de esforço.")
            OutlinedTextField(
                value = paceText,
                onValueChange = { paceText = it.take(5) },
                placeholder = { Text("mm:ss", color = TextTertiary) },
                suffix = { Text("/km") },
                isError = paceInvalid,
                supportingText = if (paceInvalid) { { Text("Use minutos:segundos, entre 2:30 e 15:00.") } } else null,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )

            Question("Onde quer chegar?", null)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                TARGET_OPTIONS.forEach { t ->
                    Pill(
                        when (t) { 21.1 -> "Meia (21,1 km)"; 42.2 -> "Maratona (42,2 km)"; else -> RunPlanGenerator.km(t) },
                        selected = target == t && customTarget.isBlank(),
                        onClick = { target = t; customTarget = ""; weeks = 0 },
                    )
                }
            }
            OutlinedTextField(
                value = customTarget,
                onValueChange = { v ->
                    customTarget = v.take(5)
                    v.replace(',', '.').toDoubleOrNull()?.takeIf { it in 1.0..100.0 }?.let { target = it; weeks = 0 }
                },
                label = { Text("Outra distância") },
                suffix = { Text("km") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth().padding(top = Spacing.sm),
            )

            Question("Em quais dias você vai correr?", "De ${RunPlanRequest.MIN_DAYS} a ${RunPlanRequest.MAX_DAYS} dias. O último dia escolhido é o do longão.")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                WEEKDAY_SHORT.forEachIndexed { i, label ->
                    val day = i + 1
                    val on = day in weekdays
                    Pill(label, selected = on, onClick = {
                        val next = if (on) weekdays - day else weekdays + day
                        if (next.size <= RunPlanRequest.MAX_DAYS) days = next.sorted().joinToString(",")
                    })
                }
            }
            if (weekdays.size < RunPlanRequest.MIN_DAYS) {
                Hint("Escolha pelo menos ${RunPlanRequest.MIN_DAYS} dias.", Warning)
            }

            Question("Em quantas semanas?", "Até a prova ou até a data em que quer correr a distância.")
            NumberStepper(
                value = weeks.coerceAtLeast(RunPlanRequest.MIN_WEEKS),
                onValueChange = { weeks = it },
                min = RunPlanRequest.MIN_WEEKS, max = RunPlanRequest.MAX_WEEKS, unit = "semanas",
            )
            if (weeks in 1 until minWeeks) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = Spacing.sm)) {
                    Icon(Icons.Filled.Warning, contentDescription = null, tint = Warning, modifier = Modifier.size(20.dp))
                    Text(
                        "Prazo curto. O seguro são $minWeeks semanas para não se machucar.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Warning,
                        modifier = Modifier.weight(1f).padding(start = Spacing.sm),
                    )
                    TextButton(onClick = { weeks = minWeeks }) { Text("Usar $minWeeks") }
                }
            } else {
                Hint("Mínimo seguro para você: $minWeeks semanas.", TextSecondary)
            }
            Spacer(Modifier.height(Spacing.lg))
        }
        PrimaryButton(
            if (initial == null) "Montar meu plano" else "Refazer o plano",
            enabled = weekdays.size >= RunPlanRequest.MIN_DAYS && !paceInvalid,
            onClick = {
                onDone(
                    RunPlanRequest(
                        currentKm = currentKm,
                        easyPaceSec = pace,
                        targetKm = target,
                        weekdays = weekdays,
                        weeks = weeks.coerceAtLeast(RunPlanRequest.MIN_WEEKS),
                        startDate = RunPlanRequest.mondayOf(LocalDate.now()),
                    ),
                )
            },
            modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.screen, vertical = Spacing.md),
        )
    }
}

@Composable
private fun Question(title: String, hint: String?) {
    Text(
        title,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(top = Spacing.lg, bottom = Spacing.xs).semantics { heading() },
    )
    if (hint != null) {
        Text(hint, style = MaterialTheme.typography.bodySmall, color = TextSecondary, modifier = Modifier.padding(bottom = Spacing.sm))
    }
}

@Composable
private fun Hint(text: String, color: androidx.compose.ui.graphics.Color) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = color, modifier = Modifier.padding(top = Spacing.xs))
}

// ---------------------------------------------------------------- Plano

@Composable
private fun RunPlanView(plan: RunPlan, onBack: () -> Unit, onEdit: () -> Unit, onStart: (Workout) -> Unit) {
    val sessions by AppRepository.sessions.collectAsStateWithLifecycle()
    val done = remember(sessions, plan.id) {
        sessions.filter { it.end != null }.mapNotNull { it.workoutId }.filter { it.startsWith("corrida-${plan.id}-") }.toSet()
    }
    val today = LocalDate.now()
    val currentWeek = plan.weekAt(today)
    var expanded by rememberSaveable { mutableStateOf(currentWeek.coerceIn(1, plan.weeks.size)) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()
    LaunchedEffect(plan.id) { if (currentWeek in 2..plan.weeks.size) listState.scrollToItem(currentWeek) }
    val r = plan.request

    Column(Modifier.fillMaxSize()) {
        TopBarBack(
            title = "Rumo aos ${RunPlanGenerator.km(r.targetKm)}",
            subtitle = "${plan.weeks.size} semanas · ${r.days} dias por semana",
            onBack = onBack,
            actions = {
                IconButton(onClick = onEdit) { Icon(Icons.Filled.Edit, contentDescription = "Refazer plano") }
                IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Filled.Delete, contentDescription = "Apagar plano") }
            },
        )
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = Spacing.screen, end = Spacing.screen, bottom = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            item(key = "resumo") {
                Card(
                    modifier = Modifier.sceneBackground(shape = MaterialTheme.shapes.large, glowX = 0.15f, glowY = 0.4f, glowAlpha = 0.28f),
                    colors = CardDefaults.cardColors(containerColor = androidx.compose.ui.graphics.Color.Transparent),
                    shape = MaterialTheme.shapes.large,
                ) {
                    Column(Modifier.fillMaxWidth().padding(Spacing.md)) {
                        val doneCount = plan.weeks.sumOf { w -> w.sessions.count { plan.sessionId(it) in done } }
                        val total = plan.weeks.sumOf { it.sessions.size }
                        Text("$doneCount de $total treinos feitos", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(
                            "Longão máximo: ${RunPlanGenerator.km(plan.peakLongKm)} · começa ${DATE.format(r.startDate)}" +
                                (r.easyPaceSec?.let { " · ritmo leve ${paceText(it)}/km" } ?: ""),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                        plan.warnings.forEach { w ->
                            Row(Modifier.padding(top = Spacing.sm), verticalAlignment = Alignment.Top) {
                                Icon(Icons.Filled.Warning, contentDescription = null, tint = Warning, modifier = Modifier.size(18.dp))
                                Text(w, style = MaterialTheme.typography.bodySmall, color = TextPrimary, modifier = Modifier.padding(start = Spacing.sm))
                            }
                        }
                        Text(
                            "Dor que muda o jeito de correr é sinal para parar e descansar. Se perder uma semana, repita a anterior.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextTertiary,
                            modifier = Modifier.padding(top = Spacing.sm),
                        )
                    }
                }
            }
            items(plan.weeks, key = { "w" + it.index }) { w ->
                WeekCard(
                    plan = plan,
                    week = w,
                    isCurrent = w.index == currentWeek,
                    expanded = expanded == w.index,
                    done = done,
                    onToggle = { expanded = if (expanded == w.index) -1 else w.index },
                    onStart = { s ->
                        RunWorkout.build(plan, s) { ExerciseCatalog.byId(it) != null }?.let(onStart)
                    },
                )
            }
        }
    }
    if (confirmDelete) {
        ConfirmDialog(
            title = "Apagar o plano de corrida?",
            message = "As semanas somem. Os treinos que você já fez continuam no histórico.",
            confirmLabel = "Apagar",
            destructive = true,
            onConfirm = { confirmDelete = false; RunPlanStore.delete() },
            onDismiss = { confirmDelete = false },
        )
    }
}

@Composable
private fun WeekCard(
    plan: RunPlan,
    week: RunWeek,
    isCurrent: Boolean,
    expanded: Boolean,
    done: Set<String>,
    onToggle: () -> Unit,
    onStart: (RunSession) -> Unit,
) {
    val allDone = week.sessions.all { plan.sessionId(it) in done }
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = if (isCurrent) CardHigh else CardBg),
        border = if (isCurrent) androidx.compose.foundation.BorderStroke(2.dp, BrandBlue) else null,
    ) {
        Column(Modifier.fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 64.dp).clickable(onClick = onToggle).padding(Spacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalAlignment = Alignment.CenterVertically) {
                        Text("Semana ${week.index}", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        if (isCurrent) Tag("Esta semana", color = BrandBlue)
                        if (week.kind != WeekKind.BASE) Tag(week.kind.label, color = if (week.kind == WeekKind.PROVA) Success else TextSecondary)
                    }
                    Text(
                        "${RunPlanGenerator.km(week.totalKm)} na semana · longão ${RunPlanGenerator.km(week.longKm)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
                if (allDone) Icon(Icons.Filled.CheckCircle, contentDescription = "Semana completa", tint = Success)
            }
            AnimatedVisibility(visible = expanded) {
                Column(Modifier.padding(start = Spacing.md, end = Spacing.md, bottom = Spacing.md), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    week.sessions.forEach { s -> SessionRow(plan, s, plan.sessionId(s) in done, onStart = { onStart(s) }) }
                }
            }
        }
    }
}

@Composable
private fun SessionRow(plan: RunPlan, s: RunSession, isDone: Boolean, onStart: () -> Unit) {
    var open by rememberSaveable(plan.sessionId(s)) { mutableStateOf(false) }
    Column(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small).background(androidx.compose.ui.graphics.Color.White.copy(alpha = 0.04f))
            .clickable { open = !open }.padding(Spacing.sm),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    "${WEEKDAY_SHORT[s.weekday - 1]} ${DATE.format(plan.dateOf(s))}",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextTertiary,
                )
                Text(s.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                Text(
                    "~${s.minutes} min" + if (s.type.quality) " · treino forte" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
            if (isDone) {
                Icon(Icons.Filled.CheckCircle, contentDescription = "Feito", tint = Success)
            } else {
                IconButton(onClick = onStart) { Icon(Icons.Filled.PlayArrow, contentDescription = "Começar ${s.title}", tint = BrandBlue) }
            }
        }
        AnimatedVisibility(visible = open) {
            Text(s.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary, modifier = Modifier.padding(top = Spacing.xs))
        }
    }
}
