package br.com.rumoaos5km.live

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.net.Uri
import android.os.ParcelFileDescriptor
import br.com.rumoaos5km.data.catalog.ExerciseCatalog
import br.com.rumoaos5km.motion.Camera
import br.com.rumoaos5km.motion.DrawOp
import br.com.rumoaos5km.motion.LineOp
import br.com.rumoaos5km.motion.MotionRenderer
import br.com.rumoaos5km.motion.OvalOp
import br.com.rumoaos5km.motion.Palette
import br.com.rumoaos5km.motion.PolyOp
import br.com.rumoaos5km.motion.library.MotionLibrary
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Quadros do boneco 3D para os widgets e o aviso ao vivo.
 *
 * Widget de tela inicial não roda o 3D ao vivo: o app desenha [FRAMES] quadros de um ciclo do movimento
 * (câmera de destaque do exercício) e o widget passa por eles num ViewFlipper, em loop. Os quadros vão
 * para arquivos PNG no cache e o launcher os lê pelo [FrameProvider] (imagens grandes não cabem na
 * mensagem do widget).
 */
object MannequinFrames {
    const val FRAMES = 14
    /** Lado do quadro em px (quadrado; o widget centraliza com o fundo da mesma cor). */
    const val SIZE = 300
    /** Muda quando o desenho muda, para o launcher não reaproveitar quadros velhos. */
    private const val VERSION = 1

    data class Frames(val uris: List<Uri>, val intervalMs: Int, val poster: File?)

    /** Quadros do exercício (desenha na primeira vez, depois usa o cache). Null = sem animação cadastrada. */
    fun forExercise(context: Context, exerciseId: String): Frames? {
        val motion = runCatching { MotionLibrary.get(exerciseId) }.getOrNull() ?: return null
        val exercise = ExerciseCatalog.byId(exerciseId)
        val dir = dir(context)
        val key = "v$VERSION-" + exerciseId.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val files = (0 until FRAMES).map { File(dir, "$key-$it.png") }
        if (files.any { !it.exists() || it.length() == 0L }) {
            runCatching {
                val cam = Camera(motion.view.yaw + motion.yawOffset, motion.view.pitch)
                val bounds = MotionRenderer.bounds(motion)
                val fit = MotionRenderer.fit(bounds, cam, SIZE.toFloat(), SIZE.toFloat(), pad = 0.1f)
                val primary = exercise?.primary?.toSet().orEmpty()
                val secondary = exercise?.secondary?.toSet().orEmpty()
                val side = if (exercise?.unilateral == true) MotionRenderer.workingSide(motion) else null
                val painter = Painter(density = 1.2f)
                val bmp = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bmp)
                for (i in 0 until FRAMES) {
                    val t = motion.duration * i / FRAMES
                    val ops = MotionRenderer.frame(motion, t, cam, fit, primary, secondary, density = painter.density, onlySide = side)
                    canvas.drawColor(Palette.BG)
                    painter.draw(canvas, ops)
                    val tmp = File(dir, files[i].name + ".tmp")
                    FileOutputStream(tmp).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
                    tmp.renameTo(files[i])
                }
                bmp.recycle()
            }.onFailure { return null }
        }
        val interval = (motion.duration * 1000f / FRAMES).roundToInt().coerceIn(90, 400)
        val uris = files.map { FrameProvider.uri(context, it.name) }
        // Pôster (aviso ao vivo, imagem parada): o quadro do meio do ciclo, onde o esforço costuma ser maior.
        return Frames(uris, interval, files.getOrNull(FRAMES / 2))
    }

    fun dir(context: Context): File = File(context.cacheDir, "quadros-widget").apply { mkdirs() }

    /** Desenha as operações do [MotionRenderer] num Canvas do Android (igual ao Compose do app). */
    private class Painter(val density: Float) {
        private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
        private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
        private val path = Path()
        private val clip = Path()
        private val m = Matrix()

        fun draw(c: Canvas, ops: List<DrawOp>) {
            val thin = (0.5f * density).coerceAtLeast(1f)
            for (op in ops) when (op) {
                is PolyOp -> {
                    if (op.xs.isEmpty()) continue
                    path.reset(); path.moveTo(op.xs[0], op.ys[0])
                    for (i in 1 until op.xs.size) path.lineTo(op.xs[i], op.ys[i])
                    path.close()
                    fill.shader = null; fill.color = op.color; fill.alpha = 255
                    c.drawPath(path, fill)
                    op.outline?.let { stroke.color = it; stroke.strokeWidth = thin; c.drawPath(path, stroke) }
                }
                is LineOp -> {
                    line.color = op.color; line.strokeWidth = op.width
                    c.drawLine(op.x0, op.y0, op.x1, op.y1, line)
                    op.sheen?.let {
                        val dx = op.x1 - op.x0; val dy = op.y1 - op.y0
                        val l = sqrt(dx * dx + dy * dy).coerceAtLeast(1e-3f)
                        val ox = -dy / l * op.width * 0.18f
                        val oy = abs(dx / l * op.width * 0.18f)
                        line.color = it; line.strokeWidth = (op.width * 0.35f).coerceAtLeast(0.8f)
                        c.drawLine(op.x0 + ox, op.y0 - oy, op.x1 + ox, op.y1 - oy, line)
                    }
                }
                is OvalOp -> oval(c, op)
            }
        }

        private fun oval(c: Canvas, o: OvalOp) {
            if (o.rx < 0.3f || o.ry < 0.3f) return
            val save = c.save()
            o.clip?.let { ovalPath(it, clip); c.clipPath(clip) }
            c.save()
            c.translate(o.cx, o.cy); c.rotate(o.angleDeg); c.scale(o.rx, o.ry)
            fill.shader = RadialGradient(o.hx, o.hy, 1.55f, intArrayOf(o.light, o.base, o.dark), floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP)
            fill.alpha = (o.alpha.coerceIn(0f, 1f) * 255).roundToInt()
            c.drawCircle(0f, 0f, 1f, fill)
            fill.shader = null; fill.alpha = 255
            c.restore()
            c.restoreToCount(save)
            o.outline?.let {
                ovalPath(o, path)
                stroke.color = it; stroke.strokeWidth = (0.55f * density).coerceAtLeast(1.1f)
                c.drawPath(path, stroke)
            }
        }

        private fun ovalPath(o: OvalOp, p: Path) {
            val (xs, ys) = MotionRenderer.ovalPoints(o, 36)
            p.reset(); p.moveTo(xs[0], ys[0])
            for (i in 1 until xs.size) p.lineTo(xs[i], ys[i])
            p.close()
        }
    }
}

/**
 * Entrega os quadros do boneco ao launcher (só leitura, só os PNG da pasta de quadros; nada de dados
 * do treino passa por aqui). Exportado porque o launcher é outro app e precisa abrir as imagens.
 */
class FrameProvider : ContentProvider() {
    override fun onCreate(): Boolean = true

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor? {
        if (mode != "r") throw SecurityException("Só leitura")
        val ctx = context ?: return null
        val name = uri.lastPathSegment ?: return null
        if (!name.matches(Regex("[A-Za-z0-9_.-]+\\.png"))) return null
        val file = File(MannequinFrames.dir(ctx), name)
        if (!file.exists()) return null
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
    }

    override fun getType(uri: Uri): String = "image/png"
    override fun query(uri: Uri, p: Array<out String>?, s: String?, a: Array<out String>?, o: String?): Cursor? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, s: String?, a: Array<out String>?): Int = 0
    override fun update(uri: Uri, v: ContentValues?, s: String?, a: Array<out String>?): Int = 0

    companion object {
        fun authority(context: Context) = context.packageName + ".quadros"
        fun uri(context: Context, name: String): Uri = Uri.Builder().scheme("content").authority(authority(context)).appendPath(name).build()
    }
}
