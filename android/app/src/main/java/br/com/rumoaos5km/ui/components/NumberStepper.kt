package br.com.rumoaos5km.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import br.com.rumoaos5km.ui.theme.CardHigh
import br.com.rumoaos5km.ui.theme.CardHighest
import br.com.rumoaos5km.ui.theme.Dimens
import br.com.rumoaos5km.ui.theme.NumberStyles
import br.com.rumoaos5km.ui.theme.Spacing
import br.com.rumoaos5km.ui.theme.TextPrimary
import br.com.rumoaos5km.ui.theme.TextTertiary
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.roundToLong

/** Seletor "− valor +" para inteiros (repetições, séries, segundos). Botões de 56 dp. */
@Composable
fun NumberStepper(
    value: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    step: Int = 1,
    min: Int = 0,
    max: Int = Int.MAX_VALUE,
    label: String? = null,
    unit: String? = null,
    onValueClick: (() -> Unit)? = null,
) {
    StepperLayout(
        number = value.toDouble(),
        text = value.toString(),
        label = label,
        unit = unit,
        canDecrease = value > min,
        canIncrease = value < max,
        onDecrease = { onValueChange((value - step).coerceIn(min, max)) },
        onIncrease = {
            val next = if (max - value < step) max else value + step
            onValueChange(next.coerceIn(min, max))
        },
        onValueClick = onValueClick,
        modifier = modifier,
    )
}

/** Seletor "− valor +" para decimais (carga em kg, distância). Mostra vírgula: "62,5". */
@Composable
fun NumberStepper(
    value: Double,
    onValueChange: (Double) -> Unit,
    modifier: Modifier = Modifier,
    step: Double = 2.5,
    min: Double = 0.0,
    max: Double = 9999.0,
    label: String? = null,
    unit: String? = null,
    onValueClick: (() -> Unit)? = null,
) {
    fun round(v: Double) = (v * 1000.0).roundToLong() / 1000.0
    StepperLayout(
        number = value,
        text = formatStepperNumber(value),
        label = label,
        unit = unit,
        canDecrease = value > min,
        canIncrease = value < max,
        onDecrease = { onValueChange(round(value - step).coerceIn(min, max)) },
        onIncrease = { onValueChange(round(value + step).coerceIn(min, max)) },
        onValueClick = onValueClick,
        modifier = modifier,
    )
}

/** Formata número para exibição em pt-BR sem zeros sobrando: 60.0 → "60", 62.5 → "62,5". */
fun formatStepperNumber(value: Double): String {
    if (value.isNaN() || value.isInfinite()) return "—"
    if (value == Math.floor(value) && kotlin.math.abs(value) < 1e12) return value.toLong().toString()
    return BigDecimal(value).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString().replace('.', ',')
}

@Composable
private fun StepperLayout(
    number: Double,
    text: String,
    label: String?,
    unit: String?,
    canDecrease: Boolean,
    canIncrease: Boolean,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    onValueClick: (() -> Unit)?,
    modifier: Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val buttonColors = IconButtonDefaults.filledTonalIconButtonColors(
        containerColor = CardHighest,
        contentColor = TextPrimary,
        disabledContainerColor = CardHigh,
        disabledContentColor = TextTertiary,
    )
    val spoken = listOfNotNull(label, text, unit).joinToString(" ")
    Column(modifier) {
        if (label != null) {
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = Spacing.xs, bottom = Spacing.xs),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            FilledTonalIconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onDecrease()
                },
                enabled = canDecrease,
                modifier = Modifier.size(Dimens.stepper),
                shape = MaterialTheme.shapes.medium,
                colors = buttonColors,
            ) {
                Icon(Icons.Filled.Remove, contentDescription = "Diminuir ${label.orEmpty()}".trim())
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(Dimens.stepper)
                    .clip(MaterialTheme.shapes.medium)
                    .then(
                        if (onValueClick != null) {
                            Modifier.clickable(onClickLabel = "Digitar valor", role = Role.Button, onClick = onValueClick)
                        } else {
                            Modifier
                        },
                    )
                    .semantics(mergeDescendants = true) { contentDescription = spoken },
                contentAlignment = Alignment.Center,
            ) {
                Row(verticalAlignment = Alignment.Bottom) {
                    AnimatedContent(
                        targetState = number,
                        transitionSpec = {
                            val up = targetState > initialState
                            (slideInVertically { h -> if (up) h / 2 else -h / 2 } + fadeIn()) togetherWith
                                (slideOutVertically { h -> if (up) -h / 2 else h / 2 } + fadeOut())
                        },
                        label = "stepperValue",
                    ) { shown ->
                        Text(formatStepperNumber(shown), style = NumberStyles.Input, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                    }
                    if (unit != null) {
                        Text(
                            unit,
                            style = NumberStyles.UnitLabel,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = Spacing.xs, bottom = 3.dp),
                        )
                    }
                }
            }
            FilledTonalIconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onIncrease()
                },
                enabled = canIncrease,
                modifier = Modifier.size(Dimens.stepper),
                shape = MaterialTheme.shapes.medium,
                colors = buttonColors,
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Aumentar ${label.orEmpty()}".trim())
            }
        }
    }
}
