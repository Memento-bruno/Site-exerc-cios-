@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)

package br.com.rumoaos5km.ui.builder

import br.com.rumoaos5km.kmp.Math
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.rumoaos5km.data.catalog.Exercise
import br.com.rumoaos5km.data.catalog.Tracking
import br.com.rumoaos5km.data.model.PlannedSet
import br.com.rumoaos5km.data.model.SetType
import br.com.rumoaos5km.data.model.WorkoutItem
import br.com.rumoaos5km.ui.components.NumberStepper
import br.com.rumoaos5km.ui.components.Pill
import br.com.rumoaos5km.ui.components.Tag
import br.com.rumoaos5km.ui.theme.BrandBlue
import br.com.rumoaos5km.ui.theme.BrandBlueLight
import br.com.rumoaos5km.ui.theme.CardBg
import br.com.rumoaos5km.ui.theme.CardHigh
import br.com.rumoaos5km.ui.theme.CardHighest
import br.com.rumoaos5km.ui.theme.Danger
import br.com.rumoaos5km.ui.theme.Dimens
import br.com.rumoaos5km.ui.theme.NumberStyles
import br.com.rumoaos5km.ui.theme.OutlineColor
import br.com.rumoaos5km.ui.theme.OutlineSoft
import br.com.rumoaos5km.ui.theme.PalePine
import br.com.rumoaos5km.ui.theme.Spacing
import br.com.rumoaos5km.ui.theme.TextPrimary
import br.com.rumoaos5km.ui.theme.TextSecondary
import br.com.rumoaos5km.ui.theme.TextTertiary
import br.com.rumoaos5km.ui.theme.Warning
import br.com.rumoaos5km.ui.theme.WorkoutColors
import br.com.rumoaos5km.ui.theme.categoryColor
import br.com.rumoaos5km.ui.theme.onFill

/** Nomes falados das 8 cores de treino (mesma ordem de `WorkoutColors`). */
internal val WorkoutColorNames = listOf("Azul pó", "Vermelho papoula", "Creme", "Azul aço", "Coral", "Areia", "Sálvia", "Lavanda")

internal val WeekdayLabels = listOf("Seg", "Ter", "Qua", "Qui", "Sex", "Sáb", "Dom")

private val RestPresets = listOf(30, 45, 60, 90, 120, 180)

/** Cor do selo de cada tipo de série (o selo também mostra a letra: nada depende só da cor). */
private fun setTypeColor(t: SetType): Color = when (t) {
    SetType.AQUECIMENTO -> Warning
    SetType.DROP -> BrandBlueLight
    SetType.FALHA -> PalePine
    else -> TextPrimary
}

// ------------------------------------------------------------------ Seletor de cor

@Composable
internal fun ColorChooser(selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    // As 8 cores numa linha só (antes a lavanda caía sozinha na segunda linha).
    Row(modifier = modifier.fillMaxWidth()) {
        WorkoutColors.forEachIndexed { i, c ->
            val isSel = i == Math.floorMod(selected, WorkoutColors.size)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(Dimens.touch)
                    .clip(CircleShape)
                    .clickable(role = Role.RadioButton) { onSelect(i) }
                    .semantics {
                        contentDescription = "Cor ${WorkoutColorNames.getOrElse(i) { "${i + 1}" }}"
                        this.selected = isSel
                    },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(c)
                        .then(if (isSel) Modifier.border(Dimens.strokeSelected, PalePine, CircleShape) else Modifier),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isSel) Icon(Icons.Filled.Check, contentDescription = null, tint = onFill(c), modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

// ------------------------------------------------------------------ Campo numérico

/**
 * Campo numérico que aceita vírgula. Guarda o texto digitado (para "62," não virar "62" no meio da
 * digitação) e só devolve números válidos: vazio → null; NaN, infinito e negativo nunca passam.
 */
@Composable
internal fun NumberField(
    value: Double?,
    onChange: (Double?) -> Unit,
    label: String,
    decimal: Boolean,
    modifier: Modifier = Modifier,
    maxLen: Int = if (decimal) 6 else 4,
    placeholder: String? = null,
) {
    var text by remember { mutableStateOf(BuilderLogic.formatDecimal(value)) }
    LaunchedEffect(value) {
        if (BuilderLogic.parseDecimal(text) != value) text = BuilderLogic.formatDecimal(value)
    }
    OutlinedTextField(
        value = text,
        onValueChange = { raw ->
            val clean = BuilderLogic.sanitize(raw, decimal, maxLen)
            text = clean
            onChange(BuilderLogic.parseDecimal(clean))
        },
        modifier = modifier,
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        placeholder = if (placeholder != null) ({ Text(placeholder, color = TextTertiary) }) else null,
        singleLine = true,
        textStyle = NumberStyles.Inline.copy(color = TextPrimary, textAlign = TextAlign.Center),
        keyboardOptions = KeyboardOptions(
            keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number,
            imeAction = ImeAction.Next,
        ),
        shape = MaterialTheme.shapes.small,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = BrandBlue,
            unfocusedBorderColor = OutlineColor,
            focusedLabelColor = BrandBlueLight,
            unfocusedLabelColor = TextSecondary,
            cursorColor = BrandBlue,
        ),
    )
}

// ------------------------------------------------------------------ Linha de série

@Composable
private fun SetRow(
    label: String,
    set: PlannedSet,
    tracking: Tracking,
    canRemove: Boolean,
    onChange: (PlannedSet) -> Unit,
    onDuplicate: () -> Unit,
    onRemove: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        // Selo do tipo: toque abre o menu (tipo, duplicar, remover).
        Box {
            val c = setTypeColor(set.type)
            Box(
                modifier = Modifier
                    .size(Dimens.touch)
                    .clip(MaterialTheme.shapes.small)
                    .background(if (set.type == SetType.NORMAL) CardHighest else c.copy(alpha = 0.18f))
                    .clickable(onClickLabel = "Mudar tipo da série", role = Role.Button) { menu = true }
                    .semantics { contentDescription = "Série $label, ${set.type.label}. Toque para mudar o tipo" },
                contentAlignment = Alignment.Center,
            ) {
                Text(label, style = MaterialTheme.typography.labelLarge, color = c)
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                SetType.entries.forEach { t ->
                    DropdownMenuItem(
                        text = { Text(t.label) },
                        leadingIcon = {
                            if (t == set.type) Icon(Icons.Filled.Check, contentDescription = null, tint = BrandBlueLight)
                            else Spacer(Modifier.size(Dimens.icon))
                        },
                        onClick = { menu = false; onChange(set.copy(type = t)) },
                    )
                }
                HorizontalDivider(color = OutlineSoft)
                DropdownMenuItem(
                    text = { Text("Duplicar série") },
                    leadingIcon = { Icon(Icons.Filled.ContentCopy, contentDescription = null) },
                    onClick = { menu = false; onDuplicate() },
                )
                if (canRemove) {
                    DropdownMenuItem(
                        text = { Text("Remover série", color = Danger) },
                        leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null, tint = Danger) },
                        onClick = { menu = false; onRemove() },
                    )
                }
            }
        }

        when (tracking) {
            Tracking.TEMPO -> {
                NumberField(
                    value = set.seconds?.toDouble(),
                    onChange = { v -> onChange(set.copy(seconds = v?.toInt())) },
                    label = "Tempo (s)",
                    decimal = false,
                    modifier = Modifier.weight(1f),
                )
            }
            Tracking.DISTANCIA_TEMPO -> {
                NumberField(
                    value = set.seconds?.let { it / 60.0 },
                    onChange = { v -> onChange(set.copy(seconds = v?.let { (it * 60).toInt() })) },
                    label = "Tempo (min)",
                    decimal = true,
                    modifier = Modifier.weight(1f),
                )
                NumberField(
                    value = set.distanceM?.toDouble(),
                    onChange = { v -> onChange(set.copy(distanceM = v?.toInt())) },
                    label = "Distância (m)",
                    decimal = false,
                    maxLen = 6,
                    modifier = Modifier.weight(1f),
                )
            }
            else -> {
                NumberField(
                    value = set.reps?.toDouble(),
                    onChange = { v -> onChange(set.copy(reps = v?.toInt())) },
                    label = "Reps",
                    decimal = false,
                    maxLen = 3,
                    modifier = Modifier.weight(1f),
                )
                NumberField(
                    value = set.repsMax?.toDouble(),
                    onChange = { v -> onChange(set.copy(repsMax = v?.toInt())) },
                    label = "Até",
                    decimal = false,
                    maxLen = 3,
                    placeholder = "—",
                    modifier = Modifier.weight(1f),
                )
                if (tracking == Tracking.REPS_PESO) {
                    NumberField(
                        value = set.weightKg,
                        onChange = { v -> onChange(set.copy(weightKg = v)) },
                        label = "kg",
                        decimal = true,
                        modifier = Modifier.weight(1.2f),
                    )
                }
            }
        }
    }
}

// ------------------------------------------------------------------ Card do exercício

@Composable
internal fun ExerciseItemCard(
    item: WorkoutItem,
    exercise: Exercise?,
    position: Int,
    isFirst: Boolean,
    isLast: Boolean,
    inGroup: Boolean,
    linkedToNext: Boolean,
    groupLabel: String?,
    expanded: Boolean,
    onToggle: () -> Unit,
    onChange: (WorkoutItem) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDuplicate: () -> Unit,
    onRemove: () -> Unit,
    onSwap: () -> Unit,
    onToggleGroup: () -> Unit,
    onWarmup: () -> Unit,
    onOpenExercise: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tracking = exercise?.tracking ?: Tracking.REPS_PESO
    val name = exercise?.name ?: "Exercício removido"
    val summary = BuilderLogic.summary(item, tracking)

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = CardBg, contentColor = TextPrimary),
    ) {
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            // Barra do bi-set: liga visualmente os cards do mesmo grupo.
            Box(Modifier.width(4.dp).fillMaxHeight().background(if (inGroup) BrandBlueLight else Color.Transparent))
            Column(Modifier.weight(1f)) {
                // Cabeçalho (toque expande/recolhe).
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClickLabel = if (expanded) "Recolher" else "Editar séries", onClick = onToggle)
                        .padding(start = Spacing.md, end = Spacing.xs, top = Spacing.md, bottom = Spacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier.size(32.dp).clip(CircleShape).background(CardHighest),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("$position", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                    }
                    Column(
                        Modifier.weight(1f).padding(horizontal = Spacing.md),
                        verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
                    ) {
                        Text(name, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(summary, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        val tags = exercise?.primary?.take(2).orEmpty()
                        if (tags.isNotEmpty() || groupLabel != null) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                                modifier = Modifier.padding(top = Spacing.xxs),
                            ) {
                                if (groupLabel != null) Tag(groupLabel, color = BrandBlueLight, icon = Icons.Filled.Link)
                                tags.forEach { m -> Tag(m.label, color = exercise?.let { categoryColor(it.category) } ?: TextSecondary) }
                            }
                        }
                    }
                    // Remover à vista, sem precisar abrir o card e rolar até o fim (o aviso tem "Desfazer").
                    IconButton(onClick = onRemove) {
                        Icon(Icons.Filled.Delete, contentDescription = "Remover $name do treino", tint = Danger)
                    }
                    Icon(
                        if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.padding(end = Spacing.sm),
                    )
                }

                AnimatedVisibility(visible = expanded) {
                    Column(
                        Modifier.fillMaxWidth().padding(start = Spacing.md, end = Spacing.sm, bottom = Spacing.md),
                        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                    ) {
                        HorizontalDivider(color = OutlineSoft)
                        Text("Séries", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                        var work = 0
                        item.sets.forEachIndexed { i, s ->
                            val label = if (s.type == SetType.NORMAL) { work++; "$work" } else {
                                if (s.type != SetType.AQUECIMENTO) work++
                                s.type.short.ifEmpty { "$work" }
                            }
                            SetRow(
                                label = label,
                                set = s,
                                tracking = tracking,
                                canRemove = item.sets.size > 1,
                                onChange = { ns -> onChange(item.copy(sets = item.sets.mapIndexed { j, o -> if (j == i) ns else o })) },
                                onDuplicate = {
                                    val m = item.sets.toMutableList(); m.add(i + 1, s); onChange(item.copy(sets = m))
                                },
                                onRemove = {
                                    if (item.sets.size > 1) onChange(item.copy(sets = item.sets.filterIndexed { j, _ -> j != i }))
                                },
                            )
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                        ) {
                            Pill(
                                text = "Adicionar série",
                                icon = Icons.Filled.Add,
                                onClick = {
                                    val last = item.sets.lastOrNull { it.type != SetType.AQUECIMENTO } ?: item.sets.lastOrNull()
                                        ?: PlannedSet(reps = exercise?.defaultReps ?: 10)
                                    val copy = if (last.type == SetType.AQUECIMENTO) last.copy(type = SetType.NORMAL) else last
                                    if (item.sets.size < 30) onChange(item.copy(sets = item.sets + copy))
                                },
                            )
                            if (item.sets.size > 1) {
                                Pill(
                                    text = "Remover última",
                                    icon = Icons.Filled.Remove,
                                    onClick = { onChange(item.copy(sets = item.sets.dropLast(1))) },
                                )
                            }
                            if (tracking == Tracking.REPS_PESO) {
                                Pill(text = "Sugerir aquecimento", icon = Icons.Filled.Whatshot, color = Warning, onClick = onWarmup)
                            }
                        }

                        Text(
                            "Descanso entre séries",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary,
                            modifier = Modifier.padding(top = Spacing.sm),
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                        ) {
                            RestPresets.forEach { p ->
                                Pill(
                                    text = BuilderLogic.formatSeconds(p),
                                    selected = item.restSec == p,
                                    onClick = { onChange(item.copy(restSec = p)) },
                                )
                            }
                        }
                        NumberStepper(
                            value = item.restSec,
                            onValueChange = { onChange(item.copy(restSec = it)) },
                            step = 15,
                            min = 0,
                            max = 900,
                            unit = "s",
                            label = "Descanso",
                        )
                        if (linkedToNext) {
                            Text(
                                "Bi-set: sem descanso até o próximo exercício. O descanso conta no fim da rodada.",
                                style = MaterialTheme.typography.bodySmall,
                                color = BrandBlueLight,
                            )
                        }

                        OutlinedTextField(
                            value = item.notes,
                            onValueChange = { onChange(item.copy(notes = it.take(300))) },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Nota (ex.: banco no 3, pegada fechada)") },
                            shape = MaterialTheme.shapes.small,
                            minLines = 1,
                            maxLines = 4,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = BrandBlue,
                                unfocusedBorderColor = OutlineColor,
                                focusedLabelColor = BrandBlueLight,
                                unfocusedLabelColor = TextSecondary,
                                cursorColor = BrandBlue,
                            ),
                        )

                        HorizontalDivider(color = OutlineSoft, modifier = Modifier.padding(top = Spacing.xs))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = onMoveUp, enabled = !isFirst) {
                                Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Mover para cima")
                            }
                            IconButton(onClick = onMoveDown, enabled = !isLast) {
                                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Mover para baixo")
                            }
                            Spacer(Modifier.weight(1f))
                            if (exercise != null) {
                                TextButton(onClick = onOpenExercise) {
                                    Icon(Icons.Filled.Info, contentDescription = null, tint = BrandBlueLight, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(Spacing.xs))
                                    Text("Como fazer", color = BrandBlueLight)
                                }
                            }
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                        ) {
                            ActionChip("Trocar", Icons.Filled.SwapHoriz, onSwap)
                            ActionChip("Duplicar", Icons.Filled.ContentCopy, onDuplicate)
                            if (inGroup) {
                                ActionChip("Desagrupar", Icons.Filled.LinkOff, onToggleGroup)
                            } else if (!isLast) {
                                ActionChip("Agrupar com o próximo", Icons.Filled.Link, onToggleGroup)
                            }
                            ActionChip("Remover do treino", Icons.Filled.Delete, onRemove, color = Danger)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionChip(text: String, icon: ImageVector, onClick: () -> Unit, color: Color = TextPrimary) {
    Row(
        modifier = Modifier
            .heightIn(min = Dimens.touch)
            .clip(MaterialTheme.shapes.small)
            .background(CardHigh)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
        Text(text, style = MaterialTheme.typography.labelLarge, color = color)
    }
}

/** Faixa entre dois cards de um bi-set (texto + ícone: não depende só da cor). */
@Composable
internal fun SupersetConnector(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth().padding(vertical = Spacing.xxs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(Icons.Filled.Link, contentDescription = null, tint = BrandBlueLight, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(Spacing.xs))
        Text("sem descanso entre eles", style = MaterialTheme.typography.labelMedium, color = BrandBlueLight)
    }
}

/** Os 7 dias em blocos iguais numa linha (antes o "Dom" quebrava para a linha de baixo). */
@Composable
internal fun WeekdayBlocks(selected: Set<Int>, color: Color, onToggle: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        WeekdayLabels.forEachIndexed { i, label ->
            val day = i + 1
            val sel = day in selected
            Box(
                Modifier
                    .weight(1f)
                    .height(Dimens.touch)
                    .clip(MaterialTheme.shapes.small)
                    .background(if (sel) color else br.com.rumoaos5km.ui.theme.CardHigh)
                    .clickable(role = Role.Checkbox) { onToggle(day) }
                    .semantics { this.selected = sel },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (sel) onFill(color) else TextSecondary,
                    maxLines = 1,
                )
            }
        }
    }
}
