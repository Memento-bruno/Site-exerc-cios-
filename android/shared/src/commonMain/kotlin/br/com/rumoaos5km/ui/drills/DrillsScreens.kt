@file:OptIn(ExperimentalLayoutApi::class)

package br.com.rumoaos5km.ui.drills

import br.com.rumoaos5km.ui.theme.sceneBackground
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.SportsBasketball
import androidx.compose.material.icons.filled.SportsFootball
import androidx.compose.material.icons.filled.SportsKabaddi
import androidx.compose.material.icons.filled.SportsMartialArts
import androidx.compose.material.icons.filled.SportsMma
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.SportsGymnastics
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.rumoaos5km.data.catalog.Category
import br.com.rumoaos5km.data.catalog.EquipmentMode
import br.com.rumoaos5km.data.catalog.ExerciseCatalog
import br.com.rumoaos5km.data.catalog.Position
import br.com.rumoaos5km.data.catalog.Sport
import br.com.rumoaos5km.data.catalog.SportKind
import br.com.rumoaos5km.data.store.AppRepository
import br.com.rumoaos5km.domain.DrillWorkout
import br.com.rumoaos5km.ui.components.EmptyState
import br.com.rumoaos5km.ui.components.Pill
import br.com.rumoaos5km.ui.components.PrimaryButton
import br.com.rumoaos5km.ui.components.TopBarBack
import br.com.rumoaos5km.ui.library.EquipmentModeTabs
import br.com.rumoaos5km.ui.library.ExerciseRow
import br.com.rumoaos5km.ui.theme.BrandBlueDark
import br.com.rumoaos5km.ui.theme.CardBg
import br.com.rumoaos5km.ui.theme.DrillColor
import br.com.rumoaos5km.ui.theme.Spacing
import br.com.rumoaos5km.ui.theme.TextPrimary
import br.com.rumoaos5km.ui.theme.TextSecondary
import br.com.rumoaos5km.ui.theme.sportColor

/** Ícone de cada esporte. */
fun sportIcon(sport: Sport): ImageVector = when (sport) {
    Sport.FUTEBOL_AMERICANO -> Icons.Filled.SportsFootball
    Sport.BASQUETE -> Icons.Filled.SportsBasketball
    Sport.FUTEBOL -> Icons.Filled.SportsSoccer
    Sport.CORRIDA -> Icons.AutoMirrored.Filled.DirectionsRun
    Sport.BOXE -> Icons.Filled.SportsMma
    Sport.KARATE -> Icons.Filled.SportsMartialArts
    Sport.JIU_JITSU -> Icons.Filled.SportsKabaddi
    Sport.KRAV_MAGA -> Icons.Filled.SportsGymnastics
}

/** "12 drills" / "1 drill". */
fun drillCount(n: Int) = if (n == 1) "1 drill" else "$n drills"

/** Cartão de entrada na aba Exercícios. */
@Composable
fun DrillsEntryCard(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val total = remember { ExerciseCatalog.all.count { it.category == Category.DRILL } }
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().sceneBackground(shape = MaterialTheme.shapes.large, glowX = 0.1f, glowY = 0.5f, glowAlpha = 0.3f),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = androidx.compose.ui.graphics.Color.Transparent),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Icon(Icons.Filled.SportsSoccer, contentDescription = null, tint = DrillColor, modifier = Modifier.size(28.dp))
            Column(Modifier.weight(1f)) {
                Text("Esportes e lutas", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text(
                    if (total > 0) "${drillCount(total)} para treinar sozinho, com ou sem equipamento"
                    else "Drills para treinar sozinho, com ou sem equipamento",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = DrillColor)
        }
    }
}

/** Lista de esportes, agrupados por tipo (bola, corrida, lutas). */
@Composable
fun DrillsHomeScreen(onBack: () -> Unit, onOpenSport: (Sport) -> Unit) {
    val customs by AppRepository.customExercises.collectAsStateWithLifecycle()
    val counts = remember(customs) {
        val drills = ExerciseCatalog.all.filter { it.sport != null }
        Sport.entries.associateWith { sp ->
            val list = drills.filter { it.sport == sp }
            list.size to list.count { it.noEquipment }
        }
    }
    Column(Modifier.fillMaxSize()) {
        TopBarBack(title = "Esportes e lutas", subtitle = "Drills para treinar sozinho", onBack = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = Spacing.screen, end = Spacing.screen, bottom = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            SportKind.entries.forEach { kind ->
                item(key = "k-" + kind.name) {
                    br.com.rumoaos5km.ui.components.BracketLabel(
                        kind.label,
                        heading = true,
                        modifier = Modifier.padding(top = Spacing.lg, bottom = Spacing.sm),
                    )
                }
                items(Sport.entries.filter { it.kind == kind }, key = { it.name }) { sp ->
                    val (total, none) = counts[sp] ?: (0 to 0)
                    SportCard(sp, total, none, onClick = { onOpenSport(sp) })
                }
            }
        }
    }
}

@Composable
private fun SportCard(sport: Sport, total: Int, none: Int, onClick: () -> Unit) {
    val color = sportColor(sport)
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = 76.dp),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = CardBg),
    ) {
        Row(
            modifier = Modifier.padding(Spacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Box(
                Modifier.size(48.dp).clip(CircleShape).background(color.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(sportIcon(sport), contentDescription = null, tint = color, modifier = Modifier.size(28.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(sport.label, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text(sport.blurb, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Text(
                    if (total == 0) "Em breve" else "${drillCount(total)} · sem equipamento: $none",
                    style = MaterialTheme.typography.labelMedium,
                    color = color,
                    modifier = Modifier.padding(top = Spacing.xs),
                )
            }
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = TextSecondary)
        }
    }
}

/** Drills de um esporte: com/sem equipamento, posição e "montar treino". */
@Composable
fun DrillSportScreen(
    sport: Sport,
    onBack: () -> Unit,
    onOpenExercise: (String) -> Unit,
    onOpenBuilder: (workoutId: String) -> Unit,
    onOpenRunPlan: () -> Unit,
) {
    val customs by AppRepository.customExercises.collectAsStateWithLifecycle()
    val profile by AppRepository.profile.collectAsStateWithLifecycle()
    var mode by rememberSaveable { mutableStateOf(EquipmentMode.TODOS) }
    var positionName by rememberSaveable { mutableStateOf<String?>(null) }
    val position = positionName?.let { n -> Position.entries.firstOrNull { it.name == n } }
    val drills = remember(sport, position, mode, customs) { ExerciseCatalog.drills(sport, position, mode) }
    // Com posição escolhida, os drills da posição vêm antes dos gerais.
    val shown = remember(drills, position) {
        if (position == null) drills else drills.sortedBy { if (position in it.positions) 0 else 1 }
    }

    Column(Modifier.fillMaxSize()) {
        TopBarBack(title = sport.label, subtitle = sport.blurb, onBack = onBack)
        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = Spacing.xl)) {
            if (sport == Sport.CORRIDA) {
                item(key = "plano") {
                    RunPlanEntryCard(onClick = onOpenRunPlan, modifier = Modifier.padding(horizontal = Spacing.screen, vertical = Spacing.sm))
                }
            }
            item(key = "modo") {
                EquipmentModeTabs(mode, onChange = { mode = it }, modifier = Modifier.padding(horizontal = Spacing.screen, vertical = Spacing.sm))
            }
            if (sport.positions.isNotEmpty()) {
                item(key = "posicoes") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = Spacing.screen),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    ) {
                        item(key = "todas") {
                            Pill("Todas as posições", selected = position == null, onClick = { positionName = null })
                        }
                        items(sport.positions, key = { it.name }) { p ->
                            Pill(
                                p.label,
                                selected = p == position,
                                color = sportColor(sport),
                                onClick = { positionName = if (p == position) null else p.name },
                            )
                        }
                    }
                }
            }
            item(key = "contagem") {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = Spacing.screen, vertical = Spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        drillCount(shown.size) + (position?.let { " para ${it.label.lowercase()}" } ?: ""),
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            if (shown.isEmpty()) {
                item(key = "vazio") {
                    EmptyState(
                        icon = Icons.Filled.FitnessCenter,
                        title = "Nenhum drill aqui ainda",
                        message = when {
                            mode != EquipmentMode.TODOS -> "Tente “Todos” ou outra posição."
                            else -> "Os drills deste esporte chegam numa próxima versão."
                        },
                        actionLabel = if (mode != EquipmentMode.TODOS || position != null) "Ver todos" else null,
                        onAction = { mode = EquipmentMode.TODOS; positionName = null },
                    )
                }
            } else {
                item(key = "montar") {
                    PrimaryButton(
                        "Montar treino com estes drills",
                        icon = Icons.AutoMirrored.Filled.PlaylistAdd,
                        onClick = {
                            val w = DrillWorkout.build(sport, position, mode, shown, profile.defaultRestSec) ?: return@PrimaryButton
                            AppRepository.saveWorkout(w)
                            onOpenBuilder(w.id)
                        },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.screen, vertical = Spacing.xs),
                    )
                    Spacer(Modifier.height(Spacing.sm))
                }
                items(shown, key = { it.id }, contentType = { "drill" }) { ex ->
                    ExerciseRow(exercise = ex, onClick = { onOpenExercise(ex.id) })
                }
            }
        }
    }
}

/** Atalho para o plano de corrida. */
@Composable
fun RunPlanEntryCard(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().sceneBackground(shape = MaterialTheme.shapes.large, glowX = 0.1f, glowY = 0.5f, glowAlpha = 0.3f),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = androidx.compose.ui.graphics.Color.Transparent),
    ) {
        Row(
            modifier = Modifier.padding(Spacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Icon(Icons.Filled.Route, contentDescription = null, tint = sportColor(Sport.CORRIDA), modifier = Modifier.size(32.dp))
            Column(Modifier.weight(1f)) {
                Text("Plano para correr mais longe", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text(
                    "Diga quanto corre hoje e onde quer chegar. O app monta as semanas até lá.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
            }
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = sportColor(Sport.CORRIDA))
        }
    }
}
