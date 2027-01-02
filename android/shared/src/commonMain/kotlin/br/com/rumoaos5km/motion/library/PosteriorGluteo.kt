package br.com.rumoaos5km.motion.library

import br.com.rumoaos5km.kmp.Math
import br.com.rumoaos5km.motion.Body
import br.com.rumoaos5km.motion.Box
import br.com.rumoaos5km.motion.Cable
import br.com.rumoaos5km.motion.Ease
import br.com.rumoaos5km.motion.Frame
import br.com.rumoaos5km.motion.Gear
import br.com.rumoaos5km.motion.mirror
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
import br.com.rumoaos5km.motion.disc
import br.com.rumoaos5km.motion.rad
import br.com.rumoaos5km.motion.sphere
import br.com.rumoaos5km.motion.static
import br.com.rumoaos5km.motion.tiltedBox
import br.com.rumoaos5km.motion.v
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

/** Animações do grupo PosteriorGluteo. Lista de ids: android/tools/motion-preview/grupos/PosteriorGluteo.txt */
object PosteriorGluteo : MotionGroup {
    override val name = "PosteriorGluteo"
    override val motions: Map<String, () -> Motion> = mapOf(
        // Terra e variações (dobradiça de quadril com carga nas mãos)
        "levantamento-terra-convencional" to ::terraConvencional,
        "levantamento-terra-sumo" to ::terraSumo,
        "levantamento-terra-deficit" to ::terraDeficit,
        "levantamento-terra-halteres" to ::terraHalteres,
        "levantamento-terra-sumo-kettlebell" to ::terraSumoKettlebell,
        "levantamento-terra-pegada-arranco" to ::terraPegadaArranco,
        "terra-romeno-barra" to ::romenoBarra,
        "terra-romeno-halteres" to ::romenoHalteres,
        "terra-romeno-unilateral-halter" to ::romenoUnilateral,
        "terra-romeno-kettlebell" to ::romenoKettlebell,
        "terra-romeno-smith" to ::romenoSmith,
        "terra-romeno-barra-hexagonal" to ::romenoHexagonal,
        "stiff-barra" to ::stiffBarra,
        "stiff-halteres" to ::stiffHalteres,
        "good-morning-barra" to ::goodMorningBarra,
        "good-morning-smith" to ::goodMorningSmith,
        "good-morning-sentado" to ::goodMorningSentado,
        "pull-through-polia" to ::pullThrough,
        // Flexoras (posteriores de coxa)
        "mesa-flexora" to ::mesaFlexora,
        "mesa-flexora-unilateral" to ::mesaFlexoraUnilateral,
        "cadeira-flexora" to ::cadeiraFlexora,
        "cadeira-flexora-unilateral" to ::cadeiraFlexoraUnilateral,
        "flexora-em-pe-maquina" to ::flexoraEmPeMaquina,
        "flexora-polia-em-pe" to ::flexoraPoliaEmPe,
        "flexora-halter-deitado" to ::flexoraHalterDeitado,
        "flexao-joelhos-bola-suica" to ::flexaoJoelhosBola,
        "hiperextensao-reversa-banco" to ::hiperextensaoReversa,
        // Hiperextensões e extensões lombares
        "hiperextensao-banco-romano" to ::hiperextensaoBancoRomano,
        "hiperextensao-com-anilha" to ::hiperextensaoComAnilha,
        "hiperextensao-45-gluteo" to ::hiperextensao45,
        "extensao-lombar-maquina" to ::extensaoLombarMaquina,
        "extensao-lombar-bola-suica" to ::extensaoLombarBola,
        // Hip thrust e ponte
        "hip-thrust-barra" to ::hipThrustBarra,
        "hip-thrust-maquina" to ::hipThrustMaquina,
        "hip-thrust-smith" to ::hipThrustSmith,
        "hip-thrust-halter" to ::hipThrustHalter,
        "hip-thrust-unilateral" to ::hipThrustUnilateral,
        "hip-thrust-mini-band" to ::hipThrustMiniBand,
        "ponte-gluteo-barra" to ::ponteGluteoBarra,
        // Coices e abdutores
        "coice-maquina-gluteo" to ::coiceMaquina,
        "coice-polia" to ::coicePolia,
        "coice-quatro-apoios-polia" to ::coiceQuatroApoios,
        "cadeira-abdutora" to ::cadeiraAbdutora,
        "cadeira-abdutora-inclinada" to ::cadeiraAbdutoraInclinada,
        "abducao-quadril-polia" to ::abducaoPolia,
        "abducao-quadril-mini-band-sentado" to ::abducaoMiniBandSentado,
        // Panturrilha e tibial
        "panturrilha-em-pe-maquina" to ::panturrilhaEmPeMaquina,
        "panturrilha-sentado-maquina" to ::panturrilhaSentadoMaquina,
        "panturrilha-unilateral-halter" to ::panturrilhaUnilateral,
        "panturrilha-sentado-halter" to ::panturrilhaSentadoHalter,
        "elevacao-tibial-halter" to ::elevacaoTibial,
    )

    // ================================================================== Ajudantes gerais

    /** Do ombro ao centro da pegada com o braço quase estendido. */
    private const val REACH = 0.605f
    /** Cotovelos para trás e um pouco para fora (braços pendurados segurando carga). */
    private val ARM_BACK = v(0.35, 0, -1)

    private fun toe(outDeg: Float) = v(sin(rad(outDeg)), 0, cos(rad(outDeg)))

    /** Pé apoiado (tornozelo em [y]) com a ponta [toeOut] graus para fora e o joelho seguindo a ponta. */
    private fun planted(x: Number, z: Number, toeOut: Float = 6f, y: Float = Body.ANKLE_Y, kneeOut: Float = 0.1f): Ik {
        val t = toe(toeOut)
        return Ik(v(x, y, z), Frame.WORLD, pole = v(t.x + kneeOut, 0.15, t.z), end = t)
    }

    private fun shoulderL(p: Pose) = Rig.solve(p).arm(Side.L).root

    /** Braços pendurados (quase estendidos) com a pegada em x = ±[hx] e z = [z]; a altura sai do ombro. */
    private fun Pose.hangAt(hx: Float, z: Float, reach: Float = REACH, grip: V3? = null, pole: V3 = ARM_BACK): Pose {
        val sh = shoulderL(this)
        val dx = hx - sh.x
        val dz = z - sh.z
        val y = sh.y - sqrt(max(0.0025f, reach * reach - dx * dx - dz * dz))
        return both(arm = ik(hx, y, z, pole = pole, grip = grip))
    }

    /**
     * Move o quadril para que, com esta inclinação de tronco, a pegada (braços quase estendidos)
     * fique em (±[hx], [barY], [barZ]) com os ombros [ahead] à frente da barra.
     */
    private fun Pose.placeForBar(hx: Float, barY: Float, barZ: Float, ahead: Float = 0.03f, reach: Float = REACH, grip: V3? = null): Pose {
        val s0 = shoulderL(copy(root = V3.ZERO))
        val dx = hx - s0.x
        val shY = barY + sqrt(reach * reach - dx * dx - ahead * ahead)
        val shZ = barZ + ahead
        return copy(root = v(root.x, shY - s0.y, shZ - s0.z)).hangAt(hx, barZ, reach, grip)
    }

    /** Puxada do chão: chão → altura do joelho → em pé (força) e volta descendo pelo mesmo caminho. */
    private fun MotionBuilder.pullFromFloor(bottom: Pose, mid: Pose, top: Pose) {
        key(bottom, hold = 0.4f, move = 0.6f, effort = 0.45f, ease = Ease.IN)
        key(mid, hold = 0f, move = 0.6f, effort = 1f, ease = Ease.OUT)
        key(top, hold = 0.5f, move = 0.8f, effort = 0.75f, ease = Ease.IN)
        key(mid, hold = 0f, move = 0.8f, effort = 0.45f, ease = Ease.OUT)
    }

    // ================================================================== Aparelhos do grupo

    /** Smith: dois trilhos verticais em x = ±0,82 no plano z = [z]; os carrinhos acompanham a barra. */
    private fun smith(z: Float): List<Prop> {
        val rails = static(
            Rod(v(-0.82, 0, z), v(-0.82, 2.25, z), 0.028f, Palette.FRAME),
            Rod(v(0.82, 0, z), v(0.82, 2.25, z), 0.028f, Palette.FRAME),
            Rod(v(-0.82, 2.25, z), v(0.82, 2.25, z), 0.03f, Palette.FRAME),
            box(v(-0.95, 0, z - 0.3), v(-0.7, 0.04, z + 0.3), Palette.FRAME),
            box(v(0.7, 0, z - 0.3), v(0.95, 0.04, z + 0.3), Palette.FRAME),
        )
        val bar = Prop { s ->
            val c = (s.hand(Side.L) + s.hand(Side.R)) * 0.5f
            val y = c.y
            listOf(
                Rod(v(-0.82, y, z), v(0.82, y, z), 0.015f, Palette.METAL),
                box(v(-0.86, y - 0.05, z - 0.04), v(-0.78, y + 0.05, z + 0.04), Palette.DARK_METAL),
                box(v(0.78, y - 0.05, z - 0.04), v(0.86, y + 0.05, z + 0.04), Palette.DARK_METAL),
                disc(v(0.6, y, z), V3.LEFT, 0.2f, 0.04f, Palette.PLATE_RIM),
                disc(v(-0.6, y, z), V3.LEFT, 0.2f, 0.04f, Palette.PLATE_RIM),
            )
        }
        return listOf(rails, bar)
    }

    /** Polia baixa (só a base da coluna, para não esconder o atleta na vista de trás). */
    private fun lowPulley(anchor: V3, h: Float = 0.42f) = static(
        box(v(anchor.x - 0.07, 0, anchor.z - 0.2), v(anchor.x + 0.07, h, anchor.z - 0.06), Palette.FRAME),
        box(v(anchor.x - 0.2, 0, anchor.z - 0.3), v(anchor.x + 0.2, 0.03, anchor.z + 0.05), Palette.FRAME),
        Rod(anchor, v(anchor.x, anchor.y, anchor.z - 0.12), 0.02f, Palette.DARK_METAL),
    )

    /**
     * Estação de polia à frente do atleta (roldana baixa em [anchor]): dois montantes laterais com a barra de apoio
     * na altura [barY] (onde as mãos seguram) e a pilha de pesos ao lado, para não esconder o atleta na vista de frente.
     */
    private fun pulleyColumn(anchor: V3, h: Float = 1.9f, barY: Float = 1.12f) = static(
        Rod(v(-0.42, 0, anchor.z + 0.02), v(-0.42, h, anchor.z + 0.02), 0.03f, Palette.FRAME),
        Rod(v(0.42, 0, anchor.z + 0.02), v(0.42, h, anchor.z + 0.02), 0.03f, Palette.FRAME),
        Rod(v(-0.42, h, anchor.z + 0.02), v(0.42, h, anchor.z + 0.02), 0.03f, Palette.FRAME),
        Rod(v(-0.42, barY, anchor.z - 0.02), v(0.42, barY, anchor.z - 0.02), 0.018f, Palette.METAL),
        Rod(v(-0.42, 0.06, anchor.z + 0.02), v(0.42, 0.06, anchor.z + 0.02), 0.025f, Palette.FRAME),
        box(v(0.5, 0, anchor.z - 0.08), v(0.72, h, anchor.z + 0.12), Palette.FRAME),
        box(v(0.53, 0.06, anchor.z - 0.06), v(0.69, 0.5, anchor.z + 0.1), Palette.PLATE),
        Rod(v(anchor.x, anchor.y, anchor.z + 0.02), v(0.5, anchor.y, anchor.z + 0.02), 0.012f, Palette.DARK_METAL),
        box(v(-0.5, 0, anchor.z - 0.15), v(0.75, 0.03, anchor.z + 0.2), Palette.FRAME),
        sphere(anchor, 0.045f, Palette.DARK_METAL),
    )

    /** Pilha de pesos baixa de máquina (decorativa), centrada em (x, z). */
    private fun stack(x: Float, z: Float, h: Float = 1.25f, alongX: Boolean = false): List<Shape> {
        val w = if (alongX) v(0.14, 0, 0.09) else v(0.09, 0, 0.14)
        return listOf(
            box(v(x - w.x, 0, z - w.z), v(x + w.x, h, z + w.z), Palette.FRAME),
            box(v(x - w.x * 0.75f, 0.06, z - w.z * 0.75f), v(x + w.x * 0.75f, 0.45, z + w.z * 0.75f), Palette.PLATE),
        )
    }

    /** Tornozeleira presa na polia: cabo da roldana até o tornozelo. */
    private fun ankleCable(anchor: V3, side: Side) = Prop { s ->
        val a = s.leg(side).end
        listOf(Cable(anchor, a, 1.8f), capsule(a + v(0.05, 0, 0), a - v(0.05, 0, 0), 0.05f, Palette.DARK_METAL, extra = 0f))
    }

    /** Rolo acolchoado transversal (eixo x) num ponto do membro + braços da alavanca até o pivô (eixo do joelho). */
    private fun legRoller(
        sides: List<Side>, pivotY: Float, pivotZ: Float, along: Float = 0.85f, back: Float = 0.1f, halfLen: Float = 0.2f,
        pivotX: Float = 0.3f, armSides: Boolean = true,
    ) = Prop { s ->
        var c = V3.ZERO
        for (sd in sides) {
            val l = s.leg(sd)
            c = c + (l.mid + (l.end - l.mid) * along - l.front * back)
        }
        c = c * (1f / sides.size)
        val out = mutableListOf<Shape>(capsule(v(c.x - halfLen, c.y, c.z), v(c.x + halfLen, c.y, c.z), 0.055f, Palette.PAD, extra = 0f))
        if (armSides) {
            // Com um rolo só (unilateral), a alavanca fica só do lado de fora, sem cruzar a outra perna.
            val px = if (sides.size == 1) listOf(if (c.x >= 0f) c.x + halfLen + 0.04f else c.x - halfLen - 0.04f)
            else listOf(c.x + halfLen + 0.04f, c.x - halfLen - 0.04f)
            for (x in px) {
                val piv = v(if (x > c.x) maxOf(x, pivotX) else minOf(x, -pivotX), pivotY, pivotZ)
                out += sphere(piv, 0.05f, Palette.DARK_METAL)
                out += Rod(piv, v(piv.x, c.y, c.z), 0.024f, Palette.FRAME)
                out += Rod(v(piv.x, c.y, c.z), v(x, c.y, c.z), 0.02f, Palette.METAL)
            }
        }
        out
    }

    /** Barra hexagonal: o atleta fica dentro do hexágono e segura as alças laterais (pegada neutra). */
    private fun hexBar() = Prop { s ->
        val a = s.hand(Side.L); val b = s.hand(Side.R)
        val c = (a + b) * 0.5f
        val hw = 0.33f
        val pts = listOf(v(hw, 0, 0.15), v(0.14, 0, 0.33), v(-0.14, 0, 0.33), v(-hw, 0, 0.15), v(-hw, 0, -0.15), v(-0.14, 0, -0.33), v(0.14, 0, -0.33), v(hw, 0, -0.15))
        val out = mutableListOf<Shape>()
        for (i in pts.indices) out += Rod(c + pts[i], c + pts[(i + 1) % pts.size], 0.014f, Palette.METAL)
        for (sg in listOf(-1f, 1f)) {
            val hx = (if (sg > 0) a else b).x - c.x
            out += Rod(c + v(hx, 0, -0.1), c + v(hx, 0, 0.1), 0.016f, Palette.DARK_METAL)
            out += Rod(c + v(hx, 0, -0.1), c + v(sg * hw, 0, -0.1), 0.012f, Palette.METAL)
            out += Rod(c + v(hx, 0, 0.1), c + v(sg * hw, 0, 0.1), 0.012f, Palette.METAL)
            out += Rod(c + v(sg * hw, 0, 0), c + v(sg * 0.8f, 0, 0), 0.02f, Palette.METAL)
            out += disc(c + v(sg * 0.5f, 0, 0), V3.LEFT, 0.225f, 0.04f, Palette.PLATE_RIM)
            out += disc(c + v(sg * 0.55f, 0, 0), V3.LEFT, 0.18f, 0.04f, Palette.PLATE)
        }
        out
    }

    // ================================================================== Terra

    private val DL_FEET = planted(0.12, -0.05, toeOut = 8f)

    fun terraConvencional() = motion(View.LADO) {
        val base = Pose(neckFlex = -18f).both(leg = DL_FEET)
        val bottom = base.copy(pitch = 55f).placeForBar(0.24f, 0.225f, 0.045f, ahead = 0.04f)
        val mid = base.copy(pitch = 58f, neckFlex = -15f).placeForBar(0.24f, 0.47f, 0.045f, ahead = 0.02f)
        val top = Pose(root = v(0, 0.94, -0.07), pitch = -2f, neckFlex = 0f).both(leg = DL_FEET).hangAt(0.24f, 0.045f)
        prop(Gear.barbell())
        pullFromFloor(bottom, mid, top)
    }

    fun terraSumo() = motion(View.DESTAQUE) {
        val feet = planted(0.36, -0.04, toeOut = 35f, kneeOut = 0.5f)
        val base = Pose(neckFlex = -12f).both(leg = feet)
        val bottom = base.copy(pitch = 36f).placeForBar(0.17f, 0.225f, 0.05f, ahead = 0.04f)
        val mid = base.copy(pitch = 30f).placeForBar(0.17f, 0.5f, 0.05f, ahead = 0.03f)
        val top = Pose(root = v(0, 0.9, -0.06), pitch = -2f).both(leg = feet).hangAt(0.17f, 0.06f)
        prop(Gear.barbell())
        pullFromFloor(bottom, mid, top)
    }

    fun terraDeficit() = motion(View.LADO) {
        val h = 0.05f
        val feet = planted(0.12, -0.05, toeOut = 8f, y = Body.ANKLE_Y + h)
        val base = Pose(neckFlex = -18f).both(leg = feet)
        val bottom = base.copy(pitch = 52f).placeForBar(0.24f, 0.225f, 0.045f, ahead = 0.04f)
        val mid = base.copy(pitch = 58f, neckFlex = -15f).placeForBar(0.24f, 0.5f, 0.045f, ahead = 0.02f)
        val top = Pose(root = v(0, 0.94 + h, -0.07), pitch = -2f, neckFlex = 0f).both(leg = feet).hangAt(0.24f, 0.045f)
        prop(Gear.step(v(0, 0, -0.02), v(0.3, h / 2, 0.22), Palette.PLATE), Gear.barbell())
        pullFromFloor(bottom, mid, top)
    }

    fun terraHalteres() = motion(View.LADO) {
        val feet = planted(0.12, 0.0, toeOut = 8f)
        val g = V3.FWD
        val base = Pose(neckFlex = -20f).both(leg = feet)
        val bottom = base.copy(pitch = 52f).placeForBar(0.27f, 0.11f, 0.03f, ahead = 0.05f, reach = 0.615f, grip = g)
        val mid = base.copy(pitch = 45f, neckFlex = -15f).placeForBar(0.27f, 0.42f, 0.02f, ahead = 0.04f, grip = g)
        val top = Pose(root = v(0, 0.94, -0.02), neckFlex = 0f).both(leg = feet).hangAt(0.26f, 0.0f, grip = g)
        prop(Gear.dumbbells(size = 1.6f))
        pullFromFloor(bottom, mid, top)
    }

    fun terraSumoKettlebell() = motion(View.DESTAQUE) {
        val feet = planted(0.33, 0.0, toeOut = 35f, kneeOut = 0.5f)
        val base = Pose(neckFlex = -12f).both(leg = feet)
        val bottom = base.copy(pitch = 40f).placeForBar(0.05f, 0.26f, 0.04f, ahead = 0.05f)
        val mid = base.copy(pitch = 32f).placeForBar(0.05f, 0.5f, 0.04f, ahead = 0.04f)
        val top = Pose(root = v(0, 0.91, -0.02), pitch = 0f).both(leg = feet).hangAt(0.05f, 0.05f)
        prop(Gear.kettlebell(bothHands = true))
        pullFromFloor(bottom, mid, top)
    }

    fun terraPegadaArranco() = motion(View.DESTAQUE) {
        val base = Pose(neckFlex = -18f).both(leg = DL_FEET)
        val hx = 0.52f
        val bottom = base.copy(pitch = 52f).placeForBar(hx, 0.225f, 0.045f, ahead = 0.05f)
        val mid = base.copy(pitch = 58f, neckFlex = -15f).placeForBar(hx, 0.44f, 0.045f, ahead = 0.03f)
        val top = Pose(root = v(0, 0.94, -0.07), pitch = -2f, neckFlex = 0f).both(leg = DL_FEET).hangAt(hx, 0.045f)
        prop(Gear.barbell())
        pullFromFloor(bottom, mid, top)
    }

    // ================================================================== Terra romeno / stiff

    /** Distância quadril–tornozelo com o joelho flexionado [flex] graus. */
    private fun legReach(flex: Float): Float {
        val t = Body.THIGH; val sh = Body.SHIN
        return sqrt(t * t + sh * sh + 2 * t * sh * cos(rad(flex)))
    }

    /**
     * Dobradiça em pé (terra romeno, stiff): u = 0 em pé, u = 1 embaixo.
     * O quadril vai [hipBack] para trás, o tronco inclina até [pitch] e os joelhos ficam com [knee] graus.
     * A pegada desce rente às pernas: z da barra vai de [topZ] a [bottomZ].
     */
    private fun hinge(
        u: Float, hx: Float, topZ: Float, bottomZ: Float, pitch: Float, hipBack: Float, knee: Float,
        feet: Ik = planted(0.12, 0.0), grip: V3? = null, reach: Float = REACH, neck: Float = -22f, topKnee: Float = knee,
    ): Pose {
        val e = u * u * (3 - 2 * u) * 0.35f + u * 0.65f
        val k = topKnee + (knee - topKnee) * u
        val dz = feet.target.z + 0.02f + (hipBack - 0.02f) * u
        val dx = Body.HIP_HALF - feet.target.x
        val r = legReach(k) - 0.004f
        val y = feet.target.y + sqrt(max(0.1f, r * r - dz * dz - dx * dx))
        return Pose(root = v(0, y, feet.target.z - dz), pitch = pitch * e, neckFlex = neck * u)
            .both(leg = feet).hangAt(hx, topZ + (bottomZ - topZ) * u, reach, grip)
    }

    /** Repetição de dobradiça: desce (excêntrica lenta) passando por uma pose intermediária e sobe com força. */
    private fun MotionBuilder.hingeRep(pose: (Float) -> Pose, down: Float = 1.6f, up: Float = 1.1f) {
        val top = pose(0f); val mid = pose(0.5f); val bottom = pose(1f)
        key(top, hold = 0.4f, move = down / 2, effort = 0.2f, ease = Ease.IN)
        key(mid, hold = 0f, move = down / 2, effort = 0.45f, ease = Ease.OUT)
        key(bottom, hold = 0.2f, move = up / 2, effort = 1f, ease = Ease.IN)
        key(mid, hold = 0f, move = up / 2, effort = 0.9f, ease = Ease.OUT)
    }

    fun romenoBarra() = motion(View.LADO) {
        prop(Gear.barbell())
        hingeRep({ u -> hinge(u, 0.23f, 0.1f, 0.12f, pitch = 74f, hipBack = 0.24f, knee = 20f) })
    }

    fun romenoHalteres() = motion(View.LADO) {
        prop(Gear.dumbbells())
        hingeRep({ u -> hinge(u, 0.2f, 0.1f, 0.13f, pitch = 72f, hipBack = 0.23f, knee = 20f) })
    }

    fun romenoKettlebell() = motion(View.LADO) {
        prop(Gear.kettlebell(bothHands = true))
        hingeRep({ u -> hinge(u, 0.05f, 0.1f, 0.15f, pitch = 70f, hipBack = 0.22f, knee = 20f, feet = planted(0.16, 0.0, toeOut = 10f)) })
    }

    fun romenoSmith() = motion(View.DESTAQUE) {
        val barZ = 0.12f
        smith(barZ).forEach { prop(it) }
        hingeRep({ u -> hinge(u, 0.23f, barZ, barZ, pitch = 72f, hipBack = 0.26f, knee = 22f, feet = planted(0.12, 0.02)) })
    }

    fun romenoHexagonal() = motion(View.DESTAQUE) {
        prop(hexBar())
        hingeRep({ u -> hinge(u, 0.26f, 0.0f, 0.08f, pitch = 64f, hipBack = 0.2f, knee = 24f, grip = V3.FWD) })
    }

    fun stiffBarra() = motion(View.LADO) {
        prop(Gear.barbell())
        hingeRep({ u -> hinge(u, 0.23f, 0.1f, 0.13f, pitch = 86f, hipBack = 0.22f, knee = 7f, neck = -28f) }, down = 1.8f)
    }

    fun stiffHalteres() = motion(View.LADO) {
        prop(Gear.dumbbells())
        hingeRep({ u -> hinge(u, 0.2f, 0.1f, 0.14f, pitch = 84f, hipBack = 0.21f, knee = 7f, neck = -28f) }, down = 1.8f)
    }

    fun romenoUnilateral() = motion(View.LADO) {
        // Apoio na perna direita; halter na mão esquerda; perna esquerda vai para trás alinhada ao tronco.
        val stance = Ik(v(-0.09, Body.ANKLE_Y, 0.0), Frame.WORLD, pole = v(-0.1, 0.15, 1), end = toe(-5f))
        fun pose(u: Float): Pose {
            val e = u * u * (3 - 2 * u) * 0.35f + u * 0.65f
            val r = legReach(12f + 8f * u) - 0.004f
            val dz = 0.02f + 0.15f * u
            val p = Pose(root = v(0, Body.ANKLE_Y + sqrt(r * r - dz * dz), -dz), pitch = 80f * e, neckFlex = -25f * u)
                .copy(legL = fk(D.dir(6f - 3f * u, 180f), 38f - 34f * u), legR = stance)
                .side(Side.R, arm = fk(D.dir(18f + 20f * u, -10f + 40f * u), 10f))
            val sh = shoulderL(p)
            val hz = 0.06f + 0.12f * u
            val dzh = hz - sh.z
            val y = sh.y - sqrt(REACH * REACH - 0.02f * 0.02f - dzh * dzh)
            return p.copy(armL = ik(sh.x - 0.02f, y, hz, pole = ARM_BACK, grip = V3.FWD))
        }
        prop(Gear.dumbbells(Side.L))
        hingeRep(::pose, down = 1.7f, up = 1.2f)
    }

    // ================================================================== Good morning

    private val ON_TRAPS = ik(0.42, -0.03, -0.08, frame = Frame.CHEST, pole = v(0.2, -1, -0.6))

    fun goodMorningBarra() = motion(View.LADO) {
        val feet = planted(0.13, 0.0)
        val top = Pose(root = v(0, 0.93, -0.02)).both(arm = ON_TRAPS, leg = feet)
        val bottom = Pose(root = v(0, 0.91, -0.24), pitch = 78f, neckFlex = -28f).both(arm = ON_TRAPS, leg = feet)
        prop(Gear.barbell())
        repDown(top, bottom, down = 1.8f, up = 1.2f)
    }

    fun goodMorningSmith() = motion(View.DESTAQUE) {
        // Trilho vertical: a barra (no trapézio) fica sempre em z = 0, então o quadril vai bem para trás.
        val feet = planted(0.13, 0.1)
        fun at(pitch: Float, hipY: Float, neck: Float): Pose {
            val p = Pose(root = v(0, hipY, 0), pitch = pitch, neckFlex = neck).both(arm = ON_TRAPS, leg = feet)
            val sk = Rig.solve(p)
            val bz = (sk.hand(Side.L).z + sk.hand(Side.R).z) * 0.5f
            return p.copy(root = v(0, hipY, -bz))
        }
        val top = at(0f, 0.93f, 0f)
        val mid = at(32f, 0.87f, -12f)
        val bottom = at(58f, 0.78f, -24f)
        smith(0f).forEach { prop(it) }
        key(top, hold = 0.35f, move = 0.9f, effort = 0.2f, ease = Ease.IN)
        key(mid, hold = 0f, move = 0.9f, effort = 0.5f, ease = Ease.OUT)
        key(bottom, hold = 0.25f, move = 0.55f, effort = 1f, ease = Ease.IN)
        key(mid, hold = 0f, move = 0.55f, effort = 0.8f, ease = Ease.OUT)
    }

    fun goodMorningSentado() = motion(View.DESTAQUE) {
        val feet = planted(0.3, 0.48, toeOut = 20f, kneeOut = 0.3f)
        val up = Pose(root = v(0, 0.53, 0.02)).both(arm = ON_TRAPS, leg = feet)
        val down = up.copy(pitch = 52f, neckFlex = -24f)
        prop(Gear.flatBench(v(0, 0, -0.42), length = 1.2f), Gear.barbell())
        repDown(up, down, down = 1.7f, up = 1.2f)
    }

    // ================================================================== Pull-through

    fun pullThrough() = motion(View.LADO) {
        val feet = planted(0.21, 0.0, toeOut = 15f, kneeOut = 0.25f)
        val anchor = v(0, 0.12, -1.05)
        val top = Pose(root = v(0, 0.92, -0.02), pitch = -2f).both(leg = feet).hangAt(0.04f, 0.2f, reach = 0.6f)
        val bottom = Pose(root = v(0, 0.84, -0.3), pitch = 70f, neckFlex = -25f).both(leg = feet).hangAt(0.04f, -0.12f, reach = 0.6f)
        prop(lowPulley(anchor), Gear.cable(anchor, toMiddle = true, handle = "corda", column = false))
        repDown(top, bottom, down = 1.5f, up = 1.0f)
    }

    // ================================================================== Flexoras

    private const val MESA_H = 0.62f

    /** Mesa flexora: estofado (z de -0,37 a 0,6), alças à frente, pilha de pesos ao lado e o rolo no tornozelo. */
    private fun mesaFlexoraProps(sides: List<Side>): List<Prop> {
        val h = MESA_H
        val frame = static(
            listOf(
                box(v(-0.17, h - 0.08, -0.37), v(0.17, h, 0.6), Palette.PAD),
                box(v(-0.06, 0, -0.2), v(0.06, h - 0.08, -0.1), Palette.FRAME),
                box(v(-0.06, 0, 0.4), v(0.06, h - 0.08, 0.5), Palette.FRAME),
                box(v(-0.3, 0, -0.25), v(0.3, 0.03, -0.05), Palette.FRAME),
                box(v(-0.3, 0, 0.35), v(0.3, 0.03, 0.55), Palette.FRAME),
                Rod(v(0.22, h - 0.2, 0.8), v(0.22, h + 0.0, 0.8), 0.02f, Palette.METAL),
                Rod(v(-0.22, h - 0.2, 0.8), v(-0.22, h + 0.0, 0.8), 0.02f, Palette.METAL),
                Rod(v(0.1, h - 0.2, 0.58), v(0.22, h - 0.2, 0.8), 0.02f, Palette.FRAME),
                Rod(v(-0.1, h - 0.2, 0.58), v(-0.22, h - 0.2, 0.8), 0.02f, Palette.FRAME),
            ) + stack(0.62f, 0.2f, 1.15f),
        )
        return listOf(frame, legRoller(sides, h + 0.11f, -0.44f, along = 0.88f, back = 0.1f, halfLen = if (sides.size == 1) 0.15f else 0.2f))
    }

    private fun prone(h: Float) = Pose(root = v(0, h + 0.11, 0), pitch = 90f, neckFlex = -18f)
        .both(arm = ik(0.22, h - 0.1, 0.8, pole = v(1, -0.3, 0.2)))

    fun mesaFlexora() = motion(View.LADO) {
        val base = prone(MESA_H)
        val start = base.both(leg = fk(D.DOWN, 10f))
        val end = base.both(leg = fk(D.DOWN, 118f))
        mesaFlexoraProps(listOf(Side.L, Side.R)).forEach { prop(it) }
        rep(start, end, toEnd = 1.0f, back = 1.6f, holdEnd = 0.8f)
    }

    fun mesaFlexoraUnilateral() = motion(View.LADO) {
        val base = prone(MESA_H).both(leg = fk(D.DOWN, 6f))
        val start = base.side(Side.R, leg = fk(D.DOWN, 10f))
        val end = base.side(Side.R, leg = fk(D.DOWN, 120f))
        mesaFlexoraProps(listOf(Side.R)).forEach { prop(it) }
        rep(start, end, toEnd = 1.0f, back = 1.6f, holdEnd = 0.6f)
    }

    private const val SEAT_H = 0.48f

    /** Cadeira flexora: assento, encosto reclinado, trava sobre as coxas e rolo atrás dos tornozelos. */
    private fun cadeiraFlexoraProps(sides: List<Side>): List<Prop> {
        val h = SEAT_H
        val frame = static(
            listOf(
                box(v(-0.2, h - 0.08, -0.25), v(0.2, h, 0.3), Palette.PAD),
                tiltedBox(v(0, 0.93, -0.22), v(0.18, 0.32, 0.04), -10f, Palette.PAD),
                box(v(-0.06, 0, -0.1), v(0.06, h - 0.08, 0.1), Palette.FRAME),
                box(v(-0.3, 0, -0.35), v(0.3, 0.03, 0.4), Palette.FRAME),
                Rod(v(-0.05, h - 0.06, -0.24), v(-0.05, 0.75, -0.33), 0.025f, Palette.FRAME),
                capsule(v(-0.22, h + 0.22, 0.32), v(0.22, h + 0.22, 0.32), 0.055f, Palette.PAD, extra = 0f),
                Rod(v(0.3, h + 0.22, 0.32), v(0.22, h + 0.22, 0.32), 0.02f, Palette.METAL),
                Rod(v(0.3, h + 0.22, 0.32), v(0.3, h - 0.05, 0.3), 0.024f, Palette.FRAME),
                Rod(v(-0.3, h + 0.22, 0.32), v(-0.22, h + 0.22, 0.32), 0.02f, Palette.METAL),
                Rod(v(-0.3, h + 0.22, 0.32), v(-0.3, h - 0.05, 0.3), 0.024f, Palette.FRAME),
                Rod(v(0.27, h - 0.05, 0.05), v(0.27, h + 0.06, 0.12), 0.02f, Palette.METAL),
                Rod(v(-0.27, h - 0.05, 0.05), v(-0.27, h + 0.06, 0.12), 0.02f, Palette.METAL),
                Rod(v(0.2, h - 0.05, 0.05), v(0.3, h - 0.05, 0.05), 0.02f, Palette.FRAME),
                Rod(v(-0.2, h - 0.05, 0.05), v(-0.3, h - 0.05, 0.05), 0.02f, Palette.FRAME),
            ) + stack(0.62f, -0.1f, 1.2f),
        )
        return listOf(frame, legRoller(sides, h + 0.09f, 0.44f, along = 0.86f, back = 0.1f, halfLen = if (sides.size == 1) 0.15f else 0.2f))
    }

    private fun seatedCurlBase() = Pose(root = v(0, SEAT_H + 0.09, 0), pitch = -10f, neckFlex = 8f)
        .both(arm = ik(0.27, SEAT_H + 0.09, 0.12, pole = v(1, 0, -0.6)))

    private fun seatedLeg(bend: Float) = fk(D.dir(80, 0), bend, bendTo = V3.DOWN)

    fun cadeiraFlexora() = motion(View.LADO) {
        val start = seatedCurlBase().both(leg = seatedLeg(14f))
        val end = seatedCurlBase().both(leg = seatedLeg(112f))
        cadeiraFlexoraProps(listOf(Side.L, Side.R)).forEach { prop(it) }
        rep(start, end, toEnd = 1.0f, back = 1.6f, holdEnd = 0.8f)
    }

    fun cadeiraFlexoraUnilateral() = motion(View.LADO) {
        val base = seatedCurlBase().both(leg = seatedLeg(80f))
        val start = base.side(Side.R, leg = seatedLeg(14f))
        val end = base.side(Side.R, leg = seatedLeg(112f))
        cadeiraFlexoraProps(listOf(Side.R)).forEach { prop(it) }
        rep(start, end, toEnd = 1.0f, back = 1.6f, holdEnd = 0.6f)
    }

    fun flexoraEmPeMaquina() = motion(View.LADO) {
        val base = Pose(root = v(0, 0.94, -0.02), pitch = 18f, neckFlex = -10f)
            .copy(legL = planted(0.1, 0.02))
        val sk0 = Rig.solve(base.side(Side.R, leg = fk(D.dir(22, 0), 8f)))
        val sh = sk0.arm(Side.L).root
        val padTop = sh.y - Body.UPPER_ARM - 0.05f
        val knee = sk0.leg(Side.R).mid
        val arms = ik(0.15, padTop + 0.05, sh.z + 0.3, pole = v(0.3, -1, -0.3))
        val start = base.both(arm = arms).side(Side.R, leg = fk(D.dir(22, 0), 8f))
        val end = base.both(arm = arms).side(Side.R, leg = fk(D.dir(22, 0), 118f))
        prop(
            static(
                listOf(
                    box(v(-0.25, padTop - 0.07, sh.z - 0.02), v(0.25, padTop, sh.z + 0.42), Palette.PAD),
                    capsule(v(knee.x - 0.12, knee.y + 0.02, knee.z + 0.13), v(knee.x + 0.12, knee.y + 0.02, knee.z + 0.13), 0.06f, Palette.PAD, extra = 0f),
                    box(v(-0.06, 0, sh.z + 0.42), v(0.06, padTop - 0.07, sh.z + 0.55), Palette.FRAME),
                    Rod(v(knee.x, knee.y + 0.02, knee.z + 0.19), v(knee.x, knee.y + 0.02, sh.z + 0.45), 0.025f, Palette.FRAME),
                    box(v(-0.3, 0, -0.2), v(0.3, 0.03, sh.z + 0.6), Palette.FRAME),
                ) + stack(0.55f, sh.z + 0.35f, 1.3f),
            ),
            legRoller(listOf(Side.R), knee.y, knee.z, along = 0.88f, back = 0.1f, halfLen = 0.13f, pivotX = 0.25f),
        )
        rep(start, end, toEnd = 1.0f, back = 1.6f, holdEnd = 0.5f)
    }

    fun flexoraPoliaEmPe() = motion(View.LADO) {
        val anchor = v(-0.09, 0.08, 0.62)
        val base = Pose(root = v(0, 0.945, -0.02), pitch = 12f, neckFlex = -8f)
            .copy(legL = planted(0.1, 0.0))
            .both(arm = ik(0.14, 1.12, 0.6, pole = v(0.5, -0.4, -1)))
        val start = base.side(Side.R, leg = fk(D.dir(15, 0), 14f))
        val end = base.side(Side.R, leg = fk(D.dir(15, 0), 112f))
        prop(pulleyColumn(anchor), ankleCable(anchor, Side.R))
        rep(start, end, toEnd = 1.0f, back = 1.6f, holdEnd = 0.5f)
    }

    fun flexoraHalterDeitado() = motion(View.LADO) {
        val h = 0.44f
        val base = Pose(root = v(0, h + 0.11, 0), pitch = 90f, neckFlex = -12f)
            .both(arm = ik(0.17, h - 0.1, 0.78, pole = v(1, 0.3, 0)))
        val inward = v(-0.07, -1, 0).norm()
        val start = base.both(leg = fk(inward, 10f))
        val end = base.both(leg = fk(inward, 82f))
        prop(Gear.flatBench(v(0, 0, 0.25), length = 1.2f, h = h))
        prop(Prop { s ->
            val l = s.leg(Side.L); val r = s.leg(Side.R)
            val shin = ((l.end - l.mid) + (r.end - r.mid)).norm()
            val fd = (l.endDir + r.endDir).norm()
            val c = (l.end + r.end) * 0.5f + fd * 0.07f + shin * 0.02f
            Gear.dumbbell(c, shin, 1.2f)
        })
        rep(start, end, toEnd = 1.0f, back = 1.7f, holdEnd = 0.4f)
    }

    fun flexaoJoelhosBola() = motion(View.LADO) {
        val r = 0.3f
        val neckY = 0.17f; val neckZ = -0.52f
        fun pose(hipY: Float, ankleY: Float, ankleZ: Float): Pose {
            val b = kotlin.math.asin(((hipY - neckY) / Body.TORSO).coerceIn(-1f, 1f))
            val rootZ = neckZ + Body.TORSO * cos(b)
            return Pose(root = v(0, hipY, rootZ), pitch = -90f - Math.toDegrees(b.toDouble()).toFloat(), neckFlex = 28f)
                .both(
                    arm = ik(0.66, 0.05, -0.3, pole = v(0.3, 1, 0), end = v(1, -0.1, 0.2).norm()),
                    leg = Ik(v(0.1, ankleY, ankleZ), Frame.WORLD, pole = v(0.15, 1, 0), end = v(0, 1, 0.3).norm()),
                )
        }
        val straight = pose(0.33f, 0.615f, 0.78f)
        val curled = pose(0.47f, 0.53f, 0.4f)
        prop(Gear.mat(v(0, 0, -0.3), length = 1.4f))
        prop(Prop { s ->
            val a = (s.leg(Side.L).end + s.leg(Side.R).end) * 0.5f
            val ca = ((a.y - r) / (r + 0.05f)).coerceIn(-1f, 1f)
            val sa = sqrt(1 - ca * ca)
            listOf(sphere(v(0, r, a.z + (r + 0.05f) * sa), r, 0xFF3A6E8F.toInt()))
        })
        // Começa no chão, sobe o quadril, flexiona os joelhos (quadril alto) e estende de volta.
        rep(straight, curled, toEnd = 1.0f, back = 1.5f, holdStart = 0.3f, holdEnd = 0.5f)
    }

    fun hiperextensaoReversa() = motion(View.LADO) {
        val h = 0.85f
        val base = Pose(root = v(0, h + 0.11, 0), pitch = 90f, neckFlex = -10f)
            .both(arm = ik(0.2, h - 0.1, 0.85, pole = v(1, 0.3, -0.3)))
        val down = base.both(leg = fk(D.dir(70, 0), 4f, end = V3.DOWN))
        val up = base.both(leg = fk(D.dir(-4, 0), 2f, end = V3.DOWN))
        prop(Gear.flatBench(v(0, 0, 0.58), length = 1.05f, h = h))
        rep(down, up, toEnd = 1.0f, back = 1.6f, holdEnd = 0.5f)
    }

    // ================================================================== Hiperextensões

    /** Braços cruzados sobre o peito (referencial do tórax). */
    private fun Pose.armsCrossed(): Pose = copy(
        armL = ik(-0.09, -0.1, 0.16, frame = Frame.CHEST, pole = v(0.6, -1, 0.2)),
        armR = ik(0.09, -0.15, 0.19, frame = Frame.CHEST, pole = v(-0.6, -1, 0.2)),
    )

    /** Banco romano horizontal: quadril na borda do apoio (z = 0), calcanhares sob o rolo em z ≈ -0,86. */
    private const val ROMANO_Y = 1.0f

    private fun romanoProps(): Prop {
        val y = ROMANO_Y
        return static(
            box(v(-0.18, y - 0.17, -0.38), v(0.18, y - 0.09, -0.03), Palette.PAD),
            capsule(v(-0.16, y + 0.1, -0.8), v(0.16, y + 0.1, -0.8), 0.055f, Palette.PAD, extra = 0f),
            box(v(-0.16, y - 0.24, -0.98), v(0.16, y - 0.2, -0.82), Palette.DARK_METAL),
            Rod(v(0.2, y + 0.1, -0.8), v(0.2, y - 0.22, -0.84), 0.022f, Palette.FRAME),
            Rod(v(-0.2, y + 0.1, -0.8), v(-0.2, y - 0.22, -0.84), 0.022f, Palette.FRAME),
            box(v(-0.05, 0, -0.95), v(0.05, y - 0.22, -0.85), Palette.FRAME),
            box(v(-0.05, 0, -0.28), v(0.05, y - 0.17, -0.18), Palette.FRAME),
            Rod(v(0, y - 0.6, -0.23), v(0, y - 0.6, -0.9), 0.03f, Palette.FRAME),
            box(v(-0.3, 0, -1.05), v(0.3, 0.03, -0.1), Palette.FRAME),
        )
    }

    private fun romanoPose(pitch: Float, neck: Float = 0f) = Pose(root = v(0, ROMANO_Y, 0), pitch = pitch, neckFlex = neck)
        .both(leg = Ik(v(0.1, ROMANO_Y - 0.02f, -0.85), Frame.WORLD, pole = V3.DOWN, end = V3.DOWN))

    fun hiperextensaoBancoRomano() = motion(View.LADO) {
        val down = romanoPose(168f, 0f).armsCrossed()
        val up = romanoPose(90f, -6f).armsCrossed()
        prop(romanoProps())
        rep(down, up, toEnd = 1.1f, back = 1.6f, holdEnd = 0.5f)
    }

    fun hiperextensaoComAnilha() = motion(View.LADO) {
        val hands = ik(0.1, -0.15, 0.2, frame = Frame.CHEST, pole = v(1, -1, -0.2))
        val down = romanoPose(165f, 0f).both(arm = hands)
        val up = romanoPose(90f, -6f).both(arm = hands)
        prop(romanoProps())
        prop(Prop { s ->
            val c = (s.hand(Side.L) + s.hand(Side.R)) * 0.5f
            val f = s.chestRot.apply(V3.FWD)
            listOf(disc(c + f * 0.02f, f, 0.21f, 0.045f, Palette.PLATE_RIM, seeThrough = false), sphere(c + f * 0.045f, 0.03f, Palette.PLATE))
        })
        rep(down, up, toEnd = 1.1f, back = 1.7f, holdEnd = 0.5f)
    }

    /** Banco de hiperextensão 45°: pés na plataforma atrás, apoio sob o alto das coxas. */
    fun hiperextensao45() = motion(View.LADO) {
        val d = v(0, -0.707, -0.707)
        val ankleY = Body.ANKLE_Y + 0.06f
        val hip = v(0, ankleY + 0.85f * 0.707f, 0)
        val ankleZ = -0.85f * 0.707f
        fun pose(pitch: Float, neck: Float, flex: Float) = Pose(root = hip, pitch = pitch, flex = flex, neckFlex = neck)
            .both(leg = Ik(v(0.12, ankleY, ankleZ), Frame.WORLD, pole = v(0.25, -0.7, 0.7), end = v(0.3, 0.55, 0.78).norm()))
            .armsCrossed()
        val down = pose(132f, 26f, 18f)
        val up = pose(45f, 30f, 14f)
        val n = v(0, -0.707, 0.707)
        val padC = hip + d * 0.2f + n * 0.125f
        val rollC = v(0, ankleY, ankleZ) + v(0, 0.707, -0.707) * 0.09f + v(0, 0.707, 0.707) * 0.05f
        prop(static(
            tiltedBox(padC, v(0.18, 0.04, 0.2), -45f, Palette.PAD),
            capsule(rollC + v(-0.16, 0, 0), rollC + v(0.16, 0, 0), 0.05f, Palette.PAD, extra = 0f),
            tiltedBox(v(0, ankleY - 0.08f, ankleZ - 0.02f), v(0.2, 0.02, 0.16), -20f, Palette.DARK_METAL),
            Rod(v(0, ankleY - 0.1f, ankleZ), padC - n * 0.06f, 0.035f, Palette.FRAME),
            Rod(v(0, 0.03, padC.z - 0.05f), padC - n * 0.06f, 0.03f, Palette.FRAME),
            Rod(v(0, 0.03, ankleZ - 0.05f), v(0, ankleY - 0.1f, ankleZ), 0.03f, Palette.FRAME),
            box(v(-0.3, 0, ankleZ - 0.2f), v(0.3, 0.03, padC.z + 0.1f), Palette.FRAME),
        ))
        rep(down, up, toEnd = 1.1f, back = 1.6f, holdEnd = 0.6f)
    }

    fun extensaoLombarMaquina() = motion(View.LADO) {
        val h = SEAT_H
        val base = Pose(root = v(0, h + 0.09, 0), neckFlex = 0f).both(leg = planted(0.14, 0.44, toeOut = 8f, y = Body.ANKLE_Y + 0.05f)).armsCrossed()
        val start = base.copy(pitch = 22f, flex = 30f, neckFlex = 12f)
        val end = base.copy(pitch = -14f, flex = -6f, neckFlex = -4f)
        prop(static(listOf(
            box(v(-0.2, h - 0.08, -0.2), v(0.2, h, 0.3), Palette.PAD),
            box(v(-0.06, 0, -0.05), v(0.06, h - 0.08, 0.1), Palette.FRAME),
            box(v(-0.3, 0, -0.45), v(0.3, 0.03, 0.6), Palette.FRAME),
            box(v(-0.22, 0, 0.36), v(0.22, 0.05, 0.62), Palette.DARK_METAL),
            capsule(v(-0.22, h + 0.2, 0.3), v(0.22, h + 0.2, 0.3), 0.05f, Palette.PAD, extra = 0f),
            Rod(v(0.28, h + 0.2, 0.3), v(0.28, h - 0.05, 0.25), 0.022f, Palette.FRAME),
            Rod(v(-0.28, h + 0.2, 0.3), v(-0.28, h - 0.05, 0.25), 0.022f, Palette.FRAME),
        ) + stack(0.62f, -0.25f, 1.2f)))
        prop(Prop { s ->
            val up = s.chestRot.apply(V3.UP); val f = s.chestRot.apply(V3.FWD)
            val c = s.neck - up * 0.17f - f * 0.17f
            val piv = s.pelvis + v(0, 0.05, -0.02)
            val out = mutableListOf<Shape>(Box(c, s.chestRot, v(0.2f, 0.12f, 0.035f), Palette.PAD))
            for (sg in listOf(-1f, 1f)) {
                val pv = v(sg * 0.27f, piv.y, piv.z)
                out += sphere(pv, 0.045f, Palette.DARK_METAL)
                out += Rod(pv, v(sg * 0.27f, c.y, c.z) - f * 0.03f, 0.022f, Palette.FRAME)
                out += Rod(v(sg * 0.27f, c.y, c.z) - f * 0.03f, c + s.chestRot.apply(v(sg * 0.2f, 0, -0.03f)), 0.02f, Palette.FRAME)
            }
            out
        })
        rep(start, end, toEnd = 1.2f, back = 1.8f, holdEnd = 0.4f)
    }

    fun extensaoLombarBola() = motion(View.LADO) {
        val r = 0.33f
        val ball = v(0, r, 0.06)
        val hip = v(0, 0.76, -0.07)
        val ankle = v(0.24, 0.17, -0.6)
        val hands = ik(0.1, 0.2, -0.1, frame = Frame.CHEST, pole = v(1, 0.2, 0.3))
        fun pose(pitch: Float, neck: Float) = Pose(root = hip, pitch = pitch, neckFlex = neck)
            .both(arm = hands, leg = Ik(ankle, Frame.WORLD, pole = v(0.3, -1, 0.2), end = v(0.2, -0.5, 0.85).norm()))
        val down = pose(118f, 6f)
        val up = pose(48f, -4f)
        prop(Gear.swissBall(ball, r))
        rep(down, up, toEnd = 1.1f, back = 1.6f, holdEnd = 0.5f)
    }

    // ================================================================== Hip thrust e ponte

    /** Borda do banco onde as escápulas apoiam (banco transversal, tampo a 0,40 m). */
    private const val HT_EDGE_Y = 0.40f
    private const val HT_EDGE_Z = -0.38f

    /**
     * Corpo do hip thrust para a inclinação [pitch] do tronco (-90 = paralelo ao chão no topo, ~-45 embaixo).
     * As escápulas ficam na borda do banco; [slide] desloca o apoio das costas sobre o banco (z).
     */
    private fun htPose(pitch: Float, neck: Float, slide: Float = 0f): Pose {
        val p = rad(pitch)
        val ny = -sin(p); val nz = cos(p)
        val uy = cos(p); val uz = sin(p)
        val qy = HT_EDGE_Y + ny * 0.12f
        val qz = HT_EDGE_Z + nz * 0.12f + slide
        return Pose(root = v(0, qy - uy * 0.38f, qz - uz * 0.38f), pitch = pitch, neckFlex = neck)
    }

    /** Ponto sobre a dobra do quadril onde fica a barra/halter (mesmo cálculo que o esqueleto faz). */
    private fun hipLoad(p: Pose, up: Float = 0.16f): V3 = p.root + Rot.x(p.pitch).apply(v(0, 0.02, up))

    private fun Pose.handsOnHips(hx: Float, up: Float = 0.16f, grip: V3? = null): Pose {
        val b = hipLoad(this, up)
        return both(arm = ik(hx, b.y + 0.01f, b.z, pole = v(0.6, -0.2, -1), grip = grip))
    }

    private fun htBench() = Gear.flatBench(v(0, 0, HT_EDGE_Z - 0.14f), length = 1.3f, h = HT_EDGE_Y, yaw = 90f)

    private val HT_FEET = Ik(v(0.13, Body.ANKLE_Y, 0.46), Frame.WORLD, pole = v(0.15, 1, 0.3), end = V3.FWD)

    /** bottom → meio → topo (força, segura 1 s) → meio → bottom. */
    private fun MotionBuilder.thrust(bottom: Pose, mid: Pose, top: Pose) {
        key(bottom, hold = 0.3f, move = 0.5f, effort = 0.3f, ease = Ease.IN)
        key(mid, hold = 0f, move = 0.5f, effort = 0.9f, ease = Ease.OUT)
        key(top, hold = 0.9f, move = 0.75f, effort = 1f, ease = Ease.IN)
        key(mid, hold = 0f, move = 0.75f, effort = 0.5f, ease = Ease.OUT)
    }

    private fun htBarKeys(feet: Ik = HT_FEET, slide: Float = 0f, hx: Float = 0.3f): Triple<Pose, Pose, Pose> {
        fun k(pitch: Float, neck: Float, sl: Float) = htPose(pitch, neck, sl).both(leg = feet).handsOnHips(hx)
        return Triple(k(-46f, 6f, 0f), k(-68f, 14f, slide * 0.5f), k(-90f, 24f, slide))
    }

    private fun hipBar(up: Float = 0.16f, plates: Int = 2) = listOf(
        Gear.barbellAt(plates = plates) { s -> (s.pelvis + s.pelvisRot.apply(v(0, 0.02, up))) to V3.LEFT },
        Gear.padAt(r = 0.045f, len = 0.36f) { s -> (s.pelvis + s.pelvisRot.apply(v(0, 0.02, up - 0.01f))) to V3.LEFT },
    )

    fun hipThrustBarra() = motion(View.LADO) {
        val (b, m, t) = htBarKeys()
        prop(htBench())
        hipBar().forEach { prop(it) }
        thrust(b, m, t)
    }

    fun hipThrustMiniBand() = motion(View.DESTAQUE) {
        val feet = Ik(v(0.17, Body.ANKLE_Y, 0.46), Frame.WORLD, pole = v(0.8, 1, 0.3), end = toe(15f))
        val (b, m, t) = htBarKeys(feet)
        prop(htBench(), Gear.miniBand())
        hipBar().forEach { prop(it) }
        thrust(b, m, t)
    }

    fun hipThrustSmith() = motion(View.DESTAQUE) {
        val slide = 0.09f
        val feet = Ik(v(0.13, Body.ANKLE_Y, 0.46 + slide), Frame.WORLD, pole = v(0.15, 1, 0.3), end = V3.FWD)
        val (b, m, t) = htBarKeys(feet, slide)
        prop(htBench())
        smith(0.09f).forEach { prop(it) }
        prop(Gear.padAt(r = 0.045f, len = 0.36f) { s -> (s.pelvis + s.pelvisRot.apply(v(0, 0.02, 0.15))) to V3.LEFT })
        thrust(b, m, t)
    }

    fun hipThrustHalter() = motion(View.LADO) {
        fun k(pitch: Float, neck: Float) = htPose(pitch, neck).both(leg = HT_FEET).handsOnHips(0.1f, up = 0.19f)
        prop(htBench())
        prop(Prop { s -> Gear.dumbbell(s.pelvis + s.pelvisRot.apply(v(0, 0.02, 0.19)), V3.LEFT, 1.5f) })
        thrust(k(-46f, 6f), k(-68f, 14f), k(-90f, 24f))
    }

    fun hipThrustUnilateral() = motion(View.DESTAQUE) {
        // Pé direito apoiado; perna esquerda flexionada no ar; mãos apoiadas no banco.
        val feet = Ik(v(-0.1, Body.ANKLE_Y, 0.46), Frame.WORLD, pole = v(-0.1, 1, 0.3), end = V3.FWD)
        fun k(pitch: Float, neck: Float): Pose {
            val p = htPose(pitch, neck).copy(legR = feet, legL = fk(D.dir(125, 0), 100f, bendTo = V3.DOWN))
            return p.both(arm = ik(0.42, HT_EDGE_Y + 0.03f, HT_EDGE_Z - 0.12f, pole = v(1, 0.3, 0.6), end = v(0.3, 0, -1).norm()))
        }
        prop(htBench())
        thrust(k(-46f, 6f), k(-68f, 14f), k(-90f, 24f))
    }

    fun hipThrustMaquina() = motion(View.LADO) {
        val plat = 0.06f
        val feet = Ik(v(0.13, Body.ANKLE_Y + plat, 0.46), Frame.WORLD, pole = v(0.15, 1, 0.3), end = V3.FWD)
        fun k(pitch: Float, neck: Float) = htPose(pitch, neck).both(leg = feet).handsOnHips(0.25f, up = 0.17f)
        val bottom = k(-46f, 6f)
        prop(static(
            tiltedBox(v(0, HT_EDGE_Y - 0.03f, HT_EDGE_Z - 0.17f), v(0.24, 0.04, 0.2), -12f, Palette.PAD),
            box(v(-0.06, 0, HT_EDGE_Z - 0.3f), v(0.06, HT_EDGE_Y - 0.08f, HT_EDGE_Z - 0.1f), Palette.FRAME),
            box(v(-0.3, 0, 0.3), v(0.3, plat, 0.65), Palette.DARK_METAL),
            box(v(-0.34, 0, HT_EDGE_Z - 0.4f), v(0.34, 0.03, 0.7), Palette.FRAME),
        ))
        // Alavanca com rolo sobre o quadril, girando num eixo à frente, perto dos pés.
        prop(Prop { s ->
            val c = s.pelvis + s.pelvisRot.apply(v(0, 0.02, 0.17))
            val out = mutableListOf<Shape>(capsule(c + v(-0.2, 0, 0), c + v(0.2, 0, 0), 0.055f, Palette.PAD, extra = 0f))
            for (sg in listOf(-1f, 1f)) {
                val piv = v(sg * 0.3f, 0.22f, 0.62f)
                out += sphere(piv, 0.05f, Palette.DARK_METAL)
                out += Rod(piv, v(sg * 0.3f, c.y, c.z), 0.026f, Palette.FRAME)
                out += Rod(v(sg * 0.3f, c.y, c.z), c + v(sg * 0.2f, 0, 0), 0.02f, Palette.METAL)
            }
            out += Rod(v(0.3, 0.22, 0.62), v(0.3, 0.0, 0.62), 0.03f, Palette.FRAME)
            out += Rod(v(-0.3, 0.22, 0.62), v(-0.3, 0.0, 0.62), 0.03f, Palette.FRAME)
            out
        })
        thrust(bottom, k(-68f, 14f), k(-90f, 24f))
    }

    fun ponteGluteoBarra() = motion(View.LADO) {
        val neckY = 0.13f; val neckZ = -0.55f
        val feet = Ik(v(0.14, Body.ANKLE_Y, 0.36), Frame.WORLD, pole = v(0.15, 1, 0.2), end = V3.FWD)
        fun pose(hipY: Float, neck: Float): Pose {
            val b = kotlin.math.asin(((hipY - neckY) / Body.TORSO).coerceIn(-1f, 1f))
            val p = Pose(root = v(0, hipY, neckZ + Body.TORSO * cos(b)), pitch = -90f - Math.toDegrees(b.toDouble()).toFloat(), neckFlex = neck)
                .both(leg = feet)
            return p.handsOnHips(0.3f)
        }
        prop(Gear.mat(v(0, 0, -0.2), length = 1.5f))
        hipBar().forEach { prop(it) }
        rep(pose(0.135f, 10f), pose(0.42f, 22f), toEnd = 1.0f, back = 1.5f, holdStart = 0.3f, holdEnd = 1.0f)
    }

    // ================================================================== Coices

    fun coiceMaquina() = motion(View.LADO) {
        val base = Pose(root = v(0, 0.9, -0.08), pitch = 50f, neckFlex = -20f).copy(legL = planted(0.11, 0.02, toeOut = 5f))
        val sk0 = Rig.solve(base)
        val sh = sk0.arm(Side.L).root
        val padTop = sh.y - Body.UPPER_ARM - 0.05f
        val arms = ik(0.16, padTop + 0.05, sh.z + 0.3, pole = v(0.3, -1, -0.3))
        val start = base.both(arm = arms).side(Side.R, leg = fk(D.dir(118, 0), 105f))
        val end = base.both(arm = arms).side(Side.R, leg = fk(D.dir(12, 180), 35f))
        val chestUp = sk0.chestRot.apply(V3.UP); val chestF = sk0.chestRot.apply(V3.FWD)
        val chestC = sk0.neck - chestUp * 0.2f + chestF * 0.16f
        val hipR = sk0.leg(Side.R).root
        prop(static(
            listOf(
                tiltedBox(chestC, v(0.17, 0.2, 0.04), 50f, Palette.PAD),
                box(v(-0.24, padTop - 0.07, sh.z + 0.02), v(0.24, padTop, sh.z + 0.42), Palette.PAD),
                box(v(-0.06, 0, sh.z + 0.42), v(0.06, padTop - 0.07, sh.z + 0.55), Palette.FRAME),
                Rod(chestC - chestF * 0.05f, v(0, padTop - 0.1f, sh.z + 0.45), 0.03f, Palette.FRAME),
                box(v(-0.32, 0, -0.5), v(0.32, 0.03, sh.z + 0.6), Palette.FRAME),
                Rod(v(-0.32, 0.03, hipR.z), v(-0.32, hipR.y, hipR.z), 0.03f, Palette.FRAME),
            ) + stack(0.55f, sh.z + 0.2f, 1.2f),
        ))
        // Plataforma sob a sola do pé, presa a uma alavanca que gira no eixo do quadril.
        prop(Prop { s ->
            val l = s.leg(Side.R)
            val sole = l.end + (l.tip - l.end) * 0.45f - l.front * 0.0f
            val up = (l.mid - l.end).norm()
            val c = sole - up * 0.07f
            val piv = v(-0.32f, hipR.y, hipR.z)
            listOf(
                Box(c, Rot.fromUpFwd(up, l.endDir), v(0.09f, 0.015f, 0.14f), Palette.DARK_METAL),
                sphere(piv, 0.045f, Palette.DARK_METAL),
                Rod(piv, v(-0.32f, c.y, c.z), 0.024f, Palette.FRAME),
                Rod(v(-0.32f, c.y, c.z), c, 0.02f, Palette.METAL),
            )
        })
        rep(start, end, toEnd = 1.0f, back = 1.5f, holdEnd = 0.5f)
    }

    fun coicePolia() = motion(View.LADO) {
        val anchor = v(-0.09, 0.08, 0.62)
        val base = Pose(root = v(0, 0.945, -0.02), pitch = 18f, neckFlex = -8f)
            .copy(legL = planted(0.1, 0.0))
            .both(arm = ik(0.14, 1.12, 0.6, pole = v(0.5, -0.4, -1)))
        val start = base.side(Side.R, leg = fk(D.dir(26, 0), 10f))
        val end = base.side(Side.R, leg = fk(D.dir(18, 180), 8f))
        prop(pulleyColumn(anchor), ankleCable(anchor, Side.R))
        rep(start, end, toEnd = 1.0f, back = 1.5f, holdEnd = 0.5f)
    }

    fun coiceQuatroApoios() = motion(View.LADO) {
        val anchor = v(-0.09, 0.08, 1.2)
        val base = Pose(root = v(0, 0.505, 0), pitch = 78f, neckFlex = -6f)
            .both(
                arm = ik(0.19, 0.06, 0.5, pole = v(0.2, 0, -1), end = V3.FWD),
                leg = Ik(v(0.1, 0.075, -0.4), Frame.WORLD, pole = v(0, -0.2, 1), end = v(0, -0.15, -1).norm()),
            )
        val start = base.side(Side.R, leg = fk(D.dir(96, 0), 112f, bendTo = V3.DOWN, end = V3.DOWN))
        val end = base.side(Side.R, leg = fk(D.dir(2, 0), 90f, bendTo = V3.BACK, end = V3.DOWN))
        prop(
            Gear.mat(v(0, 0, 0.2), length = 1.4f),
            static(
                box(v(anchor.x - 0.08, 0, anchor.z + 0.06), v(anchor.x + 0.08, 0.4, anchor.z + 0.2), Palette.FRAME),
                box(v(anchor.x - 0.2, 0, anchor.z - 0.05), v(anchor.x + 0.2, 0.03, anchor.z + 0.3), Palette.FRAME),
                Rod(anchor, v(anchor.x, anchor.y, anchor.z + 0.1), 0.02f, Palette.DARK_METAL),
                sphere(anchor, 0.045f, Palette.DARK_METAL),
            ),
            ankleCable(anchor, Side.R),
        )
        rep(start, end, toEnd = 1.0f, back = 1.5f, holdEnd = 0.5f)
    }

    // ================================================================== Abdutores

    /** Cadeira abdutora: assento, encosto, apoios na parte de fora dos joelhos e apoio dos pés. */
    private fun abdutoraProps(back: Boolean): List<Prop> {
        val h = SEAT_H
        val frame = static(
            listOfNotNull(
                box(v(-0.21, h - 0.08, -0.25), v(0.21, h, 0.28), Palette.PAD),
                if (back) tiltedBox(v(0, 0.95, -0.24), v(0.19, 0.32, 0.04), -6f, Palette.PAD) else tiltedBox(v(0, 0.95, -0.3), v(0.19, 0.32, 0.04), -6f, Palette.PAD),
                box(v(-0.06, 0, -0.05), v(0.06, h - 0.08, 0.1), Palette.FRAME),
                box(v(-0.34, 0, -0.4), v(0.34, 0.03, 0.62), Palette.FRAME),
                Rod(v(0.27, h - 0.04, -0.05), v(0.27, h + 0.08, 0.05), 0.02f, Palette.METAL),
                Rod(v(-0.27, h - 0.04, -0.05), v(-0.27, h + 0.08, 0.05), 0.02f, Palette.METAL),
                Rod(v(0.2, h - 0.04, -0.05), v(0.27, h - 0.04, -0.05), 0.02f, Palette.FRAME),
                Rod(v(-0.2, h - 0.04, -0.05), v(-0.27, h - 0.04, -0.05), 0.02f, Palette.FRAME),
            ) + stack(0.62f, -0.15f, 1.3f),
        )
        val pads = Prop { s ->
            val out = mutableListOf<Shape>()
            for (sd in Side.entries) {
                val l = s.leg(sd)
                val o = v(sd.sign, 0, 0)
                val c = lerp3(l.root, l.mid, 0.86f) + o * 0.1f
                out += capsule(c + v(0, 0.08, 0), c - v(0, 0.12, 0), 0.05f, Palette.PAD, extra = 0f)
                val piv = v(sd.sign * 0.1f, h - 0.1f, 0.12f)
                out += sphere(piv, 0.04f, Palette.DARK_METAL)
                out += Rod(piv, c - v(0, 0.1, 0) + o * 0.03f, 0.022f, Palette.FRAME)
                // apoio do pé acompanha o pé
                val f = (l.end + l.tip) * 0.5f
                out += Box(f - v(0, 0.065, 0), Rot.I, v(0.07f, 0.012f, 0.12f), Palette.DARK_METAL)
                out += Rod(f - v(0, 0.07, 0), piv, 0.018f, Palette.FRAME)
            }
            out
        }
        return listOf(frame, pads)
    }

    private fun lerp3(a: V3, b: V3, t: Float) = a + (b - a) * t

    fun cadeiraAbdutora() = motion(View.FRENTE) {
        val base = Pose(root = v(0, SEAT_H + 0.09, 0), pitch = -6f).both(arm = ik(0.27, SEAT_H + 0.1, 0.06, pole = v(1, 0, -0.6)))
        val closed = base.both(leg = fk(D.dir(84, 6), 92f, bendTo = V3.DOWN))
        val open = base.both(leg = fk(D.dir(84, 44), 92f, bendTo = V3.DOWN))
        abdutoraProps(true).forEach { prop(it) }
        rep(closed, open, toEnd = 1.0f, back = 1.6f, holdEnd = 0.8f)
    }

    fun cadeiraAbdutoraInclinada() = motion(View.DESTAQUE) {
        val pitch = 35f
        val bend = v(0, -0.82, 0.57).norm()
        val base = Pose(root = v(0, SEAT_H + 0.09, 0), pitch = pitch, neckFlex = -18f)
            .both(arm = ik(0.2, 0.95, 0.5, pole = v(0.6, -1, -0.2)))
        val closed = base.both(leg = fk(D.dir(90 + pitch - 6, 6), 92f, bendTo = bend))
        val open = base.both(leg = fk(D.dir(90 + pitch - 6, 44), 92f, bendTo = bend))
        abdutoraProps(true).forEach { prop(it) }
        prop(static(
            Rod(v(-0.3, 0.95, 0.52), v(0.3, 0.95, 0.52), 0.02f, Palette.METAL),
            Rod(v(0.3, 0.95, 0.52), v(0.34, 0.03, 0.55), 0.024f, Palette.FRAME),
            Rod(v(-0.3, 0.95, 0.52), v(-0.34, 0.03, 0.55), 0.024f, Palette.FRAME),
        ))
        rep(closed, open, toEnd = 1.0f, back = 1.6f, holdEnd = 0.7f)
    }

    fun abducaoPolia() = motion(View.FRENTE) {
        // Coluna à esquerda do atleta; tornozeleira no tornozelo direito (o mais distante), que abre para a direita.
        val anchor = v(0.62, 0.08, -0.25)
        val base = Pose(root = v(0.03, 0.945, 0))
            .copy(legL = planted(0.1, 0.0, toeOut = 4f))
            .copy(armL = ik(0.5, 1.12, -0.12, pole = v(0, -1, -0.5)), armR = fk(D.dir(14, 30), 70f, bendTo = v(0.6, 0, 1)))
        val start = base.side(Side.R, leg = fk(D.dir(5, 90), 4f))
        val end = base.side(Side.R, leg = fk(D.dir(34, 90), 4f)).copy(root = v(0.05, 0.94, 0), roll = -3f)
        prop(static(
            box(v(anchor.x + 0.06, 0, anchor.z - 0.09), v(anchor.x + 0.24, 1.9, anchor.z + 0.09), Palette.FRAME),
            box(v(anchor.x + 0.08, 0.06, anchor.z - 0.07), v(anchor.x + 0.22, 0.5, anchor.z + 0.07), Palette.PLATE),
            box(v(anchor.x - 0.05, 0, anchor.z - 0.25), v(anchor.x + 0.35, 0.03, anchor.z + 0.25), Palette.FRAME),
            Rod(v(anchor.x + 0.06, 1.12, -0.12), v(0.5, 1.12, -0.12), 0.02f, Palette.METAL),
            sphere(anchor, 0.04f, Palette.DARK_METAL),
        ), ankleCable(anchor, Side.R))
        rep(start, end, toEnd = 0.9f, back = 1.4f, holdEnd = 0.5f)
        hidden += View.CIMA
    }

    fun abducaoMiniBandSentado() = motion(View.FRENTE) {
        val feet = { pole: V3 -> Ik(v(0.2, Body.ANKLE_Y, 0.46), Frame.WORLD, pole = pole, end = toe(8f)) }
        val base = Pose(root = v(0, 0.53, 0.02), pitch = 8f).both(arm = ik(0.25, 0.47, -0.05, pole = v(1, 0, -0.4)))
        val closed = base.both(leg = feet(v(-0.15, 0.4, 1)))
        val open = base.both(leg = feet(v(1.0, 0.4, 1)))
        prop(Gear.flatBench(v(0, 0, -0.5), length = 1.2f), Gear.miniBand())
        rep(closed, open, toEnd = 0.8f, back = 1.2f, holdEnd = 0.4f)
    }

    // ================================================================== Panturrilha e tibial

    /**
     * Pé com a ponta apoiada em [ball] (y = topo do apoio) e inclinado [deg] graus (+ = calcanhar sobe).
     * Devolve o alvo do tornozelo e a direção do pé.
     */
    private fun onToes(ball: V3, deg: Float): Pair<V3, V3> {
        val a = rad(deg)
        val dir = v(0, -sin(a), cos(a))
        val n = v(0, cos(a), sin(a))
        return (ball - dir * 0.17f + n * 0.075f) to dir
    }

    private fun toesLeg(x: Float, ball: V3, deg: Float, pole: V3 = v(0.1, 0.1, 1)): Ik {
        val (a, d) = onToes(v(x, ball.y, ball.z), deg)
        return Ik(a, Frame.WORLD, pole = pole, end = d)
    }

    fun panturrilhaEmPeMaquina() = motion(View.LADO) {
        val platY = 0.1f
        val ball = v(0, platY, 0.14)
        fun pose(deg: Float): Pose {
            val ank = onToes(v(0.12, platY, 0.14), deg).first
            return Pose(root = v(0, ank.y + 0.862f, -0.01), neckFlex = -4f)
                .both(arm = ik(0.25, -0.03, 0.16, frame = Frame.CHEST, pole = v(0.5, -1, 0)), leg = toesLeg(0.12f, ball, deg))
        }
        val down = pose(-22f)
        val up = pose(32f)
        prop(static(listOf(
            box(v(-0.3, 0, 0.12), v(0.3, platY, 0.4), Palette.DARK_METAL),
            box(v(-0.35, 0, -0.55), v(0.35, 0.03, 0.4), Palette.FRAME),
            Rod(v(-0.3, 0, -0.42), v(-0.3, 2.0, -0.42), 0.035f, Palette.FRAME),
            Rod(v(0.3, 0, -0.42), v(0.3, 2.0, -0.42), 0.035f, Palette.FRAME),
            Rod(v(-0.3, 2.0, -0.42), v(0.3, 2.0, -0.42), 0.035f, Palette.FRAME),
        ) + stack(0.55f, -0.43f, 1.5f)))
        prop(Prop { s ->
            val out = mutableListOf<Shape>()
            val ys = mutableListOf<Float>()
            for (sd in Side.entries) {
                val sh = s.arm(sd).root
                val c = sh + v(0, 0.075, -0.0)
                ys += c.y
                out += capsule(c + v(0, 0, -0.1), c + v(0, 0, 0.1), 0.05f, Palette.PAD, extra = 0f)
                out += Rod(c + v(0, 0, -0.1), v(c.x, c.y, -0.36), 0.022f, Palette.FRAME)
            }
            val y = ys.average().toFloat()
            out += Rod(v(-0.3, y, -0.36), v(0.3, y, -0.36), 0.03f, Palette.DARK_METAL)
            out += box(v(-0.34, y - 0.08, -0.46), v(-0.26, y + 0.08, -0.38), Palette.DARK_METAL)
            out += box(v(0.26, y - 0.08, -0.46), v(0.34, y + 0.08, -0.38), Palette.DARK_METAL)
            out
        })
        repDown(up, down, down = 1.4f, up = 0.9f, holdTop = 0.8f, holdBottom = 1.0f)
    }

    fun panturrilhaSentadoMaquina() = motion(View.LADO) {
        val platY = 0.12f
        val ball = v(0, platY, 0.56)
        val seat = 0.46f
        fun pose(deg: Float) = Pose(root = v(0, seat + 0.09, 0), neckFlex = 0f)
            .both(arm = ik(0.27, seat + 0.1, 0.1, pole = v(1, 0, -0.5)), leg = toesLeg(0.12f, ball, deg, pole = v(0.1, 1, 0.6)))
        val down = pose(-18f)
        val up = pose(26f)
        prop(static(
            box(v(-0.2, seat - 0.08, -0.25), v(0.2, seat, 0.22), Palette.PAD),
            box(v(-0.06, 0, -0.1), v(0.06, seat - 0.08, 0.05), Palette.FRAME),
            box(v(-0.28, 0, 0.5), v(0.28, platY, 0.74), Palette.DARK_METAL),
            box(v(-0.34, 0, -0.4), v(0.34, 0.03, 0.8), Palette.FRAME),
            Rod(v(0.27, seat - 0.05, 0.02), v(0.27, seat + 0.08, 0.1), 0.02f, Palette.METAL),
            Rod(v(-0.27, seat - 0.05, 0.02), v(-0.27, seat + 0.08, 0.1), 0.02f, Palette.METAL),
            Rod(v(0.2, seat - 0.05, 0.02), v(0.27, seat - 0.05, 0.02), 0.02f, Palette.FRAME),
            Rod(v(-0.2, seat - 0.05, 0.02), v(-0.27, seat - 0.05, 0.02), 0.02f, Palette.FRAME),
        ))
        // Almofadas sobre a parte baixa das coxas, presas a uma alavanca que gira à frente dos pés.
        prop(Prop { s ->
            var c = V3.ZERO
            for (sd in Side.entries) { val l = s.leg(sd); c = c + lerp3(l.root, l.mid, 0.86f) }
            c = c * 0.5f + v(0, 0.12, 0)
            val piv = v(0, 0.3, 0.86)
            listOf(
                capsule(v(-0.24, c.y, c.z), v(0.24, c.y, c.z), 0.055f, Palette.PAD, extra = 0f),
                Rod(v(0.27, c.y, c.z), v(0.27, piv.y, piv.z), 0.024f, Palette.FRAME),
                Rod(v(-0.27, c.y, c.z), v(-0.27, piv.y, piv.z), 0.024f, Palette.FRAME),
                Rod(v(-0.27, piv.y, piv.z), v(0.27, piv.y, piv.z), 0.03f, Palette.FRAME),
                Rod(v(0, piv.y, piv.z), v(0, 0.03, piv.z), 0.03f, Palette.FRAME),
                disc(v(0.36, piv.y + 0.05f, piv.z - 0.05f), V3.LEFT, 0.16f, 0.04f, Palette.PLATE_RIM),
            )
        })
        repDown(up, down, down = 1.4f, up = 0.9f, holdTop = 0.8f, holdBottom = 1.0f)
    }

    fun panturrilhaUnilateral() = motion(View.LADO) {
        val stepH = 0.2f
        val ball = v(0, stepH, 0.14)
        fun pose(deg: Float): Pose {
            val ank = onToes(v(-0.1, stepH, 0.14), deg).first
            return Pose(root = v(-0.04, ank.y + 0.858f, -0.01), roll = 2f)
                .copy(legR = mirror(toesLeg(0.1f, ball, deg)), legL = fk(D.dir(12, 180), 75f))
                .copy(armL = ik(0.42, 1.2, 0.18, pole = v(0.5, -1, -0.5)), armR = fk(D.dir(6, 12), 6f, grip = V3.FWD))
        }
        prop(
            Gear.step(v(0, 0, 0.3), v(0.32, stepH / 2, 0.18)),
            static(Rod(v(0.48, 0, 0.2), v(0.48, 1.6, 0.2), 0.03f, Palette.FRAME), box(v(0.38, 0, 0.1), v(0.58, 0.03, 0.3), Palette.FRAME)),
            Gear.dumbbells(Side.R),
        )
        repDown(pose(32f), pose(-22f), down = 1.4f, up = 0.9f, holdTop = 0.8f, holdBottom = 0.9f)
    }

    fun panturrilhaSentadoHalter() = motion(View.LADO) {
        val plateTop = 0.045f
        val ball = v(0, plateTop, 0.54)
        val seat = 0.44f
        val handsUp = 0.02f
        fun pose(deg: Float) = Pose(root = v(0, seat + 0.09, 0), neckFlex = -10f, pitch = 10f)
            .both(leg = toesLeg(0.13f, ball, deg, pole = v(0.1, 1, 0.6)))
        val down = pose(-20f)
        val up = pose(30f)
        // Mãos seguram os halteres em pé sobre as coxas, perto dos joelhos (altura média do movimento).
        val mid = Rig.solve(lerpPoseMid(down, up))
        val kL = lerp3(mid.leg(Side.L).root, mid.leg(Side.L).mid, 0.8f)
        val hands = ik(kL.x, kL.y + 0.085f + handsUp, kL.z, pole = v(1, 0.2, -0.6), end = v(0, -0.6, 1).norm())
        prop(
            Gear.flatBench(v(0, 0, -0.45), length = 1.2f, h = seat),
            static(disc(v(0, plateTop / 2, 0.58), V3.UP, 0.22f, plateTop, Palette.PLATE_RIM, seeThrough = false)),
            Prop { s ->
                Side.entries.flatMap { sd ->
                    val l = s.leg(sd)
                    val c = lerp3(l.root, l.mid, 0.8f) + v(0, 0.085f + handsUp, 0)
                    Gear.dumbbell(c, V3.LEFT, 1.4f)
                }
            },
        )
        repDown(up.both(arm = hands), down.both(arm = hands), down = 1.4f, up = 0.9f, holdTop = 0.8f, holdBottom = 0.9f)
    }

    private fun lerpPoseMid(a: Pose, b: Pose) = br.com.rumoaos5km.motion.lerpPose(a, b, 0.5f)

    fun elevacaoTibial() = motion(View.LADO) {
        val h = 0.72f
        val base = Pose(root = v(0, h + 0.09, 0.02)).both(arm = ik(0.25, h + 0.02, -0.08, pole = v(1, 0, -0.4)))
        fun legs(end: V3) = fk(D.dir(90, 2), 88f, bendTo = V3.DOWN, end = end.norm())
        val down = base.both(leg = legs(v(0, -0.85, 0.5)))
        val up = base.both(leg = legs(v(0, 0.35, 1)))
        prop(Gear.flatBench(v(0, 0, -0.38), length = 1.0f, h = h))
        prop(Prop { s ->
            val l = s.leg(Side.L); val r = s.leg(Side.R)
            val tipMid = (l.tip + r.tip) * 0.5f
            val heelMid = (l.end + r.end) * 0.5f
            val fwd = (tipMid - heelMid).norm()
            val upv = ((l.mid - l.end) + (r.mid - r.end)).norm()
            val n = (upv - fwd * (upv dot fwd)).norm()
            Gear.dumbbell(heelMid + fwd * 0.12f + n * 0.09f, V3.LEFT, 1.0f)
        })
        rep(down, up, toEnd = 0.9f, back = 1.4f, holdEnd = 0.5f)
    }
}
