package br.com.rumoaos5km.motion.library

import br.com.rumoaos5km.motion.Body
import br.com.rumoaos5km.motion.Frame
import br.com.rumoaos5km.motion.Gear
import br.com.rumoaos5km.motion.Motion
import br.com.rumoaos5km.motion.Pose
import br.com.rumoaos5km.motion.Side
import br.com.rumoaos5km.motion.V3
import br.com.rumoaos5km.motion.View
import br.com.rumoaos5km.motion.v

/** Exercícios-modelo: servem de referência para as equipes. */
object Exemplos : MotionGroup {
    override val name = "Exemplos"
    override val motions: Map<String, () -> Motion> = mapOf(
        "supino-reto-barra" to ::supinoRetoBarra,
        "agachamento-livre-barra" to ::agachamentoLivreBarra,
        "flexao-de-braco" to ::flexaoDeBraco,
        "elevacao-lateral-halteres" to ::elevacaoLateral,
        "alongamento-pescoco-lateral" to ::alongamentoPescocoLateral,
    )

    /** Deitado no banco (cabeça para -z), barra do peito até braços estendidos. */
    fun supinoRetoBarra() = motion(View.DESTAQUE) {
        val lying = Pose(root = v(0, 0.56, 0.36), pitch = -90f, neckFlex = 8f)
            .both(leg = foot(0.3, 0.78, pole = v(0.3, 1, 0.4)))
        val bottom = lying.both(arm = ik(0.3, 0.74, -0.02, pole = v(0.7, -1, 0.15)))
        val top = lying.both(arm = ik(0.3, 1.16, -0.12, pole = v(0.7, -1, 0.15)))
        prop(Gear.flatBench(v(0, 0, -0.02), length = 1.25f), Gear.barbell())
        repDown(top, bottom, down = 1.6f, up = 1.0f)
    }

    /** Barra nas costas; desce empurrando o quadril para trás até a coxa paralela. */
    fun agachamentoLivreBarra() = motion(View.LADO) {
        val toes = v(0.3, 0, 1).norm()
        val hands = ik(0.42, -0.03, -0.08, frame = Frame.CHEST, pole = v(0.2, -1, -0.6))
        val top = Pose(root = v(0, Body.HIP_Y - 0.02f, 0), neckFlex = 0f)
            .both(arm = hands, leg = foot(0.17, 0.02, pole = v(0.35, 0, 1), end = toes))
        val bottom = top.copy(root = v(0, 0.5, -0.2), pitch = 38f, flex = 6f, neckFlex = -20f)
            .both(arm = hands, leg = foot(0.17, 0.02, pole = v(0.45, 0, 1), end = toes))
        prop(Gear.barbell())
        repDown(top, bottom, down = 1.7f, up = 1.1f)
    }

    /** Corpo em prancha, desce o peito até perto do chão. */
    fun flexaoDeBraco() = motion(View.LADO) {
        fun plank(angle: Float): Pose {
            val ankle = v(0, 0.2, -0.78)
            val dir = v(0, kotlin.math.sin(br.com.rumoaos5km.motion.rad(angle)), kotlin.math.cos(br.com.rumoaos5km.motion.rad(angle)))
            val root = ankle + dir * (Body.THIGH + Body.SHIN)
            return Pose(root = root, pitch = 90f - angle, neckFlex = -10f)
                .both(arm = ik(0.26, 0.03, 0.47, pole = v(0.5, 0, -1), end = V3.FWD), leg = fk(V3.DOWN, 0f))
        }
        repDown(plank(15f), plank(4f), down = 1.3f, up = 0.9f)
    }

    fun elevacaoLateral() = motion(View.FRENTE) {
        val g = V3.FWD
        val down = Pose().both(arm = fk(D.dir(12, 70), 12f, grip = g), leg = foot(0.13, 0.0))
        val up = Pose(shrugL = 0f).both(arm = fk(D.dir(86, 84), 14f, grip = g), leg = foot(0.13, 0.0))
        prop(Gear.dumbbells())
        rep(down, up, toEnd = 1.0f, back = 1.6f)
    }

    fun alongamentoPescocoLateral() = motion(View.FRENTE) {
        val base = Pose().both(leg = foot(0.12, 0.0))
        // Braço direito sobe por fora (FK + slerp) e a mão apoia do outro lado da cabeça, sem atravessar o corpo.
        val stretch = base.copy(neckSide = 38f, shrugL = -0.3f)
            .side(Side.R, arm = fk(D.dir(150, 55), 135f, bendTo = v(-1, 0.2, 0.1)))
        hold(base, stretch, seconds = 3f)
        hidden += View.CIMA
    }
}
