package br.com.rumoaos5km.motion.library

import br.com.rumoaos5km.motion.Body
import br.com.rumoaos5km.motion.Box
import br.com.rumoaos5km.motion.Cable
import br.com.rumoaos5km.motion.Ease
import br.com.rumoaos5km.motion.Fk
import br.com.rumoaos5km.motion.Frame
import br.com.rumoaos5km.motion.Gear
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
import br.com.rumoaos5km.motion.box
import br.com.rumoaos5km.motion.capsule
import br.com.rumoaos5km.motion.disc
import br.com.rumoaos5km.motion.lerp
import br.com.rumoaos5km.motion.rad
import br.com.rumoaos5km.motion.sphere
import br.com.rumoaos5km.motion.static
import br.com.rumoaos5km.motion.v
import kotlin.math.cos
import kotlin.math.sin

/** Animações do grupo Ombros. Lista de ids: android/tools/motion-preview/grupos/Ombros.txt */
object Ombros : MotionGroup {
    override val name = "Ombros"
    override val motions: Map<String, () -> Motion> = mapOf(
        "desenvolvimento-militar-barra" to ::desenvolvimentoMilitarBarra,
        "desenvolvimento-barra-sentado" to ::desenvolvimentoBarraSentado,
        "desenvolvimento-halteres-sentado" to ::desenvolvimentoHalteresSentado,
        "desenvolvimento-halteres-em-pe" to ::desenvolvimentoHalteresEmPe,
        "desenvolvimento-arnold" to ::desenvolvimentoArnold,
        "desenvolvimento-smith" to ::desenvolvimentoSmith,
        "desenvolvimento-maquina" to ::desenvolvimentoMaquina,
        "desenvolvimento-unilateral-halter" to ::desenvolvimentoUnilateralHalter,
        "desenvolvimento-landmine" to ::desenvolvimentoLandmine,
        "push-press" to ::pushPress,
        "z-press" to ::zPress,
        "elevacao-lateral-sentado" to ::elevacaoLateralSentado,
        "elevacao-lateral-polia" to ::elevacaoLateralPolia,
        "elevacao-lateral-maquina" to ::elevacaoLateralMaquina,
        "elevacao-lateral-inclinada" to ::elevacaoLateralInclinada,
        "elevacao-lateral-crossover-dupla" to ::elevacaoLateralCrossoverDupla,
        "elevacao-frontal-halteres" to ::elevacaoFrontalHalteres,
        "elevacao-frontal-barra" to ::elevacaoFrontalBarra,
        "elevacao-frontal-anilha" to ::elevacaoFrontalAnilha,
        "elevacao-frontal-polia" to ::elevacaoFrontalPolia,
        "crucifixo-invertido-maquina" to ::crucifixoInvertidoMaquina,
        "crucifixo-invertido-halteres" to ::crucifixoInvertidoHalteres,
        "crucifixo-invertido-banco-inclinado" to ::crucifixoInvertidoBancoInclinado,
        "crucifixo-invertido-polia" to ::crucifixoInvertidoPolia,
        "face-pull" to ::facePull,
        "remada-alta-barra" to ::remadaAltaBarra,
        "remada-alta-polia" to ::remadaAltaPolia,
        "remada-alta-halteres" to ::remadaAltaHalteres,
        "rotacao-externa-polia" to ::rotacaoExternaPolia,
        "rotacao-interna-polia" to ::rotacaoInternaPolia,
        "rotacao-externa-halter-deitado" to ::rotacaoExternaHalterDeitado,
        "cuban-press-halteres" to ::cubanPressHalteres,
    )

    // ================================================================ Ajudantes

    /** Em pé, pés na largura do quadril. */
    private fun stand(): Pose = Pose().both(leg = foot(0.12, 0.0))

    /** Altura do quadril sentado num banco de 0,45 m. */
    private const val SEAT_Y = 0.45f
    private const val SIT_ROOT_Y = 0.53f
    /** Quanto o tronco desce ao sentar (para reaproveitar alvos das mãos de quem está em pé). */
    private const val SIT_DY = SIT_ROOT_Y - Body.HIP_Y

    /** Sentado, coxas apoiadas no assento e pés no chão. */
    private fun sit(z: Float = 0f): Pose = Pose(root = v(0, SIT_ROOT_Y, z))
        .both(leg = foot(0.19, z + 0.47, pole = v(0.2, 0.3, 1)))

    private fun smooth(u: Float) = u * u * (3 - 2 * u)

    /**
     * Repetição por trajetória: [f] dá a pose para u em 0..1 (0 = início, 1 = contração).
     * Amostrada em [n] poses-chave com interpolação linear e aceleração suave no total,
     * para trajetórias curvas (arcos de alavanca, barra contornando o rosto).
     */
    private fun MotionBuilder.path(
        f: (Float) -> Pose,
        up: Float = 1.0f,
        down: Float = 1.5f,
        holdStart: Float = 0.35f,
        holdEnd: Float = 0.3f,
        n: Int = 6,
        startEffort: Float = 0.15f,
    ) {
        for (i in 0 until n) {
            val u = i / n.toFloat()
            key(f(smooth(u)), hold = if (i == 0) holdStart else 0f, move = up / n, effort = lerp(startEffort, 1f, u), ease = Ease.LINEAR)
        }
        for (i in 0 until n) {
            val u = i / n.toFloat()
            key(f(1f - smooth(u)), hold = if (i == 0) holdEnd else 0f, move = down / n, effort = lerp(1f, startEffort + 0.2f, u), ease = Ease.LINEAR)
        }
    }

    private fun bezier(a: V3, c: V3, b: V3, u: Float): V3 = a * ((1 - u) * (1 - u)) + c * (2 * u * (1 - u)) + b * (u * u)

    /** Direção do mundo escrita no referencial do tórax da pose (para Fk de braço). */
    private fun chestLocal(p: Pose, w: V3): V3 = Rig.solve(p).chestRot.inverseApply(w).norm()

    /**
     * Banco inclinado. Contorna um erro do Gear.inclineBench: com ângulo positivo o encosto dele desce
     * para trás (para dentro do chão); com o sinal trocado ele sobe para trás como deveria.
     */
    private fun bench(seat: V3, angle: Float, backLen: Float = 0.85f): StaticProp = Gear.inclineBench(seat, -angle, backLen)

    /** Estação de polia: dois montantes laterais (não escondem o atleta) e a roldana em [anchor]. */
    private fun cableStation(anchor: V3, half: Float = 0.26f, sideways: Boolean = false): StaticProp {
        if (sideways) {
            // Polia ao lado do atleta: montantes ao longo de z, um pouco para fora da roldana.
            val xc = anchor.x + if (anchor.x < 0) -0.08f else 0.08f
            return static(
                Rod(v(xc, 0, anchor.z - half), v(xc, 2.25, anchor.z - half), 0.035f, Palette.FRAME),
                Rod(v(xc, 0, anchor.z + half), v(xc, 2.25, anchor.z + half), 0.035f, Palette.FRAME),
                Rod(v(xc, 2.25, anchor.z - half), v(xc, 2.25, anchor.z + half), 0.035f, Palette.FRAME),
                Rod(v(xc, anchor.y, anchor.z - half), v(xc, anchor.y, anchor.z + half), 0.022f, Palette.DARK_METAL),
                Rod(v(xc, anchor.y, anchor.z), anchor, 0.02f, Palette.DARK_METAL),
                box(v(xc - 0.25f, 0, anchor.z - half - 0.06f), v(xc + 0.25f, 0.04, anchor.z + half + 0.06f), Palette.FRAME),
            )
        }
        val zc = anchor.z + if (anchor.z < 0) -0.08f else 0.08f
        return static(
            Rod(v(anchor.x - half, 0, zc), v(anchor.x - half, 2.25, zc), 0.035f, Palette.FRAME),
            Rod(v(anchor.x + half, 0, zc), v(anchor.x + half, 2.25, zc), 0.035f, Palette.FRAME),
            Rod(v(anchor.x - half, 2.25, zc), v(anchor.x + half, 2.25, zc), 0.035f, Palette.FRAME),
            Rod(v(anchor.x - half, anchor.y, zc), v(anchor.x + half, anchor.y, zc), 0.022f, Palette.DARK_METAL),
            Rod(v(anchor.x, anchor.y, zc), anchor, 0.02f, Palette.DARK_METAL),
            box(v(anchor.x - half - 0.06f, 0, zc - 0.25f), v(anchor.x + half + 0.06f, 0.04, zc + 0.25f), Palette.FRAME),
        )
    }

    // ---------------------------------------------------------------- Aparelhos

    /** Rack aberto à frente do atleta (ele tirou a barra e deu um passo para trás); ganchos do lado de cá. */
    private fun rackAhead(z: Float = 0.75f, hookY: Float = 1.38f, width: Float = 1.2f, depth: Float = 0.55f): StaticProp {
        val out = mutableListOf<Shape>()
        val w = width / 2
        for (x in listOf(-w, w)) for (zz in listOf(z, z + depth)) out += Rod(v(x, 0, zz), v(x, 2.3, zz), 0.03f, Palette.FRAME)
        out += Rod(v(-w, 2.3, z), v(w, 2.3, z), 0.025f, Palette.FRAME)
        out += Rod(v(-w, 2.3, z + depth), v(w, 2.3, z + depth), 0.025f, Palette.FRAME)
        for (x in listOf(-w, w)) {
            out += Rod(v(x, 0.02, z), v(x, 0.02, z + depth), 0.03f, Palette.FRAME)
            out += Box(v(x, hookY, z - 0.05f), Rot.I, v(0.03f, 0.03f, 0.06f), Palette.DARK_METAL)
        }
        return static(out)
    }

    /** Smith: dois trilhos verticais em z = [z]; a barra corre neles na altura das mãos. */
    private fun smith(z: Float, halfW: Float = 0.62f): List<Prop> {
        val frame = mutableListOf<Shape>()
        for (x in listOf(-halfW, halfW)) {
            frame += Rod(v(x, 0, z), v(x, 2.25, z), 0.022f, Palette.METAL)
            frame += box(v(x - 0.05, 0, z - 0.35), v(x + 0.05, 2.3, z - 0.27), Palette.FRAME)
            frame += box(v(x - 0.05, 0, z + 0.27), v(x + 0.05, 2.3, z + 0.35), Palette.FRAME)
            frame += box(v(x - 0.05, 0, z - 0.35), v(x + 0.05, 0.05, z + 0.35), Palette.FRAME)
            frame += Box(v(x, 1.05f, z + 0.03f), Rot.I, v(0.02f, 0.02f, 0.05f), Palette.DARK_METAL)
        }
        for (zz in listOf(z - 0.31f, z + 0.31f)) frame += Rod(v(-halfW, 2.28, zz), v(halfW, 2.28, zz), 0.03f, Palette.FRAME)
        val bar = Prop { s ->
            val y = (s.hand(Side.L).y + s.hand(Side.R).y) / 2
            val c = v(0, y, z)
            Gear.bar(c, V3.LEFT, 2.2f, 1) + listOf(
                Box(v(halfW, y, z), Rot.I, v(0.035f, 0.05f, 0.035f), Palette.DARK_METAL),
                Box(v(-halfW, y, z), Rot.I, v(0.035f, 0.05f, 0.035f), Palette.DARK_METAL),
            )
        }
        return listOf(static(frame), bar)
    }

    // ================================================================ Desenvolvimentos

    /** Trajetória da barra no desenvolvimento: do peito, contorna o rosto pela frente e termina sobre a cabeça. */
    private fun barPressHand(u: Float, dy: Float): V3 = bezier(
        v(0.25, 1.42 + dy, 0.155), v(0.25, 1.72 + dy, 0.235), v(0.25, 2.05 + dy, 0.0), u,
    )

    private fun barPressPole(u: Float): V3 = lerp(v(0.3, -1, 0.6), v(1, -0.25, -0.15), u)

    fun desenvolvimentoMilitarBarra() = motion(View.DESTAQUE) {
        val base = stand()
        path({ u ->
            val h = barPressHand(u, 0f)
            base.copy(pitch = lerp(-4f, 0f, u), neckFlex = lerp(-6f, 4f, u), shrugL = 0.4f * u, shrugR = 0.4f * u)
                .both(arm = ik(h.x, h.y, h.z, pole = barPressPole(u)))
        }, up = 1.1f, down = 1.6f)
        prop(rackAhead(), Gear.barbell())
    }

    fun desenvolvimentoBarraSentado() = motion(View.DESTAQUE) {
        val base = sit()
        path({ u ->
            val h = barPressHand(u, SIT_DY - 0.02f)
            base.copy(neckFlex = lerp(-6f, 4f, u), shrugL = 0.35f * u, shrugR = 0.35f * u)
                .both(arm = ik(h.x, h.y, h.z, pole = barPressPole(u)))
        }, up = 1.1f, down = 1.6f)
        prop(
            Gear.rack(z = -0.35f, hookY = 1.0f + SIT_DY + 0.42f),
            bench(v(0, SEAT_Y, -0.12), angle = 86f),
            Gear.barbell(),
        )
    }

    /** Halteres: dos lados da cabeça (cotovelos abertos e um pouco à frente) até quase se tocarem no alto. */
    private fun dumbbellPress(base: Pose, dy: Float, bottomY: Float, u: Float): Pose {
        val b = v(0.42, bottomY + dy, 0.05)
        val t = v(0.15, 2.04 + dy, 0.02)
        val h = bezier(b, v(0.36, (bottomY + 2.04f) / 2 + 0.12f + dy, 0.05), t, u)
        return base.copy(shrugL = 0.35f * u, shrugR = 0.35f * u)
            .both(arm = ik(h.x, h.y, h.z, pole = lerp(v(1, -0.7, 0.25), v(1, -0.2, 0), u), grip = V3.LEFT))
    }

    fun desenvolvimentoHalteresSentado() = motion(View.DESTAQUE) {
        val base = sit()
        path({ u -> dumbbellPress(base, SIT_DY, 1.6f, u) }, up = 1.0f, down = 1.6f)
        prop(bench(v(0, SEAT_Y, -0.12), angle = 84f), Gear.dumbbells())
    }

    fun desenvolvimentoHalteresEmPe() = motion(View.FRENTE) {
        val base = stand()
        path({ u -> dumbbellPress(base, 0f, 1.5f, u) }, up = 1.0f, down = 1.6f)
        prop(Gear.dumbbells())
        hidden += View.CIMA
    }

    fun desenvolvimentoUnilateralHalter() = motion(View.FRENTE) {
        val waist = ik(0.17, 0.13, 0.02, frame = Frame.PELVIS, pole = v(1, 0, -0.6))
        val base = stand().both(arm = waist)
        path({ u ->
            val p = dumbbellPress(base, 0f, 1.5f, u)
            base.copy(shrugR = 0.35f * u).withArm(Side.R, p.armR)
        }, up = 1.0f, down = 1.6f)
        prop(Gear.dumbbells(Side.R))
        hidden += View.CIMA
    }

    /** Arnold: palmas para você e cotovelos à frente → abre os cotovelos girando o halter → palmas para a frente no alto. */
    fun desenvolvimentoArnold() = motion(View.DESTAQUE) {
        val base = sit()
        val dy = SIT_DY
        fun arnold(u: Float): Pose {
            val p0 = v(0.13, 1.58 + dy, 0.2)
            val p1 = v(0.37, 1.8 + dy, 0.08)
            val p2 = v(0.15, 2.04 + dy, 0.02)
            val h = if (u < 0.5f) lerp(p0, p1, smooth(u * 2)) else lerp(p1, p2, smooth(u * 2 - 1))
            val pole = if (u < 0.5f) lerp(v(0.1, -1, 1), v(1, -0.7, 0.3), u * 2) else lerp(v(1, -0.7, 0.3), v(1, -0.2, 0), u * 2 - 1)
            val grip = if (u < 0.5f) lerp(V3.LEFT, V3.FWD, u * 2).norm() else lerp(V3.FWD, V3.RIGHT, u * 2 - 1).norm()
            return base.copy(shrugL = 0.35f * u, shrugR = 0.35f * u, protractL = 0.3f * (1 - u), protractR = 0.3f * (1 - u))
                .both(arm = ik(h.x, h.y, h.z, pole = pole, grip = grip))
        }
        path(::arnold, up = 1.2f, down = 1.7f, n = 8)
        prop(bench(v(0, SEAT_Y, -0.12), angle = 88f), Gear.dumbbells())
    }

    fun desenvolvimentoSmith() = motion(View.LADO) {
        val base = sit()
        val z = 0.17f
        path({ u ->
            val y = lerp(1.12f, 1.6f, u)
            base.copy(shrugL = 0.35f * u, shrugR = 0.35f * u, neckFlex = lerp(-4f, 3f, u))
                .both(arm = ik(0.26, y, z, pole = barPressPole(u)))
        }, up = 1.0f, down = 1.6f)
        prop(bench(v(0, SEAT_Y, -0.12), angle = 84f))
        smith(z).forEach { prop(it) }
    }

    /** Máquina: alavancas presas atrás do banco, pegadas giram num arco em volta do pivô. */
    fun desenvolvimentoMaquina() = motion(View.DESTAQUE) {
        val base = sit()
        val hx = 0.3f
        val pivot = v(hx, 1.264, -0.564)
        val b = v(hx, 1.10, 0.10)
        val r = (b - pivot).len()
        val a0 = kotlin.math.atan2(b.y - pivot.y, b.z - pivot.z)
        val a1 = kotlin.math.atan2(1.62f - pivot.y, 0.02f - pivot.z)
        fun hand(u: Float): V3 { val a = lerp(a0, a1, u); return v(hx, pivot.y + r * sin(a), pivot.z + r * cos(a)) }
        path({ u ->
            val h = hand(u)
            base.copy(shrugL = 0.3f * u, shrugR = 0.3f * u)
                .both(arm = ik(h.x, h.y, h.z, pole = lerp(v(1, -0.8, 0.2), v(1, -0.2, 0), u), grip = V3.FWD))
        }, up = 1.0f, down = 1.6f)
        val frame = mutableListOf<Shape>(
            box(v(-0.36, 0, -0.62), v(-0.3, 1.3, -0.52), Palette.FRAME),
            box(v(0.3, 0, -0.62), v(0.36, 1.3, -0.52), Palette.FRAME),
            Rod(v(-0.36, 1.264, -0.564), v(0.36, 1.264, -0.564), 0.03f, Palette.DARK_METAL),
            box(v(-0.36, 0, -0.62), v(0.36, 0.04, 0.4), Palette.FRAME),
        )
        prop(
            bench(v(0, SEAT_Y, -0.12), angle = 88f, backLen = 0.75f),
            static(frame),
            Gear.weightStack(v(0.62, 0, -0.75)) { v(0.36, 1.264, -0.564) },
            Prop { s ->
                Side.entries.flatMap { side ->
                    val hnd = s.hand(side)
                    val pv = v(side.sign * (hx + 0.04f), pivot.y, pivot.z)
                    val grip = v(side.sign * (hx + 0.04f), hnd.y, hnd.z)
                    listOf(
                        sphere(pv, 0.05f, Palette.DARK_METAL),
                        Rod(pv, grip, 0.025f, Palette.FRAME),
                        Rod(grip, v(side.sign * (hx - 0.06f), hnd.y, hnd.z), 0.018f, Palette.DARK_METAL),
                    )
                }
            },
        )
    }

    /** Landmine: a ponta da barra sobe em arco em volta da base no chão; base escalonada, tronco um pouco à frente. */
    fun desenvolvimentoLandmine() = motion(View.DESTAQUE) {
        val anchor = v(0, 0.05, 1.76)
        val radius = 2.1f
        fun hand(u: Float): V3 {
            val a = rad(lerp(40f, 56f, u))
            return v(lerp(-0.13f, -0.06f, u), anchor.y + radius * sin(a), anchor.z - radius * cos(a))
        }
        val base = Pose(root = v(0, Body.HIP_Y - 0.03f, 0), pitch = 10f, flex = 2f)
            .side(Side.L, leg = foot(0.13, 0.28, pole = v(0.2, 0, 1)))
            .side(Side.R, leg = foot(0.13, -0.3, pole = v(0.2, 0, 1)))
            .side(Side.L, arm = ik(0.17, 0.13, 0.03, frame = Frame.PELVIS, pole = v(1, 0, -0.6)))
        path({ u ->
            val h = hand(u)
            base.copy(pitch = lerp(10f, 14f, u), shrugR = 0.25f * u, protractR = 0.6f * u)
                .withArm(Side.R, ik(h.x, h.y, h.z, pole = lerp(v(-0.4, -1, 0.1), v(-1, -0.6, 0), u), grip = V3.FWD))
        }, up = 1.0f, down = 1.5f)
        prop(Prop { s ->
            val h = s.hand(Side.R)
            val dir = (h - anchor).norm()
            listOf(
                box(anchor + v(-0.09, -0.05, -0.09), anchor + v(0.09, 0.0, 0.09), Palette.FRAME),
                sphere(anchor, 0.045f, Palette.DARK_METAL),
                Rod(anchor, h + dir * 0.06f, 0.016f, Palette.METAL),
                disc(anchor + dir * (radius - 0.36f), dir, 0.17f, 0.04f, Palette.PLATE_RIM),
                Rod(anchor + dir * (radius - 0.4f), anchor + dir * (radius - 0.38f), 0.025f, Palette.DARK_METAL),
            )
        })
    }

    /** Push press: semiagachamento curto, extensão explosiva das pernas e a barra sobe pelo impulso. */
    fun pushPress() = motion(View.DESTAQUE) {
        val feet = foot(0.14, 0.0, pole = v(0.3, 0, 1), end = v(0.15, 0, 1).norm())
        val standP = Pose(root = v(0, Body.HIP_Y - 0.02f, 0)).both(leg = feet)
        fun at(rootDy: Float, h: V3, u: Float, pitch: Float = 0f) = standP.copy(
            root = v(0, Body.HIP_Y - 0.02f + rootDy, -0.05f * (-rootDy / 0.1f)), pitch = pitch,
            shrugL = 0.4f * u, shrugR = 0.4f * u, neckFlex = lerp(-6f, 4f, u),
        ).both(arm = ik(h.x, h.y, h.z, pole = barPressPole(u)), leg = feet)
        val rack = at(0f, v(0.25, 1.40, 0.155), 0f)
        val dip = at(-0.1f, v(0.25, 1.30, 0.155), 0f, pitch = 2f)
        val drive = at(0f, v(0.25, 1.64, 0.22), 0.3f)
        val top = at(0f, v(0.25, 2.03, 0.0), 1f)
        val catch = at(-0.06f, v(0.25, 1.36, 0.155), 0f, pitch = 1f)
        key(rack, hold = 0.45f, move = 0.4f, effort = 0.25f)
        key(dip, hold = 0.04f, move = 0.2f, effort = 0.7f, ease = Ease.IN)
        key(drive, hold = 0f, move = 0.3f, effort = 1f, ease = Ease.OUT)
        key(top, hold = 0.45f, move = 0.9f, effort = 0.8f)
        key(catch, hold = 0.1f, move = 0.45f, effort = 0.4f)
        prop(rackAhead(), Gear.barbell())
    }

    /** Z press: sentado no chão, pernas estendidas, sem apoio nas costas. */
    fun zPress() = motion(View.DESTAQUE) {
        val rootY = 0.095f
        val dy = rootY - Body.HIP_Y
        val base = Pose(root = v(0, rootY, 0))
            .both(leg = fk(D.dir(90, 12), 0f, end = V3.UP))
        path({ u ->
            val h = barPressHand(u, dy + 0.04f)
            base.copy(neckFlex = lerp(-6f, 4f, u), shrugL = 0.35f * u, shrugR = 0.35f * u)
                .both(arm = ik(h.x, h.y, h.z, pole = barPressPole(u)))
        }, up = 1.1f, down = 1.7f)
        prop(Gear.rack(z = -0.35f, hookY = 1.42f + dy + 0.04f), Gear.barbell())
    }

    // ================================================================ Elevações laterais

    fun elevacaoLateralSentado() = motion(View.FRENTE) {
        val g = V3.FWD
        val base = sit()
        val down = base.both(arm = fk(D.dir(16, 80), 12f, grip = g))
        val up = base.both(arm = fk(D.dir(87, 86), 16f, grip = g))
        prop(Gear.flatBench(v(0, 0, -0.38), length = 1.2f), Gear.dumbbells())
        rep(down, up, toEnd = 1.0f, back = 1.6f)
    }

    /** Polia baixa do lado esquerdo; o braço direito sai cruzado à frente do quadril e sobe pelo lado. */
    fun elevacaoLateralPolia() = motion(View.FRENTE) {
        val anchor = v(0.56, 0.12, 0.2)
        val holdColumn = ik(0.49, 1.2, 0.09, pole = v(0.3, -1, -0.6), end = v(1, 0, 0))
        val base = Pose().both(leg = foot(0.14, 0.0)).side(Side.L, arm = holdColumn)
        val down = base.side(Side.R, arm = fk(D.dir(30, -62), 15f, grip = V3.FWD))
        val up = base.side(Side.R, arm = fk(D.dir(87, 84), 16f, grip = V3.FWD))
        prop(Gear.cable(anchor, Side.R))
        rep(down, up, toEnd = 1.0f, back = 1.6f)
        hidden += View.CIMA
    }

    /** Máquina: peito no apoio, braços dobrados com as almofadas por fora dos cotovelos; alavanca gira no eixo do ombro. */
    fun elevacaoLateralMaquina() = motion(View.TRAS) {
        val base = sit()
        val down = base.both(arm = fk(D.dir(14, 90), 85f, bendTo = V3.FWD))
        val up = base.both(arm = fk(D.dir(88, 90), 85f, bendTo = V3.FWD))
        val frame = mutableListOf<Shape>(
            box(v(-0.17, 0.36, -0.18), v(0.17, 0.45, 0.22), Palette.PAD),
            box(v(-0.05, 0, -0.1), v(0.05, 0.36, 0.1), Palette.FRAME),
            box(v(-0.3, 0, -0.25), v(0.3, 0.04, 0.75), Palette.FRAME),
            box(v(-0.13, 0.72, 0.125), v(0.13, 1.02, 0.2), Palette.PAD),
            box(v(-0.05, 0, 0.2), v(0.05, 1.0, 0.3), Palette.FRAME),
            box(v(-0.06, 0.04, 0.62), v(0.06, 1.2, 0.72), Palette.FRAME),
            Rod(v(-0.2, 1.03, 0.67), v(0.2, 1.03, 0.67), 0.03f, Palette.FRAME),
        )
        prop(static(frame), Prop { s ->
            val fwd = s.chestRot.apply(V3.FWD)
            Side.entries.flatMap { side ->
                val a = s.arm(side)
                val ua = (a.mid - a.root).norm()
                val out = (fwd cross ua).norm() * side.sign
                val pivot = v(a.root.x, a.root.y, 0.67f)
                val padC = a.mid + out * 0.085f + (a.end - a.mid).norm() * 0.06f
                listOf(
                    sphere(pivot, 0.05f, Palette.DARK_METAL),
                    Rod(pivot, pivot + ua * 0.3f + out * 0.085f, 0.025f, Palette.FRAME),
                    Rod(pivot + ua * 0.3f + out * 0.085f, padC + (a.end - a.mid).norm() * 0.1f, 0.022f, Palette.FRAME),
                    capsule(padC - (a.end - a.mid).norm() * 0.1f, padC + (a.end - a.mid).norm() * 0.1f, 0.05f, Palette.PAD, extra = 0f),
                )
            }
        })
        rep(down, up, toEnd = 1.0f, back = 1.6f)
    }

    /** Deitado de lado no banco a 45° (lado esquerdo no encosto, olhando para +x); braço de cima sobe do quadril até quase vertical. */
    fun elevacaoLateralInclinada() = motion(View.FRENTE) {
        yawOffset = 90f
        val body = Pose(root = v(0, 0.65, 0.09), yaw = 90f, roll = -45f, neckSide = 10f)
            .side(Side.L, leg = foot(0.42, 0.38, pole = v(1, 0.6, 0)))
            .side(Side.R, leg = foot(0.5, 0.14, pole = v(1, 0.6, 0)))
        val lower = Fk(chestLocal(body, v(0.85, 0.15, 0.5)), 110f, bendTo = chestLocal(body, v(0, 0.7, -0.7)))
        val base = body.copy(armL = lower)
        path({ u ->
            val th = rad(lerp(0f, 160f, u))
            val w = v(lerp(0.55f, 0.12f, u), -cos(th), sin(th))
            base.copy(armR = Fk(chestLocal(base, w), 12f, grip = chestLocal(base, v(1, 0, 0))))
        }, up = 1.1f, down = 1.6f)
        prop(bench(v(0, SEAT_Y, 0), angle = 45f), Gear.dumbbells(Side.R))
    }

    /** Crossover com os cabos cruzados: a mão direita pega o cabo da polia esquerda e vice-versa. */
    fun elevacaoLateralCrossoverDupla() = motion(View.FRENTE) {
        val base = Pose().both(leg = foot(0.15, 0.0))
        val down = base.side(Side.L, arm = fk(D.dir(20, -34), 12f, grip = V3.FWD))
            .side(Side.R, arm = fk(D.dir(22, -30), 12f, grip = V3.FWD))
        val up = base.both(arm = fk(D.dir(87, 84), 16f, grip = V3.FWD))
        prop(crossover(), Gear.cable(v(1.0, 0.12, 0.12), Side.R, column = false), Gear.cable(v(-1.0, 0.12, 0.12), Side.L, column = false))
        rep(down, up, toEnd = 1.0f, back = 1.6f)
    }

    /** Estrutura do crossover: duas torres em x = ±[x] e viga no alto. */
    private fun crossover(x: Float = 1.0f, z: Float = 0.12f): StaticProp {
        val out = mutableListOf<Shape>()
        for (sg in listOf(-1f, 1f)) {
            out += box(v(sg * (x + 0.06f) - 0.05f, 0, z - 0.17f), v(sg * (x + 0.06f) + 0.05f, 2.3, z - 0.08f), Palette.FRAME)
            out += Rod(v(sg * x, 0.05, z), v(sg * x, 2.2, z), 0.018f, Palette.METAL)
            out += box(v(sg * (x + 0.05f) - 0.12f, 0, z - 0.3f), v(sg * (x + 0.05f) + 0.12f, 0.05, z + 0.2f), Palette.FRAME)
        }
        out += Rod(v(-x - 0.06f, 2.32, z - 0.125f), v(x + 0.06f, 2.32, z - 0.125f), 0.035f, Palette.FRAME)
        return static(out)
    }

    // ================================================================ Elevações frontais

    fun elevacaoFrontalHalteres() = motion(View.LADO) {
        val base = stand()
        val down = base.both(arm = fk(D.dir(14, 10), 10f))
        val up = base.copy(neckFlex = -3f).both(arm = fk(D.dir(90, 8), 12f))
        prop(Gear.dumbbells())
        rep(down, up, toEnd = 1.0f, back = 1.6f)
        hidden += View.CIMA
    }

    fun elevacaoFrontalBarra() = motion(View.DESTAQUE) {
        val base = stand()
        val down = base.both(arm = fk(D.dir(14, 1), 10f))
        val up = base.both(arm = fk(D.dir(90, 1), 12f))
        prop(wBar())
        rep(down, up, toEnd = 1.0f, back = 1.6f)
        hidden += View.CIMA
    }

    /** Barra W (curta, com as dobras perto das mãos). */
    private fun wBar(): Prop = Prop { s ->
        val a = s.hand(Side.L); val b = s.hand(Side.R)
        val c = (a + b) * 0.5f
        val ax = (a - b).norm()
        val up = s.chestRot.apply(V3.UP)
        val half = 0.6f
        val out = mutableListOf<Shape>()
        // trecho central reto e as dobras em W
        out += Rod(c - ax * 0.07f, c + ax * 0.07f, 0.013f, Palette.METAL)
        for (sg in listOf(-1f, 1f)) {
            val h = if (sg > 0) a else b
            out += Rod(c + ax * (sg * 0.07f), c + ax * (sg * 0.13f) + up * 0.025f, 0.013f, Palette.METAL)
            out += Rod(c + ax * (sg * 0.13f) + up * 0.025f, h - up * 0.012f, 0.013f, Palette.METAL)
            out += Rod(h - up * 0.012f, h + ax * (sg * 0.06f) + up * 0.02f, 0.013f, Palette.METAL)
            out += Rod(h + ax * (sg * 0.06f) + up * 0.02f, c + ax * (sg * half), 0.014f, Palette.METAL)
            out += disc(c + ax * (sg * (half - 0.12f)), ax, 0.17f, 0.04f, Palette.PLATE_RIM)
            out += Rod(c + ax * (sg * (half - 0.16f)), c + ax * (sg * (half - 0.145f)), 0.022f, Palette.DARK_METAL)
        }
        out
    }

    fun elevacaoFrontalAnilha() = motion(View.LADO) {
        val base = stand()
        val down = base.both(arm = fk(D.dir(16, -2), 14f, end = null))
        val up = base.copy(neckFlex = -6f).both(arm = fk(D.dir(113, -2), 10f))
        prop(Prop { s ->
            val c = (s.hand(Side.L) + s.hand(Side.R)) * 0.5f
            listOf(disc(c, s.pelvisRot.apply(V3.FWD), 0.2f, 0.045f, Palette.PLATE_RIM), disc(c, s.pelvisRot.apply(V3.FWD), 0.04f, 0.05f, Palette.DARK_METAL))
        })
        rep(down, up, toEnd = 1.0f, back = 1.6f)
        hidden += View.CIMA
    }

    /** De costas para a polia baixa; o cabo passa entre as pernas até a barra. */
    fun elevacaoFrontalPolia() = motion(View.LADO) {
        val base = Pose().both(leg = foot(0.16, 0.04))
        val down = base.both(arm = fk(D.dir(14, 1), 5f))
        val up = base.both(arm = fk(D.dir(90, 1), 6f))
        prop(cableStation(v(0, 0.1, -0.5)), Gear.cable(v(0, 0.1, -0.5), toMiddle = true, handle = "barra", column = false))
        rep(down, up, toEnd = 1.0f, back = 1.6f)
        hidden += View.CIMA
    }

    // ================================================================ Crucifixo invertido

    /** Voador inverso: sentado de frente para o encosto, abre os braços estendidos até a linha do corpo. */
    fun crucifixoInvertidoMaquina() = motion(View.TRAS) {
        val base = sit()
        val g = V3.UP
        val start = base.side(Side.L, arm = fk(D.dir(90, -9), 10f, grip = g))
            .side(Side.R, arm = fk(D.dir(87, -9), 10f, grip = g))
        val end = base.both(arm = fk(D.dir(89, 91), 12f, grip = g))
        val topY = 1.5f
        val frame = mutableListOf<Shape>(
            box(v(-0.17, 0.36, -0.18), v(0.17, 0.45, 0.22), Palette.PAD),
            box(v(-0.05, 0, -0.1), v(0.05, 0.36, 0.1), Palette.FRAME),
            box(v(-0.3, 0, -0.25), v(0.3, 0.04, 0.95), Palette.FRAME),
            box(v(-0.13, 0.72, 0.125), v(0.13, 1.02, 0.2), Palette.PAD),
            box(v(-0.05, 0, 0.2), v(0.05, 1.0, 0.3), Palette.FRAME),
            box(v(-0.08, 0.04, 0.8), v(0.08, topY + 0.1, 0.95), Palette.FRAME),
            box(v(-0.04, topY, -0.03), v(0.04, topY + 0.07, 0.95), Palette.FRAME),
            Rod(v(-0.19, topY + 0.035, -0.012), v(0.19, topY + 0.035, -0.012), 0.03f, Palette.FRAME),
        )
        prop(static(frame), Prop { s ->
            Side.entries.flatMap { side ->
                val h = s.hand(side)
                val pv = v(side.sign * 0.19f, topY + 0.035f, -0.012f)
                val over = v(h.x, topY + 0.035f, h.z)
                listOf(
                    sphere(pv, 0.045f, Palette.DARK_METAL),
                    Rod(pv, over, 0.025f, Palette.FRAME),
                    Rod(over, h + v(0, 0.09, 0), 0.022f, Palette.FRAME),
                    Rod(h - v(0, 0.08, 0), h + v(0, 0.09, 0), 0.02f, Palette.DARK_METAL),
                )
            }
        })
        rep(start, end, toEnd = 1.0f, back = 1.6f)
    }

    /** Curvado com o tronco quase paralelo ao chão, coluna neutra; braços abrem para os lados. */
    fun crucifixoInvertidoHalteres() = motion(View.DESTAQUE) {
        val body = Pose(root = v(0, 0.86, -0.13), pitch = 72f, flex = 4f, neckFlex = -12f)
            .both(leg = foot(0.14, 0.02, pole = v(0.3, 0, 1)))
        val g = V3.UP
        val down = body.both(arm = Fk(chestLocal(body, v(0.12, -1, 0.04)), 16f, grip = g))
        val up = body.both(arm = Fk(chestLocal(body, v(1, 0.06, 0.06)), 18f, grip = g))
        prop(Gear.dumbbells())
        rep(down, up, toEnd = 1.0f, back = 1.6f)
    }

    /** De bruços no banco a 40° (sem o assento, para as pernas descerem livres); braços pendurados abrem para os lados. */
    fun crucifixoInvertidoBancoInclinado() = motion(View.TRAS) {
        yawOffset = 180f
        val ang = 40f
        val dir = v(0, sin(rad(ang)), -cos(rad(ang)))
        val n = v(0, cos(rad(ang)), sin(rad(ang)))
        val b0 = v(0, 0.42, 0.2)
        val len = 0.78f
        val root = b0 + dir * 0.12f + n * 0.165f
        val body = Pose(root = root, yaw = 180f, pitch = 90f - ang, neckFlex = -18f)
            .both(leg = ik(-0.15, 0.135, 0.76, pole = v(-0.2, -1, -0.5), end = v(0, -0.45, -0.89)))
        val g = V3.UP
        val down = body.both(arm = Fk(chestLocal(body, v(-0.1, -1, 0.02)), 16f, grip = g))
        val up = body.both(arm = Fk(chestLocal(body, v(-1, 0.05, 0.05)), 18f, grip = g))
        val pad = Box(b0 + dir * (len / 2) - n * 0.0f, Rot.x(ang), v(0.12f, 0.04f, len / 2), Palette.PAD)
        val p1 = b0 + dir * 0.35f - n * 0.05f
        val p2 = b0 + dir * 0.7f - n * 0.05f
        prop(static(
            pad,
            Rod(v(0, 0, p1.z), p1, 0.03f, Palette.FRAME),
            Rod(v(0, 0, p2.z), p2, 0.03f, Palette.FRAME),
            box(v(-0.24, 0, p2.z - 0.05f), v(0.24, 0.04, p1.z + 0.05f), Palette.FRAME),
        ), Gear.dumbbells())
        rep(down, up, toEnd = 1.0f, back = 1.6f)
    }

    /** Crossover com as polias na altura dos ombros e cabos cruzados; braços abrem da frente até a linha do corpo. */
    fun crucifixoInvertidoPolia() = motion(View.TRAS) {
        val base = Pose().both(leg = foot(0.15, 0.0))
        val start = base.side(Side.L, arm = fk(D.dir(91, -14), 8f, grip = V3.UP))
            .side(Side.R, arm = fk(D.dir(85, -14), 8f, grip = V3.UP))
        val end = base.both(arm = fk(D.dir(89, 92), 10f, grip = V3.UP))
        val z = 0.45f
        prop(
            crossover(z = z),
            Gear.cable(v(-1.0, 1.45, z), Side.L, column = false),
            Gear.cable(v(1.0, 1.45, z), Side.R, column = false),
        )
        rep(start, end, toEnd = 1.0f, back = 1.6f)
    }

    // ================================================================ Face pull e remadas altas

    fun facePull() = motion(View.DESTAQUE) {
        val anchor = v(0, 1.62, 1.05)
        val base = Pose().both(leg = foot(0.13, 0.0))
        path({ u ->
            val h = bezier(v(0.07, 1.55, 0.58), v(0.3, 1.6, 0.34), v(0.28, 1.68, 0.14), u)
            val pole = lerp(v(1, -0.4, 0), v(1, 0.3, -0.5), u).norm()
            base.copy(protractL = lerp(0.4f, -0.6f, u), protractR = lerp(0.4f, -0.6f, u), neckFlex = -4f)
                .both(arm = ik(h.x, h.y, h.z, pole = pole, grip = V3.UP))
        }, up = 1.0f, down = 1.5f, holdEnd = 0.9f)
        prop(cableStation(anchor), Gear.cable(anchor, toMiddle = true, handle = "corda", column = false))
    }

    /** Remada alta: mãos sobem rente ao corpo até o peito, cotovelos liderando e sem passar da linha dos ombros. */
    private fun uprightRow(base: Pose, hx: Float, startZ: Float, endZ: Float, grip: V3?, u: Float): Pose {
        val h = lerp(v(hx, 0.84, startZ), v(hx - 0.02f, 1.33, endZ), u)
        return base.both(arm = ik(h.x, h.y, h.z, pole = lerp(v(1, -0.1, -0.6), v(1, 0.15, -0.25), u), grip = grip))
    }

    fun remadaAltaBarra() = motion(View.DESTAQUE) {
        val base = stand()
        path({ u -> uprightRow(base, 0.22f, 0.12f, 0.15f, null, u) }, up = 1.0f, down = 1.5f)
        prop(wBar())
        hidden += View.CIMA
    }

    fun remadaAltaPolia() = motion(View.DESTAQUE) {
        val anchor = v(0, 0.12, 0.62)
        val base = stand()
        path({ u -> uprightRow(base, 0.19f, 0.16f, 0.17f, null, u) }, up = 1.0f, down = 1.5f)
        prop(cableStation(anchor), Gear.cable(anchor, toMiddle = true, handle = "barra", column = false))
        hidden += View.CIMA
    }

    fun remadaAltaHalteres() = motion(View.DESTAQUE) {
        val base = stand()
        path({ u -> uprightRow(base, 0.21f, 0.12f, 0.14f, V3.LEFT, u) }, up = 1.0f, down = 1.5f)
        prop(Gear.dumbbells())
        hidden += View.CIMA
    }

    // ================================================================ Manguito rotador

    /** Antebraço cruzado à frente do abdômen (rotação interna) e girado para fora (rotação externa). Escrito para o lado esquerdo. */
    private val FOREARM_IN = v(-0.6, 0, 0.8)
    private val FOREARM_OUT = v(0.8, 0, 0.6)

    /** Cotovelo a 90° colado ao corpo (toalha enrolada entre o braço e o tronco); só o antebraço gira. */
    private fun elbowAtSide(bendTo: V3) = fk(D.dir(7, 35), 90f, bendTo = bendTo, grip = V3.UP)

    private fun towel(side: Side) = Prop { s ->
        val a = s.arm(side)
        val inward = s.chestRot.apply(V3.LEFT) * (-side.sign)
        val c = lerp(a.root, a.mid, 0.8f) + inward * 0.06f
        val fwd = s.chestRot.apply(V3.FWD)
        listOf(capsule(c - fwd * 0.07f, c + fwd * 0.07f, 0.03f, 0xFFD9DEE3.toInt(), extra = 0f))
    }

    private fun rotationOnCable(fromIn: Boolean) = motion(View.DESTAQUE) {
        // Polia na altura do cotovelo, de lado para ela. Externa: polia à esquerda (mão direita, a mais distante).
        // Interna: polia à direita (mão direita, a mais próxima).
        val anchor = v(if (fromIn) 0.62 else -0.62, 1.17, 0.26)
        val waist = ik(0.17, 0.13, 0.02, frame = Frame.PELVIS, pole = v(1, 0, -0.6))
        val base = Pose().both(leg = foot(0.13, 0.0)).side(Side.L, arm = waist)
        val a = base.side(Side.R, arm = elbowAtSide(if (fromIn) FOREARM_IN else FOREARM_OUT))
        val b = base.side(Side.R, arm = elbowAtSide(if (fromIn) FOREARM_OUT else FOREARM_IN))
        prop(cableStation(anchor, half = 0.22f, sideways = true), Gear.cable(anchor, Side.R, column = false), towel(Side.R))
        rep(a, b, toEnd = 1.1f, back = 1.6f, holdEnd = 0.5f)
    }

    fun rotacaoExternaPolia() = rotationOnCable(fromIn = true)

    fun rotacaoInternaPolia() = rotationOnCable(fromIn = false)

    /**
     * Deitado sobre o lado esquerdo no colchonete (cabeça para +x, olhando para +z), cabeça apoiada no braço de baixo.
     * O braço de cima fica com o cotovelo colado na lateral e o antebraço gira de cima do abdômen para cima.
     */
    fun rotacaoExternaHalterDeitado() = motion(View.FRENTE) {
        val body = Pose(root = v(0, 0.182, 0), yaw = -90f, pitch = -90f, roll = -90f, side = 10f, neckSide = -14f)
            .side(Side.L, arm = fk(D.dir(165, 8), 35f, bendTo = V3.FWD))
            .side(Side.L, leg = fk(D.dir(32, 0), 70f))
            .side(Side.R, leg = fk(D.dir(38, -4), 72f))
        val g = V3.UP
        val down = body.side(Side.R, arm = fk(D.dir(6, 60), 90f, bendTo = v(-0.75, 0, 0.66), grip = g))
        val up = body.side(Side.R, arm = fk(D.dir(6, 60), 90f, bendTo = v(0.9, 0, 0.42), grip = g))
        prop(Gear.mat(v(0, 0, 0.05), length = 1.9f, width = 0.7f, alongX = true), Gear.dumbbells(Side.R))
        rep(down, up, toEnd = 1.0f, back = 1.5f, holdEnd = 0.9f)
    }

    // ================================================================ Cuban press

    /** Remada alta até os cotovelos na linha dos ombros → gira os antebraços para cima → empurra acima da cabeça → volta invertendo. */
    fun cubanPressHalteres() = motion(View.FRENTE) {
        val base = stand()
        val p0 = base.both(arm = fk(D.dir(14, 14), 14f, bendTo = V3.FWD))
        val pRow = base.both(arm = fk(D.dir(86, 84), 92f, bendTo = v(0, -1, 0.3)))
        val pMid = base.both(arm = fk(D.dir(87, 82), 92f, bendTo = v(0, 0, 1)))
        val pRot = base.both(arm = fk(D.dir(88, 80), 92f, bendTo = v(0, 1, 0.1)))
        val pTop = base.copy(shrugL = 0.35f, shrugR = 0.35f).both(arm = fk(D.dir(168, 70), 10f, bendTo = V3.UP))
        key(p0, hold = 0.35f, move = 0.9f, effort = 0.2f)
        key(pRow, hold = 0.15f, move = 0.4f, effort = 0.8f, ease = Ease.IN)
        key(pMid, hold = 0f, move = 0.4f, effort = 0.8f, ease = Ease.OUT)
        key(pRot, hold = 0.2f, move = 0.8f, effort = 0.9f)
        key(pTop, hold = 0.3f, move = 0.9f, effort = 1f)
        key(pRot, hold = 0.1f, move = 0.45f, effort = 0.7f, ease = Ease.IN)
        key(pMid, hold = 0f, move = 0.45f, effort = 0.7f, ease = Ease.OUT)
        key(pRow, hold = 0.1f, move = 1.0f, effort = 0.6f)
        prop(Gear.dumbbells())
        hidden += View.CIMA
    }
}
