@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)

package br.com.rumoaos5km.ui.library

import br.com.rumoaos5km.ui.theme.sceneBackground
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.rumoaos5km.data.catalog.Category
import br.com.rumoaos5km.data.catalog.Equipment
import br.com.rumoaos5km.data.catalog.EquipmentMode
import br.com.rumoaos5km.data.catalog.Sport
import br.com.rumoaos5km.data.catalog.EquipmentKind
import br.com.rumoaos5km.data.catalog.Exercise
import br.com.rumoaos5km.data.catalog.ExerciseCatalog
import br.com.rumoaos5km.data.catalog.ExerciseFilter
import br.com.rumoaos5km.data.catalog.Level
import br.com.rumoaos5km.data.catalog.MuscleGroup
import br.com.rumoaos5km.ui.components.Pill
import br.com.rumoaos5km.ui.components.PrimaryButton
import br.com.rumoaos5km.ui.components.SecondaryButton
import br.com.rumoaos5km.ui.components.SegmentedTabs
import br.com.rumoaos5km.ui.components.Tag
import br.com.rumoaos5km.ui.components.levelColor
import br.com.rumoaos5km.ui.muscle.MuscleThumb
import br.com.rumoaos5km.ui.theme.BrandBlueLight
import br.com.rumoaos5km.ui.theme.CardBg
import br.com.rumoaos5km.ui.theme.Dimens
import br.com.rumoaos5km.ui.theme.PalePine
import br.com.rumoaos5km.ui.theme.Spacing
import br.com.rumoaos5km.ui.theme.TextPrimary
import br.com.rumoaos5km.ui.theme.TextSecondary
import br.com.rumoaos5km.ui.theme.TextTertiary
import br.com.rumoaos5km.ui.theme.categoryColor
import br.com.rumoaos5km.ui.theme.sportColor

/**
 * Estado dos filtros da biblioteca, compartilhado pela aba Exercícios e pelo seletor.
 * Sobrevive à rotação (salvo como texto).
 */
class LibraryFilterState {
    var query by mutableStateOf("")
    var categories by mutableStateOf(emptySet<Category>())
    var groups by mutableStateOf(emptySet<MuscleGroup>())
    var equipment by mutableStateOf(emptySet<Equipment>())
    var levels by mutableStateOf(emptySet<Level>())
    /** "Só da minha academia": usa `UserProfile.availableEquipment`. */
    var onlyMine by mutableStateOf(false)
    var sports by mutableStateOf(emptySet<Sport>())
    /** Todos / só sem equipamento / só com equipamento. */
    var equipmentMode by mutableStateOf(EquipmentMode.TODOS)

    /** Filtros ativos fora a busca e os grupos musculares (para o contador do botão "Filtros"). */
    val sheetCount: Int get() = categories.size + equipment.size + levels.size + sports.size +
        (if (onlyMine) 1 else 0) + (if (equipmentMode != EquipmentMode.TODOS) 1 else 0)

    val hasAnyFilter: Boolean get() = sheetCount > 0 || groups.isNotEmpty() || query.isNotBlank()

    fun toFilter(gym: Set<Equipment>): ExerciseFilter = ExerciseFilter(
        query = query,
        categories = categories,
        groups = groups,
        equipment = equipment,
        levels = levels,
        available = if (onlyMine) gym else emptySet(),
        sports = sports,
        equipmentMode = equipmentMode,
    )

    fun clearAll() {
        query = ""
        clearSheet()
        groups = emptySet()
    }

    fun clearSheet() {
        categories = emptySet()
        equipment = emptySet()
        levels = emptySet()
        onlyMine = false
        sports = emptySet()
        equipmentMode = EquipmentMode.TODOS
    }

    companion object {
        val Saver: Saver<LibraryFilterState, Any> = listSaver(
            save = { s ->
                listOf(
                    s.query,
                    s.categories.joinToString(",") { it.name },
                    s.groups.joinToString(",") { it.name },
                    s.equipment.joinToString(",") { it.name },
                    s.levels.joinToString(",") { it.name },
                    s.onlyMine,
                    s.sports.joinToString(",") { it.name },
                    s.equipmentMode.name,
                )
            },
            restore = { l ->
                LibraryFilterState().apply {
                    query = l.getOrNull(0) as? String ?: ""
                    categories = decode<Category>(l.getOrNull(1) as? String)
                    groups = decode<MuscleGroup>(l.getOrNull(2) as? String)
                    equipment = decode<Equipment>(l.getOrNull(3) as? String)
                    levels = decode<Level>(l.getOrNull(4) as? String)
                    onlyMine = l.getOrNull(5) as? Boolean ?: false
                    sports = decode<Sport>(l.getOrNull(6) as? String)
                    equipmentMode = EquipmentMode.entries.firstOrNull { it.name == l.getOrNull(7) } ?: EquipmentMode.TODOS
                }
            },
        )
    }
}

private inline fun <reified T : Enum<T>> decode(s: String?): Set<T> =
    s.orEmpty().split(',').filter { it.isNotBlank() }
        .mapNotNull { name -> runCatching { enumValueOf<T>(name) }.getOrNull() }
        .toSet()

@Composable
fun rememberLibraryFilterState(): LibraryFilterState =
    rememberSaveable(saver = LibraryFilterState.Saver) { LibraryFilterState() }

/** Resultado da busca com os filtros atuais (recalcula quando filtros ou exercícios próprios mudam). */
@Composable
fun rememberSearchResults(state: LibraryFilterState, gym: Set<Equipment>, customs: List<Exercise>): List<Exercise> {
    val filter = state.toFilter(gym)
    return remember(filter, customs) { ExerciseCatalog.search(filter) }
}

/**
 * Volta a lista ao topo quando os filtros mudam, mas não ao voltar de uma ficha
 * (a última chave fica salva, então a posição da lista se mantém).
 */
@Composable
fun ScrollToTopOnFilterChange(filter: ExerciseFilter, listState: LazyListState) {
    val key = filter.toString()
    var last by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(key) {
        if (last != null && last != key) listState.scrollToItem(0)
        last = key
    }
}

fun <T> Set<T>.toggle(item: T): Set<T> = if (item in this) this - item else this + item

/** "1 exercício" / "128 exercícios". */
fun exerciseCount(n: Int): String = if (n == 1) "1 exercício" else "$n exercícios"

// ---------------------------------------------------------------- Busca

@Composable
fun LibrarySearchField(query: String, onQueryChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val keyboard = LocalSoftwareKeyboardController.current
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier.fillMaxWidth().heightIn(min = 56.dp),
        placeholder = { Text("Buscar exercício ou músculo", color = TextTertiary) },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        trailingIcon = if (query.isNotEmpty()) {
            {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(Icons.Filled.Close, contentDescription = "Limpar busca")
                }
            }
        } else {
            null
        },
        singleLine = true,
        shape = MaterialTheme.shapes.medium,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
    )
}

// ---------------------------------------------------------------- Barra de filtros

/**
 * Linha rolável: "Filtros (n)", "Minha academia" (se o perfil tiver a lista) e um atalho por grupo muscular.
 */
@Composable
fun LibraryFilterBar(
    state: LibraryFilterState,
    hasGym: Boolean,
    onOpenFilters: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = Spacing.screen),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        item(key = "filtros") {
            val n = state.sheetCount
            Pill(
                text = if (n > 0) "Filtros ($n)" else "Filtros",
                selected = n > 0,
                onClick = onOpenFilters,
                icon = Icons.Filled.Tune,
            )
        }
        item(key = "sem-equipamento") {
            Pill(
                text = "Sem equipamento",
                selected = state.equipmentMode == EquipmentMode.SEM,
                onClick = {
                    state.equipmentMode = if (state.equipmentMode == EquipmentMode.SEM) EquipmentMode.TODOS else EquipmentMode.SEM
                },
            )
        }
        if (hasGym) {
            item(key = "academia") {
                Pill(
                    text = "Minha academia",
                    selected = state.onlyMine,
                    onClick = { state.onlyMine = !state.onlyMine },
                    icon = Icons.Filled.Store,
                )
            }
        }
        items(MuscleGroup.entries.toList(), key = { "g-" + it.name }) { g ->
            Pill(
                text = g.label,
                selected = g in state.groups,
                onClick = { state.groups = state.groups.toggle(g) },
            )
        }
    }
}

/** Filtros ativos do painel como pílulas removíveis (toque remove). */
@Composable
fun ActiveFilterPills(state: LibraryFilterState, modifier: Modifier = Modifier) {
    if (state.sheetCount == 0) return
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = Spacing.screen),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        if (state.onlyMine) {
            item(key = "a-academia") {
                Pill("Minha academia", selected = true, onClick = { state.onlyMine = false }, trailingIcon = Icons.Filled.Close)
            }
        }
        if (state.equipmentMode != EquipmentMode.TODOS) {
            item(key = "a-modo") {
                Pill(
                    state.equipmentMode.label,
                    selected = true,
                    onClick = { state.equipmentMode = EquipmentMode.TODOS },
                    trailingIcon = Icons.Filled.Close,
                )
            }
        }
        items(state.sports.toList(), key = { "a-s-" + it.name }) { sp ->
            Pill(
                sp.label,
                selected = true,
                color = sportColor(sp),
                onClick = { state.sports = state.sports - sp },
                trailingIcon = Icons.Filled.Close,
            )
        }
        items(state.categories.toList(), key = { "a-c-" + it.name }) { c ->
            Pill(
                c.label,
                selected = true,
                color = categoryColor(c),
                onClick = { state.categories = state.categories - c },
                trailingIcon = Icons.Filled.Close,
            )
        }
        items(state.equipment.toList(), key = { "a-e-" + it.name }) { e ->
            Pill(e.label, selected = true, onClick = { state.equipment = state.equipment - e }, trailingIcon = Icons.Filled.Close)
        }
        items(state.levels.toList(), key = { "a-l-" + it.name }) { l ->
            Pill(
                l.label,
                selected = true,
                color = levelColor(l),
                onClick = { state.levels = state.levels - l },
                trailingIcon = Icons.Filled.Close,
            )
        }
    }
}

/** "128 exercícios" + "Limpar filtros" (só quando há algum filtro ou busca). */
@Composable
fun ResultCountRow(count: Int, state: LibraryFilterState, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth().heightIn(min = Dimens.touch).padding(start = Spacing.screen, end = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            exerciseCount(count),
            style = MaterialTheme.typography.labelLarge,
            color = TextSecondary,
            modifier = Modifier.weight(1f),
        )
        if (state.hasAnyFilter) {
            TextButton(onClick = { state.clearAll() }) {
                Text("Limpar filtros", color = BrandBlueLight, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

// ---------------------------------------------------------------- Painel de filtros

@Composable
fun LibraryFiltersSheet(
    state: LibraryFilterState,
    hasGym: Boolean,
    resultCount: Int,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CardBg,
    ) {
        Column(
            Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.screen),
        ) {
            Text(
                "Filtros",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )

            // Minha academia
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = Spacing.md)
                    .clip(MaterialTheme.shapes.medium)
                    .clickable(enabled = hasGym, role = Role.Switch) { state.onlyMine = !state.onlyMine }
                    .padding(vertical = Spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f).padding(end = Spacing.md)) {
                    Text("Só da minha academia", style = MaterialTheme.typography.titleSmall)
                    Text(
                        if (hasGym) "Mostra só o que dá para fazer com os seus equipamentos."
                        else "Marque os equipamentos da sua academia no Perfil para usar este filtro.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
                Switch(checked = state.onlyMine && hasGym, onCheckedChange = null, enabled = hasGym)
            }

            SheetGroupTitle("Categoria")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                Category.entries.forEach { c ->
                    Pill(
                        c.label,
                        selected = c in state.categories,
                        color = categoryColor(c),
                        onClick = { state.categories = state.categories.toggle(c) },
                    )
                }
            }

            SheetGroupTitle("Esporte e luta")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                Sport.entries.forEach { sp ->
                    Pill(
                        sp.label,
                        selected = sp in state.sports,
                        color = sportColor(sp),
                        onClick = { state.sports = state.sports.toggle(sp) },
                    )
                }
            }

            SheetGroupTitle("Nível")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                Level.entries.forEach { l ->
                    Pill(
                        l.label,
                        selected = l in state.levels,
                        color = levelColor(l),
                        onClick = { state.levels = state.levels.toggle(l) },
                    )
                }
            }

            SheetGroupTitle("Equipamento")
            EquipmentModeTabs(state.equipmentMode, onChange = { state.equipmentMode = it })
            EquipmentKind.entries.forEach { kind ->
                val list = Equipment.entries.filter { it.kind == kind }
                if (list.isNotEmpty()) {
                    Text(
                        kind.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = TextTertiary,
                        modifier = Modifier.padding(top = Spacing.sm, bottom = Spacing.xs),
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                        list.forEach { e ->
                            Pill(
                                e.label,
                                selected = e in state.equipment,
                                onClick = { state.equipment = state.equipment.toggle(e) },
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(Spacing.md))
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.screen, vertical = Spacing.md),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            SecondaryButton("Limpar", onClick = { state.clearSheet() }, modifier = Modifier.weight(1f))
            PrimaryButton("Ver ${exerciseCount(resultCount)}", onClick = onDismiss, modifier = Modifier.weight(2f))
        }
    }
}

/** Seletor "Todos / Sem equipamento / Com equipamento" (biblioteca, seletor e drills). */
@Composable
fun EquipmentModeTabs(mode: EquipmentMode, onChange: (EquipmentMode) -> Unit, modifier: Modifier = Modifier) {
    SegmentedTabs(
        options = listOf("Todos", "Sem equip.", "Com equip."),
        selectedIndex = mode.ordinal,
        onSelect = { onChange(EquipmentMode.entries[it]) },
        modifier = modifier,
    )
}

@Composable
private fun SheetGroupTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier
            .padding(top = Spacing.lg, bottom = Spacing.sm)
            .semantics { heading() },
    )
}

// ---------------------------------------------------------------- Item da lista

/** "Halteres · Peito" */
fun exerciseSubtitle(e: Exercise): String {
    e.sport?.let { sp ->
        val where = when {
            e.positions.isNotEmpty() -> e.positions.joinToString(", ") { it.label }
            e.noEquipment -> "Sem equipamento"
            else -> e.equipment.firstOrNull { !it.isNone }?.label ?: "Geral"
        }
        return "${sp.label} · $where"
    }
    val eq = e.equipment.firstOrNull { it != Equipment.PESO_CORPORAL } ?: e.equipment.firstOrNull()
    val muscle = e.primary.firstOrNull()
    return listOfNotNull(eq?.label ?: "Sem equipamento", muscle?.group?.label).joinToString(" · ")
}

/**
 * Linha de exercício (≥ 72 dp): miniatura do mapa muscular, nome, "Equipamento · Grupo" e nível.
 * [trailing] mostra o marcador de seleção no seletor.
 */
@Composable
fun ExerciseRow(
    exercise: Exercise,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 92.dp)
            .background(if (selected) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = Spacing.screen, vertical = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val hasMotion = androidx.compose.runtime.remember(exercise.id) {
            br.com.rumoaos5km.motion.library.MotionLibrary.has(exercise.id)
        }
        Box(
            modifier = Modifier
                .size(76.dp)
                .sceneBackground(shape = MaterialTheme.shapes.medium, glowX = 0.5f, glowY = 0.4f, glowAlpha = 0.2f),
            contentAlignment = Alignment.Center,
        ) {
            if (hasMotion) {
                br.com.rumoaos5km.ui.motion.Mannequin(exercise, Modifier.fillMaxSize().padding(4.dp), animate = false, floor = false)
            } else {
                MuscleThumb(exercise.primary, exercise.secondary, Modifier.size(width = 44.dp, height = 60.dp))
            }
        }
        Column(
            Modifier
                .weight(1f)
                .padding(horizontal = Spacing.md),
        ) {
            Text(
                exercise.name,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                exerciseSubtitle(exercise),
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                modifier = Modifier.padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Nível em 3 barras (não mais verde/âmbar/vermelho) e um ponto na cor da categoria.
                br.com.rumoaos5km.ui.components.LevelBars(exercise.level)
                Text(
                    exercise.level.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary,
                    modifier = Modifier.padding(start = 2.dp, end = Spacing.xs),
                )
                val sport = exercise.sport
                if (sport != null) {
                    Tag(sport.label, color = sportColor(sport))
                    if (exercise.noEquipment && exercise.positions.isNotEmpty()) Tag("Sem equip.", color = TextSecondary)
                } else {
                    Box(Modifier.size(6.dp).clip(androidx.compose.foundation.shape.CircleShape).background(categoryColor(exercise.category)))
                    Text(exercise.category.label, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                }
                if (exercise.custom) Tag("Próprio", color = PalePine)
            }
        }
        if (trailing != null) trailing()
    }
}
