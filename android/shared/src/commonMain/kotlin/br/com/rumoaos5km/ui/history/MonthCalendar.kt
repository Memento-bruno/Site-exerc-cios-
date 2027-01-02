@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)

package br.com.rumoaos5km.ui.history

import br.com.rumoaos5km.kmp.format
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.com.rumoaos5km.ui.report.PtBr
import br.com.rumoaos5km.ui.report.capitalizePt
import br.com.rumoaos5km.ui.theme.BrandBlue
import br.com.rumoaos5km.ui.theme.BrandBlueLight
import br.com.rumoaos5km.ui.theme.CardHighest
import br.com.rumoaos5km.ui.theme.Spacing
import br.com.rumoaos5km.ui.theme.TextPrimary
import br.com.rumoaos5km.ui.theme.TextSecondary
import br.com.rumoaos5km.ui.theme.TextTertiary
import br.com.rumoaos5km.ui.theme.onFill
import br.com.rumoaos5km.kmp.LocalDate
import br.com.rumoaos5km.kmp.YearMonth
import br.com.rumoaos5km.kmp.DateTimeFormatter

private val MonthTitle: DateTimeFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", PtBr)
private val DayDescription: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", PtBr)

/** Semana começa na segunda (padrão brasileiro de treino). */
private val WeekLetters = listOf("S", "T", "Q", "Q", "S", "S", "D")
private val WeekNames = listOf("segunda", "terça", "quarta", "quinta", "sexta", "sábado", "domingo")

internal fun monthTitle(m: YearMonth): String = m.format(MonthTitle).capitalizePt()

/** Um treino do dia, para pintar o ponto e descrever o dia para leitores de tela. */
internal data class DayMark(val color: Color, val name: String)

/**
 * Calendário mensal: grade de 7 colunas, ‹ › e deslize para trocar de mês, hoje com borda Powder Blue,
 * dias treinados com a cor do treino (1 treino = círculo preenchido) e 1 ponto por treino abaixo do número.
 */
@Composable
internal fun MonthCalendar(
    month: YearMonth,
    today: LocalDate,
    marks: Map<LocalDate, List<DayMark>>,
    selected: LocalDate?,
    onSelect: (LocalDate) -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onToday: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val canNext = month.isBefore(YearMonth.from(today))
    val prev by rememberUpdatedState(onPrev)
    val next by rememberUpdatedState(onNext)
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = MaterialTheme.shapes.large,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(horizontal = Spacing.sm, vertical = Spacing.sm)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onPrev) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Mês anterior")
                }
                Text(
                    monthTitle(month),
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.weight(1f).semantics { heading() },
                )
                IconButton(onClick = onNext, enabled = canNext) {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Próximo mês",
                        tint = if (canNext) TextPrimary else TextTertiary.copy(alpha = 0.4f),
                    )
                }
            }
            if (month != YearMonth.from(today)) {
                TextButton(onClick = onToday, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text("Voltar para hoje", color = BrandBlueLight, style = MaterialTheme.typography.labelLarge)
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = Spacing.xs)) {
                WeekLetters.forEachIndexed { i, l ->
                    Text(
                        l,
                        style = MaterialTheme.typography.labelMedium,
                        color = TextTertiary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f).semantics { contentDescription = WeekNames[i] },
                    )
                }
            }
            Spacer(Modifier.height(Spacing.xs))
            AnimatedContent(
                targetState = month,
                transitionSpec = {
                    val forward = targetState.isAfter(initialState)
                    val t: ContentTransform =
                        (slideInHorizontally(tween(250)) { w -> if (forward) w / 3 else -w / 3 } + fadeIn(tween(250))) togetherWith
                            (slideOutHorizontally(tween(200)) { w -> if (forward) -w / 3 else w / 3 } + fadeOut(tween(200)))
                    t
                },
                label = "mes",
                modifier = Modifier.pointerInput(canNext) {
                    val threshold = 64.dp.toPx()
                    var total = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { total = 0f },
                        onDragEnd = {
                            if (total > threshold) prev() else if (total < -threshold && canNext) next()
                            total = 0f
                        },
                        onDragCancel = { total = 0f },
                        onHorizontalDrag = { change, amount ->
                            total += amount
                            change.consume()
                        },
                    )
                },
            ) { m ->
                MonthGrid(m, today, marks, selected, onSelect)
            }
        }
    }
}

@Composable
private fun MonthGrid(
    month: YearMonth,
    today: LocalDate,
    marks: Map<LocalDate, List<DayMark>>,
    selected: LocalDate?,
    onSelect: (LocalDate) -> Unit,
) {
    val first = month.atDay(1)
    val offset = first.dayOfWeek.value - 1 // segunda = 0
    val days = month.lengthOfMonth()
    val weeks = (offset + days + 6) / 7
    Column(Modifier.fillMaxWidth()) {
        for (w in 0 until weeks) {
            Row(Modifier.fillMaxWidth()) {
                for (c in 0 until 7) {
                    val n = w * 7 + c - offset + 1
                    Box(Modifier.weight(1f).height(56.dp), contentAlignment = Alignment.Center) {
                        if (n in 1..days) {
                            val date = month.atDay(n)
                            DayCell(
                                date = date,
                                isToday = date == today,
                                isFuture = date.isAfter(today),
                                isSelected = date == selected,
                                marks = marks[date].orEmpty(),
                                onClick = { onSelect(date) },
                            )
                        }
                    }
                }
            }
        }
    }
}

private val DaySquare = androidx.compose.foundation.shape.RoundedCornerShape(12.dp)

@Composable
private fun DayCell(
    date: LocalDate,
    isToday: Boolean,
    isFuture: Boolean,
    isSelected: Boolean,
    marks: List<DayMark>,
    onClick: () -> Unit,
) {
    val fill = when {
        marks.size == 1 -> marks[0].color
        marks.size >= 2 -> CardHighest
        // Mapa de calor: todo dia já passado vira um quadradinho apagado; o dia treinado acende na cor do treino.
        isFuture -> Color.Transparent
        else -> Color(0x12FFFFFF)
    }
    val numberColor = when {
        marks.size == 1 -> onFill(fill)
        isFuture -> TextTertiary
        marks.isEmpty() -> TextSecondary
        else -> TextPrimary
    }
    val ring = when {
        isSelected -> TextPrimary
        isToday -> BrandBlue
        else -> Color.Transparent
    }
    val description = buildString {
        append(date.format(DayDescription))
        if (isToday) append(", hoje")
        when (marks.size) {
            0 -> append(", sem treino")
            1 -> append(", 1 treino: ").append(marks[0].name)
            else -> append(", ${marks.size} treinos: ").append(marks.joinToString(", ") { it.name })
        }
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .size(48.dp, 56.dp)
            .clip(MaterialTheme.shapes.small)
            .then(if (!isFuture) Modifier.clickable(onClick = onClick) else Modifier)
            .clearAndSetSemantics {
                contentDescription = description
                if (!isFuture) role = Role.Button
                this.selected = isSelected
            },
    ) {
        Box(
            Modifier
                .padding(top = 4.dp)
                .size(40.dp)
                .clip(DaySquare)
                .background(fill)
                .border(if (isFuture && !isToday) 1.dp else 2.dp, if (isFuture && ring == Color.Transparent) Color(0x12FFFFFF) else ring, DaySquare),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                date.dayOfMonth.toString(),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (isToday || marks.isNotEmpty()) FontWeight.Bold else FontWeight.Medium,
                color = numberColor,
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier.padding(top = 4.dp).height(6.dp),
        ) {
            marks.take(4).forEach { m ->
                Box(Modifier.size(6.dp).clip(CircleShape).background(m.color))
            }
        }
    }
}
