package br.com.rumoaos5km.ui.motion

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import br.com.rumoaos5km.data.catalog.Exercise
import br.com.rumoaos5km.motion.Camera
import br.com.rumoaos5km.motion.library.MotionLibrary
import br.com.rumoaos5km.motion.MotionRenderer

/**
 * O boneco 3D sem controles, para ser a "cena" de um cartão (Início, treino ao vivo, descanso) ou a
 * miniatura de uma lista. `animate = false` desenha uma pose parada (o meio do movimento), mais leve em listas.
 * Sem fundo próprio: fica por cima do fundo de cena do cartão. Sem animação cadastrada, não desenha nada.
 */
@Composable
fun Mannequin(
    exercise: Exercise,
    modifier: Modifier = Modifier,
    animate: Boolean = true,
    floor: Boolean = true,
    description: String? = null,
) {
    val motion = remember(exercise.id) { runCatching { MotionLibrary.get(exercise.id) }.getOrNull() } ?: return
    val bounds = remember(motion) { MotionRenderer.bounds(motion) }
    val primary = remember(exercise.id) { exercise.primary.toSet() }
    val secondary = remember(exercise.id) { exercise.secondary.toSet() }
    val onlySide = remember(motion, exercise.unilateral) { if (exercise.unilateral) MotionRenderer.workingSide(motion) else null }
    var time by remember(motion) { mutableFloatStateOf(motion.duration * 0.35f) }
    if (animate) {
        LaunchedEffect(motion) {
            var last = withFrameNanos { it }
            while (true) {
                withFrameNanos { now ->
                    time += (now - last) / 1_000_000_000f
                    last = now
                }
            }
        }
    }
    val clip = remember { Path() }
    val outline = remember { Path() }
    val poly = remember { Path() }
    Canvas(modifier.semantics { contentDescription = description ?: "Boneco fazendo ${exercise.name}" }) {
        val cam = Camera(motion.view.yaw + motion.yawOffset, motion.view.pitch)
        val fit = MotionRenderer.fit(bounds, cam, size.width, size.height, pad = 0.06f)
        val ops = MotionRenderer.frame(motion, time, cam, fit, primary, secondary, density = density, floor = floor, onlySide = onlySide)
        drawOps(ops, clip, outline, poly)
    }
}
