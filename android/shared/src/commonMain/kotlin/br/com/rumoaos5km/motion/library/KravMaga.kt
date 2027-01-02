package br.com.rumoaos5km.motion.library

import br.com.rumoaos5km.motion.Body
import br.com.rumoaos5km.motion.Frame
import br.com.rumoaos5km.motion.Gear
import br.com.rumoaos5km.motion.Ik
import br.com.rumoaos5km.motion.Motion
import br.com.rumoaos5km.motion.Pose
import br.com.rumoaos5km.motion.Side
import br.com.rumoaos5km.motion.V3
import br.com.rumoaos5km.motion.View
import br.com.rumoaos5km.motion.library.BoxKravKit.Hit
import br.com.rumoaos5km.motion.library.BoxKravKit.St
import br.com.rumoaos5km.motion.v

/**
 * Animações dos drills do grupo KravMaga (exercícios em composeResources/files/exercicios/drills-krav-maga.json).
 * Lista de ids: android/tools/motion-preview/grupos/KravMaga.txt
 * Usa os moldes de luta em pé de [BoxKravKit] (Boxe.kt): braços em IK no tórax, pernas em IK no mundo.
 */
object KravMaga : MotionGroup {
    override val name = "KravMaga"
    override val motions: Map<String, () -> Motion> = mapOf(
        "krav-postura-passiva-e-de-luta" to ::posturas,
        "krav-golpe-de-palma" to ::palma,
        "krav-martelo" to ::martelo,
        "krav-cotovelada-frontal" to ::cotoveladaFrontal,
        "krav-cotovelada-lateral-e-para-tras" to ::cotoveladaLateralTras,
        "krav-joelhada-direta" to { joelhada(bag = false) },
        "krav-chute-frontal-baixo" to { chuteFrontal(bag = false) },
        "krav-teep-defensivo" to ::teep,
        "krav-defesa-360" to ::defesa360,
        "krav-defende-e-contra-ataca" to ::defendeContra,
        "krav-levantar-tecnico" to ::levantarTecnico,
        "krav-burpee-e-combinacao" to ::burpeeCombo,
        "krav-sprint-e-golpes" to ::sprintGolpes,
        "krav-chutes-do-chao" to ::chutesDoChao,
        "krav-saco-palma-e-martelo" to ::sacoPalmaMartelo,
        "krav-saco-joelhada-clinch" to { joelhada(bag = true) },
        "krav-saco-chute-frontal" to { chuteFrontal(bag = true) },
    )

    private val ST = St()
    private const val A = Body.ANKLE_Y
    /** Mão aberta, dedos para cima (palma para a frente), no referencial do tórax. */
    private val OPEN = v(0, 1, 0.2).norm()
    /** Mão de apoio no chão no levantar técnico. */
    private val POST = v(0.27, 0.05, -0.26)

    // ------------------------------------------------------------ Poses próprias

    private fun passive(): Pose = with(BoxKravKit) {
        St(root = v(-0.01, 0.93, -0.01), yaw = -12f, lead = v(0.1, A, 0.1), rear = v(-0.13, A, -0.12),
            leadEnd = v(-0.15, 0, 1).norm(), rearEnd = v(-0.4, 0, 1).norm()).guard(
            armL = Ik(v(0.13, -0.08, 0.33), Frame.CHEST, v(0.3, -1, -0.3), OPEN),
            armR = Ik(v(-0.11, -0.08, 0.31), Frame.CHEST, v(-0.3, -1, -0.3), OPEN),
            pitch = 0f, neckFlex = 2f,
        )
    }

    private fun openGuard(p: Pose): Pose = p.copy(
        armL = (p.armL as Ik).copy(end = OPEN),
        armR = (p.armR as Ik).copy(end = OPEN),
    )

    /** Martelo de cima para baixo com a mão de trás: preparo (punho acima da cabeça) e golpe. */
    private fun St.hammerUp(): Pose = with(BoxKravKit) {
        guard(dRoot = v(0, 0.02, 0), dYaw = 10f, armR = Ik(v(-0.08, 0.42, 0.12), Frame.CHEST, v(-0.6, 0.2, 1)))
    }

    private fun St.hammerDown(aim: V3? = null): Pose = with(BoxKravKit) {
        val p = guard(dRoot = w(v(0.02, -0.07, 0.06)) - w(V3.ZERO), dYaw = 25f, twist = 6f, flex = 8f, rearEnd = BoxKravKit.REAR_PIVOT)
        p.withArm(Side.R, Ik(reachTo(p, Side.R, aim ?: w(v(0.0, 1.22, 0.5))), Frame.CHEST, v(-0.6, -0.2, 1)))
    }

    /** Cotovelada horizontal com o braço de trás (passa em arco na altura do queixo). */
    private fun St.elbowRear(): Pose = with(BoxKravKit) {
        guard(dRoot = v(0.02, -0.01, 0.06), dYaw = 40f, twist = 12f, rearEnd = BoxKravKit.REAR_PIVOT,
            armR = Ik(v(0.12, 0.02, 0.12), Frame.CHEST, v(-0.2, 0.3, 1)))
    }

    private fun St.elbowLead(): Pose = with(BoxKravKit) {
        guard(dRoot = v(0.02, -0.01, 0.03), dYaw = -30f, twist = -12f,
            armL = Ik(v(-0.1, 0.02, 0.13), Frame.CHEST, v(0.2, 0.3, 1)))
    }

    /** Cotovelada para o lado esquerdo (olhando para a esquerda). */
    private fun sideElbow(): Pose = with(BoxKravKit) {
        St(yaw = 0f, lead = v(0.16, A, 0.0), rear = v(-0.16, A, 0.0), root = v(0.0, 0.88, 0.0),
            leadEnd = v(0.3, 0, 1).norm(), rearEnd = v(-0.3, 0, 1).norm()).guard(
            dRoot = v(0.05, 0, 0), side = -6f,
            armL = Ik(v(0.2, 0.0, 0.1), Frame.CHEST, v(1, 0.1, -0.1)), look = 70f,
        )
    }

    private fun sideReady(): Pose = with(BoxKravKit) {
        St(yaw = 0f, lead = v(0.16, A, 0.0), rear = v(-0.16, A, 0.0), root = v(0.0, 0.89, 0.0),
            leadEnd = v(0.3, 0, 1).norm(), rearEnd = v(-0.3, 0, 1).norm()).guard(look = 55f)
    }

    /** Cotovelada para trás com o braço direito, olhando por cima do ombro. */
    private fun backElbow(): Pose = with(BoxKravKit) {
        St(yaw = 0f, lead = v(0.16, A, 0.0), rear = v(-0.16, A, 0.0), root = v(0.0, 0.88, -0.04),
            leadEnd = v(0.3, 0, 1).norm(), rearEnd = v(-0.3, 0, 1).norm()).guard(
            dYaw = -15f, pitch = -3f,
            armR = Ik(v(-0.21, -0.24, 0.02), Frame.CHEST, v(-0.1, -0.2, -1)), look = -75f,
        )
    }

    private fun backReady(): Pose = with(BoxKravKit) {
        St(yaw = 0f, lead = v(0.16, A, 0.0), rear = v(-0.16, A, 0.0), root = v(0.0, 0.89, 0.0),
            leadEnd = v(0.3, 0, 1).norm(), rearEnd = v(-0.3, 0, 1).norm()).guard(look = -60f)
    }

    /** Clinch: mãos à frente segurando a nuca imaginária (ou o saco). */
    private fun clinchArms(p: Pose, y: Float, z: Float, x: Float = 0.13f): Pose = with(BoxKravKit) {
        armW(armW(p, Side.L, v(x, y, z), v(0.6, -1, -0.2)), Side.R, v(-x, y, z), v(-0.6, -1, -0.2))
    }

    private fun St.kneeStrike(bagZ: Float? = null): Pose = with(BoxKravKit) {
        val p = guard(dRoot = v(0.05, 0.05, 0.1), dYaw = 20f, pitch = -10f,
            lead = lead, rear = v(-0.08, 0.6, 0.2), rearEnd = v(0, -1, 0.3).norm())
            .let { it.copy(legR = ank(v(-0.08, 0.6, 0.2), v(0, 0.6, 1), v(0, -0.8, 0.6).norm())) }
        val pp = p.copy(legL = ank(lead + v(0, 0.045, 0), v(0.1, 0.2, 1), v(-0.1, -0.4, 1).norm()))
        if (bagZ == null) clinchArms(pp, 1.22f, 0.42f) else clinchArms(pp, 1.3f, bagZ - 0.1f, 0.15f)
    }

    private fun St.kneeReady(bagZ: Float? = null): Pose = with(BoxKravKit) {
        val p = guard(dYaw = 15f)
        if (bagZ == null) clinchArms(p, 1.42f, 0.44f) else clinchArms(p, 1.36f, bagZ - 0.1f, 0.15f)
    }

    /** Chute frontal baixo com a perna de trás: recolhe → estende de baixo para cima. */
    private fun St.kickChamber(): Pose = with(BoxKravKit) {
        guard(dRoot = v(0.05, 0.01, 0.1), dYaw = 12f, pitch = -4f, rear = v(-0.08, 0.48, 0.12),
            leadEnd = v(-0.2, -0.3, 1).norm()).let { it.copy(legR = ank(v(-0.08, 0.48, 0.12), v(0, 0.3, 1), v(0, -0.6, 0.8).norm())) }
    }

    private fun St.kickOut(): Pose = with(BoxKravKit) {
        guard(dRoot = v(0.06, 0.02, 0.12), dYaw = 15f, pitch = -8f, rear = v(-0.03, 0.55, 0.62),
            leadEnd = v(-0.2, -0.3, 1).norm()).let { it.copy(legR = ank(v(-0.03, 0.55, 0.62), v(0, 1, 0.3), v(0, 0.1, 1).norm())) }
    }

    /** Teep com a perna da frente. */
    private fun St.teepChamber(): Pose = with(BoxKravKit) {
        guard(dRoot = v(-0.05, 0.01, -0.07), pitch = -6f, lead = v(0.08, 0.6, 0.28))
            .let { it.copy(legL = ank(v(0.08, 0.6, 0.28), v(0, 1, 0.5), v(0, 0.5, 1).norm())) }
    }

    private fun St.teepOut(): Pose = with(BoxKravKit) {
        guard(dRoot = v(-0.07, 0.02, -0.1), pitch = -14f, neckFlex = 14f, lead = v(0.07, 0.8, 0.62))
            .let { it.copy(legL = ank(v(0.07, 0.8, 0.62), v(0, 1, 0.2), V3.UP)) }
    }

    /** Posições da defesa 360 para o braço esquerdo (1 = acima da cabeça ... 5 = diagonal baixa). */
    private fun def360(i: Int): Ik = when (i) {
        1 -> Ik(v(-0.02, 0.44, 0.2), Frame.CHEST, v(1, 0.5, 0.1), v(-1, 0.1, 0.2).norm())
        2 -> Ik(v(0.24, 0.42, 0.18), Frame.CHEST, v(1, 0.1, -0.1), v(-0.3, 1, 0.2).norm())
        3 -> Ik(v(0.4, 0.16, 0.16), Frame.CHEST, v(0.8, -1, -0.2), V3.UP)
        4 -> Ik(v(0.42, -0.22, 0.14), Frame.CHEST, v(0.6, -1, -0.4), v(0.1, 1, 0.2).norm())
        else -> Ik(v(0.22, -0.46, 0.3), Frame.CHEST, v(0.8, -0.2, -0.6), v(0.2, -1, 0.3).norm())
    }

    private fun Pose.withDef(s: Side, i: Int, drop: Float = 0f): Pose {
        val d = def360(i)
        val p = if (drop != 0f) copy(root = root + v(0, drop, 0), flex = flex + 6f) else this
        return if (s == Side.L) p.withArm(Side.L, d) else p.withArm(Side.R, br.com.rumoaos5km.motion.mirror(d) as Ik)
    }

    // ------------------------------------------------------------ Drills

    fun posturas() = motion(View.DESTAQUE) {
        with(BoxKravKit) {
            key(passive(), hold = 0.8f, move = 0.3f, effort = 0.1f)
            key(ST.guard(dRoot = v(0, -0.02, 0)), hold = 0.8f, move = 0.6f, effort = 0.8f)
        }
        hidden += View.CIMA
    }

    fun palma() = motion(View.LADO) {
        with(BoxKravKit) {
            val g = openGuard(ST.guard())
            key(g, hold = 0.45f, move = 0.13f, effort = 0.2f)
            key(ST.hit(Hit.CROSS, palm = true), hold = BoxKravKit.HIT_HOLD, move = 0.25f, effort = 1f)
            key(g, hold = 0.35f, move = 0.13f, effort = 0.2f)
            key(ST.hit(Hit.JAB, palm = true), hold = BoxKravKit.HIT_HOLD, move = 0.25f, effort = 1f)
        }
        hidden += View.CIMA
    }

    fun martelo() = motion(View.LADO) {
        with(BoxKravKit) {
            key(ST.guard(), hold = 0.4f, move = 0.3f, effort = 0.2f)
            key(ST.hammerUp(), hold = 0.1f, move = 0.16f, effort = 0.6f)
            key(ST.hammerDown(), hold = BoxKravKit.HIT_HOLD + 0.05f, move = 0.35f, effort = 1f)
        }
        hidden += View.CIMA
    }

    fun cotoveladaFrontal() = motion(View.DESTAQUE) {
        with(BoxKravKit) {
            key(ST.guard(), hold = 0.4f, move = 0.15f, effort = 0.2f)
            key(ST.elbowRear(), hold = BoxKravKit.HIT_HOLD + 0.05f, move = 0.3f, effort = 1f)
            key(ST.guard(), hold = 0.4f, move = 0.15f, effort = 0.2f)
            key(ST.elbowLead(), hold = BoxKravKit.HIT_HOLD + 0.05f, move = 0.3f, effort = 1f)
        }
        hidden += View.CIMA
    }

    fun cotoveladaLateralTras() = motion(View.FRENTE) {
        key(sideReady(), hold = 0.4f, move = 0.15f, effort = 0.3f)
        key(sideElbow(), hold = BoxKravKit.HIT_HOLD + 0.1f, move = 0.35f, effort = 1f)
        key(backReady(), hold = 0.4f, move = 0.15f, effort = 0.3f)
        key(backElbow(), hold = BoxKravKit.HIT_HOLD + 0.1f, move = 0.35f, effort = 1f)
        hidden += View.CIMA
    }

    fun joelhada(bag: Boolean) = motion(View.LADO) {
        val bagZ = if (bag) 0.62f else null
        if (bag) { prop(BoxKravKit.bag(z = 0.62f + 0.0f, bottom = 0.55f)); hidden += View.FRENTE }
        key(ST.kneeReady(bagZ), hold = 0.35f, move = 0.2f, effort = 0.3f)
        key(ST.kneeStrike(bagZ), hold = BoxKravKit.HIT_HOLD + 0.05f, move = 0.3f, effort = 1f)
        hidden += View.CIMA
    }

    fun chuteFrontal(bag: Boolean) = motion(View.LADO) {
        if (bag) { prop(BoxKravKit.bag(z = 0.86f, bottom = 0.3f, top = 1.55f)); hidden += View.FRENTE }
        with(BoxKravKit) {
            key(ST.guard(), hold = 0.4f, move = 0.15f, effort = 0.2f)
            key(ST.kickChamber(), hold = 0f, move = 0.12f, effort = 0.7f)
            key(ST.kickOut(), hold = BoxKravKit.HIT_HOLD, move = 0.13f, effort = 1f)
            key(ST.kickChamber(), hold = 0f, move = 0.2f, effort = 0.6f)
        }
        hidden += View.CIMA
    }

    fun teep() = motion(View.LADO) {
        with(BoxKravKit) {
            key(ST.guard(), hold = 0.4f, move = 0.18f, effort = 0.2f)
            key(ST.teepChamber(), hold = 0f, move = 0.15f, effort = 0.7f)
            key(ST.teepOut(), hold = BoxKravKit.HIT_HOLD + 0.05f, move = 0.18f, effort = 1f)
            key(ST.teepChamber(), hold = 0f, move = 0.22f, effort = 0.6f)
        }
        hidden += View.CIMA
    }

    fun defesa360() = motion(View.FRENTE) {
        val base = passive()
        key(base, hold = 0.25f, move = 0.14f, effort = 0.2f)
        for (s in listOf(Side.L, Side.R)) for (i in 1..5) {
            key(base.withDef(s, i, drop = if (i >= 4) -0.08f else 0f), hold = BoxKravKit.HIT_HOLD + 0.1f, move = 0.16f, effort = 1f)
            key(base, hold = 0.06f, move = 0.14f, effort = 0.2f)
        }
        hidden += View.CIMA
    }

    fun defendeContra() = motion(View.DESTAQUE) {
        with(BoxKravKit) {
            val g = ST.guard()
            key(g, hold = 0.4f, move = 0.14f, effort = 0.2f)
            // Bloqueio externo (posição 3) e soco de trás ao mesmo tempo.
            val burst = ST.hit(Hit.CROSS).withDef(Side.L, 3)
            key(burst, hold = BoxKravKit.HIT_HOLD + 0.05f, move = 0.2f, effort = 1f)
            key(ST.hammerUp(), hold = 0f, move = 0.15f, effort = 0.7f)
            key(ST.hammerDown(), hold = 0.05f, move = 0.2f, effort = 1f)
            key(ST.kneeReady(), hold = 0f, move = 0.15f, effort = 0.6f)
            key(ST.kneeStrike(), hold = 0.1f, move = 0.25f, effort = 1f)
            val back = ST.moved(v(0, 0, -0.3))
            key(ST.copy(rear = back.rear, root = ST.root + v(0, 0, -0.15)).guard(), hold = 0f, move = 0.18f, effort = 0.5f)
            key(back.guard(look = 30f), hold = 0.25f, move = 0.2f, effort = 0.3f)
            key(back.guard(look = -30f), hold = 0.2f, move = 0.35f, effort = 0.3f)
        }
        hidden += View.CIMA
    }

    fun levantarTecnico() = motion(View.LADO) {
        with(BoxKravKit) {
            // Sentado: mão esquerda apoiada atrás, pé direito apoiado, mão direita protegendo o rosto.
            val sit = Pose(root = v(0, 0.14, 0), pitch = -36f, flex = 26f, neckFlex = 10f).copy(
                legL = ank(v(0.14, A, 0.78), v(0.2, 1, 0.4), v(0, 0.6, 1).norm()),
                legR = ank(v(-0.14, A, 0.42), v(-0.1, 1, 0.5), V3.FWD),
            ).withArm(Side.L, Ik(POST, Frame.WORLD, v(0.3, 0, -1), V3.BACK))
                .let { it.withArm(Side.R, BoxKravKit.GUARD_R) }
            // Quadril sobe apoiado na mão e no pé; perna esquerda passa por baixo.
            val hips = Pose(root = v(0.03, 0.2, -0.0), pitch = -50f, flex = 18f, roll = 6f, neckFlex = 14f).copy(
                legL = ank(v(0.08, 0.22, 0.2), v(0.2, 1, 0.5), v(0, -0.4, 1).norm()),
                legR = ank(v(-0.14, A, 0.42), v(-0.1, 1, 0.5), V3.FWD),
            ).withArm(Side.L, Ik(POST, Frame.WORLD, v(0.3, 0, -1), V3.BACK))
                .let { it.withArm(Side.R, BoxKravKit.GUARD_R) }
            val swing = Pose(root = v(0.0, 0.42, -0.22), yaw = 80f, pitch = 74f, flex = 12f, neckFlex = -30f, neckTwist = -30f).copy(
                legL = ank(v(0.14, A + 0.03f, -0.5), v(0.2, -0.6, 1), v(0, -0.7, 0.7).norm()),
                legR = ank(v(-0.14, A, 0.42), v(-0.1, 1, 0.5), V3.FWD),
            ).withArm(Side.L, Ik(POST, Frame.WORLD, v(0.3, 0, -1), V3.BACK))
                .let { it.withArm(Side.R, BoxKravKit.GUARD_R) }
            // Meio do giro: tronco tombado para o lado da mão de apoio (a mão não sai do chão).
            val turn = Pose(root = v(0.04, 0.3, -0.14), yaw = 35f, pitch = 10f, roll = -55f, flex = 10f, neckSide = 30f).copy(
                legL = ank(v(0.12, 0.2, -0.15), v(0.2, 0.2, 1), v(0, -0.6, 1).norm()),
                legR = ank(v(-0.14, A, 0.42), v(-0.1, 1, 0.5), V3.FWD),
            ).withArm(Side.L, Ik(POST, Frame.WORLD, v(0.3, 0, -1), V3.BACK)).let { it.withArm(Side.R, BoxKravKit.GUARD_R) }
            // Em pé, base com o pé direito à frente (o esquerdo ficou atrás, longe do agressor).
            val stand = St(root = v(0.0, 0.87, -0.02), yaw = 25f).guard(
                armL = br.com.rumoaos5km.motion.mirror(BoxKravKit.GUARD_R) as Ik, armR = br.com.rumoaos5km.motion.mirror(BoxKravKit.GUARD_L) as Ik,
            ).copy(
                neckTwist = -20f,
                legL = ank(v(0.14, A + 0.03f, -0.5), v(0.25, 0.2, 1), v(0.55, -0.45, 1).norm()),
                legR = ank(v(-0.14, A, 0.42), v(-0.1, 0.2, 1), v(0.3, 0, 1).norm()),
            ).let { q ->
                // Braço esquerdo em IK no mundo nesta animação (a mão fica parada no chão): guarda convertida.
                val g = q.armL as Ik
                val sk = br.com.rumoaos5km.motion.Rig.solve(q)
                q.withArm(Side.L, Ik(sk.neck + sk.chestRot.apply(g.target), Frame.WORLD, sk.chestRot.apply(g.pole!!)))
            }
            val mid = Pose(root = v(0.0, 0.66, -0.02), pitch = 28f, flex = 10f, neckFlex = -10f).copy(
                legL = ank(v(0.14, A + 0.03f, -0.5), v(0.2, 0.2, 1), v(0.3, -0.5, 1).norm()),
                legR = ank(v(-0.14, A, 0.42), v(-0.1, 0.5, 1), V3.FWD),
            ).withArm(Side.L, Ik(v(0.28, 0.7, 0.35), Frame.WORLD, v(0.5, -1, -0.5))).let { it.withArm(Side.R, BoxKravKit.GUARD_R) }
            key(sit, hold = 0.6f, move = 0.5f, effort = 0.2f)
            key(hips, hold = 0.1f, move = 0.2f, effort = 1f)
            key(turn, hold = 0f, move = 0.2f, effort = 1f)
            key(swing, hold = 0.15f, move = 0.35f, effort = 0.9f)
            key(mid, hold = 0f, move = 0.3f, effort = 0.8f)
            key(stand, hold = 0.8f, move = 0.5f, effort = 0.4f)
            // Volta a sentar pelo mesmo caminho (só para repetir o ciclo).
            key(mid, hold = 0f, move = 0.4f, effort = 0.3f)
            key(swing, hold = 0f, move = 0.25f, effort = 0.3f)
            key(turn, hold = 0f, move = 0.25f, effort = 0.3f)
            key(hips, hold = 0f, move = 0.4f, effort = 0.3f)
        }
        hidden += View.CIMA
    }

    fun burpeeCombo() = motion(View.LADO) {
        with(BoxKravKit) {
            key(ST.guard(), hold = 0.3f, move = 0.18f, effort = 0.3f)
            burpeeDown()
            key(ST.guard(), hold = 0.05f, move = 0.13f, effort = 0.5f)
            key(ST.hit(Hit.CROSS, palm = true), hold = 0.05f, move = 0.16f, effort = 1f)
            key(ST.elbowLead(), hold = 0.05f, move = 0.18f, effort = 1f)
            key(ST.kneeReady(), hold = 0f, move = 0.15f, effort = 0.6f)
            key(ST.kneeStrike(), hold = 0.1f, move = 0.25f, effort = 1f)
            key(ST.moved(v(0, 0, -0.25)).guard(look = 25f), hold = 0.2f, move = 0.3f, effort = 0.3f)
        }
        hidden += View.CIMA
    }

    /** Corrida no lugar com joelhos altos: braços em IK no tórax, pés em IK no mundo. */
    private fun runPose(leftUp: Boolean, high: Float): Pose = with(BoxKravKit) {
        val fwdH = Ik(v(0.2, -0.12, 0.3), Frame.CHEST, v(0.2, -1, -0.6))
        val backH = Ik(v(0.2, -0.36, -0.14), Frame.CHEST, v(0.2, -0.6, -1))
        val up = v(0.1, high, 0.22)
        val down = v(0.1, A + 0.03f, -0.02)
        val base = Pose(root = v(0, Body.HIP_Y - 0.03f, -0.02), pitch = 6f, neckFlex = -4f)
        if (leftUp) base.copy(
            legL = ank(up, v(0.1, 0.5, 1), v(0, -0.6, 1).norm()), legR = ank(down.mirrorX(), v(-0.1, 0.2, 1), v(0, -0.4, 1).norm()),
            armL = backH, armR = br.com.rumoaos5km.motion.mirror(fwdH) as Ik,
        ) else base.copy(
            legR = ank(up.mirrorX(), v(-0.1, 0.5, 1), v(0, -0.6, 1).norm()), legL = ank(down, v(0.1, 0.2, 1), v(0, -0.4, 1).norm()),
            armR = br.com.rumoaos5km.motion.mirror(backH) as Ik, armL = fwdH,
        )
    }

    fun sprintGolpes() = motion(View.LADO) {
        with(BoxKravKit) {
            repeat(3) {
                key(runPose(true, 0.55f), hold = 0f, move = 0.16f, effort = 1f)
                key(runPose(false, 0.55f), hold = 0f, move = 0.16f, effort = 1f)
            }
            key(ST.guard(), hold = 0.05f, move = 0.13f, effort = 0.6f)
            repeat(2) {
                key(ST.hit(Hit.JAB, palm = true), hold = 0.03f, move = 0.13f, effort = 1f)
                key(ST.hit(Hit.CROSS, palm = true), hold = 0.03f, move = 0.13f, effort = 1f)
            }
            key(ST.guard(), hold = 0.05f, move = 0.2f, effort = 0.6f)
        }
        hidden += View.CIMA
    }

    fun chutesDoChao() = motion(View.LADO) {
        prop(Gear.mat(v(0, 0, 0.1), length = 1.9f, width = 0.75f))
        with(BoxKravKit) {
            fun lying(kickL: Boolean, out: Boolean): Pose {
                val chamber = v(0.11, 0.5, 0.2)
                val ext = v(0.1, 0.52, 0.82)
                val l = if (kickL) (if (out) ext else chamber) else chamber
                val r = if (!kickL) (if (out) ext else chamber).mirrorX() else chamber.mirrorX()
                val heel = V3.UP
                return Pose(root = v(0, 0.13, 0), pitch = -72f, flex = 16f, neckFlex = 30f, roll = if (kickL) -8f else 8f).copy(
                    legL = ank(l, v(0.2, 1, 0.2), if (kickL && out) heel else v(0, 0.6, 1).norm()),
                    legR = ank(r, v(-0.2, 1, 0.2), if (!kickL && out) heel else v(0, 0.6, 1).norm()),
                    armL = BoxKravKit.GUARD_L, armR = BoxKravKit.GUARD_R,
                )
            }
            key(lying(true, false), hold = 0.3f, move = 0.15f, effort = 0.4f)
            key(lying(true, true), hold = BoxKravKit.HIT_HOLD + 0.05f, move = 0.22f, effort = 1f)
            key(lying(false, false), hold = 0.2f, move = 0.15f, effort = 0.4f)
            key(lying(false, true), hold = BoxKravKit.HIT_HOLD + 0.05f, move = 0.22f, effort = 1f)
        }
        hidden += View.CIMA
    }

    fun sacoPalmaMartelo() = motion(View.DESTAQUE) {
        prop(BoxKravKit.bag())
        hidden += View.CIMA
        hidden += View.FRENTE
        with(BoxKravKit) {
            val g = openGuard(ST.guard())
            key(g, hold = 0.4f, move = 0.13f, effort = 0.2f)
            key(ST.hit(Hit.CROSS, aim = AIM, palm = true), hold = BoxKravKit.HIT_HOLD, move = 0.2f, effort = 1f)
            key(ST.hit(Hit.JAB, aim = AIM, palm = true), hold = BoxKravKit.HIT_HOLD, move = 0.25f, effort = 1f)
            key(ST.hammerUp(), hold = 0.05f, move = 0.16f, effort = 0.6f)
            key(ST.hammerDown(aim = v(0.0, 1.32, AIM.z)), hold = BoxKravKit.HIT_HOLD + 0.05f, move = 0.3f, effort = 1f)
        }
    }
}
