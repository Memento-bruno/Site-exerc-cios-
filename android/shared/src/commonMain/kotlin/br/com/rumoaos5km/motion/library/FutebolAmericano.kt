package br.com.rumoaos5km.motion.library

import br.com.rumoaos5km.motion.Body
import br.com.rumoaos5km.motion.Cable
import br.com.rumoaos5km.motion.Ease
import br.com.rumoaos5km.motion.Ellipsoid
import br.com.rumoaos5km.motion.Frame
import br.com.rumoaos5km.motion.Gear
import br.com.rumoaos5km.motion.Ik
import br.com.rumoaos5km.motion.Motion
import br.com.rumoaos5km.motion.Palette
import br.com.rumoaos5km.motion.Pose
import br.com.rumoaos5km.motion.Prop
import br.com.rumoaos5km.motion.Rig
import br.com.rumoaos5km.motion.Rod
import br.com.rumoaos5km.motion.Rot
import br.com.rumoaos5km.motion.Shape
import br.com.rumoaos5km.motion.Side
import br.com.rumoaos5km.motion.Skeleton
import br.com.rumoaos5km.motion.V3
import br.com.rumoaos5km.motion.View
import br.com.rumoaos5km.motion.box
import br.com.rumoaos5km.motion.capsule
import br.com.rumoaos5km.motion.lerp
import br.com.rumoaos5km.motion.rad
import br.com.rumoaos5km.motion.sphere
import br.com.rumoaos5km.motion.static
import br.com.rumoaos5km.motion.v
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Animações dos drills do grupo FutebolAmericano (exercícios em composeResources/files/exercicios/drills-futebol-americano.json).
 * Lista de ids: android/tools/motion-preview/grupos/FutebolAmericano.txt
 *
 * Moldes: (1) "trilha de passos" (Path) — corrida, backpedal, shuffle, cortes, giros, com os pés
 * plantados no chão e o corpo seguindo; (2) postura de 3 pontos + largada; (3) passe do QB;
 * (4) mãos (punch, rip, swim, tackle); (5) pegadas na parede; (6) chute/punt; (7) quadrupedia.
 * Todos os braços usam IK no referencial do peito (mãos no chão são convertidas do mundo).
 */
object FutebolAmericano : MotionGroup {
    override val name = "FutebolAmericano"
    override val motions: Map<String, () -> Motion> = mapOf(
        "fa-qb-drop-back-3-passos" to { qbDrop(3, ball = false) },
        "fa-qb-drop-back-5-passos" to { qbDrop(5, ball = true) },
        "fa-qb-drop-back-7-passos" to { qbDrop(7, ball = false) },
        "fa-qb-pocket-step-up-slide" to ::qbPocket,
        "fa-qb-passe-de-joelho" to ::qbKneel,
        "fa-qb-rollout" to ::qbRollout,
        "fa-rb-cortes-em-cones" to ::rbCones,
        "fa-rb-escada-de-agilidade" to ::rbLadder,
        "fa-rb-ball-security" to ::rbBallSecurity,
        "fa-rb-jump-cut" to ::rbJumpCut,
        "fa-rb-spin-move" to ::rbSpin,
        "fa-wr-saida-3-pontos" to { stanceStart(Stance.WR) },
        "fa-wr-arvore-de-rotas-cones" to ::wrRoutes,
        "fa-wr-hands-drill-parede" to { wallCatch(high = false) },
        "fa-wr-release-contra-press" to ::wrRelease,
        "fa-te-postura-e-punch" to { punch(bag = false) },
        "fa-te-punch-no-saco" to { punch(bag = true) },
        "fa-te-rota-curta" to ::teStick,
        "fa-te-pegada-em-trafego" to { wallCatch(high = true) },
        "fa-ol-postura-3-pontos" to { stanceStart(Stance.OL) },
        "fa-ol-kick-slide" to { kickSlide(cones = false) },
        "fa-ol-kick-slide-cones" to { kickSlide(cones = true) },
        "fa-ol-drive-block-saco" to ::olDriveBlock,
        "fa-ol-punch-medicine-ball" to ::olMedBall,
        "fa-dl-get-off" to { stanceStart(Stance.DL) },
        "fa-dl-rip-swim-no-ar" to { ripSwim(bag = false) },
        "fa-dl-rip-swim-no-saco" to { ripSwim(bag = true) },
        "fa-dl-bend-em-volta-do-cone" to ::dlBend,
        "fa-lb-drop-em-zona" to ::lbDrop,
        "fa-lb-shuffle-e-tackle" to ::lbShuffleTackle,
        "fa-lb-tackle-no-saco" to ::lbBagTackle,
        "fa-lb-shuffle-cones-explosao" to ::lbShuffleCones,
        "fa-db-backpedal" to ::dbBackpedal,
        "fa-db-break-45" to { dbBreak45(cones = false) },
        "fa-db-break-45-cones" to { dbBreak45(cones = true) },
        "fa-db-t-step" to ::dbTStep,
        "fa-db-w-drill-cones" to ::dbWDrill,
        "fa-db-hip-turn" to ::dbHipTurn,
        "fa-db-pegada-de-interceptacao" to ::dbInterception,
        "fa-st-aproximacao-chute-sem-bola" to { kick(ball = false) },
        "fa-st-chute-com-bola" to { kick(ball = true) },
        "fa-st-mobilidade-quadril" to ::legSwings,
        "fa-st-drop-do-punt" to ::punt,
        "fa-largada-40-jardas" to { stanceStart(Stance.SPRINT) },
        "fa-pro-agility-5-10-5" to ::proAgility,
        "fa-l-drill-3-cones" to ::lDrill,
        "fa-bear-crawl-de-linha" to ::bearCrawl,
        "fa-gassers" to ::gassers,
        "fa-mini-barreiras-frequencia" to ::miniHurdles,
        "fa-chop-feet" to ::chopFeet,
    )

    // =====================================================================================
    // Utilidades
    // =====================================================================================

    private const val A = Body.ANKLE_Y
    private val ORANGE = 0xFFE0792A.toInt()
    private val LEATHER = 0xFF7B4A2C.toInt()
    private val BAG = 0xFF2E3B47.toInt()
    private val LADDER = 0xFFD9C24A.toInt()

    private fun sinD(d: Float) = sin(rad(d))
    private fun cosD(d: Float) = cos(rad(d))
    private fun fwdOf(yaw: Float) = v(sinD(yaw), 0, cosD(yaw))
    private fun leftOf(yaw: Float) = v(cosD(yaw), 0, -sinD(yaw))
    private fun g(x: Number, z: Number) = v(x, A, z)

    /** Braço: alvo da mão no referencial do peito (ou no mundo, convertido na hora). */
    private data class Arm(val p: V3, val pole: V3, val world: Boolean = false)
    private data class Arms(val l: Arm, val r: Arm)

    private val POLE_L = v(0.12, -0.2, -1)
    /** Mão na corrida: t = +1 à frente na altura do peito (cotovelo a 90°), -1 atrás do quadril. */
    private fun hand(t: Float): V3 {
        val u = (t + 1f) / 2f
        return lerp(v(0.19, -0.5, -0.2), v(0.15, -0.3, 0.33), u) + v(0.03f * (1 - t * t), 0, 0)
    }
    private fun handPole(t: Float) = lerp(v(0.1, 0.3, -1), v(0.25, -1, -0.3), (t + 1f) / 2f)

    /** Braços de corrida: [s] = +1 braço esquerdo à frente, -1 atrás. */
    private fun pump(s: Float, amp: Float = 1f) =
        Arms(Arm(hand(s * amp), handPole(s * amp)), Arm(hand(-s * amp).mirrorX(), handPole(-s * amp).mirrorX()))

    private fun sym(l: V3, pole: V3 = v(0.5, -1, -0.3)) = Arms(Arm(l, pole), Arm(l.mirrorX(), pole.mirrorX()))

    /** Mãos prontas à frente do peito (DB/LB). */
    private val READY = sym(v(0.2, -0.27, 0.3))
    /** Mãos junto ao peito, cotovelos para dentro (linha). */
    private val HANDS_IN = sym(v(0.1, -0.2, 0.22), v(0.4, -1, -0.2))
    /** Bola no peito com as duas mãos (QB). */
    private val BALL_CHEST = sym(v(0.07, -0.2, 0.25), v(0.9, -0.6, -0.2))

    /**
     * Quadro da trilha: pés (tornozelos no mundo), direção do corpo e postura.
     * O quadril fica no meio dos pés, [back] atrás, e desce se as pernas não alcançam.
     */
    private data class Fr(
        val l: V3, val r: V3,
        val yaw: Float = 0f, val hipY: Float = 0.9f, val pitch: Float = 10f,
        val back: Float = 0.04f, val roll: Float = 0f, val flex: Float = 0f, val neck: Float = Float.NaN,
        val twist: Float = 0f,
        val lToe: Float = 0f, val rToe: Float = 0f,
        val lYaw: Float = Float.NaN, val rYaw: Float = Float.NaN,
        val swing: Float = 0f, val amp: Float = 1f,
        val arms: Arms? = null,
        val dt: Float = 0.2f, val hold: Float = 0f, val effort: Float = 0.7f, val ease: Ease = Ease.LINEAR,
        val rootOff: V3 = V3.ZERO,
    )

    private fun footDir(yaw: Float, toe: Float) = (fwdOf(yaw) * cosD(toe * 55f) + V3.DOWN * sinD(toe * 55f)).norm()
    private fun knee(yaw: Float, s: Float) = (fwdOf(yaw) + leftOf(yaw) * (0.2f * s) + v(0, 0.05, 0)).norm()

    private fun Fr.body(): Pose {
        val f = fwdOf(yaw); val lf = leftOf(yaw)
        val mid = (l + r) * 0.5f
        val rx = mid.x - f.x * back + rootOff.x
        val rz = mid.z - f.z * back + rootOff.z
        var y = hipY + rootOff.y
        for ((a, s) in listOf(l to 1f, r to -1f)) {
            if (a.y > A + 0.03f) continue
            val dx = a.x - (rx + lf.x * Body.HIP_HALF * s)
            val dz = a.z - (rz + lf.z * Body.HIP_HALF * s)
            val r2 = 0.84f * 0.84f - dx * dx - dz * dz
            if (r2 > 0) y = min(y, a.y + sqrt(r2))
        }
        val ly = if (lYaw.isNaN()) yaw else lYaw
        val ry = if (rYaw.isNaN()) yaw else rYaw
        // Ponta do pé para baixo: o calcanhar sobe para os dedos não entrarem no chão.
        fun lifted(a: V3, toe: Float) = if (toe > 0f) a.copy(y = maxOf(a.y, A + 0.16f * sinD(toe * 55f))) else a
        val la = lifted(l, lToe); val ra = lifted(r, rToe)
        return Pose(
            root = v(rx, y, rz), yaw = yaw, pitch = pitch, roll = roll, flex = flex, twist = twist,
            neckFlex = if (neck.isNaN()) -(pitch + flex) * 0.75f else neck,
        ).copy(
            legL = Ik(la, Frame.WORLD, knee(yaw, 1f), footDir(ly, lToe)),
            legR = Ik(ra, Frame.WORLD, knee(yaw, -1f), footDir(ry, rToe)),
        )
    }

    private fun toChest(sk: Skeleton, p: V3) = sk.chestRot.inverseApply(p - sk.neck)

    private fun Fr.pose(): Pose {
        val b = body()
        val arms = arms ?: pump(swing, amp)
        val sk = if (arms.l.world || arms.r.world) Rig.solve(b) else null
        fun ik(a: Arm) = Ik(if (a.world) toChest(sk!!, a.p) else a.p, Frame.CHEST, a.pole)
        return b.copy(armL = ik(arms.l), armR = ik(arms.r))
    }

    /** Trilha de passos: guarda a posição dos pés e gera quadros com o pé que se move no ar. */
    private class Path(var l: V3, var r: V3, var yaw: Float, var base: Fr) {
        val frames = mutableListOf<Fr>()
        fun foot(s: Side) = if (s == Side.L) l else r

        fun pose(dt: Float, hold: Float = 0f, m: Fr.() -> Fr = { this }) {
            frames += base.copy(l = l, r = r, yaw = yaw, dt = dt, hold = hold).m()
        }

        /** Um passo: o pé [s] vai até [to] passando pelo ar. */
        fun step(s: Side, to: V3, dt: Float, lift: Float = 0.12f, yawTo: Float = yaw, swing: Float? = null, m: Fr.() -> Fr = { this }) {
            val from = foot(s)
            val air = (from + to) * 0.5f + v(0, lift, 0)
            val sw = swing ?: if (s == Side.L) -1f else 1f
            val midYaw = (yaw + yawTo) / 2
            frames += base.copy(
                l = if (s == Side.L) air else l, r = if (s == Side.R) air else r, yaw = midYaw,
                lToe = if (s == Side.L) 0.45f else 0f, rToe = if (s == Side.R) 0.45f else 0f,
                swing = sw, dt = dt * 0.5f,
            ).m()
            if (s == Side.L) l = to else r = to
            yaw = yawTo
            frames += base.copy(l = l, r = r, yaw = yaw, swing = sw * 0.55f, dt = dt * 0.5f).m()
        }

        /** Salto com os dois pés: vai para [nl]/[nr]. */
        fun hop(nl: V3, nr: V3, dt: Float, lift: Float = 0.18f, yawTo: Float = yaw, m: Fr.() -> Fr = { this }, land: Fr.() -> Fr = m) {
            frames += base.copy(l = (l + nl) * 0.5f + v(0, lift, 0), r = (r + nr) * 0.5f + v(0, lift, 0), yaw = (yaw + yawTo) / 2,
                lToe = 0.5f, rToe = 0.5f, dt = dt * 0.5f).m()
            l = nl; r = nr; yaw = yawTo
            frames += base.copy(l = l, r = r, yaw = yaw, dt = dt * 0.5f).land()
        }

        /** Pé que está mais atrás na direção [d]. */
        fun trailing(d: V3) = if ((l dot d) < (r dot d)) Side.L else Side.R

        /** [n] passos de corrida na direção [dirYaw] (o corpo olha para [face], padrão = mesma direção). */
        fun run(n: Int, len: Float, dt: Float, dirYaw: Float = yaw, face: Float = dirYaw, lift: Float = 0.16f, width: Float = 0.1f,
                first: Side? = null, m: Fr.() -> Fr = { this }) {
            val d = fwdOf(dirYaw); val lat = leftOf(dirYaw)
            var s = first ?: trailing(d)
            repeat(n) {
                val lead = foot(if (s == Side.L) Side.R else Side.L)
                val sign = if (s == Side.L) 1f else -1f
                // Lateral: a [width] da linha que passa pelo meio dos pés.
                val latC = ((l + r) * 0.5f) dot lat
                val to = d * ((lead dot d) + len) + lat * (latC + sign * width)
                step(s, v(to.x, A, to.z), dt, lift, yawTo = face, m = m)
                s = if (s == Side.L) Side.R else Side.L
            }
        }

        /** Shuffle lateral: o pé do lado da direção sai primeiro; nunca cruzam. [dir] +1 = para a esquerda do corpo. */
        fun shuffle(n: Int, len: Float, dir: Float, dt: Float, lift: Float = 0.06f, m: Fr.() -> Fr = { this }) {
            val lat = leftOf(yaw) * dir
            val lead = if (dir > 0) Side.L else Side.R
            val trail = if (dir > 0) Side.R else Side.L
            repeat(n) {
                step(lead, foot(lead) + lat * len, dt * 0.5f, lift, swing = 0f, m = m)
                step(trail, foot(trail) + lat * len, dt * 0.5f, lift, swing = 0f, m = m)
            }
        }

        fun emit(b: MotionBuilder) = frames.forEach { b.key(it.pose(), hold = it.hold, move = it.dt, effort = it.effort, ease = it.ease) }
    }

    /** Recomeço rápido do drill (a trilha termina longe do início). */
    private fun MotionBuilder.restart(hold: Float = 0.35f) {
        val last = keys.removeAt(keys.size - 1)
        keys += last.copy(hold = last.hold + hold, move = 0.04f)
    }

    // ---------------------------------------------------------------- Aparelhos

    private fun cone(x: Number, z: Number): List<Shape> = listOf(
        box(v(x.toFloat() - 0.09f, 0, z.toFloat() - 0.09f), v(x.toFloat() + 0.09f, 0.015, z.toFloat() + 0.09f), ORANGE),
        Ellipsoid(v(x, 0.12, z), Rot.I, v(0.065, 0.12, 0.065), ORANGE),
    )

    private fun cones(vararg p: Pair<Number, Number>) = static(p.flatMap { cone(it.first, it.second) })

    private fun football(c: V3, ax: V3): Shape = capsule(c - ax.norm() * 0.13f, c + ax.norm() * 0.13f, 0.082f, LEATHER, extra = 0f)

    /** Bola entre as mãos quando elas estão juntas; na mão direita quando ela está alta e atrás (passe). */
    private fun qbBall(alwaysInHands: Boolean = false) = Prop { s ->
        val hl = s.hand(Side.L); val hr = s.hand(Side.R)
        val up = s.chestRot.apply(V3.UP); val fwd = s.chestRot.apply(V3.FWD)
        val loc = s.chestRot.inverseApply(hr - s.neck)
        when {
            (hl - hr).len() < 0.2f || alwaysInHands -> listOf(football((hl + hr) * 0.5f + fwd * 0.06f, up * 0.75f + fwd * 0.65f))
            loc.z < 0.3f && loc.y > -0.08f -> listOf(football(hr + up * 0.05f, fwd * 0.9f + up * 0.45f))
            else -> emptyList()
        }
    }

    /** Bola presa no antebraço (alta e apertada). */
    private fun carried(side: Side) = Prop { s ->
        val a = s.arm(side)
        listOf(football(lerp(a.mid, a.tip, 0.62f), a.tip - a.mid))
    }

    /** Bola entre as mãos só quando estão juntas (pegada). */
    private fun caughtBall() = Prop { s ->
        val hl = s.hand(Side.L); val hr = s.hand(Side.R)
        if ((hl - hr).len() < 0.22f) listOf(football((hl + hr) * 0.5f + s.chestRot.apply(V3.FWD) * 0.05f, s.chestRot.apply(V3.LEFT)))
        else emptyList()
    }

    private fun heavyBag(x: Float, z: Float): List<Shape> = listOf(
        capsule(v(x, 0.5, z), v(x, 1.55, z), 0.19f, BAG, extra = 0f),
        Rod(v(x, 1.6, z), v(x, 2.25, z), 0.012f, Palette.DARK_METAL),
        Rod(v(x - 0.3f, 2.25, z), v(x + 0.3f, 2.25, z), 0.03f, Palette.FRAME),
    )

    private fun wallFrame(halfW: Float, h: Float, z: Float): List<Shape> {
        val c = 0xFF3A4752.toInt()
        val out = mutableListOf<Shape>(box(v(-halfW, 0, z - 0.02f), v(halfW, 0.12, z + 0.03f), 0xFF26323C.toInt()))
        out += Rod(v(-halfW, 0, z), v(-halfW, h, z), 0.02f, c)
        out += Rod(v(halfW, 0, z), v(halfW, h, z), 0.02f, c)
        out += Rod(v(-halfW, h, z), v(halfW, h, z), 0.02f, c)
        var y = 0.5f
        while (y < h - 0.1f) { out += Cable(v(-halfW, y, z), v(halfW, y, z), 1.2f, c); y += 0.5f }
        return out
    }

    private fun smooth(t: Float): Float { val u = t.coerceIn(0f, 1f); return u * u * (3 - 2 * u) }

    /** Bola que sai das mãos quando os braços se estendem (d = distância mãos→pescoço) e vai até [target]. */
    private fun flyingFootball(d0: Float, d1: Float, target: (Skeleton) -> V3) = Prop { s ->
        val m = (s.hand(Side.L) + s.hand(Side.R)) * 0.5f
        val fwd = s.chestRot.apply(V3.FWD)
        val hold = m + fwd * 0.06f
        val d = (m - s.neck).len()
        val f = smooth((d - d0) / (d1 - d0))
        listOf(football(lerp(hold, target(s), f), s.chestRot.apply(V3.LEFT)))
    }

    // =====================================================================================
    // QB
    // =====================================================================================

    private val QB = Fr(l = g(0.17, 0), r = g(-0.17, 0), hipY = 0.86f, pitch = 10f, back = 0.02f, arms = BALL_CHEST)

    /** Braços do passe (peito): bola na orelha, carga, soltura e finalização. */
    private val SET = Arms(Arm(v(-0.06, -0.02, 0.2), v(0.6, -1, 0)), Arm(v(-0.2, 0.06, 0.03), v(-1, -0.4, -0.4)))
    private fun windup(toTarget: V3) = Arms(Arm(toTarget, v(0.3, -1, 0)), Arm(v(-0.3, 0.1, -0.16), v(-0.7, -0.5, -0.5)))
    private val RELEASE = Arms(Arm(v(0.2, -0.32, 0.12), v(0.3, -1, -0.3)), Arm(v(-0.13, 0.2, 0.42), v(-1, -0.2, 0)))
    private val FOLLOW = Arms(Arm(v(0.24, -0.42, -0.02), v(0.3, -1, -0.3)), Arm(v(0.14, -0.38, 0.33), v(-0.4, -1, 0)))

    /** Passe a partir da pose atual: hitch, carga com o ombro esquerdo para o alvo (+z), passo e soltura. */
    private fun Path.throwBall(stepLen: Float = 0.45f, aim: Float = 0f) {
        val y0 = yaw
        // Alvo em +z visto pelo peito virado para y0.
        val tl = v(0.5f * sinD(aim - y0 + 90f).coerceAtLeast(0.3f), 0.02f, 0.5f * cosD(aim - y0).coerceIn(0.2f, 1f))
        pose(0.3f, hold = 0.1f) { copy(arms = SET, effort = 0.4f) }
        pose(0.28f) { copy(arms = windup(tl), effort = 0.6f, pitch = 6f, twist = -15f) }
        step(Side.L, l + fwdOf(aim) * stepLen, 0.22f, lift = 0.06f, yawTo = y0 + 10f, swing = 0f) { copy(arms = windup(tl), effort = 0.8f, twist = -20f) }
        pose(0.16f) { copy(arms = RELEASE, yaw = aim - 15f, effort = 1f, pitch = 14f, rToe = 0.5f, back = -0.12f, ease = Ease.OUT) }
        pose(0.3f, hold = 0.25f) { copy(arms = FOLLOW, yaw = aim - 5f, effort = 0.5f, pitch = 26f, rToe = 0.7f, back = -0.2f, flex = 8f) }
    }

    private fun qbDrop(n: Int, ball: Boolean) = motion(View.DESTAQUE) {
        val p = Path(g(0.15, 0.05), g(-0.15, 0.0), 0f, QB)
        p.pose(0.3f, hold = 0.4f) { copy(effort = 0.3f, hipY = 0.82f) }
        val open = -55f
        val len = when (n) { 3 -> 0.5f; 5 -> 0.42f; else -> 0.34f }
        val dt = if (n == 7) 0.26f else 0.3f
        var z = 0f
        for (i in 0 until n) {
            val last = i == n - 1
            val side = if (i % 2 == 0) Side.R else Side.L
            z -= if (last) len * 0.7f else len
            val x = if (side == Side.R) -0.18f else 0.06f
            p.step(side, g(x, z), dt, lift = 0.08f, yawTo = if (last) -70f else open, swing = 0f) {
                copy(effort = 0.8f, hipY = if (last) 0.8f else 0.84f, pitch = 8f)
            }
        }
        p.base = p.base.copy(hipY = 0.82f)
        p.throwBall(0.32f)
        p.emit(this)
        restart()
        if (ball) prop(qbBall())
        hidden += View.CIMA
    }

    private fun qbPocket() = motion(View.DESTAQUE) {
        val p = Path(g(0.2, 0), g(-0.2, -0.05), -20f, QB.copy(hipY = 0.83f, pitch = 12f))
        p.pose(0.3f, hold = 0.3f) { copy(effort = 0.3f) }
        p.step(Side.L, g(0.2, 0.22), 0.3f, lift = 0.06f, swing = 0f)
        p.step(Side.R, g(-0.2, 0.17), 0.3f, lift = 0.06f, swing = 0f)
        p.step(Side.L, g(0.2, 0.42), 0.3f, lift = 0.06f, swing = 0f)
        p.step(Side.R, g(-0.2, 0.37), 0.3f, lift = 0.06f, swing = 0f)
        p.pose(0.2f, hold = 0.1f)
        p.shuffle(2, 0.25f, -1f, 0.34f)
        p.pose(0.2f, hold = 0.1f)
        p.shuffle(2, 0.25f, 1f, 0.34f)
        p.pose(0.3f, hold = 0.2f) { copy(arms = SET, effort = 0.5f) }
        p.emit(this)
        restart()
        hidden += View.CIMA
    }

    private fun qbKneel() = motion(View.DESTAQUE) {
        // Joelho direito no chão, pé esquerdo à frente; o tronco gira de lado para o alvo e lança.
        prop(static(*wallFrame(0.9f, 2.2f, 2.6f).toTypedArray()))
        prop(static(Rod(v(-0.12, 1.2, 2.57), v(0.12, 1.44, 2.57), 0.015f, ORANGE), Rod(v(0.12, 1.2, 2.57), v(-0.12, 1.44, 2.57), 0.015f, ORANGE)))
        prop(qbBall())
        fun kneel(yaw: Float, pitch: Float, arms: Arms, twist: Float = 0f) = Pose(root = v(0.0, 0.52, -0.1), yaw = yaw, pitch = pitch, twist = twist,
            neckFlex = -pitch * 0.6f, neckTwist = -yaw * 0.6f)
            .copy(legL = Ik(v(0.14, A, 0.32), Frame.WORLD, v(0.2, 0.3, 1), V3.FWD),
                legR = Ik(v(-0.14, 0.1, -0.55), Frame.WORLD, v(-0.1, -1, 0.3), v(0, -0.2, -1).norm()))
            .let { b -> b.copy(armL = Ik(arms.l.p, Frame.CHEST, arms.l.pole), armR = Ik(arms.r.p, Frame.CHEST, arms.r.pole)) }
        val tl = v(0.52, 0.02, 0.22)
        key(kneel(-10f, 6f, BALL_CHEST), hold = 0.3f, move = 0.35f, effort = 0.2f)
        key(kneel(-55f, 4f, SET), hold = 0.1f, move = 0.35f, effort = 0.4f)
        key(kneel(-70f, 2f, windup(tl), twist = -10f), hold = 0.1f, move = 0.22f, effort = 0.8f)
        key(kneel(-10f, 12f, RELEASE), hold = 0f, move = 0.28f, effort = 1f, ease = Ease.OUT)
        key(kneel(8f, 22f, FOLLOW), hold = 0.35f, move = 0.6f, effort = 0.4f)
        hidden += View.CIMA
    }

    private fun qbRollout() = motion(View.DESTAQUE) {
        prop(cones(0 to 0.6, -1.9 to -0.9))
        prop(qbBall())
        val p = Path(g(0.15, 0.05), g(-0.15, 0.0), 0f, QB)
        p.pose(0.3f, hold = 0.3f) { copy(effort = 0.3f, hipY = 0.82f) }
        p.step(Side.R, g(-0.2, -0.5), 0.3f, lift = 0.08f, yawTo = -55f, swing = 0f)
        p.step(Side.L, g(0.02, -0.9), 0.3f, lift = 0.08f, yawTo = -55f, swing = 0f)
        p.step(Side.R, g(-0.35, -1.05), 0.3f, lift = 0.08f, yawTo = -80f, swing = 0f)
        // Corre em arco para a direita (-x) com a bola no peito.
        p.base = p.base.copy(pitch = 14f, hipY = 0.86f)
        p.run(3, 0.55f, 0.28f, dirYaw = -80f, face = -70f, lift = 0.14f) { copy(effort = 0.8f) }
        // Passe em movimento: alinha o ombro esquerdo com o alvo (+z).
        p.base = p.base.copy(hipY = 0.84f)
        p.throwBall(0.4f, aim = -20f)
        p.emit(this)
        restart()
        hidden += View.CIMA
    }

    // =====================================================================================
    // Corrida com trilha: RB, WR, TE, DB, gerais
    // =====================================================================================

    private val RUN = Fr(l = g(0.1, 0), r = g(-0.1, 0), hipY = 0.86f, pitch = 16f, back = 0.02f, effort = 0.85f)
    private val ATH = Fr(l = g(0.18, 0), r = g(-0.18, 0), hipY = 0.78f, pitch = 26f, back = 0.08f, effort = 0.6f, arms = READY)

    /** Plantar o pé [s] para fora e baixar o quadril (corte). */
    private fun Path.plant(s: Side, out: Float, ahead: Float, dirYaw: Float, dt: Float = 0.24f) {
        val d = fwdOf(dirYaw); val lat = leftOf(dirYaw)
        val sign = if (s == Side.L) 1f else -1f
        val other = foot(if (s == Side.L) Side.R else Side.L)
        step(s, (other + d * ahead + lat * (sign * out)).let { v(it.x, A, it.z) }, dt, lift = 0.1f) {
            copy(hipY = 0.74f, pitch = 24f, roll = 10f * sign, effort = 1f)
        }
    }

    private fun rbCones() = motion(View.DESTAQUE) {
        prop(cones(-0.75 to 1.1, 0.55 to 2.3, -0.75 to 3.5))
        val p = Path(g(0.1, -0.1), g(-0.1, -0.35), 0f, RUN)
        p.pose(0.25f, hold = 0.2f) { copy(effort = 0.4f, pitch = 22f) }
        p.run(2, 0.6f, 0.24f, dirYaw = -30f)
        p.plant(Side.R, 0.3f, 0.3f, -30f)
        p.run(3, 0.6f, 0.24f, dirYaw = 35f)
        p.plant(Side.L, 0.3f, 0.3f, 35f)
        p.run(2, 0.6f, 0.24f, dirYaw = -35f)
        p.emit(this)
        restart()
    }

    private fun rbLadder() = motion(View.DESTAQUE) {
        val rungs = (0..6).map { 0.25f + it * 0.42f }
        prop(static(buildList {
            add(Rod(v(0.24, 0.01, rungs.first()), v(0.24, 0.01, rungs.last()), 0.012f, LADDER))
            add(Rod(v(-0.24, 0.01, rungs.first()), v(-0.24, 0.01, rungs.last()), 0.012f, LADDER))
            rungs.forEach { add(Rod(v(0.24, 0.01, it), v(-0.24, 0.01, it), 0.01f, LADDER)) }
        }))
        val p = Path(g(0.1, -0.05), g(-0.1, -0.05), 0f, RUN.copy(pitch = 12f, hipY = 0.88f, amp = 0.7f))
        p.pose(0.2f, hold = 0.2f) { copy(effort = 0.4f) }
        for (k in 0 until 5) {
            val z = 0.46f + k * 0.42f
            p.step(Side.L, g(0.1, z), 0.16f, lift = 0.1f) { copy(lToe = 0.3f, rToe = 0.3f) }
            p.step(Side.R, g(-0.1, z), 0.16f, lift = 0.1f) { copy(lToe = 0.3f, rToe = 0.3f) }
        }
        p.emit(this)
        restart()
    }

    private fun rbBallSecurity() = motion(View.DESTAQUE) {
        prop(carried(Side.R))
        val tucked = Arm(v(-0.13, -0.3, 0.12), v(-1, -0.6, -0.5))
        val p = Path(g(0.1, 0.0), g(-0.1, -0.3), 0f, RUN)
        p.pose(0.2f, hold = 0.2f) { copy(arms = Arms(pump(0f).l, tucked)) }
        // Braço esquerdo balança; o direito carrega a bola colada ao corpo.
        val m: Fr.() -> Fr = { copy(arms = Arms(pump(swing).l, tucked)) }
        p.run(4, 0.62f, 0.25f, m = m)
        p.plant(Side.R, 0.28f, 0.3f, 0f)
        p.frames[p.frames.size - 1] = p.frames.last().m(); p.frames[p.frames.size - 2] = p.frames[p.frames.size - 2].m()
        p.run(3, 0.6f, 0.25f, dirYaw = 40f, m = m)
        p.emit(this)
        restart()
    }

    private fun rbJumpCut() = motion(View.DESTAQUE) {
        val p = Path(g(0.1, 0.0), g(-0.1, -0.3), 0f, RUN)
        p.pose(0.2f, hold = 0.2f) { copy(effort = 0.4f) }
        p.run(3, 0.62f, 0.24f)
        val c = (p.l + p.r) * 0.5f
        p.pose(0.12f) { copy(hipY = 0.74f, pitch = 22f, l = g(c.x + 0.16f, c.z + 0.05f), r = g(c.x - 0.16f, c.z - 0.05f), effort = 1f) }
        p.l = g(c.x + 0.16f, c.z + 0.05f); p.r = g(c.x - 0.16f, c.z - 0.05f)
        // Salto lateral para a esquerda com os dois pés, caindo em base larga.
        p.hop(g(c.x + 0.95f, c.z + 0.15f), g(c.x + 0.45f, c.z + 0.1f), 0.34f, lift = 0.16f,
            m = { copy(hipY = 0.92f, pitch = 14f, swing = 0f, amp = 0.3f) },
            land = { copy(hipY = 0.72f, pitch = 26f, roll = -8f, effort = 1f) })
        p.run(3, 0.6f, 0.24f, dirYaw = 40f)
        p.emit(this)
        restart()
    }

    private fun rbSpin() = motion(View.DESTAQUE) {
        val p = Path(g(0.1, 0.0), g(-0.1, -0.3), 0f, RUN)
        p.pose(0.2f, hold = 0.2f) { copy(effort = 0.4f) }
        p.run(3, 0.62f, 0.24f, first = Side.R)
        // Pé esquerdo plantado como pivô; o direito dá a volta por trás (giro de 360° para a direita).
        val piv = p.l
        val tuck = sym(v(0.15, -0.28, 0.15), v(0.6, -1, -0.4))
        var yaw = 0f
        val spin = listOf(-90f, -180f, -270f, -360f)
        p.pose(0.1f) { copy(hipY = 0.78f, pitch = 20f, arms = tuck, effort = 1f) }
        for (yw in spin) {
            yaw = yw
            val rpos = piv - leftOf(yw) * 0.34f - fwdOf(yw) * 0.08f
            val last = yw == -360f
            p.r = if (last) g(rpos.x, rpos.z) else v(rpos.x, A + 0.1f, rpos.z)
            p.yaw = yw
            p.pose(0.1f) { copy(hipY = 0.8f, pitch = 14f, arms = tuck, lToe = 0.35f, lYaw = yw, effort = 1f) }
        }
        p.base = p.base.copy(yaw = yaw)
        p.run(3, 0.62f, 0.24f, dirYaw = -360f, first = Side.L)
        p.emit(this)
        restart()
    }

    private fun wrRoutes() = motion(View.DESTAQUE) {
        // Stem reto até o cone e quebra "out" (90° para fora, à direita), terminando com as mãos para a bola.
        prop(cones(0.0 to -0.15, -0.35 to 2.15, -2.2 to 2.3))
        val p = Path(g(0.12, 0.0), g(-0.12, -0.35), 0f, RUN)
        p.pose(0.25f, hold = 0.3f) { copy(effort = 0.3f, pitch = 24f, hipY = 0.82f) }
        p.run(3, 0.62f, 0.25f)
        p.step(Side.L, g(p.l.x - 0.05f, p.r.z + 0.35f), 0.2f, lift = 0.08f) { copy(hipY = 0.76f, pitch = 20f, effort = 1f) }
        p.step(Side.R, g(p.r.x - 0.1f, p.l.z + 0.05f), 0.2f, lift = 0.08f, yawTo = -45f) { copy(hipY = 0.74f, pitch = 24f, roll = -8f, effort = 1f) }
        val catch = sym(v(0.08, 0.02, 0.36), v(0.7, -1, -0.2))
        p.run(3, 0.6f, 0.25f, dirYaw = -90f, face = -80f)
        p.pose(0.25f, hold = 0.25f) { copy(arms = catch, pitch = 12f, hipY = 0.86f) }
        p.emit(this)
        restart()
        hidden += View.CIMA
    }

    private fun teStick() = motion(View.DESTAQUE) {
        val p = Path(g(0.14, 0.0), g(-0.14, -0.3), 0f, RUN.copy(hipY = 0.86f))
        p.pose(0.25f, hold = 0.3f) { copy(effort = 0.3f, pitch = 20f, hipY = 0.82f) }
        p.run(3, 0.58f, 0.27f)
        // Stick: planta o pé direito (de fora) e quebra para dentro (esquerda) a 45°.
        p.plant(Side.R, 0.3f, 0.25f, 0f)
        val hands = sym(v(0.12, 0.1, 0.34), v(0.7, -1, -0.2))
        p.run(2, 0.5f, 0.27f, dirYaw = 45f, face = 20f) { copy(arms = hands) }
        p.pose(0.3f, hold = 0.3f) { copy(arms = hands, hipY = 0.82f, yaw = -20f) }
        p.emit(this)
        restart()
        hidden += View.CIMA
    }

    private fun gassers() = motion(View.LADO) {
        val p = Path(g(0.1, -1.2), g(-0.1, -1.5), 0f, RUN.copy(pitch = 14f))
        p.run(5, 0.66f, 0.25f)
        // Plantar, tocar a linha e virar.
        p.step(Side.L, g(0.14, p.r.z + 0.5f), 0.24f, lift = 0.08f, yawTo = 80f) { copy(hipY = 0.72f, pitch = 30f, effort = 1f) }
        p.step(Side.R, g(0.2, p.l.z - 0.35f), 0.24f, lift = 0.08f, yawTo = 180f) { copy(hipY = 0.74f, pitch = 24f, effort = 1f) }
        p.run(5, 0.66f, 0.25f, dirYaw = 180f)
        p.step(Side.R, g(p.r.x, p.l.z - 0.5f), 0.24f, lift = 0.08f, yawTo = 260f) { copy(hipY = 0.72f, pitch = 30f, effort = 1f) }
        p.step(Side.L, g(p.l.x, p.r.z + 0.3f), 0.24f, lift = 0.08f, yawTo = 360f) { copy(hipY = 0.74f, pitch = 24f, effort = 1f) }
        p.emit(this)
        restart(0.1f)
        hidden += View.CIMA
    }

    private fun proAgility() = motion(View.DESTAQUE) {
        prop(cones(1.6 to 0.0, 0.0 to 0.35, -1.6 to 0.0))
        val p = Path(g(0.2, 0.0), g(-0.2, 0.0), 0f, ATH.copy(arms = null, pitch = 24f, hipY = 0.78f))
        p.pose(0.3f, hold = 0.4f) { copy(effort = 0.4f, arms = READY) }
        // Sai para a direita (-x): vira e corre; planta o pé direito e toca o chão com a mão direita.
        p.step(Side.R, g(-0.35, -0.05), 0.24f, lift = 0.08f, yawTo = -70f) { copy(effort = 1f) }
        p.run(2, 0.62f, 0.24f, dirYaw = -90f)
        p.step(Side.R, g(-1.55, -0.12), 0.24f, lift = 0.08f, yawTo = -90f) {
            copy(hipY = 0.52f, pitch = 58f, back = 0.1f, effort = 1f, arms = Arms(pump(0f).l, Arm(v(-1.65, 0.22, -0.3), v(-0.5, 0, -1), world = true)))
        }
        p.step(Side.L, g(-1.35, 0.1), 0.24f, lift = 0.08f, yawTo = 10f) { copy(hipY = 0.74f, pitch = 30f, effort = 1f) }
        p.run(4, 0.72f, 0.24f, dirYaw = 90f, first = Side.R)
        p.step(Side.L, g(1.55, 0.12), 0.24f, lift = 0.08f, yawTo = 90f) {
            copy(hipY = 0.52f, pitch = 58f, back = 0.1f, effort = 1f, arms = Arms(Arm(v(1.62, 0.3, 0.3), v(0.5, 0, -1), world = true), pump(0f).r))
        }
        p.step(Side.R, g(1.35, -0.1), 0.24f, lift = 0.08f, yawTo = -10f) { copy(hipY = 0.74f, pitch = 30f, effort = 1f) }
        p.run(2, 0.7f, 0.24f, dirYaw = -90f, first = Side.L)
        p.emit(this)
        restart()
    }

    private fun lDrill() = motion(View.DESTAQUE) {
        prop(cones(0.0 to 0.0, 0.0 to 2.0, -1.8 to 2.0))
        val p = Path(g(0.1, -0.1), g(-0.1, -0.35), 0f, RUN)
        p.pose(0.25f, hold = 0.25f) { copy(effort = 0.3f, pitch = 22f) }
        p.run(3, 0.6f, 0.24f)
        // Volta ao A, depois B e contorna para C em curva.
        p.step(Side.L, g(0.15, p.r.z + 0.4f), 0.24f, lift = 0.08f, yawTo = 90f) { copy(hipY = 0.72f, pitch = 32f, effort = 1f) }
        p.step(Side.R, g(0.2, p.l.z - 0.3f), 0.24f, lift = 0.08f, yawTo = 180f) { copy(hipY = 0.74f, pitch = 24f, effort = 1f) }
        p.run(2, 0.6f, 0.24f, dirYaw = 180f)
        p.step(Side.R, g(p.r.x, p.l.z - 0.4f), 0.24f, lift = 0.08f, yawTo = 270f) { copy(hipY = 0.72f, pitch = 32f, effort = 1f) }
        p.step(Side.L, g(p.l.x, p.r.z + 0.3f), 0.24f, lift = 0.08f, yawTo = 360f) { copy(hipY = 0.74f, pitch = 24f, effort = 1f) }
        p.run(2, 0.62f, 0.24f, dirYaw = 360f)
        for (yw in listOf(340f, 310f, 280f)) p.run(1, 0.58f, 0.24f, dirYaw = yw) { copy(roll = -10f) }
        p.run(2, 0.6f, 0.24f, dirYaw = 270f)
        p.emit(this)
        restart()
        hidden += View.CIMA
    }

    private fun miniHurdles() = motion(View.LADO) {
        val zs = (0..4).map { 0.35f + it * 0.5f }
        prop(static(zs.flatMap { z ->
            listOf(Rod(v(0.28, 0, z), v(0.28, 0.16, z), 0.012f, ORANGE), Rod(v(-0.28, 0, z), v(-0.28, 0.16, z), 0.012f, ORANGE),
                Rod(v(0.28, 0.16, z), v(-0.28, 0.16, z), 0.014f, ORANGE))
        }))
        val p = Path(g(0.1, 0.1), g(-0.1, -0.15), 0f, RUN.copy(pitch = 8f, hipY = 0.9f))
        p.pose(0.2f, hold = 0.2f) { copy(effort = 0.4f) }
        p.run(5, 0.5f, 0.2f, lift = 0.3f, first = Side.L) { copy(lToe = lToe * 0.3f, rToe = rToe * 0.3f) }
        p.emit(this)
        restart()
        hidden += View.CIMA
    }

    private fun chopFeet() = motion(View.DESTAQUE) {
        // Pés rápidos no lugar em postura atlética e, no sinal, giro de 90° e volta.
        val p = Path(g(0.2, 0.0), g(-0.2, 0.0), 0f, ATH.copy(hipY = 0.76f, pitch = 28f))
        repeat(4) {
            p.step(Side.L, p.l, 0.14f, lift = 0.07f, swing = 0f)
            p.step(Side.R, p.r, 0.14f, lift = 0.07f, swing = 0f)
        }
        p.hop(g(0.2, 0.0), g(-0.2, 0.0), 0.24f, lift = 0.1f, yawTo = -90f, m = { copy(effort = 1f) })
        repeat(3) {
            p.step(Side.L, p.l, 0.14f, lift = 0.07f, swing = 0f)
            p.step(Side.R, p.r, 0.14f, lift = 0.07f, swing = 0f)
        }
        p.hop(g(0.2, 0.0), g(-0.2, 0.0), 0.24f, lift = 0.1f, yawTo = 0f, m = { copy(effort = 1f) })
        p.emit(this)
        hidden += View.CIMA
    }

    // ---------------------------------------------------------------- DB / LB

    private val DB = Fr(l = g(0.14, 0), r = g(-0.14, 0), hipY = 0.8f, pitch = 28f, back = -0.04f, effort = 0.8f, amp = 0.8f)

    /** Backpedal: passos curtos para trás ([n] passos). */
    private fun Path.backpedal(n: Int, len: Float = 0.36f, dt: Float = 0.26f, dirYaw: Float = yaw + 180f, m: Fr.() -> Fr = { this }) =
        run(n, len, dt, dirYaw = dirYaw, face = yaw, lift = 0.07f, width = 0.13f) { copy(rToe = 0.2f, lToe = 0.2f).m() }

    private fun dbBackpedal() = motion(View.LADO) {
        val p = Path(g(0.14, 0.9), g(-0.14, 0.75), 0f, DB)
        p.pose(0.25f, hold = 0.3f) { copy(effort = 0.3f) }
        p.backpedal(5)
        p.step(p.trailing(V3.BACK), p.foot(p.trailing(V3.BACK)) + v(0, 0, -0.3), 0.22f, lift = 0.06f) { copy(hipY = 0.72f, pitch = 34f, effort = 1f) }
        p.run(3, 0.6f, 0.24f, dirYaw = 0f) { copy(pitch = 20f, hipY = 0.84f) }
        p.emit(this)
        restart()
        hidden += View.CIMA
    }

    private fun dbBreak45(cones: Boolean) = motion(View.DESTAQUE) {
        if (cones) prop(cones(0.0 to 1.2, 0.0 to -0.35, 1.9 to 1.6, -1.9 to 1.6))
        val p = Path(g(0.14, 1.1), g(-0.14, 0.95), 0f, DB)
        p.pose(0.25f, hold = 0.3f) { copy(effort = 0.3f) }
        p.backpedal(4)
        // Planta o pé direito atrás e ataca a 45° para a esquerda.
        p.step(Side.R, g(p.r.x - 0.05f, p.l.z - 0.32f), 0.22f, lift = 0.06f) { copy(hipY = 0.72f, pitch = 34f, effort = 1f) }
        p.run(4, 0.62f, 0.24f, dirYaw = 45f, face = 40f) { copy(pitch = 20f, hipY = 0.84f) }
        val hands = sym(v(0.08, 0.05, 0.38), v(0.7, -1, -0.2))
        p.pose(0.25f, hold = 0.2f) { copy(arms = hands, pitch = 14f, hipY = 0.86f) }
        p.emit(this)
        restart()
        hidden += View.CIMA
    }

    private fun dbTStep() = motion(View.DESTAQUE) {
        val p = Path(g(0.14, 0.9), g(-0.14, 0.75), 0f, DB)
        p.pose(0.25f, hold = 0.3f) { copy(effort = 0.3f) }
        p.backpedal(4)
        p.pose(0.15f) { copy(hipY = 0.74f, effort = 1f, arms = READY) }
        p.base = p.base.copy(arms = READY, hipY = 0.76f, pitch = 26f)
        p.shuffle(3, 0.32f, -1f, 0.3f)
        p.base = p.base.copy(arms = null)
        p.step(Side.R, g(p.r.x - 0.2f, p.r.z), 0.22f, lift = 0.06f, yawTo = 20f) { copy(hipY = 0.72f, pitch = 30f, effort = 1f, roll = -10f) }
        p.run(3, 0.62f, 0.24f, dirYaw = 0f, face = 0f) { copy(pitch = 20f, hipY = 0.84f) }
        p.emit(this)
        restart()
        hidden += View.CIMA
    }

    private fun dbWDrill() = motion(View.DESTAQUE) {
        prop(cones(0.0 to 0.2, 0.9 to -0.9, 1.8 to 0.2, 2.7 to -0.9))
        val p = Path(g(0.14, 0.25), g(-0.14, 0.1), 0f, DB)
        p.pose(0.25f, hold = 0.3f) { copy(effort = 0.3f) }
        for (k in 0 until 2) {
            p.backpedal(3, 0.38f, 0.26f, dirYaw = 180f - 40f)
            p.step(Side.R, g(p.r.x, p.l.z - 0.25f), 0.2f, lift = 0.05f) { copy(hipY = 0.72f, pitch = 34f, effort = 1f) }
            p.run(2, 0.58f, 0.24f, dirYaw = 40f, face = 0f) { copy(pitch = 22f, hipY = 0.84f) }
            p.step(p.trailing(fwdOf(40f)), p.foot(p.trailing(fwdOf(40f))) + v(0.15, 0, 0.3), 0.2f, lift = 0.05f) { copy(hipY = 0.74f, pitch = 30f, effort = 1f) }
        }
        p.emit(this)
        restart()
        hidden += View.CIMA
    }

    private fun dbHipTurn() = motion(View.DESTAQUE) {
        val p = Path(g(0.14, 0.9), g(-0.14, 0.75), 0f, DB)
        p.pose(0.25f, hold = 0.3f) { copy(effort = 0.3f) }
        p.backpedal(3)
        // Flip para a direita: o pé direito abre para trás e o corpo vira ~135°.
        p.step(Side.R, g(p.r.x - 0.3f, p.r.z - 0.35f), 0.22f, lift = 0.08f, yawTo = -110f) { copy(hipY = 0.76f, pitch = 24f, effort = 1f) }
        p.run(4, 0.62f, 0.24f, dirYaw = -150f, face = -150f, first = Side.L) { copy(pitch = 16f, hipY = 0.86f) }
        p.emit(this)
        restart()
        hidden += View.CIMA
    }

    private fun dbInterception() = motion(View.DESTAQUE) {
        prop(static(*wallFrame(0.9f, 2.6f, 3.2f).toTypedArray()))
        prop(caughtBall())
        val high = sym(v(0.06, 0.42, 0.24), v(0.9, -0.3, -0.5))
        val tuck = Arms(pump(0f).l, Arm(v(-0.13, -0.3, 0.12), v(-1, -0.6, -0.5)))
        val p = Path(g(0.14, 0.6), g(-0.14, 0.45), 0f, DB)
        p.pose(0.25f, hold = 0.3f) { copy(effort = 0.3f) }
        p.backpedal(2)
        p.step(Side.L, g(0.14, p.r.z + 0.45f), 0.26f, lift = 0.08f) { copy(arms = high, hipY = 0.92f, pitch = 4f, neck = -30f, effort = 1f, lToe = 0.3f, rToe = 0.5f) }
        p.pose(0.25f, hold = 0.15f) { copy(arms = high, hipY = 0.92f, pitch = 4f, neck = -30f, effort = 1f, rToe = 0.6f) }
        p.pose(0.2f, hold = 0.1f) { copy(arms = sym(v(0.02, -0.22, 0.2), v(0.9, -0.6, -0.2)), hipY = 0.84f, pitch = 14f) }
        val m: Fr.() -> Fr = { copy(arms = Arms(pump(swing).l, tuck.r), pitch = 18f, hipY = 0.86f) }
        p.run(3, 0.6f, 0.24f, dirYaw = 0f, m = m)
        p.emit(this)
        restart()
        prop(Prop { s -> // bola no braço direito durante o retorno
            val hl = s.hand(Side.L); val hr = s.hand(Side.R)
            val loc = s.chestRot.inverseApply(hr - s.neck)
            if ((hl - hr).len() > 0.22f && loc.y < -0.2f && loc.z < 0.2f && loc.x < -0.05f) listOf(football(lerp(s.arm(Side.R).mid, hr, 0.62f), hr - s.arm(Side.R).mid)) else emptyList()
        })
        hidden += View.CIMA
    }

    private val LB = Fr(l = g(0.19, 0), r = g(-0.19, 0), hipY = 0.76f, pitch = 28f, back = 0.06f, effort = 0.7f, arms = READY)

    private fun lbDrop() = motion(View.DESTAQUE) {
        val p = Path(g(0.19, 0.8), g(-0.19, 0.8), 0f, LB)
        p.pose(0.3f, hold = 0.35f) { copy(effort = 0.3f) }
        p.base = DB.copy(amp = 0.7f)
        p.backpedal(3, 0.36f)
        // Abre o quadril a 45° para a esquerda e corre de costas na diagonal, olhando o QB.
        p.run(3, 0.55f, 0.26f, dirYaw = 135f, face = 45f, lift = 0.12f) { copy(neck = -14f, pitch = 20f, hipY = 0.82f) }
        p.step(p.trailing(fwdOf(135f)), p.foot(p.trailing(fwdOf(135f))) + fwdOf(135f) * 0.35f, 0.24f, lift = 0.06f, yawTo = 10f) { copy(hipY = 0.74f, pitch = 28f, arms = READY, effort = 1f) }
        p.pose(0.3f, hold = 0.3f) { copy(hipY = 0.76f, pitch = 28f, arms = READY) }
        p.emit(this)
        restart()
        hidden += View.CIMA
    }

    private val WRAP = sym(v(0.24, -0.2, 0.42), v(0.6, -1, -0.2))
    private val RISE = sym(v(0.16, -0.05, 0.5), v(0.6, -1, 0))

    private fun lbShuffleTackle() = motion(View.DESTAQUE) {
        val p = Path(g(0.19, 0.0), g(-0.19, 0.0), 0f, LB)
        p.pose(0.25f, hold = 0.25f) { copy(effort = 0.3f) }
        p.shuffle(3, 0.32f, 1f, 0.32f)
        repeat(2) { p.step(Side.L, p.l, 0.12f, lift = 0.05f, swing = 0f); p.step(Side.R, p.r, 0.12f, lift = 0.05f, swing = 0f) }
        // Passo à frente na posição de tackle, braços sobem por baixo e o quadril estende.
        p.step(Side.L, p.l + v(0, 0, 0.5), 0.26f, lift = 0.08f, swing = 0f) { copy(arms = WRAP, hipY = 0.7f, pitch = 34f, neck = -34f, effort = 1f) }
        p.pose(0.24f, hold = 0.1f) { copy(arms = RISE, hipY = 0.84f, pitch = 18f, neck = -20f, back = -0.1f, rToe = 0.5f, effort = 1f, ease = Ease.OUT) }
        p.step(Side.R, p.r + v(0, 0, 0.55), 0.24f, lift = 0.06f, swing = 0f) { copy(arms = RISE, hipY = 0.86f, pitch = 16f, neck = -18f, effort = 1f) }
        p.pose(0.3f, hold = 0.2f) { copy(effort = 0.4f) }
        p.emit(this)
        restart()
        hidden += View.CIMA
    }

    private fun lbBagTackle() = motion(View.DESTAQUE) {
        prop(static(heavyBag(0.0f, 1.2f)))
        val p = Path(g(0.19, 0.0), g(-0.19, 0.0), 0f, LB)
        p.pose(0.25f, hold = 0.3f) { copy(effort = 0.3f) }
        p.step(Side.L, g(0.19, 0.3), 0.24f, lift = 0.06f, swing = 0f)
        p.step(Side.R, g(-0.19, 0.5), 0.24f, lift = 0.06f, swing = 0f)
        repeat(2) { p.step(Side.L, p.l, 0.12f, lift = 0.05f, swing = 0f); p.step(Side.R, p.r, 0.12f, lift = 0.05f, swing = 0f) }
        // Cabeça para o lado (direita do saco), peito no saco e braços envolvendo por trás.
        val wrapBag = Arms(Arm(v(0.2, 0.95, 1.24), v(1, -0.3, 0), world = true), Arm(v(-0.2, 0.92, 1.24), v(-1, -0.3, 0), world = true))
        p.step(Side.L, g(0.3, 0.8), 0.26f, lift = 0.08f, swing = 0f) {
            copy(arms = wrapBag, hipY = 0.7f, pitch = 34f, neck = -30f, yaw = 10f, rootOff = v(0.12, 0, 0), effort = 1f)
        }
        p.pose(0.5f, hold = 0.3f) { copy(arms = wrapBag, hipY = 0.78f, pitch = 26f, neck = -26f, yaw = 10f, rootOff = v(0.12, 0, 0.06), rToe = 0.5f, effort = 1f) }
        p.pose(0.5f, hold = 0.1f) { copy(effort = 0.3f) }
        p.emit(this)
        restart()
        hidden += View.CIMA
    }

    private fun lbShuffleCones() = motion(View.DESTAQUE) {
        prop(cones(1.0 to 0.2, -1.0 to 0.2, 0.0 to 2.3))
        val p = Path(g(0.19, 0.0), g(-0.19, 0.0), 0f, LB)
        p.pose(0.2f, hold = 0.2f) { copy(effort = 0.3f) }
        p.shuffle(2, 0.32f, 1f, 0.3f)
        p.shuffle(4, 0.32f, -1f, 0.3f)
        p.shuffle(2, 0.32f, 1f, 0.3f)
        p.base = RUN
        p.run(4, 0.6f, 0.24f, dirYaw = 0f, first = Side.L) { copy(pitch = 22f) }
        p.emit(this)
        restart()
        hidden += View.CIMA
    }

    private fun dlBend() = motion(View.DESTAQUE) {
        // Contorna o cone (à direita do atleta) inclinando o corpo para dentro.
        val c = v(-0.9, 0, 1.2)
        prop(cones(c.x to c.z))
        val p = Path(g(0.1, -0.2), g(-0.1, -0.5), 0f, RUN.copy(pitch = 24f, hipY = 0.82f))
        p.pose(0.2f, hold = 0.2f) { copy(effort = 0.4f) }
        p.run(2, 0.6f, 0.24f)
        val hand = Arms(pump(0f).l, Arm(v(-0.2, -0.5, 0.3), v(-0.4, -0.2, -1)))
        for (yw in listOf(-20f, -45f, -70f, -95f, -120f, -145f)) p.run(1, 0.55f, 0.23f, dirYaw = yw) {
            copy(roll = -16f, hipY = 0.76f, pitch = 28f, arms = Arms(pump(swing).l, hand.r), effort = 1f)
        }
        p.run(2, 0.6f, 0.24f, dirYaw = -150f)
        p.emit(this)
        restart()
    }

    // =====================================================================================
    // Postura de 3 pontos e largada
    // =====================================================================================

    private enum class Stance { OL, DL, WR, SPRINT }

    /** Postura de 3 pontos (mão direita no chão) ou em pé (WR), e a largada explosiva. */
    private fun stanceFr(st: Stance): Fr {
        val threePoint = st != Stance.WR
        return if (threePoint) {
            val hand = Arm(v(-0.2, 0.05, if (st == Stance.DL) 0.45f else 0.4f), v(-0.3, 0.2, -1), world = true)
            val rest = Arm(v(0.3, 0.2, 0.3), v(0.3, -1, 0), world = true)
            Fr(l = g(0.19, 0.0), r = g(-0.19, -0.32), hipY = if (st == Stance.OL) 0.5f else 0.53f, pitch = if (st == Stance.OL) 78f else 84f,
                back = 0.05f, neck = -55f, arms = Arms(rest, hand), effort = 0.3f)
        } else {
            Fr(l = g(0.14, 0.05), r = g(-0.14, -0.45), hipY = 0.8f, pitch = 34f, back = 0.0f, neck = -22f,
                arms = Arms(Arm(v(0.18, -0.38, 0.0), POLE_L), Arm(v(-0.18, -0.3, 0.2), POLE_L.mirrorX())), effort = 0.3f)
        }
    }

    private fun stanceStart(st: Stance) = motion(View.LADO) {
        val s0 = stanceFr(st)
        val p = Path(s0.l, s0.r, 0f, s0)
        p.pose(0.4f, hold = 0.7f)
        when (st) {
            Stance.OL -> {
                // Passo curto e potente; tronco sobe, quadril baixo, mãos ao peito.
                p.base = Fr(l = p.l, r = p.r, hipY = 0.7f, pitch = 34f, back = 0.02f, arms = HANDS_IN, effort = 1f)
                p.step(Side.R, g(-0.19, -0.12), 0.22f, lift = 0.05f, swing = 0f) { copy(pitch = 44f, hipY = 0.64f) }
                p.step(Side.L, g(0.19, 0.2), 0.22f, lift = 0.05f, swing = 0f)
                p.pose(0.4f, hold = 0.4f) { copy(arms = sym(v(0.1, -0.16, 0.5), v(0.4, -1, -0.2))) }
            }
            else -> {
                val len = if (st == Stance.WR) 0.55f else 0.5f
                p.base = RUN.copy(pitch = if (st == Stance.WR) 32f else 42f, hipY = 0.74f, back = -0.05f, effort = 1f)
                p.run(1, len, 0.22f, first = Side.R) { copy(pitch = pitch + 4f, hipY = 0.7f) }
                p.run(1, len + 0.1f, 0.22f) { copy(pitch = 36f, hipY = 0.76f) }
                p.run(1, len + 0.2f, 0.22f) { copy(pitch = 28f, hipY = 0.8f) }
                p.run(1, len + 0.25f, 0.22f) { copy(pitch = 22f, hipY = 0.84f) }
                if (st == Stance.SPRINT) p.run(2, 0.8f, 0.22f) { copy(pitch = 14f, hipY = 0.86f) }
            }
        }
        p.emit(this)
        restart()
        hidden += View.CIMA
    }

    // =====================================================================================
    // Mãos: punch, drive block, rip/swim, release
    // =====================================================================================

    private val LINE = Fr(l = g(0.2, 0.0), r = g(-0.2, -0.12), hipY = 0.74f, pitch = 28f, back = 0.06f, neck = -26f, arms = HANDS_IN, effort = 0.5f)
    private val PUNCHED = sym(v(0.1, -0.16, 0.54), v(0.4, -1, -0.2))

    private fun punch(bag: Boolean) = motion(View.LADO) {
        if (bag) prop(static(heavyBag(0f, 0.95f)))
        val p = Path(LINE.l, LINE.r, 0f, LINE)
        p.pose(0.3f, hold = 0.4f)
        val hit = if (bag) Arms(Arm(v(0.1, 1.15, 0.78), v(0.4, -1, -0.2), world = true), Arm(v(-0.1, 1.15, 0.78), v(-0.4, -1, -0.2), world = true)) else PUNCHED
        p.step(Side.L, g(0.2, 0.2), 0.2f, lift = 0.05f, swing = 0f) { copy(arms = hit, effort = 1f, hipY = 0.72f, ease = Ease.OUT) }
        p.pose(0.12f, hold = 0.1f) { copy(arms = hit, effort = 1f) }
        p.step(Side.R, g(-0.2, 0.05), 0.2f, lift = 0.05f, swing = 0f) { copy(arms = hit, effort = 1f) }
        p.step(Side.L, g(0.2, 0.3), 0.2f, lift = 0.05f, swing = 0f) { copy(arms = hit, effort = 1f) }
        p.pose(0.45f, hold = 0.2f) { copy(effort = 0.3f) }
        p.emit(this)
        restart()
        hidden += View.CIMA
    }

    /** Pass set (tackle direito): kick do pé direito para trás e para fora, slide do esquerdo; termina com punch. */
    private fun kickSlide(cones: Boolean) = motion(View.DESTAQUE) {
        if (cones) prop(cones(-0.5 to 0.1, -1.4 to -1.3))
        val b = LINE.copy(l = g(0.22, 0.05), r = g(-0.22, -0.1), yaw = -15f, pitch = 22f, hipY = 0.76f)
        val p = Path(b.l, b.r, -15f, b)
        p.pose(0.3f, hold = 0.4f) { copy(effort = 0.3f) }
        val d = v(-0.35, 0, -0.55).norm()
        repeat(3) {
            p.step(Side.R, p.r + d * 0.36f, 0.2f, lift = 0.05f, swing = 0f) { copy(effort = 0.9f) }
            p.step(Side.L, p.l + d * 0.36f, 0.22f, lift = 0.03f, swing = 0f) { copy(effort = 0.8f) }
        }
        p.pose(0.16f, hold = 0.2f) { copy(arms = PUNCHED, effort = 1f, ease = Ease.OUT) }
        p.pose(0.35f, hold = 0.2f) { copy(effort = 0.4f) }
        p.emit(this)
        restart()
        hidden += View.CIMA
    }

    private fun olDriveBlock() = motion(View.LADO) {
        prop(static(heavyBag(0f, 0.95f)))
        val s0 = stanceFr(Stance.OL)
        val p = Path(s0.l, s0.r, 0f, s0)
        p.pose(0.35f, hold = 0.6f)
        val hit = Arms(Arm(v(0.1, 1.1, 0.78), v(0.4, -1, -0.2), world = true), Arm(v(-0.1, 1.1, 0.78), v(-0.4, -1, -0.2), world = true))
        p.base = Fr(l = p.l, r = p.r, hipY = 0.66f, pitch = 44f, back = 0.02f, arms = HANDS_IN, effort = 1f, neck = -30f)
        p.step(Side.L, g(0.19, 0.12), 0.22f, lift = 0.05f, swing = 0f)
        p.step(Side.R, g(-0.19, 0.08), 0.22f, lift = 0.05f, swing = 0f) { copy(arms = hit, hipY = 0.7f, pitch = 36f, ease = Ease.OUT) }
        p.base = p.base.copy(arms = hit, hipY = 0.74f, pitch = 34f)
        p.step(Side.L, g(0.19, 0.3), 0.18f, lift = 0.05f, swing = 0f)
        p.step(Side.R, g(-0.19, 0.24), 0.18f, lift = 0.05f, swing = 0f)
        p.pose(0.5f, hold = 0.2f) { copy(effort = 0.5f) }
        p.emit(this)
        restart()
        hidden += View.CIMA
    }

    private fun olMedBall() = motion(View.LADO) {
        prop(static(*wallFrame(0.8f, 2.2f, 1.6f).toTypedArray()))
        prop(Prop { s ->
            val m = (s.hand(Side.L) + s.hand(Side.R)) * 0.5f
            val d = (m - s.neck).len()
            val f = smooth((d - 0.5f) / 0.08f)
            listOf(sphere(lerp(m + s.chestRot.apply(V3.FWD) * 0.08f, v(0, s.neck.y - 0.1f, 1.45), f), 0.12f, Palette.BALL))
        })
        val base = LINE.copy(l = g(0.22, 0.0), r = g(-0.22, -0.05))
        val chest = sym(v(0.11, -0.2, 0.18), v(0.6, -1, -0.2))
        val push = sym(v(0.1, -0.16, 0.55), v(0.4, -1, -0.2))
        val follow = sym(v(0.1, -0.14, 0.58), v(0.4, -1, -0.2))
        fun k(a: Arms, pitch: Float = 28f) = base.copy(arms = a, pitch = pitch).pose()
        repeat(2) {
            key(k(chest), hold = 0.15f, move = 0.2f, effort = 0.6f)
            key(k(push, 32f), hold = 0f, move = 0.35f, effort = 1f, ease = Ease.OUT)
            key(k(follow, 32f), hold = 0.05f, move = 0.35f, effort = 0.5f, ease = Ease.IN)
            key(k(push, 30f), hold = 0f, move = 0.25f, effort = 0.6f, ease = Ease.OUT)
        }
        hidden += View.CIMA
    }

    /** Swim (braço direito por cima) para a direita e rip (braço direito de baixo para cima) para a esquerda. */
    private fun ripSwim(bag: Boolean) = motion(View.DESTAQUE) {
        if (bag) prop(static(heavyBag(0f, 0.75f)))
        val b = LINE.copy(l = g(0.2, 0.0), r = g(-0.2, 0.0), pitch = 24f)
        val p = Path(b.l, b.r, 0f, b)
        p.pose(0.3f, hold = 0.3f)
        // Swim para a direita: a mão esquerda afasta (club), o braço direito passa por cima.
        val club = Arms(Arm(v(-0.05, -0.12, 0.5), v(0.5, -1, 0)), Arm(v(-0.2, -0.25, 0.25), v(-0.6, -1, -0.2)))
        val over = Arms(Arm(v(0.0, -0.25, 0.4), v(0.5, -1, 0)), Arm(v(-0.12, 0.45, 0.22), v(-1, 0.2, -0.4)))
        val through = Arms(Arm(v(0.15, -0.35, 0.2), v(0.5, -1, -0.3)), Arm(v(-0.2, -0.35, 0.35), v(-0.6, 0.3, -1)))
        p.step(Side.R, g(-0.45, 0.2), 0.22f, lift = 0.06f, swing = 0f, yawTo = -15f) { copy(arms = club, effort = 1f) }
        p.pose(0.2f) { copy(arms = over, effort = 1f, yaw = -25f, twist = -10f) }
        p.step(Side.L, g(-0.2, 0.6), 0.24f, lift = 0.06f, swing = 0f, yawTo = -10f) { copy(arms = through, effort = 1f, twist = 10f) }
        p.pose(0.4f, hold = 0.2f) { copy(effort = 0.3f) }
        // Rip para a esquerda: braço direito sobe rente ao corpo, de baixo para cima.
        val low = Arms(Arm(v(0.2, -0.3, 0.25), v(0.6, -1, -0.2)), Arm(v(-0.12, -0.52, 0.08), v(-0.3, 0.2, -1)))
        val rip = Arms(Arm(v(0.2, -0.38, 0.05), v(0.6, -1, -0.2)), Arm(v(-0.02, 0.2, 0.28), v(-0.6, -1, -0.2)))
        p.step(Side.L, g(0.15, 0.85), 0.22f, lift = 0.06f, swing = 0f, yawTo = 15f) { copy(arms = low, effort = 1f, hipY = 0.7f, pitch = 30f) }
        p.pose(0.2f) { copy(arms = rip, effort = 1f, yaw = 25f, twist = 10f, ease = Ease.OUT) }
        p.step(Side.R, g(0.15, 1.2), 0.24f, lift = 0.06f, swing = 0f, yawTo = 10f) { copy(arms = rip, effort = 1f) }
        p.pose(0.4f, hold = 0.2f) { copy(effort = 0.3f) }
        p.emit(this)
        restart()
        hidden += View.CIMA
    }

    private fun wrRelease() = motion(View.DESTAQUE) {
        val s0 = stanceFr(Stance.WR)
        val p = Path(s0.l, s0.r, 0f, s0.copy(arms = READY))
        p.pose(0.3f, hold = 0.4f)
        // Jab step para a esquerda, depois swim com o braço direito e saída para a direita.
        p.step(Side.L, g(0.35, 0.2), 0.2f, lift = 0.05f, swing = 0f) { copy(effort = 0.8f, hipY = 0.78f) }
        val club = Arms(Arm(v(-0.05, -0.12, 0.5), v(0.5, -1, 0)), Arm(v(-0.2, -0.25, 0.25), v(-0.6, -1, -0.2)))
        val over = Arms(Arm(v(0.0, -0.25, 0.4), v(0.5, -1, 0)), Arm(v(-0.12, 0.45, 0.22), v(-1, 0.2, -0.4)))
        p.step(Side.R, g(-0.35, 0.35), 0.22f, lift = 0.06f, swing = 0f, yawTo = -20f) { copy(arms = club, effort = 1f, hipY = 0.76f) }
        p.pose(0.18f) { copy(arms = over, effort = 1f, twist = -10f) }
        p.base = RUN.copy(pitch = 24f, hipY = 0.8f)
        p.run(3, 0.6f, 0.24f, dirYaw = -10f, first = Side.L)
        p.emit(this)
        restart()
        hidden += View.CIMA
    }

    // =====================================================================================
    // Pegadas na parede
    // =====================================================================================

    private fun wallCatch(high: Boolean) = motion(View.LADO) {
        prop(static(*wallFrame(0.9f, if (high) 2.8f else 2.2f, 2.2f).toTypedArray()))
        prop(flyingFootball(if (high) 0.55f else 0.5f, if (high) 0.6f else 0.56f) { s -> v(0, if (high) 2.0f else 1.35f, 2.1f) })
        val base = Fr(l = g(0.15, 0.0), r = g(-0.15, 0.0), hipY = 0.86f, pitch = 8f, back = 0.02f, neck = -8f)
        val chest = sym(v(0.06, -0.2, 0.22), v(0.8, -0.6, -0.2))
        val throwA = if (high) sym(v(0.06, 0.25, 0.5), v(0.8, -0.4, -0.3)) else sym(v(0.06, -0.1, 0.56), v(0.8, -0.6, -0.2))
        val catchA = if (high) sym(v(0.07, 0.5, 0.34), v(0.9, -0.3, -0.4)) else sym(v(0.07, 0.0, 0.5), v(0.9, -0.5, -0.3))
        val tuck = Arms(Arm(v(0.02, -0.26, 0.2), v(0.9, -0.6, -0.2)), Arm(v(-0.12, -0.3, 0.14), v(-1, -0.6, -0.5)))
        fun k(a: Arms, hip: Float = 0.86f, toe: Float = 0f, pitch: Float = 8f, neck: Float = -8f) = base.copy(arms = a, hipY = hip, lToe = toe, rToe = toe, pitch = pitch, neck = neck).pose()
        key(k(chest, 0.82f), hold = 0.2f, move = 0.25f, effort = 0.4f)
        key(k(throwA), hold = 0f, move = 0.4f, effort = 1f, ease = Ease.OUT)
        key(k(throwA), hold = 0.05f, move = 0.35f, effort = 0.5f)
        if (high) {
            // Sobe na ponta dos pés/pequeno salto e pega no alto; aterrissa e protege.
            key(k(catchA, 0.92f, 0.6f, 2f, -32f), hold = 0.12f, move = 0.3f, effort = 1f)
            key(k(tuck, 0.78f, 0f, 16f), hold = 0.35f, move = 0.4f, effort = 0.7f)
        } else {
            key(k(catchA, 0.84f, 0f, 8f, -4f), hold = 0.1f, move = 0.25f, effort = 1f)
            key(k(tuck, 0.84f), hold = 0.3f, move = 0.35f, effort = 0.6f)
        }
        hidden += View.CIMA
    }

    // =====================================================================================
    // Chute, punt e balanço de perna
    // =====================================================================================

    private fun kick(ball: Boolean) = motion(View.LADO) {
        // Destro: a bola fica em (0, 0, 0.9); aproximação de 3 passos vindo de trás e da esquerda.
        val spot = v(0, 0.13, 0.9)
        if (ball) {
            prop(Prop { s ->
                val foot = s.leg(Side.R).tip
                if (foot.z < spot.z + 0.05f || foot.y < 0.2f) listOf(football(spot, v(0, 1, -0.25))) else emptyList()
            })
        } else prop(static(box(v(-0.06, 0, 0.84), v(0.06, 0.01, 0.96), ORANGE)))
        if (ball) prop(static(box(v(-0.04, 0, 0.86), v(0.04, 0.03, 0.94), ORANGE)))
        val base = Fr(l = g(0.75, -0.85), r = g(0.55, -1.15), yaw = -30f, hipY = 0.9f, pitch = 10f, back = 0.02f, neck = -22f, effort = 0.5f,
            arms = Arms(Arm(v(0.25, -0.45, 0.05), POLE_L), Arm(v(-0.25, -0.45, 0.05), POLE_L.mirrorX())))
        val p = Path(base.l, base.r, -30f, base)
        p.pose(0.3f, hold = 0.5f)
        p.step(Side.R, g(0.5, -0.5), 0.3f, lift = 0.08f, swing = 0f)
        // Passo longo e plantar o pé esquerdo ao lado da bola.
        p.step(Side.L, g(0.2, 0.88), 0.32f, lift = 0.12f, swing = 0f, yawTo = -10f) {
            copy(arms = Arms(Arm(v(0.5, -0.1, 0.1), POLE_L), Arm(v(-0.3, -0.4, -0.2), POLE_L.mirrorX())), effort = 0.8f, hipY = 0.86f)
        }
        val open = Arms(Arm(v(0.55, -0.05, 0.05), POLE_L), Arm(v(-0.3, -0.35, 0.25), POLE_L.mirrorX()))
        // Perna direita: atrás (carga), passa pela bola e segue alta para o alvo.
        val swingPts = listOf(v(0.05, 0.55, 0.2) to 0.14f, v(0.02, 0.16, 0.9) to 0.1f, v(0.04, 0.75, 1.45) to 0.14f, v(0.04, 1.05, 1.35) to 0.3f)
        p.pose(0.14f) { copy(r = v(0.0, 0.45, 0.1), rToe = 0.8f, arms = open, yaw = -5f, hipY = 0.84f, pitch = 6f, lYaw = -10f, effort = 1f) }
        for ((pt, dt) in swingPts) p.pose(dt) { copy(r = pt, rToe = 0.9f, arms = open, yaw = 0f, hipY = 0.86f, pitch = if (pt.y > 0.6f) -6f else 4f, lToe = if (pt.y > 0.9f) 0.4f else 0f, lYaw = -10f, effort = 1f) }
        p.r = g(0.0, 1.2)
        p.pose(0.4f, hold = 0.3f) { copy(yaw = 0f, pitch = 8f, effort = 0.3f) }
        p.emit(this)
        restart()
        hidden += View.CIMA
    }

    private fun punt() = motion(View.LADO) {
        prop(qbBall(alwaysInHands = false))
        val hold = sym(v(0.05, -0.42, 0.32), v(0.8, -0.6, -0.2))
        val open = Arms(Arm(v(0.5, -0.15, 0.2), POLE_L), Arm(v(-0.45, -0.2, 0.15), POLE_L.mirrorX()))
        val base = Fr(l = g(0.12, -0.3), r = g(-0.12, -0.55), hipY = 0.88f, pitch = 12f, back = 0.02f, neck = -20f, arms = hold, effort = 0.4f)
        val p = Path(base.l, base.r, 0f, base)
        p.pose(0.3f, hold = 0.5f)
        p.step(Side.R, g(-0.12, -0.15), 0.3f, lift = 0.07f, swing = 0f)
        p.step(Side.L, g(0.12, 0.45), 0.32f, lift = 0.09f, swing = 0f) { copy(effort = 0.6f) }
        // Solta a bola (mãos se separam) e a perna direita sobe esticada.
        val legs = listOf(v(-0.1, 0.4, 0.15) to 0.12f, v(-0.08, 0.6, 0.75) to 0.12f, v(-0.08, 1.2, 0.95) to 0.14f, v(-0.08, 1.35, 0.8) to 0.3f)
        p.pose(0.12f) { copy(arms = open, r = v(-0.12, 0.3, -0.2), rToe = 0.7f, effort = 0.9f) }
        for ((pt, dt) in legs) p.pose(dt) { copy(arms = open, r = pt, rToe = 0.9f, pitch = if (pt.y > 0.9f) -8f else 6f, lToe = if (pt.y > 1.1f) 0.5f else 0f, effort = 1f) }
        p.r = g(-0.12, 0.85)
        p.pose(0.4f, hold = 0.3f) { copy(arms = open, effort = 0.3f) }
        p.emit(this)
        restart()
        prop(Prop { s -> // bola caindo entre a soltura e o contato
            val hl = s.hand(Side.L); val hr = s.hand(Side.R)
            val foot = s.leg(Side.R).tip
            val sep = (hl - hr).len()
            if (sep > 0.2f && sep < 0.9f && foot.z < 0.5f) listOf(football(v(-0.1, (s.pelvis.y * 0.9f).coerceAtLeast(0.3f), 0.55), v(0, -0.5, 1))) else emptyList()
        })
        hidden += View.CIMA
    }

    private fun legSwings() = motion(View.FRENTE) {
        // Parede à esquerda; mão esquerda apoiada; perna direita balança para a frente e para trás.
        prop(static(box(v(0.62, 0, -0.6), v(0.66, 2.2, 0.6), 0x6626323C)))
        val hand = Arm(v(0.6, 1.4, 0.05), v(0.2, -1, -0.5), world = true)
        val free = Arm(v(-0.2, -0.3, 0.1), POLE_L.mirrorX())
        val base = Fr(l = g(0.12, 0.0), r = g(-0.12, 0.0), hipY = 0.93f, pitch = 0f, back = 0f, neck = 0f, arms = Arms(hand, free), effort = 0.6f)
        fun k(r: V3, pitch: Float, toe: Float) = base.copy(r = r, pitch = pitch, rToe = toe).pose()
        repeat(2) {
            key(k(v(-0.12, 0.35, -0.55), 6f, 0.7f), hold = 0.05f, move = 0.35f, effort = 0.6f, ease = Ease.IN_OUT)
            key(k(v(-0.12, 0.15, 0.0), 0f, 0.4f), hold = 0f, move = 0.35f, effort = 0.8f, ease = Ease.LINEAR)
            key(k(v(-0.12, 0.7, 0.65), -6f, 0.5f), hold = 0.05f, move = 0.35f, effort = 1f, ease = Ease.IN_OUT)
            key(k(v(-0.12, 0.15, 0.0), 0f, 0.4f), hold = 0f, move = 0.35f, effort = 0.8f, ease = Ease.LINEAR)
        }
        yawOffset = -60f
        hidden += View.CIMA
    }

    // =====================================================================================
    // Quadrupedia
    // =====================================================================================

    private val PLANK_TOE = v(0, -0.75, 0.66).norm()

    private fun bearCrawl() = motion(View.LADO) {
        var root = v(0, 0.53, 0.0)
        var hl = v(0.2, 0.03, 0.52); var hr = v(-0.2, 0.03, 0.52)
        var fl = v(0.12, 0.13, -0.4); var fr = v(-0.12, 0.13, -0.4)
        fun pose(root: V3, hl: V3, hr: V3, fl: V3, fr: V3): Pose {
            val p = Pose(root = root, pitch = 90f, neckFlex = -45f)
                .copy(legL = Ik(fl, Frame.WORLD, v(0.1, -1, 0.5), PLANK_TOE), legR = Ik(fr, Frame.WORLD, v(-0.1, -1, 0.5), PLANK_TOE))
            val sk = Rig.solve(p)
            return p.copy(armL = Ik(toChest(sk, hl), Frame.CHEST, v(0.3, 0, -1), V3.FWD), armR = Ik(toChest(sk, hr), Frame.CHEST, v(-0.3, 0, -1), V3.FWD))
        }
        val step = 0.22f; val lift = 0.07f
        repeat(6) { i ->
            val a = i % 2 == 0
            val d = v(0, 0, step)
            fun mv(p: V3, on: Boolean, half: Boolean) = if (!on) p else if (half) p + d * 0.5f + v(0, lift, 0) else p + d
            key(pose(root, hl, hr, fl, fr), hold = 0.02f, move = 0.22f, effort = 0.9f)
            key(pose(root + d * 0.25f, mv(hl, !a, true), mv(hr, a, true), mv(fl, a, true), mv(fr, !a, true)), hold = 0f, move = 0.22f, effort = 0.9f)
            root += d * 0.5f; hl = mv(hl, !a, false); hr = mv(hr, a, false); fl = mv(fl, a, false); fr = mv(fr, !a, false)
        }
        key(pose(root, hl, hr, fl, fr), hold = 0.3f, move = 0.04f, effort = 0.6f)
        hidden += View.CIMA
    }
}
