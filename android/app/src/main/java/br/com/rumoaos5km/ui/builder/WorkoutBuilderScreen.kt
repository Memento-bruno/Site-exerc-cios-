package br.com.rumoaos5km.ui.builder

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable

/** Construtor de treino. `workoutId == null` cria um novo. */
@Composable
fun WorkoutBuilderScreen(workoutId: String?, onBack: () -> Unit, onOpenExercise: (id: String) -> Unit) { Text("Em construção") }
