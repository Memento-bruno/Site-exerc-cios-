package br.com.rumoaos5km.ui.muscle

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import br.com.rumoaos5km.data.catalog.BodySide
import br.com.rumoaos5km.data.catalog.Muscle
import br.com.rumoaos5km.data.catalog.MuscleGroup
import br.com.rumoaos5km.ui.theme.Black
import br.com.rumoaos5km.ui.theme.MuscleIdle
import br.com.rumoaos5km.ui.theme.OutlineColor
import br.com.rumoaos5km.ui.theme.PureWhite
import br.com.rumoaos5km.ui.theme.Spacing
import br.com.rumoaos5km.ui.theme.TextSecondary
import br.com.rumoaos5km.ui.theme.TextTertiary
import br.com.rumoaos5km.ui.theme.muscleHeat
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Intensidade a partir da qual o músculo conta como "principal" na legenda e na descrição. */
private const val PRIMARY_MIN = 0.75f

/** Espaço entre a figura da frente e a de costas, em unidades do desenho. */
private const val FIGURE_GAP = 18f

/**
 * Corpo de frente e de costas com os músculos coloridos pela intensidade (0..1).
 * Use [forExercise] para um exercício (principal = 1, secundário = 0,5).
 * Ao mudar a intensidade, os músculos "acendem" em ~400 ms.
 */
@Composable
fun MuscleMap(intensity: Map<Muscle, Float>, modifier: Modifier = Modifier, showLegend: Boolean = true) {
    val target = remember(intensity) { resolve(intensity) }
    val progress = remember { Animatable(0f) }
    var from by remember { mutableStateOf(emptyMap<Muscle, Float>()) }
    var to by remember { mutableStateOf(emptyMap<Muscle, Float>()) }
    LaunchedEffect(target) {
        from = blend(from, to, progress.value)
        to = target
        progress.snapTo(0f)
        progress.animateTo(1f, tween(durationMillis = 400, easing = FastOutSlowInEasing))
    }
    val description = remember(intensity) { describe(intensity) }

    Layout(
        modifier = modifier.semantics { contentDescription = description },
        content = {
            Canvas(Modifier) {
                val values = blend(from, to, progress.value)
                drawFigures(values, listOf(BodySide.FRENTE, BodySide.COSTAS))
            }
            if (showLegend) MuscleLegend()
        },
    ) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val legend = measurables.getOrNull(1)?.measure(loose)
        val legendH = legend?.height ?: 0
        val width = if (constraints.hasBoundedWidth) constraints.maxWidth else 320.dp.roundToPx()
        val aspect = (FIGURE_W * 2 + FIGURE_GAP) / FIGURE_H
        val natural = (width / aspect).roundToInt()
        // Altura fixa (ex.: Modifier.height(240.dp)): ocupa tudo. Só largura: usa a proporção natural.
        val wanted = max(natural, constraints.minHeight - legendH)
        val canvasH = if (constraints.hasBoundedHeight) max(0, min(constraints.maxHeight - legendH, wanted)) else wanted
        val canvas = measurables[0].measure(Constraints.fixed(width, canvasH))
        val totalH = (canvasH + legendH).coerceIn(constraints.minHeight, constraints.maxHeight)
        val totalW = width.coerceIn(constraints.minWidth, constraints.maxWidth)
        layout(totalW, totalH) {
            canvas.place(0, 0)
            legend?.place((totalW - legend.width) / 2, canvasH)
        }
    }
}

/**
 * Miniatura de um lado do corpo (lista da biblioteca): mostra a frente ou as costas,
 * conforme o lado do primeiro músculo principal. Sem animação, para rolar leve.
 */
@Composable
fun MuscleThumb(primary: List<Muscle>, secondary: List<Muscle>, modifier: Modifier = Modifier) {
    val values = remember(primary, secondary) { resolve(forExercise(primary, secondary)) }
    val side = primary.firstOrNull()?.side ?: BodySide.FRENTE
    Canvas(modifier) { drawFigures(values, listOf(side)) }
}

fun forExercise(primary: List<Muscle>, secondary: List<Muscle>): Map<Muscle, Float> =
    secondary.associateWith { 0.5f } + primary.associateWith { 1f }

/** Legenda em texto (cor + palavra, nada depende só de cor). */
@Composable
private fun MuscleLegend() {
    Column(
        modifier = Modifier.padding(top = Spacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xl)) {
            Text("Frente", style = MaterialTheme.typography.labelSmall, color = TextTertiary, textAlign = TextAlign.Center)
            Text("Costas", style = MaterialTheme.typography.labelSmall, color = TextTertiary, textAlign = TextAlign.Center)
        }
        Row(
            modifier = Modifier.padding(top = Spacing.xs),
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LegendDot(muscleHeat(1f), "Principal")
            LegendDot(muscleHeat(0.5f), "Secundário")
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
    }
}

// ---------------------------------------------------------------- Desenho

private class Region(val muscles: List<Muscle>, val path: Path)

private object BodyArt {
    val silhouette: Path by lazy { parse(SILHOUETTE) }
    val front: List<Region> by lazy { FRONT_REGIONS.map { Region(it.muscles, parse(it.d)) } }
    val back: List<Region> by lazy { BACK_REGIONS.map { Region(it.muscles, parse(it.d)) } }

    /** Músculos que têm região desenhada. */
    val drawn: Set<Muscle> by lazy { (FRONT_REGIONS + BACK_REGIONS).flatMap { it.muscles }.toSet() }

    private fun parse(d: String): Path = PathParser().parsePathString(d).toPath()
}

private val SilhouetteFill = Black
private val SilhouetteStroke = OutlineColor

private fun DrawScope.drawFigures(values: Map<Muscle, Float>, sides: List<BodySide>) {
    val n = sides.size
    val unitsW = FIGURE_W * n + FIGURE_GAP * (n - 1)
    val s = min(size.width / unitsW, size.height / FIGURE_H)
    if (s <= 0f) return
    val left0 = (size.width - unitsW * s) / 2f
    val top = (size.height - FIGURE_H * s) / 2f - FIGURE_TOP * s
    sides.forEachIndexed { i, side ->
        val left = left0 + i * (FIGURE_W + FIGURE_GAP) * s
        val regions = if (side == BodySide.COSTAS) BodyArt.back else BodyArt.front
        withTransform({
            translate(left, top)
            scale(s, s, pivot = Offset.Zero)
        }) {
            drawPath(BodyArt.silhouette, SilhouetteFill)
            drawPath(BodyArt.silhouette, SilhouetteStroke, style = Stroke(width = 0.7f))
            regions.forEach { r ->
                val v = r.muscles.maxOf { values[it] ?: 0f }
                val fill = muscleHeat(v)
                drawPath(r.path, fill)
                if (v > 0f) {
                    // Contorno suave e um pouco mais claro dá volume ao músculo aceso.
                    drawPath(r.path, lerp(fill, PureWhite, 0.25f).copy(alpha = 0.55f), style = Stroke(width = 0.45f))
                } else {
                    drawPath(r.path, lerp(MuscleIdle, PureWhite, 0.06f), style = Stroke(width = 0.3f))
                }
            }
        }
    }
}

/**
 * Leva cada músculo à região que o desenha. Todo valor de [Muscle] cai numa região:
 * os desenhados vão para a própria; um músculo novo no enum cai no do seu grupo.
 */
internal fun drawnAs(m: Muscle): Muscle = when (m) {
    in BodyArt.drawn -> m
    else -> when (m.group) {
        MuscleGroup.PEITO -> Muscle.PEITORAL
        MuscleGroup.COSTAS -> Muscle.DORSAL
        MuscleGroup.OMBROS -> Muscle.DELTOIDE_LATERAL
        MuscleGroup.BRACOS -> Muscle.BICEPS
        MuscleGroup.CORE -> Muscle.ABDOMEN
        MuscleGroup.PERNAS -> Muscle.QUADRICEPS
        MuscleGroup.GLUTEOS -> Muscle.GLUTEO_MAXIMO
        MuscleGroup.PESCOCO -> Muscle.PESCOCO
        else -> Muscle.ABDOMEN
    }
}

private fun resolve(intensity: Map<Muscle, Float>): Map<Muscle, Float> {
    val out = HashMap<Muscle, Float>()
    intensity.forEach { (m, v) ->
        val t = if (v.isNaN()) 0f else v.coerceIn(0f, 1f)
        val k = drawnAs(m)
        out[k] = max(out[k] ?: 0f, t)
    }
    return out
}

private fun blend(a: Map<Muscle, Float>, b: Map<Muscle, Float>, t: Float): Map<Muscle, Float> {
    if (t >= 1f) return b
    if (t <= 0f) return a
    val keys = a.keys + b.keys
    return keys.associateWith { (a[it] ?: 0f) * (1f - t) + (b[it] ?: 0f) * t }
}

private fun describe(intensity: Map<Muscle, Float>): String {
    val active = intensity.filterValues { it > 0f }
    if (active.isEmpty()) return "Mapa muscular: nenhum músculo destacado"
    val main = active.filterValues { it >= PRIMARY_MIN }.keys.joinToString(", ") { it.label }
    val sec = active.filterValues { it < PRIMARY_MIN }.keys.joinToString(", ") { it.label }
    return buildString {
        append("Mapa muscular.")
        if (main.isNotEmpty()) append(" Principal: ").append(main).append('.')
        if (sec.isNotEmpty()) append(" Secundário: ").append(sec).append('.')
    }
}
