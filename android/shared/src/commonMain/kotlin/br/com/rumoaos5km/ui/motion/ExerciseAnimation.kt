package br.com.rumoaos5km.ui.motion

import br.com.rumoaos5km.ui.theme.sceneBackground
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import br.com.rumoaos5km.data.catalog.Exercise
import br.com.rumoaos5km.motion.Camera
import br.com.rumoaos5km.motion.DrawOp
import br.com.rumoaos5km.motion.LineOp
import br.com.rumoaos5km.motion.Motion
import br.com.rumoaos5km.motion.MotionRenderer
import br.com.rumoaos5km.motion.OvalOp
import br.com.rumoaos5km.motion.Palette
import br.com.rumoaos5km.motion.PolyOp
import br.com.rumoaos5km.motion.View
import br.com.rumoaos5km.motion.library.MotionLibrary
import br.com.rumoaos5km.ui.components.Pill
import br.com.rumoaos5km.ui.muscle.MuscleMap
import br.com.rumoaos5km.ui.muscle.forExercise
import br.com.rumoaos5km.ui.theme.CardBg
import br.com.rumoaos5km.ui.theme.CardHigh
import br.com.rumoaos5km.ui.theme.Spacing
import br.com.rumoaos5km.ui.theme.TextPrimary
import br.com.rumoaos5km.ui.theme.TextSecondary
import br.com.rumoaos5km.ui.theme.TextTertiary
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sqrt

/** Graus de giro da câmera por pixel arrastado. */
private const val DEG_PER_PX = 0.35f

/** Animação do exercício (boneco 3D) com escolha de câmera; sem animação cadastrada, mostra o mapa muscular. */
@Composable
fun ExerciseAnimation(exercise: Exercise, modifier: Modifier = Modifier) {
    // Uma animação com erro não pode derrubar a tela: cai no mapa muscular.
    val motion = remember(exercise.id) { runCatching { MotionLibrary.get(exercise.id) }.getOrNull() }
    if (motion == null) {
        MuscleMapCard(exercise, modifier)
        return
    }
    MotionPlayer(exercise, motion, modifier)
}

@Composable
private fun MuscleMapCard(exercise: Exercise, modifier: Modifier) {
    val intensity = remember(exercise.id) { forExercise(exercise.primary, exercise.secondary) }
    Box(
        modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(CardBg)
            .padding(vertical = Spacing.md, horizontal = Spacing.sm),
    ) {
        MuscleMap(intensity, Modifier.fillMaxWidth().height(300.dp), showLegend = true)
    }
}

@Composable
private fun MotionPlayer(exercise: Exercise, motion: Motion, modifier: Modifier) {
    val views = remember(motion) { motion.views().ifEmpty { listOf(motion.view) } }
    val bounds = remember(motion) { MotionRenderer.bounds(motion) }
    val onlySide = remember(motion, exercise.unilateral) { if (exercise.unilateral) MotionRenderer.workingSide(motion) else null }
    val primary = remember(exercise.id) { exercise.primary.toSet() }
    val secondary = remember(exercise.id) { exercise.secondary.toSet() }

    var view by remember(motion) { mutableStateOf(motion.view) }
    var playing by remember { mutableStateOf(true) }
    var slow by remember { mutableStateOf(false) }
    var time by remember(motion) { mutableFloatStateOf(0f) }
    val drag = remember(motion) { Animatable(0f) }
    val scope = rememberCoroutineScope()

    // Troca de câmera suave (o arrasto soma por cima).
    val yaw by animateFloatAsState(view.yaw + motion.yawOffset, tween(450), label = "camYaw")
    val pitch by animateFloatAsState(view.pitch, tween(450), label = "camPitch")

    // Relógio contínuo; para sozinho quando a tela sai da composição.
    LaunchedEffect(motion) {
        var last = withFrameNanos { it }
        while (true) {
            withFrameNanos { now ->
                if (playing) time += (now - last) / 1_000_000_000f * (if (slow) 0.5f else 1f)
                last = now
            }
        }
    }

    val description = remember(exercise.id) {
        buildString {
            append("Animação de ").append(exercise.name)
            if (exercise.primary.isNotEmpty()) append(": músculos principais ").append(exercise.primary.joinToString(", ") { it.label })
            if (exercise.secondary.isNotEmpty()) append("; secundários ").append(exercise.secondary.joinToString(", ") { it.label })
            append(". Arraste para girar a câmera.")
        }
    }

    val clipPath = remember { Path() }
    val outlinePath = remember { Path() }
    val polyPath = remember { Path() }

    Column(modifier.fillMaxWidth()) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(340.dp)
                .sceneBackground(shape = MaterialTheme.shapes.large, glowX = 0.5f, glowY = 0.35f, glowAlpha = 0.24f),
        ) {
            Canvas(
                Modifier
                    .fillMaxWidth()
                    .height(340.dp)
                    .semantics { contentDescription = description }
                    .pointerInput(motion) {
                        detectHorizontalDragGestures { change, dx ->
                            change.consume()
                            scope.launch { drag.snapTo(drag.value - dx * DEG_PER_PX) }
                        }
                    }
                    .pointerInput(motion) {
                        detectTapGestures(onDoubleTap = { scope.launch { drag.animateTo(0f, tween(400)) } })
                    },
            ) {
                val cam = Camera(yaw + drag.value, pitch)
                val fit = MotionRenderer.fit(bounds, cam, size.width, size.height)
                val ops = MotionRenderer.frame(motion, time, cam, fit, primary, secondary, density = density, onlySide = onlySide)
                drawOps(ops, clipPath, outlinePath, polyPath)
            }

            // Controles sobre o canvas: pausar e câmera lenta.
            Row(
                Modifier.align(Alignment.TopEnd).padding(Spacing.xs),
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                OverlayButton(
                    description = if (slow) "Câmera lenta ligada (0,5×). Tocar para velocidade normal" else "Velocidade normal (1×). Tocar para câmera lenta",
                    onClick = { slow = !slow },
                ) {
                    Text(
                        if (slow) "0,5×" else "1×",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                    )
                }
                OverlayButton(
                    description = if (playing) "Pausar animação" else "Continuar animação",
                    onClick = { playing = !playing },
                ) {
                    Icon(
                        if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = null,
                        tint = TextPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        // Câmeras.
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(top = Spacing.sm),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            views.forEach { v ->
                Pill(
                    text = v.label,
                    selected = v == view,
                    onClick = {
                        view = v
                        scope.launch { drag.animateTo(0f, tween(400)) }
                    },
                )
            }
        }

        // Legenda + dica de gesto.
        Row(
            Modifier.fillMaxWidth().padding(top = Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LegendDot(Color(Palette.PRIMARY), "Principais")
            Box(Modifier.width(Spacing.md))
            LegendDot(Color(Palette.SECONDARY), "Secundários")
            Box(Modifier.weight(1f))
            Text(
                "Arraste para girar",
                style = MaterialTheme.typography.labelSmall,
                color = TextTertiary,
            )
        }
    }
}

@Composable
private fun OverlayButton(description: String, onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Row(
            Modifier
                .clip(CircleShape)
                .background(CardHigh.copy(alpha = 0.85f))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) { content() }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(color))
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary,
            modifier = Modifier.padding(start = 6.dp),
        )
    }
}

// ---------------------------------------------------------------- Desenho (igual ao AWT da prévia)

internal fun DrawScope.drawOps(ops: List<DrawOp>, clip: Path, outline: Path, poly: Path) {
    // Traços finos: ~1 px em telas comuns, um pouco mais em telas muito densas.
    val thin = (0.5f * density).coerceAtLeast(1f)
    val ovalStroke = Stroke(width = (0.55f * density).coerceAtLeast(1.1f))
    val polyStroke = Stroke(width = thin)
    for (op in ops) when (op) {
        is PolyOp -> {
            if (op.xs.isEmpty()) continue
            poly.reset()
            poly.moveTo(op.xs[0], op.ys[0])
            for (i in 1 until op.xs.size) poly.lineTo(op.xs[i], op.ys[i])
            poly.close()
            drawPath(poly, Color(op.color))
            op.outline?.let { drawPath(poly, Color(it), style = polyStroke) }
        }
        is LineOp -> {
            drawLine(Color(op.color), Offset(op.x0, op.y0), Offset(op.x1, op.y1), strokeWidth = op.width, cap = StrokeCap.Round)
            op.sheen?.let {
                val dx = op.x1 - op.x0; val dy = op.y1 - op.y0
                val l = sqrt(dx * dx + dy * dy).coerceAtLeast(1e-3f)
                val ox = -dy / l * op.width * 0.18f
                val oy = abs(dx / l * op.width * 0.18f)
                drawLine(
                    Color(it),
                    Offset(op.x0 + ox, op.y0 - oy),
                    Offset(op.x1 + ox, op.y1 - oy),
                    strokeWidth = (op.width * 0.35f).coerceAtLeast(0.8f),
                    cap = StrokeCap.Round,
                )
            }
        }
        is OvalOp -> drawOval(op, clip, outline, ovalStroke)
    }
}

private fun DrawScope.drawOval(o: OvalOp, clip: Path, outline: Path, stroke: Stroke) {
    if (o.rx < 0.3f || o.ry < 0.3f) return
    val fill: DrawScope.() -> Unit = {
        withTransform({
            translate(o.cx, o.cy)
            rotate(o.angleDeg, pivot = Offset.Zero)
            scale(o.rx, o.ry, pivot = Offset.Zero)
        }) {
            drawCircle(
                brush = Brush.radialGradient(
                    0f to Color(o.light),
                    0.55f to Color(o.base),
                    1f to Color(o.dark),
                    center = Offset(o.hx, o.hy),
                    radius = 1.55f,
                ),
                radius = 1f,
                center = Offset.Zero,
                alpha = o.alpha.coerceIn(0f, 1f),
            )
        }
    }
    val c = o.clip
    if (c != null) {
        ovalPath(c, clip)
        clipPath(clip) { fill() }
    } else {
        fill()
    }
    o.outline?.let {
        ovalPath(o, outline)
        drawPath(outline, Color(it), style = stroke)
    }
}

private fun ovalPath(o: OvalOp, path: Path) {
    val (xs, ys) = MotionRenderer.ovalPoints(o, 36)
    path.reset()
    path.moveTo(xs[0], ys[0])
    for (i in 1 until xs.size) path.lineTo(xs[i], ys[i])
    path.close()
}
