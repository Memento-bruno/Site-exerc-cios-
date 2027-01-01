@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package br.com.rumoaos5km.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.selection.triStateToggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ClearAll
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.state.ToggleableState
import br.com.rumoaos5km.data.catalog.Equipment
import br.com.rumoaos5km.data.catalog.EquipmentKind
import br.com.rumoaos5km.ui.components.Pill
import br.com.rumoaos5km.ui.motion.EquipmentThumbnail
import br.com.rumoaos5km.ui.motion.EquipmentViewerDialog
import br.com.rumoaos5km.ui.theme.Dimens
import br.com.rumoaos5km.ui.theme.Spacing

/** Equipamentos da academia do condomínio do Bruno (briefing). */
internal val CondoPreset: Set<Equipment> = setOf(
    Equipment.PESO_CORPORAL,
    Equipment.LEG_PRESS_45,
    Equipment.CADEIRA_EXTENSORA,
    Equipment.MESA_FLEXORA,
    Equipment.CADEIRA_FLEXORA,
    Equipment.FLEXORA_EM_PE,
    Equipment.CADEIRA_ADUTORA,
    Equipment.CADEIRA_ABDUTORA,
    Equipment.PANTURRILHA_SENTADO,
    Equipment.GLUTEO_MAQUINA,
    Equipment.SMITH,
    Equipment.CROSSOVER,
    Equipment.PUXADOR_ALTO,
    Equipment.REMADA_BAIXA,
    Equipment.PEC_DECK, // peck deck e voador inverso
    Equipment.POLIA,
    Equipment.PARALELAS,
    Equipment.BARRA_FIXA,
    Equipment.ESPALDAR,
    Equipment.BOLA_SUICA,
    Equipment.HALTER,
    Equipment.ANILHA,
    Equipment.BARRA,
    Equipment.BANCO_RETO,
    Equipment.BANCO_INCLINADO, // banco regulável
    Equipment.BANCO_SCOTT,
    Equipment.RACK,
    Equipment.ESTEIRA,
    Equipment.BICICLETA,
    Equipment.ELIPTICO,
)

/** Conjunto efetivo: vazio no perfil significa "tudo disponível". */
internal fun effectiveEquipment(saved: Set<Equipment>): Set<Equipment> =
    if (saved.isEmpty()) Equipment.entries.toSet() else saved

/**
 * Normaliza o que vai para o perfil: tudo marcado vira vazio (sem filtro); nada marcado mantém
 * pelo menos o peso corporal (vazio significaria "tudo").
 */
internal fun normalizeEquipment(selected: Set<Equipment>): Set<Equipment> = when {
    selected.containsAll(Equipment.entries) -> emptySet()
    selected.isEmpty() -> setOf(Equipment.PESO_CORPORAL)
    else -> selected
}

/** Bottom sheet "Minha academia": equipamentos por tipo, com atalhos. Salva a cada toque. */
@Composable
internal fun EquipmentSheet(
    saved: Set<Equipment>,
    onChange: (Set<Equipment>) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val selected = effectiveEquipment(saved)
    var viewing by remember { mutableStateOf<Equipment?>(null) }
    viewing?.let { eq ->
        EquipmentViewerDialog(
            equipment = eq,
            checked = eq in selected,
            onCheckedChange = { on -> onChange(normalizeEquipment(if (on) selected + eq else selected - eq)) },
            onDismiss = { viewing = null },
        )
    }
    val groups = EquipmentKind.entries.mapNotNull { kind ->
        val list = Equipment.entries.filter { it.kind == kind }
        if (list.isEmpty()) null else kind to list
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(Modifier.padding(horizontal = Spacing.screen)) {
            Text(
                "Minha academia",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                "Marque o que tem na sua academia. A biblioteca e as trocas de exercício usam esta lista. Toque na imagem para ver o aparelho em 3D.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = Spacing.xs),
            )
            Text(
                if (saved.isEmpty()) "Todos os ${Equipment.entries.size} equipamentos (sem filtro)"
                else "${selected.size} de ${Equipment.entries.size} equipamentos",
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(top = Spacing.sm),
            )
            FlowRow(
                modifier = Modifier.padding(top = Spacing.sm, bottom = Spacing.sm),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                Pill(
                    text = "Marcar tudo",
                    selected = saved.isEmpty(),
                    onClick = { onChange(emptySet()) },
                    icon = Icons.Filled.DoneAll,
                )
                Pill(
                    text = "Academia do condomínio",
                    selected = saved == CondoPreset,
                    onClick = { onChange(normalizeEquipment(CondoPreset)) },
                    icon = Icons.Filled.Home,
                )
                Pill(
                    text = "Desmarcar tudo",
                    selected = saved == setOf(Equipment.PESO_CORPORAL),
                    onClick = { onChange(normalizeEquipment(emptySet())) },
                    icon = Icons.Filled.ClearAll,
                )
            }
        }
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(start = Spacing.screen, end = Spacing.screen, bottom = Spacing.xl),
        ) {
            groups.forEach { (kind, list) ->
                item(key = "k-" + kind.name) {
                    val inGroup = list.count { it in selected }
                    val state = when (inGroup) {
                        0 -> ToggleableState.Off
                        list.size -> ToggleableState.On
                        else -> ToggleableState.Indeterminate
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = Dimens.touch)
                            .padding(top = Spacing.md)
                            .triStateToggleable(
                                state = state,
                                role = Role.Checkbox,
                                onClick = {
                                    val next = if (state == ToggleableState.On) selected - list.toSet() else selected + list
                                    onChange(normalizeEquipment(next))
                                },
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        br.com.rumoaos5km.ui.components.BracketLabel(
                            kind.label,
                            heading = true,
                            color = br.com.rumoaos5km.ui.theme.TextSecondary,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            "$inGroup/${list.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(end = Spacing.sm),
                        )
                        TriStateCheckbox(state = state, onClick = null)
                    }
                }
                items(list, key = { "e-" + it.name }) { eq ->
                    val checked = eq in selected
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = Dimens.touch)
                            .toggleable(
                                value = checked,
                                role = Role.Checkbox,
                                onValueChange = { on ->
                                    onChange(normalizeEquipment(if (on) selected + eq else selected - eq))
                                },
                            )
                            .padding(start = Spacing.sm, top = Spacing.xs, bottom = Spacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Miniatura 3D: tocar abre o aparelho grande, girando.
                        EquipmentThumbnail(
                            eq,
                            modifier = Modifier
                                .clickable(role = Role.Button, onClickLabel = "Ver em 3D") { viewing = eq }
                                .semantics { contentDescription = "Ver ${eq.label} em 3D" },
                        )
                        Text(
                            eq.label,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f).padding(start = Spacing.md),
                        )
                        Checkbox(checked = checked, onCheckedChange = null)
                    }
                }
            }
        }
    }
}
