package br.com.rumoaos5km.motion.library

import br.com.rumoaos5km.kmp.Math
import br.com.rumoaos5km.motion.Body
import br.com.rumoaos5km.motion.Ease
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
import br.com.rumoaos5km.motion.deg
import br.com.rumoaos5km.motion.rad
import br.com.rumoaos5km.motion.static
import br.com.rumoaos5km.motion.tiltedBox
import br.com.rumoaos5km.motion.disc
import br.com.rumoaos5km.motion.sphere
import br.com.rumoaos5km.motion.v
import kotlin.math.abs
import kotlin.math.atan2

/** Animações do grupo Core. Lista de ids: android/tools/motion-preview/grupos/Core.txt */
object Core : MotionGroup {
    override val name = "Core"
    override val motions: Map<String, () -> Motion> = mapOf(
        "prancha-frontal" to ::pranchaFrontal,
        "prancha-com-anilha" to ::pranchaComAnilha,
        "prancha-mao-estendida" to ::pranchaMaoEstendida,
        "prancha-lateral" to ::pranchaLateral,
        "prancha-lateral-elevacao-quadril" to ::pranchaLateralElevacaoQuadril,
        "prancha-lateral-halter" to ::pranchaLateralHalter,
        "prancha-toque-ombro" to ::pranchaToqueOmbro,
        "prancha-bola-suica" to ::pranchaBolaSuica,
        "stir-the-pot-bola-suica" to ::stirThePot,
        "prancha-elevacao-perna" to ::pranchaElevacaoPerna,
        "abdominal-supra" to ::abdominalSupra,
        "abdominal-com-anilha" to ::abdominalComAnilha,
        "abdominal-pes-no-banco" to ::abdominalPesNoBanco,
        "abdominal-obliquo-cruzado" to ::abdominalObliquoCruzado,
        "abdominal-bicicleta" to ::abdominalBicicleta,
        "abdominal-remador" to ::abdominalRemador,
        "abdominal-canivete" to ::abdominalCanivete,
        "abdominal-sit-up-medicine-ball" to ::abdominalSitUpMedicineBall,
        "abdominal-infra" to ::abdominalInfra,
        "elevacao-pernas-deitado" to ::elevacaoPernasDeitado,
        "dead-bug-halter" to ::deadBugHalter,
        "abdominal-declinado" to ::abdominalDeclinado,
        "abdominal-declinado-anilha" to ::abdominalDeclinadoAnilha,
        "abdominal-infra-banco-declinado" to ::abdominalInfraBancoDeclinado,
        "elevacao-pernas-banco" to ::elevacaoPernasBanco,
        "abdominal-maquina" to ::abdominalMaquina,
        "abdominal-bola-suica" to ::abdominalBolaSuica,
        "flexao-lateral-banco-romano" to ::flexaoLateralBancoRomano,
        "abdominal-polia-ajoelhado" to ::abdominalPoliaAjoelhado,
        "abdominal-polia-em-pe" to ::abdominalPoliaEmPe,
        "flexao-lateral-halter" to ::flexaoLateralHalter,
        "lenhador-polia-alta" to ::lenhadorPoliaAlta,
        "lenhador-polia-baixa" to ::lenhadorPoliaBaixa,
        "pallof-press" to ::pallofPress,
        "pallof-isometrico" to ::pallofIsometrico,
        "pallof-press-elastico" to ::pallofPressElastico,
        "elevacao-joelhos-obliqua-suspenso" to ::elevacaoJoelhosObliquaSuspenso,
        "elevacao-joelhos-paralelas" to ::elevacaoJoelhosParalelas,
        "rotacao-russa-anilha" to ::rotacaoRussaAnilha,
        "rotacao-russa-medicine-ball" to ::rotacaoRussaMedicineBall,
        "roda-abdominal-ajoelhado" to ::rodaAbdominalAjoelhado,
        "roda-abdominal-em-pe" to ::rodaAbdominalEmPe,
        "rollout-bola-suica" to ::rolloutBolaSuica,
        "rollout-barra" to ::rolloutBarra,
    )

    // =====================================================================================
    // Ajudantes gerais
    // =====================================================================================

    private const val BALL_COLOR = 0xFF3A6E8F.toInt()

    private fun shMid(s: Skeleton) = (s.arm(Side.L).root + s.arm(Side.R).root) * 0.5f
    private fun ankMid(s: Skeleton) = (s.leg(Side.L).end + s.leg(Side.R).end) * 0.5f

    /** Resolve A·x = b (Gauss com pivô parcial). */
    private fun linSolve(a: Array<FloatArray>, b: FloatArray): FloatArray {
        val n = b.size
        val m = Array(n) { i -> DoubleArray(n + 1) { j -> if (j < n) a[i][j].toDouble() else b[i].toDouble() } }
        for (c in 0 until n) {
            var p = c
            for (r in c + 1 until n) if (abs(m[r][c]) > abs(m[p][c])) p = r
            val t = m[c]; m[c] = m[p]; m[p] = t
            if (abs(m[c][c]) < 1e-12) continue
            for (r in 0 until n) if (r != c) {
                val f = m[r][c] / m[c][c]
                for (k in c..n) m[r][k] -= f * m[c][k]
            }
        }
        return FloatArray(n) { i -> if (abs(m[i][i]) < 1e-12) 0f else (m[i][n] / m[i][i]).toFloat() }
    }

    /**
     * Ajusta parâmetros livres da pose (Newton com derivada numérica) até zerar as restrições.
     * Usado para encaixar o corpo em apoios fixos (ombro sobre o cotovelo, pés no chão...).
     */
    private fun fit(x0: FloatArray, build: (FloatArray) -> Pose, err: (Skeleton) -> FloatArray): Pose {
        val x = x0.copyOf()
        val n = x.size
        repeat(40) {
            val e0 = err(Rig.solve(build(x)))
            if (e0.maxOf { abs(it) } < 1e-4f) return build(x)
            val jac = Array(n) { FloatArray(n) }
            for (j in 0 until n) {
                val h = 0.02f
                val xp = x.copyOf(); xp[j] += h
                val e = err(Rig.solve(build(xp)))
                for (i in 0 until n) jac[i][j] = (e[i] - e0[i]) / h
            }
            val dx = linSolve(jac, FloatArray(n) { -e0[it] })
            for (j in 0 until n) x[j] += dx[j].coerceIn(-10f, 10f)
        }
        return build(x)
    }

    /** Troca as pernas por IK no mundo, presas onde os tornozelos estão agora (pés não deslizam). */
    private fun Pose.feetFixed(pole: V3): Pose {
        val s = Rig.solve(this)
        val l = s.leg(Side.L); val r = s.leg(Side.R)
        return copy(
            legL = Ik(l.end, Frame.WORLD, pole, end = l.endDir),
            legR = Ik(r.end, Frame.WORLD, pole.mirrorX(), end = r.endDir),
        )
    }

    // =====================================================================================
    // Pranchas de bruços (cabeça para +z)
    // =====================================================================================

    /** Corpo reto de bruços com o meio dos ombros em (0, shY, shZ) e os tornozelos na altura ankY. */
    private fun proneLine(shY: Float, ankY: Float, shZ: Float = 0f, legOut: Float = 0f): Pose = fit(
        floatArrayOf(80f, 0.35f, shZ - 0.5f),
        { x -> Pose(root = v(0, x[1], x[2]), pitch = x[0]).both(leg = fk(D.dir(legOut, 90), 0f)) },
        { s -> floatArrayOf(shMid(s).y - shY, shMid(s).z - shZ, ankMid(s).y - ankY) },
    )

    /** Mesma prancha com o quadril [drop] metros mais baixo (ombros e pés parados). Pés devem estar fixos. */
    private fun proneSag(top: Pose, drop: Float): Pose {
        val s0 = Rig.solve(top)
        val sh = shMid(s0)
        val ank = ankMid(s0)
        // O quadril desce perpendicular à linha tornozelo-quadril (a distância até os pés quase não muda).
        val u = (top.root - ank).norm()
        val down = v(0, -u.z, u.y)
        return fit(
            floatArrayOf(0f, 0f),
            { x ->
                val root = top.root + down * drop + u * x[0]
                val d = root - ank
                top.copy(root = root, pitch = deg(atan2(d.z, d.y)), flex = x[1])
            },
            { s -> floatArrayOf(shMid(s).y - sh.y, shMid(s).z - sh.z) },
        )
    }

    /** Braço esquerdo apoiado no antebraço: cotovelo em (ex, chão, ez), antebraço para a frente e um pouco para dentro. */
    private fun forearmOnFloor(ex: Float, ez: Float, inward: Float = 0.25f, y: Float = 0.045f): Ik {
        val f = v(-inward, 0, 1).norm()
        val t = v(ex, y, ez) + f * (Body.FOREARM + Body.GRIP)
        return Ik(t, Frame.WORLD, pole = v(0.1, -1, -0.25), end = f)
    }

    /** Prancha sobre os antebraços pronta (pés presos). */
    private fun forearmPlank(): Pose {
        val shY = 0.045f + Body.UPPER_ARM
        val p = proneLine(shY, 0.19f).both(arm = forearmOnFloor(0.17f, 0f))
        return p.feetFixed(v(0, -1, 0))
    }

    fun pranchaFrontal() = motion(View.LADO) {
        val top = forearmPlank()
        val low = proneSag(top, 0.09f)
        hold(low, top, seconds = 3f, enter = 1.3f)
    }

    fun pranchaComAnilha() = motion(View.LADO) {
        val top = forearmPlank()
        val low = proneSag(top, 0.08f)
        // Anilha deitada sobre a parte alta das costas (entre as escápulas, longe da lombar).
        prop(Prop { s ->
            val back = s.chestRot.apply(V3.BACK)
            val c = s.neck + s.chestRot.apply(v(0, -0.15, -0.13))
            listOf(disc(c, back, 0.2f, 0.045f, Palette.PLATE_RIM, seeThrough = false), disc(c + back * 0.02f, back, 0.05f, 0.02f, Palette.DARK_METAL, seeThrough = false))
        })
        hold(low, top, seconds = 3f, enter = 1.3f)
    }

    /** Prancha alta: mãos embaixo dos ombros, braços estendidos. */
    private fun highPlank(legOut: Float = 0f, handX: Float = 0.2f): Pose {
        val p = proneLine(0.575f, 0.19f, legOut = legOut)
        return p.both(arm = ik(handX, 0.03, 0.075, pole = v(0.4, 0, -1), end = V3.FWD)).feetFixed(v(0, -1, 0))
    }

    fun pranchaMaoEstendida() = motion(View.LADO) {
        val top = highPlank()
        val low = proneSag(top, 0.09f).copy(protractL = -0.2f, protractR = -0.2f)
        hold(low, top.copy(protractL = 0.35f, protractR = 0.35f), seconds = 3f, enter = 1.3f)
    }

    fun pranchaToqueOmbro() = motion(View.DESTAQUE) {
        val base = highPlank(legOut = 5f)
        val s = Rig.solve(base)
        // Mão esquerda sai do chão e toca a frente do ombro direito; o quadril não se mexe.
        val shR = s.arm(Side.R).root
        val touch = base.copy(roll = -1.5f, twist = 2f)
            .side(Side.L, arm = ik(shR.x + 0.03f, shR.y + 0.02f, shR.z + 0.09f, pole = v(0.5, -1, -0.3), end = v(-0.6, 0.3, 0.6)))
        val mid = base.side(Side.L, arm = ik(0.1, 0.22, 0.12, pole = v(0.5, -1, -0.3), end = v(-0.4, 0.2, 0.8)))
        key(base, hold = 0.25f, move = 0.35f, effort = 0.7f)
        key(mid, hold = 0f, move = 0.35f, effort = 0.85f, ease = Ease.LINEAR)
        key(touch, hold = 0.3f, move = 0.35f, effort = 1f)
        key(mid, hold = 0f, move = 0.35f, effort = 0.85f, ease = Ease.LINEAR)
        key(base, hold = 0.25f, move = 0.35f, effort = 0.7f)
        key(mid.mirrored(), hold = 0f, move = 0.35f, effort = 0.85f, ease = Ease.LINEAR)
        key(touch.mirrored(), hold = 0.3f, move = 0.35f, effort = 1f)
        key(mid.mirrored(), hold = 0f, move = 0.35f, effort = 0.85f, ease = Ease.LINEAR)
    }

    fun pranchaElevacaoPerna() = motion(View.LADO) {
        val top = forearmPlank()
        val s = Rig.solve(top)
        val l = s.leg(Side.L)
        val rel = Rot.x(14f).apply(l.end - l.root)
        val lift = top.copy(legL = Ik(l.root + rel, Frame.WORLD, v(0, -1, 0), end = Rot.x(14f).apply(l.endDir)))
        alternate(top, lift, toA = 0.9f, back = 0.9f, holdA = 1.6f, holdNeutral = 0.4f)
    }

    // ------------------------------------------------------------------ Bola suíça

    private fun ballPlank(handOffset: V3 = V3.ZERO): Pose {
        val shY = 0.66f + Body.UPPER_ARM
        val p = proneLine(shY, 0.19f, shZ = 0.2f, legOut = 4f)
        return p.both(arm = Ik(v(0.035, 0.665, 0.48) + handOffset, Frame.WORLD, pole = v(0.4, -1, -0.3), end = v(-0.35, 0, 1).norm()))
            .feetFixed(v(0, -1, 0))
    }

    /** Bola sob os antebraços (acompanha as mãos quando a bola rola). */
    private fun ballUnderForearms(dz: Float = 0.08f) = Prop { s ->
        val hands = (s.hand(Side.L) + s.hand(Side.R)) * 0.5f
        val elbows = (s.arm(Side.L).mid + s.arm(Side.R).mid) * 0.5f
        val c = (hands + elbows) * 0.5f
        listOf(sphere(v(c.x, 0.32, c.z + dz - 0.03f), 0.32f, BALL_COLOR))
    }

    fun pranchaBolaSuica() = motion(View.LADO) {
        val top = ballPlank()
        val low = proneSag(top, 0.09f)
        prop(ballUnderForearms())
        hold(low, top, seconds = 3f, enter = 1.3f)
    }

    fun stirThePot() = motion(View.DESTAQUE) {
        val base = ballPlank()
        val r = 0.07f
        val pts = (0 until 8).map { i ->
            val a = Math.toRadians(i * 45.0)
            v(r * kotlin.math.sin(a), 0, r * kotlin.math.cos(a))
        }
        prop(ballUnderForearms())
        val poses = pts.map { o ->
            val s = Rig.solve(base)
            val hl = s.hand(Side.L) + o; val hr = s.hand(Side.R) + o
            base.copy(
                armL = (base.armL as Ik).copy(target = hl),
                armR = (base.armR as Ik).copy(target = hr),
            )
        }
        // Uma volta num sentido e depois uma no outro.
        val back = listOf(poses[0]) + poses.drop(1).reversed()
        cycle(*(poses + back).toTypedArray(), each = 0.26f, effort = 1f, ease = Ease.LINEAR)
    }

    // =====================================================================================
    // Prancha lateral (apoio no antebraço direito; corpo ao longo de x, cabeça para -x, olhando +z)
    // =====================================================================================

    private const val SIDE_SH_X = -0.5f

    /** Prancha lateral reta. [leftArm] = braço de cima. */
    private fun sidePlankTop(leftArm: br.com.rumoaos5km.motion.Limb): Pose {
        val shY = 0.045f + Body.UPPER_ARM
        val p = fit(
            floatArrayOf(78f, 0f, 0.3f),
            { x ->
                Pose(root = v(x[1], x[2], 0), roll = x[0])
                    .both(leg = fk(D.dir(3, -90), 0f))
            },
            { s -> floatArrayOf(s.arm(Side.R).root.x - SIDE_SH_X, s.arm(Side.R).root.y - shY, s.leg(Side.R).end.y - 0.07f) },
        )
        val sh = Rig.solve(p).arm(Side.R).root
        val f = V3.FWD
        val target = v(sh.x, 0.045, sh.z) + f * (Body.FOREARM + Body.GRIP)
        return p.copy(armR = Ik(target, Frame.WORLD, pole = v(0, -1, -0.2), end = f), armL = leftArm)
            .feetFixedSide()
    }

    private fun Pose.feetFixedSide(): Pose {
        val s = Rig.solve(this)
        val l = s.leg(Side.L); val r = s.leg(Side.R)
        return copy(
            legL = Ik(l.end, Frame.WORLD, V3.FWD, end = l.endDir),
            legR = Ik(r.end, Frame.WORLD, V3.FWD, end = r.endDir),
        )
    }

    /** Quadril [drop] mais baixo, ombro de apoio e pés parados (coluna inclina de lado). */
    private fun sidePlankSag(top: Pose, drop: Float): Pose {
        val s0 = Rig.solve(top)
        val sh = s0.arm(Side.R).root
        val ank = ankMid(s0)
        return fit(
            floatArrayOf(top.root.x, 0f),
            { x ->
                val root = v(x[0], top.root.y - drop, top.root.z)
                val d = root - ank
                top.copy(root = root, roll = deg(atan2(-d.x, d.y)), side = x[1])
            },
            { s -> floatArrayOf(s.arm(Side.R).root.x - sh.x, s.arm(Side.R).root.y - sh.y) },
        )
    }

    private val handOnHip = ik(0.2, 0.09, 0.03, frame = Frame.PELVIS, pole = v(0.3, 0.2, -1), end = v(0.1, -1, 0.35))

    fun pranchaLateral() = motion(View.FRENTE) {
        val top = sidePlankTop(handOnHip)
        val low = sidePlankSag(top, 0.11f)
        hold(low, top, seconds = 3f, enter = 1.3f)
    }

    fun pranchaLateralElevacaoQuadril() = motion(View.FRENTE) {
        val mid = sidePlankTop(handOnHip)
        val low = sidePlankSag(mid, 0.11f)
        val high = sidePlankSag(mid, -0.035f)
        rep(low, high, toEnd = 1.0f, back = 1.4f, holdStart = 0.2f, holdEnd = 0.4f)
    }

    fun pranchaLateralHalter() = motion(View.FRENTE) {
        val arm = ik(0.21, 0.1, 0.02, frame = Frame.PELVIS, pole = v(0.3, 0.2, -1), end = v(0.1, -1, 0.35), grip = V3.UP)
        val top = sidePlankTop(arm)
        val low = sidePlankSag(top, 0.11f)
        prop(Gear.dumbbells(Side.L, size = 1.15f))
        hold(low, top, seconds = 3f, enter = 1.3f)
    }

    // =====================================================================================
    // Deitado de costas no chão (cabeça para -z, pés para +z)
    // =====================================================================================

    /** Altura do quadril (articulações) com a bacia apoiada no chão. */
    private const val SUP_Y = 0.125f

    private fun supine(flex: Float = 0f, neck: Float = 0f) = Pose(root = v(0, SUP_Y, 0), pitch = -90f, flex = flex, neckFlex = neck)

    /** Joelhos flexionados com os pés apoiados no chão. */
    private val feetFlat = foot(0.12, 0.43, pole = v(0.15, 1, 0.2), end = V3.FWD)

    /** Mãos atrás da cabeça, cotovelos abertos. */
    private val handsBehindHead = ik(0.075, 0.14, -0.1, frame = Frame.CHEST, pole = v(1, 0.15, 0.25), end = v(-0.4, 0.5, 0))

    /** Mãos cruzadas sobre o peito. */
    private val armsCrossed = ik(-0.1, -0.1, 0.16, frame = Frame.CHEST, pole = v(0.8, -0.6, 0.4), end = v(-1, 0.1, 0))

    /** Braços estendidos ao lado do corpo, mãos espalmadas no chão. */
    private val armsOnFloor = ik(0.26, 0.03, 0.07, pole = v(1, 0.2, 0), end = V3.FWD)

    fun abdominalSupra() = motion(View.LADO) {
        val down = supine(neck = 0f).both(arm = handsBehindHead, leg = feetFlat)
        val up = supine(flex = 34f, neck = 12f).copy(protractL = 0.3f, protractR = 0.3f).both(arm = handsBehindHead, leg = feetFlat)
        rep(down, up, toEnd = 0.9f, back = 1.4f, holdEnd = 0.25f)
    }

    /** Anilha deitada sobre o peito, presa pelas mãos. */
    private fun plateOnChest(r: Float = 0.19f) = Prop { s ->
        val a = s.hand(Side.L); val b = s.hand(Side.R)
        val c = (a + b) * 0.5f
        val axis = s.chestRot.apply(V3.FWD)
        listOf(disc(c, axis, r, 0.04f, Palette.PLATE_RIM, seeThrough = false), disc(c + axis * 0.02f, axis, 0.05f, 0.02f, Palette.DARK_METAL, seeThrough = false))
    }

    fun abdominalComAnilha() = motion(View.LADO) {
        val hold = ik(0.17, -0.14, 0.15, frame = Frame.CHEST, pole = v(1, -0.4, -0.2), end = v(-1, 0, 0.1))
        val down = supine().both(arm = hold, leg = feetFlat)
        val up = supine(flex = 36f, neck = 12f).both(arm = hold, leg = feetFlat)
        prop(plateOnChest())
        rep(down, up, toEnd = 1.0f, back = 1.6f, holdEnd = 1.0f)
    }

    fun abdominalPesNoBanco() = motion(View.LADO) {
        // Panturrilhas apoiadas no banco: quadril e joelhos ~90°.
        val legs = ik(0.11, 0.5, 0.5, pole = v(0.1, 1, 0.1), end = v(0, 0.4, 1))
        val down = supine().both(arm = armsCrossed, leg = legs)
        val up = supine(flex = 34f, neck = 12f).both(arm = armsCrossed, leg = legs)
        prop(Gear.flatBench(v(0, 0, 0.33), length = 0.9f, yaw = 90f))
        rep(down, up, toEnd = 0.9f, back = 1.4f, holdEnd = 0.25f)
    }

    fun abdominalObliquoCruzado() = motion(View.DESTAQUE) {
        // Pé direito no chão; tornozelo esquerdo cruzado sobre o joelho direito; mão direita atrás da cabeça.
        val base0 = supine().side(Side.R, arm = handsBehindHead, leg = feetFlat)
        val kneeR = Rig.solve(base0).leg(Side.R).mid
        val crossed = Ik(kneeR + v(0.02, 0.07, 0.02), Frame.WORLD, pole = v(1, 0.5, 0.3), end = v(-0.5, 0.2, 1).norm())
        val sideArm = ik(0.5, 0.03, -0.3, pole = v(0.2, 1, 0), end = v(1, 0, 0.3))
        val base = base0.copy(legL = crossed, armL = sideArm)
        val up = base.copy(flex = 30f, twist = 36f, side = -6f, neckFlex = 12f, protractR = 0.5f)
        rep(base, up, toEnd = 0.9f, back = 1.4f, holdEnd = 0.25f)
    }

    fun abdominalBicicleta() = motion(View.DESTAQUE) {
        val bent = fk(D.dir(118, 4), 105f, bendTo = V3.DOWN)
        val ext = fk(D.dir(45, 2), 8f, bendTo = V3.DOWN)
        // Cotovelo direito vai ao joelho esquerdo enquanto a perna direita estende.
        val a = supine(flex = 28f, neck = 10f).copy(twist = 26f, protractR = 0.5f)
            .both(arm = handsBehindHead).copy(legL = bent, legR = br.com.rumoaos5km.motion.mirror(ext))
        key(a, hold = 0.15f, move = 0.75f, effort = 1f)
        key(a.mirrored(), hold = 0.15f, move = 0.75f, effort = 1f)
    }

    fun abdominalRemador() = motion(View.LADO) {
        val lying = supine(neck = -4f).both(arm = fk(D.dir(172, 0), 5f), leg = fk(D.dir(6, 2), 3f, bendTo = V3.DOWN))
        val tuck = Pose(root = v(0, 0.1, 0.0), pitch = -42f, flex = 22f, neckFlex = 8f)
            .both(arm = fk(D.dir(72, 4), 25f), leg = fk(D.dir(128, 6), 118f, bendTo = V3.DOWN))
        rep(lying, tuck, toEnd = 0.9f, back = 1.3f, holdStart = 0.15f, holdEnd = 0.3f)
    }

    fun abdominalCanivete() = motion(View.LADO) {
        val lying = supine(neck = -4f).both(arm = fk(D.dir(176, 10), 3f), leg = fk(D.dir(7, 2), 2f))
        val vUp = Pose(root = v(0, 0.09, 0.0), pitch = -44f, flex = 18f, neckFlex = 10f)
            .both(arm = fk(D.dir(66, 6), 2f), leg = fk(D.dir(96, 3), 6f))
        rep(lying, vUp, toEnd = 0.9f, back = 1.3f, holdStart = 0.15f, holdEnd = 0.45f)
    }

    fun abdominalSitUpMedicineBall() = motion(View.LADO) {
        val chest = ik(0.12, -0.04, 0.24, frame = Frame.CHEST, pole = v(1, -1, -0.4), end = v(-0.7, 0.2, 0.5))
        val press = ik(0.12, 0.24, 0.5, frame = Frame.CHEST, pole = v(1, -0.8, -0.2), end = v(-0.6, 0.4, 0.6))
        val lying = supine().both(arm = chest, leg = feetFlat)
        val seated = Pose(root = v(0, 0.1, 0.02), pitch = -24f, flex = 8f, neckFlex = 0f).both(arm = chest, leg = feetFlat)
        val reach = seated.both(arm = press)
        prop(Prop { s -> listOf(sphere((s.hand(Side.L) + s.hand(Side.R)) * 0.5f, 0.12f, Palette.BALL)) })
        key(lying, hold = 0.3f, move = 1.0f, effort = 0.2f)
        key(seated, hold = 0.1f, move = 0.5f, effort = 1f)
        key(reach, hold = 0.4f, move = 0.5f, effort = 0.8f)
        key(seated, hold = 0.1f, move = 1.5f, effort = 0.7f)
    }

    fun abdominalInfra() = motion(View.LADO) {
        val legs = fk(D.dir(92, 3), 95f, bendTo = V3.DOWN)
        val down = supine().both(arm = armsOnFloor, leg = legs)
        val neck0 = Rig.solve(down).neck
        val up = fit(
            floatArrayOf(0.2f, 0f),
            { x -> down.copy(root = v(0, x[0], x[1]), pitch = -112f, flex = 22f).both(leg = fk(D.dir(102, 3), 100f, bendTo = V3.DOWN)) },
            { s -> floatArrayOf(s.neck.y - neck0.y, s.neck.z - neck0.z) },
        )
        rep(down, up, toEnd = 0.9f, back = 1.4f, holdEnd = 1.0f)
    }

    fun elevacaoPernasDeitado() = motion(View.LADO) {
        val down = supine().both(arm = armsOnFloor, leg = fk(D.dir(9, 2), 2f, end = V3.FWD))
        val up = supine().both(arm = armsOnFloor, leg = fk(D.dir(90, 2), 4f, end = V3.UP))
        rep(down, up, toEnd = 1.1f, back = 1.7f)
    }

    fun deadBugHalter() = motion(View.DESTAQUE) {
        val hands = ik(0.045, 0.66, -0.4, pole = v(1, 0, 0.2), end = V3.UP, grip = V3.FWD)
        val table = supine().both(arm = hands, leg = fk(D.dir(90, 3), 90f, bendTo = V3.DOWN))
        val ext = table.copy(legL = fk(D.dir(16, 3), 4f, bendTo = V3.DOWN))
        prop(Prop { s -> Gear.dumbbell((s.hand(Side.L) + s.hand(Side.R)) * 0.5f, V3.FWD, 1.1f) })
        alternate(table, ext, toA = 1.2f, back = 1.0f, holdA = 0.4f, holdNeutral = 0.3f)
    }

    // =====================================================================================
    // Bancos declinados, banco reto, máquina, bola, banco romano
    // =====================================================================================

    /** Estofado cilíndrico atravessado (eixo x), parado no mundo. */
    private fun roller(c: V3, half: Float = 0.16f, r: Float = 0.055f): Shape =
        capsule(c - V3.LEFT * half, c + V3.LEFT * half, r, Palette.PAD, extra = 0f)

    /**
     * Tampo inclinado ao longo de z: superfície em y = y0 + tan(slope)·z, de z0 a z1, com pés até o chão.
     * slope > 0: sobe para +z.
     */
    private fun board(y0: Float, slope: Float, z0: Float, z1: Float): List<Shape> {
        val t = kotlin.math.tan(rad(slope))
        fun sy(z: Float) = y0 + t * z
        val len = (z1 - z0) / kotlin.math.cos(rad(slope))
        val n = v(0, kotlin.math.cos(rad(slope)), -kotlin.math.sin(rad(slope)))
        val cz = (z0 + z1) / 2
        val out = mutableListOf<Shape>()
        out += tiltedBox(v(0, sy(cz), cz) - n * 0.045f, v(0.15, 0.045, len / 2), -slope, Palette.PAD)
        for (z in listOf(z0 + 0.15f, z1 - 0.15f)) {
            out += Rod(v(0, 0, z), v(0, sy(z) - 0.09f, z), 0.03f, Palette.FRAME)
            out += Rod(v(-0.22, 0.02, z), v(0.22, 0.02, z), 0.025f, Palette.FRAME)
        }
        out += Rod(v(0, 0.06, z0 + 0.15f), v(0, 0.06, z1 - 0.15f), 0.025f, Palette.FRAME)
        return out
    }

    /** Ponto do quadril (articulações) deitado de costas sobre um tampo com inclinação [slope] em z = [z]. */
    private fun onBoard(y0: Float, slope: Float, z: Float = 0f): V3 {
        val n = v(0, kotlin.math.cos(rad(slope)), -kotlin.math.sin(rad(slope)))
        return v(0, y0 + kotlin.math.tan(rad(slope)) * z, z) + n * SUP_Y
    }

    // ------------------------------------------------------------------ Abdominal declinado

    private const val DEC_Y = 0.78f
    private const val DEC = 20f

    /** Deitado no banco declinado (cabeça embaixo), pés presos nos rolos. */
    private fun declineSetup(arms: br.com.rumoaos5km.motion.Limb): Triple<Pose, Pose, List<Shape>> {
        val root = onBoard(DEC_Y, DEC)
        val lying0 = Pose(root = root, pitch = -90f - DEC, flex = 6f, neckFlex = 6f)
            .both(arm = arms, leg = fk(D.dir(22, 3), 100f))
        val lying = lying0.feetFixed(v(0, 1, 0.6))
        val up = lying.copy(pitch = -44f, flex = 22f, neckFlex = 8f)
        val s = Rig.solve(lying0)
        val ank = ankMid(s); val knee = (s.leg(Side.L).mid + s.leg(Side.R).mid) * 0.5f
        val shapes = board(DEC_Y, DEC, -1.05f, 0.22f) + listOf(
            roller(v(0, ank.y + 0.075f, ank.z + 0.06f)),
            roller(v(0, ank.y - 0.03f, ank.z - 0.1f)),
            roller(v(0, knee.y - 0.1f, knee.z - 0.06f), r = 0.06f),
            Rod(v(0, ank.y - 0.03f, ank.z - 0.1f), v(0, DEC_Y + 0.364f * 0.1f - 0.09f, 0.1f), 0.025f, Palette.FRAME),
        )
        return Triple(lying, up, shapes)
    }

    fun abdominalDeclinado() = motion(View.LADO) {
        val (lying, up, shapes) = declineSetup(armsCrossed)
        prop(static(shapes))
        rep(lying, up, toEnd = 1.1f, back = 1.7f, holdEnd = 0.25f)
    }

    fun abdominalDeclinadoAnilha() = motion(View.LADO) {
        val hold = ik(0.17, -0.14, 0.15, frame = Frame.CHEST, pole = v(1, -0.4, -0.2), end = v(-1, 0, 0.1))
        val (lying, up, shapes) = declineSetup(hold)
        prop(static(shapes), plateOnChest())
        rep(lying, up, toEnd = 1.2f, back = 1.8f, holdEnd = 0.3f)
    }

    fun abdominalInfraBancoDeclinado() = motion(View.LADO) {
        // Cabeça na parte alta (-z), mãos no apoio atrás da cabeça.
        val slope = -DEC
        val y0 = 0.62f
        val root = onBoard(y0, slope)
        val grip = ik(0.14, 1.06, -0.9, pole = v(1, -0.3, 0.6), end = v(0, 0.2, -1))
        val down = Pose(root = root, pitch = -90f + DEC, neckFlex = 4f)
            .both(arm = grip, leg = fk(D.dir(36, 3), 22f, bendTo = V3.DOWN))
        val neck0 = Rig.solve(down).neck
        val up = fit(
            floatArrayOf(root.y + 0.08f, root.z - 0.05f),
            { x -> down.copy(root = v(0, x[0], x[1]), pitch = -90f + DEC - 36f, flex = 28f).both(leg = fk(D.dir(124, 3), 95f, bendTo = V3.DOWN)) },
            { s -> floatArrayOf(s.neck.y - neck0.y, s.neck.z - neck0.z) },
        )
        val zTop = -1.0f
        val yTop = y0 - kotlin.math.tan(rad(DEC)) * zTop
        prop(static(board(y0, slope, zTop, 0.4f) + listOf(
            Rod(v(-0.14, yTop - 0.05f, zTop + 0.04f), v(-0.14, 1.08, zTop + 0.04f), 0.022f, Palette.FRAME),
            Rod(v(0.14, yTop - 0.05f, zTop + 0.04f), v(0.14, 1.08, zTop + 0.04f), 0.022f, Palette.FRAME),
            Rod(v(-0.2, 1.06, -0.9), v(0.2, 1.06, -0.9), 0.016f, Palette.METAL),
            Rod(v(-0.14, 1.08, zTop + 0.04f), v(-0.14, 1.06, -0.9), 0.02f, Palette.FRAME),
            Rod(v(0.14, 1.08, zTop + 0.04f), v(0.14, 1.06, -0.9), 0.02f, Palette.FRAME),
        )))
        rep(down, up, toEnd = 1.0f, back = 1.6f, holdEnd = 0.3f)
    }

    fun elevacaoPernasBanco() = motion(View.LADO) {
        // Quadril na ponta do banco; pernas para fora; mãos seguram a ponta de trás.
        val h = 0.44f
        val root = v(0, h + SUP_Y, 0)
        val grip = ik(0.1, h + 0.02f, -1.03, pole = v(1, -0.2, 0.3), end = v(0, -0.5, -1))
        val down = Pose(root = root, pitch = -90f, neckFlex = 2f)
            .both(arm = grip, leg = fk(D.dir(7, 180), 2f, end = V3.FWD))
        val neck0 = Rig.solve(down).neck
        val up = fit(
            floatArrayOf(root.y + 0.06f, root.z),
            { x -> down.copy(root = v(0, x[0], x[1]), pitch = -104f, flex = 14f).both(leg = fk(D.dir(92, 2), 4f, end = V3.UP)) },
            { s -> floatArrayOf(s.neck.y - neck0.y, s.neck.z - neck0.z) },
        )
        prop(Gear.flatBench(v(0, 0, -0.5), length = 1.2f, h = h))
        rep(down, up, toEnd = 1.1f, back = 1.7f)
    }

    fun abdominalMaquina() = motion(View.LADO) {
        val seatY = 0.42f
        val handles = ik(0.13, 0.03, 0.1, frame = Frame.CHEST, pole = v(1, -0.6, 0.2), end = v(0, 1, 0.3), grip = V3.LEFT)
        val feet = foot(0.12, 0.47, pole = v(0.1, 0, 1))
        val up = Pose(root = v(0, seatY + 0.09f, 0.02), flex = -4f, neckFlex = 0f).both(arm = handles, leg = feet)
        val crunch = up.copy(flex = 46f, pitch = 4f, neckFlex = 14f)
        val pivot = v(0.0, 0.95, 0.02)
        prop(
            static(
                box(v(-0.2, seatY - 0.06f, -0.18), v(0.2, seatY, 0.22), Palette.PAD),
                tiltedBox(v(0, 0.82, -0.25), v(0.2, 0.32, 0.04), -8f, Palette.PAD),
                box(v(-0.05, 0, -0.08), v(0.05, seatY - 0.06f, 0.08), Palette.FRAME),
                box(v(-0.3, 0, -0.45), v(0.3, 0.04, 0.6), Palette.FRAME),
                box(v(-0.05, 0.04, -0.4), v(0.05, 1.45, -0.32), Palette.FRAME),
                roller(v(0, 0.17, 0.55), half = 0.18f),
                Rod(v(0, 0.04, 0.55), v(0, 0.17, 0.55), 0.025f, Palette.FRAME),
                Rod(v(0.3, 0.95, 0.02), v(-0.3, 0.95, 0.02), 0.03f, Palette.DARK_METAL),
                Rod(v(0.3, 0.95, 0.02), v(0.3, 1.45, -0.36), 0.03f, Palette.FRAME),
                Rod(v(-0.3, 0.95, 0.02), v(-0.3, 1.45, -0.36), 0.03f, Palette.FRAME),
            ),
            Prop { s ->
                // Braços da máquina: giram junto com o tronco, do eixo lateral até os pegadores.
                val out = mutableListOf<Shape>()
                for (side in Side.entries) {
                    val hnd = s.hand(side)
                    val px = v(0.3f * side.sign, pivot.y, pivot.z)
                    out += Rod(px, v(px.x, hnd.y, hnd.z), 0.025f, Palette.FRAME)
                    out += Rod(v(px.x, hnd.y, hnd.z), hnd, 0.02f, Palette.METAL)
                }
                out
            },
            Gear.weightStack(v(0.55, 0, -0.45)) { s -> v(0.3, 1.45, -0.36) },
        )
        rep(up, crunch, toEnd = 1.0f, back = 1.6f, holdEnd = 0.3f)
    }

    fun abdominalBolaSuica() = motion(View.LADO) {
        val root = v(0, 0.62, 0.2)
        val feet = foot(0.2, 0.68, pole = v(0.3, 0.6, 1), end = V3.FWD)
        val ext = Pose(root = root, pitch = -86f, flex = -6f, neckFlex = -6f).both(arm = handsBehindHead, leg = feet)
        val up = ext.copy(flex = 34f, neckFlex = 12f, protractL = 0.3f, protractR = 0.3f)
        prop(Gear.swissBall(v(0, 0.275, 0.0), r = 0.275f))
        rep(ext, up, toEnd = 1.0f, back = 1.6f, holdStart = 0.3f)
    }

    fun flexaoLateralBancoRomano() = motion(View.FRENTE) {
        // Deitado de lado (direito embaixo) com o quadril no apoio e os pés presos; tronco livre.
        val base0 = Pose(root = v(0.02, 1.0, 0), roll = 90f).both(arm = armsCrossed, leg = fk(D.dir(3, -90), 0f))
        val s = Rig.solve(base0)
        val base = base0.feetFixedSide()
        val down = base.copy(side = 34f, neckSide = 4f)
        val top = base.copy(side = -22f, neckSide = -4f)
        val aR = s.leg(Side.R).end; val aL = s.leg(Side.L).end
        val padTop = s.leg(Side.R).root.y - 0.08f
        prop(static(
            box(v(-0.06, padTop - 0.08f, -0.17), v(0.4, padTop, 0.17), Palette.PAD),
            capsule(v(aR.x, aR.y - 0.1f, -0.16), v(aR.x, aR.y - 0.1f, 0.16), 0.055f, Palette.PAD, extra = 0f),
            capsule(v(aL.x, aL.y + 0.09f, -0.16), v(aL.x, aL.y + 0.09f, 0.16), 0.055f, Palette.PAD, extra = 0f),
            Rod(v(0.14, 0, 0), v(0.14, padTop - 0.08f, 0), 0.035f, Palette.FRAME),
            Rod(v(aR.x, 0, 0), v(aR.x, aL.y + 0.09f, 0), 0.03f, Palette.FRAME),
            Rod(v(0.14, 0.05, 0), v(aR.x, 0.05, 0), 0.03f, Palette.FRAME),
            Rod(v(0.14, 0.02, -0.25), v(0.14, 0.02, 0.25), 0.025f, Palette.FRAME),
            Rod(v(aR.x, 0.02, -0.25), v(aR.x, 0.02, 0.25), 0.025f, Palette.FRAME),
        ))
        repDown(top, down, down = 1.6f, up = 1.1f)
    }

    // =====================================================================================
    // Polia e elástico
    // =====================================================================================

    /** Coluna da polia: torre atrás da roldana (na direção [away]) e braço até ela. */
    private fun pulleyTower(anchor: V3, away: V3, dist: Float = 0.16f): List<Shape> {
        val a = v(away.x, 0, away.z).norm()
        val c = anchor + a * dist
        val top = maxOf(anchor.y + 0.2f, 2.3f)
        return listOf(
            box(v(c.x - 0.07f, 0, c.z - 0.07f), v(c.x + 0.07f, top, c.z + 0.07f), Palette.FRAME),
            Rod(anchor, v(c.x, anchor.y, c.z), 0.03f, Palette.DARK_METAL),
            box(v(c.x - 0.28f, 0, c.z - 0.25f), v(c.x + 0.28f, 0.04, c.z + 0.25f), Palette.FRAME),
        )
    }

    private fun standingFeet(half: Float = 0.15f, bend: Float = 0f) = foot(half, 0.0, pole = v(0.2, 0, 1), end = v(0.2, 0, 1))

    fun abdominalPoliaAjoelhado() = motion(View.LADO) {
        // Ajoelhado de frente para a polia (+z); corda ao lado da cabeça; só a coluna enrola.
        val legs = ik(0.11, 0.07, -0.42, pole = v(0, -0.5, 1), end = V3.BACK)
        val rope = ik(0.13, 0.15, 0.07, frame = Frame.CHEST, pole = v(0.3, -1, 0.8), end = v(-0.3, 0.8, 0.4))
        val up = Pose(root = v(0, 0.5, 0.02), pitch = 14f, flex = -4f, neckFlex = -2f).both(arm = rope, leg = legs)
        val down = up.copy(flex = 64f, neckFlex = 14f)
        val anchor = v(0, 2.15, 0.8)
        prop(static(pulleyTower(anchor, v(1, 0, 0.35), dist = 0.55f)), Gear.mat(v(0, 0, -0.05), length = 1.0f), Gear.cable(anchor, toMiddle = true, handle = "corda", column = false))
        rep(up, down, toEnd = 1.0f, back = 1.6f, holdEnd = 0.3f)
    }

    fun abdominalPoliaEmPe() = motion(View.LADO) {
        // De costas para a polia (-z); corda segura sobre os ombros.
        val rope = ik(0.15, 0.03, 0.09, frame = Frame.CHEST, pole = v(0.4, -1, 0.5), end = v(-0.2, 0.2, 1))
        val up = Pose(root = v(0, Body.HIP_Y - 0.04f, 0), pitch = 4f, flex = -2f).both(arm = rope, leg = standingFeet(0.12f))
        val down = up.copy(flex = 58f, neckFlex = 14f)
        val anchor = v(0, 2.2, -0.6)
        prop(static(pulleyTower(anchor, v(1, 0, -0.35), dist = 0.55f)), Prop { s ->
            // Corda passa por cima dos ombros e desce até as mãos, na frente dos ombros.
            val split = s.neck + s.chestRot.apply(v(0, 0.1, -0.2))
            val out = mutableListOf<Shape>(br.com.rumoaos5km.motion.Cable(anchor, split))
            for (side in Side.entries) {
                val top = s.arm(side).root + s.chestRot.apply(v(0, 0.075, -0.02))
                out += br.com.rumoaos5km.motion.Cable(split, top, 4.5f, Palette.WOOD)
                out += br.com.rumoaos5km.motion.Cable(top, s.hand(side), 4.5f, Palette.WOOD)
            }
            out
        })
        rep(up, down, toEnd = 1.0f, back = 1.6f, holdEnd = 0.3f)
        hidden += View.CIMA
    }

    fun flexaoLateralHalter() = motion(View.FRENTE) {
        // Halter na mão direita, mão esquerda na cintura; inclina só no plano lateral.
        val waist = ik(0.21, 0.15, 0.02, frame = Frame.PELVIS, pole = v(1, 0, -0.4), end = v(-0.3, -1, 0.2))
        val base = Pose(root = v(0, Body.HIP_Y - 0.02f, 0)).both(leg = standingFeet(0.14f)).side(Side.L, arm = waist)
        fun hang(p: Pose): Pose {
            val sh = Rig.solve(p).arm(Side.R).root
            return p.copy(armR = Ik(sh + v(-0.03, -0.6, 0.02), Frame.WORLD, pole = v(-0.2, 0, -1), grip = V3.FWD))
        }
        val top = hang(base.copy(side = -4f))
        val bottom = hang(base.copy(side = 30f, neckSide = 4f, root = base.root + v(0.02, 0, 0)))
        prop(Gear.dumbbells(Side.R))
        repDown(top, bottom, down = 1.5f, up = 1.1f)
        hidden += View.CIMA
    }

    /** Duas mãos no mesmo pegador, centro em [c]. */
    private fun Pose.twoHands(c: V3, pole: V3 = v(0.3, -1, -0.4)): Pose = copy(
        armL = Ik(c + v(0.03, -0.03, 0), Frame.WORLD, pole),
        armR = Ik(c + v(-0.03, 0.03, 0), Frame.WORLD, pole.mirrorX()),
    )

    private fun Pose.feetWide(): Pose = copy(
        legL = foot(0.2, 0.0, pole = v(0.3, 0, 1), end = v(0.3, 0, 1)),
        legR = foot(-0.2, 0.0, pole = v(-0.3, 0, 1), end = v(-0.3, 0, 1)),
    )

    fun lenhadorPoliaAlta() = motion(View.FRENTE) {
        // Polia alta ao lado esquerdo (+x): puxa em diagonal para baixo, cruzando o corpo até o quadril direito.
        val anchor = v(1.0, 2.05, 0.15)
        val start0 = Pose(root = v(-0.04, Body.HIP_Y - 0.04f, 0), yaw = -14f, twist = -36f, side = 8f, neckTwist = -8f)
            .feetWide().twoHands(v(-0.42, 1.7, 0.24))
        val end0 = Pose(root = v(0.04, Body.HIP_Y - 0.08f, 0.02), yaw = 18f, twist = 40f, flex = 20f, side = -8f, neckTwist = 8f)
            .feetWide().twoHands(v(0.3, 0.95, 0.32))
        // Escrito com a polia à direita e espelhado: polia à esquerda (+x) deixa as câmeras de Lado e 3/4 livres.
        val start = start0.mirrored(); val end = end0.mirrored()
        prop(static(pulleyTower(anchor, V3.LEFT)), Gear.cable(anchor, toMiddle = true, column = false))
        rep(start, end, toEnd = 1.0f, back = 1.6f)
    }

    fun lenhadorPoliaBaixa() = motion(View.FRENTE) {
        // Polia baixa à esquerda: puxa de baixo (fora do joelho esquerdo) até acima do ombro direito.
        val anchor = v(1.0, 0.28, 0.15)
        val start0 = Pose(root = v(-0.05, Body.HIP_Y - 0.18f, -0.04), pitch = 14f, yaw = -16f, twist = -38f, flex = 24f, side = 6f, neckTwist = -8f)
            .feetWide().twoHands(v(-0.32, 0.72, 0.36), pole = v(0.3, -1, -0.6))
        val end0 = Pose(root = v(0.04, Body.HIP_Y - 0.03f, 0.0), yaw = 18f, twist = 40f, side = -6f, flex = -4f, neckTwist = 10f)
            .feetWide().twoHands(v(0.35, 1.75, 0.25), pole = v(0.3, -1, -0.6))
        val start = start0.mirrored(); val end = end0.mirrored()
        prop(static(pulleyTower(anchor, V3.LEFT)), Gear.cable(anchor, toMiddle = true, column = false))
        rep(start, end, toEnd = 1.0f, back = 1.6f)
    }

    /** Pallof: corpo de frente (+z), resistência vindo da esquerda (+x). */
    private fun pallofPoses(): Pair<Pose, Pose> {
        val base = Pose(root = v(0, Body.HIP_Y - 0.05f, 0), neckFlex = 0f).both(leg = standingFeet(0.17f))
        val chest = base.both(arm = ik(0.035, 1.27, 0.2, pole = v(0.6, -1, -0.4), end = V3.FWD))
        val press = base.copy(protractL = 0.3f, protractR = 0.3f).both(arm = ik(0.035, 1.3, 0.64, pole = v(0.6, -1, -0.4), end = V3.FWD))
        return chest to press
    }

    fun pallofPress() = motion(View.DESTAQUE) {
        val (chest, press) = pallofPoses()
        val anchor = v(1.0, 1.3, 0.22)
        prop(static(pulleyTower(anchor, V3.LEFT)), Gear.cable(anchor, toMiddle = true, column = false))
        key(chest, hold = 0.3f, move = 1.0f, effort = 0.6f)
        key(press, hold = 1.5f, move = 1.2f, effort = 1f)
        hidden += View.CIMA
    }

    fun pallofIsometrico() = motion(View.DESTAQUE) {
        val (chest, press) = pallofPoses()
        val anchor = v(1.0, 1.3, 0.22)
        prop(static(pulleyTower(anchor, V3.LEFT)), Gear.cable(anchor, toMiddle = true, column = false))
        hold(chest, press, seconds = 4f, enter = 1.2f, effort = 1f)
        hidden += View.CIMA
    }

    fun pallofPressElastico() = motion(View.DESTAQUE) {
        val (chest, press) = pallofPoses()
        val anchor = v(1.08, 1.3, 0.22)
        // Espaldar (barras de parede) com o elástico amarrado na altura do peito.
        val wall = mutableListOf<Shape>()
        for (z in listOf(-0.35f, 0.65f)) wall += Rod(v(1.1, 0, z), v(1.1, 2.4, z), 0.03f, Palette.WOOD)
        var y = 0.15f
        while (y < 2.35f) { wall += Rod(v(1.1, y, -0.35), v(1.1, y, 0.65), 0.016f, Palette.WOOD); y += 0.16f }
        prop(static(wall), Gear.band(anchor, Side.L, Side.R))
        rep(chest, press, toEnd = 1.0f, back = 1.4f, holdEnd = 1.2f)
        hidden += View.CIMA
    }

    // =====================================================================================
    // Suspenso (barra fixa e paralelas)
    // =====================================================================================

    fun elevacaoJoelhosObliquaSuspenso() = motion(View.FRENTE) {
        val barY = 2.3f
        val hands = ik(0.25, barY, 0.0, pole = v(0.6, 0, -1), end = V3.UP, grip = V3.LEFT)
        val hang = fit(
            floatArrayOf(1.2f),
            { x -> Pose(root = v(0, x[0], 0.0), shrugL = 0.4f, shrugR = 0.4f).both(arm = hands, leg = fk(D.dir(4, 0), 6f, bendTo = V3.DOWN)) },
            { s -> floatArrayOf((s.arm(Side.L).root - v(0.25, barY, 0)).len() - 0.6f) },
        )
        // Joelhos sobem girando a bacia para a direita (em direção à axila direita).
        val knees = hang.copy(
            root = hang.root + v(-0.03, 0.1, 0.07), pitch = -26f, yaw = -32f, roll = -10f, twist = 30f, flex = 18f, side = 10f,
        ).both(leg = fk(D.dir(122, 0), 110f, bendTo = V3.DOWN))
        prop(Gear.pullUpBar(barY, 0f))
        alternate(hang, knees, toA = 0.9f, back = 1.2f, holdA = 0.2f, holdNeutral = 0.3f)
    }

    fun elevacaoJoelhosParalelas() = motion(View.LADO) {
        val barY = 1.45f
        val hands = ik(0.27, barY + 0.02f, 0.0, pole = v(0.3, 0, -1), end = V3.DOWN, grip = V3.FWD)
        val hang = fit(
            floatArrayOf(1.55f),
            { x -> Pose(root = v(0, x[0], 0.0), shrugL = -0.35f, shrugR = -0.35f).both(arm = hands, leg = fk(D.dir(4, 0), 6f, bendTo = V3.DOWN)) },
            { s -> floatArrayOf((s.arm(Side.L).root - v(0.27, barY + 0.02f, 0)).len() - 0.6f) },
        )
        val neck0 = Rig.solve(hang).neck
        val up = fit(
            floatArrayOf(hang.root.y + 0.05f, 0.05f),
            { x -> hang.copy(root = v(0, x[0], x[1]), pitch = -34f, flex = 24f).both(leg = fk(D.dir(124, 3), 115f, bendTo = V3.DOWN)) },
            { s -> floatArrayOf(s.neck.y - neck0.y, s.neck.z - neck0.z) },
        )
        prop(Gear.parallels(y = barY, halfWidth = 0.27f))
        rep(hang, up, toEnd = 1.0f, back = 1.5f)
    }

    // =====================================================================================
    // Rotação russa
    // =====================================================================================

    private fun russianBase(arms: br.com.rumoaos5km.motion.Limb) =
        Pose(root = v(0, 0.11, 0.0), pitch = -40f, flex = 12f, neckFlex = 10f)
            .both(arm = arms, leg = foot(0.14, 0.44, pole = v(0.2, 1, 0.3), end = V3.FWD))

    fun rotacaoRussaAnilha() = motion(View.DESTAQUE) {
        val hold = ik(0.17, -0.27, 0.3, frame = Frame.CHEST, pole = v(1, -0.6, -0.3), end = v(-1, 0, 0.2))
        val base = russianBase(hold)
        val left = base.copy(twist = 44f, neckTwist = 10f, side = -4f)
        prop(plateOnChest(0.15f))
        key(left, hold = 0.15f, move = 0.9f, effort = 1f)
        key(left.mirrored(), hold = 0.15f, move = 0.9f, effort = 1f)
    }

    fun rotacaoRussaMedicineBall() = motion(View.DESTAQUE) {
        val base0 = russianBase(fk(D.DOWN, 10f))
        val s0 = Rig.solve(base0)
        val c0 = s0.neck + s0.chestRot.apply(v(0, -0.16, 0.32))
        val r = 0.12f
        val neutral = base0.copy(
            armL = Ik(c0 + v(r, 0.02, 0), Frame.WORLD, v(1, -0.6, -0.3), end = v(-1, 0, 0.3)),
            armR = Ik(c0 + v(-r, 0.02, 0), Frame.WORLD, v(-1, -0.6, -0.3), end = v(1, 0, 0.3)),
        )
        val c = v(0.3, r, 0.2)
        val tl = c + v(0.0, 0.03, -r); val tr = c + v(0.0, 0.03, r)
        // Tronco gira e inclina o quanto for preciso para as duas mãos alcançarem a bola no chão.
        val left = fit(
            floatArrayOf(45f, 20f),
            { x ->
                base0.copy(twist = x[0], side = -12f, flex = x[1], neckTwist = 16f).copy(
                    armL = Ik(tl, Frame.WORLD, v(1, -0.2, -0.6), end = v(0, -0.2, 1)),
                    armR = Ik(tr, Frame.WORLD, v(-0.2, -0.4, 1), end = v(0, -0.2, -1)),
                )
            },
            { s -> floatArrayOf((s.arm(Side.L).root - tl).len() - 0.55f, (s.arm(Side.R).root - tr).len() - 0.55f) },
        )
        prop(Prop { s -> listOf(sphere((s.hand(Side.L) + s.hand(Side.R)) * 0.5f, r, Palette.BALL)) })
        key(neutral, hold = 0f, move = 0.45f, effort = 0.7f, ease = Ease.LINEAR)
        key(left, hold = 0.15f, move = 0.45f, effort = 1f)
        key(neutral, hold = 0f, move = 0.45f, effort = 0.7f, ease = Ease.LINEAR)
        key(left.mirrored(), hold = 0.15f, move = 0.45f, effort = 1f)
    }

    // =====================================================================================
    // Rollouts (roda, barra, bola) — joelhos/pés presos no chão
    // =====================================================================================

    private val KNEE = v(0, 0.085, 0)
    private val kneelLegs = ik(0.1, 0.085, -0.43, pole = v(0, -1, 0.3), end = V3.BACK)

    /** Ajoelhado com a coxa inclinada [lean] graus para a frente. */
    private fun kneeling(lean: Float, pitch: Float, flex: Float, arms: Ik): Pose {
        val r = rad(lean)
        val root = KNEE + v(0, kotlin.math.cos(r), kotlin.math.sin(r)) * Body.THIGH
        return Pose(root = root, pitch = pitch, flex = flex, neckFlex = -4f).both(arm = arms, leg = kneelLegs)
    }

    /** Começo (quadril flexionado) e fim (corpo estendido) com as mãos em [hand](z) e o ombro a [reach] da pegada. */
    private fun kneelRoll(hand: (Float) -> Ik, z0: Float, z1: Float, reach0: Float, reach1: Float, flex: Float = 6f): Triple<Pose, Pose, Pose> {
        val h0 = hand(z0); val h1 = hand(z1); val hm = hand((z0 + z1) / 2)
        val start = fit(
            floatArrayOf(60f),
            { x -> kneeling(4f, x[0], flex, h0) },
            { s -> floatArrayOf((s.arm(Side.L).root - h0.target).len() - reach0) },
        )
        val end = fit(
            floatArrayOf(55f),
            { x -> kneeling(x[0], x[0] + 10f, flex, h1) },
            { s -> floatArrayOf((s.arm(Side.L).root - h1.target).len() - reach1) },
        )
        // Pose do meio no arco (o quadril gira em volta do joelho, sem encurtar a coxa).
        val endLean = deg(atan2(end.root.z - KNEE.z, end.root.y - KNEE.y))
        val leanM = (4f + endLean) / 2
        val mid = fit(
            floatArrayOf((start.pitch + end.pitch) / 2),
            { x -> kneeling(leanM, x[0], flex, hm) },
            { s -> floatArrayOf((s.arm(Side.L).root - hm.target).len() - (reach0 + reach1) / 2) },
        )
        return Triple(start, mid, end)
    }

    /** Ida e volta passando pela pose do meio (sem parar nela). */
    private fun MotionBuilder.roll(start: Pose, mid: Pose, end: Pose, out: Float = 0.9f, back: Float = 0.65f) {
        key(start, hold = 0.4f, move = out, effort = 0.3f, ease = Ease.IN)
        key(mid, hold = 0f, move = out, effort = 0.6f, ease = Ease.OUT)
        key(end, hold = 0.4f, move = back, effort = 1f, ease = Ease.IN)
        key(mid, hold = 0f, move = back, effort = 1f, ease = Ease.OUT)
    }

    fun rodaAbdominalAjoelhado() = motion(View.LADO) {
        val hand = { z: Float -> Ik(v(0.1, 0.09, z), Frame.WORLD, v(0.2, 0.3, -1), grip = V3.LEFT) }
        val (start, mid, end) = kneelRoll(hand, 0.34f, 1.3f, 0.6f, 0.61f)
        prop(Gear.mat(v(0, 0, 0.3), length = 1.6f), Prop { s ->
            val c = (s.hand(Side.L) + s.hand(Side.R)) * 0.5f
            listOf(
                disc(v(c.x, 0.09, c.z), V3.LEFT, 0.09f, 0.07f, Palette.DARK_METAL, seeThrough = false),
                Rod(s.hand(Side.R) + V3.RIGHT * 0.05f, s.hand(Side.L) + V3.LEFT * 0.05f, 0.016f, Palette.METAL),
            )
        })
        roll(start, mid, end)
    }

    fun rolloutBarra() = motion(View.LADO) {
        val hand = { z: Float -> Ik(v(0.24, 0.225, z), Frame.WORLD, v(0.3, 0.3, -1), grip = V3.LEFT) }
        val (start, mid, end) = kneelRoll(hand, 0.32f, 1.25f, 0.6f, 0.61f)
        prop(Gear.mat(v(0, 0, 0.3), length = 1.6f), Gear.barbell(length = 1.8f, plates = 1))
        roll(start, mid, end)
    }

    fun rolloutBolaSuica() = motion(View.LADO) {
        val br = 0.3f
        val hand = { z: Float -> Ik(v(0.06, 2 * br + 0.035f, z), Frame.WORLD, v(0.3, -1, -0.4), end = v(-0.3, 0, 1).norm()) }
        val (start, mid, end) = kneelRoll(hand, 0.7f, 1.3f, 0.443f, 0.567f)
        prop(Prop { s ->
            val m = (s.hand(Side.L) + s.hand(Side.R)) * 0.5f
            val e = (s.arm(Side.L).mid + s.arm(Side.R).mid) * 0.5f
            listOf(sphere(v(0, br, (m.z + e.z) * 0.5f), br, BALL_COLOR))
        })
        roll(start, mid, end, out = 0.8f, back = 0.6f)
    }

    fun rodaAbdominalEmPe() = motion(View.LADO) {
        val feet = foot(0.12, 0.0, pole = v(0, 0, 1), end = V3.FWD)
        fun standLean(lean: Float, pitch: Float, h: Ik): Pose {
            val r = rad(lean)
            val root = v(0, Body.ANKLE_Y, 0) + v(0, kotlin.math.cos(r), kotlin.math.sin(r)) * 0.86f
            return Pose(root = root, pitch = pitch, flex = 4f, neckFlex = -6f).both(arm = h, leg = feet)
        }
        val hand = { z: Float -> Ik(v(0.1, 0.09, z), Frame.WORLD, v(0.2, 0.3, -1), grip = V3.LEFT) }
        val h0 = hand(0.42f); val h1 = hand(1.72f); val hm = hand(1.07f)
        val start = fit(floatArrayOf(130f), { x -> standLean(3f, x[0], h0) }, { s -> floatArrayOf((s.arm(Side.L).root - h0.target).len() - 0.6f) })
        val end = fit(floatArrayOf(60f), { x -> standLean(x[0], x[0] + 12f, h1) }, { s -> floatArrayOf((s.arm(Side.L).root - h1.target).len() - 0.61f) })
        val endLean = end.pitch - 12f
        val mid = fit(floatArrayOf((start.pitch + end.pitch) / 2), { x -> standLean((3f + endLean) / 2, x[0], hm) }, { s -> floatArrayOf((s.arm(Side.L).root - hm.target).len() - 0.6f) })
        prop(Prop { s ->
            val c = (s.hand(Side.L) + s.hand(Side.R)) * 0.5f
            listOf(
                disc(v(c.x, 0.09, c.z), V3.LEFT, 0.09f, 0.07f, Palette.DARK_METAL, seeThrough = false),
                Rod(s.hand(Side.R) + V3.RIGHT * 0.05f, s.hand(Side.L) + V3.LEFT * 0.05f, 0.016f, Palette.METAL),
            )
        })
        roll(start, mid, end, out = 1.0f, back = 0.7f)
    }
}
