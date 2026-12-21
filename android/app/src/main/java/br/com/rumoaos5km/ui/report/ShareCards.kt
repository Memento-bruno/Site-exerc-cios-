package br.com.rumoaos5km.ui.report

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.rumoaos5km.ui.theme.CardHigh
import br.com.rumoaos5km.ui.theme.CardHighest
import br.com.rumoaos5km.ui.theme.EmberText
import br.com.rumoaos5km.ui.theme.MidnightNavy
import br.com.rumoaos5km.ui.theme.PoppyRed
import br.com.rumoaos5km.ui.theme.PureWhite
import br.com.rumoaos5km.ui.theme.RavenBlack
import br.com.rumoaos5km.ui.theme.SoftBlue
import br.com.rumoaos5km.ui.theme.TextSecondary

/*
 * Os 3 layouts de imagem do relatório (decisão do CEO): Stories 9:16, Quadrado 1:1 e Adesivo transparente.
 * A prévia tem tamanho fixo em dp. A exportação é desenhada numa cópia invisível do card, composta com
 * densidade própria para sair com exatamente 1080 px de largura (texto e ícones nítidos, sem ampliar bitmap).
 * Todo texto da imagem tem ≥ 14 sp e a escala de fonte do sistema é ignorada no card (imagem previsível).
 */

internal enum class ShareLayout(val label: String, val hint: String, val width: Dp, val height: Dp, val fileKey: String) {
    STORIES("Stories", "9:16 · feito para os Stories", 288.dp, 512.dp, "stories"),
    QUADRADO("Quadrado", "1:1 · para o feed", 320.dp, 320.dp, "quadrado"),
    ADESIVO("Adesivo", "Fundo transparente · cole sobre a sua foto", 300.dp, 300.dp, "adesivo"),
}

/** O que vai escrito no card. Valores já formatados em pt-BR. */
internal data class ShareData(
    val name: String,
    val date: String,
    val duration: String,
    /** Faixa de calorias sem unidade ("270–350") ou "—". */
    val kcal: String,
    /** Terceiro número: volume em kg, ou repetições quando o treino não tem carga. */
    val thirdLabel: String,
    val thirdValue: String,
    val thirdUnit: String,
    val sets: Int,
    val exercises: Int,
    val records: Int,
    val accent: Color,
    /** Até 3 linhas "Supino reto · 80 kg × 6". */
    val highlights: List<String>,
)

private val Wordmark = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Black, letterSpacing = 3.sp)
private val Overline = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
private val Body = TextStyle(fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium)

private fun number(size: TextUnit) = TextStyle(
    fontSize = size,
    lineHeight = size * 1.08f,
    fontWeight = FontWeight.Black,
    letterSpacing = (-0.5).sp,
    fontFeatureSettings = "tnum",
)

/**
 * Prévia do card escolhido. Uma cópia invisível do card, na resolução final (1080 px de largura),
 * é gravada em [layer] a cada desenho; para exportar chame `captureLayer(layer)`.
 * O Adesivo é desenhado sem fundo (o xadrez da prévia fica fora da captura).
 */
@Composable
internal fun ShareCardPreview(layout: ShareLayout, data: ShareData, layer: GraphicsLayer, modifier: Modifier = Modifier) {
    val density = LocalDensity.current
    // Fonte fixa no card: a imagem sai igual com qualquer escala de fonte do sistema.
    CompositionLocalProvider(LocalDensity provides Density(density.density, 1f)) {
        val shape = RoundedCornerShape(if (layout == ShareLayout.ADESIVO) 16.dp else 24.dp)
        Box(
            modifier = modifier
                .size(layout.width, layout.height)
                .clip(shape)
                .then(if (layout == ShareLayout.ADESIVO) Modifier.drawBehind { checkerboard() } else Modifier)
                .semantics { contentDescription = "Prévia da imagem: ${layout.label}" },
        ) {
            // Prévia na tela.
            Box(Modifier.fillMaxSize()) {
                ShareCardContent(layout, data)
            }
            // Cópia para exportar: ocupa 0×0 no layout, não é desenhada na tela e não aparece no TalkBack.
            // Com Density(1080 / larguraDp) o mesmo card em dp mede 1080 px de largura.
            val exportDensity = Density(EXPORT_WIDTH_PX / layout.width.value, 1f)
            Box(
                Modifier
                    .clearAndSetSemantics { }
                    .layout { measurable, _ ->
                        val placeable = measurable.measure(Constraints())
                        this.layout(0, 0) { placeable.place(0, 0) }
                    },
            ) {
                CompositionLocalProvider(LocalDensity provides exportDensity) {
                    Box(
                        Modifier
                            .size(layout.width, layout.height)
                            .drawWithContent {
                                // Só grava; nada desta cópia vai para a tela.
                                layer.record { this@drawWithContent.drawContent() }
                            },
                    ) {
                        ShareCardContent(layout, data)
                    }
                }
            }
        }
    }
}

@Composable
private fun ShareCardContent(layout: ShareLayout, data: ShareData) {
    when (layout) {
        ShareLayout.STORIES -> StoriesCard(data)
        ShareLayout.QUADRADO -> SquareCard(data)
        ShareLayout.ADESIVO -> StickerCard(data)
    }
}

/** Xadrez cinza só na prévia, para mostrar que o adesivo é transparente. */
private fun DrawScope.checkerboard() {
    val cell = 12.dp.toPx()
    val cols = (size.width / cell).toInt() + 1
    val rows = (size.height / cell).toInt() + 1
    drawRect(CardHigh)
    for (r in 0 until rows) for (c in 0 until cols) {
        if ((r + c) % 2 == 0) drawRect(CardHighest, topLeft = Offset(c * cell, r * cell), size = Size(cell, cell))
    }
}

/** Fundo dos cards opacos: Raven Black com brilho radial Midnight Navy saindo de um canto. */
private fun Modifier.cardBackground(): Modifier = drawBehind {
    drawRect(RavenBlack)
    drawRect(
        Brush.radialGradient(
            colors = listOf(MidnightNavy, MidnightNavy.copy(alpha = 0f)),
            center = Offset(size.width, 0f),
            radius = size.maxDimension * 0.85f,
        ),
    )
}

@Composable
private fun WordmarkRow(color: Color, shadow: Shadow? = null) {
    Text("FULLSTERKUR", style = Wordmark.copy(shadow = shadow), color = color, maxLines = 1)
}

@Composable
private fun AccentBar(color: Color) {
    Box(Modifier.width(32.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(color))
}

// ---------------------------------------------------------------- Stories 9:16

@Composable
private fun StoriesCard(d: ShareData) {
    Column(
        Modifier.fillMaxSize().cardBackground().padding(24.dp),
    ) {
        AccentBar(d.accent)
        Spacer(Modifier.height(12.dp))
        Text("TREINO CONCLUÍDO", style = Overline, color = SoftBlue, maxLines = 1)
        Text(
            d.name,
            style = TextStyle(fontSize = 28.sp, lineHeight = 32.sp, fontWeight = FontWeight.ExtraBold),
            color = PureWhite,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 4.dp),
        )
        Text(d.date, style = Body, color = TextSecondary, modifier = Modifier.padding(top = 4.dp))
        Spacer(Modifier.weight(1f))
        StoryStat("TEMPO", d.duration, null, PureWhite, SoftBlue)
        Spacer(Modifier.height(16.dp))
        StoryStat("KCAL · ESTIMATIVA", d.kcal, "kcal", PoppyRed, EmberText)
        Spacer(Modifier.height(16.dp))
        StoryStat(d.thirdLabel, d.thirdValue, d.thirdUnit, PureWhite, SoftBlue)
        Spacer(Modifier.weight(1f))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "${d.sets} séries · ${d.exercises} exercícios",
                style = Body,
                color = TextSecondary,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            if (d.records > 0) {
                Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = EmberText, modifier = Modifier.size(18.dp))
                Text(
                    if (d.records == 1) " 1 recorde" else " ${d.records} recordes",
                    style = Body.copy(fontWeight = FontWeight.Bold),
                    color = EmberText,
                    maxLines = 1,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        WordmarkRow(TextSecondary)
    }
}

@Composable
private fun StoryStat(label: String, value: String, unit: String?, color: Color, labelColor: Color) {
    Column {
        Text(label, style = Overline, color = labelColor, maxLines = 1)
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                value,
                style = number(if (value.length > 9) 36.sp else 46.sp),
                color = color,
                maxLines = 1,
            )
            if (unit != null && value != "—") {
                Text(
                    unit,
                    style = Body.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold),
                    color = TextSecondary,
                    modifier = Modifier.padding(start = 6.dp, bottom = 8.dp),
                )
            }
        }
    }
}

// ---------------------------------------------------------------- Quadrado 1:1

@Composable
private fun SquareCard(d: ShareData) {
    Column(Modifier.fillMaxSize().cardBackground().padding(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AccentBar(d.accent)
            Spacer(Modifier.width(8.dp))
            Text("TREINO CONCLUÍDO · ${d.date}", style = Overline.copy(letterSpacing = 1.sp), color = SoftBlue, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(
            d.name,
            style = TextStyle(fontSize = 22.sp, lineHeight = 26.sp, fontWeight = FontWeight.ExtraBold),
            color = PureWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 6.dp),
        )
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth()) {
            SquareStat("TEMPO", d.duration, null, PureWhite, SoftBlue, Modifier.weight(1f))
            SquareStat("KCAL · ESTIM.", d.kcal, null, PoppyRed, EmberText, Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth()) {
            SquareStat(d.thirdLabel, d.thirdValue, d.thirdUnit, PureWhite, SoftBlue, Modifier.weight(1f))
            SquareStat("SÉRIES", d.sets.toString(), null, PureWhite, SoftBlue, Modifier.weight(1f))
        }
        Spacer(Modifier.weight(1f))
        d.highlights.take(3).forEach { line ->
            Text(line, style = Body, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            WordmarkRow(TextSecondary)
            Spacer(Modifier.weight(1f))
            if (d.records > 0) {
                Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = EmberText, modifier = Modifier.size(16.dp))
                Text(
                    if (d.records == 1) " 1 recorde" else " ${d.records} recordes",
                    style = Body.copy(fontWeight = FontWeight.Bold),
                    color = EmberText,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun SquareStat(label: String, value: String, unit: String?, color: Color, labelColor: Color, modifier: Modifier) {
    Column(modifier) {
        Text(label, style = Overline.copy(letterSpacing = 1.sp), color = labelColor, maxLines = 1)
        Row(verticalAlignment = Alignment.Bottom) {
            Text(value, style = number(if (value.length > 8) 22.sp else 28.sp), color = color, maxLines = 1)
            if (unit != null && value != "—") {
                Text(unit, style = Body.copy(fontWeight = FontWeight.Bold), color = TextSecondary, modifier = Modifier.padding(start = 4.dp, bottom = 4.dp))
            }
        }
    }
}

// ---------------------------------------------------------------- Adesivo transparente

@Composable
private fun StickerCard(d: ShareData) {
    // Sem fundo nenhum: só texto e ícones, com sombra para ler sobre qualquer foto.
    // Sombra em dp: igual na prévia e na imagem de 1080 px.
    val px = LocalDensity.current
    val shadow = with(px) {
        Shadow(color = RavenBlack.copy(alpha = 0.6f), offset = Offset(0f, 1.1.dp.toPx()), blurRadius = 3.6.dp.toPx())
    }
    Column(
        Modifier.fillMaxSize().padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        WordmarkRow(PureWhite, shadow)
        Text(
            d.name,
            style = TextStyle(fontSize = 22.sp, lineHeight = 26.sp, fontWeight = FontWeight.ExtraBold, shadow = shadow),
            color = PureWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
        )
        StickerStat(Icons.Filled.Timer, PureWhite, d.duration, null, shadow)
        StickerStat(Icons.Filled.LocalFireDepartment, PoppyRed, d.kcal, "kcal (estim.)", shadow)
        StickerStat(
            if (d.thirdUnit == "kg") Icons.Filled.FitnessCenter else Icons.Filled.Repeat,
            PureWhite, d.thirdValue, d.thirdUnit, shadow,
        )
        Text(d.date, style = Body.copy(shadow = shadow), color = PureWhite, modifier = Modifier.padding(top = 8.dp))
    }
}

@Composable
private fun StickerStat(icon: ImageVector, iconTint: Color, value: String, unit: String?, shadow: Shadow) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 2.dp)) {
        Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(30.dp))
        Spacer(Modifier.width(8.dp))
        Text(value, style = number(if (value.length > 9) 32.sp else 40.sp).copy(shadow = shadow), color = PureWhite, maxLines = 1)
        if (unit != null && value != "—") {
            Text(
                unit,
                style = Body.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold, shadow = shadow),
                color = PureWhite,
                modifier = Modifier.padding(start = 6.dp),
            )
        }
    }
}
