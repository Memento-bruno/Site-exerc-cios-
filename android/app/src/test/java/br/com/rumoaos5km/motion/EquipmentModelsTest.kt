package br.com.rumoaos5km.motion

import br.com.rumoaos5km.data.catalog.Equipment
import br.com.rumoaos5km.motion.equipment.EquipmentModels
import org.junit.Assert.assertTrue
import org.junit.Test

/** Todo equipamento do catálogo tem modelo 3D, fica sobre o chão e desenha algo na tela. */
class EquipmentModelsTest {

    /** Ponto mais baixo exato (a caixa de [MotionRenderer.bounds] é folgada para elipses achatadas). */
    private fun lowestY(s: Shape): Float = when (s) {
        is Ellipsoid -> s.center.y - kotlin.math.sqrt(
            (s.axes.cx.y * s.radii.x).let { it * it } + (s.axes.cy.y * s.radii.y).let { it * it } + (s.axes.cz.y * s.radii.z).let { it * it },
        )
        is Box -> s.center.y - (kotlin.math.abs(s.axes.cx.y) * s.half.x + kotlin.math.abs(s.axes.cy.y) * s.half.y + kotlin.math.abs(s.axes.cz.y) * s.half.z)
        is Rod -> minOf(s.a.y, s.b.y) - s.radius
        is Cable -> minOf(s.a.y, s.b.y)
        is Poly -> s.points.minOf { it.y }
    }

    @Test
    fun todoEquipamentoTemModelo() {
        val all = Equipment.entries.map { it.name to EquipmentModels.of(it) } +
            EquipmentModels.byName.keys.map { it to EquipmentModels.ofName(it) }
        for ((name, shapes) in all) {
            val e = object { val name = name }
            assertTrue("${e.name} sem formas", shapes.isNotEmpty())
            val (lo, hi) = MotionRenderer.bounds(shapes)
            val floor = shapes.minOf { lowestY(it) }
            assertTrue("${e.name} afunda no chão (y mín. $floor)", floor > -0.05f) // pontas redondas dos tubos encostam no chão
            val size = maxOf(hi.x - lo.x, hi.y - lo.y, hi.z - lo.z)
            assertTrue("${e.name} com tamanho estranho: $size m", size in 0.2f..3.5f)
            val cam = Camera(View.DESTAQUE.yaw, 18f)
            val ops = MotionRenderer.still(shapes, cam, MotionRenderer.fit(lo to hi, cam, 200f, 200f))
            assertTrue("${e.name} não desenha nada", ops.size > 3)
        }
    }
}
