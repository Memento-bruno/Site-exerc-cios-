package br.com.rumoaos5km.ui.muscle

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import br.com.rumoaos5km.data.catalog.Muscle

/**
 * Corpo de frente e de costas com os músculos coloridos pela intensidade (0..1).
 * Use [forExercise] para um exercício (principal = 1, secundário = 0,5).
 */
@Composable
fun MuscleMap(intensity: Map<Muscle, Float>, modifier: Modifier = Modifier, showLegend: Boolean = true) { Text("Em construção") }

fun forExercise(primary: List<Muscle>, secondary: List<Muscle>): Map<Muscle, Float> =
    secondary.associateWith { 0.5f } + primary.associateWith { 1f }
