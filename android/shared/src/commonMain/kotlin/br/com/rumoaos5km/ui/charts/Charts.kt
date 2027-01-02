package br.com.rumoaos5km.ui.charts

import br.com.rumoaos5km.kmp.Math
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Cores de apoio dos gráficos. */
object ChartColors {
    val Track = Color(0xFF23262E)
    val Grid = Color(0xFF2A2E37)
    val Label = Color(0xFF8A919E)
}

/** Anima de 0 a 1 quando o valor aparece (gráficos "crescem" ao abrir). */
@Composable
fun rememberReveal(key: Any?): Float {
    val a = remember(key) { Animatable(0f) }
    LaunchedEffect(key) { a.animateTo(1f, tween(900, easing = FastOutSlowInEasing)) }
    return a.value
}

/**
 * Anel de progresso com gradiente e ponta arredondada. `progress` pode passar de 1
 * (meta batida): a volta extra aparece por cima, mais clara.
 */
@Composable
fun RingGauge(
    progress: Float,
    colors: List<Color>,
    modifier: Modifier = Modifier,
    stroke: Dp = 14.dp,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val reveal = rememberReveal(progress)
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val w = stroke.toPx()
            val arcSize = Size(size.minDimension - w, size.minDimension - w)
            val topLeft = Offset((size.width - arcSize.width) / 2, (size.height - arcSize.height) / 2)
            drawArc(ChartColors.Track, 0f, 360f, false, topLeft, arcSize, style = Stroke(w))
            val p = (progress * reveal).coerceAtLeast(0f)
            val first = p.coerceAtMost(1f)
            if (first > 0f) {
                val brush = Brush.sweepGradient(colors + colors.first(), center)
                rotateArc(-90f) {
                    drawArc(brush, 0f, 360f * first, false, topLeft, arcSize, style = Stroke(w, cap = StrokeCap.Round))
                }
            }
            if (p > 1f) {
                rotateArc(-90f) {
                    drawArc(Color.White.copy(alpha = 0.55f), 0f, 360f * (p - 1f).coerceAtMost(1f), false, topLeft, arcSize,
                        style = Stroke(w * 0.45f, cap = StrokeCap.Round))
                }
            }
        }
        content()
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.rotateArc(deg: Float, block: androidx.compose.ui.graphics.drawscope.DrawScope.() -> Unit) {
    rotate(deg, center) { block() }
}

/** Meia-lua com faixas coloridas e um ponteiro (estresse, prontidão). Valor de 0 a 100. */
@Composable
fun ArcGauge(value: Int, bands: List<Color>, modifier: Modifier = Modifier, stroke: Dp = 12.dp) {
    val reveal = rememberReveal(value)
    Canvas(modifier) {
        val w = stroke.toPx()
        val d = minOf(size.width, size.height * 2) - w
        val topLeft = Offset((size.width - d) / 2, w / 2)
        val arc = Size(d, d)
        val gap = 2f
        val seg = (180f - gap * (bands.size - 1)) / bands.size
        bands.forEachIndexed { i, c ->
            drawArc(c.copy(alpha = 0.35f), 180f + i * (seg + gap), seg, false, topLeft, arc, style = Stroke(w, cap = StrokeCap.Butt))
        }
        val v = (value * reveal).coerceIn(0f, 100f)
        val idx = ((v / 100f) * bands.size).toInt().coerceIn(0, bands.size - 1)
        drawArc(bands[idx], 180f, 180f * v / 100f, false, topLeft, arc, style = Stroke(w, cap = StrokeCap.Round))
        val angle = Math.toRadians((180.0 + 180.0 * v / 100.0))
        val r = d / 2
        val c = Offset(topLeft.x + r, topLeft.y + r)
        val tip = Offset(c.x + (r * kotlin.math.cos(angle)).toFloat(), c.y + (r * kotlin.math.sin(angle)).toFloat())
        drawCircle(Color.White, w * 0.55f, tip)
        drawCircle(bands[idx], w * 0.32f, tip)
    }
}

/**
 * Linha com área em gradiente. `xs` e `ys` do mesmo tamanho; `xMin..xMax` define o eixo X
 * (ex.: minutos do dia). `refLine` desenha uma linha tracejada (ex.: FC de repouso).
 */
@Composable
fun AreaChart(
    xs: List<Float>,
    ys: List<Float>,
    color: Color,
    modifier: Modifier = Modifier,
    xMin: Float = xs.minOrNull() ?: 0f,
    xMax: Float = xs.maxOrNull() ?: 1f,
    yMin: Float? = null,
    yMax: Float? = null,
    refLine: Float? = null,
    xLabels: List<Pair<Float, String>> = emptyList(),
    pointColor: ((Float) -> Color)? = null,
    height: Dp = 140.dp,
) {
    val measurer = rememberTextMeasurer()
    val reveal = rememberReveal(ys.size)
    Canvas(modifier.fillMaxWidth().height(height)) {
        if (xs.size < 2) return@Canvas
        val labelH = if (xLabels.isEmpty()) 0f else 16.dp.toPx()
        val h = size.height - labelH
        val lo = yMin ?: (ys.min() - 5f)
        val hi = yMax ?: (ys.max() + 5f)
        val span = (hi - lo).takeIf { it > 0 } ?: 1f
        val xSpan = (xMax - xMin).takeIf { it > 0 } ?: 1f
        fun px(x: Float) = (x - xMin) / xSpan * size.width
        fun py(y: Float) = h - (y - lo) / span * h

        // Grade leve.
        for (i in 1..3) {
            val y = h * i / 4
            drawLine(ChartColors.Grid, Offset(0f, y), Offset(size.width, y), 1f)
        }
        val line = Path()
        val area = Path()
        xs.indices.forEach { i ->
            val p = Offset(px(xs[i]), py(ys[i]))
            if (i == 0) { line.moveTo(p.x, p.y); area.moveTo(p.x, h); area.lineTo(p.x, p.y) } else { line.lineTo(p.x, p.y); area.lineTo(p.x, p.y) }
        }
        area.lineTo(px(xs.last()), h)
        area.close()
        clipRect(right = size.width * reveal) {
            drawPath(area, Brush.verticalGradient(listOf(color.copy(alpha = 0.45f), color.copy(alpha = 0.02f)), endY = h))
            drawPath(line, color, style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round))
            if (pointColor != null) {
                xs.indices.forEach { i -> drawCircle(pointColor(ys[i]), 1.6.dp.toPx(), Offset(px(xs[i]), py(ys[i]))) }
            }
        }
        refLine?.let { r ->
            val y = py(r)
            drawLine(Color.White.copy(alpha = 0.5f), Offset(0f, y), Offset(size.width, y), 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f)))
        }
        val last = Offset(px(xs.last()), py(ys.last()))
        if (reveal >= 0.99f) {
            drawCircle(color.copy(alpha = 0.3f), 7.dp.toPx(), last)
            drawCircle(Color.White, 3.5.dp.toPx(), last)
        }
        xLabels.forEach { (x, text) -> label(measurer, text, Offset(px(x), size.height - labelH + 2.dp.toPx()), center = true) }
    }
}

/** Barras arredondadas com linha de meta. A última barra (hoje) fica destacada. */
@Composable
fun BarChart(
    values: List<Float>,
    labels: List<String>,
    color: Color,
    goal: Float?,
    modifier: Modifier = Modifier,
    height: Dp = 120.dp,
) {
    val measurer = rememberTextMeasurer()
    val reveal = rememberReveal(values)
    Canvas(modifier.fillMaxWidth().height(height)) {
        if (values.isEmpty()) return@Canvas
        val labelH = 16.dp.toPx()
        val h = size.height - labelH
        val max = maxOf(values.max(), goal ?: 0f) * 1.1f
        val slot = size.width / values.size
        val bw = slot * 0.56f
        values.forEachIndexed { i, v ->
            val x = slot * i + (slot - bw) / 2
            val bh = (v / max * h * reveal).coerceAtLeast(3f)
            val hit = goal != null && v >= goal
            val today = i == values.lastIndex
            drawRoundRect(ChartColors.Track, Offset(x, 0f), Size(bw, h), CornerRadius(bw / 2))
            val brush = Brush.verticalGradient(
                if (hit) listOf(Color(0xFF7CF0B0), Color(0xFF22C55E)) else listOf(color, color.copy(alpha = if (today) 0.9f else 0.55f)),
                startY = h - bh, endY = h,
            )
            drawRoundRect(brush, Offset(x, h - bh), Size(bw, bh), CornerRadius(bw / 2))
            label(measurer, labels.getOrElse(i) { "" }, Offset(x + bw / 2, h + 2.dp.toPx()), center = true, bold = today)
        }
        goal?.let { g ->
            val y = h - g / max * h
            drawLine(Color.White.copy(alpha = 0.6f), Offset(0f, y), Offset(size.width, y), 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)))
        }
    }
}

/** Faixa horizontal dividida em zonas (baixo, saudável, alto...) com um marcador no valor. */
@Composable
fun RangeBar(value: Float, ranges: List<Triple<Float, Float, Color>>, modifier: Modifier = Modifier) {
    val reveal = rememberReveal(value)
    Canvas(modifier.fillMaxWidth().height(14.dp)) {
        if (ranges.isEmpty()) return@Canvas
        val lo = ranges.first().first
        val hi = ranges.last().second
        val h = 6.dp.toPx()
        val y = (size.height - h) / 2
        val gap = 2.dp.toPx()
        ranges.forEach { (a, b, c) ->
            val x0 = (a - lo) / (hi - lo) * size.width
            val x1 = (b - lo) / (hi - lo) * size.width
            drawRoundRect(c, Offset(x0, y), Size((x1 - x0 - gap).coerceAtLeast(1f), h), CornerRadius(h / 2))
        }
        val v = lo + ((value.coerceIn(lo, hi) - lo) * reveal)
        val x = (v - lo) / (hi - lo) * size.width
        drawCircle(Color.Black, size.height / 2, Offset(x, size.height / 2))
        drawCircle(Color.White, size.height / 2 - 2.dp.toPx(), Offset(x, size.height / 2))
    }
}

/** Mini linha para tendências (VFC, FC de repouso). */
@Composable
fun Sparkline(values: List<Float>, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        if (values.size < 2) return@Canvas
        val lo = values.min()
        val hi = values.max()
        val span = (hi - lo).takeIf { it > 0 } ?: 1f
        val pad = 3.dp.toPx()
        val path = Path()
        values.forEachIndexed { i, v ->
            val p = Offset(pad + i * (size.width - 2 * pad) / (values.size - 1), pad + (hi - v) / span * (size.height - 2 * pad))
            if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
        }
        drawPath(path, color, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
        val lastP = Offset(size.width - pad, pad + (hi - values.last()) / span * (size.height - 2 * pad))
        drawCircle(color, 3.dp.toPx(), lastP)
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.label(
    measurer: TextMeasurer,
    text: String,
    at: Offset,
    center: Boolean = false,
    bold: Boolean = false,
) {
    val style = TextStyle(
        color = if (bold) Color.White else ChartColors.Label,
        fontSize = 10.sp,
        fontWeight = if (bold) androidx.compose.ui.text.font.FontWeight.Bold else null,
    )
    val layout = measurer.measure(text, style)
    val x = if (center) at.x - layout.size.width / 2 else at.x
    drawText(layout, topLeft = Offset(x.coerceIn(0f, (size.width - layout.size.width).coerceAtLeast(0f)), at.y))
}
