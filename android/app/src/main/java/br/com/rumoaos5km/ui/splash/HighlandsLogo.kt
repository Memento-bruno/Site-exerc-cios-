package br.com.rumoaos5km.ui.splash

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser

/** Transformação de uma peça: translate(tx, ty) rotate(rot) scale(1, sy), como no SVG. */
internal data class Xf(val tx: Float, val ty: Float, val rot: Float, val sy: Float)

internal enum class Kind { Body, Mountains, Rays, Shock }

internal sealed interface Shape {
    val fill: Long?
    val stroke: Long?
    val strokeWidth: Float
    val round: Boolean

    class Circle(val cx: Float, val cy: Float, val r: Float, override val fill: Long?, override val stroke: Long?, override val strokeWidth: Float, override val round: Boolean) : Shape
    class Poly(val points: FloatArray, override val fill: Long?, override val stroke: Long?, override val strokeWidth: Float, override val round: Boolean) : Shape {
        val path: Path by lazy {
            Path().apply {
                moveTo(points[0], points[1])
                var i = 2
                while (i < points.size) { lineTo(points[i], points[i + 1]); i += 2 }
                close()
            }
        }
    }
    class SvgPath(val d: String, override val fill: Long?, override val stroke: Long?, override val strokeWidth: Float, override val round: Boolean) : Shape {
        val path: Path by lazy { PathParser().parsePathString(d).toPath() }
    }
    class Rect(val x: Float, val y: Float, val w: Float, val h: Float, val rx: Float, override val fill: Long?, override val stroke: Long?, override val strokeWidth: Float, override val round: Boolean) : Shape
    class Clip(val r: Float, val children: List<Shape>) : Shape {
        override val fill: Long? = null
        override val stroke: Long? = null
        override val strokeWidth = 0f
        override val round = false
        val clip: Path by lazy { Path().apply { addOval(androidx.compose.ui.geometry.Rect(-r, -r, r, r)) } }
    }
}

/** `frames`: grupos de 5 números (fração do tempo, tx, ty, rot, sy), amostrados do rig do site. */
internal class Part(val name: String, val kind: Kind, val rest: Xf, val frames: FloatArray?, val shapes: List<Shape>)

// Tempos da animação, iguais ao CSS do site (ms).
internal const val LIFT_MS = 3200f
internal const val IMPACT_MS = 2690f
private val ViewBox = Rect(-24f, -32f, 224f, 238f)
private val EaseOut: Easing = CubicBezierEasing(0f, 0f, 0.58f, 1f)
private val MtnEasing: Easing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)
private val ShockEasing: Easing = CubicBezierEasing(0.1f, 0.7f, 0.3f, 1f)

/** Interpola quadros-chave (fração, valores...) com a mesma regra do CSS: easing em cada trecho. */
private fun keyframes(p: Float, stops: FloatArray, values: Array<FloatArray>, easing: Easing): FloatArray {
    val t = p.coerceIn(0f, 1f)
    var i = 0
    while (i < stops.size - 2 && t > stops[i + 1]) i++
    val span = (stops[i + 1] - stops[i]).takeIf { it > 0f } ?: 1f
    val k = easing.transform(((t - stops[i]) / span).coerceIn(0f, 1f))
    return FloatArray(values[i].size) { j -> values[i][j] + (values[i + 1][j] - values[i][j]) * k }
}

private fun bodyXf(part: Part, ms: Float): Xf {
    val f = part.frames ?: return part.rest
    val n = f.size / 5
    val stops = FloatArray(n) { f[it * 5] }
    val vals = Array(n) { floatArrayOf(f[it * 5 + 1], f[it * 5 + 2], f[it * 5 + 3], f[it * 5 + 4]) }
    val v = keyframes(ms / LIFT_MS, stops, vals, LinearEasing)
    return Xf(v[0], v[1], v[2], v[3])
}

/** O logo animado. `ms` é o tempo desde o início; depois de ~3,6 s fica na pose final. */
@Composable
internal fun HighlandsLogo(ms: Float, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val s = minOf(size.width / ViewBox.width, size.height / ViewBox.height)
        val dx = (size.width - ViewBox.width * s) / 2 - ViewBox.left * s
        val dy = (size.height - ViewBox.height * s) / 2 - ViewBox.top * s
        // Tremor do logo inteiro no travamento da pedra.
        val shake = keyframes(
            (ms - IMPACT_MS) / 420f,
            floatArrayOf(0f, 0.15f, 0.35f, 0.55f, 0.75f, 1f),
            arrayOf(floatArrayOf(0f, 0f), floatArrayOf(0f, 5f), floatArrayOf(-3f, -2f), floatArrayOf(3f, 2f), floatArrayOf(-1f, 1f), floatArrayOf(0f, 0f)),
            LinearEasing,
        )
        translate(dx + shake[0] * s, dy + shake[1] * s) {
            scale(s, s, pivot = Offset.Zero) {
                HighlandsParts.forEach { drawPart(it, ms) }
            }
        }
    }
}

private fun DrawScope.drawPart(part: Part, ms: Float) {
    when (part.kind) {
        Kind.Mountains -> {
            val k = MtnEasing.transform((ms / 800f).coerceIn(0f, 1f))
            translate(0f, 40f * (1 - k)) { part.shapes.forEach { drawShape(it, k) } }
        }
        Kind.Rays, Kind.Shock -> {
            val rays = part.kind == Kind.Rays
            val v = if (rays) {
                keyframes((ms - IMPACT_MS) / 800f, floatArrayOf(0f, 0.25f, 1f),
                    arrayOf(floatArrayOf(0.7f, 0f), floatArrayOf(1.2f, 1f), floatArrayOf(1.6f, 0f)), EaseOut)
            } else {
                keyframes((ms - IMPACT_MS) / 900f, floatArrayOf(0f, 0.08f, 1f),
                    arrayOf(floatArrayOf(1f, 0f), floatArrayOf(1.1f, 0.9f), floatArrayOf(3.4f, 0f)), ShockEasing)
            }
            if (v[1] <= 0.001f) return
            scale(v[0], v[0], pivot = Offset(100f, 22f)) { part.shapes.forEach { drawShape(it, v[1]) } }
        }
        Kind.Body -> {
            val x = bodyXf(part, ms)
            translate(x.tx, x.ty) {
                rotate(x.rot, pivot = Offset.Zero) {
                    scale(1f, x.sy, pivot = Offset.Zero) { part.shapes.forEach { drawShape(it, 1f) } }
                }
            }
        }
    }
}

private fun DrawScope.drawShape(shape: Shape, alpha: Float) {
    val stroke = Stroke(
        width = shape.strokeWidth,
        cap = if (shape.round) StrokeCap.Round else StrokeCap.Butt,
        join = if (shape.round) StrokeJoin.Round else StrokeJoin.Miter,
    )
    fun paint(draw: (Color, androidx.compose.ui.graphics.drawscope.DrawStyle) -> Unit) {
        shape.fill?.let { draw(Color(it), Fill) }
        shape.stroke?.let { if (shape.strokeWidth > 0f) draw(Color(it), stroke) }
    }
    when (shape) {
        is Shape.Circle -> paint { c, st -> drawCircle(c, shape.r, Offset(shape.cx, shape.cy), alpha, st) }
        is Shape.Poly -> paint { c, st -> drawPath(shape.path, c, alpha, st) }
        is Shape.SvgPath -> paint { c, st -> drawPath(shape.path, c, alpha, st) }
        is Shape.Rect -> paint { c, st ->
            drawRoundRect(c, Offset(shape.x, shape.y), Size(shape.w, shape.h), CornerRadius(shape.rx, shape.rx), st, alpha)
        }
        is Shape.Clip -> clipPath(shape.clip) { shape.children.forEach { drawShape(it, alpha) } }
    }
}
