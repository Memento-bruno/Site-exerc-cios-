@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)

package br.com.rumoaos5km.ui.history

import br.com.rumoaos5km.kmp.format
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.rumoaos5km.data.model.WorkoutSession
import br.com.rumoaos5km.data.store.AppRepository
import br.com.rumoaos5km.domain.Calories
import br.com.rumoaos5km.domain.Stats
import br.com.rumoaos5km.ui.components.ConfirmDialog
import br.com.rumoaos5km.ui.components.EmptyState
import br.com.rumoaos5km.ui.components.ScreenHeader
import br.com.rumoaos5km.ui.components.SectionTitle
import br.com.rumoaos5km.ui.components.StatTile
import br.com.rumoaos5km.ui.report.formatHour
import br.com.rumoaos5km.ui.report.formatInt
import br.com.rumoaos5km.ui.report.formatLongDate
import br.com.rumoaos5km.ui.report.formatShortDate
import br.com.rumoaos5km.ui.report.PtBr
import br.com.rumoaos5km.ui.report.formatVolumeNumber
import br.com.rumoaos5km.ui.report.localDateOf
import br.com.rumoaos5km.ui.report.quickStats
import br.com.rumoaos5km.ui.theme.EmberText
import br.com.rumoaos5km.ui.theme.Spacing
import br.com.rumoaos5km.ui.theme.TextSecondary
import br.com.rumoaos5km.ui.theme.TextTertiary
import br.com.rumoaos5km.ui.theme.workoutColor
import kotlinx.coroutines.delay
import br.com.rumoaos5km.kmp.Instant
import br.com.rumoaos5km.kmp.LocalDate
import br.com.rumoaos5km.kmp.YearMonth

private const val PAGE = 10

/** Aba Histórico: calendário com os dias treinados e lista das sessões. */
@Composable
fun HistoryScreen(onOpenSession: (sessionId: String) -> Unit, onStartWorkout: (() -> Unit)? = null) {
    val sessions by AppRepository.sessions.collectAsStateWithLifecycle()
    val workouts by AppRepository.workouts.collectAsStateWithLifecycle()

    // Relógio da tela: "hoje" vira sozinho à meia-noite com o app aberto (mesmo padrão do Início).
    var now by remember { mutableStateOf(Instant.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            now = Instant.now()
        }
    }
    val today = Stats.localDate(now)
    val currentMonth = YearMonth.from(today)
    var monthText by rememberSaveable { mutableStateOf(currentMonth.toString()) }
    val month = remember(monthText) { runCatching { YearMonth.parse(monthText) }.getOrDefault(currentMonth) }
    var selectedText by rememberSaveable { mutableStateOf("") }
    val selected = remember(selectedText) {
        selectedText.takeIf { it.isNotEmpty() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    }
    var pendingDelete by rememberSaveable { mutableStateOf<String?>(null) }
    var visible by rememberSaveable { mutableStateOf(PAGE) }

    // Cor do treino de origem; treino livre ou apagado = cinza neutro.
    val colorById = remember(workouts) { workouts.associate { it.id to workoutColor(it.colorIndex) } }
    fun colorOf(s: WorkoutSession): Color = s.workoutId?.let { colorById[it] } ?: TextTertiary

    val byDay = remember(sessions) { Stats.byDay(sessions).mapValues { e -> e.value.sortedBy { it.start } } }
    val marks = remember(byDay, colorById) {
        byDay.mapValues { e -> e.value.map { DayMark(colorOf(it), it.name) } }
    }
    val monthSessions = remember(sessions, month) { Stats.inRange(sessions, month.atDay(1), month.atEndOfMonth()) }
    val monthStats = remember(monthSessions) { monthSessions.map { quickStats(it) } }
    val daySessions = selected?.takeIf { YearMonth.from(it) == month }?.let { byDay[it].orEmpty() }

    fun goTo(m: YearMonth) {
        monthText = (if (m.isAfter(currentMonth)) currentMonth else m).toString()
        selectedText = ""
    }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(
            title = "Histórico",
            subtitle = when (sessions.size) {
                0 -> "Seus treinos aparecem aqui"
                1 -> "1 treino registrado"
                else -> "${formatInt(sessions.size.toLong())} treinos registrados"
            },
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = Spacing.screen, end = Spacing.screen, bottom = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.list),
        ) {
            item(key = "calendario") {
                MonthCalendar(
                    month = month,
                    today = today,
                    marks = marks,
                    selected = selected,
                    onSelect = { d -> selectedText = if (d == selected) "" else d.toString() },
                    onPrev = { goTo(month.minusMonths(1)) },
                    onNext = { goTo(month.plusMonths(1)) },
                    onToday = { goTo(currentMonth) },
                )
            }

            // Sessões do dia tocado.
            if (selected != null && daySessions != null) {
                item(key = "dia-titulo") { SectionTitle(formatLongDate(selected)) }
                if (daySessions.isEmpty()) {
                    item(key = "dia-vazio") {
                        Text(
                            "Nenhum treino neste dia.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            modifier = Modifier.padding(bottom = Spacing.sm),
                        )
                    }
                } else {
                    items(daySessions, key = { "dia-" + it.id }) { s ->
                        SessionRow(
                            session = s,
                            color = colorOf(s),
                            showDate = false,
                            onOpen = { onOpenSession(s.id) },
                            onDelete = { pendingDelete = s.id },
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
            }

            // Resumo do mês ou estado vazio.
            if (monthSessions.isEmpty()) {
                item(key = "mes-vazio") {
                    when {
                        sessions.isEmpty() -> EmptyState(
                            icon = Icons.Filled.CalendarMonth,
                            title = "Seu calendário está em branco",
                            message = if (onStartWorkout != null) {
                                "Cada treino concluído aparece aqui com a cor do treino."
                            } else {
                                "Cada treino concluído aparece aqui com a cor do treino. Comece um treino pela aba Início ou Treinos."
                            },
                            actionLabel = if (onStartWorkout != null) "Começar um treino" else null,
                            onAction = onStartWorkout,
                            actionIcon = if (onStartWorkout != null) Icons.Filled.PlayArrow else null,
                        )
                        month != currentMonth -> EmptyState(
                            icon = Icons.Outlined.EventBusy,
                            title = "Nenhum treino em ${monthTitle(month).substringBefore(' ').lowercase()}",
                            message = "Escolha outro mês ou volte para o mês atual.",
                            actionLabel = "Voltar para hoje",
                            onAction = { goTo(currentMonth) },
                        )
                        else -> EmptyState(
                            icon = Icons.Outlined.EventBusy,
                            title = "Nenhum treino neste mês ainda",
                            message = "Os treinos deste mês aparecem aqui com a cor de cada treino.",
                            actionLabel = "Ver mês anterior",
                            onAction = { goTo(month.minusMonths(1)) },
                        )
                    }
                }
            } else {
                item(key = "mes-resumo") {
                    Column {
                        SectionTitle("Resumo de ${monthTitle(month).substringBefore(' ').lowercase()}")
                        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                            StatTile(
                                label = "Treinos",
                                value = monthSessions.size.toString(),
                                modifier = Modifier.weight(1f),
                            )
                            val (time, timeUnit) = shortHours(monthStats.sumOf { it.durationSec })
                            val (vol, volUnit) = shortVolume(monthStats.sumOf { it.volumeKg })
                            StatTile(
                                label = "Tempo",
                                value = time,
                                unit = timeUnit,
                                modifier = Modifier.weight(1f),
                            )
                            StatTile(
                                label = "Volume",
                                value = vol,
                                unit = volUnit,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            // Sessões recentes.
            if (sessions.isNotEmpty()) {
                item(key = "recentes-titulo") { SectionTitle("Treinos recentes") }
                items(sessions.take(visible), key = { "rec-" + it.id }) { s ->
                    SessionRow(
                        session = s,
                        color = colorOf(s),
                        showDate = true,
                        onOpen = { onOpenSession(s.id) },
                        onDelete = { pendingDelete = s.id },
                        modifier = Modifier.animateItem(),
                    )
                }
                if (sessions.size > visible) {
                    item(key = "mais") {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            TextButton(onClick = { visible += PAGE }) {
                                Text("Mostrar mais", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }
    }

    val toDelete = pendingDelete?.let { id -> sessions.firstOrNull { it.id == id } }
    if (toDelete != null) {
        ConfirmDialog(
            title = "Excluir este treino?",
            message = "“${toDelete.name}” de ${formatShortDate(localDateOf(toDelete.start))} sai do histórico e do calendário. " +
                "Não dá para desfazer.",
            confirmLabel = "Excluir",
            onConfirm = { AppRepository.deleteSession(toDelete.id) },
            onDismiss = { pendingDelete = null },
            destructive = true,
            icon = Icons.Outlined.Delete,
        )
    }
}

@Composable
private fun SessionRow(
    session: WorkoutSession,
    color: Color,
    showDate: Boolean,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val q = remember(session) { quickStats(session) }
    val date = localDateOf(session.start)
    Card(
        onClick = onOpen,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(Modifier.height(IntrinsicSize.Min), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(4.dp).fillMaxHeight().background(color))
            Column(
                Modifier.weight(1f).padding(start = Spacing.md, top = Spacing.md, bottom = Spacing.md),
                verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
            ) {
                Text(
                    session.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    if (showDate) "${formatShortDate(date)} · ${formatHour(session.start)}" else formatHour(session.start),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = Spacing.xs)) {
                    Icon(Icons.Filled.Timer, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp))
                    Text(
                        " ${Stats.formatDuration(q.durationSec)} · ${q.sets} séries",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    if (q.volumeKg > 0.0) {
                        Text(
                            " · ${formatVolumeNumber(q.volumeKg)} kg",
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                val kcal = Calories.formatRange(session.kcal)
                if (kcal != "—") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, tint = EmberText, modifier = Modifier.size(16.dp))
                        Text(
                            " $kcal (estimativa)",
                            style = MaterialTheme.typography.labelMedium,
                            color = EmberText,
                        )
                    }
                }
            }
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Outlined.Delete,
                    contentDescription = "Excluir treino ${session.name} de ${formatShortDate(date)}",
                    tint = TextTertiary,
                )
            }
        }
    }
}

/** Tempo curto para caber no StatTile de 3 colunas: "45 min", "12h". */
private fun shortHours(sec: Long): Pair<String, String> =
    if (sec < 3600) "${sec / 60}" to "min" else "${sec / 3600}" to "h"

/** Volume curto: "850 kg" ou "4,3 t". */
private fun shortVolume(kg: Double): Pair<String, String> =
    if (kg < 1000) formatVolumeNumber(kg) to "kg"
    else "%.1f".format(PtBr, kg / 1000).replace('.', ',') to "t"
