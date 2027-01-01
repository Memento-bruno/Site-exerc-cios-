@file:OptIn(ExperimentalLayoutApi::class)

package br.com.rumoaos5km.ui.home

import android.content.Context
import br.com.rumoaos5km.data.model.Workout
import br.com.rumoaos5km.domain.plan.TAILORED_NOTES_PREFIX
import br.com.rumoaos5km.ui.plan.lastPlanAnswers
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import br.com.rumoaos5km.domain.plan.EquipmentPreset
import br.com.rumoaos5km.domain.plan.Goal
import br.com.rumoaos5km.domain.plan.PlanRequest
import br.com.rumoaos5km.ui.components.BracketLabel
import br.com.rumoaos5km.ui.components.Pill
import br.com.rumoaos5km.ui.components.PrimaryButton
import br.com.rumoaos5km.ui.components.SecondaryButton
import br.com.rumoaos5km.ui.components.TwoToneNumber
import br.com.rumoaos5km.ui.theme.BrandBlueLight
import br.com.rumoaos5km.ui.theme.Spacing
import br.com.rumoaos5km.ui.theme.TextPrimary
import br.com.rumoaos5km.ui.theme.TextSecondary
import br.com.rumoaos5km.ui.theme.sceneBackground

/**
 * Plano sob medida salvo e que ainda tem treinos na lista (a pessoa pode ter apagado todos).
 * Salvar um plano muda a lista de treinos, então quem chama recalcula quando [workouts] muda.
 */
fun savedTailoredPlan(context: Context, workouts: List<Workout>): PlanRequest? =
    lastPlanAnswers(context)?.takeIf { workouts.any { w -> w.notes.startsWith(TAILORED_NOTES_PREFIX) } }

/** Nome curto do objetivo, para caber nas pílulas do Início. */
internal val Goal.shortLabel: String
    get() = when (this) {
        Goal.HIPERTROFIA -> "Ganhar massa"
        Goal.EMAGRECER -> "Emagrecer"
        Goal.RECOMPOSICAO -> "Definir"
        Goal.FORCA -> "Ficar mais forte"
        Goal.CONDICIONAMENTO -> "Fôlego"
        Goal.SAUDE -> "Saúde"
        Goal.MOBILIDADE -> "Flexibilidade"
    }

/**
 * Começo do "Treino sob medida" no Início: a primeira pergunta (objetivo) já está aqui. Tocar num
 * objetivo abre o questionário na segunda pergunta (equipamentos) e depois vem quantas vezes por semana.
 */
@Composable
internal fun TailoredPlanStartCard(onStart: (Goal?) -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier
            .fillMaxWidth()
            .sceneBackground(shape = MaterialTheme.shapes.large, glowX = 0.85f, glowY = 0.15f, glowAlpha = 0.3f)
            .padding(Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        BracketLabel("Treino sob medida", color = BrandBlueLight)
        Text(
            "Seu treino em 3 perguntas",
            style = MaterialTheme.typography.headlineSmall,
            color = TextPrimary,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            "Seu objetivo, os equipamentos que você tem e quantas vezes por semana vai treinar. O app monta o resto.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.lg),
            modifier = Modifier.padding(top = Spacing.xs),
        ) {
            StepMark("01", "Objetivo")
            StepMark("02", "Equipamentos")
            StepMark("03", "Vezes/semana")
        }
        Text(
            "Qual é o seu objetivo?",
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            modifier = Modifier.padding(top = Spacing.sm),
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            Goal.entries.forEach { g -> Pill(text = g.shortLabel, onClick = { onStart(g) }) }
        }
        PrimaryButton(
            text = "Começar",
            onClick = { onStart(null) },
            icon = Icons.AutoMirrored.Filled.ArrowForward,
            modifier = Modifier.fillMaxWidth().padding(top = Spacing.xs),
        )
    }
}

@Composable
private fun StepMark(number: String, label: String) {
    Column {
        TwoToneNumber(number, null, style = MaterialTheme.typography.titleMedium, color = BrandBlueLight)
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    }
}

/** Plano sob medida já salvo (aba Treinos): o resumo das três respostas e "Refazer". */
@Composable
internal fun TailoredPlanSummaryCard(plan: PlanRequest, onRedo: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier
            .fillMaxWidth()
            .sceneBackground(shape = MaterialTheme.shapes.large, glowX = 0.9f, glowY = 0.5f, glowAlpha = 0.18f)
            .padding(Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        BracketLabel("Seu plano sob medida")
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(plan.goal.label, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text(
                    "${plan.daysPerWeek}x por semana · ${equipmentText(plan.preset)} · ${plan.minutes} min",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
            SecondaryButton(text = "Refazer", onClick = onRedo, icon = Icons.Filled.Refresh)
        }
    }
}

private fun equipmentText(p: EquipmentPreset): String = when (p) {
    EquipmentPreset.ACADEMIA_COMPLETA -> "academia completa"
    EquipmentPreset.MINHA_ACADEMIA -> "meus equipamentos"
    EquipmentPreset.CASA_HALTERES -> "casa com halteres"
    EquipmentPreset.CASA_CORPO -> "só o corpo"
}
