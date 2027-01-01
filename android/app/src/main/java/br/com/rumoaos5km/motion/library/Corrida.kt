package br.com.rumoaos5km.motion.library

import br.com.rumoaos5km.motion.Motion

/** Animações dos drills do grupo Corrida (exercícios em assets/exercicios/drills-corrida.json). Lista de ids: android/tools/motion-preview/grupos/Corrida.txt */
object Corrida : MotionGroup {
    override val name = "Corrida"
    override val motions: Map<String, () -> Motion> = mapOf(
    )
}
