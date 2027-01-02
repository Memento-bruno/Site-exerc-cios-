package br.com.rumoaos5km.motion.library

import br.com.rumoaos5km.motion.Body
import br.com.rumoaos5km.motion.Box
import br.com.rumoaos5km.motion.Cable
import br.com.rumoaos5km.motion.Ease
import br.com.rumoaos5km.motion.Fk
import br.com.rumoaos5km.motion.Frame
import br.com.rumoaos5km.motion.Ik
import br.com.rumoaos5km.motion.Limb
import br.com.rumoaos5km.motion.Motion
import br.com.rumoaos5km.motion.Palette
import br.com.rumoaos5km.motion.Pose
import br.com.rumoaos5km.motion.Prop
import br.com.rumoaos5km.motion.Rig
import br.com.rumoaos5km.motion.Rod
import br.com.rumoaos5km.motion.Rot
import br.com.rumoaos5km.motion.Shape
import br.com.rumoaos5km.motion.Side
import br.com.rumoaos5km.motion.StaticProp
import br.com.rumoaos5km.motion.V3
import br.com.rumoaos5km.motion.View
import br.com.rumoaos5km.motion.capsule
import br.com.rumoaos5km.motion.disc
import br.com.rumoaos5km.motion.lerp
import br.com.rumoaos5km.motion.mirror
import br.com.rumoaos5km.motion.rad
import br.com.rumoaos5km.motion.sphere
import br.com.rumoaos5km.motion.static
import br.com.rumoaos5km.motion.v
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** Animações dos drills do grupo Basquete (exercícios em composeResources/files/exercicios/drills-basquete.json). Lista de ids: android/tools/motion-preview/grupos/Basquete.txt */
object Basquete : MotionGroup {
    override val name = "Basquete"
    override val motions: Map<String, () -> Motion> = mapOf(
        // Drible e manejo
        "basquete-drible-pound" to ::driblePound,
        "basquete-drible-crossover" to ::dribleCrossover,
        "basquete-drible-entre-as-pernas" to ::dribleEntreAsPernas,
        "basquete-drible-por-tras-das-costas" to ::driblePorTras,
        "basquete-drible-duas-bolas" to ::dribleDuasBolas,
        "basquete-drible-com-bola-de-tenis" to ::dribleBolaDeTenis,
        "basquete-drible-zigue-zague-cones" to ::dribleZigueZague,
        "basquete-bola-ao-redor-do-corpo" to ::bolaAoRedorDoCorpo,
        "basquete-figura-8" to ::figura8,
        // Arremesso
        "basquete-form-shooting" to ::formShooting,
        "basquete-lance-livre" to ::lanceLivre,
        "basquete-catch-and-shoot" to ::catchAndShoot,
        "basquete-arremesso-apos-drible" to ::arremessoAposDrible,
        "basquete-form-shooting-sem-bola" to ::formShootingSemBola,
        // Finalização
        "basquete-mikan-drill" to ::mikanDrill,
        "basquete-bandeja-dois-lados" to ::bandejaDoisLados,
        "basquete-bandeja-reversa" to ::bandejaReversa,
        "basquete-floater" to ::floater,
        "basquete-bandeja-sem-bola" to ::bandejaSemBola,
        // Footwork
        "basquete-euro-step-sem-bola" to ::euroStep,
        "basquete-jab-step-triple-threat" to ::jabStep,
        "basquete-jump-stop-e-pivo" to ::jumpStopPivo,
        // Defesa
        "basquete-slide-defensivo" to ::slideDefensivo,
        "basquete-closeout" to ::closeout,
        "basquete-postura-defensiva-isometrica" to ::posturaDefensiva,
        // Condicionamento
        "basquete-suicide" to ::suicide,
        "basquete-sprint-de-quadra" to ::sprintDeQuadra,
        "basquete-agilidade-garrafao" to ::agilidadeGarrafao,
        // Salto
        "basquete-salto-de-rebote" to ::saltoDeRebote,
        "basquete-salto-de-aproximacao" to ::saltoDeAproximacao,
        // Passes e escada
        "basquete-passe-na-parede" to ::passeNaParede,
        "basquete-escada-de-agilidade" to ::escadaDeAgilidade,
    )

    // =====================================================================================
    // Constantes, cores e utilidades
    // =====================================================================================

    private const val PIf = PI.toFloat()
    private const val A = Body.ANKLE_Y
    private const val BR = 0.12f
    private const val RIM_Y = 3.05f
    private val ORANGE = 0xFFD2692A.toInt()
    private val RIM = 0xFFE0552B.toInt()
    private val NET = 0xFFDCE3E8.toInt()
    private val LINE = 0xFFB9C3CB.toInt()
    private val CONE = 0xFFE8772E.toInt()
    private val TENNIS = 0xFFCFE04A.toInt()
    private val BOARD = 0x44E8EEF2
    private val WALL = 0x33A9B6C0
    private val FLAT = V3.FWD
    private val TOE = v(0, -0.65, 1).norm()

    private fun sinD(d: Float) = sin(rad(d))
    private fun cosD(d: Float) = cos(rad(d))
    private fun rotY(deg: Float, p: V3) = Rot.y(deg).apply(p)
    private fun f(x: Number, z: Number) = v(x, A, z)
    private fun up(p: V3, h: Float) = v(p.x, A + h, p.z)
    private fun smooth(t: Float): Float { val u = t.coerceIn(0f, 1f); return u * u * (3 - 2 * u) }

    // =====================================================================================
    // Bola: canal guardado no `grip` das pernas (o boneco não usa esse campo).
    // legL.grip = posição no mundo (ou deslocamento da mão, quando presa) + OFF;
    // legR.grip = (peso na mão direita, peso na mão esquerda, 0) + OFF.
    // Centro da bola = w + mãoD * r + mãoE * l → interpola reto entre as poses-chave.
    // =====================================================================================

    private val OFF = v(0, 10, 0)

    private data class BallAt(val w: V3, val r: Float = 0f, val l: Float = 0f) {
        fun mirrored() = BallAt(w.mirrorX(), l, r)
    }

    private fun inR(off: V3 = v(0, -BR - 0.03f, 0.02)) = BallAt(off, r = 1f)
    private fun inL(off: V3 = v(0, -BR - 0.03f, 0.02)) = BallAt(off, l = 1f)
    private fun inBoth(off: V3 = v(0, 0, 0.09)) = BallAt(off, r = 0.5f, l = 0.5f)
    private fun free(p: V3) = BallAt(p)

    private fun Limb.withGrip(g: V3): Limb = when (this) { is Fk -> copy(grip = g); is Ik -> copy(grip = g) }

    private fun Pose.ball(b: BallAt?): Pose = if (b == null) this else
        copy(legL = legL.withGrip(b.w + OFF), legR = legR.withGrip(v(b.r, b.l, 0) + OFF))

    private fun ballProp(radius: Float = BR, color: Int = ORANGE) = Prop { s ->
        val gw = s.pose.legL.grip
        val ga = s.pose.legR.grip
        if (gw == null || ga == null) emptyList() else {
            val w = gw - OFF
            val a = ga - OFF
            val c = w + s.hand(Side.R) * a.x + s.hand(Side.L) * a.y
            listOf(sphere(c, radius, color), Rod(c - v(radius * 0.98f, 0, 0), c + v(radius * 0.98f, 0, 0), 0.004f, 0xFF3A2216.toInt()))
        }
    }

    /** Bola de drible ligada à altura da mão: mão em [hi] = bola na mão; mão em [lo] = bola no chão. */
    private fun dribbleBall(side: Side, lo: Float, hi: Float) = Prop { s ->
        val h = s.hand(side)
        val t = ((hi - h.y) / (hi - lo)).coerceIn(0f, 1f)
        val top = h + v(0, -BR - 0.03f, 0.02)
        val floor = v(h.x, BR, h.z + 0.03f)
        listOf(sphere(lerp(top, floor, t), BR, ORANGE))
    }

    /** Pose-chave com bola. */
    private data class K(val p: Pose, val b: BallAt?, val move: Float, val hold: Float = 0f, val effort: Float = 0.5f, val ease: Ease = Ease.IN_OUT) {
        fun mirrored() = copy(p = p.mirrored(), b = b?.mirrored())
    }

    private fun MotionBuilder.emit(ks: List<K>) = ks.forEach { key(it.p.ball(it.b), it.hold, it.move, it.effort, it.ease) }

    private fun handW(p: Pose, s: Side) = Rig.solve(p).hand(s)
    private fun shoulderW(p: Pose, s: Side) = Rig.solve(p).arm(s).root

    // =====================================================================================
    // Aparelhos e quadra
    // =====================================================================================

    /** Cesta: aro em (x, 3,05, z), tabela atrás (+z), poste. */
    private fun hoop(z: Float, x: Float = 0f): StaticProp {
        val out = mutableListOf<Shape>()
        val c = v(x, RIM_Y, z)
        val n = 14
        val r = 0.23f
        for (i in 0 until n) {
            val a0 = 2 * PIf * i / n
            val a1 = 2 * PIf * (i + 1) / n
            out += Rod(c + v(r * cos(a0), 0, r * sin(a0)), c + v(r * cos(a1), 0, r * sin(a1)), 0.011f, RIM)
        }
        for (i in 0 until 8) {
            val a = 2 * PIf * i / 8
            val a2 = a + PIf / 8
            out += Cable(c + v(r * cos(a), 0, r * sin(a)), c + v(0.14f * cos(a2), -0.42f, 0.14f * sin(a2)), 1.2f, NET)
        }
        val bz = z + r + 0.15f
        out += Box(v(x, RIM_Y + 0.25f, bz), Rot.I, v(0.9f, 0.53f, 0.012f), BOARD)
        val tl = v(x - 0.9f, RIM_Y + 0.78f, bz); val tr = v(x + 0.9f, RIM_Y + 0.78f, bz)
        val bl = v(x - 0.9f, RIM_Y - 0.28f, bz); val br = v(x + 0.9f, RIM_Y - 0.28f, bz)
        for ((a, b) in listOf(tl to tr, tr to br, br to bl, bl to tl)) out += Rod(a, b, 0.012f, 0xFFE8EEF2.toInt())
        // Quadrado da tabela
        val sq = listOf(v(x - 0.3f, RIM_Y + 0.02f, bz), v(x + 0.3f, RIM_Y + 0.02f, bz), v(x + 0.3f, RIM_Y + 0.47f, bz), v(x - 0.3f, RIM_Y + 0.47f, bz))
        for (i in 0 until 4) out += Rod(sq[i], sq[(i + 1) % 4], 0.008f, 0xFFE8EEF2.toInt())
        out += Rod(c + v(0, 0, r), v(x, RIM_Y, bz), 0.014f, RIM)
        out += Rod(v(x, RIM_Y + 0.2f, bz), v(x, RIM_Y + 0.2f, bz + 0.45f), 0.045f, Palette.FRAME)
        out += Rod(v(x, 0, bz + 0.45f), v(x, RIM_Y + 0.2f, bz + 0.45f), 0.07f, Palette.FRAME)
        out += Box(v(x, 0.04f, bz + 0.45f), Rot.I, v(0.22f, 0.04f, 0.22f), Palette.FRAME)
        return static(out)
    }

    private fun cone(x: Float, z: Float): List<Shape> = listOf(
        disc(v(x, 0.01, z), V3.UP, 0.12f, 0.02f, CONE, seeThrough = false),
        capsule(v(x, 0.02, z), v(x, 0.24, z), 0.05f, CONE, extra = 0f),
    )

    private fun cones(vararg xz: Pair<Float, Float>) = static(xz.flatMap { (x, z) -> cone(x, z) })

    /** Linha da quadra ao longo de x. */
    private fun lineX(z: Float, half: Float = 1.2f, x: Float = 0f) = Box(v(x, 0.004, z), Rot.I, v(half, 0.004f, 0.025f), LINE)
    private fun lineZ(x: Float, z0: Float, z1: Float) = Box(v(x, 0.004, (z0 + z1) / 2), Rot.I, v(0.025f, 0.004f, (z1 - z0) / 2), LINE)

    private fun ladder(z0: Float, z1: Float, half: Float = 0.25f): StaticProp {
        val out = mutableListOf<Shape>()
        out += Rod(v(half, 0.01, z0), v(half, 0.01, z1), 0.01f, 0xFFE3C84A.toInt())
        out += Rod(v(-half, 0.01, z0), v(-half, 0.01, z1), 0.01f, 0xFFE3C84A.toInt())
        var z = z0
        while (z <= z1 + 1e-3f) { out += Rod(v(-half, 0.01, z), v(half, 0.01, z), 0.01f, 0xFFE3C84A.toInt()); z += 0.45f }
        return static(out)
    }

    private fun wall(z: Float) = static(
        Box(v(0, 1.3, z + 0.05f), Rot.I, v(1.2f, 1.3f, 0.05f), WALL),
        Rod(v(-1.2, 0, z), v(1.2, 0, z), 0.01f, Palette.FRAME),
        Rod(v(-1.2, 2.6, z), v(1.2, 2.6, z), 0.01f, Palette.FRAME),
    )

    // =====================================================================================
    // Base em pé com os pés em pontos do mundo
    // =====================================================================================

    /** Pose com os pés em [l]/[r] (mundo); quadril sobre o meio dos pés, recuado conforme o [pitch]. */
    private fun standOn(
        l: V3, r: V3, y: Float, pitch: Float, yaw: Float = 0f, flex: Float = 0f, roll: Float = 0f, twist: Float = 0f,
        back: Float = Float.NaN, endL: V3? = null, endR: V3? = null, neck: Float = Float.NaN, reach: Float = 0.85f,
    ): Pose {
        val mid = (l + r) * 0.5f
        val fwd = rotY(yaw, V3.FWD)
        val b = if (back.isNaN()) 0.1f * pitch / 30f else back
        val root0 = v(mid.x, y, mid.z) - fwd * b
        var yy = y
        for ((a, s) in listOf(l to 1f, r to -1f)) {
            val hip = root0 + rotY(yaw, v(Body.HIP_HALF * s, 0, 0))
            val dx = a.x - hip.x; val dz = a.z - hip.z
            val r2 = reach * reach - dx * dx - dz * dz
            if (r2 > 0) yy = minOf(yy, a.y + sqrt(r2))
        }
        val liftedL = l.y > A + 0.02f
        val liftedR = r.y > A + 0.02f
        val eL = endL ?: rotY(yaw, if (liftedL) v(0.1, -0.5, 1).norm() else v(0.2, 0, 1).norm())
        val eR = endR ?: rotY(yaw, if (liftedR) v(-0.1, -0.5, 1).norm() else v(-0.2, 0, 1).norm())
        return Pose(root = v(root0.x, yy, root0.z), yaw = yaw, pitch = pitch, flex = flex, roll = roll, twist = twist,
            neckFlex = if (neck.isNaN()) -pitch * 0.6f else neck)
            .copy(legL = Ik(l, Frame.WORLD, rotY(yaw, v(0.3, 0, 1)), eL), legR = Ik(r, Frame.WORLD, rotY(yaw, v(-0.3, 0, 1)), eR))
    }

    /** Pés atuais para sequências de passos. */
    private class Feet(var l: V3, var r: V3)

    /**
     * Um passo: levanta o pé [side] até o meio do caminho e o apoia em [to]. [upper] põe braços/bola.
     */
    private fun MotionBuilder.stepFoot(
        ft: Feet, side: Side, to: V3, y: Float, pitch: Float, lift: Float = 0.1f, dt: Float = 0.22f, yaw: Float = 0f,
        effort: Float = 0.6f, upper: (Pose) -> Pose = { it }, upperMid: (Pose) -> Pose = upper, midY: Float = y,
    ) {
        val from = if (side == Side.L) ft.l else ft.r
        val mid = lerp(from, to, 0.5f).let { v(it.x, A + lift, it.z) }
        val p1 = if (side == Side.L) standOn(mid, ft.r, midY, pitch, yaw) else standOn(ft.l, mid, midY, pitch, yaw)
        key(upperMid(p1), hold = 0f, move = dt, effort = effort)
        if (side == Side.L) ft.l = to else ft.r = to
        key(upper(standOn(ft.l, ft.r, y, pitch, yaw)), hold = 0f, move = dt, effort = effort)
    }

    // Braços
    private val READY = fk(D.dir(40, 20), 75f)
    private fun armsDef(p: Pose) = p.copy(armL = fk(D.dir(105, 15), 35f), armR = mirror(fk(D.dir(60, 75), 30f)))

    /** Braço pela direção no plano sagital: [ang] positivo = à frente. */
    private fun swingArm(ang: Float, bend: Float, out: Float = 10f): Limb {
        val a = rad(ang); val o = rad(out)
        return fk(v(sin(o), -cos(a) * cos(o), sin(a) * cos(o)).norm(), bend)
    }

    private fun runArms(p: Pose, lFwd: Boolean, amp: Float = 40f) =
        p.copy(armL = swingArm(if (lFwd) amp else -amp, 85f), armR = mirror(swingArm(if (lFwd) -amp else amp, 85f)))

    // =====================================================================================
    // DRIBLE (parado, mãos em IK no mundo)
    // =====================================================================================

    private fun dribStance(x: Float = 0f, lz: Float = 0f, rz: Float = 0f, w: Float = 0.24f, y: Float = 0.76f, pitch: Float = 30f) =
        standOn(f(x + w, lz), f(x - w, rz), y, pitch, flex = 6f, neck = -22f)

    private fun hR(x: Number, y: Number, z: Number) = ik(x, y, z, pole = v(-0.6, -0.4, -1))
    private fun hL(x: Number, y: Number, z: Number) = ik(x, y, z, pole = v(0.6, -0.4, -1))

    fun driblePound() = motion(View.DESTAQUE) {
        val s = dribStance()
        val sh = shoulderW(s, Side.R)
        val guard = fk(D.dir(75, 20), 70f)
        val top = s.copy(armL = guard, armR = hR(sh.x - 0.17f, sh.y - 0.43f, sh.z + 0.2f))
        val bot = s.copy(root = s.root + v(0, -0.02, 0), armL = guard, armR = hR(sh.x - 0.17f, sh.y - 0.53f, sh.z + 0.24f))
        val floor = handW(bot, Side.R).let { v(it.x, BR, it.z + 0.03f) }
        prop(ballProp())
        repeat(2) {
            key(top.ball(inR()), hold = 0.02f, move = 0.2f, effort = 0.8f, ease = Ease.IN)
            key(bot.ball(free(floor)), hold = 0f, move = 0.2f, effort = 1f, ease = Ease.OUT)
        }
        hidden += View.CIMA
    }

    fun dribleCrossover() = motion(View.FRENTE) {
        val s = dribStance(w = 0.28f)
        val shR = shoulderW(s, Side.R); val shL = shoulderW(s, Side.L)
        val holdR = hR(shR.x - 0.12f, shR.y - 0.5f, shR.z + 0.14f)
        val holdL = hL(shL.x + 0.12f, shL.y - 0.5f, shL.z + 0.14f)
        val pushR = hR(shR.x + 0.08f, shR.y - 0.58f, shR.z + 0.2f)
        val pushL = hL(shL.x - 0.08f, shL.y - 0.58f, shL.z + 0.2f)
        val waitR = hR(shR.x - 0.08f, shR.y - 0.42f, shR.z + 0.2f)
        val waitL = hL(shL.x + 0.08f, shL.y - 0.42f, shL.z + 0.2f)
        val kR = s.copy(armR = holdR, armL = waitL, roll = 3f)
        val xR = s.copy(armR = pushR, armL = waitL)
        val kL = s.copy(armR = waitR, armL = holdL, roll = -3f)
        val xL = s.copy(armR = waitR, armL = pushL)
        val mid = (handW(xR, Side.R) + handW(xL, Side.L)) * 0.5f
        val floor = v(0, BR, mid.z + 0.05f)
        prop(ballProp())
        key(kR.ball(inR()), hold = 0.05f, move = 0.22f, effort = 0.8f)
        key(xR.ball(free(floor)), hold = 0f, move = 0.22f, effort = 1f, ease = Ease.OUT)
        key(kL.ball(inL()), hold = 0.05f, move = 0.22f, effort = 0.8f)
        key(xL.ball(free(floor)), hold = 0f, move = 0.22f, effort = 1f, ease = Ease.OUT)
        hidden += View.CIMA
    }

    fun dribleEntreAsPernas() = motion(View.DESTAQUE) {
        // Base A: pé esquerdo à frente; a bola passa da direita para a esquerda entre os pés.
        val a = standOn(f(0.27, 0.32), f(-0.27, -0.26), 0.72f, 24f, flex = 6f, neck = -20f)
        val shR = shoulderW(a, Side.R); val shL = shoulderW(a, Side.L)
        val holdR = hR(shR.x - 0.14f, shR.y - 0.52f, shR.z + 0.0f)
        val pushR = hR(shR.x + 0.02f, shR.y - 0.6f, shR.z + 0.02f)
        val waitL = hL(shL.x + 0.16f, shL.y - 0.5f, shL.z + 0.05f)
        val holdL = hL(shL.x + 0.16f, shL.y - 0.54f, shL.z + 0.02f)
        val a1 = a.copy(armR = holdR, armL = waitL)
        val a2 = a.copy(armR = pushR, armL = waitL)
        val a3 = a.copy(armR = hR(shR.x - 0.1f, shR.y - 0.45f, shR.z + 0.05f), armL = holdL)
        val floorA = v(0, BR, 0.03)
        // Troca dos pés (pequeno salto) e o mesmo do outro lado.
        val hop = standOn(up(f(0.27, 0.03), 0.06f), up(f(-0.27, 0.03), 0.06f), 0.78f, 24f, flex = 6f, neck = -20f)
        val b = a.mirrored()
        val hop1 = hop.copy(armR = a3.armR, armL = holdL)
        val b1 = b.copy(armR = mirror(waitL), armL = mirror(holdR))
        val b2 = b.copy(armR = mirror(waitL), armL = mirror(pushR))
        val b3 = b.copy(armR = mirror(holdL), armL = mirror(a3.armR))
        val hop2 = hop.copy(armR = mirror(holdL), armL = mirror(a3.armR))
        prop(ballProp())
        key(a1.ball(inR()), hold = 0.05f, move = 0.24f, effort = 0.8f)
        key(a2.ball(free(floorA)), hold = 0f, move = 0.24f, effort = 1f, ease = Ease.OUT)
        key(a3.ball(inL()), hold = 0.02f, move = 0.18f, effort = 0.6f)
        key(hop1.ball(inL()), hold = 0f, move = 0.18f, effort = 0.6f)
        key(b1.ball(inL()), hold = 0.05f, move = 0.24f, effort = 0.8f)
        key(b2.ball(free(floorA.mirrorX())), hold = 0f, move = 0.24f, effort = 1f, ease = Ease.OUT)
        key(b3.ball(inR()), hold = 0.02f, move = 0.18f, effort = 0.6f)
        key(hop2.ball(inR()), hold = 0f, move = 0.18f, effort = 0.6f)
        hidden += View.CIMA
    }

    fun driblePorTras() = motion(View.TRAS) {
        val s = dribStance(w = 0.28f, y = 0.8f, pitch = 14f)
        val shR = shoulderW(s, Side.R); val shL = shoulderW(s, Side.L)
        val side = hR(shR.x - 0.16f, shR.y - 0.5f, shR.z + 0.1f)
        val wrap = ik(-0.04, 0.84, -0.27, pole = v(-1, 0.2, -0.2))
        val follow = ik(0.08, 0.86, -0.24, pole = v(-1, 0.2, -0.2))
        val waitL = hL(shL.x + 0.14f, shL.y - 0.45f, shL.z + 0.16f)
        val catchL = hL(shL.x + 0.18f, shL.y - 0.52f, shL.z + 0.14f)
        val k1 = s.copy(armR = side, armL = waitL)
        val k2 = s.copy(armR = wrap, armL = waitL, twist = -10f)
        val k3 = s.copy(armR = follow, armL = catchL, twist = -6f)
        val k4 = s.copy(armR = side, armL = catchL)
        val floor = v(0.5, BR, 0.1)
        // Volta pela frente (crossover) para recomeçar.
        val x1 = s.copy(armR = side, armL = hL(shL.x - 0.08f, shL.y - 0.58f, shL.z + 0.2f))
        val floorX = v(0, BR, handW(x1, Side.L).z + 0.05f)
        prop(ballProp())
        key(k1.ball(inR()), hold = 0.1f, move = 0.25f, effort = 0.6f)
        key(k2.ball(inR(v(0.02, -BR - 0.02f, -0.07))), hold = 0f, move = 0.16f, effort = 1f)
        key(k3.ball(free(v(0.34, 0.5, -0.3))), hold = 0f, move = 0.14f, effort = 0.8f, ease = Ease.LINEAR)
        key(k3.ball(free(floor)), hold = 0f, move = 0.22f, effort = 0.8f, ease = Ease.OUT)
        key(k4.ball(inL()), hold = 0.1f, move = 0.22f, effort = 0.6f)
        key(x1.ball(free(floorX)), hold = 0f, move = 0.22f, effort = 0.8f, ease = Ease.OUT)
        hidden += View.CIMA
    }

    fun dribleDuasBolas() = motion(View.FRENTE) {
        val s = dribStance(w = 0.26f)
        val shR = shoulderW(s, Side.R); val shL = shoulderW(s, Side.L)
        val tR = hR(shR.x - 0.12f, shR.y - 0.44f, shR.z + 0.12f)
        val bR = hR(shR.x - 0.12f, shR.y - 0.57f, shR.z + 0.15f)
        val tL = hL(shL.x + 0.12f, shL.y - 0.44f, shL.z + 0.12f)
        val bL = hL(shL.x + 0.12f, shL.y - 0.57f, shL.z + 0.15f)
        val hi = handW(s.copy(armR = tR), Side.R).y
        val lo = handW(s.copy(armR = bR), Side.R).y
        prop(dribbleBall(Side.R, lo, hi), dribbleBall(Side.L, lo, hi))
        // Juntas (2x) e alternadas (2x).
        repeat(2) {
            key(s.copy(armR = tR, armL = tL), hold = 0.02f, move = 0.2f, effort = 0.8f, ease = Ease.IN)
            key(s.copy(armR = bR, armL = bL), hold = 0f, move = 0.2f, effort = 1f, ease = Ease.OUT)
        }
        repeat(2) {
            key(s.copy(armR = tR, armL = bL), hold = 0.02f, move = 0.2f, effort = 0.9f)
            key(s.copy(armR = bR, armL = tL), hold = 0.02f, move = 0.2f, effort = 0.9f)
        }
        hidden += View.CIMA
    }

    fun dribleBolaDeTenis() = motion(View.DESTAQUE) {
        val s = dribStance(y = 0.8f, pitch = 24f)
        val shR = shoulderW(s, Side.R); val shL = shoulderW(s, Side.L)
        val tR = hR(shR.x - 0.12f, shR.y - 0.44f, shR.z + 0.12f)
        val bR = hR(shR.x - 0.12f, shR.y - 0.57f, shR.z + 0.15f)
        val lowL = ik(shL.x + 0.06f, shL.y - 0.38f, shL.z + 0.3f, pole = v(0.6, -1, 0))
        val highL = ik(shL.x + 0.04f, shL.y - 0.12f, shL.z + 0.38f, pole = v(0.6, -1, 0))
        val midL = ik(shL.x + 0.05f, shL.y - 0.28f, shL.z + 0.34f, pole = v(0.6, -1, 0))
        val hi = handW(s.copy(armR = tR), Side.R).y
        val lo = handW(s.copy(armR = bR), Side.R).y
        val hand = handW(s.copy(armL = highL), Side.L)
        prop(dribbleBall(Side.R, lo, hi), ballProp(0.034f, TENNIS))
        val on = inL(v(0, 0.045, 0.01))
        key(s.copy(armR = tR, armL = lowL).ball(on), hold = 0f, move = 0.2f, effort = 0.8f, ease = Ease.IN)
        key(s.copy(armR = bR, armL = highL).ball(on), hold = 0f, move = 0.2f, effort = 1f, ease = Ease.OUT)
        key(s.copy(armR = tR, armL = midL).ball(free(hand + v(0, 0.35, 0))), hold = 0f, move = 0.2f, effort = 0.8f, ease = Ease.IN)
        key(s.copy(armR = bR, armL = midL).ball(free(hand + v(0, 0.5, 0))), hold = 0f, move = 0.2f, effort = 1f, ease = Ease.OUT)
        key(s.copy(armR = tR, armL = midL).ball(free(hand + v(0, 0.3, 0))), hold = 0f, move = 0.2f, effort = 0.8f, ease = Ease.IN)
        key(s.copy(armR = bR, armL = highL).ball(on), hold = 0f, move = 0.2f, effort = 1f, ease = Ease.OUT)
        hidden += View.CIMA
    }

    fun dribleZigueZague() = motion(View.DESTAQUE) {
        // Troca de lado diante do cone: drible com a mão de fora, crossover e passo lateral.
        val sA = dribStance(x = 0.38f, w = 0.24f)   // à esquerda do cone, bola na mão esquerda
        val sB = dribStance(x = -0.38f, w = 0.24f)  // à direita do cone, bola na mão direita
        fun arms(s: Pose, ballL: Boolean, push: Boolean): Pose {
            val shR = shoulderW(s, Side.R); val shL = shoulderW(s, Side.L)
            return if (ballL) s.copy(
                armL = if (push) hL(shL.x - 0.06f, shL.y - 0.58f, shL.z + 0.2f) else hL(shL.x + 0.12f, shL.y - 0.46f, shL.z + 0.14f),
                armR = hR(shR.x + 0.02f, shR.y - 0.32f, shR.z + 0.32f),
            ) else s.copy(
                armR = if (push) hR(shR.x + 0.06f, shR.y - 0.58f, shR.z + 0.2f) else hR(shR.x - 0.12f, shR.y - 0.46f, shR.z + 0.14f),
                armL = hL(shL.x - 0.02f, shL.y - 0.32f, shL.z + 0.32f),
            )
        }
        // Passo lateral: pé direito sai primeiro, o esquerdo acompanha.
        prop(ballProp(), cones(0f to 0.7f, 1.05f to -0.5f, -1.05f to -0.5f))
        val a1 = arms(sA, true, false)
        key(a1.ball(inL()), hold = 0.05f, move = 0.2f, effort = 0.7f)
        val aPush = arms(sA, true, true)
        key(aPush.ball(free(v(0.2, BR, handW(aPush, Side.L).z + 0.05f))), hold = 0f, move = 0.22f, effort = 1f)
        // pé direito sai para a direita com a bola chegando na direita
        val mid1 = arms(standOn(f(0.62, 0), up(f(-0.15, 0), 0.08f), 0.76f, 30f, flex = 6f, neck = -22f), false, false)
        key(mid1.ball(inR()), hold = 0f, move = 0.2f, effort = 0.8f)
        val b1 = arms(sB, false, false)
        val b1mid = arms(standOn(up(f(0.15, 0), 0.06f), f(-0.62, 0), 0.76f, 30f, flex = 6f, neck = -22f), false, false)
        key(b1mid.ball(inR()), hold = 0f, move = 0.2f, effort = 0.7f)
        key(b1.ball(inR()), hold = 0.05f, move = 0.2f, effort = 0.7f)
        val bPush = arms(sB, false, true)
        key(bPush.ball(free(v(-0.2, BR, handW(bPush, Side.R).z + 0.05f))), hold = 0f, move = 0.22f, effort = 1f)
        val mid2 = arms(standOn(up(f(0.15, 0), 0.08f), f(-0.62, 0), 0.76f, 30f, flex = 6f, neck = -22f), true, false)
        key(mid2.ball(inL()), hold = 0f, move = 0.2f, effort = 0.8f)
        val a1mid = arms(standOn(f(0.62, 0), up(f(-0.15, 0), 0.06f), 0.76f, 30f, flex = 6f, neck = -22f), true, false)
        key(a1mid.ball(inL()), hold = 0f, move = 0.2f, effort = 0.7f)
    }

    // =====================================================================================
    // MANEJO
    // =====================================================================================

    fun bolaAoRedorDoCorpo() = motion(View.DESTAQUE) {
        val base = standOn(f(0.15, 0), f(-0.15, 0), 0.93f, 4f, neck = 0f)
        val c = v(0, 0.98, base.root.z + 0.02f)
        val rad0 = 0.36f
        // Ângulo a partir da frente, girando para a direita do atleta (visto de cima: frente → direita → trás → esquerda).
        fun pt(a: Float, rr: Float = rad0) = c + v(-rr * sinD(a), 0, rr * cosD(a))
        fun handAt(a: Float, s: Side): Limb {
            val p = pt(a, 0.3f) + v(0, -0.05, 0)
            val sgn = if (s == Side.L) 1f else -1f
            return ik(p.x, p.y, p.z, pole = v(sgn * 1f, -0.3f, -0.2f))
        }
        data class St(val aR: Float, val aL: Float, val ball: Float, val wR: Float, val wL: Float)
        val seq = listOf(
            St(12f, -12f, 0f, 0.5f, 0.5f),
            St(60f, -40f, 60f, 1f, 0f),
            St(118f, -95f, 118f, 1f, 0f),
            St(168f, 192f - 360f, 180f, 0.5f, 0.5f),
            St(118f, 240f - 360f, 240f, 0f, 1f),
            St(60f, 300f - 360f, 300f, 0f, 1f),
        )
        prop(ballProp())
        for (st in seq) {
            val p = base.copy(armR = handAt(st.aR, Side.R), armL = handAt(st.aL, Side.L))
            val b = if (st.wR == 0.5f) inBoth(v(0, 0.02, 0) + (pt(st.ball) - pt(st.ball, 0.3f)))
            else if (st.wR == 1f) inR(pt(st.ball) - pt(st.ball, 0.3f) + v(0, 0.06, 0))
            else inL(pt(st.ball) - pt(st.ball, 0.3f) + v(0, 0.06, 0))
            key(p.ball(b), hold = 0.02f, move = 0.3f, effort = 0.6f, ease = Ease.LINEAR)
        }
        hidden += View.CIMA
    }

    fun figura8() = motion(View.DESTAQUE) {
        val base = standOn(f(0.4, 0.0), f(-0.4, 0.0), 0.64f, 42f, flex = 8f, neck = -30f)
        val sk = Rig.solve(base)
        val kL = sk.leg(Side.L).mid; val kR = sk.leg(Side.R).mid
        val y = kL.y - 0.02f
        val rr = 0.24f
        fun around(k: V3, deg: Float) = v(k.x + rr * sinD(deg), y, k.z + rr * cosD(deg)) // 0 = frente, 90 = +x
        // Pontos da bola: entre as pernas (x=0), em volta de cada joelho.
        val between = v(0, y, (kL.z + kR.z) / 2)
        val pts = listOf(
            around(kR, 0f) to Side.R, between to null, around(kL, 180f) to Side.L, around(kL, 90f) to Side.L,
            around(kL, 0f) to Side.L, between to null, around(kR, 180f) to Side.R, around(kR, -90f) to Side.R,
        )
        val restR = ik(kR.x - 0.05f, y + 0.18f, kR.z + 0.3f, pole = v(-1, 0, -0.3))
        val restL = ik(kL.x + 0.05f, y + 0.18f, kL.z + 0.3f, pole = v(1, 0, -0.3))
        prop(ballProp())
        for ((p, s) in pts) {
            val top = p + v(0, BR + 0.0f, 0)
            val pose = when (s) {
                Side.R -> base.copy(armR = ik(top.x, top.y, top.z, pole = v(-1, 0, -0.3)), armL = restL)
                Side.L -> base.copy(armL = ik(top.x, top.y, top.z, pole = v(1, 0, -0.3)), armR = restR)
                null -> base.copy(
                    armR = ik(top.x - 0.1f, top.y - 0.02f, top.z, pole = v(-1, 0, -0.3)),
                    armL = ik(top.x + 0.1f, top.y - 0.02f, top.z, pole = v(1, 0, -0.3)),
                )
            }
            val b = when (s) { Side.R -> inR(v(0, -BR, 0)); Side.L -> inL(v(0, -BR, 0)); null -> inBoth(v(0, -BR + 0.02f, 0)) }
            key(pose.ball(b), hold = 0f, move = 0.28f, effort = 0.6f, ease = Ease.LINEAR)
        }
        hidden += View.CIMA
    }

    // =====================================================================================
    // ARREMESSO (braços em IK no referencial do peito)
    // =====================================================================================

    private fun cR(x: Number, y: Number, z: Number) = ik(x, y, z, Frame.CHEST, pole = v(-0.5, -1, -0.1))
    private fun cL(x: Number, y: Number, z: Number) = ik(x, y, z, Frame.CHEST, pole = v(0.8, -1, -0.2))

    private val CHEST_R = cR(-0.08, -0.14, 0.28)
    private val CHEST_L = cL(0.1, -0.12, 0.26)
    private val LOAD_R = cR(-0.06, -0.02, 0.27)
    private val LOAD_L = cL(0.08, 0.04, 0.24)
    private val SET_R = cR(-0.08, 0.2, 0.2)
    private val SET_L = cL(0.05, 0.24, 0.17)
    private val REL_R = cR(-0.13, 0.44, 0.32)
    private val REL_L = cL(0.1, 0.26, 0.2)
    private val REST_L = cL(0.2, -0.42, 0.1)
    private val BALL_ON_R = inR(v(0.01, 0.12, 0.03))

    private val SH_L = f(0.13, -0.03)
    private val SH_R = f(-0.15, 0.05)

    /**
     * Arremesso: base → carga → ponto de arremesso → soltura (salto opcional) → finalização enquanto a bola
     * voa até o aro em [hoopZ]. [oneHand] = mão de apoio fora da bola (form shooting).
     */
    private fun shotKeys(hoopZ: Float, jump: Float, oneHand: Boolean, withBall: Boolean, toes: Boolean = false, prelude: List<K> = emptyList()): List<K> {
        fun st(y: Float, pitch: Float, lift: Float = 0f, toe: Boolean = false) =
            standOn(if (lift > 0) SH_L + v(0, lift, 0) else SH_L, if (lift > 0) SH_R + v(0, lift, 0) else SH_R, y, pitch,
                endL = if (toe || lift > 0) TOE else null, endR = if (toe || lift > 0) TOE.mirrorX() else null, neck = -6f)
        val lh = { l: Limb -> if (oneHand) REST_L else l }
        val base = st(0.93f, 4f).copy(armR = CHEST_R, armL = lh(CHEST_L))
        val load = st(0.79f, 14f).copy(armR = LOAD_R, armL = lh(LOAD_L))
        val set = st(0.88f, 6f).copy(armR = SET_R, armL = lh(SET_L))
        val rel = (if (jump > 0) st(0.95f + jump, 0f, lift = jump) else st(if (toes) 0.97f else 0.94f, 0f, lift = if (toes) 0.05f else 0f, toe = toes))
            .copy(armR = REL_R, armL = lh(REL_L))
        val fol = (if (jump > 0) st(0.95f + jump * 0.6f, 0f, lift = jump * 0.6f) else st(0.93f, 0f)).copy(armR = REL_R, armL = lh(REL_L))
        val land = st(0.88f, 6f).copy(armR = REL_R, armL = lh(REL_L))
        val rim = v(0, RIM_Y + 0.08f, hoopZ)
        val relBall = handW(rel, Side.R) + v(0, 0.14, 0.03)
        val apex = v(relBall.x * 0.5f, maxOf(RIM_Y + 0.35f + hoopZ * 0.12f, relBall.y + 0.6f), (relBall.z + hoopZ) * 0.5f)
        val hold = if (oneHand) BALL_ON_R else inBoth(v(0, 0.02, 0.09))
        val b = { x: BallAt -> if (withBall) x else null }
        val out = mutableListOf<K>()
        if (prelude.isEmpty()) out += K(base, b(hold), 0.5f, hold = 0.35f, effort = 0.2f)
        else out += prelude
        out += K(load, b(BALL_ON_R), 0.26f, hold = 0.05f, effort = 0.8f)
        out += K(set, b(BALL_ON_R), 0.2f, effort = 1f, ease = Ease.LINEAR)
        out += K(rel, b(BALL_ON_R), if (withBall) 0.3f else 0.35f, hold = 0.02f, effort = 1f, ease = Ease.OUT)
        out += K(fol, b(free(apex)), 0.3f, effort = 0.5f)
        out += K(land, b(free(rim)), 0.3f, hold = if (withBall) 0f else 0.6f, effort = 0.3f)
        if (withBall) out += K(land, free(v(0, RIM_Y - 0.6f, hoopZ)), 0.9f, effort = 0.2f)
        return out
    }

    private fun MotionBuilder.shotCams() { hidden += View.CIMA; hidden += View.FRENTE }

    fun formShooting() = motion(View.LADO) {
        prop(hoop(1.3f), ballProp())
        emit(shotKeys(1.3f, 0f, oneHand = true, withBall = true, toes = true))
        shotCams()
    }

    fun lanceLivre() = motion(View.LADO) {
        prop(hoop(2.6f), ballProp(), static(lineX(0.42f, 0.9f)))
        // Rotina: 2 dribles antes do arremesso.
        val base = standOn(SH_L, SH_R, 0.9f, 10f, neck = -12f)
        val dTop = base.copy(armR = cR(-0.2, -0.3, 0.34), armL = cL(0.2, -0.38, 0.14))
        val dBot = base.copy(armR = cR(-0.2, -0.46, 0.38), armL = cL(0.2, -0.38, 0.14))
        val floor = handW(dBot, Side.R).let { v(it.x, BR, it.z + 0.03f) }
        val gather = standOn(SH_L, SH_R, 0.93f, 4f, neck = -6f).copy(armR = CHEST_R, armL = CHEST_L)
        val pre = listOf(
            K(gather, inBoth(v(0, 0.02, 0.09)), 0.3f, hold = 0.3f, effort = 0.2f),
            K(dTop, inR(), 0.2f, effort = 0.4f, ease = Ease.IN),
            K(dBot, free(floor), 0.2f, effort = 0.4f, ease = Ease.OUT),
            K(dTop, inR(), 0.2f, effort = 0.4f, ease = Ease.IN),
            K(dBot, free(floor), 0.2f, effort = 0.4f, ease = Ease.OUT),
            K(dTop, inR(), 0.35f, effort = 0.4f),
            K(gather, inBoth(v(0, 0.02, 0.09)), 0.45f, hold = 0.4f, effort = 0.2f),
        )
        emit(shotKeys(2.6f, 0f, oneHand = false, withBall = true, toes = true, prelude = pre))
        shotCams()
    }

    fun catchAndShoot() = motion(View.LADO) {
        prop(hoop(2.4f), ballProp())
        // Autopasse: joga a bola à frente com giro, ela quica e volta; pequeno salto para receber de frente.
        val base = standOn(SH_L, SH_R, 0.92f, 6f, neck = -8f).copy(armR = CHEST_R, armL = CHEST_L)
        val toss = standOn(SH_L, SH_R, 0.88f, 12f, neck = -14f).copy(armR = cR(-0.09, -0.2, 0.52), armL = cL(0.09, -0.2, 0.52))
        val hop = standOn(SH_L + v(0, 0.07, 0), SH_R + v(0, 0.07, 0), 0.98f, 6f, endL = TOE, endR = TOE.mirrorX(), neck = -8f)
            .copy(armR = cR(-0.12, -0.02, 0.36), armL = cL(0.12, -0.02, 0.36))
        val catchP = standOn(SH_L, SH_R, 0.8f, 14f, neck = -8f).copy(armR = LOAD_R, armL = LOAD_L)
        val tossHand = handW(toss, Side.R)
        val pre = listOf(
            K(base, inBoth(v(0, 0.02, 0.09)), 0.35f, hold = 0.3f, effort = 0.2f),
            K(toss, inBoth(v(0, 0.02, 0.1)), 0.32f, effort = 0.5f, ease = Ease.OUT),
            K(toss, free(v(0, BR, tossHand.z + 0.55f)), 0.3f, effort = 0.3f, ease = Ease.LINEAR),
            K(hop, free(v(0, 0.75, 0.55)), 0.2f, effort = 0.6f),
            K(catchP, BALL_ON_R, 0.01f, effort = 0.8f),
        )
        emit(shotKeys(2.4f, 0.22f, oneHand = false, withBall = true, prelude = pre))
        shotCams()
    }

    fun arremessoAposDrible() = motion(View.LADO) {
        prop(hoop(2.2f), ballProp())
        // Dois dribles fortes com pequenos passos no lugar, parada e arremesso em suspensão.
        val d = standOn(SH_L, SH_R, 0.82f, 22f, neck = -16f)
        val top = d.copy(armR = cR(-0.24, -0.3, 0.36), armL = cL(0.22, -0.2, 0.2))
        val bot = d.copy(armR = cR(-0.24, -0.44, 0.42), armL = cL(0.22, -0.2, 0.2))
        val floor = handW(bot, Side.R).let { v(it.x, BR, it.z + 0.05f) }
        val gather = standOn(SH_L, SH_R, 0.82f, 14f, neck = -10f).copy(armR = CHEST_R, armL = CHEST_L)
        val pre = listOf(
            K(top, inR(), 0.2f, hold = 0.15f, effort = 0.6f, ease = Ease.IN),
            K(bot, free(floor), 0.2f, effort = 0.8f, ease = Ease.OUT),
            K(top, inR(), 0.2f, effort = 0.6f, ease = Ease.IN),
            K(bot, free(floor), 0.2f, effort = 0.8f, ease = Ease.OUT),
            K(gather, inBoth(v(0, 0.02, 0.09)), 0.2f, effort = 0.8f),
        )
        emit(shotKeys(2.2f, 0.24f, oneHand = false, withBall = true, prelude = pre))
        shotCams()
    }

    fun formShootingSemBola() = motion(View.LADO) {
        emit(shotKeys(1.5f, 0f, oneHand = false, withBall = false, toes = true))
        hidden += View.CIMA
    }

    // =====================================================================================
    // FINALIZAÇÃO (bandejas). Cesta em z = HZ; bandeja de direita pelo lado direito (x < 0).
    // =====================================================================================

    private val UP_R = cR(-0.12, 0.55, 0.2)
    private val PROT_L = cL(0.16, 0.18, 0.2)
    private val HIGH_R = cR(-0.1, 0.18, 0.24)
    private val HIGH_L = cL(0.04, 0.2, 0.22)
    private val HIGH_BALL = inBoth(v(0, 0.06, 0.08))

    /**
     * Passada 1-2 e bandeja de mão direita, saltando do pé esquerdo. Sai de [z0] e salta em [zt], lado [xb].
     * [arc] = floater (bola alta e suave). Volta andando ao ponto inicial.
     */
    private fun layupKeys(hoopZ: Float, xb: Float, z0: Float, zt: Float, withBall: Boolean, arc: Boolean = false): List<K> {
        val b = { x: BallAt -> if (withBall) x else null }
        val arms = { p: Pose -> p.copy(armR = CHEST_R, armL = CHEST_L) }
        val hb = inBoth(v(0, 0.02, 0.09))
        val ks = mutableListOf<K>()
        val dz = (zt - z0)
        val l0 = f(xb + 0.12f, z0); val r0 = f(xb - 0.12f, z0 - 0.08f)
        val rStep = f(xb - 0.1f, z0 + dz * 0.5f)
        val lPlant = f(xb + 0.1f, zt)
        ks += K(arms(standOn(l0, r0, 0.9f, 8f)), b(hb), 0.24f, hold = 0.3f, effort = 0.3f)
        ks += K(arms(standOn(l0, up(lerp(r0, rStep, 0.5f), 0.12f), 0.9f, 12f)), b(hb), 0.2f, effort = 0.5f)
        ks += K(arms(standOn(l0, rStep, 0.88f, 14f)), b(hb), 0.18f, effort = 0.6f)
        ks += K(arms(standOn(up(lerp(l0, lPlant, 0.5f), 0.14f), rStep, 0.88f, 14f)), b(hb), 0.18f, effort = 0.7f)
        // Último passo (o "dois"): baixa o quadril e leva a bola ao ombro direito.
        ks += K(standOn(lPlant, up(lerp(rStep, lPlant, 0.6f), 0.1f), 0.8f, 16f).copy(armR = HIGH_R, armL = HIGH_L), b(HIGH_BALL), 0.24f, effort = 1f)
        // Salto do pé esquerdo, joelho direito alto, braço direito estendido.
        val peak = standOn(up(f(xb + 0.1f, zt + 0.12f), 0.32f), v(xb - 0.12f, 0.86f, zt + 0.5f), 1.32f, 0f, endL = TOE, endR = v(0, -0.7, 1).norm(), neck = -20f)
            .copy(legR = Ik(v(xb - 0.12f, 0.86f, zt + 0.5f), Frame.WORLD, v(0, 0.3, 1), v(0, -0.7, 1).norm()))
            .copy(armR = if (arc) cR(-0.1, 0.5, 0.3) else UP_R, armL = PROT_L)
        ks += K(peak, b(inR(v(0, 0.11, 0.02))), 0.22f, hold = 0.05f, effort = 1f, ease = Ease.OUT)
        val zLand = zt + 0.35f
        val land = standOn(f(xb + 0.12f, zLand), f(xb - 0.12f, zLand + 0.05f), 0.84f, 10f).copy(armR = HIGH_R, armL = HIGH_L)
        val board = v(xb * 0.35f, RIM_Y + 0.35f, hoopZ + 0.2f)
        val apex = v(xb * 0.6f, RIM_Y + 0.75f, (zt + hoopZ) / 2)
        if (arc) {
            val mid = standOn(up(f(xb + 0.11f, zt + 0.25f), 0.15f), up(f(xb - 0.12f, zt + 0.3f), 0.2f), 1.1f, 4f).copy(armR = cR(-0.1, 0.5, 0.3), armL = PROT_L)
            ks += K(mid, b(free(apex)), 0.25f, effort = 0.4f)
            ks += K(land, b(free(v(0, RIM_Y + 0.15f, hoopZ))), 0.3f, effort = 0.3f)
        } else {
            val mid = standOn(up(f(xb + 0.11f, zt + 0.25f), 0.15f), up(f(xb - 0.12f, zt + 0.3f), 0.2f), 1.1f, 4f).copy(armR = UP_R, armL = PROT_L)
            ks += K(mid, b(free(board)), 0.25f, effort = 0.4f)
            ks += K(land, b(free(v(0, RIM_Y + 0.05f, hoopZ))), 0.3f, effort = 0.3f)
        }
        // Bola cai, quica e volta às mãos enquanto o atleta volta andando.
        val ft = Feet(f(xb + 0.12f, zLand), f(xb - 0.12f, zLand + 0.05f))
        ks += K(standOn(ft.l, ft.r, 0.9f, 6f).copy(armR = CHEST_R, armL = CHEST_L), b(free(v(xb * 0.4f, BR, hoopZ - 0.3f))), 0.3f, effort = 0.2f)
        val back1L = f(xb + 0.12f, (zLand + z0) / 2)
        ks += K(arms(standOn(up(lerp(ft.l, back1L, 0.5f), 0.08f), ft.r, 0.9f, 4f)), b(hb), 0.25f, effort = 0.2f)
        ks += K(arms(standOn(back1L, ft.r, 0.9f, 4f)), b(hb), 0.25f, effort = 0.2f)
        val back1R = f(xb - 0.12f, (zLand + z0) / 2 - 0.2f)
        ks += K(arms(standOn(back1L, up(lerp(ft.r, back1R, 0.5f), 0.08f), 0.9f, 4f)), b(hb), 0.25f, effort = 0.2f)
        ks += K(arms(standOn(back1L, back1R, 0.9f, 4f)), b(hb), 0.25f, effort = 0.2f)
        ks += K(arms(standOn(up(lerp(back1L, l0, 0.5f), 0.08f), back1R, 0.9f, 4f)), b(hb), 0.25f, effort = 0.2f)
        ks += K(arms(standOn(l0, back1R, 0.9f, 4f)), b(hb), 0.25f, effort = 0.2f)
        ks += K(arms(standOn(l0, up(lerp(back1R, r0, 0.5f), 0.08f), 0.9f, 4f)), b(hb), 0.25f, effort = 0.2f)
        return ks
    }

    fun bandejaDoisLados() = motion(View.DESTAQUE) {
        prop(hoop(1.2f), ballProp())
        val r = layupKeys(1.2f, -0.45f, -1.4f, 0.1f, true)
        emit(r)
        emit(r.map { it.mirrored() })
        shotCams()
    }

    fun bandejaSemBola() = motion(View.DESTAQUE) {
        val r = layupKeys(1.2f, -0.3f, -1.4f, 0.1f, false)
        emit(r)
        emit(r.map { it.mirrored() })
        hidden += View.CIMA
    }

    fun floater() = motion(View.DESTAQUE) {
        prop(hoop(2.1f), ballProp())
        emit(layupKeys(2.1f, -0.25f, -1.2f, 0.0f, true, arc = true))
        shotCams()
    }

    fun mikanDrill() = motion(View.TRAS) {
        val hz = 0.5f
        prop(hoop(hz), ballProp())
        // Lado direito (x < 0): salta do pé esquerdo, bandeja de direita.
        val gather = standOn(f(-0.26, 0.02), f(-0.5, -0.06), 0.84f, 10f, neck = -25f).copy(armR = HIGH_R, armL = HIGH_L)
        val jump = standOn(up(f(-0.28, 0.08), 0.3f), v(-0.5f, 0.88f, 0.4f), 1.3f, 0f, endL = TOE, neck = -30f)
            .copy(legR = Ik(v(-0.5f, 0.88f, 0.4f), Frame.WORLD, v(0, 0.3, 1), v(0, -0.7, 1).norm()))
            .copy(armR = cR(-0.08, 0.56, 0.16), armL = PROT_L)
        val land = standOn(f(-0.26, 0.04), f(-0.5, -0.04), 0.86f, 6f, neck = -30f).copy(armR = cR(-0.08, 0.45, 0.2), armL = cL(0.1, 0.42, 0.2))
        val step = standOn(up(f(0.05, 0.03), 0.1f), f(-0.46, -0.04), 0.88f, 6f, neck = -30f).copy(armR = cR(-0.1, 0.35, 0.24), armL = cL(0.1, 0.35, 0.24))
        val ks = listOf(
            K(gather, HIGH_BALL, 0.22f, hold = 0.1f, effort = 0.8f),
            K(jump, inR(v(0, 0.11, 0.02)), 0.24f, hold = 0.05f, effort = 1f, ease = Ease.OUT),
            K(land, free(v(-0.12, RIM_Y + 0.3f, hz + 0.18f)), 0.26f, effort = 0.4f),
            K(step, free(v(0, RIM_Y - 0.45f, hz)), 0.28f, effort = 0.4f),
        )
        emit(ks)
        emit(ks.map { it.mirrored() })
        shotCams()
    }

    fun bandejaReversa() = motion(View.DESTAQUE) {
        val hz = 0.9f
        prop(hoop(hz), ballProp())
        // Entra pela direita em diagonal, passa sob o aro e finaliza do lado esquerdo com a mão direita.
        val yaw = 48f
        fun at(t: Float, lat: Float, h: Float = 0f): V3 {
            val p0 = v(-1.05, 0, -0.55); val p1 = v(0.35, 0, 0.75)
            val c = lerp(p0, p1, t)
            val side = rotY(yaw, v(lat, 0, 0))
            return v(c.x + side.x, A + h, c.z + side.z)
        }
        val arms = { p: Pose -> p.copy(armR = CHEST_R, armL = CHEST_L) }
        val hb = inBoth(v(0, 0.02, 0.09))
        val ks = mutableListOf<K>()
        val l0 = at(0f, 0.12f); val r0 = at(-0.04f, -0.12f)
        ks += K(arms(standOn(l0, r0, 0.9f, 8f, yaw)), hb, 0.24f, hold = 0.3f, effort = 0.3f)
        ks += K(arms(standOn(l0, at(0.2f, -0.1f, 0.12f), 0.9f, 12f, yaw)), hb, 0.2f, effort = 0.5f)
        val rS = at(0.4f, -0.1f)
        ks += K(arms(standOn(l0, rS, 0.88f, 14f, yaw)), hb, 0.18f, effort = 0.6f)
        val lP = at(0.82f, 0.1f)
        ks += K(arms(standOn(at(0.6f, 0.1f, 0.14f), rS, 0.88f, 14f, yaw)), hb, 0.18f, effort = 0.7f)
        ks += K(standOn(lP, at(0.66f, -0.1f, 0.1f), 0.8f, 16f, yaw).copy(armR = HIGH_R, armL = HIGH_L), HIGH_BALL, 0.24f, effort = 1f)
        val kneeR = at(0.9f, -0.12f).let { it + rotY(yaw, v(0, 0, 0.38)) + v(0, 0.78, 0) }
        val peak = standOn(at(0.88f, 0.1f, 0.3f), kneeR, 1.3f, -4f, yaw, endL = rotY(yaw, TOE), neck = -30f)
            .copy(legR = Ik(kneeR, Frame.WORLD, rotY(yaw, v(0, 0.3, 1)), rotY(yaw, v(0, -0.7, 1).norm())))
            .copy(armR = cR(-0.34, 0.5, 0.0), armL = cL(0.18, 0.15, 0.22))
        ks += K(peak, inR(v(0, 0.11, 0)), 0.24f, hold = 0.05f, effort = 1f, ease = Ease.OUT)
        val landL = at(1f, 0.12f); val landR = at(1.02f, -0.12f)
        val land = standOn(landL, landR, 0.84f, 10f, yaw).copy(armR = HIGH_R, armL = HIGH_L)
        ks += K(land, free(v(0.15, RIM_Y + 0.35f, hz + 0.22f)), 0.26f, effort = 0.4f)
        ks += K(land, free(v(0, RIM_Y + 0.05f, hz)), 0.3f, effort = 0.3f)
        ks += K(arms(standOn(landL, landR, 0.9f, 4f, yaw)), free(v(0.1, BR, hz - 0.3f)), 0.3f, effort = 0.2f)
        // Volta andando (de costas) em 3 passos.
        val pts = listOf(0.7f, 0.4f, 0.1f)
        var lCur = landL; var rCur = landR
        for (t in pts) {
            val nl = at(t, 0.12f); val nr = at(t - 0.04f, -0.12f)
            ks += K(arms(standOn(up(lerp(lCur, nl, 0.5f), 0.08f), rCur, 0.9f, 4f, yaw)), hb, 0.24f, effort = 0.2f)
            lCur = nl
            ks += K(arms(standOn(lCur, up(lerp(rCur, nr, 0.5f), 0.08f), 0.9f, 4f, yaw)), hb, 0.24f, effort = 0.2f)
            rCur = nr
        }
        ks += K(arms(standOn(up(lerp(lCur, l0, 0.5f), 0.06f), rCur, 0.9f, 6f, yaw)), hb, 0.24f, effort = 0.2f)
        emit(ks)
        shotCams()
    }

    // =====================================================================================
    // FOOTWORK
    // =====================================================================================

    fun euroStep() = motion(View.DESTAQUE) {
        val arms = { l: Limb, r: Limb -> { p: Pose -> p.copy(armL = l, armR = r) } }
        val center = arms(cL(0.1, -0.16, 0.28), cR(-0.1, -0.16, 0.28))
        val toLeft = arms(cL(0.2, -0.24, 0.2), cR(0.02, -0.22, 0.26))
        val finish = arms(PROT_L, UP_R)
        val ft = Feet(f(0.12, -1.3), f(-0.12, -1.38))
        key(center(standOn(ft.l, ft.r, 0.9f, 8f)), hold = 0.3f, move = 0.25f, effort = 0.3f)
        // passo 1: direito na diagonal para a direita
        stepFoot(ft, Side.R, f(-0.42, -0.7), 0.84f, 16f, lift = 0.12f, dt = 0.2f, upper = center)
        // passo 2: esquerdo longo para a esquerda, bola protegida do lado esquerdo
        stepFoot(ft, Side.L, f(0.42, -0.05), 0.78f, 18f, lift = 0.14f, dt = 0.24f, upperMid = toLeft, upper = toLeft, midY = 0.86f)
        // salto do pé esquerdo, joelho direito alto
        val knee = v(0.1f, 0.88f, 0.35f)
        val peak = standOn(up(f(0.42, 0.05), 0.3f), knee, 1.3f, 0f, endL = TOE, neck = -15f)
            .copy(legR = Ik(knee, Frame.WORLD, v(0, 0.3, 1), v(0, -0.7, 1).norm()))
        key(finish(peak), hold = 0.05f, move = 0.25f, effort = 1f, ease = Ease.OUT)
        ft.l = f(0.42, 0.35); ft.r = f(0.18, 0.4)
        key(center(standOn(ft.l, ft.r, 0.84f, 10f)), hold = 0.1f, move = 0.3f, effort = 0.4f)
        // volta andando
        stepFoot(ft, Side.L, f(0.3, -0.3), 0.9f, 4f, lift = 0.08f, dt = 0.25f, upper = center, effort = 0.2f)
        stepFoot(ft, Side.R, f(0.0, -0.6), 0.9f, 4f, lift = 0.08f, dt = 0.25f, upper = center, effort = 0.2f)
        stepFoot(ft, Side.L, f(0.12, -1.3), 0.9f, 4f, lift = 0.08f, dt = 0.25f, upper = center, effort = 0.2f)
        stepFoot(ft, Side.R, f(-0.12, -1.38), 0.9f, 4f, lift = 0.08f, dt = 0.25f, upper = center, effort = 0.2f)
        hidden += View.CIMA
    }

    private val TT_R = ik(-0.2, 0.06, 0.2, Frame.PELVIS, pole = v(-1, -0.3, -0.5))
    private val TT_L = ik(-0.06, 0.12, 0.26, Frame.PELVIS, pole = v(0.5, -1, -0.3))

    fun jabStep() = motion(View.DESTAQUE) {
        val tt = { p: Pose -> p.copy(armR = TT_R, armL = TT_L) }
        val ft = Feet(f(0.16, 0), f(-0.18, 0.02))
        val base = tt(standOn(ft.l, ft.r, 0.82f, 18f))
        key(base, hold = 0.35f, move = 0.2f, effort = 0.3f)
        repeat(2) {
            stepFoot(ft, Side.R, f(-0.2, 0.34), 0.8f, 26f, lift = 0.05f, dt = 0.14f, upper = tt, effort = 1f)
            key(tt(standOn(ft.l, ft.r, 0.8f, 26f)), hold = 0.15f, move = 0.01f, effort = 0.8f)
            stepFoot(ft, Side.R, f(-0.18, 0.02), 0.82f, 18f, lift = 0.05f, dt = 0.16f, upper = tt, effort = 0.5f)
            key(tt(standOn(ft.l, ft.r, 0.82f, 18f)), hold = 0.2f, move = 0.01f, effort = 0.3f)
        }
        // "Jab and go": passo longo e explosivo.
        stepFoot(ft, Side.R, f(-0.24, 0.72), 0.72f, 34f, lift = 0.08f, dt = 0.18f, upper = tt, effort = 1f)
        key(tt(standOn(ft.l, ft.r, 0.72f, 34f)), hold = 0.2f, move = 0.01f, effort = 1f)
        stepFoot(ft, Side.R, f(-0.18, 0.02), 0.82f, 18f, lift = 0.06f, dt = 0.3f, upper = tt, effort = 0.4f)
        hidden += View.CIMA
    }

    fun jumpStopPivo() = motion(View.DESTAQUE) {
        val arms = { p: Pose -> p.both(arm = fk(D.dir(55, 35), 100f)) }
        val pivot = f(0.16, 0)
        fun pivotPose(yaw: Float, lift: Float): Pose {
            val rf = pivot + rotY(yaw, v(-0.34, 0, 0))
            val r = if (lift > 0) up(rf, lift) else rf
            return arms(standOn(pivot, r, 0.78f, 22f, yaw, endL = rotY(yaw, v(0.2, -0.3, 1).norm())))
        }
        val ft = Feet(f(0.12, -1.2), f(-0.12, -1.3))
        key(arms(standOn(ft.l, ft.r, 0.9f, 6f)).let { runArms(it, true, 25f) }, hold = 0.2f, move = 0.2f, effort = 0.3f)
        stepFoot(ft, Side.R, f(-0.12, -0.85), 0.9f, 8f, lift = 0.12f, dt = 0.18f, upper = { runArms(it, true, 30f) }, effort = 0.5f)
        stepFoot(ft, Side.L, f(0.12, -0.45), 0.9f, 8f, lift = 0.12f, dt = 0.18f, upper = { runArms(it, false, 30f) }, effort = 0.5f)
        // Pequeno salto e parada nos dois pés.
        val air = standOn(up(f(0.15, -0.2), 0.12f), up(f(-0.17, -0.2), 0.12f), 1.0f, 8f, endL = TOE, endR = TOE.mirrorX())
        key(runArms(air, true, 10f), hold = 0f, move = 0.2f, effort = 0.5f)
        key(pivotPose(0f, 0f), hold = 0.3f, move = 0.2f, effort = 1f, ease = Ease.OUT)
        // Pivô frontal (pé direito vai pela frente) até virar de costas; depois pivô reverso de volta.
        for (y in listOf(60f, 120f)) key(pivotPose(y, 0.05f), hold = 0f, move = 0.2f, effort = 0.8f, ease = Ease.LINEAR)
        key(pivotPose(180f, 0f), hold = 0.35f, move = 0.2f, effort = 0.8f)
        for (y in listOf(120f, 60f)) key(pivotPose(y, 0.05f), hold = 0f, move = 0.2f, effort = 0.8f, ease = Ease.LINEAR)
        key(pivotPose(0f, 0f), hold = 0.3f, move = 0.3f, effort = 0.6f)
        // Volta de costas ao ponto inicial.
        ft.l = pivot; ft.r = pivot + v(-0.34, 0, 0)
        stepFoot(ft, Side.R, f(-0.12, -0.6), 0.9f, 4f, lift = 0.08f, dt = 0.25f, upper = arms, effort = 0.2f)
        stepFoot(ft, Side.L, f(0.12, -0.8), 0.9f, 4f, lift = 0.08f, dt = 0.25f, upper = arms, effort = 0.2f)
        stepFoot(ft, Side.R, f(-0.12, -1.3), 0.9f, 4f, lift = 0.08f, dt = 0.25f, upper = arms, effort = 0.2f)
        stepFoot(ft, Side.L, f(0.12, -1.2), 0.9f, 4f, lift = 0.08f, dt = 0.25f, upper = arms, effort = 0.2f)
        hidden += View.CIMA
    }

    // =====================================================================================
    // DEFESA
    // =====================================================================================

    fun slideDefensivo() = motion(View.FRENTE) {
        prop(static(lineZ(1.55f, -0.6f, 0.6f), lineZ(-1.55f, -0.6f, 0.6f)))
        val ft = Feet(f(0.33, 0), f(-0.33, 0))
        val y = 0.72f; val p = 26f
        val arms = ::armsDef
        key(arms(standOn(ft.l, ft.r, y, p)), hold = 0.2f, move = 0.2f, effort = 0.6f)
        // Para a esquerda (+x): o pé esquerdo abre, o direito acompanha sem juntar.
        repeat(2) { i ->
            val x0 = ft.l.x
            stepFoot(ft, Side.L, f(x0 + 0.38f, 0), y, p, lift = 0.05f, dt = 0.16f, upper = arms, effort = 1f)
            stepFoot(ft, Side.R, f(x0 + 0.38f - 0.6f, 0), y, p, lift = 0.03f, dt = 0.16f, upper = arms, effort = 0.8f)
            if (i == 1) key(arms(standOn(ft.l, ft.r, y, p)), hold = 0.15f, move = 0.01f, effort = 0.8f)
        }
        // Volta para a direita.
        repeat(2) { i ->
            val x0 = ft.r.x
            stepFoot(ft, Side.R, f(x0 - 0.38f, 0), y, p, lift = 0.05f, dt = 0.16f, upper = { it.mirrored().let(arms).mirrored() }, effort = 1f)
            stepFoot(ft, Side.L, f(x0 - 0.38f + 0.6f, 0), y, p, lift = 0.03f, dt = 0.16f, upper = { it.mirrored().let(arms).mirrored() }, effort = 0.8f)
            if (i == 1) key(standOn(ft.l, ft.r, y, p).mirrored().let(arms).mirrored(), hold = 0.15f, move = 0.01f, effort = 0.8f)
        }
    }

    fun closeout() = motion(View.LADO) {
        val ft = Feet(f(0.2, -1.2), f(-0.2, -1.2))
        val contest = { p: Pose -> p.copy(armL = fk(D.dir(170, 8), 8f), armR = mirror(fk(D.dir(45, 50), 30f))) }
        key(armsDef(standOn(ft.l, ft.r, 0.76f, 22f)), hold = 0.35f, move = 0.15f, effort = 0.4f)
        // Corrida forte (2 passadas)
        stepFoot(ft, Side.R, f(-0.14, -0.6), 0.86f, 22f, lift = 0.16f, dt = 0.15f, upper = { runArms(it, true) }, effort = 1f)
        stepFoot(ft, Side.L, f(0.14, -0.05), 0.86f, 20f, lift = 0.16f, dt = 0.15f, upper = { runArms(it, false) }, effort = 1f)
        // Passos curtos de freada (chop), quadril baixando, mão subindo
        stepFoot(ft, Side.R, f(-0.2, 0.18), 0.8f, 20f, lift = 0.05f, dt = 0.09f, upper = { runArms(it, true, 20f) }, effort = 1f)
        stepFoot(ft, Side.L, f(0.2, 0.32), 0.76f, 18f, lift = 0.05f, dt = 0.09f, upper = contest, effort = 1f)
        stepFoot(ft, Side.R, f(-0.2, 0.36), 0.74f, 16f, lift = 0.04f, dt = 0.09f, upper = contest, effort = 1f)
        key(contest(standOn(ft.l, ft.r, 0.74f, 16f)), hold = 0.45f, move = 0.01f, effort = 1f)
        // Volta de costas
        for ((s, z) in listOf(Side.L to -0.1f, Side.R to -0.45f, Side.L to -0.8f, Side.R to -1.2f, Side.L to -1.2f)) {
            stepFoot(ft, s, f(if (s == Side.L) 0.2f else -0.2f, z), 0.82f, 14f, lift = 0.08f, dt = 0.16f, upper = ::armsDef, effort = 0.4f)
        }
        hidden += View.CIMA
    }

    fun posturaDefensiva() = motion(View.DESTAQUE) {
        val s = standOn(f(0.34, 0), f(-0.34, 0), 0.68f, 28f, neck = -14f)
        val a = s.copy(armL = fk(D.dir(110, 10), 35f), armR = mirror(fk(D.dir(60, 75), 30f)))
        val b = s.copy(armL = fk(D.dir(95, 25), 40f), armR = mirror(fk(D.dir(75, 65), 35f)), root = s.root + v(0, -0.01, 0))
        val c = s.copy(armL = fk(D.dir(60, 75), 30f), armR = mirror(fk(D.dir(110, 10), 35f)))
        key(s.both(arm = READY), hold = 0.3f, move = 1.2f, effort = 0.2f)
        repeat(2) {
            key(a, hold = 0.1f, move = 0.45f, effort = 0.9f)
            key(b, hold = 0.1f, move = 0.45f, effort = 0.9f)
            key(c, hold = 0.1f, move = 0.45f, effort = 0.9f)
            key(b, hold = 0.1f, move = 0.45f, effort = 0.9f)
        }
        hidden += View.CIMA
    }

    fun agilidadeGarrafao() = motion(View.DESTAQUE) {
        prop(static(lineX(-0.6f, 0.75f), lineX(0.75f, 0.75f), lineZ(0.75f, -0.6f, 0.75f), lineZ(-0.75f, -0.6f, 0.75f)))
        val ft = Feet(f(0.62, -0.5), f(0.34, -0.5))
        key(armsDef(standOn(ft.l, ft.r, 0.78f, 20f)), hold = 0.2f, move = 0.2f, effort = 0.4f)
        // Corrida de frente
        stepFoot(ft, Side.R, f(0.36, -0.05), 0.86f, 18f, lift = 0.15f, dt = 0.14f, upper = { runArms(it, true) }, effort = 1f)
        stepFoot(ft, Side.L, f(0.62, 0.4), 0.86f, 18f, lift = 0.15f, dt = 0.14f, upper = { runArms(it, false) }, effort = 1f)
        stepFoot(ft, Side.R, f(0.36, 0.5), 0.74f, 24f, lift = 0.05f, dt = 0.12f, upper = ::armsDef, effort = 1f)
        // Deslocamento lateral para a direita (-x)
        val mr = { p: Pose -> armsDef(p.mirrored()).mirrored() }
        stepFoot(ft, Side.R, f(0.0, 0.5), 0.72f, 26f, lift = 0.05f, dt = 0.14f, upper = mr, effort = 1f)
        stepFoot(ft, Side.L, f(0.56, 0.45).let { f(0.2, 0.5) }, 0.72f, 26f, lift = 0.03f, dt = 0.14f, upper = mr, effort = 0.8f)
        stepFoot(ft, Side.R, f(-0.5, 0.5), 0.72f, 26f, lift = 0.05f, dt = 0.14f, upper = mr, effort = 1f)
        stepFoot(ft, Side.L, f(-0.22, 0.5), 0.72f, 26f, lift = 0.03f, dt = 0.14f, upper = mr, effort = 0.8f)
        // Corrida de costas
        stepFoot(ft, Side.L, f(-0.24, 0.05), 0.84f, 10f, lift = 0.1f, dt = 0.15f, upper = { runArms(it, false, 25f) }, effort = 1f)
        stepFoot(ft, Side.R, f(-0.52, -0.35), 0.84f, 10f, lift = 0.1f, dt = 0.15f, upper = { runArms(it, true, 25f) }, effort = 1f)
        stepFoot(ft, Side.L, f(-0.24, -0.5), 0.76f, 20f, lift = 0.06f, dt = 0.12f, upper = ::armsDef, effort = 1f)
        stepFoot(ft, Side.R, f(-0.5, -0.5), 0.74f, 24f, lift = 0.04f, dt = 0.1f, upper = ::armsDef, effort = 1f)
        // Lateral de volta para a esquerda (+x)
        stepFoot(ft, Side.L, f(0.1, -0.5), 0.72f, 26f, lift = 0.05f, dt = 0.14f, upper = ::armsDef, effort = 1f)
        stepFoot(ft, Side.R, f(-0.2, -0.5), 0.72f, 26f, lift = 0.03f, dt = 0.14f, upper = ::armsDef, effort = 0.8f)
        stepFoot(ft, Side.L, f(0.62, -0.5), 0.72f, 26f, lift = 0.05f, dt = 0.14f, upper = ::armsDef, effort = 1f)
        stepFoot(ft, Side.R, f(0.34, -0.5), 0.74f, 24f, lift = 0.03f, dt = 0.14f, upper = ::armsDef, effort = 0.8f)
    }

    // =====================================================================================
    // CONDICIONAMENTO (corrida no lugar; ciclo copiado do grupo CardioFuncional)
    // =====================================================================================

    private data class Gait(
        val stride: Float = 0.36f, val lift: Float = 0.22f, val duty: Float = 0.33f, val hipY: Float = Body.HIP_Y - 0.06f,
        val bounce: Float = 0.04f, val lean: Float = 11f, val armSwing: Float = 48f, val armBias: Float = 10f, val elbow: Float = 92f,
        val width: Float = 0.1f, val heelKick: Float = 0.3f, val kneeDrive: Float = 0.14f, val period: Float = 0.6f, val steps: Int = 12,
        val reach: Float = 0.855f, val pushOff: Float = 1f, val swingToe: Float = 0.25f,
    )

    private fun Gait.ankleAt(p0: Float, sx: Float): Pair<V3, V3> {
        val p = ((p0 % 1f) + 1f) % 1f
        val s = stride
        return if (p < duty) {
            val q = p / duty
            val z = s * (1 - 2 * q)
            val toe = if (q > 0.75f) smooth((q - 0.75f) / 0.25f) * pushOff else 0f
            v(sx, A + 0.07f * toe, z) to (V3.FWD - V3.UP * (toe * 0.6f)).norm()
        } else {
            val q = (p - duty) / (1 - duty)
            val z = -s + 2 * s * smooth(q)
            val h = lift * sin(PIf * q)
            val kick = heelKick * sin(PIf * (q * 1.6f).coerceIn(0f, 1f)) * (1 - q)
            val drive = kneeDrive * sin(PIf * ((q - 0.3f) / 0.7f).coerceIn(0f, 1f))
            val carry = (1 - smooth(q / 0.5f)) * pushOff
            val y = A + h + kick + drive + 0.07f * carry
            val toesDown = 0.6f * carry + swingToe * sin(PIf * q)
            v(sx, y, z - kick * 0.6f) to (V3.FWD - V3.UP * toesDown + V3.UP * (0.12f * smooth((q - 0.6f) / 0.4f))).norm()
        }
    }

    private fun Gait.pose(p: Float): Pose {
        val (aL, eL) = ankleAt(p, width)
        val (aR, eR) = ankleAt(p + 0.5f, -width)
        var y = hipY - bounce * cos(4 * PIf * (p - duty / 2))
        for ((a, sx) in listOf(aL to Body.HIP_HALF, aR to -Body.HIP_HALF)) {
            val dx = a.x - sx
            val r2 = reach * reach - dx * dx - a.z * a.z
            if (r2 > 0) y = minOf(y, a.y + sqrt(r2))
        }
        val arm = -armSwing * cos(2 * PIf * p)
        val pole = v(0.12, 0.1, 1)
        return Pose(root = v(0, y, 0), pitch = lean, neckFlex = -lean * 0.6f, yaw = 4f * cos(2 * PIf * p))
            .copy(legL = Ik(aL, Frame.WORLD, pole, eL), legR = Ik(aR, Frame.WORLD, pole.mirrorX(), eR),
                armL = swingArm(armBias + arm, elbow), armR = mirror(swingArm(armBias - arm, elbow)))
    }

    private fun MotionBuilder.gait(g: Gait, effort: Float = 0.9f, cycles: Int = 1, turn: Float = 0f) {
        repeat(cycles) {
            for (i in 0 until g.steps) key(g.pose(i.toFloat() / g.steps).turned(turn), hold = 0f, move = g.period / g.steps, effort = effort, ease = Ease.LINEAR)
        }
    }

    /** Gira a pose inteira em volta do eixo vertical que passa pela origem. */
    private fun Pose.turned(deg: Float): Pose {
        if (deg == 0f) return this
        fun t(l: Limb): Limb = if (l is Ik && l.frame == Frame.WORLD)
            l.copy(target = rotY(deg, l.target), pole = l.pole?.let { rotY(deg, it) }, end = l.end?.let { rotY(deg, it) }) else l
        return copy(root = rotY(deg, root), yaw = yaw + deg, legL = t(legL), legR = t(legR), armL = t(armL), armR = t(armR))
    }

    private val SPRINT = Gait()

    fun sprintDeQuadra() = motion(View.LADO) {
        gait(SPRINT, cycles = 2)
        hidden += View.CIMA
    }

    fun suicide() = motion(View.DESTAQUE) {
        fun touch(deg: Float): Pose {
            // Freada em afundo: pé direito à frente, mão direita toca a linha.
            val p = Pose(root = v(0, 0.56, 0.0), pitch = 48f, flex = 10f, neckFlex = -20f)
                .copy(legL = Ik(f(0.12, -0.42), Frame.WORLD, v(0.1, 0, 1), v(0, -0.5, 1).norm()), legR = Ik(f(-0.14, 0.34), Frame.WORLD, v(-0.1, 0, 1), FLAT))
                .copy(armR = mirror(fk(D.dir(28, 6), 6f)), armL = swingArm(-30f, 60f))
            return p.turned(deg)
        }
        fun turnMid(deg: Float): Pose = Pose(root = v(0, 0.8, 0.0), pitch = 24f, neckFlex = -10f)
            .copy(legL = Ik(up(f(0.14, -0.05), 0.1f), Frame.WORLD, v(0.1, 0, 1), v(0, -0.4, 1).norm()), legR = Ik(f(-0.14, 0.1), Frame.WORLD, v(-0.1, 0, 1), FLAT))
            .copy(armR = mirror(swingArm(30f, 80f)), armL = swingArm(-30f, 80f))
            .turned(deg)
        val tz = handW(touch(0f), Side.R).z + 0.02f
        prop(static(lineX(tz, 1.0f), lineX(-tz, 1.0f)))
        for (side in 0..1) {
            val d = side * 180f
            gait(SPRINT, cycles = 2, turn = d)
            key(touch(d), hold = 0.15f, move = 0.3f, effort = 1f)
            key(turnMid(d + 90f), hold = 0f, move = 0.25f, effort = 0.8f)
        }
        hidden += View.CIMA
    }

    fun escadaDeAgilidade() = motion(View.LADO) {
        prop(ladder(-1.35f, 1.35f))
        val g = Gait(stride = 0.16f, lift = 0.14f, duty = 0.4f, hipY = Body.HIP_Y - 0.07f, bounce = 0.02f, lean = 10f,
            armSwing = 36f, armBias = 8f, elbow = 90f, heelKick = 0.05f, kneeDrive = 0.1f, period = 0.42f, width = 0.11f)
        gait(g, cycles = 3)
        hidden += View.CIMA
    }

    // =====================================================================================
    // SALTOS
    // =====================================================================================

    private fun jp(root: V3, pitch: Float, lift: Float, arm: Limb, toe: Boolean = lift > 0f, neck: Float = Float.NaN, w: Float = 0.13f, z: Float = 0.02f): Pose =
        Pose(root = root, pitch = pitch, neckFlex = if (neck.isNaN()) -pitch * 0.55f else neck)
            .copy(legL = Ik(v(w, A + lift, z), Frame.WORLD, v(0.25, 0, 1), if (toe) TOE else FLAT),
                legR = Ik(v(-w, A + lift, z), Frame.WORLD, v(-0.25, 0, 1), if (toe) TOE.mirrorX() else FLAT))
            .both(arm = arm)

    fun saltoDeRebote() = motion(View.LADO) {
        val stand = jp(v(0, 0.86, -0.06), 14f, 0f, fk(D.dir(70, 15), 60f))
        val dip = jp(v(0, 0.7, -0.14), 30f, 0f, fk(D.dir(55, 175), 10f))
        val take = jp(v(0, 1.03, 0.0), 2f, 0.08f, fk(D.dir(165, 10), 8f))
        val peak = jp(v(0, 1.36, 0.0), -2f, 0.42f, fk(D.dir(176, 8), 6f), neck = -20f)
        val land = jp(v(0, 0.98, 0.0), 6f, 0.06f, fk(D.dir(120, 12), 40f))
        // "Chin the ball": mãos ao queixo, cotovelos abertos.
        val absorb = jp(v(0, 0.72, -0.12), 26f, 0f, fk(D.dir(80, 55), 130f))
        key(stand, hold = 0.35f, move = 0.3f, effort = 0.2f)
        repeat(2) {
            key(dip, hold = 0.02f, move = 0.2f, effort = 1f, ease = Ease.OUT)
            key(take, hold = 0f, move = 0.3f, effort = 1f, ease = Ease.OUT)
            key(peak, hold = 0.04f, move = 0.3f, effort = 0.6f, ease = Ease.IN)
            key(land, hold = 0f, move = 0.16f, effort = 0.7f, ease = Ease.OUT)
            key(absorb, hold = 0.25f, move = 0.25f, effort = 0.8f)
        }
        hidden += View.CIMA
    }

    fun saltoDeAproximacao() = motion(View.LADO) {
        val ft = Feet(f(0.12, -1.5), f(-0.12, -1.58))
        val swing = { a: Float -> { p: Pose -> p.both(arm = swingArm(a, 20f, 12f)) } }
        key(swing(0f)(standOn(ft.l, ft.r, 0.92f, 6f)), hold = 0.35f, move = 0.25f, effort = 0.2f)
        stepFoot(ft, Side.R, f(-0.12, -1.0), 0.88f, 14f, lift = 0.14f, dt = 0.18f, upperMid = { runArms(it, true, 35f) }, upper = { runArms(it, true, 35f) }, effort = 0.7f)
        // Penúltimo passo longo e baixo; braços vão para trás.
        stepFoot(ft, Side.L, f(0.12, -0.25), 0.78f, 18f, lift = 0.12f, dt = 0.22f, upperMid = swing(-40f), upper = swing(-70f), effort = 0.9f, midY = 0.84f)
        // Plantar os dois pés, braços atrás.
        ft.r = f(-0.13, -0.18)
        val plant = standOn(ft.l, ft.r, 0.7f, 30f).let(swing(-80f))
        key(plant, hold = 0.02f, move = 0.2f, effort = 1f, ease = Ease.OUT)
        val take = standOn(up(f(0.12, -0.12), 0.08f), up(f(-0.13, -0.08), 0.08f), 1.04f, 2f, endL = TOE, endR = TOE.mirrorX()).both(arm = fk(D.dir(165, 10), 8f))
        key(take, hold = 0f, move = 0.3f, effort = 1f, ease = Ease.OUT)
        val peak = standOn(up(f(0.12, -0.05), 0.45f), up(f(-0.13, -0.02), 0.45f), 1.42f, -2f, endL = TOE, endR = TOE.mirrorX(), neck = -20f).both(arm = fk(D.dir(176, 6), 4f))
        key(peak, hold = 0.05f, move = 0.3f, effort = 0.6f, ease = Ease.IN)
        val landP = standOn(f(0.13, 0.05), f(-0.13, 0.08), 0.74f, 24f).both(arm = fk(D.dir(70, 10), 30f))
        key(landP, hold = 0.35f, move = 0.3f, effort = 0.7f, ease = Ease.OUT)
        ft.l = f(0.13, 0.05); ft.r = f(-0.13, 0.08)
        val relax = { p: Pose -> p.both(arm = fk(D.dir(10, 12), 15f)) }
        stepFoot(ft, Side.L, f(0.12, -0.45), 0.92f, 4f, lift = 0.08f, dt = 0.25f, upper = relax, effort = 0.2f)
        stepFoot(ft, Side.R, f(-0.12, -0.95), 0.92f, 4f, lift = 0.08f, dt = 0.25f, upper = relax, effort = 0.2f)
        stepFoot(ft, Side.L, f(0.12, -1.5), 0.92f, 4f, lift = 0.08f, dt = 0.25f, upper = relax, effort = 0.2f)
        stepFoot(ft, Side.R, f(-0.12, -1.58), 0.92f, 4f, lift = 0.08f, dt = 0.25f, upper = relax, effort = 0.2f)
        hidden += View.CIMA
    }

    // =====================================================================================
    // PASSES CONTRA A PAREDE
    // =====================================================================================

    fun passeNaParede() = motion(View.LADO) {
        val wz = 2.1f
        prop(wall(wz), ballProp())
        val st = standOn(f(0.15, 0.1), f(-0.15, -0.12), 0.86f, 10f, neck = -8f)
        val step = standOn(f(0.15, 0.36), f(-0.15, -0.12), 0.84f, 14f, neck = -8f)
        val chest = st.copy(armR = cR(-0.11, -0.2, 0.22), armL = cL(0.11, -0.2, 0.22))
        val chestOut = step.copy(armR = cR(-0.09, -0.16, 0.56), armL = cL(0.09, -0.16, 0.56))
        val bounceOut = step.copy(armR = cR(-0.09, -0.36, 0.5), armL = cL(0.09, -0.36, 0.5))
        val over = st.copy(armR = cR(-0.12, 0.34, 0.02), armL = cL(0.12, 0.34, 0.02))
        val overOut = step.copy(armR = cR(-0.1, 0.24, 0.48), armL = cL(0.1, 0.24, 0.48))
        val catchP = st.copy(armR = cR(-0.13, -0.12, 0.42), armL = cL(0.13, -0.12, 0.42))
        val hb = inBoth(v(0, 0.0, 0.1))
        // Passe de peito
        key(chest.ball(hb), hold = 0.25f, move = 0.22f, effort = 0.4f)
        key(chestOut.ball(hb), hold = 0f, move = 0.22f, effort = 1f, ease = Ease.OUT)
        key(chestOut.ball(free(v(0, 1.22, wz - BR))), hold = 0f, move = 0.3f, effort = 0.3f, ease = Ease.LINEAR)
        key(catchP.ball(hb), hold = 0.05f, move = 0.25f, effort = 0.5f)
        // Passe picado
        key(chest.ball(hb), hold = 0.15f, move = 0.22f, effort = 0.4f)
        key(bounceOut.ball(hb), hold = 0f, move = 0.2f, effort = 1f, ease = Ease.OUT)
        key(bounceOut.ball(free(v(0, BR, 1.35))), hold = 0f, move = 0.18f, effort = 0.3f, ease = Ease.LINEAR)
        key(bounceOut.ball(free(v(0, 0.55, wz - BR))), hold = 0f, move = 0.3f, effort = 0.3f, ease = Ease.LINEAR)
        key(catchP.ball(hb), hold = 0.05f, move = 0.3f, effort = 0.5f)
        // Por cima da cabeça
        key(over.ball(hb), hold = 0.15f, move = 0.22f, effort = 0.6f)
        key(overOut.ball(hb), hold = 0f, move = 0.22f, effort = 1f, ease = Ease.OUT)
        key(overOut.ball(free(v(0, 1.75, wz - BR))), hold = 0f, move = 0.3f, effort = 0.3f, ease = Ease.LINEAR)
        key(catchP.ball(hb), hold = 0.05f, move = 0.3f, effort = 0.5f)
        hidden += View.CIMA
    }
}
