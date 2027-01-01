@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)

package br.com.rumoaos5km.ui.library

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.rumoaos5km.data.catalog.Category
import br.com.rumoaos5km.data.catalog.Equipment
import br.com.rumoaos5km.data.catalog.EquipmentKind
import br.com.rumoaos5km.data.catalog.Exercise
import br.com.rumoaos5km.data.catalog.ExerciseCatalog
import br.com.rumoaos5km.data.catalog.Level
import br.com.rumoaos5km.data.catalog.Muscle
import br.com.rumoaos5km.data.catalog.MuscleGroup
import br.com.rumoaos5km.data.catalog.Tracking
import br.com.rumoaos5km.data.model.newId
import br.com.rumoaos5km.data.store.AppRepository
import br.com.rumoaos5km.ui.components.Pill
import br.com.rumoaos5km.ui.components.PrimaryButton
import br.com.rumoaos5km.ui.components.SecondaryButton
import br.com.rumoaos5km.ui.theme.CardBg
import br.com.rumoaos5km.ui.theme.Spacing
import br.com.rumoaos5km.ui.theme.TextSecondary
import br.com.rumoaos5km.ui.theme.TextTertiary
import br.com.rumoaos5km.ui.theme.Warning
import br.com.rumoaos5km.ui.theme.categoryColor

/**
 * "Criar exercício": nome, categoria, músculos principais, equipamento e forma de registro.
 * Salva com `AppRepository.saveCustomExercise` (id `"proprio-" + newId()`), entra na busca na hora
 * e fica salvo em `exercicios-proprios.json`. [onCreated] recebe o id novo.
 */
@Composable
fun CreateExerciseSheet(
    onDismiss: () -> Unit,
    onCreated: (id: String) -> Unit,
    initialName: String = "",
) {
    val profile by AppRepository.profile.collectAsStateWithLifecycle()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var name by rememberSaveable { mutableStateOf(initialName) }
    var category by rememberSaveable { mutableStateOf(Category.MUSCULACAO) }
    var tracking by rememberSaveable { mutableStateOf(Tracking.REPS_PESO) }
    var primaryNames by rememberSaveable { mutableStateOf("") }
    var equipmentNames by rememberSaveable { mutableStateOf("") }
    var tried by rememberSaveable { mutableStateOf(false) }

    val primary = remember(primaryNames) { decodeList<Muscle>(primaryNames) }
    val equipment = remember(equipmentNames) { decodeList<Equipment>(equipmentNames) }
    val cleanName = name.trim()
    val duplicate = remember(cleanName) {
        val n = ExerciseCatalog.normalize(cleanName)
        n.isNotEmpty() && ExerciseCatalog.all.any { ExerciseCatalog.normalize(it.name) == n }
    }
    val problem = when {
        cleanName.isEmpty() -> "Dê um nome ao exercício."
        primary.isEmpty() -> "Escolha pelo menos um músculo principal."
        else -> null
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = CardBg) {
        Column(
            Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.screen),
        ) {
            Text("Criar exercício", style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
            Text(
                "Ele fica salvo no seu celular e aparece na busca como \"Próprio\".",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                modifier = Modifier.padding(top = Spacing.xs),
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(60) },
                label = { Text("Nome") },
                singleLine = true,
                isError = tried && cleanName.isEmpty(),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth().padding(top = Spacing.md),
            )
            if (duplicate) {
                Text(
                    "Já existe um exercício com esse nome na biblioteca.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Warning,
                    modifier = Modifier.padding(top = Spacing.xs),
                )
            }

            FormTitle("Categoria")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                // Drills de esporte vêm só da biblioteca (precisam de esporte e posição).
                Category.entries.filter { it != Category.DRILL }.forEach { c ->
                    Pill(c.label, selected = c == category, color = categoryColor(c), onClick = {
                        category = c
                        tracking = defaultTracking(c)
                    })
                }
            }

            FormTitle("Músculos principais")
            MuscleGroup.entries.forEach { g ->
                val muscles = Muscle.entries.filter { it.group == g }
                if (muscles.isNotEmpty()) {
                    Text(
                        g.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = TextTertiary,
                        modifier = Modifier.padding(top = Spacing.sm, bottom = Spacing.xs),
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                        muscles.forEach { m ->
                            Pill(m.label, selected = m in primary, onClick = {
                                primaryNames = encode(primary.toggleList(m))
                            })
                        }
                    }
                }
            }

            FormTitle("Equipamento")
            Text(
                "Nenhum marcado = peso corporal.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
            EquipmentKind.entries.forEach { kind ->
                val list = Equipment.entries.filter { it.kind == kind && it != Equipment.PESO_CORPORAL }
                if (list.isNotEmpty()) {
                    Text(
                        kind.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = TextTertiary,
                        modifier = Modifier.padding(top = Spacing.sm, bottom = Spacing.xs),
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                        list.forEach { e ->
                            Pill(e.label, selected = e in equipment, onClick = {
                                equipmentNames = encode(equipment.toggleList(e))
                            })
                        }
                    }
                }
            }

            FormTitle("Como registrar")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                Tracking.entries.forEach { t ->
                    Pill(t.label, selected = t == tracking, onClick = { tracking = t })
                }
            }

            if (tried && problem != null) {
                Text(
                    problem,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Warning,
                    modifier = Modifier.padding(top = Spacing.md),
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.screen, vertical = Spacing.md),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            SecondaryButton("Cancelar", onClick = onDismiss, modifier = Modifier.weight(1f))
            PrimaryButton(
                "Salvar",
                onClick = {
                    tried = true
                    if (problem == null) {
                        val ex = buildCustomExercise(
                            name = cleanName,
                            category = category,
                            primary = primary,
                            equipment = equipment,
                            tracking = tracking,
                            restSec = profile.defaultRestSec,
                        )
                        AppRepository.saveCustomExercise(ex)
                        onCreated(ex.id)
                    }
                },
                modifier = Modifier.weight(2f),
            )
        }
    }
}

@Composable
private fun FormTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier
            .padding(top = Spacing.lg, bottom = Spacing.sm)
            .semantics { heading() },
    )
}

/** Exercício próprio com padrões sensatos para a categoria. */
fun buildCustomExercise(
    name: String,
    category: Category,
    primary: List<Muscle>,
    equipment: List<Equipment>,
    tracking: Tracking,
    restSec: Int,
): Exercise = Exercise(
    id = "proprio-" + newId(),
    name = name,
    category = category,
    primary = primary,
    secondary = emptyList(),
    equipment = equipment.ifEmpty { listOf(Equipment.PESO_CORPORAL) },
    level = Level.INICIANTE,
    mechanic = null,
    tracking = tracking,
    met = defaultMet(category),
    unilateral = false,
    steps = emptyList(),
    tips = emptyList(),
    mistakes = emptyList(),
    aliases = emptyList(),
    variationOf = null,
    defaultSets = 3,
    defaultReps = when (tracking) {
        Tracking.REPS_PESO, Tracking.REPS -> 10
        else -> null
    },
    defaultSeconds = when (tracking) {
        Tracking.TEMPO -> 30
        Tracking.DISTANCIA_TEMPO -> 600
        else -> null
    },
    defaultRestSec = restSec.coerceIn(0, 600),
    custom = true,
)

private fun defaultMet(c: Category): Double = when (c) {
    Category.MUSCULACAO -> 5.0
    Category.CALISTENIA -> 4.5
    Category.ALONGAMENTO -> 2.3
    Category.MOBILIDADE -> 2.5
    Category.CARDIO -> 7.0
    Category.PLIOMETRIA -> 8.0
    Category.FUNCIONAL -> 6.0
    Category.DRILL -> 6.5
}

private fun defaultTracking(c: Category): Tracking = when (c) {
    Category.MUSCULACAO -> Tracking.REPS_PESO
    Category.CALISTENIA, Category.PLIOMETRIA, Category.FUNCIONAL -> Tracking.REPS
    Category.ALONGAMENTO, Category.MOBILIDADE -> Tracking.TEMPO
    Category.CARDIO -> Tracking.DISTANCIA_TEMPO
    Category.DRILL -> Tracking.REPS
}

private fun <T> List<T>.toggleList(item: T): List<T> = if (item in this) this - item else this + item

private fun encode(list: List<Enum<*>>): String = list.joinToString(",") { it.name }

private inline fun <reified T : Enum<T>> decodeList(s: String): List<T> =
    s.split(',').filter { it.isNotBlank() }.mapNotNull { n -> runCatching { enumValueOf<T>(n) }.getOrNull() }
