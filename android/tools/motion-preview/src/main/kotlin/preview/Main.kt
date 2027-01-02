package preview

import br.com.rumoaos5km.data.catalog.Muscle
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
import br.com.rumoaos5km.motion.equipment.EquipmentModels
import br.com.rumoaos5km.data.catalog.Equipment
import org.json.JSONArray
import java.awt.AlphaComposite
import java.awt.BasicStroke
import java.awt.Color
import java.awt.Font
import java.awt.Graphics2D
import java.awt.MultipleGradientPaint
import java.awt.RadialGradientPaint
import java.awt.RenderingHints
import java.awt.geom.AffineTransform
import java.awt.geom.Ellipse2D
import java.awt.geom.Line2D
import java.awt.geom.Path2D
import java.awt.geom.Point2D
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.IIOImage
import javax.imageio.ImageIO
import javax.imageio.ImageTypeSpecifier
import javax.imageio.metadata.IIOMetadataNode

/*
 * Uso (de android/tools/motion-preview):
 *   gradle -q run --args="folha supino-reto-barra agachamento-livre-barra"   -> out/<id>.png (5 câmeras × 6 momentos)
 *   gradle -q run --args="folha grupo:Peito"                                 -> todos os de um grupo
 *   gradle -q run --args="gif supino-reto-barra DESTAQUE"                     -> out/<id>-DESTAQUE.gif
 *   gradle -q run --args="faltando"                                          -> lista exercícios sem animação
 */

class Ex(val id: String, val name: String, val primary: Set<Muscle>, val secondary: Set<Muscle>, val unilateral: Boolean = false)

fun loadExercises(): Map<String, Ex> {
    val dir = File("../../shared/src/commonMain/composeResources/files/exercicios")
    val out = LinkedHashMap<String, Ex>()
    dir.listFiles { f -> f.name.endsWith(".json") }!!.sortedBy { it.name }.forEach { f ->
        val arr = JSONArray(f.readText())
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            fun ms(k: String) = (0 until o.getJSONArray(k).length()).map { Muscle.valueOf(o.getJSONArray(k).getString(it)) }.toSet()
            out[o.getString("id")] = Ex(o.getString("id"), o.getString("name"), ms("primary"), ms("secondary"), o.optBoolean("unilateral"))
        }
    }
    return out
}

fun main(args: Array<String>) {
    val exs = loadExercises()
    val outDir = File("out").apply { mkdirs() }
    when (args.firstOrNull()) {
        "faltando" -> {
            val missing = exs.keys.filter { !MotionLibrary.has(it) }
            println("${exs.size - missing.size}/${exs.size} com animação. Faltando (${missing.size}):")
            missing.forEach { println("  $it") }
            val extra = MotionLibrary.ids.filter { it !in exs }
            if (extra.isNotEmpty()) println("Ids de animação sem exercício: $extra")
        }
        "folha" -> {
            val ids = args.drop(1).flatMap { a ->
                if (a.startsWith("grupo:")) MotionLibrary.idsOfGroup(a.removePrefix("grupo:")) else listOf(a)
            }
            for (id in ids) {
                val ex = exs[id] ?: error("Exercício não existe: $id")
                val m = MotionLibrary.get(id) ?: error("Sem animação: $id")
                val f = File(outDir, "$id.png")
                ImageIO.write(sheet(ex, m), "png", f)
                println(f.path)
            }
        }
        "gif" -> {
            val id = args[1]
            val view = View.valueOf(args.getOrElse(2) { "DESTAQUE" })
            val ex = exs[id] ?: error("Exercício não existe: $id")
            val m = MotionLibrary.get(id) ?: error("Sem animação: $id")
            val f = File(outDir, "$id-${view.name}.gif")
            gif(ex, m, view, f, size = args.getOrElse(3) { "360" }.toInt())
            println(f.path)
        }
        "mosaico" -> {
            // Revisão rápida: cada exercício na câmera inicial em 3 instantes; 30 por página.
            val ids = args.drop(1).flatMap { a ->
                if (a.startsWith("grupo:")) MotionLibrary.idsOfGroup(a.removePrefix("grupo:")) else listOf(a)
            }.ifEmpty { exs.keys.filter { MotionLibrary.has(it) } }
            val cell = 170; val per = 30; val cols = 5
            ids.chunked(per).forEachIndexed { page, chunk ->
                val rows = (chunk.size + cols - 1) / cols
                val img = BufferedImage(cols * cell * 3, rows * (cell + 16), BufferedImage.TYPE_INT_RGB)
                val g = img.createGraphics()
                g.color = Color(Palette.BG); g.fillRect(0, 0, img.width, img.height)
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
                chunk.forEachIndexed { i, id ->
                    val ex = exs.getValue(id); val m = MotionLibrary.get(id)!!
                    val cam = Camera(m.view.yaw + m.yawOffset, m.view.pitch)
                    val fit = MotionRenderer.fit(MotionRenderer.bounds(m), cam, cell.toFloat(), cell.toFloat())
                    val side = if (ex.unilateral) MotionRenderer.workingSide(m) else null
                    val x0 = (i % cols) * cell * 3; val y0 = (i / cols) * (cell + 16)
                    for (k in 0 until 3) {
                        val sub = g.create(x0 + k * cell, y0 + 16, cell, cell) as Graphics2D
                        draw(sub, MotionRenderer.frame(m, m.duration * (k * 2 + 1) / 6, cam, fit, ex.primary, ex.secondary, onlySide = side))
                        sub.dispose()
                    }
                    g.color = Color.WHITE; g.font = Font(Font.SANS_SERIF, Font.BOLD, 11)
                    g.drawString("${ex.name} [${m.view.label}]", x0 + 3, y0 + 12)
                    g.color = Color(255, 255, 255, 50); g.drawRect(x0, y0, cell * 3 - 1, cell + 15)
                }
                g.dispose()
                val f = File(outDir, "mosaico-${"%02d".format(page + 1)}.png")
                ImageIO.write(img, "png", f); println(f.path)
            }
        }
        "equipamentos" -> {
            // Todos os aparelhos em 3D, na câmera 3/4, com o nome (revisão da tela "Minha academia").
            // "extras" = modelos por nome (EquipmentModels.byName), de equipamentos de outro PR.
            val extras = args.getOrNull(1) == "extras"
            val list: List<Pair<String, List<br.com.rumoaos5km.motion.Shape>>> =
                if (extras) EquipmentModels.byName.keys.map { it to EquipmentModels.ofName(it) }
                else Equipment.entries.filter { a -> args.size < 2 || a.name in args.drop(1) }.map { it.label to EquipmentModels.of(it) }
            val cell = 220; val cols = 6
            val rows = (list.size + cols - 1) / cols
            val img = BufferedImage(cols * cell, rows * (cell + 18), BufferedImage.TYPE_INT_RGB)
            val g = img.createGraphics()
            g.color = Color(Palette.BG); g.fillRect(0, 0, img.width, img.height)
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON)
            val cam = Camera(View.DESTAQUE.yaw, 18f)
            list.forEachIndexed { i, (label, shapes) ->
                val fit = MotionRenderer.fit(MotionRenderer.bounds(shapes), cam, cell.toFloat(), cell.toFloat(), pad = 0.1f)
                val x0 = (i % cols) * cell; val y0 = (i / cols) * (cell + 18)
                val sub = g.create(x0, y0 + 18, cell, cell) as Graphics2D
                draw(sub, MotionRenderer.still(shapes, cam, fit))
                sub.dispose()
                g.color = Color.WHITE; g.font = Font(Font.SANS_SERIF, Font.BOLD, 12)
                g.drawString(label, x0 + 4, y0 + 14)
                g.color = Color(255, 255, 255, 40); g.drawRect(x0, y0, cell - 1, cell + 17)
            }
            g.dispose()
            val f = File(outDir, if (extras) "equipamentos-extras.png" else "equipamentos.png"); ImageIO.write(img, "png", f); println(f.path)
        }
        "equipamento-gif" -> {
            // Aparelho girando (como no app ao tocar): equipamento-gif LEG_PRESS_45 [px]
            val e = Equipment.valueOf(args[1])
            val size = args.getOrElse(2) { "360" }.toInt()
            val shapes = EquipmentModels.of(e)
            val writer = ImageIO.getImageWritersByFormatName("gif").next()
            val f = File(outDir, "equipamento-${e.name}.gif")
            val out = ImageIO.createImageOutputStream(f.apply { delete() })
            writer.output = out; writer.prepareWriteSequence(null)
            val frames = 72
            val b = MotionRenderer.bounds(shapes)
            for (i in 0 until frames) {
                val cam = Camera(View.DESTAQUE.yaw + i * 5f, 18f)
                val fit = MotionRenderer.fit(b, Camera(View.DESTAQUE.yaw, 18f), size.toFloat(), size.toFloat(), pad = 0.14f)
                val im = BufferedImage(size, size, BufferedImage.TYPE_INT_RGB)
                val gg = im.createGraphics(); gg.color = Color(Palette.BG); gg.fillRect(0, 0, size, size)
                draw(gg, MotionRenderer.still(shapes, cam, fit)); gg.dispose()
                val type = ImageTypeSpecifier.createFromRenderedImage(im)
                val meta = writer.getDefaultImageMetadata(type, null)
                val fmt = meta.nativeMetadataFormatName
                val root = meta.getAsTree(fmt) as IIOMetadataNode
                root.appendChild(IIOMetadataNode("GraphicControlExtension").apply {
                    setAttribute("disposalMethod", "none"); setAttribute("userInputFlag", "FALSE")
                    setAttribute("transparentColorFlag", "FALSE"); setAttribute("delayTime", "5"); setAttribute("transparentColorIndex", "0")
                })
                if (i == 0) root.appendChild(IIOMetadataNode("ApplicationExtensions").apply {
                    appendChild(IIOMetadataNode("ApplicationExtension").apply {
                        setAttribute("applicationID", "NETSCAPE"); setAttribute("authenticationCode", "2.0"); userObject = byteArrayOf(1, 0, 0)
                    })
                })
                meta.setFromTree(fmt, root)
                writer.writeToSequence(IIOImage(im, null, meta), null)
            }
            writer.endWriteSequence(); out.close(); println(f.path)
        }
        "checar" -> {
            val ids = args.drop(1).flatMap { a ->
                if (a.startsWith("grupo:")) MotionLibrary.idsOfGroup(a.removePrefix("grupo:")) else listOf(a)
            }.ifEmpty { MotionLibrary.ids.toList() }
            var problems = 0
            for (id in ids) {
                if (id !in exs) { println("$id: id não existe na biblioteca de exercícios"); problems++; continue }
                val m = MotionLibrary.get(id) ?: run { println("$id: sem animação"); problems++; null } ?: continue
                val issues = Checks.check(m)
                issues.forEach { println("$id: $it") }
                problems += issues.size
            }
            println(if (problems == 0) "OK: ${ids.size} animações sem problemas." else "$problems problema(s) em ${ids.size} animações.")
        }
        else -> println("Comandos: folha <ids|grupo:Nome>, gif <id> [VIEW] [px], checar [ids|grupo:Nome], faltando, equipamentos [NOMES], equipamento-gif <NOME> [px]")
    }
}

/** Folha de revisão: linhas = câmeras, colunas = momentos do movimento. */
fun sheet(ex: Ex, m: Motion, cell: Int = 240, cols: Int = 6): BufferedImage {
    val views = m.views()
    val head = 34
    val img = BufferedImage(cell * cols, head + cell * views.size, BufferedImage.TYPE_INT_RGB)
    val g = img.createGraphics()
    g.color = Color(Palette.BG); g.fillRect(0, 0, img.width, img.height)
    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
    g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON)
    g.color = Color.WHITE; g.font = Font(Font.SANS_SERIF, Font.BOLD, 16)
    g.drawString("${ex.name}  (${ex.id})  ${"%.1f".format(m.duration)} s  — câmera inicial: ${m.view.label}", 8, 22)
    val bounds = MotionRenderer.bounds(m)
    val side = if (ex.unilateral) MotionRenderer.workingSide(m) else null
    views.forEachIndexed { r, view ->
        val cam = Camera(view.yaw + m.yawOffset, view.pitch)
        val fit = MotionRenderer.fit(bounds, cam, cell.toFloat(), cell.toFloat())
        for (c in 0 until cols) {
            val t = m.duration * c / cols
            val ops = MotionRenderer.frame(m, t, cam, fit, ex.primary, ex.secondary, onlySide = side)
            val sub = g.create(c * cell, head + r * cell, cell, cell) as Graphics2D
            draw(sub, ops)
            sub.color = Color(255, 255, 255, 140); sub.font = Font(Font.SANS_SERIF, Font.PLAIN, 11)
            sub.drawString("${view.label}  t=${"%.1f".format(t)}", 4, 13)
            sub.color = Color(255, 255, 255, 30); sub.drawRect(0, 0, cell - 1, cell - 1)
            sub.dispose()
        }
    }
    g.dispose()
    return img
}

fun gif(ex: Ex, m: Motion, view: View, f: File, size: Int = 360, fps: Int = 20) {
    val cam = Camera(view.yaw + m.yawOffset, view.pitch)
    val fit = MotionRenderer.fit(MotionRenderer.bounds(m), cam, size.toFloat(), size.toFloat())
    val writer = ImageIO.getImageWritersByFormatName("gif").next()
    val out = ImageIO.createImageOutputStream(f.apply { delete() })
    writer.output = out
    writer.prepareWriteSequence(null)
    val frames = (m.duration * fps).toInt().coerceAtLeast(1)
    for (i in 0 until frames) {
        val img = BufferedImage(size, size, BufferedImage.TYPE_INT_RGB)
        val g = img.createGraphics()
        g.color = Color(Palette.BG); g.fillRect(0, 0, size, size)
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        draw(g, MotionRenderer.frame(m, i.toFloat() / fps, cam, fit, ex.primary, ex.secondary, onlySide = if (ex.unilateral) MotionRenderer.workingSide(m) else null))
        g.dispose()
        val type = ImageTypeSpecifier.createFromRenderedImage(img)
        val meta = writer.getDefaultImageMetadata(type, null)
        val fmt = meta.nativeMetadataFormatName
        val root = meta.getAsTree(fmt) as IIOMetadataNode
        val gce = IIOMetadataNode("GraphicControlExtension").apply {
            setAttribute("disposalMethod", "none"); setAttribute("userInputFlag", "FALSE")
            setAttribute("transparentColorFlag", "FALSE"); setAttribute("delayTime", (100 / fps).toString())
            setAttribute("transparentColorIndex", "0")
        }
        root.appendChild(gce)
        if (i == 0) {
            val aes = IIOMetadataNode("ApplicationExtensions")
            val ae = IIOMetadataNode("ApplicationExtension").apply {
                setAttribute("applicationID", "NETSCAPE"); setAttribute("authenticationCode", "2.0")
                userObject = byteArrayOf(1, 0, 0)
            }
            aes.appendChild(ae); root.appendChild(aes)
        }
        meta.setFromTree(fmt, root)
        writer.writeToSequence(IIOImage(img, null, meta), null)
    }
    writer.endWriteSequence(); out.close()
}

/** Desenhista AWT equivalente ao do app (ui/motion/MotionCanvas.kt). */
fun draw(g: Graphics2D, ops: List<DrawOp>) {
    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
    for (op in ops) when (op) {
        is PolyOp -> {
            val p = Path2D.Float()
            p.moveTo(op.xs[0], op.ys[0]); for (i in 1 until op.xs.size) p.lineTo(op.xs[i], op.ys[i]); p.closePath()
            g.color = Color(op.color, true); g.fill(p)
            op.outline?.let { g.color = Color(it, true); g.stroke = BasicStroke(1f); g.draw(p) }
        }
        is LineOp -> {
            g.stroke = BasicStroke(op.width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
            g.color = Color(op.color, true)
            g.draw(Line2D.Float(op.x0, op.y0, op.x1, op.y1))
            op.sheen?.let {
                g.stroke = BasicStroke((op.width * 0.35f).coerceAtLeast(0.8f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
                g.color = Color(it, true)
                val dx = op.x1 - op.x0; val dy = op.y1 - op.y0
                val l = kotlin.math.sqrt(dx * dx + dy * dy).coerceAtLeast(1e-3f)
                val ox = -dy / l * op.width * 0.18f; val oy = dx / l * op.width * 0.18f
                g.draw(Line2D.Float(op.x0 + ox, op.y0 - kotlin.math.abs(oy), op.x1 + ox, op.y1 - kotlin.math.abs(oy)))
            }
        }
        is OvalOp -> oval(g, op)
    }
}

private fun oval(g: Graphics2D, o: OvalOp) {
    if (o.rx < 0.3f || o.ry < 0.3f) return
    val old = g.transform
    val oldClip = g.clip
    val oldComp = g.composite
    if (o.clip != null) {
        val (xs, ys) = MotionRenderer.ovalPoints(o.clip, 36)
        val p = Path2D.Float(); p.moveTo(xs[0], ys[0]); for (i in 1 until xs.size) p.lineTo(xs[i], ys[i]); p.closePath()
        g.clip(p)
    }
    if (o.alpha < 1f) g.composite = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, o.alpha.coerceIn(0f, 1f))
    val t = AffineTransform(old)
    t.translate(o.cx.toDouble(), o.cy.toDouble())
    t.rotate(Math.toRadians(o.angleDeg.toDouble()))
    t.scale(o.rx.toDouble(), o.ry.toDouble())
    g.transform = t
    g.paint = RadialGradientPaint(
        Point2D.Float(o.hx, o.hy), 1.55f, floatArrayOf(0f, 0.55f, 1f),
        arrayOf(Color(o.light, true), Color(o.base, true), Color(o.dark, true)),
        MultipleGradientPaint.CycleMethod.NO_CYCLE,
    )
    g.fill(Ellipse2D.Float(-1f, -1f, 2f, 2f))
    g.transform = old
    g.composite = oldComp
    g.clip = oldClip
    o.outline?.let {
        val (xs, ys) = MotionRenderer.ovalPoints(o, 36)
        val p = Path2D.Float(); p.moveTo(xs[0], ys[0]); for (i in 1 until xs.size) p.lineTo(xs[i], ys[i]); p.closePath()
        g.color = Color(it, true); g.stroke = BasicStroke(1.1f); g.draw(p)
    }
}
