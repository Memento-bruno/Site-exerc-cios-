package br.com.rumoaos5km.ui.session

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable

/** Treino ao vivo (o treino ativo em AppRepository.active). */
@Composable
fun SessionScreen(onMinimize: () -> Unit, onFinished: (sessionId: String) -> Unit, onDiscarded: () -> Unit, onOpenExercise: (id: String) -> Unit) { Text("Em construção") }
