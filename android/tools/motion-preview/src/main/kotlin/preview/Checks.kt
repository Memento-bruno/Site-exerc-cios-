package preview

import br.com.rumoaos5km.motion.Body
import br.com.rumoaos5km.motion.Fk
import br.com.rumoaos5km.motion.Ik
import br.com.rumoaos5km.motion.Mannequin
import br.com.rumoaos5km.motion.Motion
import br.com.rumoaos5km.motion.Rig
import br.com.rumoaos5km.motion.Side
import kotlin.math.sqrt

/** Conferências automáticas (não substituem olhar a folha!). */
object Checks {
    fun check(m: Motion): List<String> {
        val out = linkedSetOf<String>()
        // Mesmo modo (Fk/Ik e referencial) em todas as poses-chave para cada membro.
        for (side in Side.entries) {
            val arms = m.keys.map { it.pose.arm(side) }
            val legs = m.keys.map { it.pose.leg(side) }
            fun mode(l: Any) = when (l) { is Fk -> "Fk"; is Ik -> "Ik/${l.frame}"; else -> "?" }
            if (arms.map(::mode).toSet().size > 1) out += "braço ${side.name} muda de modo entre poses (${arms.map(::mode).toSet()}): a transição dá um salto"
            if (legs.map(::mode).toSet().size > 1) out += "perna ${side.name} muda de modo entre poses (${legs.map(::mode).toSet()}): a transição dá um salto"
        }
        val n = 40
        for (i in 0 until n) {
            val t = m.duration * i / n
            val (pose, _) = m.sample(t)
            val sk = Rig.solve(pose)
            if (Mannequin.parts(sk).any { p -> listOf(p.shape.center.x, p.shape.center.y, p.shape.center.z).any { it.isNaN() } })
                out += "NaN no esqueleto (o quadro some) em t≈${"%.1f".format(t)}s"
            // Partes abaixo do chão.
            for (p in Mannequin.parts(sk)) {
                val e = p.shape
                val ext = sqrt(
                    (e.axes.cx.y * e.radii.x).let { it * it } + (e.axes.cy.y * e.radii.y).let { it * it } + (e.axes.cz.y * e.radii.z).let { it * it },
                )
                val low = e.center.y - ext
                if (low < -0.03f) out += "${p.name}${p.side?.name ?: ""} entra no chão (${"%.0f".format(-low * 100)} cm) em t≈${"%.1f".format(t)}s"
            }
            // Alvos de IK fora de alcance (membro esticado demais).
            for (side in Side.entries) {
                for ((spec, st, isArm) in listOf(Triple(pose.arm(side), sk.arm(side), true), Triple(pose.leg(side), sk.leg(side), false))) {
                    if (spec !is Ik) continue
                    val target = sk.frameOrigin(spec.frame) + sk.frameRot(spec.frame).apply(spec.target)
                    val got = if (isArm) st.tip else st.end
                    val miss = (target - got).len()
                    if (miss > 0.045f) out += "${if (isArm) "mão" else "pé"} ${side.name} não alcança o alvo (falta ${"%.0f".format(miss * 100)} cm) em t≈${"%.1f".format(t)}s"
                }
            }
        }
        // Mensagens repetidas por instante viram uma só por tipo.
        return out.groupBy { it.substringBefore(" em t≈").replace(Regex("\\d+ cm"), "N cm") }
            .map { (k, v) -> if (v.size > 1) "${v[0].substringBefore(" em t≈")} … (${v.size} instantes; veja a folha)" else v[0] }
    }

    @Suppress("unused")
    private val ref = Body.HIP_Y
}
