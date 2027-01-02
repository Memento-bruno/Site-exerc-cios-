package br.com.rumoaos5km.motion.library

import br.com.rumoaos5km.kmp.Math
import br.com.rumoaos5km.motion.Body
import br.com.rumoaos5km.motion.Ease
import br.com.rumoaos5km.motion.Mannequin
import br.com.rumoaos5km.motion.Rig
import br.com.rumoaos5km.motion.Rot
import br.com.rumoaos5km.motion.lerp
import br.com.rumoaos5km.motion.lerpPose
import br.com.rumoaos5km.motion.Frame
import br.com.rumoaos5km.motion.Gear
import br.com.rumoaos5km.motion.Ik
import br.com.rumoaos5km.motion.Limb
import br.com.rumoaos5km.motion.Motion
import br.com.rumoaos5km.motion.Palette
import br.com.rumoaos5km.motion.Pose
import br.com.rumoaos5km.motion.Prop
import br.com.rumoaos5km.motion.Rod
import br.com.rumoaos5km.motion.Side
import br.com.rumoaos5km.motion.V3
import br.com.rumoaos5km.motion.View
import br.com.rumoaos5km.motion.capsule
import br.com.rumoaos5km.motion.mirror
import br.com.rumoaos5km.motion.rad
import br.com.rumoaos5km.motion.sphere
import br.com.rumoaos5km.motion.v
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.sqrt

/** Animações dos drills do grupo JiuJitsu (exercícios em composeResources/files/exercicios/drills-jiu-jitsu.json). Lista de ids: android/tools/motion-preview/grupos/JiuJitsu.txt */
object JiuJitsu : MotionGroup {
    override val name = "JiuJitsu"
    override val motions: Map<String, () -> Motion> = mapOf(
        "jj-fuga-de-quadril" to ::fugaDeQuadril,
        "jj-ponte-upa" to ::ponteUpa,
        "jj-technical-stand-up" to ::technicalStandUp,
        "jj-sprawl" to ::sprawl,
        "jj-penetration-step-double-leg" to ::penetrationStep,
        "jj-troca-de-base-hip-switch" to ::hipSwitch,
        "jj-bear-crawl" to ::bearCrawl,
        "jj-caminhada-de-gorila" to ::gorila,
        "jj-movimentacao-de-guarda" to ::movimentacaoGuarda,
        "jj-passagem-toreando-no-ar" to { toreando(dummy = false) },
        "jj-passagem-toreando-no-boneco" to { toreando(dummy = true) },
        "jj-rolamento-para-frente" to ::rolamentoFrente,
        "jj-rolamento-para-tras" to ::rolamentoTras,
        "jj-granby-roll" to ::granby,
        "jj-inversao" to ::inversao,
        "jj-ukemi-queda-para-tras" to ::ukemiTras,
        "jj-ukemi-queda-lateral" to ::ukemiLateral,
        "jj-pegada-kimono-barra-fixa" to ::kimonoBarra,
    )

    private const val A = Body.ANKLE_Y
    private val FLAT = V3.FWD
    private val PLANK_TOE = v(0, -0.75, 0.66).norm()
    private const val FY = 0.14f

    private fun ank(p: V3, pole: V3 = v(0.12, 0, 1), end: V3? = null) = Ik(p, Frame.WORLD, pole, end)

    /** Põe os dois pés em pontos do mundo (escreva o direito com x negativo). */
    private fun Pose.feet(l: V3, r: V3, poleL: V3 = v(0.15, 0, 1), endL: V3? = null, endR: V3? = null, poleR: V3? = null): Pose =
        copy(legL = ank(l, poleL, endL ?: FLAT), legR = ank(r, poleR ?: poleL.mirrorX(), endR ?: endL ?: FLAT))

    private fun armsW(p: Pose, l: V3, pole: V3 = v(0.5, 0, -1), end: V3? = null, grip: V3? = null, r: V3 = l.mirrorX()): Pose =
        p.copy(armL = Ik(l, Frame.WORLD, pole, end, grip), armR = Ik(r, Frame.WORLD, pole.mirrorX(), end?.mirrorX(), grip?.mirrorX()))

    private fun Pose.hands(l: Limb, r: Limb) = copy(armL = l, armR = mirror(r))

    /** Pernas encolhidas presas à bacia (para rolamentos: o "bolinho" gira junto com o corpo). */
    private fun tuck(x: Float = 0.13f, y: Float = -0.3f, z: Float = 0.02f) =
        Ik(v(x, y, z), Frame.PELVIS, v(0.1, 0.5, 1), v(0, -0.4, 1).norm())



    /** Puxa para perto do ombro as mãos (IK no mundo) que estariam fora do alcance. */
    private fun reachable(p: Pose, max: Float = 0.6f): Pose {
        val sk = Rig.solve(p)
        fun fix(side: Side, l: Limb): Limb {
            if (l !is Ik || l.frame != Frame.WORLD) return l
            val sh = sk.arm(side).root
            val d = l.target - sh
            return if (d.len() <= max) l else l.copy(target = sh + d.norm() * max)
        }
        return p.copy(armL = fix(Side.L, p.armL), armR = fix(Side.R, p.armR))
    }

    // ------------------------------------------------------------ Contato com o chão (rolamentos)

    /** Ponto mais baixo do corpo (todas as partes). Só para poses com membros presos ao corpo (fk / PELVIS). */
    private fun lowest(p: Pose): Float {
        val sk = Rig.solve(p)
        return Mannequin.parts(sk).minOf { part ->
            val e = part.shape
            val ext = sqrt((e.axes.cx.y * e.radii.x).let { it * it } + (e.axes.cy.y * e.radii.y).let { it * it } + (e.axes.cz.y * e.radii.z).let { it * it })
            e.center.y - ext
        }
    }

    private fun grounded(p: Pose, gap: Float = 0.004f) = p.copy(root = p.root + v(0, gap - lowest(p), 0))

    /**
     * Rolamento: interpola as formas do corpo, avança [radius] × ângulo girado (como uma bola) e apoia cada
     * quadro no chão. A última pose volta à primeira quase sem tempo (mesma orientação, 360° depois).
     */
    private fun MotionBuilder.rollPath(shapes: List<Pose>, efforts: List<Float>, z0: Float, radius: Float, steps: Int = 4, dt: Float = 0.09f, holdFirst: Float = 0.35f, holdLast: Float = 0.35f, loopBack: Float = 0.02f) {
        val p0 = shapes[0].pitch
        val all = mutableListOf<Pair<Pose, Float>>()
        for (i in 0 until shapes.size - 1) for (k in 0 until steps) {
            val t = k.toFloat() / steps
            all += lerpPose(shapes[i], shapes[i + 1], t) to lerp(efforts[i], efforts[i + 1], t)
        }
        all += shapes.last() to efforts.last()
        all.forEachIndexed { idx, (p, e) ->
            val z = z0 + p.root.z + radius * rad(p.pitch - p0)
            val g = grounded(p.copy(root = v(p.root.x, 0.5f, z)))
            val last = idx == all.size - 1
            key(g, hold = if (idx == 0) holdFirst else if (last) holdLast else 0f, move = if (last) loopBack else dt, effort = e, ease = Ease.LINEAR)
        }
    }

    private fun shape(pitch: Float, flex: Float, neck: Float, arms: Limb, legs: Ik, yaw: Float = 0f, roll: Float = 0f, z: Float = 0f) =
        Pose(root = v(0, 0.5, z), yaw = yaw, pitch = pitch, roll = roll, flex = flex, neckFlex = neck).hands(arms, arms).copy(legL = legs, legR = mirror(legs))

    private fun mat(len: Float = 2.4f, z: Float = 0f, w: Float = 1.3f) = Gear.mat(v(0, 0, z), length = len, width = w)

    // ================================================================== No chão, de costas

    /** Deitado de costas (cabeça para -z), joelhos dobrados e pés no chão. */
    private fun supine(hipY: Float = 0.135f): Pose {
        val neckY = 0.13f; val neckZ = -0.55f
        val b = asin(((hipY - neckY) / Body.TORSO).coerceIn(-1f, 1f))
        return Pose(root = v(0, hipY, neckZ + Body.TORSO * cos(b)), pitch = -90f - Math.toDegrees(b.toDouble()).toFloat(), neckFlex = 12f)
            .copy(legL = ank(v(0.16, A, 0.34), v(0.2, 1, 0.2), FLAT), legR = ank(v(-0.16, A, 0.34), v(-0.2, 1, 0.2), FLAT))
    }

    fun fugaDeQuadril() = motion(View.DESTAQUE) {
        val frame = fk(D.dir(30, -20), 105f, bendTo = V3.FWD)
        val k0 = supine().hands(frame, frame)
        // De lado (apoiado no ombro direito), quadril empurrado para trás: corpo em "C".
        val k1 = Pose(root = v(0.2, 0.17, -0.04), pitch = -90f, roll = 62f, flex = 26f, neckFlex = 24f)
            .hands(fk(D.dir(35, -15), 10f), fk(D.dir(35, -15), 10f))
            .copy(legL = ank(v(0.06, 0.13, 0.46), v(-1, 0.3, 0.2), FLAT), legR = ank(v(0.16, A, 0.4), v(-1, 0.3, 0.2), FLAT))
        key(k0, hold = 0.3f, move = 0.5f, effort = 0.3f)
        key(k1, hold = 0.35f, move = 0.5f, effort = 1f)
        key(k0, hold = 0.3f, move = 0.5f, effort = 0.3f)
        key(k1.mirrored(), hold = 0.35f, move = 0.5f, effort = 1f)
    }

    fun ponteUpa() = motion(View.DESTAQUE) {
        val arms = fk(D.dir(18, 80), 10f)
        val k0 = supine().hands(arms, arms).copy(legL = ank(v(0.16, A, 0.26), v(0.2, 1, 0.2), FLAT), legR = ank(v(-0.16, A, 0.26), v(-0.2, 1, 0.2), FLAT))
        val hi = supine(0.42f)
        val k1 = hi.copy(roll = 28f, neckTwist = -20f, legL = k0.legL, legR = k0.legR)
            .hands(fk(D.dir(150, -40), 15f), fk(D.dir(40, 45), 20f))
        key(k0, hold = 0.35f, move = 0.45f, effort = 0.3f)
        key(k1, hold = 0.4f, move = 0.6f, effort = 1f)
        key(k0, hold = 0.35f, move = 0.45f, effort = 0.3f)
        key(k1.mirrored(), hold = 0.4f, move = 0.6f, effort = 1f)
    }

    fun movimentacaoGuarda() = motion(View.DESTAQUE) {
        val armsG = fk(D.dir(75, 15), 85f)
        fun g(roll: Float, lDir: V3, lBend: Float, rDir: V3, rBend: Float) =
            Pose(root = v(0, 0.14, -0.02), pitch = -100f, roll = roll, flex = 18f, neckFlex = 30f).hands(armsG, armsG)
                .copy(legL = fk(lDir, lBend, bendTo = V3.DOWN), legR = mirror(fk(rDir, rBend, bendTo = V3.DOWN)))
        val k0 = g(0f, D.dir(40, 15), 60f, D.dir(40, 15), 60f)
        val k1 = g(30f, D.dir(62, 20), 15f, D.dir(25, 30), 90f)
        val k2 = g(0f, D.dir(25, 25), 90f, D.dir(58, 10), 20f)
        key(k0, hold = 0f, move = 0.45f, effort = 0.6f)
        key(k1, hold = 0.1f, move = 0.45f, effort = 1f)
        key(k2, hold = 0f, move = 0.45f, effort = 0.7f)
        key(k1.mirrored(), hold = 0.1f, move = 0.45f, effort = 1f)
    }

    fun inversao() = motion(View.LADO) {
        val arms = fk(D.dir(20, 65), 15f)
        val planted = Ik(v(0.16, -0.34, -0.05), Frame.PELVIS, v(0.1, 0.5, 1), v(0, -0.9, 0.3).norm())
        val ball = tuck(0.13f, -0.25f, 0.12f)
        val s0 = shape(-90f, 0f, 12f, arms, planted, z = 0f)
        fun inv(yaw: Float) = shape(-148f, 40f, 60f, arms, ball, yaw = yaw, z = -0.5f)
        val s1 = shape(-90f, 0f, 12f, arms, planted, yaw = 180f, z = -1.1f)
        prop(mat(z = -0.5f, len = 2.6f, w = 1.4f))
        rollPath(listOf(s0, inv(0f), inv(90f), inv(180f), s1, inv(180f), inv(90f), inv(0f), s0),
            listOf(0.3f, 1f, 1f, 1f, 0.3f, 1f, 1f, 1f, 0.3f), z0 = 0f, radius = 0f, steps = 3, dt = 0.13f, loopBack = 0.01f)
    }

    // ================================================================== Levantar, sprawl, quedas

    fun technicalStandUp() = motion(View.LADO) {
        val guardL = ik(0.15, 0.55, 0.35, pole = v(0.5, -0.5, -1))
        val k0 = Pose(root = v(0, 0.14, 0.0), pitch = -22f, neckFlex = 8f)
            .copy(legL = ank(v(0.17, A, 0.38), v(0.3, 1, 0.5), FLAT), legR = ank(v(-0.16, 0.1, 0.72), v(-0.1, 1, 0.1), FLAT),
                armL = guardL, armR = Ik(v(-0.27, 0.03, -0.2), Frame.WORLD, v(-0.6, 0, 0.6)))
        val k1 = Pose(root = v(-0.02, 0.36, 0.02), pitch = -38f, roll = 22f, neckFlex = 20f)
            .copy(legL = ank(v(0.17, A, 0.38), v(0.3, 0.6, 1), FLAT), legR = ank(v(-0.18, 0.34, -0.05), v(-0.4, 0.3, 1), v(0, -0.1, -1).norm()),
                armL = guardL.copy(target = v(0.15, 0.7, 0.35)), armR = Ik(v(-0.27, 0.03, -0.2), Frame.WORLD, v(-0.6, 0, 0.6)))
        val k2 = Pose(root = v(0, 0.55, -0.02), pitch = 38f, neckFlex = -20f)
            .copy(legL = ank(v(0.17, A, 0.38), v(0.3, 0, 1), FLAT), legR = ank(v(-0.16, A + 0.02f, -0.5), v(-0.2, -0.3, 1), v(0, -0.25, 1).norm()),
                armL = guardL.copy(target = v(0.15, 0.85, 0.35)), armR = Ik(v(-0.22, 0.6, 0.0), Frame.WORLD, v(-0.6, -0.5, -0.6)))
        val k3 = Pose(root = v(0, 0.84, -0.04), pitch = 12f, neckFlex = -5f)
            .copy(legL = ank(v(0.17, A, 0.36), v(0.3, 0, 1), FLAT), legR = ank(v(-0.16, A, -0.42), v(-0.2, 0, 1), v(-0.3, 0, 1).norm()),
                armL = guardL.copy(target = v(0.18, 1.2, 0.35)), armR = Ik(v(-0.18, 1.2, 0.25), Frame.WORLD, v(-0.6, -0.5, -0.6)))
        key(k0, hold = 0.45f, move = 0.4f, effort = 0.4f)
        key(k1, hold = 0.05f, move = 0.35f, effort = 1f)
        key(k2, hold = 0.05f, move = 0.4f, effort = 0.9f)
        key(k3, hold = 0.5f, move = 1.0f, effort = 0.5f)
        hidden += View.CIMA
    }

    private fun crouchHands(hz: Float = 0.44f, hy: Float = 0.03f) =
        armsW(Pose(root = v(0, 0.4, -0.1), pitch = 72f, neckFlex = -30f)
            .feet(v(0.2, A, 0.0), v(-0.2, A, 0.0), poleL = v(0.6, 0.7, 1), endL = v(0.2, 0, 1).norm(), endR = v(-0.2, 0, 1).norm()),
            v(0.2, hy, hz), pole = v(0.5, 0, -1), end = V3.FWD)

    fun sprawl() = motion(View.LADO) {
        val stand = armsW(Pose(root = v(0, 0.8, -0.03), pitch = 24f, neckFlex = -12f).feet(v(0.2, A, 0.05), v(-0.2, A, -0.05), poleL = v(0.3, 0, 1)), v(0.25, 0.95, 0.35), pole = v(0.4, -0.3, -1))
        val down = crouchHands()
        val spr = armsW(Pose(root = v(0, 0.28, -0.2), pitch = 72f, flex = -20f, neckFlex = -24f)
            .feet(v(0.28, FY, -1.0), v(-0.28, FY, -1.0), poleL = v(0.2, 1, 0.1), endL = PLANK_TOE, endR = PLANK_TOE),
            v(0.2, 0.03, 0.44), end = V3.FWD)
        val kick = armsW(Pose(root = v(0, 0.42, -0.14), pitch = 76f, neckFlex = -20f)
            .feet(v(0.18, 0.3, -0.7), v(-0.18, 0.3, -0.7), poleL = v(0.2, 0, 1), endL = PLANK_TOE, endR = PLANK_TOE), v(0.2, 0.03, 0.44), end = V3.FWD)
        key(stand, hold = 0.3f, move = 0.25f, effort = 0.3f)
        key(down, hold = 0f, move = 0.14f, effort = 0.7f)
        key(kick, hold = 0f, move = 0.14f, effort = 0.8f)
        key(spr, hold = 0.3f, move = 0.16f, effort = 1f)
        key(kick, hold = 0f, move = 0.14f, effort = 1f)
        key(down, hold = 0f, move = 0.3f, effort = 0.8f)
        hidden += View.CIMA
    }

    fun penetrationStep() = motion(View.LADO) {
        val guard = fk(D.dir(62, 12), 75f)
        val k0 = Pose(root = v(0, 0.72, 0.0), pitch = 30f, neckFlex = -22f).hands(guard, guard)
            .feet(v(0.16, A, 0.3), v(-0.18, A, -0.35), poleL = v(0.3, 0, 1), endR = v(-0.3, 0, 1).norm())
        val reach = fk(D.dir(75, 25), 45f)
        // Joelho da frente desce até o colchão, pé de trás empurra.
        val k1 = Pose(root = v(0.02, 0.45, 0.45), pitch = 42f, neckFlex = -35f).hands(reach, reach)
            .copy(legL = ank(v(0.15, 0.13, 0.22), v(0, -0.6, 1), v(0, 0.25, -1).norm()), legR = ank(v(-0.18, A, -0.22), v(-0.2, 0, 1), v(-0.2, -0.3, 1).norm()))
        val hug = fk(D.dir(55, 20), 100f, bendTo = v(-1, 0, 0.3))
        // Perna de trás passa à frente e o corpo sobe abraçando as pernas do oponente imaginário.
        val k2 = Pose(root = v(-0.02, 0.5, 0.62), pitch = 32f, neckFlex = -30f).hands(hug, hug)
            .copy(legL = ank(v(0.15, 0.13, 0.22), v(0, -0.6, 1), v(0, 0.25, -1).norm()), legR = ank(v(-0.2, A, 0.82), v(-0.2, 0.3, 1), FLAT))
        val k3 = Pose(root = v(0, 0.82, 0.75), pitch = 16f, neckFlex = -12f).hands(hug, hug)
            .copy(legL = ank(v(0.18, A, 0.6), v(0.2, 0, 1), FLAT), legR = ank(v(-0.2, A, 0.86), v(-0.2, 0, 1), FLAT))
        val back = k0.copy(root = v(0, 0.78, 0.38)).feet(v(0.17, A + 0.06f, 0.4), v(-0.18, A + 0.06f, 0.2), poleL = v(0.3, 0, 1))
        key(k0, hold = 0.35f, move = 0.3f, effort = 0.4f)
        key(k1, hold = 0.1f, move = 0.3f, effort = 1f)
        key(k2, hold = 0.05f, move = 0.3f, effort = 0.9f)
        key(k3, hold = 0.35f, move = 0.45f, effort = 0.8f)
        key(back, hold = 0f, move = 0.45f, effort = 0.3f)
        hidden += View.CIMA
    }

    fun hipSwitch() = motion(View.DESTAQUE) {
        // Base de cem quilos "no ar": mãos no chão, peito baixo, pernas abertas na ponta dos pés.
        val base = armsW(Pose(root = v(0, 0.4, -0.16), pitch = 74f, neckFlex = -25f)
            .feet(v(0.34, FY, -0.92), v(-0.34, FY, -0.92), poleL = v(0.3, -1, 0.3), endL = PLANK_TOE, endR = PLANK_TOE),
            v(0.2, 0.03, 0.3), end = V3.FWD)
        // Troca de quadril: a perna direita passa por baixo da esquerda e o quadril vira para o lado.
        val sw = armsW(Pose(root = v(0, 0.32, -0.2), pitch = 74f, roll = -68f, twist = 68f, neckFlex = -25f)
            .copy(legL = ank(v(-0.55, 0.12, -0.32), v(-0.2, 1, 0.4), v(-1, 0, 0.1).norm()), legR = ank(v(0.08, A, -0.78), v(0.4, -0.2, 0.6), v(0, -0.5, 1).norm())),
            v(0.2, 0.03, 0.3), end = V3.FWD)
        val mid = armsW(Pose(root = v(0, 0.44, -0.2), pitch = 74f, roll = -34f, twist = 34f, neckFlex = -25f)
            .copy(legL = ank(v(-0.12, 0.3, -0.55), v(-0.2, 1, 0.4), v(-0.6, -0.3, 0.3).norm()), legR = ank(v(0.2, FY, -0.85), v(0.4, -0.6, 0.4), PLANK_TOE)),
            v(0.2, 0.03, 0.3), end = V3.FWD)
        key(base, hold = 0.3f, move = 0.25f, effort = 0.5f)
        key(mid, hold = 0f, move = 0.25f, effort = 0.8f)
        key(sw, hold = 0.35f, move = 0.25f, effort = 1f)
        key(mid, hold = 0f, move = 0.25f, effort = 0.8f)
        key(base, hold = 0.3f, move = 0.25f, effort = 0.5f)
        key(mid.mirrored(), hold = 0f, move = 0.25f, effort = 0.8f)
        key(sw.mirrored(), hold = 0.35f, move = 0.25f, effort = 1f)
        key(mid.mirrored(), hold = 0f, move = 0.25f, effort = 0.8f)
    }

    // ================================================================== Quadrupedia

    private class Quad(val root: V3, val hL: V3, val hR: V3, val fL: V3, val fR: V3)

    private fun bearPose(q: Quad): Pose {
        val p = Pose(root = q.root, pitch = 90f, neckFlex = -45f)
            .copy(legL = ank(q.fL, v(0.1, -1, 0.5), PLANK_TOE), legR = ank(q.fR, v(-0.1, -1, 0.5), PLANK_TOE))
        return armsW(p, q.hL, pole = v(0.3, 0, -1), end = V3.FWD, r = q.hR)
    }

    private fun MotionBuilder.crawl(build: (Quad) -> Pose, start: Quad, stepLen: Float, moves: Int, dt: Float, lift: Float, effort: Float) {
        var q = start
        val seq = (0 until moves).map { 1f } + (0 until moves).map { -1f }
        seq.forEachIndexed { i, dir ->
            val pairA = i % 2 == 0
            val d = v(0, 0, stepLen * dir)
            fun mv(p: V3, on: Boolean, half: Boolean) = if (!on) p else if (half) p + d * 0.5f + v(0, lift, 0) else p + d
            val mid = Quad(q.root + d * 0.25f, mv(q.hL, !pairA, true), mv(q.hR, pairA, true), mv(q.fL, pairA, true), mv(q.fR, !pairA, true))
            val end = Quad(q.root + d * 0.5f, mv(q.hL, !pairA, false), mv(q.hR, pairA, false), mv(q.fL, pairA, false), mv(q.fR, !pairA, false))
            key(build(q), hold = 0.02f, move = dt * 0.5f, effort = effort)
            key(build(mid), hold = 0f, move = dt * 0.5f, effort = effort)
            q = end
        }
    }

    fun bearCrawl() = motion(View.LADO) {
        val q = Quad(v(0, 0.53, 0.0), v(0.2, 0.03, 0.52), v(-0.2, 0.03, 0.52), v(0.12, 0.13, -0.4), v(-0.12, 0.13, -0.4))
        crawl(::bearPose, q, stepLen = 0.2f, moves = 4, dt = 0.5f, lift = 0.07f, effort = 0.9f)
        hidden += View.CIMA
    }

    fun gorila() = motion(View.FRENTE) {
        fun sq(cx: Float, hl: Float, hr: Float, fl: Float, fr: Float, lift: Float = 0f) = armsW(
            Pose(root = v(cx, 0.36f + lift * 0.5f, -0.06), pitch = 74f, neckFlex = -32f)
                .feet(v(fl, A + lift, 0.0), v(fr, A + lift, 0.0), poleL = v(0.7, 0.3, 1), endL = v(0.25, 0, 1).norm(), endR = v(-0.25, 0, 1).norm()),
            v(hl, 0.03, 0.36), pole = v(0.5, 0, -1), end = V3.FWD, r = v(hr, 0.03, 0.36))
        val seq = listOf(
            sq(0f, 0.14f, -0.14f, 0.24f, -0.24f),
            sq(0.17f, 0.56f, 0.28f, 0.24f, -0.24f),
            sq(0.3f, 0.56f, 0.28f, 0.45f, -0.03f, lift = 0.1f),
            sq(0.42f, 0.56f, 0.28f, 0.66f, 0.18f),
            sq(0.25f, 0.14f, -0.14f, 0.66f, 0.18f),
            sq(0.12f, 0.14f, -0.14f, 0.45f, -0.03f, lift = 0.1f),
        )
        for (side in 0..1) for ((i, k) in seq.withIndex()) {
            val pose = if (side == 0) k else k.mirrored()
            val air = i == 2 || i == 5
            key(pose, hold = if (i == 0 || i == 3) 0.12f else 0f, move = if (air) 0.18f else 0.25f, effort = if (air) 1f else 0.7f)
        }
    }

    // ================================================================== Passagem de guarda

    /** Boneco de grappling deitado (cabeça para +z); os joelhos acompanham as mãos de quem passa. */
    private fun dummy() = Prop { s ->
        val c = 0xFF4A3B30.toInt()
        val hipZ = 0.85f
        val out = mutableListOf(
            capsule(v(0, 0.12, hipZ + 0.05f), v(0, 0.12, hipZ + 0.6f), 0.16f, c, frontHint = V3.UP, rz = 0.11f),
            sphere(v(0, 0.11, hipZ + 0.78f), 0.1f, c),
            capsule(v(0.2, 0.08, hipZ + 0.5f), v(0.24, 0.06, hipZ + 0.2f), 0.05f, c),
            capsule(v(-0.2, 0.08, hipZ + 0.5f), v(-0.24, 0.06, hipZ + 0.2f), 0.05f, c),
        )
        for (side in Side.entries) {
            val hip = v(0.1f * side.sign, 0.12f, hipZ)
            val knee = s.hand(side) + v(0, -0.02, 0.04)
            val foot = v(knee.x * 0.9f, 0.08f, (knee.z - 0.28f).coerceAtLeast(0.45f))
            out += capsule(hip, knee, 0.07f, c)
            out += capsule(knee, foot, 0.055f, c)
        }
        out
    }

    fun toreando(dummy: Boolean) = motion(View.DESTAQUE) {
        val kx = 0.17f; val ky = 0.55f; val kz = 0.5f
        val n = Pose(root = v(0, 0.7, 0.0), pitch = 40f, neckFlex = -25f)
            .feet(v(0.2, A, 0.05), v(-0.2, A, -0.1), poleL = v(0.3, 0, 1))
            .let { armsW(it, v(kx, ky, kz), pole = v(0.6, -0.4, -1), r = v(-kx, ky, kz)) }
        // Empurra os joelhos para a direita e contorna pela esquerda, baixando o quadril.
        val pass = Pose(root = v(0.4, 0.56, 0.42), yaw = -50f, pitch = 50f, neckFlex = -25f)
            .feet(v(0.62, A, 0.66), v(0.24, A, 0.1), poleL = v(0.3, 0, 1), endL = v(-0.6, 0, 1).norm(), endR = v(-0.5, 0, 1).norm())
            .let { armsW(it, v(-0.04, 0.3, 0.6), pole = v(0.6, -0.4, -1), r = v(-0.3, 0.28, 0.6)) }
        if (dummy) prop(mat(len = 2.6f, z = 0.6f, w = 1.6f), dummy())
        val nr = reachable(n); val pr = reachable(pass)
        key(nr, hold = 0.3f, move = 0.5f, effort = 0.5f)
        key(pr, hold = 0.35f, move = 0.5f, effort = 1f)
        key(nr, hold = 0.3f, move = 0.5f, effort = 0.5f)
        key(pr.mirrored(), hold = 0.35f, move = 0.5f, effort = 1f)
    }

    // ================================================================== Rolamentos

    fun rolamentoFrente() = motion(View.LADO) {
        val hug = fk(D.dir(60, 10), 70f)
        val reachF = fk(D.dir(95, 15), 30f)
        prop(mat(len = 2.4f, z = 0f, w = 1.0f))
        rollPath(listOf(
            shape(30f, 10f, -10f, reachF, tuck(0.14f, -0.36f, -0.05f)),
            shape(95f, 35f, 45f, fk(D.dir(75, 10), 15f), tuck(0.14f, -0.42f, -0.1f)),
            shape(175f, 55f, 50f, hug, tuck(0.13f, -0.25f, 0.12f)),
            shape(260f, 50f, 45f, hug, tuck(0.13f, -0.25f, 0.12f)),
            shape(355f, 15f, -5f, reachF, tuck(0.14f, -0.34f, -0.02f)),
        ), listOf(0.4f, 0.7f, 0.9f, 0.9f, 0.5f), z0 = -0.6f, radius = 0.21f)
        hidden += View.CIMA
    }

    fun rolamentoTras() = motion(View.LADO) {
        val hug = fk(D.dir(60, 10), 70f)
        val reachF = fk(D.dir(95, 15), 30f)
        val post = fk(D.dir(150, 25), 125f)
        prop(mat(len = 2.4f, z = 0f, w = 1.0f))
        rollPath(listOf(
            shape(30f, 10f, -10f, reachF, tuck(0.14f, -0.36f, -0.05f)),
            shape(-10f, 40f, 35f, hug, tuck(0.14f, -0.3f, 0.1f)),
            shape(-90f, 50f, 45f, post, tuck(0.13f, -0.25f, 0.12f)),
            shape(-175f, 55f, 50f, post, tuck(0.13f, -0.25f, 0.12f)),
            shape(-280f, 30f, 20f, fk(D.dir(70, 10), 20f), tuck(0.14f, -0.42f, -0.1f)),
            shape(-330f, 10f, -10f, reachF, tuck(0.14f, -0.36f, -0.05f)),
        ), listOf(0.4f, 0.6f, 0.9f, 1f, 0.8f, 0.5f), z0 = 0.6f, radius = 0.2f, steps = 6, dt = 0.06f)
        hidden += View.CIMA
    }

    fun granby() = motion(View.DESTAQUE) {
        val post = fk(D.dir(60, 30), 40f)
        val kneel = tuck(0.14f, -0.42f, -0.12f)
        val ball = tuck(0.13f, -0.25f, 0.12f)
        val shapes = mutableListOf<Pose>()
        for (y0 in listOf(0f, 180f)) {
            shapes += shape(70f, 20f, -25f, post, kneel, yaw = y0)
            shapes += shape(140f, 45f, 50f, post, ball, yaw = y0, roll = 35f)
            shapes += shape(212f, 40f, 60f, post, ball, yaw = y0 + 90f)
            shapes += shape(140f, 45f, 50f, post, ball, yaw = y0 + 180f, roll = -35f)
        }
        shapes += shape(70f, 20f, -25f, post, kneel, yaw = 360f)
        prop(mat(len = 1.8f, z = 0f, w = 1.6f))
        rollPath(shapes, listOf(0.5f, 0.9f, 1f, 0.9f, 0.5f, 0.9f, 1f, 0.9f, 0.5f), z0 = 0f, radius = 0f, steps = 3, dt = 0.1f)
    }

    // ================================================================== Ukemi

    fun ukemiTras() = motion(View.LADO) {
        fun hw(x: Float, y: Float, z: Float, pole: V3 = v(0.5, -0.4, -1)) = Ik(v(x, y, z), Frame.WORLD, pole)
        fun Pose.hw2(x: Float, y: Float, z: Float, pole: V3 = v(0.5, -0.4, -1)) = copy(armL = hw(x, y, z, pole), armR = hw(-x, y, z, pole.mirrorX()))
        val stand = Pose(root = v(0, Body.HIP_Y - 0.02f, 0.2)).hw2(0.2f, 1.25f, 0.62f).feet(v(0.14, A, 0.22), v(-0.14, A, 0.22))
        val sq = Pose(root = v(0, 0.45, 0.02), pitch = 35f, flex = 15f, neckFlex = 25f).hw2(0.2f, 0.9f, 0.55f)
            .feet(v(0.16, A, 0.22), v(-0.16, A, 0.22), poleL = v(0.4, 0.3, 1))
        val sit = Pose(root = v(0, 0.17, -0.02), pitch = -10f, flex = 35f, neckFlex = 35f).hw2(0.2f, 0.55f, 0.38f)
            .feet(v(0.16, A + 0.04f, 0.3), v(-0.16, A + 0.04f, 0.3), poleL = v(0.3, 1, 0.5))
        // De costas arredondadas, queixo no peito, braços batem no chão a ~45° do corpo.
        val flat = Pose(root = v(0, 0.17, -0.2), pitch = -75f, flex = 35f, neckFlex = 42f).hw2(0.58f, 0.045f, -0.3f, v(0.3, 1, -0.2))
            .feet(v(0.16, 0.55, 0.15), v(-0.16, 0.55, 0.15), poleL = v(0.3, 1, 0.5))
        prop(mat(len = 2.0f, z = -0.2f, w = 1.4f))
        key(stand, hold = 0.35f, move = 0.5f, effort = 0.3f)
        key(sq, hold = 0f, move = 0.3f, effort = 0.6f)
        key(sit, hold = 0f, move = 0.25f, effort = 0.8f)
        key(flat, hold = 0.45f, move = 0.5f, effort = 1f)
        key(sit, hold = 0.1f, move = 0.45f, effort = 0.6f)
        key(sq, hold = 0f, move = 0.5f, effort = 0.6f)
        hidden += View.CIMA
    }

    fun ukemiLateral() = motion(View.FRENTE) {
        fun hw(x: Number, y: Number, z: Number, pole: V3) = Ik(v(x, y, z), Frame.WORLD, pole)
        val stand = Pose(root = v(0, Body.HIP_Y - 0.02f, 0)).feet(v(0.14, A, 0.0), v(-0.14, A, 0.0))
            .copy(armL = hw(0.2, 1.2, 0.45, v(0.5, -0.4, -1)), armR = hw(-0.2, 1.2, 0.45, v(-0.5, -0.4, -1)))
        // Agacha na perna esquerda, a direita varre cruzando à frente e o braço direito cruza o peito.
        val sq = Pose(root = v(0.1, 0.52, -0.08), pitch = 30f, flex = 15f, neckFlex = 25f, neckTwist = -20f)
            .copy(legL = ank(v(0.16, A, 0.0), v(0.5, 0.3, 1), FLAT), legR = ank(v(0.12, 0.2, 0.5), v(-0.3, 0.6, 1), v(0.4, 0, 1).norm()),
                armL = hw(0.28, 0.95, 0.4, v(0.5, -0.4, -1)), armR = hw(0.12, 1.0, 0.25, v(-0.6, -0.2, -0.4)))
        // Deitado sobre o lado direito, braço direito estendido batendo no chão a ~45°, perna esquerda dobrada com o pé no chão.
        val side = Pose(root = v(-0.1, 0.17, -0.02), pitch = -90f, roll = 50f, flex = 25f, neckFlex = 40f, neckTwist = 25f)
            .copy(legL = ank(v(0.12, A, 0.42), v(0.4, 1, 0.2), FLAT), legR = ank(v(-0.2, 0.1, 0.8), v(-0.6, 0.6, 0.2), v(0, 0.6, 1).norm()),
                armL = hw(0.05, 0.45, -0.35, v(0.5, 0.5, 0)), armR = hw(-0.6, 0.045, 0.0, v(0, 1, -0.3)))
        prop(mat(len = 1.6f, z = -0.2f, w = 2.0f))
        key(stand, hold = 0.35f, move = 0.5f, effort = 0.3f)
        key(sq, hold = 0f, move = 0.35f, effort = 0.7f)
        key(side, hold = 0.5f, move = 0.6f, effort = 1f)
        key(sq, hold = 0.05f, move = 0.5f, effort = 0.6f)
        key(stand, hold = 0.35f, move = 0.5f, effort = 0.3f)
        key(sq.mirrored(), hold = 0f, move = 0.35f, effort = 0.7f)
        key(side.mirrored(), hold = 0.5f, move = 0.6f, effort = 1f)
        key(sq.mirrored(), hold = 0.05f, move = 0.5f, effort = 0.6f)
    }

    // ================================================================== Pegada

    fun kimonoBarra() = motion(View.DESTAQUE) {
        val barY = 2.32f; val gy = 1.92f; val gx = 0.2f
        val legs = fk(D.dir(20, 0), 80f)
        val hang = Pose(root = v(0, gy - 0.63f - 0.47f, -0.02), neckFlex = -8f).both(leg = legs)
            .let { it.copy(armL = Ik(v(gx, gy, 0), Frame.WORLD, v(0.6, 0, -0.5), V3.UP), armR = Ik(v(-gx, gy, 0), Frame.WORLD, v(-0.6, 0, -0.5), V3.UP)) }
        val top = hang.copy(root = hang.root + v(0, 0.44, 0), neckFlex = -14f, shrugL = -0.4f, shrugR = -0.4f)
        val gi = 0xFFE8E4DA.toInt()
        prop(Gear.pullUpBar(y = barY, z = 0f, width = 1.2f),
            br.com.rumoaos5km.motion.static(
                Rod(v(gx, barY, 0), v(gx + 0.02f, gy + 0.03f, 0), 0.035f, gi),
                Rod(v(-gx, barY, 0), v(-gx - 0.02f, gy + 0.03f, 0), 0.035f, gi),
                Rod(v(gx + 0.02f, gy - 0.02f, 0), v(gx + 0.05f, gy - 0.35f, 0.02f), 0.03f, gi),
                Rod(v(-gx - 0.02f, gy - 0.02f, 0), v(-gx - 0.05f, gy - 0.35f, 0.02f), 0.03f, gi),
            ))
        rep(hang, top, toEnd = 1.1f, back = 1.6f, holdStart = 0.6f, holdEnd = 0.4f)
        hidden += View.CIMA
    }

    @Suppress("unused")
    private val unused = rad(0f) + (Palette.MAT * 0)
}
