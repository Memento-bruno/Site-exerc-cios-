package br.com.rumoaos5km.motion.library

import br.com.rumoaos5km.kmp.Math
import br.com.rumoaos5km.motion.Body
import br.com.rumoaos5km.motion.Cable
import br.com.rumoaos5km.motion.Ease
import br.com.rumoaos5km.motion.Frame
import br.com.rumoaos5km.motion.Gear
import br.com.rumoaos5km.motion.Ik
import br.com.rumoaos5km.motion.Limb
import br.com.rumoaos5km.motion.Motion
import br.com.rumoaos5km.motion.Pose
import br.com.rumoaos5km.motion.Prop
import br.com.rumoaos5km.motion.Rig
import br.com.rumoaos5km.motion.Rod
import br.com.rumoaos5km.motion.Rot
import br.com.rumoaos5km.motion.Shape
import br.com.rumoaos5km.motion.Side
import br.com.rumoaos5km.motion.V3
import br.com.rumoaos5km.motion.View
import br.com.rumoaos5km.motion.capsule
import br.com.rumoaos5km.motion.lerp
import br.com.rumoaos5km.motion.rad
import br.com.rumoaos5km.motion.sphere
import br.com.rumoaos5km.motion.static
import br.com.rumoaos5km.motion.v
import br.com.rumoaos5km.motion.library.BoxKravKit.Hit
import br.com.rumoaos5km.motion.library.BoxKravKit.St
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Moldes compartilhados pelos drills de luta em pé (Boxe e KravMaga).
 *
 * Convenções: base ortodoxa (pé esquerdo à frente), adversário imaginário em +z.
 * Braços SEMPRE em IK no referencial do tórax (alvos do mundo são convertidos com [toChest]),
 * pernas SEMPRE em IK no mundo — assim nenhum membro troca de modo entre as poses.
 */
internal object BoxKravKit {
    const val A = Body.ANKLE_Y
    const val PIf = PI.toFloat()
    /** Queixo do adversário imaginário (também a face do saco). */
    val AIM = v(0, 1.47, 0.64)
    /** Alcance útil da pegada a partir do ombro (um pouco antes de travar o cotovelo). */
    const val REACH = 0.585f
    /** Tempo parado no fim de cada golpe. */
    const val HIT_HOLD = 0.05f

    val ROOT = v(-0.02, 0.89, -0.03)
    const val YAW = -25f
    val LEAD = v(0.10, A, 0.16)
    val REAR = v(-0.15, A + 0.03f, -0.22)
    val LEAD_END = v(-0.3, 0, 1).norm()
    val REAR_END = v(-0.55, -0.45, 1).norm()
    val REAR_PIVOT = v(-0.1, -0.55, 1).norm()

    val GUARD_L = Ik(v(0.13, 0.05, 0.25), Frame.CHEST, v(0.3, -1, -0.2))
    val GUARD_R = Ik(v(-0.10, 0.08, 0.17), Frame.CHEST, v(-0.3, -1, -0.2))

    val GLOVE = 0xFF9E2A2B.toInt()
    val BAG = 0xFF6B3A2A.toInt()
    val BAG_DARK = 0xFF3B2418.toInt()

    fun ank(p: V3, pole: V3 = v(0.1, 0.2, 1), end: V3? = null) = Ik(p, Frame.WORLD, pole, end)

    /** Converte um ponto do mundo para o referencial do tórax da pose [p]. */
    fun toChest(p: Pose, world: V3): V3 {
        val sk = Rig.solve(p)
        return sk.chestRot.inverseApply(world - sk.neck)
    }

    fun dirToChest(p: Pose, dir: V3): V3 = Rig.solve(p).chestRot.inverseApply(dir).norm()

    /** Alvo da mão [s] em direção a [aim] (mundo), limitado ao alcance do braço. Devolve no tórax. */
    fun reachTo(p: Pose, s: Side, aim: V3, reach: Float = REACH): V3 {
        val sk = Rig.solve(p)
        val sh = sk.arm(s).root
        val d = aim - sh
        val t = if (d.len() <= reach) aim else sh + d.norm() * reach
        return sk.chestRot.inverseApply(t - sk.neck)
    }

    /** Braço(s) com a mão num ponto do mundo (convertido para o tórax). */
    fun armW(p: Pose, s: Side, world: V3, pole: V3, end: V3? = null): Pose {
        val sk = Rig.solve(p)
        val r = sk.chestRot
        val ik = Ik(r.inverseApply(world - sk.neck), Frame.CHEST, r.inverseApply(pole).norm(), end?.let { r.inverseApply(it).norm() })
        return p.withArm(s, ik)
    }

    fun armsW(p: Pose, l: V3, pole: V3 = v(0.5, 0, -1), end: V3? = null): Pose =
        armW(armW(p, Side.L, l, pole, end), Side.R, l.mirrorX(), pole.mirrorX(), end?.mirrorX())

    /** Posição dos pés e do quadril (uma "base"). */
    data class St(
        val root: V3 = ROOT,
        val yaw: Float = YAW,
        val lead: V3 = LEAD,
        val rear: V3 = REAR,
        val leadEnd: V3 = LEAD_END,
        val rearEnd: V3 = REAR_END,
    ) {
        fun moved(d: V3) = copy(root = root + d, lead = lead + d, rear = rear + d)

        /** Gira a base em torno do pé da frente (pivô). Negativo = para a direita. */
        fun pivot(deg: Float): St {
            val r = Rot.y(deg)
            fun rp(p: V3) = lead + r.apply(p - lead)
            return copy(root = rp(root), rear = rp(rear).let { v(it.x, rear.y, it.z) }, yaw = yaw + deg,
                leadEnd = r.apply(leadEnd), rearEnd = r.apply(rearEnd))
        }

        /** Ponto escrito para a base padrão, levado para esta base. */
        fun w(p: V3): V3 = root + Rot.y(yaw - YAW).apply(p - ROOT)
    }

    /** Pose em guarda sobre a base [st]. A cabeça acompanha o alvo (frente). */
    fun St.guard(
        dRoot: V3 = V3.ZERO, dYaw: Float = 0f, twist: Float = 0f, pitch: Float = 3f, side: Float = 0f, flex: Float = 0f,
        armL: Limb = GUARD_L, armR: Limb = GUARD_R, leadEnd: V3 = this.leadEnd, rearEnd: V3 = this.rearEnd,
        lead: V3 = this.lead, rear: V3 = this.rear, neckFlex: Float = 6f, look: Float = 0f,
        shrugL: Float = 0f, shrugR: Float = 0f,
    ): Pose {
        val y = yaw + dYaw
        return Pose(
            root = root + dRoot, yaw = y, pitch = pitch, side = side, flex = flex, twist = twist,
            neckFlex = neckFlex, neckTwist = -(y + twist - (yaw - YAW)) * 0.8f + look, neckSide = -side * 0.5f,
            shrugL = shrugL, shrugR = shrugR,
            armL = armL, armR = armR,
            legL = ank(lead, v(0.1, 0.2, 1), leadEnd),
            legR = ank(rear, v(-0.25, 0.2, 1), rearEnd),
        )
    }

    enum class Hit { JAB, CROSS, LHOOK, RHOOK, LUP, RUP }

    /** Golpe [h] a partir da base [st]; [aim] (mundo) troca o alvo (ex.: saco). */
    fun St.hit(h: Hit, aim: V3? = null, palm: Boolean = false): Pose {
        val a = aim ?: w(AIM)
        val palmEnd = if (palm) v(0, 1, 0.25).norm() else null
        return when (h) {
            Hit.JAB -> {
                val p = guard(dRoot = w(v(0.0, -0.005, 0.03)) - w(V3.ZERO), dYaw = -6f, twist = -4f, shrugL = 0.5f)
                p.withArm(Side.L, Ik(reachTo(p, Side.L, a), Frame.CHEST, v(0.5, -1, -0.3), palmEnd))
            }
            Hit.CROSS -> {
                val p = guard(dRoot = w(v(0.02, -0.01, 0.06)) - w(V3.ZERO), dYaw = 28f, twist = 8f, shrugR = 0.5f, rearEnd = Rot.y(yaw - YAW).apply(REAR_PIVOT))
                p.withArm(Side.R, Ik(reachTo(p, Side.R, a), Frame.CHEST, v(-0.5, -1, -0.3), palmEnd))
            }
            Hit.LHOOK -> {
                val p = guard(dRoot = w(v(0.03, -0.01, 0.03)) - w(V3.ZERO), dYaw = -26f, twist = -12f,
                    leadEnd = Rot.y(yaw - YAW - 30f).apply(LEAD_END))
                val t = aim?.let { it + Rot.y(yaw - YAW).apply(v(0.04, -0.04, -0.02)) } ?: w(v(-0.02, 1.41, 0.48))
                p.withArm(Side.L, Ik(reachTo(p, Side.L, t), Frame.CHEST, v(1, 0.5, -0.2)))
            }
            Hit.RHOOK -> {
                val p = guard(dRoot = w(v(0.0, -0.01, 0.04)) - w(V3.ZERO), dYaw = 30f, twist = 12f, rearEnd = Rot.y(yaw - YAW).apply(REAR_PIVOT))
                val t = aim?.let { it + Rot.y(yaw - YAW).apply(v(-0.04, -0.04, -0.02)) } ?: w(v(0.02, 1.41, 0.48))
                p.withArm(Side.R, Ik(reachTo(p, Side.R, t), Frame.CHEST, v(-1, 0.5, -0.2)))
            }
            Hit.LUP -> {
                val p = guard(dRoot = w(v(0.02, 0.0, 0.03)) - w(V3.ZERO), dYaw = -18f, twist = -8f)
                val t = aim?.let { it + Rot.y(yaw - YAW).apply(v(0.02, -0.2, -0.12)) } ?: w(v(0.06, 1.38, 0.47))
                p.withArm(Side.L, Ik(reachTo(p, Side.L, t), Frame.CHEST, v(0.2, -1, 0.1)))
            }
            Hit.RUP -> {
                val p = guard(dRoot = w(v(0.02, 0.0, 0.04)) - w(V3.ZERO), dYaw = 24f, twist = 8f, rearEnd = Rot.y(yaw - YAW).apply(REAR_PIVOT))
                val t = aim?.let { it + Rot.y(yaw - YAW).apply(v(-0.02, -0.2, -0.12)) } ?: w(v(-0.03, 1.38, 0.47))
                p.withArm(Side.R, Ik(reachTo(p, Side.R, t), Frame.CHEST, v(-0.2, -1, 0.1)))
            }
        }
    }

    /** Preparo curto do upper (abaixa e carrega o lado). */
    fun St.prep(h: Hit): Pose? = when (h) {
        Hit.LUP -> guard(dRoot = v(0.0, -0.07, 0.0), dYaw = 6f, side = -6f, armL = Ik(v(0.15, -0.24, 0.22), Frame.CHEST, v(0.2, -1, -0.2)))
        Hit.RUP -> guard(dRoot = v(0.0, -0.07, 0.0), dYaw = -8f, side = 6f, armR = Ik(v(-0.13, -0.24, 0.2), Frame.CHEST, v(-0.2, -1, -0.2)))
        else -> null
    }

    /** Sequência de golpes: guarda → golpes encadeados → volta à guarda. */
    fun MotionBuilder.combo(st: St, seq: List<Hit>, aim: V3? = null, rest: Float = 0.5f, out: Float = 0.13f, back: Float = 0.24f, palm: Boolean = false, start: Pose? = null) {
        if (start == null) key(st.guard(), hold = rest, move = out, effort = 0.2f)
        seq.forEachIndexed { i, h ->
            st.prep(h)?.let { key(it, hold = 0f, move = 0.12f, effort = 0.5f) }
            key(st.hit(h, aim, palm), hold = HIT_HOLD, move = if (i == seq.lastIndex) back else out + 0.03f, effort = 1f)
        }
    }

    // ------------------------------------------------------------ Defesas

    fun St.slip(right: Boolean): Pose = if (right)
        guard(dRoot = v(-0.06, -0.06, 0.02), dYaw = -10f, side = 14f, flex = 6f)
    else guard(dRoot = v(0.05, -0.06, 0.03), dYaw = 12f, side = -14f, flex = 6f)

    fun St.pullBack(): Pose = guard(dRoot = v(0.01, -0.02, -0.09), pitch = -9f, neckFlex = 14f)

    /** Fundo do "U" do bob and weave. [toRight] = indo para a direita do atleta. */
    fun St.weaveLow(toRight: Boolean): Pose = guard(
        dRoot = v(if (toRight) -0.03 else 0.01, -0.25, 0.05), pitch = 18f, flex = 8f, neckFlex = -8f,
        dYaw = if (toRight) -6f else 6f,
    )

    fun St.weaveSide(toRight: Boolean): Pose = guard(
        dRoot = v(if (toRight) -0.08 else 0.06, -0.05, 0.02), side = if (toRight) 12f else -12f, pitch = 6f,
        dYaw = if (toRight) -10f else 10f,
    )

    fun St.blockHigh(left: Boolean): Pose = if (left)
        guard(dYaw = -6f, armL = Ik(v(0.15, 0.17, 0.07), Frame.CHEST, v(0.3, -1, 0.5)), flex = 4f)
    else guard(dYaw = 6f, armR = Ik(v(-0.15, 0.17, 0.07), Frame.CHEST, v(-0.3, -1, 0.5)), flex = 4f)

    fun St.parry(): Pose = guard(dYaw = 4f, armR = Ik(v(0.02, 0.05, 0.31), Frame.CHEST, v(-0.6, -1, -0.2)))

    // ------------------------------------------------------------ Chão (sprawl, burpee)

    val PLANK_TOE = v(0, -0.75, 0.66).norm()
    const val FY = 0.14f

    fun crouch(): Pose = armsW(Pose(root = v(0, 0.4, -0.1), pitch = 72f, neckFlex = -30f).copy(
        legL = ank(v(0.2, A, 0.0), v(0.6, 0.7, 1), v(0.2, 0, 1).norm()),
        legR = ank(v(-0.2, A, 0.0), v(-0.6, 0.7, 1), v(-0.2, 0, 1).norm()),
    ), v(0.2, 0.03, 0.44), end = V3.FWD)

    fun kickBack(): Pose = armsW(Pose(root = v(0, 0.42, -0.14), pitch = 76f, neckFlex = -20f).copy(
        legL = ank(v(0.18, 0.3, -0.7), v(0.2, 0, 1), PLANK_TOE),
        legR = ank(v(-0.18, 0.3, -0.7), v(-0.2, 0, 1), PLANK_TOE),
    ), v(0.2, 0.03, 0.44), end = V3.FWD)

    fun sprawlPose(): Pose = armsW(Pose(root = v(0, 0.28, -0.2), pitch = 72f, flex = -20f, neckFlex = -24f).copy(
        legL = ank(v(0.28, FY, -1.0), v(0.2, 1, 0.1), PLANK_TOE),
        legR = ank(v(-0.28, FY, -1.0), v(-0.2, 1, 0.1), PLANK_TOE),
    ), v(0.2, 0.03, 0.44), end = V3.FWD)

    fun plank(alpha: Float = 17f): Pose {
        val za = -0.86f
        val root = v(0, FY, za) + v(0, sin(rad(alpha)), cos(rad(alpha))) * 0.86f
        return armsW(Pose(root = root, pitch = 90f - alpha, neckFlex = -12f).copy(
            legL = ank(v(0.1, FY, za), v(0.1, -1, 0.3), PLANK_TOE),
            legR = ank(v(-0.1, FY, za), v(-0.1, -1, 0.3), PLANK_TOE),
        ), v(0.2, 0.03, 0.44), end = V3.FWD)
    }

    /** Pé de frente para o adversário, em pé e relaxado, pronto para o chão (transição guarda ↔ chão). */
    fun squatFromGuard(): Pose = armsW(Pose(root = v(0, 0.7, -0.1), pitch = 40f, neckFlex = -25f).copy(
        legL = ank(v(0.2, A, 0.0), v(0.6, 0, 1), v(0.2, 0, 1).norm()),
        legR = ank(v(-0.2, A, 0.0), v(-0.6, 0, 1), v(-0.2, 0, 1).norm()),
    ), v(0.22, 0.55, 0.45))

    fun MotionBuilder.sprawlDown() {
        key(squatFromGuard(), hold = 0f, move = 0.16f, effort = 0.6f)
        key(crouch(), hold = 0f, move = 0.14f, effort = 0.8f)
        key(kickBack(), hold = 0f, move = 0.14f, effort = 0.9f)
        key(sprawlPose(), hold = 0.2f, move = 0.16f, effort = 1f)
        key(kickBack(), hold = 0f, move = 0.14f, effort = 1f)
        key(crouch(), hold = 0f, move = 0.25f, effort = 1f)
        key(squatFromGuard(), hold = 0f, move = 0.2f, effort = 0.8f)
    }

    fun MotionBuilder.burpeeDown() {
        key(squatFromGuard(), hold = 0f, move = 0.18f, effort = 0.6f)
        key(crouch(), hold = 0f, move = 0.14f, effort = 0.8f)
        key(kickBack(), hold = 0f, move = 0.14f, effort = 0.9f)
        key(plank(), hold = 0.05f, move = 0.4f, effort = 0.9f)
        key(plank(5f), hold = 0.05f, move = 0.35f, effort = 1f)
        key(plank(), hold = 0f, move = 0.14f, effort = 1f)
        key(kickBack(), hold = 0f, move = 0.14f, effort = 0.9f)
        key(crouch(), hold = 0f, move = 0.25f, effort = 0.9f)
        key(squatFromGuard(), hold = 0f, move = 0.2f, effort = 0.8f)
    }

    // ------------------------------------------------------------ Aparelhos

    fun gloves() = Prop { s -> listOf(sphere(s.hand(Side.L), 0.062f, GLOVE), sphere(s.hand(Side.R), 0.062f, GLOVE)) }

    /** Saco de pancada pendurado (eixo vertical em x,z). */
    fun bag(x: Float = 0f, z: Float = AIM.z + 0.18f, bottom: Float = 0.6f, top: Float = 1.7f, r: Float = 0.18f) = static(buildList<Shape> {
        val n = 10
        val seg = (top - bottom) / n
        for (i in 0 until n) {
            val y0 = bottom + seg * i
            add(capsule(v(x, y0, z), v(x, y0 + seg, z), r, BAG, extra = seg * 0.6f))
        }
        add(capsule(v(x, top - 0.03f, z), v(x, top + 0.02f, z), r * 0.85f, BAG_DARK, extra = 0f))
        add(Cable(v(x, top + 0.02f, z), v(x, 2.6f, z), 2f))
        add(Rod(v(x - 0.3f, 2.6f, z), v(x + 0.3f, 2.6f, z), 0.02f, br.com.rumoaos5km.motion.Palette.FRAME))
    })

    // ------------------------------------------------------------ Corda de pular (copiado de CardioFuncional)

    private val ROPE_C = v(0.25, -0.62, 0.16)
    private const val ROPE_R = 0.035f
    val TOE = v(0, -0.65, 1).norm()

    fun jumpRope() = Prop { s ->
        val hl = s.hand(Side.L); val hr = s.hand(Side.R)
        val rel = s.chestRot.inverseApply(hl - s.neck) - ROPE_C
        val th = atan2(-rel.z, -rel.y)
        val dir = v(0, -cos(th), -sin(th))
        val out = mutableListOf<Shape>()
        val n = 24
        var prev = hl
        for (i in 1..n) {
            val u = i.toFloat() / n
            val ax = lerp(hl, hr, u)
            val bow = maxOf(0f, sin(PIf * u))
            val p0 = ax + dir * (1.02f * Math.pow(bow.toDouble(), 0.55).toFloat()) + v(ax.x * 0.35f * bow, 0, 0)
            val p = v(p0.x, maxOf(p0.y, 0.01f), p0.z)
            out += Cable(prev, p, 1.6f, 0xFFD9DEE2.toInt())
            prev = p
        }
        for (h in listOf(hl, hr)) out += Rod(h + v(0, -0.06, 0), h + v(0, 0.06, 0), 0.016f, 0xFF7A2A26.toInt())
        out
    }

    fun ropeHands(th: Float): Ik {
        val d = v(0, -cos(rad(th)), -sin(rad(th))) * ROPE_R
        return Ik(ROPE_C + d, Frame.CHEST, v(0.5, -0.2, -1), null, V3.UP)
    }

    fun MotionBuilder.ropeCycle(period: Float, revs: Int, footY: (Float, Side) -> Float, steps: Int = 8 * revs, lift: (Float, Side) -> Float = { _, _ -> 0f }) {
        for (i in 0 until steps) {
            val t = i.toFloat() / steps
            val th = 360f * revs * t
            val yl = footY(t, Side.L); val yr = footY(t, Side.R)
            val rootY = Body.HIP_Y - 0.03f + minOf(yl, yr)
            val pose = Pose(root = v(0, rootY, -0.01), pitch = 3f, neckFlex = -4f).copy(
                legL = ank(v(0.1, A + 0.05f + yl, 0.03f - lift(t, Side.L)), v(0.1, 0, 1), TOE),
                legR = ank(v(-0.1, A + 0.05f + yr, 0.03f - lift(t, Side.R)), v(-0.1, 0, 1), TOE),
                armL = ropeHands(th), armR = br.com.rumoaos5km.motion.mirror(ropeHands(th)),
            )
            key(pose, hold = 0f, move = period / steps, effort = 0.8f, ease = Ease.LINEAR)
        }
    }

    fun smooth(t: Float): Float { val u = t.coerceIn(0f, 1f); return u * u * (3 - 2 * u) }
    fun s01(x: Float) = sqrt(maxOf(0f, x))
}

/** Animações dos drills do grupo Boxe (exercícios em composeResources/files/exercicios/drills-boxe.json). Lista de ids: android/tools/motion-preview/grupos/Boxe.txt */
object Boxe : MotionGroup {
    override val name = "Boxe"
    override val motions: Map<String, () -> Motion> = mapOf(
        "boxe-guarda-e-base" to ::guardaEBase,
        "boxe-jab" to { punches(listOf(Hit.JAB), rest = 0.45f) },
        "boxe-direto" to { punches(listOf(Hit.CROSS), rest = 0.5f) },
        "boxe-cruzado" to ::cruzado,
        "boxe-uppercut" to ::uppercut,
        "boxe-combinacao-1-2" to { punches(listOf(Hit.JAB, Hit.CROSS)) },
        "boxe-combinacao-1-2-3" to { punches(listOf(Hit.JAB, Hit.CROSS, Hit.LHOOK)) },
        "boxe-combinacao-1-1-2" to ::umUmDois,
        "boxe-combinacao-1-2-3-2" to { punches(listOf(Hit.JAB, Hit.CROSS, Hit.LHOOK, Hit.CROSS)) },
        "boxe-shadowboxing-rounds" to ::shadowRounds,
        "boxe-esquiva-slip" to ::slip,
        "boxe-esquiva-pendulo" to ::pendulo,
        "boxe-bob-and-weave" to ::bobAndWeave,
        "boxe-pes-frente-tras" to ::pesFrenteTras,
        "boxe-pes-pivo" to ::pesPivo,
        "boxe-pes-lateral" to ::pesLateral,
        "boxe-bloqueio-e-parry" to ::bloqueioParry,
        "boxe-sprawl-e-golpes" to ::sprawlGolpes,
        "boxe-burpee-com-combinacao" to ::burpeeCombo,
        "boxe-saco-potencia" to ::sacoPotencia,
        "boxe-saco-volume" to ::sacoVolume,
        "boxe-saco-combinacoes" to ::sacoCombinacoes,
        "boxe-corda-de-pular" to ::cordaBoxeador,
        "boxe-shadow-com-halteres" to ::shadowHalteres,
    )

    private val St0 = St()

    private fun punches(seq: List<BoxKravKit.Hit>, rest: Float = 0.6f) = motion(View.DESTAQUE) {
        with(BoxKravKit) { combo(St0, seq, rest = rest) }
        hidden += View.CIMA
    }

    fun guardaEBase() = motion(View.DESTAQUE) {
        with(BoxKravKit) {
            // Quiques curtos na ponta dos pés, mantendo a base e as mãos no queixo.
            val st = St0
            val up = st.copy(lead = st.lead + v(0, 0.025, 0), rear = st.rear + v(0, 0.025, 0), leadEnd = v(-0.3, -0.35, 1).norm())
            repeat(2) {
                key(st.guard(), hold = 0.05f, move = 0.22f, effort = 0.5f)
                key(up.guard(dRoot = v(0, 0.03, 0)), hold = 0.02f, move = 0.22f, effort = 0.7f)
            }
            key(st.guard(dRoot = v(0, -0.02, 0)), hold = 0.6f, move = 0.3f, effort = 0.4f)
        }
        hidden += View.CIMA
    }

    fun cruzado() = motion(View.LADO) {
        with(BoxKravKit) {
            combo(St0, listOf(Hit.LHOOK), rest = 0.5f, back = 0.3f)
            combo(St0, listOf(Hit.RHOOK), rest = 0.5f, back = 0.3f)
        }
        hidden += View.CIMA
    }

    fun uppercut() = motion(View.LADO) {
        with(BoxKravKit) {
            combo(St0, listOf(Hit.RUP), rest = 0.5f, back = 0.3f)
            combo(St0, listOf(Hit.LUP), rest = 0.5f, back = 0.3f)
        }
        hidden += View.CIMA
    }

    fun umUmDois() = motion(View.LADO) {
        with(BoxKravKit) {
            val st = St0
            val fwd = st.moved(v(0, 0, 0.12)).copy(rear = st.rear + v(0, 0, 0.04))
            key(st.guard(), hold = 0.5f, move = 0.13f, effort = 0.2f)
            key(st.hit(Hit.JAB), hold = 0.03f, move = 0.12f, effort = 0.8f)
            key(st.guard(armL = Ik(v(0.13, 0.05, 0.36), Frame.CHEST, v(0.4, -1, -0.2))), hold = 0f, move = 0.14f, effort = 0.5f)
            key(fwd.hit(Hit.JAB), hold = 0.04f, move = 0.15f, effort = 1f)
            key(fwd.hit(Hit.CROSS), hold = 0.05f, move = 0.3f, effort = 1f)
            key(fwd.guard(), hold = 0.15f, move = 0.35f, effort = 0.3f)
        }
        hidden += View.CIMA
    }

    fun shadowRounds() = motion(View.LADO) {
        with(BoxKravKit) {
            val st = St0
            val fwd = st.moved(v(0, 0, 0.15))
            val side = st.moved(v(0.15, 0, 0.1))
            key(st.guard(), hold = 0.3f, move = 0.13f, effort = 0.3f)
            key(st.hit(Hit.JAB), hold = 0.04f, move = 0.2f, effort = 1f)
            key(fwd.guard(rear = st.rear + v(0, 0, 0.05)), hold = 0f, move = 0.15f, effort = 0.5f)
            key(fwd.hit(Hit.JAB), hold = 0.04f, move = 0.15f, effort = 1f)
            key(fwd.hit(Hit.CROSS), hold = 0.04f, move = 0.2f, effort = 1f)
            key(fwd.slip(true), hold = 0.05f, move = 0.2f, effort = 0.7f)
            key(fwd.hit(Hit.LHOOK), hold = 0.05f, move = 0.25f, effort = 1f)
            key(fwd.weaveLow(false), hold = 0f, move = 0.25f, effort = 0.7f)
            key(fwd.weaveSide(false), hold = 0.05f, move = 0.25f, effort = 0.6f)
            key(side.guard(), hold = 0.1f, move = 0.15f, effort = 0.4f)
            key(side.hit(Hit.CROSS), hold = 0.04f, move = 0.15f, effort = 1f)
            key(side.hit(Hit.LHOOK), hold = 0.05f, move = 0.3f, effort = 1f)
            key(side.guard(), hold = 0.1f, move = 0.35f, effort = 0.3f)
        }
        hidden += View.CIMA
    }

    fun slip() = motion(View.FRENTE) {
        with(BoxKravKit) {
            val st = St0
            key(st.guard(), hold = 0.35f, move = 0.2f, effort = 0.2f)
            key(st.slip(true), hold = 0.15f, move = 0.2f, effort = 1f)
            key(st.guard(), hold = 0.3f, move = 0.2f, effort = 0.2f)
            key(st.slip(false), hold = 0.15f, move = 0.2f, effort = 1f)
        }
        hidden += View.CIMA
    }

    fun pendulo() = motion(View.LADO) {
        with(BoxKravKit) {
            val st = St0
            key(st.guard(), hold = 0.4f, move = 0.22f, effort = 0.2f)
            key(st.pullBack(), hold = 0.15f, move = 0.2f, effort = 0.8f)
            key(st.hit(Hit.CROSS), hold = 0.06f, move = 0.3f, effort = 1f)
        }
        hidden += View.CIMA
    }

    fun bobAndWeave() = motion(View.FRENTE) {
        with(BoxKravKit) {
            val st = St0
            key(st.weaveSide(false), hold = 0.2f, move = 0.3f, effort = 0.4f)
            key(st.weaveLow(true), hold = 0f, move = 0.3f, effort = 1f)
            key(st.weaveSide(true), hold = 0.2f, move = 0.3f, effort = 0.4f)
            key(st.weaveLow(false), hold = 0f, move = 0.3f, effort = 1f)
        }
        hidden += View.CIMA
    }

    fun pesFrenteTras() = motion(View.LADO) {
        with(BoxKravKit) {
            val st = St0
            val d = v(0, 0, 0.25)
            val leadIn = st.copy(lead = st.lead + d, root = st.root + d * 0.5f)
            val inn = st.moved(d)
            val rearOut = inn.copy(rear = st.rear, root = st.root + d * 0.5f)
            key(st.guard(), hold = 0.3f, move = 0.14f, effort = 0.3f)
            key(leadIn.guard(leadEnd = v(-0.3, -0.3, 1).norm()).copy(legL = ank(st.lead + d * 0.5f + v(0, 0.04, 0), v(0.1, 0.2, 1), LEAD_END)), hold = 0f, move = 0.1f, effort = 0.8f)
            key(leadIn.guard(), hold = 0f, move = 0.14f, effort = 0.8f)
            key(inn.guard(), hold = 0.05f, move = 0.13f, effort = 0.6f)
            key(inn.hit(Hit.JAB), hold = 0.04f, move = 0.18f, effort = 1f)
            key(inn.guard(), hold = 0.05f, move = 0.14f, effort = 0.6f)
            key(rearOut.guard(), hold = 0f, move = 0.14f, effort = 0.8f)
            key(st.guard(), hold = 0.2f, move = 0.2f, effort = 0.4f)
        }
        hidden += View.CIMA
    }

    fun pesPivo() = motion(View.CIMA) {
        with(BoxKravKit) {
            val st = St0
            val half = st.pivot(-45f)
            val full = st.pivot(-90f)
            key(st.guard(), hold = 0.4f, move = 0.25f, effort = 0.3f)
            key(half.guard(rear = half.rear + v(0, 0.04, 0)), hold = 0f, move = 0.25f, effort = 0.9f)
            key(full.guard(), hold = 0.1f, move = 0.14f, effort = 0.6f)
            key(full.hit(Hit.JAB), hold = 0.05f, move = 0.22f, effort = 1f)
            key(full.guard(), hold = 0.3f, move = 0.3f, effort = 0.3f)
            key(half.guard(rear = half.rear + v(0, 0.04, 0)), hold = 0f, move = 0.3f, effort = 0.5f)
        }
    }

    fun pesLateral() = motion(View.FRENTE) {
        with(BoxKravKit) {
            val st = St0
            val d = v(0.22, 0, 0)
            val l1 = st.copy(lead = st.lead + d, root = st.root + d * 0.5f)
            val l2 = st.moved(d)
            val r1 = st.moved(-d).copy(lead = st.lead, root = st.root - d * 0.5f)
            val r2 = st.moved(-d)
            key(st.guard(), hold = 0.2f, move = 0.15f, effort = 0.3f)
            key(l1.guard(), hold = 0f, move = 0.15f, effort = 0.8f)
            key(l2.guard(), hold = 0.05f, move = 0.13f, effort = 0.6f)
            key(l2.hit(Hit.JAB), hold = 0.04f, move = 0.18f, effort = 1f)
            key(l2.guard(), hold = 0.05f, move = 0.15f, effort = 0.5f)
            key(st.copy(rear = st.rear, lead = l2.lead, root = st.root + d * 0.5f).guard(), hold = 0f, move = 0.15f, effort = 0.8f)
            key(st.guard(), hold = 0.05f, move = 0.15f, effort = 0.5f)
            key(r1.guard(), hold = 0f, move = 0.15f, effort = 0.8f)
            key(r2.guard(), hold = 0.05f, move = 0.13f, effort = 0.6f)
            key(r2.hit(Hit.JAB), hold = 0.04f, move = 0.18f, effort = 1f)
            key(r2.guard(), hold = 0.05f, move = 0.15f, effort = 0.5f)
            key(r1.guard(), hold = 0f, move = 0.15f, effort = 0.8f)
        }
        hidden += View.CIMA
    }

    fun bloqueioParry() = motion(View.FRENTE) {
        with(BoxKravKit) {
            val st = St0
            key(st.guard(), hold = 0.3f, move = 0.15f, effort = 0.2f)
            key(st.blockHigh(true), hold = 0.25f, move = 0.18f, effort = 1f)
            key(st.guard(), hold = 0.15f, move = 0.15f, effort = 0.2f)
            key(st.blockHigh(false), hold = 0.25f, move = 0.18f, effort = 1f)
            key(st.guard(), hold = 0.15f, move = 0.12f, effort = 0.2f)
            key(st.parry(), hold = 0.08f, move = 0.12f, effort = 1f)
            key(st.hit(Hit.JAB), hold = 0.05f, move = 0.25f, effort = 1f)
        }
        hidden += View.CIMA
    }

    fun sprawlGolpes() = motion(View.LADO) {
        with(BoxKravKit) {
            val st = St0
            key(st.guard(), hold = 0.3f, move = 0.18f, effort = 0.3f)
            sprawlDown()
            combo(st, listOf(Hit.JAB, Hit.CROSS), back = 0.3f, rest = 0.05f)
        }
        hidden += View.CIMA
    }

    fun burpeeCombo() = motion(View.LADO) {
        with(BoxKravKit) {
            val st = St0
            key(st.guard(), hold = 0.3f, move = 0.18f, effort = 0.3f)
            burpeeDown()
            combo(st, listOf(Hit.JAB, Hit.CROSS, Hit.LHOOK, Hit.CROSS), back = 0.3f, rest = 0.05f)
        }
        hidden += View.CIMA
    }

    private fun MotionBuilder.bagSetup() {
        prop(BoxKravKit.bag(), BoxKravKit.gloves())
        hidden += View.CIMA
        hidden += View.FRENTE
    }

    fun sacoPotencia() = motion(View.DESTAQUE) {
        bagSetup()
        with(BoxKravKit) {
            val a = AIM
            combo(St0, listOf(Hit.CROSS), aim = a, rest = 0.6f, out = 0.12f, back = 0.35f)
            combo(St0, listOf(Hit.LHOOK), aim = a, rest = 0.5f, out = 0.12f, back = 0.35f)
        }
    }

    fun sacoVolume() = motion(View.DESTAQUE) {
        bagSetup()
        with(BoxKravKit) {
            combo(St0, listOf(Hit.JAB, Hit.CROSS, Hit.JAB, Hit.CROSS, Hit.JAB, Hit.CROSS), aim = AIM, rest = 0.15f, out = 0.11f, back = 0.2f)
        }
    }

    fun sacoCombinacoes() = motion(View.DESTAQUE) {
        bagSetup()
        with(BoxKravKit) {
            val st = St0
            combo(st, listOf(Hit.JAB, Hit.CROSS, Hit.LHOOK, Hit.CROSS), aim = AIM, rest = 0.4f, back = 0.2f)
            key(st.slip(true), hold = 0.1f, move = 0.2f, effort = 0.6f)
            key(st.guard(), hold = 0.1f, move = 0.15f, effort = 0.3f)
            st.prep(Hit.RUP)?.let { key(it, hold = 0f, move = 0.12f, effort = 0.5f) }
            key(st.hit(Hit.RUP, AIM), hold = 0.05f, move = 0.18f, effort = 1f)
            key(st.hit(Hit.LHOOK, AIM), hold = 0.05f, move = 0.3f, effort = 1f)
        }
    }

    fun cordaBoxeador() = motion(View.LADO) {
        with(BoxKravKit) {
            prop(jumpRope())
            // Passo de boxeador: a cada volta da corda troca o pé de apoio (saltos baixos).
            ropeCycle(0.84f, 2, { t, side ->
                val support = if (t < 0.5f) Side.L else Side.R
                val local = (t * 2) % 1f
                val hop = 0.035f * s01(cos(2 * PIf * local))
                if (side == support) hop else 0.08f + 0.03f * sin(PIf * local)
            }, lift = { t, side ->
                val support = if (t < 0.5f) Side.L else Side.R
                if (side == support) 0f else 0.05f
            })
        }
        hidden += View.CIMA
    }

    fun shadowHalteres() = motion(View.LADO) {
        prop(Gear.dumbbells(size = 0.7f))
        with(BoxKravKit) {
            combo(St0, listOf(Hit.JAB, Hit.CROSS, Hit.JAB, Hit.CROSS), rest = 0.45f, out = 0.2f, back = 0.35f)
        }
        hidden += View.CIMA
    }
}
