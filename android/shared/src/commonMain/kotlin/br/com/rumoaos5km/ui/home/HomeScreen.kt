@file:OptIn(ExperimentalLayoutApi::class)

package br.com.rumoaos5km.ui.home

import br.com.rumoaos5km.kmp.titlecase
import br.com.rumoaos5km.kmp.format
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import br.com.rumoaos5km.ui.components.BracketLabel
import br.com.rumoaos5km.ui.components.SegmentedProgress
import br.com.rumoaos5km.ui.components.TwoToneNumber
import br.com.rumoaos5km.ui.components.TwoToneTitle
import br.com.rumoaos5km.ui.motion.Mannequin
import br.com.rumoaos5km.ui.theme.PillShape
import br.com.rumoaos5km.ui.theme.PoppyRed
import br.com.rumoaos5km.ui.theme.TextPrimary
import br.com.rumoaos5km.ui.theme.TextTertiary
import br.com.rumoaos5km.ui.theme.sceneBackground
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.foundation.clickable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.rumoaos5km.data.catalog.ExerciseCatalog
import br.com.rumoaos5km.data.model.UserProfile
import br.com.rumoaos5km.data.model.Workout
import br.com.rumoaos5km.data.model.WorkoutSession
import br.com.rumoaos5km.data.store.AppRepository
import br.com.rumoaos5km.domain.Calories
import br.com.rumoaos5km.domain.Stats
import br.com.rumoaos5km.domain.plan.Goal
import br.com.rumoaos5km.ui.components.EmptyState
import br.com.rumoaos5km.ui.components.PrimaryButton
import br.com.rumoaos5km.ui.components.ScreenHeader
import br.com.rumoaos5km.ui.photos.ProfileAvatar
import br.com.rumoaos5km.data.store.PhotoRepository
import br.com.rumoaos5km.ui.components.SecondaryButton
import br.com.rumoaos5km.ui.components.SectionTitle
import br.com.rumoaos5km.ui.components.Tag
import br.com.rumoaos5km.ui.theme.BrandBlue
import br.com.rumoaos5km.ui.theme.BrandBlueLight
import br.com.rumoaos5km.ui.theme.CardHigh
import br.com.rumoaos5km.ui.theme.Dimens
import br.com.rumoaos5km.ui.theme.Ember
import br.com.rumoaos5km.ui.theme.EmberText
import br.com.rumoaos5km.ui.theme.NumberStyles
import br.com.rumoaos5km.ui.theme.Spacing
import br.com.rumoaos5km.ui.theme.TextSecondary
import br.com.rumoaos5km.ui.theme.onFill
import br.com.rumoaos5km.ui.theme.workoutColor
import kotlinx.coroutines.delay
import br.com.rumoaos5km.kmp.DayOfWeek
import br.com.rumoaos5km.kmp.Duration
import br.com.rumoaos5km.kmp.Instant
import br.com.rumoaos5km.kmp.LocalDate
import br.com.rumoaos5km.kmp.ZoneId
import br.com.rumoaos5km.kmp.DateTimeFormatter
import br.com.rumoaos5km.kmp.Locale

private val PtBr: Locale = Locale.forLanguageTag("pt-BR")
private val HeaderDate: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", PtBr)
private val ShortDate: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, d MMM", PtBr)

/** Iniciais dos dias, de segunda a domingo. */
private val WeekLetters = listOf("S", "T", "Q", "Q", "S", "S", "D")
private val WeekNames = listOf("segunda", "terça", "quarta", "quinta", "sexta", "sábado", "domingo")

/** Aba Início. */
@Composable
fun HomeScreen(
    onStartWorkout: (workoutId: String?) -> Unit,
    onOpenSession: () -> Unit,
    onOpenWorkouts: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenReport: (sessionId: String) -> Unit,
    // Abre o construtor direto (sem passar pela aba Treinos). Sem ele, cai na aba Treinos.
    onCreateWorkout: (() -> Unit)? = null,
    // "Treino sob medida": abre o questionário (com o objetivo já escolhido, se a pessoa tocou num).
    onTailoredPlan: (goal: Goal?) -> Unit = {},
    // Toque na foto do perfil, ao lado da saudação.
    onOpenProfile: () -> Unit = {},
) {
    val photoId by PhotoRepository.profilePhotoId.collectAsStateWithLifecycle()
    val profile by AppRepository.profile.collectAsStateWithLifecycle()
    val workouts by AppRepository.workouts.collectAsStateWithLifecycle()
    val sessions by AppRepository.sessions.collectAsStateWithLifecycle()
    val active by AppRepository.active.collectAsStateWithLifecycle()

    // Relógio da tela (saudação, "há 23 min"): atualiza a cada 30 s, sem gravar nada.
    var now by remember { mutableStateOf(Instant.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            now = Instant.now()
        }
    }
    val today = Stats.localDate(now)

    val suggestion = remember(workouts, sessions, today) { suggestWorkout(workouts, sessions, today) }
    val activeSession = active

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = Spacing.xl),
    ) {
        item(key = "header") {
            val (dim, strong) = greetingParts(profile, now)
            Row(
                Modifier.padding(start = Spacing.screen, end = Spacing.screen, top = Spacing.lg, bottom = Spacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    BracketLabel(capitalized(today.format(HeaderDate)), modifier = Modifier.padding(bottom = Spacing.sm))
                    TwoToneTitle(dim, strong)
                }
                if (photoId != null) {
                    ProfileAvatar(
                        name = profile.name,
                        photoId = photoId,
                        size = 48.dp,
                        modifier = Modifier.padding(start = Spacing.md).clickable(onClickLabel = "Abrir perfil", onClick = onOpenProfile),
                    )
                }
            }
        }

        // Versão web aberta no navegador do celular: pede para instalar pelo ícone (os dados ficam guardados de vez).
        item(key = "install") {
            InstallHintCard(Modifier.padding(horizontal = Spacing.screen, vertical = Spacing.sm))
        }

        if (activeSession != null) {
            item(key = "active") {
                ActiveCard(
                    session = activeSession,
                    now = now,
                    onContinue = onOpenSession,
                    modifier = Modifier.padding(horizontal = Spacing.screen).padding(bottom = Spacing.lg),
                )
            }
        }

        // Sem nenhum treino salvo: a jornada do sob medida começa aqui, no topo do Início. Com qualquer
        // treino (sob medida ou montado à mão), ela sai daqui e fica na aba Treinos.
        if (workouts.isEmpty()) {
            item(key = "tailored") {
                TailoredPlanStartCard(
                    onStart = onTailoredPlan,
                    modifier = Modifier.padding(horizontal = Spacing.screen).padding(bottom = Spacing.lg),
                )
            }
        }

        item(key = "hero") {
            Column(Modifier.padding(horizontal = Spacing.screen)) {
                if (suggestion == null) {
                    // O cartão do sob medida acima é o caminho principal; aqui ficam os outros jeitos.
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Prefere montar do seu jeito?",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = onOpenWorkouts) { Text("Modelos prontos", color = BrandBlueLight) }
                    }
                } else if (activeSession?.workoutId == suggestion.workout.id) {
                    // O treino sugerido já está aberto no cartão de cima: não repete.
                } else {
                    HeroCard(
                        suggestion = suggestion,
                        sessions = sessions,
                        today = today,
                        // Com um treino aberto, a ação principal da tela é "Continuar"; aqui fica secundária.
                        primary = activeSession == null,
                        onStart = { onStartWorkout(suggestion.workout.id) },
                    )
                }
                Row(
                    Modifier.fillMaxWidth().padding(top = Spacing.sm),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    SecondaryButton(
                        text = "Treino livre",
                        onClick = { onStartWorkout(null) },
                        icon = Icons.Filled.Bolt,
                        modifier = Modifier.weight(1f),
                    )
                    if (suggestion != null) {
                        SecondaryButton(
                            text = "Trocar treino",
                            onClick = onOpenWorkouts,
                            icon = Icons.Filled.SwapHoriz,
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        SecondaryButton(
                            text = "Criar do zero",
                            onClick = onCreateWorkout ?: onOpenWorkouts,
                            icon = Icons.Filled.Add,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        item(key = "week") {
            WeekCard(
                sessions = sessions,
                workouts = workouts,
                today = today,
                onClick = onOpenHistory,
                modifier = Modifier.padding(horizontal = Spacing.screen).padding(top = Spacing.lg),
            )
        }

        val recent = sessions.take(3)
        if (recent.isNotEmpty()) {
            item(key = "recentTitle") {
                SectionTitle(
                    title = "Últimos treinos",
                    actionLabel = "Ver histórico",
                    onAction = onOpenHistory,
                    modifier = Modifier.padding(horizontal = Spacing.screen).padding(top = Spacing.lg, bottom = Spacing.xs),
                )
            }
            items(recent, key = { "s-" + it.id }) { s ->
                RecentSessionCard(
                    session = s,
                    color = colorFor(s, workouts),
                    onClick = { onOpenReport(s.id) },
                    modifier = Modifier.padding(horizontal = Spacing.screen).padding(bottom = Spacing.list),
                )
            }
        }
    }
}

// ---------------------------------------------------------------- Lógica (sem Compose)

private data class Suggestion(val workout: Workout, val isToday: Boolean)

/**
 * Treino sugerido: o planejado para o dia da semana de hoje (que ainda não foi feito hoje); senão o
 * próximo da rotação (ordem de criação) depois do último treino salvo que foi feito; senão o primeiro.
 */
private fun suggestWorkout(workouts: List<Workout>, sessions: List<WorkoutSession>, today: LocalDate): Suggestion? {
    if (workouts.isEmpty()) return null
    val doneToday = sessions.filter { Stats.localDate(it.start) == today }.mapNotNull { it.workoutId }.toSet()
    val dow = today.dayOfWeek.value
    val planned = workouts.filter { dow in it.weekdays && it.id !in doneToday }
    if (planned.isNotEmpty()) {
        // Vários no mesmo dia: o que está há mais tempo sem ser feito.
        val pick = planned.minByOrNull { w -> lastDone(w.id, sessions) ?: Instant.EPOCH } ?: planned.first()
        return Suggestion(pick, isToday = true)
    }
    val order = workouts.sortedBy { it.createdAt }
    val ids = order.map { it.id }.toSet()
    val lastId = sessions.firstOrNull { it.workoutId != null && it.workoutId in ids }?.workoutId
    val next = if (lastId == null) {
        order.first()
    } else {
        val i = order.indexOfFirst { it.id == lastId }
        order[(i + 1) % order.size]
    }
    return Suggestion(next, isToday = false)
}

private fun lastDone(workoutId: String, sessions: List<WorkoutSession>): Instant? =
    sessions.firstOrNull { it.workoutId == workoutId }?.start

/** Saudação em duas partes: a apagada ("Boa tarde,") e a forte (o nome). */
private fun greetingParts(profile: UserProfile, now: Instant): Pair<String, String> {
    val g = greeting(profile, now)
    val i = g.indexOf(", ")
    return if (i < 0) "Bora" to g.removePrefix("Bora ") else g.substring(0, i + 1) to g.substring(i + 2)
}

private fun greeting(profile: UserProfile, now: Instant): String {
    val first = profile.name.trim().substringBefore(' ')
    if (first.isEmpty()) return "Bora treinar"
    val hour = now.atZone(ZoneId.systemDefault()).hour
    val hello = when (hour) {
        in 5..11 -> "Bom dia"
        in 12..17 -> "Boa tarde"
        else -> "Boa noite"
    }
    return "$hello, $first"
}

private fun capitalized(s: String): String = s.replaceFirstChar { if (it.isLowerCase()) it.titlecase(PtBr) else it.toString() }

/** Minutos estimados: ~40 s de execução por série + o descanso de cada série. */
private fun estimatedMinutes(w: Workout): Int {
    val sec = w.items.sumOf { item -> item.sets.size * (40 + item.restSec.coerceAtLeast(0)) }
    return ((sec + 59) / 60).coerceAtLeast(if (w.items.isEmpty()) 0 else 1)
}

private fun muscleGroups(w: Workout): List<String> =
    w.items.flatMap { ExerciseCatalog.byId(it.exerciseId)?.primary.orEmpty() }
        .map { it.group.label }
        .distinct()
        .take(3)

private fun daysAgoText(last: Instant?, today: LocalDate): String {
    if (last == null) return "Ainda não feito"
    val days = br.com.rumoaos5km.kmp.ChronoUnit.DAYS.between(Stats.localDate(last), today)
    return when {
        days <= 0L -> "Feito hoje"
        days == 1L -> "Feito ontem"
        else -> "Feito há $days dias"
    }
}

private fun colorFor(s: WorkoutSession, workouts: List<Workout>): Color {
    val w = s.workoutId?.let { id -> workouts.firstOrNull { it.id == id } }
    return if (w != null) workoutColor(w.colorIndex) else BrandBlueLight
}

private fun plural(n: Int, one: String, many: String): String = if (n == 1) "1 $one" else "$n $many"

// ---------------------------------------------------------------- Componentes da tela

/** Treino aberto: "Continuar treino" no topo da tela, em cena com o boneco do exercício atual. */
@Composable
private fun ActiveCard(session: WorkoutSession, now: Instant, onContinue: () -> Unit, modifier: Modifier = Modifier) {
    val minutes = Duration.between(session.start, now).toMinutes().coerceAtLeast(0)
    val done = session.entries.sumOf { e -> e.sets.count { it.done } }
    val total = session.entries.sumOf { it.sets.size }
    val current = session.entries.firstOrNull { e -> e.sets.any { !it.done } } ?: session.entries.lastOrNull()
    val exercise = current?.let { ExerciseCatalog.byId(it.exerciseId) }
    Box(
        modifier
            .fillMaxWidth()
            .sceneBackground(glow = PoppyRed, glowAlpha = 0.16f, glowX = 0.8f, glowY = 0.3f),
    ) {
        if (exercise != null) {
            Mannequin(
                exercise,
                Modifier.align(Alignment.TopEnd).padding(top = Spacing.sm, end = Spacing.sm).size(width = 130.dp, height = 150.dp),
            )
        }
        Column(Modifier.padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                // "Ao vivo": ponto Poppy Red + texto (a cor não é a única pista).
                Box(Modifier.size(8.dp).clip(CircleShape).background(Ember))
                BracketLabel("Treino em andamento", color = EmberText)
            }
            Text(
                session.name,
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = 120.dp),
            )
            if (exercise != null) {
                Text(
                    "Agora: ${exercise.name}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(end = 120.dp),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.lg), modifier = Modifier.padding(top = Spacing.xs)) {
                TwoToneNumber("$minutes", "min")
                TwoToneNumber("$done", "/ $total séries")
            }
            SegmentedProgress(done = done, total = total.coerceAtLeast(1), modifier = Modifier.padding(top = Spacing.xs))
            PrimaryButton(
                text = "Continuar treino",
                onClick = onContinue,
                icon = Icons.Filled.PlayArrow,
                hero = true,
                modifier = Modifier.fillMaxWidth().padding(top = Spacing.sm),
            )
        }
    }
}

/** Cartão herói do treino sugerido: a cena com o boneco do primeiro exercício; um toque em "Iniciar treino" começa. */
@Composable
private fun HeroCard(
    suggestion: Suggestion,
    sessions: List<WorkoutSession>,
    today: LocalDate,
    primary: Boolean,
    onStart: () -> Unit,
) {
    val w = suggestion.workout
    val color = workoutColor(w.colorIndex)
    val sets = w.items.sumOf { it.sets.size }
    val minutes = estimatedMinutes(w)
    val groups = muscleGroups(w)
    val first = w.items.firstNotNullOfOrNull { ExerciseCatalog.byId(it.exerciseId) }

    Box(Modifier.fillMaxWidth().sceneBackground(glow = color, glowAlpha = 0.24f, glowX = 0.5f, glowY = 0.3f)) {
        Column(Modifier.fillMaxWidth()) {
            Box(Modifier.fillMaxWidth().height(230.dp)) {
                if (first != null) {
                    Mannequin(
                        first,
                        Modifier.fillMaxSize().padding(top = Spacing.xl, bottom = Spacing.xs),
                    )
                }
                Row(
                    Modifier.padding(Spacing.lg),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(color))
                    BracketLabel(if (suggestion.isToday) "Treino de hoje" else "Próximo treino", color = TextSecondary)
                }
                if (first != null) {
                    // Legenda da cena, numa pílula escura para não passar por cima do boneco.
                    Text(
                        first.name,
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = Spacing.md)
                            .clip(PillShape)
                            .background(Color(0xB30B0B0B))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
            Column(
                Modifier.padding(start = Spacing.lg, end = Spacing.lg, bottom = Spacing.lg, top = Spacing.sm),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                Text(
                    w.name.ifBlank { "Treino sem nome" },
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (groups.isNotEmpty()) {
                    Text(
                        groups.joinToString(" · ") + " · " + daysAgoText(lastDone(w.id, sessions), today).lowercase(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                }
                Row(
                    Modifier.fillMaxWidth().padding(top = Spacing.xs),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    TwoToneNumber("${w.items.size}", "exerc.")
                    TwoToneNumber("$sets", "séries")
                    TwoToneNumber("$minutes", "min")
                }
                if (primary) {
                    PrimaryButton(
                        text = "Iniciar treino",
                        onClick = onStart,
                        icon = Icons.Filled.PlayArrow,
                        hero = true,
                        modifier = Modifier.fillMaxWidth().padding(top = Spacing.sm),
                    )
                } else {
                    SecondaryButton(
                        text = "Iniciar este treino",
                        onClick = onStart,
                        icon = Icons.Filled.PlayArrow,
                        modifier = Modifier.fillMaxWidth().padding(top = Spacing.xs),
                    )
                }
            }
        }
    }
}

/**
 * "Nesta semana: N" com 7 blocos de segunda a domingo: cheio na cor do treino feito, hachurado no dia
 * planejado e tracejado em hoje. Toque abre o Histórico.
 */
@Composable
private fun WeekCard(
    sessions: List<WorkoutSession>,
    workouts: List<Workout>,
    today: LocalDate,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val monday = Stats.weekStart(today)
    val week = Stats.inRange(sessions, monday, monday.plusDays(6))
    val byDay = week.groupBy { Stats.localDate(it.start) }
    val count = Stats.daysThisWeek(sessions, today)
    val trainedNames = (0..6).filter { byDay.containsKey(monday.plusDays(it.toLong())) }.map { WeekNames[it] }
    val spoken = buildString {
        append("Treinos nesta semana: $count.")
        if (trainedNames.isNotEmpty()) append(" Treinou ${trainedNames.joinToString(", ")}.")
        append(" Toque para abrir o histórico.")
    }

    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().semantics(mergeDescendants = true) { contentDescription = spoken },
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    BracketLabel("Nesta semana")
                    TwoToneNumber("$count", if (count == 1) "treino" else "treinos")
                }
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = TextSecondary,
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (i in 0..6) {
                    val day = monday.plusDays(i.toLong())
                    val daySessions = byDay[day].orEmpty()
                    val fill = daySessions.firstOrNull()?.let { colorFor(it, workouts) }
                    val planned = if (fill == null && !day.isBefore(today)) {
                        workouts.firstOrNull { day.dayOfWeek.value in it.weekdays }?.let { workoutColor(it.colorIndex) }
                    } else {
                        null
                    }
                    DayBlock(
                        letter = WeekLetters[i],
                        fill = fill,
                        planned = planned,
                        isToday = day == today,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun DayBlock(letter: String, fill: Color?, planned: Color?, isToday: Boolean, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(12.dp)
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(shape)
                .background(fill ?: CardHigh)
                .drawBehind {
                    if (planned != null) {
                        // Hachura na cor do treino planejado.
                        val step = 7.dp.toPx()
                        var x = -size.height
                        while (x < size.width) {
                            drawLine(planned.copy(alpha = 0.45f), Offset(x, size.height), Offset(x + size.height, 0f), strokeWidth = 1.5.dp.toPx())
                            x += step
                        }
                    }
                    if (isToday) {
                        drawRoundRect(
                            color = BrandBlue,
                            cornerRadius = CornerRadius(12.dp.toPx()),
                            style = Stroke(width = 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f))),
                        )
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            if (fill != null) {
                // Dia treinado: cor do treino + ✓ (a cor não é a única pista).
                Icon(Icons.Filled.Check, contentDescription = null, tint = onFill(fill), modifier = Modifier.size(18.dp))
            }
        }
        Text(
            letter,
            style = MaterialTheme.typography.labelMedium,
            color = if (isToday) TextPrimary else TextTertiary,
        )
    }
}

/** Uma das últimas sessões; toque abre o relatório. */
@Composable
private fun RecentSessionCard(session: WorkoutSession, color: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val durationSec = Duration.between(session.start, session.end ?: session.start).seconds.coerceAtLeast(0)
    val volume = session.entries.sumOf { e -> e.sets.sumOf { Stats.setVolume(it) } }
    val sets = session.entries.sumOf { e -> e.sets.count { it.done } }
    val date = capitalized(Stats.localDate(session.start).format(ShortDate))
    val kcal = Calories.formatRange(session.kcal)
    val line = buildList {
        add(Stats.formatDuration(durationSec))
        add(plural(sets, "série", "séries"))
        if (volume > 0.0) add(Stats.formatVolume(volume))
    }.joinToString(" · ")

    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Row(Modifier.height(IntrinsicSize.Min), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.padding(start = Spacing.md).size(10.dp).clip(CircleShape).background(color))
            Row(
                Modifier.weight(1f).padding(Spacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
                    Text(
                        session.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        date,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        line,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (kcal != "—") {
                    Spacer(Modifier.width(Spacing.sm))
                    Text(kcal, style = MaterialTheme.typography.labelLarge, color = EmberText)
                }
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Abrir relatório",
                    tint = TextSecondary,
                )
            }
        }
    }
}
