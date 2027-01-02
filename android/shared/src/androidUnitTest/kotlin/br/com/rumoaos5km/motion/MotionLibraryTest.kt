package br.com.rumoaos5km.motion

import br.com.rumoaos5km.data.catalog.Muscle
import br.com.rumoaos5km.motion.library.MotionLibrary
import br.com.rumoaos5km.kmp.JSONArray
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Todo exercício da biblioteca tem animação, e todo quadro desenha sem NaN. */
class MotionLibraryTest {
    private fun exerciseIds(): List<String> {
        val dir = listOf(File("src/commonMain/composeResources/files/exercicios"), File("shared/src/commonMain/composeResources/files/exercicios")).first { it.isDirectory }
        return dir.listFiles { f -> f.name.endsWith(".json") }!!.flatMap { f ->
            val arr = JSONArray(f.readText())
            (0 until arr.length()).map { arr.getJSONObject(it).getString("id") }
        }
    }

    @Test
    fun todosOsExerciciosTemAnimacao() {
        val ids = exerciseIds()
        val missing = ids.filter { !MotionLibrary.has(it) }
        assertTrue("Sem animação: $missing", missing.isEmpty())
        val extra = MotionLibrary.ids.filter { it !in ids }
        assertTrue("Animação de exercício que não existe: $extra", extra.isEmpty())
    }

    @Test
    fun quadrosSemNaN() {
        val bad = mutableListOf<String>()
        for (id in MotionLibrary.ids) {
            val m = MotionLibrary.get(id)!!
            val bounds = MotionRenderer.bounds(m, samples = 8)
            for (view in m.views()) {
                val cam = Camera(view.yaw + m.yawOffset, view.pitch)
                val fit = MotionRenderer.fit(bounds, cam, 400f, 400f)
                for (i in 0 until 4) {
                    val ops = MotionRenderer.frame(m, m.duration * i / 4, cam, fit, setOf(Muscle.PEITORAL), setOf(Muscle.TRICEPS))
                    val nan = ops.any { op ->
                        when (op) {
                            is OvalOp -> op.cx.isNaN() || op.cy.isNaN() || op.rx.isNaN() || op.ry.isNaN()
                            is LineOp -> op.x0.isNaN() || op.y1.isNaN() || op.width.isNaN()
                            is PolyOp -> op.xs.any { it.isNaN() } || op.ys.any { it.isNaN() }
                        }
                    }
                    if (nan) { bad += "$id/${view.name}"; break }
                }
            }
        }
        assertTrue("Quadros com NaN: $bad", bad.isEmpty())
    }
}
