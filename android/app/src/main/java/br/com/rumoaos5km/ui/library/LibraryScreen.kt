@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)

package br.com.rumoaos5km.ui.library

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.rumoaos5km.data.catalog.ExerciseCatalog
import br.com.rumoaos5km.data.store.AppRepository
import br.com.rumoaos5km.ui.components.EmptyState
import br.com.rumoaos5km.ui.components.ScreenHeader
import br.com.rumoaos5km.ui.drills.DrillsEntryCard
import br.com.rumoaos5km.ui.theme.BrandBlueLight
import br.com.rumoaos5km.ui.theme.Spacing

/** Aba Exercícios: biblioteca com busca e filtros. */
@Composable
fun LibraryScreen(onOpenExercise: (id: String) -> Unit, onOpenDrills: () -> Unit = {}) {
    val profile by AppRepository.profile.collectAsStateWithLifecycle()
    val customs by AppRepository.customExercises.collectAsStateWithLifecycle()
    val state = rememberLibraryFilterState()
    val gym = profile.availableEquipment
    val hasGym = gym.isNotEmpty()
    val results = rememberSearchResults(state, gym, customs)
    var showFilters by rememberSaveable { mutableStateOf(false) }
    var showCreate by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val focus = LocalFocusManager.current

    // Ao mudar os filtros, volta ao topo da lista.
    ScrollToTopOnFilterChange(state.toFilter(gym), listState)

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(
            title = "Exercícios",
            subtitle = exerciseCount(ExerciseCatalog.all.size),
            actions = {
                IconButton(onClick = { showCreate = true }) {
                    Icon(Icons.Filled.Add, contentDescription = "Criar exercício", tint = BrandBlueLight)
                }
            },
        )
        LibrarySearchField(
            query = state.query,
            onQueryChange = { state.query = it },
            modifier = Modifier.padding(horizontal = Spacing.screen),
        )
        // Some enquanto a pessoa busca/filtra, para a lista ficar com mais espaço.
        if (!state.hasAnyFilter) {
            DrillsEntryCard(
                onClick = { focus.clearFocus(); onOpenDrills() },
                modifier = Modifier.padding(horizontal = Spacing.screen).padding(top = Spacing.sm),
            )
        }
        LibraryFilterBar(
            state = state,
            hasGym = hasGym,
            onOpenFilters = { focus.clearFocus(); showFilters = true },
            modifier = Modifier.padding(top = Spacing.sm),
        )
        ActiveFilterPills(state)
        ResultCountRow(results.size, state)

        if (results.isEmpty()) {
            EmptyState(
                icon = Icons.Filled.SearchOff,
                title = "Nada encontrado",
                message = "Tente outro nome ou remova filtros.",
                actionLabel = "Limpar filtros",
                onAction = { state.clearAll() },
            )
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = Spacing.xl),
            ) {
                items(results, key = { it.id }, contentType = { "exercicio" }) { ex ->
                    ExerciseRow(exercise = ex, onClick = { onOpenExercise(ex.id) })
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
                onOpenExercise(id)
            },
        )
    }
}
