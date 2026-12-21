@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)

package br.com.rumoaos5km.ui.library

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.rumoaos5km.data.store.AppRepository
import br.com.rumoaos5km.ui.components.EmptyState
import br.com.rumoaos5km.ui.components.PrimaryButton
import br.com.rumoaos5km.ui.theme.Black
import br.com.rumoaos5km.ui.theme.BrandBlue
import br.com.rumoaos5km.ui.theme.BrandBlueLight
import br.com.rumoaos5km.ui.theme.OutlineColor
import br.com.rumoaos5km.ui.theme.Spacing
import br.com.rumoaos5km.ui.theme.TextSecondary

/**
 * Seletor de exercícios em tela cheia, usado pelo construtor e pelo treino ao vivo.
 * Padrão: multisseleção (devolve os ids na ordem do toque).
 * [singleSelect] = true (modo "Trocar"): o toque devolve na hora `onDone(listOf(id))`, sem rodapé.
 */
@Composable
fun ExercisePicker(
    onDone: (ids: List<String>) -> Unit,
    onCancel: () -> Unit,
    title: String = "Adicionar exercícios",
    singleSelect: Boolean = false,
) {
    val shownTitle = if (singleSelect && title == "Adicionar exercícios") "Trocar exercício" else title
    val profile by AppRepository.profile.collectAsStateWithLifecycle()
    val customs by AppRepository.customExercises.collectAsStateWithLifecycle()
    val state = rememberLibraryFilterState()
    val gym = profile.availableEquipment
    val hasGym = gym.isNotEmpty()
    val results = rememberSearchResults(state, gym, customs)
    // Ids na ordem em que foram tocados (é a ordem em que entram no treino).
    val selected: SnapshotStateList<String> = rememberSaveable(
        saver = listSaver<SnapshotStateList<String>, String>(save = { it.toList() }, restore = { it.toMutableStateList() }),
    ) { mutableStateListOf() }
    var showFilters by rememberSaveable { mutableStateOf(false) }
    var showCreate by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val focus = LocalFocusManager.current

    BackHandler(onBack = onCancel)
    ScrollToTopOnFilterChange(state.toFilter(gym), listState)

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize()) {
            // Topo: fechar (Cancelar), título com contador e "Criar".
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = Spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onCancel) {
                    Icon(Icons.Filled.Close, contentDescription = "Cancelar")
                }
                Column(Modifier.weight(1f).padding(horizontal = Spacing.xs)) {
                    Text(
                        shownTitle,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        if (singleSelect) "Toque para escolher" else selectedLabel(selected.size),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
                TextButton(onClick = { showCreate = true }) {
                    Icon(Icons.Filled.Add, contentDescription = null, tint = BrandBlueLight, modifier = Modifier.size(18.dp))
                    Text(" Criar", color = BrandBlueLight, style = MaterialTheme.typography.labelLarge)
                }
            }
            LibrarySearchField(
                query = state.query,
                onQueryChange = { state.query = it },
                modifier = Modifier.padding(horizontal = Spacing.screen),
            )
            LibraryFilterBar(
                state = state,
                hasGym = hasGym,
                onOpenFilters = { focus.clearFocus(); showFilters = true },
                modifier = Modifier.padding(top = Spacing.sm),
            )
            ActiveFilterPills(state)
            ResultCountRow(results.size, state)

            Box(Modifier.weight(1f).fillMaxWidth()) {
                if (results.isEmpty()) {
                    Column {
                        EmptyState(
                            icon = Icons.Filled.SearchOff,
                            title = "Nada encontrado",
                            message = "Tente outro nome, remova filtros ou crie o seu próprio exercício.",
                            actionLabel = "Criar exercício",
                            onAction = { showCreate = true },
                            actionIcon = Icons.Filled.Add,
                        )
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = Spacing.md),
                    ) {
                        items(results, key = { it.id }, contentType = { "exercicio" }) { ex ->
                            if (singleSelect) {
                                ExerciseRow(
                                    exercise = ex,
                                    onClick = { onDone(listOf(ex.id)) },
                                )
                            } else {
                                val order = selected.indexOf(ex.id)
                                val isSelected = order >= 0
                                ExerciseRow(
                                    exercise = ex,
                                    selected = isSelected,
                                    onClick = { if (isSelected) selected.remove(ex.id) else selected.add(ex.id) },
                                    modifier = Modifier.semantics {
                                        stateDescription = if (isSelected) "Selecionado, ${order + 1}º" else "Não selecionado"
                                    },
                                    trailing = { SelectionMark(if (isSelected) order + 1 else null) },
                                )
                            }
                        }
                    }
                }
            }

            if (!singleSelect) {
                HorizontalDivider(color = OutlineColor)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.screen, vertical = Spacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (selected.isNotEmpty()) {
                        TextButton(onClick = { selected.clear() }) {
                            Text("Limpar", color = BrandBlueLight, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    PrimaryButton(
                        text = if (selected.isEmpty()) "Adicionar" else "Adicionar ${selected.size}",
                        onClick = { onDone(selected.toList()) },
                        enabled = selected.isNotEmpty(),
                        icon = Icons.Filled.Check,
                        modifier = Modifier.weight(1f).padding(start = Spacing.sm),
                    )
                }
            }
        }
    }

    if (showFilters) {
        LibraryFiltersSheet(
            state = state,
            hasGym = hasGym,
            resultCount = results.size,
            onDismiss = { showFilters = false },
        )
    }
    if (showCreate) {
        CreateExerciseSheet(
            initialName = state.query.trim(),
            onDismiss = { showCreate = false },
            onCreated = { id ->
                showCreate = false
                if (singleSelect) onDone(listOf(id))
                else if (id !in selected) selected.add(id)
            },
        )
    }
}

/** Círculo de seleção: vazio ou com o número da ordem (1, 2, 3…). */
@Composable
private fun SelectionMark(number: Int?) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .then(
                if (number != null) Modifier.background(BrandBlue)
                else Modifier.border(2.dp, OutlineColor, CircleShape),
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (number != null) {
            Text("$number", style = MaterialTheme.typography.labelLarge, color = Black)
        }
    }
}

private fun selectedLabel(n: Int): String = when (n) {
    0 -> "Toque para selecionar"
    1 -> "1 selecionado"
    else -> "$n selecionados"
}
