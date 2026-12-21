package br.com.rumoaos5km.motion.library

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
import br.com.rumoaos5km.motion.V3
import br.com.rumoaos5km.motion.View
import br.com.rumoaos5km.motion.box
import br.com.rumoaos5km.motion.static
import br.com.rumoaos5km.motion.rad
import br.com.rumoaos5km.motion.v
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.sin

/** Animações do grupo Peito. Lista de ids: android/tools/motion-preview/grupos/Peito.txt */
object Peito : MotionGroup {
    override val name = "Peito"
    override val motions: Map<String, () -> Motion> = mapOf(
        // Flexões
        "flexao-de-joelhos" to ::flexaoDeJoelhos,
        "flexao-inclinada" to ::flexaoInclinada,
        "flexao-declinada" to ::flexaoDeclinada,
        "flexao-diamante" to ::flexaoDiamante,
        "flexao-aberta" to ::flexaoAberta,
        "flexao-arqueiro" to ::flexaoArqueiro,
        "flexao-explosiva" to ::flexaoExplosiva,
        "flexao-uma-mao" to ::flexaoUmaMao,
        "flexao-nas-paralettes" to ::flexaoParalettes,
        "flexao-nas-argolas" to ::flexaoArgolas,
        "flexao-hindu" to ::flexaoHindu,
        "flexao-spiderman" to ::flexaoSpiderman,
        // Mergulhos / paralelas
        "paralelas-mergulho" to ::paralelasMergulho,
        "paralelas-negativa" to ::paralelasNegativa,
        "suporte-nas-paralelas" to ::suporteParalelas,
        "mergulho-no-banco" to ::mergulhoNoBanco,
        "mergulho-nas-argolas" to ::mergulhoArgolas,
        "paralelas-com-carga" to ::paralelasComCarga,
        "paralelas-assistidas-gravitron" to ::paralelasGravitron,
        // Supinos
        "supino-reto-halteres" to ::supinoRetoHalteres,
        "supino-reto-halteres-pegada-neutra" to ::supinoRetoHalteresNeutra,
        "supino-reto-smith" to ::supinoRetoSmith,
        "supino-reto-maquina" to ::supinoRetoMaquina,
        "supino-unilateral-halter" to ::supinoUnilateral,
        "squeeze-press-halteres" to ::squeezePress,
        "supino-inclinado-barra" to ::supinoInclinadoBarra,
        "supino-inclinado-halteres" to ::supinoInclinadoHalteres,
        "supino-inclinado-halteres-pegada-neutra" to ::supinoInclinadoNeutra,
        "supino-inclinado-smith" to ::supinoInclinadoSmith,
        "supino-inclinado-maquina" to ::supinoInclinadoMaquina,
        "supino-landmine" to ::supinoLandmine,
        "supino-declinado-barra" to ::supinoDeclinadoBarra,
        "supino-declinado-halteres" to ::supinoDeclinadoHalteres,
        "supino-declinado-smith" to ::supinoDeclinadoSmith,
        // Crucifixos, polias e outros
        "crucifixo-reto-halteres" to ::crucifixoRetoHalteres,
        "crucifixo-inclinado-halteres" to ::crucifixoInclinadoHalteres,
        "crucifixo-declinado-halteres" to ::crucifixoDeclinadoHalteres,
        "crucifixo-reto-polia" to ::crucifixoRetoPolia,
        "crucifixo-inclinado-polia" to ::crucifixoInclinadoPolia,
        "peck-deck" to ::peckDeck,
        "crossover-polia-alta" to ::crossoverAlta,
        "crossover-polia-media" to ::crossoverMedia,
        "crossover-polia-baixa" to ::crossoverBaixa,
        "crossover-unilateral" to ::crossoverUnilateral,
        "supino-polia-em-pe" to ::supinoPoliaEmPe,
        "svend-press-anilha" to ::svendPress,
        "pullover-halter" to ::pulloverHalter,
        "pullover-barra-w" to ::pulloverBarraW,
    )

    // =====================================================================================
    // Ajudantes gerais
    // =====================================================================================

    private fun f(x: Number) = x.toFloat()

    /** Ombro esquerdo (articulação) da pose, no mundo. */
    private fun shoulderL(p: Pose): V3 = Rig.solve(p).arm(Side.L).root

    /** Move a pose inteira para que o meio dos ombros fique em [target]. */
    private fun atShoulders(p: Pose, target: V3): Pose {
        val s = Rig.solve(p)
        val mid = (s.arm(Side.L).root + s.arm(Side.R).root) * 0.5f
        return p.copy(root = p.root + (target - mid))
    }

    /** Ponto no referencial do tórax (origem na base do pescoço) convertido para o mundo. */
    private fun chestToWorld(p: Pose, local: V3): V3 {
        val s = Rig.solve(p)
        return s.neck + s.chestRot.apply(local)
    }

    // =====================================================================================
    // Flexões: corpo em prancha girando em torno de um apoio (tornozelos ou joelhos)
    // =====================================================================================

    private const val HAND_Y = 0.03f
    /** Do quadril (articulação) até os ombros, ao longo do tronco. */
    private const val HIP_TO_SHOULDER = 0.5f

    /**
     * Corpo reto de bruços, cabeça para +z, apoiado em [pivot] (tornozelos ou joelhos) a [len] do quadril.
     * [angle] = quanto o corpo sobe a partir da horizontal; [yaw] gira o corpo em torno do apoio.
     */
    private fun prone(pivot: V3, len: Float, angle: Float, yaw: Float = 0f, neck: Float = -12f): Pose {
        val dir = Rot.y(yaw).apply(v(0, sin(rad(angle)), cos(rad(angle))))
        return Pose(root = pivot + dir * len, yaw = yaw, pitch = 90f - angle, neckFlex = neck)
    }

    /** Ângulo do corpo para que os ombros fiquem na altura [shY]. */
    private fun angleFor(pivot: V3, len: Float, shY: Float): Float =
        Math.toDegrees(asin(((shY - pivot.y) / (len + HIP_TO_SHOULDER)).coerceIn(-1f, 1f).toDouble())).toFloat()

    private val TOES = v(0, 0.2, -0.8)
    private val STRAIGHT_LEGS = fk(D.DOWN, 0f, bendTo = D.DOWN)

    private fun plank(shY: Float, pivot: V3 = TOES, len: Float = Body.THIGH + Body.SHIN, yaw: Float = 0f, neck: Float = -12f) =
        prone(pivot, len, angleFor(pivot, len, shY), yaw, neck)

    /** Mão espalmada no chão. */
    private fun palm(x: Number, y: Number, z: Number, pole: V3 = v(0.5, 0, -1), end: V3 = V3.FWD) =
        ik(x, y, z, pole = pole, end = end)

    /** Z das mãos: entre os ombros do topo e do fundo (o corpo gira em torno do apoio) + [ahead]. */
    private fun handZ(top: Pose, bottom: Pose, ahead: Float = 0.05f) = (shoulderL(top).z + shoulderL(bottom).z) / 2 + ahead

    fun flexaoDeJoelhos() = motion(View.LADO) {
        val knee = v(0, 0.06, -0.25)
        val len = Body.THIGH
        fun pose(shY: Float): Pose {
            val a = angleFor(knee, len, shY)
            // Coxa segue o corpo; canela apoiada no colchonete com os pés um pouco elevados.
            return prone(knee, len, a).both(leg = fk(D.DOWN, a + 18f, bendTo = D.BACK))
        }
        val topBody = pose(0.55f)
        val botBody = pose(0.25f)
        val hands = palm(0.27, HAND_Y, handZ(topBody, botBody), pole = v(0.6, 0, -1))
        prop(Gear.mat(v(0, 0, 0.1), length = 1.5f))
        repDown(topBody.both(arm = hands), botBody.both(arm = hands), down = 1.3f, up = 0.9f)
    }

    fun flexaoInclinada() = motion(View.LADO) {
        val benchTop = 0.44f
        val handY = benchTop + 0.03f
        val pivot = v(0, 0.2, -0.95)
        val topBody = plank(handY + 0.53f, pivot = pivot).both(leg = STRAIGHT_LEGS)
        val botBody = plank(handY + 0.17f, pivot = pivot).both(leg = STRAIGHT_LEGS)
        val hz = handZ(topBody, botBody, 0.07f)
        val hands = palm(0.24, handY, hz, pole = v(0.5, 0, -1))
        prop(Gear.flatBench(v(0, 0, hz + 0.1f), length = 1.2f, h = benchTop, yaw = 90f))
        repDown(topBody.both(arm = hands), botBody.both(arm = hands), down = 1.3f, up = 0.9f)
    }

    fun flexaoDeclinada() = motion(View.LADO) {
        val benchTop = 0.44f
        val feet = v(0, benchTop + 0.12, -0.8)
        val topBody = plank(0.55f, pivot = feet, neck = -18f).both(leg = STRAIGHT_LEGS)
        val botBody = plank(0.27f, pivot = feet, neck = -18f).both(leg = STRAIGHT_LEGS)
        val hands = palm(0.29, HAND_Y, handZ(topBody, botBody), pole = v(0.6, 0, -1))
        prop(Gear.flatBench(v(0, 0, feet.z - 0.05f), length = 1.2f, h = benchTop, yaw = 90f))
        repDown(topBody.both(arm = hands), botBody.both(arm = hands), down = 1.4f, up = 0.9f)
    }

    fun flexaoDiamante() = motion(View.DESTAQUE) {
        val topBody = plank(0.54f).both(leg = STRAIGHT_LEGS)
        val botBody = plank(0.3f).both(leg = STRAIGHT_LEGS)
        // Mãos juntas sob o peito, dedos apontando para dentro; cotovelos rentes ao corpo.
        val hands = palm(0.06, HAND_Y, handZ(topBody, botBody, -0.04f), pole = v(0.15, 0, -1), end = v(-0.6, 0, 1).norm())
        repDown(topBody.both(arm = hands), botBody.both(arm = hands), down = 1.3f, up = 0.9f)
    }

    fun flexaoAberta() = motion(View.FRENTE) {
        val topBody = plank(0.49f).both(leg = STRAIGHT_LEGS)
        val botBody = plank(0.25f).both(leg = STRAIGHT_LEGS)
        // Mãos bem abertas, dedos levemente para fora; cotovelos sobre os punhos (abrem para os lados).
        val hands = palm(0.46, HAND_Y, handZ(topBody, botBody, 0.03f), pole = v(1, 0.2, -0.25), end = v(0.35, 0, 1).norm())
        repDown(topBody.both(arm = hands), botBody.both(arm = hands), down = 1.3f, up = 0.9f)
    }

    fun flexaoArqueiro() = motion(View.FRENTE) {
        val topBody = plank(0.45f).both(leg = STRAIGHT_LEGS)
        // Desce em direção à mão direita: o corpo gira um pouco em torno dos pés e o cotovelo direito dobra;
        // o braço esquerdo fica quase estendido, só de apoio.
        val lowBody = plank(0.3f, yaw = -8f).copy(roll = 6f).both(leg = STRAIGHT_LEGS)
        val hz = handZ(topBody, lowBody, 0.03f)
        val handL = palm(0.52, HAND_Y, hz, pole = v(0.3, 1, -0.4), end = v(0.5, 0, 1).norm())
        val handR = palm(0.52, HAND_Y, hz, pole = v(0.6, 0, -1), end = v(0.5, 0, 1).norm())
        val top = topBody.side(Side.L, arm = handL).side(Side.R, arm = handR)
        val low = lowBody.side(Side.L, arm = handL).side(Side.R, arm = handR)
        repDown(top, low, down = 1.5f, up = 1.0f)
    }

    fun flexaoExplosiva() = motion(View.LADO) {
        val topBody = plank(0.55f).both(leg = STRAIGHT_LEGS)
        val botBody = plank(0.27f).both(leg = STRAIGHT_LEGS)
        val hz = handZ(topBody, botBody)
        val hands = palm(0.27, HAND_Y, hz)
        val top = topBody.both(arm = hands)
        val bottom = botBody.both(arm = hands)
        // No ar: corpo sobe e as mãos se encontram (palma) sob o peito.
        val air = plank(0.8f).both(arm = ik(0.03, 0.4, hz + 0.02f, pole = v(0.6, 0, -1), end = v(-1, -0.5, 0.2).norm()), leg = STRAIGHT_LEGS)
        val landing = plank(0.47f).both(arm = hands, leg = STRAIGHT_LEGS)
        key(top, hold = 0.25f, move = 1.0f, effort = 0.2f)
        key(bottom, hold = 0.05f, move = 0.22f, effort = 1f, ease = Ease.IN)
        key(air, hold = 0.08f, move = 0.22f, effort = 0.6f, ease = Ease.IN_OUT)
        key(landing, hold = 0.08f, move = 0.4f, effort = 0.8f)
    }

    fun flexaoUmaMao() = motion(View.DESTAQUE) {
        // Pés bem afastados; mão direita sob o peito; mão esquerda nas costas.
        val spread = 13f
        val len = (Body.THIGH + Body.SHIN) * cos(rad(spread))
        val legs = fk(D.dir(spread, 90), 0f)
        val pivot = v(0, 0.2, -0.8)
        fun body(shY: Float) = plank(shY, pivot = pivot, len = len).copy(roll = -7f, twist = 4f).both(leg = legs)
        val topBody = body(0.53f)
        val botBody = body(0.32f)
        val back = ik(0.03, -0.43, -0.2, frame = Frame.CHEST, pole = v(1, 0, -0.5), end = v(-0.2, -0.3, -1).norm())
        val handR = palm(0.06, HAND_Y, handZ(topBody, botBody, 0.04f), pole = v(0.3, 0, -1), end = v(0.3, 0, 1).norm())
        val top = topBody.side(Side.L, arm = back).side(Side.R, arm = handR)
        val bottom = botBody.side(Side.L, arm = back).side(Side.R, arm = handR)
        repDown(top, bottom, down = 1.6f, up = 1.2f)
    }

    /** Duas paralettes (barrinhas baixas ao longo de z) em x = ±[x]. */
    private fun paralettes(x: Float, z: Float, h: Float): Prop {
        val out = mutableListOf<Shape>()
        for (sx in listOf(-x, x)) {
            out += Rod(v(sx, h, z - 0.2f), v(sx, h, z + 0.2f), 0.016f, Palette.METAL)
            for (dz in listOf(-0.2f, 0.2f)) {
                out += Rod(v(sx, h, z + dz), v(sx, 0.02f, z + dz * 1.25f), 0.02f, Palette.FRAME)
                out += Rod(v(sx - 0.06f, 0.015f, z + dz * 1.25f), v(sx + 0.06f, 0.015f, z + dz * 1.25f), 0.018f, Palette.FRAME)
            }
        }
        return static(out)
    }

    fun flexaoParalettes() = motion(View.LADO) {
        val h = 0.2f
        val topBody = plank(h + 0.57f).both(leg = STRAIGHT_LEGS)
        // Desce o peito abaixo da linha das mãos.
        val botBody = plank(h + 0.04f).both(leg = STRAIGHT_LEGS)
        val hz = handZ(topBody, botBody, 0.0f)
        val hands = ik(0.25, h, hz, pole = v(0.35, 0.3, -1), grip = V3.FWD)
        val top = topBody.both(arm = hands)
        val bottom = botBody.both(arm = hands)
        prop(paralettes(0.25f, hz, h))
        repDown(top, bottom, down = 1.5f, up = 1.0f)
    }

    /** Argola: anel desenhado com segmentos, alça presa no alto. */
    private fun ringShapes(anchor: V3, hand: V3, axisAlong: V3): List<Shape> {
        val out = mutableListOf<Shape>()
        val up = (anchor - hand).norm()
        val c = hand + up * 0.06f
        val a = axisAlong.let { (it - up * (it dot up)).norm() }
        val r = 0.09f
        val n = 12
        for (i in 0 until n) {
            val t0 = 2 * Math.PI * i / n
            val t1 = 2 * Math.PI * (i + 1) / n
            val p0 = c + a * (r * cos(t0).toFloat()) + up * (r * sin(t0).toFloat())
            val p1 = c + a * (r * cos(t1).toFloat()) + up * (r * sin(t1).toFloat())
            out += Rod(p0, p1, 0.012f, Palette.WOOD)
        }
        out += br.com.rumoaos5km.motion.Cable(anchor, c + up * r, 3.2f, 0xFF2D3F52.toInt())
        return out
    }

    private fun rings(anchorL: V3, anchorR: V3) = Prop { s ->
        ringShapes(anchorL, s.hand(Side.L), s.arm(Side.L).grip) + ringShapes(anchorR, s.hand(Side.R), s.arm(Side.R).grip)
    }

    fun flexaoArgolas() = motion(View.LADO) {
        val h = 0.14f
        val topBody = plank(h + 0.57f)
        val shZ = handZ(topBody, plank(h + 0.1f), 0f)
        // No topo, palmas giram levemente para fora; embaixo, mãos ao lado do peito.
        val topHands = ik(0.22, h, shZ, pole = v(0.4, 0, -1), grip = v(0.45, 0, 1).norm())
        val lowHands = ik(0.27, h, shZ - 0.06, pole = v(0.35, 0.2, -1), grip = V3.FWD)
        val top = topBody.both(arm = topHands, leg = STRAIGHT_LEGS)
        val bottom = plank(h + 0.1f).both(arm = lowHands, leg = STRAIGHT_LEGS)
        prop(rings(v(0.26, 1.5, shZ), v(-0.26, 1.5, shZ)))
        repDown(top, bottom, down = 1.5f, up = 1.0f)
    }

    fun flexaoHindu() = motion(View.LADO) {
        val feet = ik(0.13, 0.17, -0.95, pole = v(0, -0.3, 1), end = v(0, -0.8, 0.6).norm())
        val hands = palm(0.28, HAND_Y, 0.4, pole = v(0.5, 0, -1))
        // V invertido: quadril alto, braços alinhados com o tronco.
        val vUp = Pose(root = v(0, 0.77, -0.42), pitch = 132f, neckFlex = 10f).both(arm = hands, leg = feet)
        // Peito rente ao chão, deslizando para a frente.
        val swoop = Pose(root = v(0, 0.42, -0.2), pitch = 105f, neckFlex = -15f).both(arm = hands, leg = feet)
        // Arco final: braços estendidos, quadril baixo, peito aberto.
        val upDog = Pose(root = v(0, 0.27, -0.1), pitch = 72f, flex = -20f, neckFlex = -18f).both(arm = hands, leg = feet)
        key(vUp, hold = 0.35f, move = 1.0f, effort = 0.3f)
        key(swoop, hold = 0f, move = 0.8f, effort = 0.9f, ease = Ease.LINEAR)
        key(upDog, hold = 0.35f, move = 1.3f, effort = 1f)
    }

    fun flexaoSpiderman() = motion(View.DESTAQUE) {
        val topBody = plank(0.55f).both(leg = STRAIGHT_LEGS)
        val botBody = plank(0.3f).both(leg = STRAIGHT_LEGS)
        val hands = palm(0.28, HAND_Y, handZ(topBody, botBody))
        val top = topBody.both(arm = hands)
        // Ao descer, o joelho esquerdo vai por fora até perto do cotovelo esquerdo.
        val bottom = botBody.both(arm = hands).side(Side.L, leg = fk(D.dir(100, 100), 105f, bendTo = D.DOWN))
        alternate(top, bottom, toA = 1.2f, back = 0.9f, holdA = 0.2f, holdNeutral = 0.25f)
    }

    // =====================================================================================
    // Mergulhos (paralelas, argolas, banco)
    // =====================================================================================

    private const val BAR_Y = 1.3f
    private const val BAR_X = 0.27f
    private val DIP_HANDS = ik(BAR_X, BAR_Y, 0.0, pole = v(0.25, 0, -1), grip = V3.FWD)

    /** Pernas dobradas para trás com os pés cruzados. */
    private fun Pose.crossedLegs(): Pose =
        side(Side.L, leg = fk(D.dir(22, -7), 78f)).side(Side.R, leg = fk(D.dir(20, -9), 66f))

    /** Topo: braços estendidos, ombros deprimidos, tronco levemente à frente. */
    private fun dipTop(lean: Float = 12f) =
        atShoulders(Pose(pitch = lean, shrugL = -0.4f, shrugR = -0.4f, neckFlex = 5f), v(0, BAR_Y + 0.57f, -0.02f))

    /** Fundo: ombros um pouco abaixo dos cotovelos, tronco mais inclinado. */
    private fun dipBottom(lean: Float = 26f) =
        atShoulders(Pose(pitch = lean, shrugL = 0.1f, shrugR = 0.1f, protractL = 0.3f, protractR = 0.3f, neckFlex = 8f), v(0, BAR_Y + 0.12f, 0.1f))

    fun paralelasMergulho() = motion(View.LADO) {
        val top = dipTop().both(arm = DIP_HANDS).crossedLegs()
        val bottom = dipBottom().both(arm = DIP_HANDS).crossedLegs()
        prop(Gear.parallels(y = BAR_Y, halfWidth = BAR_X))
        repDown(top, bottom, down = 1.5f, up = 1.0f)
    }

    fun paralelasNegativa() = motion(View.LADO) {
        val boxTop = 0.4f
        fun feet(x: Number, y: Number, z: Number) = ik(x, y, z, pole = v(0, 0, 1))
        val onBox = feet(0.1, boxTop + Body.ANKLE_Y, 0.02)
        // 1) em pé na caixa, braços estendidos; 2) tira os pés e cruza; 3) desce MUITO devagar;
        // 4) apoia os pés na caixa; 5) volta ao topo com ajuda das pernas.
        val topBox = dipTop(6f).both(arm = DIP_HANDS, leg = onBox)
        val topHang = dipTop(12f).both(arm = DIP_HANDS, leg = feet(0.05, 0.72, -0.32))
        val bottomHang = dipBottom().both(arm = DIP_HANDS, leg = feet(0.05, 0.42, -0.32))
        val bottomBox = dipBottom(20f).both(arm = DIP_HANDS, leg = onBox)
        prop(Gear.parallels(y = BAR_Y, halfWidth = BAR_X), Gear.step(v(0, 0, 0.02), v(0.18, boxTop / 2, 0.22)))
        key(topBox, hold = 0.4f, move = 0.6f, effort = 0.3f)
        key(topHang, hold = 0.3f, move = 4.0f, effort = 0.9f, ease = Ease.LINEAR)
        key(bottomHang, hold = 0.3f, move = 0.6f, effort = 1f)
        key(bottomBox, hold = 0.2f, move = 1.3f, effort = 0.2f)
    }

    fun suporteParalelas() = motion(View.LADO) {
        val legs = fk(D.dir(4, 0), 4f)
        // Entra com os ombros "afundados" (perto das orelhas) e empurra para baixo, braços travados.
        val loose = atShoulders(Pose(pitch = 3f, shrugL = 0.7f, shrugR = 0.7f), v(0, BAR_Y + 0.54f, 0f))
            .both(arm = DIP_HANDS, leg = legs)
        val firm = atShoulders(Pose(pitch = 2f, shrugL = -0.6f, shrugR = -0.6f), v(0, BAR_Y + 0.58f, 0f))
            .both(arm = DIP_HANDS, leg = legs)
        prop(Gear.parallels(y = BAR_Y, halfWidth = BAR_X))
        hold(loose, firm, seconds = 3f, enter = 1.0f)
    }

    fun mergulhoNoBanco() = motion(View.LADO) {
        val benchTop = 0.44f
        val handZ = -0.19f
        val hands = ik(0.2, benchTop + 0.02, handZ, pole = v(0.15, 0, -1), end = v(0, -0.45, 1).norm())
        val feet = foot(0.13, 0.64, pole = v(0.1, 1, 0.3))
        val top = atShoulders(Pose(pitch = -4f, shrugL = -0.3f, shrugR = -0.3f), v(0, benchTop + 0.57f, handZ + 0.12f))
            .both(arm = hands, leg = feet)
        val bottom = atShoulders(Pose(pitch = 4f, shrugL = 0.2f, shrugR = 0.2f, protractL = -0.2f, protractR = -0.2f), v(0, benchTop + 0.3f, handZ + 0.19f))
            .both(arm = hands, leg = feet)
        prop(Gear.flatBench(v(0, 0, handZ - 0.12f), length = 1.2f, h = benchTop, yaw = 90f))
        repDown(top, bottom, down = 1.4f, up = 1.0f)
    }

    fun mergulhoArgolas() = motion(View.FRENTE) {
        val ringY = 1.25f
        // No topo as argolas ficam junto ao corpo com as palmas giradas para fora.
        val topHands = ik(0.24, ringY, 0.0, pole = v(0.2, 0, -1), grip = v(0.5, 0, 1).norm())
        val lowHands = ik(0.26, ringY, 0.02, pole = v(0.25, 0, -1), grip = V3.FWD)
        val top = atShoulders(Pose(pitch = 6f, shrugL = -0.4f, shrugR = -0.4f), v(0, ringY + 0.58f, -0.02f))
            .both(arm = topHands).crossedLegs()
        val bottom = atShoulders(Pose(pitch = 24f, shrugL = 0.1f, shrugR = 0.1f, protractL = 0.3f, protractR = 0.3f, neckFlex = 8f), v(0, ringY + 0.1f, 0.1f))
            .both(arm = lowHands).crossedLegs()
        prop(rings(v(0.3, 2.35, 0f), v(-0.3, 2.35, 0f)))
        repDown(top, bottom, down = 1.6f, up = 1.0f)
    }

    /** Anilha pendurada no cinto de carga, na frente das coxas. */
    private fun beltPlate() = Prop { s ->
        val belt = s.pelvis + s.pelvisRot.apply(v(0, 0.02, 0.13))
        val c = v(belt.x, belt.y - 0.3f, belt.z + 0.08f)
        listOf(
            br.com.rumoaos5km.motion.Cable(s.pelvis + s.pelvisRot.apply(v(0.12, 0.04, 0.09)), c + v(0, 0.12, 0), 2.2f, Palette.DARK_METAL),
            br.com.rumoaos5km.motion.Cable(s.pelvis + s.pelvisRot.apply(v(-0.12, 0.04, 0.09)), c + v(0, 0.12, 0), 2.2f, Palette.DARK_METAL),
            br.com.rumoaos5km.motion.disc(c, V3.FWD, 0.15f, 0.035f, Palette.PLATE_RIM, seeThrough = false),
        )
    }

    fun paralelasComCarga() = motion(View.LADO) {
        // Joelhos dobrados com as coxas apontando um pouco para trás: a anilha pende à frente delas.
        fun Pose.legs(): Pose = both(leg = fk(D.dir(8, 0), 80f))
        val top = dipTop(10f).both(arm = DIP_HANDS).legs()
        val bottom = dipBottom(24f).copy(root = dipBottom(24f).root + v(0, 0.02, 0)).both(arm = DIP_HANDS).legs()
        prop(Gear.parallels(y = BAR_Y, halfWidth = BAR_X), beltPlate())
        repDown(top, bottom, down = 1.6f, up = 1.1f)
    }

    fun paralelasGravitron() = motion(View.DESTAQUE) {
        val y = 1.3f
        val hands = ik(BAR_X, y, 0.05, pole = v(0.25, 0, -1), grip = V3.FWD)
        // Ajoelhado na plataforma (canelas apoiadas), que sobe e desce junto com o corpo.
        val legs = fk(D.dir(8, 0), 95f)
        val top = dipTop(8f).let { atShoulders(it, v(0, y + 0.57f, 0.03f)) }.both(arm = hands, leg = legs)
        val bottom = atShoulders(Pose(pitch = 18f, protractL = 0.2f, protractR = 0.2f, neckFlex = 6f), v(0, y + 0.18f, 0.12f))
            .both(arm = hands, leg = legs)
        val frame = static(
            box(v(-0.45, 0, -0.75), v(0.45, 0.06, 0.45), Palette.FRAME),
            box(v(-0.45, 0, -0.75), v(-0.35, 2.3, -0.62), Palette.FRAME),
            box(v(0.35, 0, -0.75), v(0.45, 2.3, -0.62), Palette.FRAME),
            box(v(-0.45, 2.2, -0.75), v(0.45, 2.3, -0.62), Palette.FRAME),
            // braços das pegadas
            Rod(v(BAR_X, y, -0.68), v(BAR_X, y, 0.25), 0.022f, Palette.METAL),
            Rod(v(-BAR_X, y, -0.68), v(-BAR_X, y, 0.25), 0.022f, Palette.METAL),
            Rod(v(BAR_X + 0.05f, y - 0.05f, -0.68), v(BAR_X + 0.05f, y - 0.05f, -0.4f), 0.03f, Palette.FRAME),
            Rod(v(-BAR_X - 0.05f, y - 0.05f, -0.68), v(-BAR_X - 0.05f, y - 0.05f, -0.4f), 0.03f, Palette.FRAME),
            // pilha de pesos atrás
            box(v(-0.13, 0.08, -0.74), v(0.13, 0.7, -0.66), Palette.PLATE),
        )
        // Plataforma dos joelhos: acompanha as canelas e é presa por uma alavanca ao pivô atrás.
        val pad = Prop { s ->
            val kL = s.leg(Side.L).mid; val kR = s.leg(Side.R).mid
            val aL = s.leg(Side.L).end; val aR = s.leg(Side.R).end
            val yTop = minOf(kL.y, aL.y, kR.y, aR.y) - 0.06f
            val zMin = minOf(aL.z, aR.z) - 0.08f; val zMax = maxOf(kL.z, kR.z) + 0.1f
            listOf(
                box(v(-0.22, yTop - 0.06f, zMin), v(0.22, yTop, zMax), Palette.PAD),
                Rod(v(0, yTop - 0.06f, zMin), v(0, 0.35, -0.68), 0.03f, Palette.FRAME),
            )
        }
        prop(frame, pad)
        repDown(top, bottom, down = 1.5f, up = 1.0f)
    }

    // =====================================================================================
    // Bancos: reto, inclinado e declinado (corpo + alvos das mãos calculados a partir da pose)
    // =====================================================================================

    private const val BENCH_TOP = 0.44f
    private const val INCLINE = 35f
    private const val DECLINE = 20f
    private val SUPINE_POLE = v(0.7, -1, 0.15)

    /** Deitado no banco reto (cabeça para -z), escápulas retraídas, pés firmes no chão. */
    private fun lyingFlat(): Pose =
        Pose(root = v(0, BENCH_TOP + 0.12, 0.36), pitch = -90f, neckFlex = 8f, shrugL = -0.2f, shrugR = -0.2f, protractL = -0.3f, protractR = -0.3f)
            .both(leg = foot(0.3, 0.78, pole = v(0.3, 1, 0.4)))

    private fun flatBench() = Gear.flatBench(v(0, 0, -0.02), length = 1.25f, h = BENCH_TOP)

    /** Recostado no banco inclinado de [angle] graus (assento em [seat]). */
    private fun reclined(angle: Float = INCLINE, seat: V3 = v(0, 0.45, 0)): Pose {
        val a = rad(angle)
        val dir = v(0, sin(a), -cos(a))
        val n = v(0, cos(a), sin(a))
        val back0 = seat + v(0, -0.02, -0.06)
        val k = (seat.y + 0.11f - back0.y - n.y * 0.155f) / dir.y
        val root = back0 + dir * k + n * 0.155f
        return Pose(root = root, pitch = -(90f - angle), neckFlex = 6f, shrugL = -0.2f, shrugR = -0.2f, protractL = -0.3f, protractR = -0.3f)
            .both(leg = foot(0.26, root.z + 0.55f, pole = v(0.3, 1, 0.6)))
    }

    // Obs.: Gear.inclineBench desenha o encosto descendo quando o ângulo é positivo (sinal invertido no motor);
    // passamos o ângulo negativo para o encosto subir atrás do atleta.
    private fun inclineBench(angle: Float = INCLINE) = Gear.inclineBench(v(0, 0.45, 0), angle = -angle, backLen = 0.9f)

    private val DECLINE_ROOT = v(0, 0.75, 0.3)

    /** Deitado no banco declinado (cabeça mais baixa, para -z), pernas presas nos rolos. */
    private fun declined(): Pose =
        Pose(root = DECLINE_ROOT, pitch = -90f - DECLINE, neckFlex = 10f, shrugL = -0.2f, shrugR = -0.2f, protractL = -0.3f, protractR = -0.3f)
            .both(leg = ik(0.1, 0.52, DECLINE_ROOT.z + 0.46f, pole = v(0, 0.6, 1)))

    /** Banco declinado montado a partir da posição do quadril, com os rolos das pernas. */
    private fun declineBench(): Prop {
        val a = rad(DECLINE)
        val d = v(0, -sin(a), -cos(a)) // para a cabeça
        val n = v(0, cos(a), -sin(a))
        val line = DECLINE_ROOT - n * 0.155f
        val c = line + d * 0.3f
        val padEnd = line - d * 0.25f
        val headEnd = line + d * 0.85f
        val ankleRoll = v(0, 0.5, DECLINE_ROOT.z + 0.55f)
        val kneeRoll = v(0, 0.99, DECLINE_ROOT.z + 0.36f)
        return static(
            br.com.rumoaos5km.motion.tiltedBox(c, v(0.14, 0.04, 0.55), -DECLINE, Palette.PAD),
            Rod(v(0, 0.02, headEnd.z + 0.1f), v(0, headEnd.y - 0.05f, headEnd.z + 0.1f), 0.03f, Palette.FRAME),
            Rod(v(0, 0.02, padEnd.z), v(0, padEnd.y - 0.05f, padEnd.z), 0.03f, Palette.FRAME),
            Rod(v(0, padEnd.y - 0.05f, padEnd.z), v(0, kneeRoll.y, kneeRoll.z + 0.12f), 0.025f, Palette.FRAME),
            Rod(v(0, 0.02, ankleRoll.z + 0.05f), v(0, ankleRoll.y, ankleRoll.z + 0.05f), 0.025f, Palette.FRAME),
            Rod(v(0, padEnd.y - 0.1f, padEnd.z), v(0, ankleRoll.y, ankleRoll.z + 0.05f), 0.025f, Palette.FRAME),
            br.com.rumoaos5km.motion.capsule(ankleRoll + v(-0.2, 0, 0.05), ankleRoll + v(0.2, 0, 0.05), 0.06f, Palette.PAD, extra = 0f),
            br.com.rumoaos5km.motion.capsule(kneeRoll + v(-0.2, 0, 0.12), kneeRoll + v(0.2, 0, 0.12), 0.06f, Palette.PAD, extra = 0f),
            box(v(-0.24, 0, headEnd.z + 0.06f), v(0.24, 0.04, headEnd.z + 0.14f), Palette.FRAME),
            box(v(-0.24, 0, ankleRoll.z), v(0.24, 0.04, ankleRoll.z + 0.1f), Palette.FRAME),
        )
    }

    /** Ponto no peito: [down] metros abaixo da base do pescoço ao longo do tronco, [out] à frente do esterno. */
    private fun onChest(p: Pose, x: Float, down: Float, out: Float) = chestToWorld(p, v(x, -down, out))

    /** Acima do ombro na vertical do mundo (braço quase estendido). */
    private fun overShoulder(p: Pose, x: Float, up: Float = 0.58f, dz: Float = 0f): V3 =
        shoulderL(p).let { v(x, it.y + up, it.z + dz) }

    private fun ikAt(t: V3, pole: V3 = SUPINE_POLE, grip: V3? = null) = Ik(t, Frame.WORLD, pole, null, grip)

    // ------------------------------------------------------------------ Smith

    /** Estrutura do Smith (trilhos verticais em x = ±0,6) e a barra que desliza neles. */
    private fun smith(z: Float): List<Prop> {
        val frame = static(
            box(v(-0.66, 0, z - 0.04), v(-0.58, 2.15, z + 0.04), Palette.FRAME),
            box(v(0.58, 0, z - 0.04), v(0.66, 2.15, z + 0.04), Palette.FRAME),
            box(v(-0.66, 2.1, z - 0.05), v(0.66, 2.2, z + 0.05), Palette.FRAME),
            box(v(-0.7, 0, z - 0.4), v(-0.54, 0.05, z + 0.4), Palette.FRAME),
            box(v(0.54, 0, z - 0.4), v(0.7, 0.05, z + 0.4), Palette.FRAME),
        )
        val carriage = Prop { s ->
            val y = (s.hand(Side.L).y + s.hand(Side.R).y) / 2
            listOf(
                box(v(-0.67, y - 0.06f, z - 0.05f), v(-0.57, y + 0.06f, z + 0.05f), Palette.DARK_METAL),
                box(v(0.57, y - 0.06f, z - 0.05f), v(0.67, y + 0.06f, z + 0.05f), Palette.DARK_METAL),
            )
        }
        return listOf(frame, Gear.barbell(), carriage)
    }

    // ------------------------------------------------------------------ Banco reto

    fun supinoRetoHalteres() = motion(View.DESTAQUE) {
        val base = lyingFlat()
        // Embaixo: halteres na linha do peito, cotovelos a ~45°. Em cima: aproximam sem bater.
        val bottom = base.both(arm = ikAt(onChest(base, 0.31f, 0.17f, 0.07f), pole = v(0.7, -1, 0.3)))
        val top = base.both(arm = ikAt(overShoulder(base, 0.11f, dz = 0.03f), pole = v(0.7, -1, 0.3)))
        prop(flatBench(), Gear.dumbbells())
        repDown(top, bottom, down = 1.6f, up = 1.0f)
    }

    fun supinoRetoHalteresNeutra() = motion(View.DESTAQUE) {
        val base = lyingFlat()
        // Palmas uma para a outra (halteres paralelos ao corpo), cotovelos rentes ao tronco.
        val g = V3.FWD
        val bottom = base.both(arm = ikAt(onChest(base, 0.26f, 0.2f, 0.07f), pole = v(0.35, -1, 0.6), grip = g))
        val top = base.both(arm = ikAt(overShoulder(base, 0.16f, dz = 0.03f), pole = v(0.35, -1, 0.6), grip = g))
        prop(flatBench(), Gear.dumbbells())
        repDown(top, bottom, down = 1.6f, up = 1.0f)
    }

    fun supinoRetoSmith() = motion(View.DESTAQUE) {
        val base = lyingFlat()
        val low = onChest(base, 0.3f, 0.19f, 0.15f)
        // Trilho vertical: a barra sobe e desce na mesma linha (meio do peito).
        val bottom = base.both(arm = ikAt(low))
        val top = base.both(arm = ikAt(v(0.3, shoulderL(base).y + 0.57f, low.z)))
        smith(low.z).forEach { prop(it) }
        prop(flatBench())
        repDown(top, bottom, down = 1.6f, up = 1.0f)
    }

    /** Máquina de supino sentado: assento, encosto, alavancas até as pegadas e pilha de pesos. */
    private fun pressMachine(base: Pose, seatY: Float, backPitch: Float, pivotY: Float): List<Prop> {
        val sk = Rig.solve(base)
        val up = sk.chestRot.apply(V3.UP)
        val back = sk.chestRot.apply(V3.BACK)
        val padC = sk.chestBase + back * 0.165f + up * 0.05f
        val seat = static(
            box(v(-0.2, seatY - 0.07f, base.root.z - 0.14f), v(0.2, seatY, base.root.z + 0.26f), Palette.PAD),
            br.com.rumoaos5km.motion.tiltedBox(padC, v(0.19, 0.34, 0.04), backPitch, Palette.PAD),
            box(v(-0.05, 0, base.root.z - 0.05f), v(0.05, seatY - 0.07f, base.root.z + 0.05f), Palette.FRAME),
            box(v(-0.3, 0, base.root.z - 0.6f), v(0.3, 0.05, base.root.z + 0.3f), Palette.FRAME),
            box(v(-0.06, 0, padC.z - 0.2f), v(0.06, pivotY + 0.15f, padC.z - 0.08f), Palette.FRAME),
            box(v(-0.5, pivotY + 0.08f, padC.z - 0.2f), v(0.5, pivotY + 0.15f, padC.z - 0.08f), Palette.FRAME),
            box(v(-0.14, 0.05, padC.z - 0.5f), v(0.14, 0.7, padC.z - 0.3f), Palette.PLATE),
            box(v(-0.17, 0, padC.z - 0.53f), v(0.17, 1.9, padC.z - 0.48f), Palette.FRAME),
        )
        val pivots = listOf(v(0.45, pivotY, padC.z - 0.14f), v(-0.45, pivotY, padC.z - 0.14f))
        val levers = Prop { s ->
            listOf(Side.L, Side.R).flatMapIndexed { i, side ->
                val h = s.hand(side)
                val g = s.arm(side).grip
                listOf(
                    br.com.rumoaos5km.motion.sphere(pivots[i], 0.05f, Palette.DARK_METAL),
                    Rod(pivots[i], h + v(0.07f * side.sign, 0, 0), 0.025f, Palette.FRAME),
                    Rod(h - g * 0.07f, h + g * 0.07f, 0.018f, Palette.DARK_METAL),
                )
            }
        }
        return listOf(seat, levers)
    }

    private fun seated(pitch: Float, seatY: Float = 0.46f): Pose =
        Pose(root = v(0, seatY + 0.1f, 0), pitch = pitch, neckFlex = 4f, shrugL = -0.2f, shrugR = -0.2f, protractL = -0.3f, protractR = -0.3f)
            .both(leg = foot(0.18, 0.46, pole = v(0.3, 0, 1)))

    fun supinoRetoMaquina() = motion(View.LADO) {
        val base = seated(-8f)
        val sh = shoulderL(base)
        val g = V3.FWD
        // Pegadas na altura do meio do peito: empurra para a frente sem travar os cotovelos.
        val back = base.both(arm = ikAt(v(0.3, sh.y - 0.08f, sh.z + 0.12f), pole = v(0.6, -0.4, -1), grip = g))
        val front = base.both(arm = ikAt(v(0.2, sh.y - 0.06f, sh.z + 0.56f), pole = v(0.6, -0.4, -1), grip = g))
        pressMachine(base, 0.46f, -8f, sh.y + 0.45f).forEach { prop(it) }
        rep(back, front, toEnd = 1.0f, back = 1.6f)
    }

    fun supinoUnilateral() = motion(View.DESTAQUE) {
        val base = lyingFlat().copy(roll = 3f)
        // Mão esquerda segura a lateral do banco; o halter trabalha na mão direita.
        val holdBench = ik(0.17, BENCH_TOP - 0.02f, 0.12, pole = v(1, 0, 0.3), end = v(0, -1, 0.2).norm())
        val bottom = base.side(Side.L, arm = holdBench).side(Side.R, arm = ikAt(onChest(base, 0.31f, 0.17f, 0.07f), pole = v(0.7, -1, 0.3)))
        val top = base.side(Side.L, arm = holdBench).side(Side.R, arm = ikAt(overShoulder(base, 0.15f, dz = 0.03f), pole = v(0.7, -1, 0.3)))
        prop(flatBench(), Gear.dumbbells(Side.R))
        repDown(top, bottom, down = 1.6f, up = 1.0f)
    }

    fun squeezePress() = motion(View.DESTAQUE) {
        val base = lyingFlat()
        // Halteres encostados um no outro, palmas para dentro, durante todo o movimento.
        val g = V3.FWD
        val bottom = base.both(arm = ikAt(onChest(base, 0.072f, 0.2f, 0.2f), pole = v(0.6, -1, 0.3), grip = g))
        val top = base.both(arm = ikAt(overShoulder(base, 0.072f, up = 0.53f, dz = 0.05f), pole = v(0.6, -1, 0.3), grip = g))
        prop(flatBench(), Gear.dumbbells())
        repDown(top, bottom, down = 1.6f, up = 1.0f)
    }

    // ------------------------------------------------------------------ Banco inclinado

    fun supinoInclinadoBarra() = motion(View.DESTAQUE) {
        val base = reclined()
        // Desce até a parte alta do peito (logo abaixo da clavícula); sobe na vertical sobre os ombros.
        val bottom = base.both(arm = ikAt(onChest(base, 0.3f, 0.08f, 0.15f)))
        val top = base.both(arm = ikAt(overShoulder(base, 0.3f)))
        prop(inclineBench(), Gear.barbell())
        repDown(top, bottom, down = 1.6f, up = 1.0f)
    }

    fun supinoInclinadoHalteres() = motion(View.DESTAQUE) {
        val base = reclined()
        val bottom = base.both(arm = ikAt(onChest(base, 0.31f, 0.1f, 0.07f), pole = v(0.7, -1, 0.3)))
        val top = base.both(arm = ikAt(overShoulder(base, 0.11f, dz = 0.03f), pole = v(0.7, -1, 0.3)))
        prop(inclineBench(), Gear.dumbbells())
        repDown(top, bottom, down = 1.6f, up = 1.0f)
    }

    fun supinoInclinadoNeutra() = motion(View.DESTAQUE) {
        val base = reclined(30f)
        val sk = Rig.solve(base)
        val g = sk.chestRot.apply(V3.UP) // halteres ao longo do tronco (palmas para dentro)
        val bottom = base.both(arm = ikAt(onChest(base, 0.26f, 0.14f, 0.07f), pole = v(0.35, -1, 0.6), grip = g))
        val top = base.both(arm = ikAt(overShoulder(base, 0.16f, dz = 0.03f), pole = v(0.35, -1, 0.6), grip = g))
        prop(inclineBench(30f), Gear.dumbbells())
        repDown(top, bottom, down = 1.6f, up = 1.0f)
    }

    fun supinoInclinadoSmith() = motion(View.DESTAQUE) {
        val base = reclined()
        val low = onChest(base, 0.3f, 0.08f, 0.15f)
        val bottom = base.both(arm = ikAt(low))
        val top = base.both(arm = ikAt(v(0.3, low.y + 0.42f, low.z)))
        smith(low.z).forEach { prop(it) }
        prop(inclineBench())
        repDown(top, bottom, down = 1.6f, up = 1.0f)
    }

    fun supinoInclinadoMaquina() = motion(View.LADO) {
        val base = seated(-28f)
        val sh = shoulderL(base)
        val low = onChest(base, 0.3f, 0.06f, 0.1f)
        val g = V3.FWD
        // Empurra para cima e para a frente.
        val back = base.both(arm = ikAt(low, pole = v(0.6, -0.6, -1), grip = g))
        val front = base.both(arm = ikAt(v(0.19, sh.y + 0.34f, sh.z + 0.44f), pole = v(0.6, -0.6, -1), grip = g))
        pressMachine(base, 0.46f, -28f, sh.y + 0.75f).forEach { prop(it) }
        rep(back, front, toEnd = 1.0f, back = 1.6f)
    }

    fun supinoLandmine() = motion(View.LADO) {
        val pivot = v(0, 0.05, 1.7)
        // Base escalonada (pé esquerdo à frente), mão direita empurra a ponta da barra para cima e para a frente.
        val legs = { p: Pose -> p.side(Side.L, leg = foot(0.14, 0.22)).side(Side.R, leg = foot(0.14, -0.25)) }
        val hip = ik(0.16, 0.06, 0.04, frame = Frame.PELVIS, pole = v(1, 0, -0.6))
        val stand = Pose(root = v(0, Body.HIP_Y - 0.03f, 0), pitch = 4f)
        val low = legs(stand).side(Side.L, arm = hip).side(Side.R, arm = ik(0.15, 1.36, 0.12, pole = v(0.5, -1, -0.4), grip = v(0.2, 1, 0.6).norm()))
        val high = legs(stand.copy(pitch = 9f, shrugR = 0.2f, protractR = 0.6f)).side(Side.L, arm = hip)
            .side(Side.R, arm = ik(0.05, 1.68, 0.5, pole = v(0.5, -1, -0.4), grip = v(0.2, 1, 0.6).norm()))
        val bar = Prop { s ->
            val h = s.hand(Side.R)
            val d = (h - pivot).norm()
            val end = pivot + d * 2.05f
            listOf(
                box(v(-0.12, 0, pivot.z - 0.12f), v(0.12, 0.04, pivot.z + 0.12f), Palette.FRAME),
                br.com.rumoaos5km.motion.sphere(pivot, 0.06f, Palette.DARK_METAL),
                Rod(pivot, end, 0.016f, Palette.METAL),
                br.com.rumoaos5km.motion.disc(pivot + d * 1.82f, d, 0.2f, 0.05f, Palette.PLATE_RIM),
            )
        }
        prop(bar)
        rep(low, high, toEnd = 1.0f, back = 1.5f)
    }

    // ------------------------------------------------------------------ Banco declinado

    fun supinoDeclinadoBarra() = motion(View.LADO) {
        val base = declined()
        // Desce até a parte baixa do peito; sobe até estender os braços.
        val bottom = base.both(arm = ikAt(onChest(base, 0.3f, 0.25f, 0.14f)))
        val top = base.both(arm = ikAt(overShoulder(base, 0.3f, dz = 0.06f)))
        prop(declineBench(), Gear.barbell())
        repDown(top, bottom, down = 1.6f, up = 1.0f)
    }

    fun supinoDeclinadoHalteres() = motion(View.LADO) {
        val base = declined()
        val bottom = base.both(arm = ikAt(onChest(base, 0.31f, 0.24f, 0.07f), pole = v(0.7, -1, 0.3)))
        val top = base.both(arm = ikAt(overShoulder(base, 0.11f, dz = 0.08f), pole = v(0.7, -1, 0.3)))
        prop(declineBench(), Gear.dumbbells())
        repDown(top, bottom, down = 1.6f, up = 1.0f)
    }

    fun supinoDeclinadoSmith() = motion(View.LADO) {
        val base = declined()
        val low = onChest(base, 0.3f, 0.25f, 0.14f)
        val bottom = base.both(arm = ikAt(low))
        val top = base.both(arm = ikAt(v(0.3, shoulderL(base).y + 0.55f, low.z)))
        smith(low.z).forEach { prop(it) }
        prop(declineBench())
        repDown(top, bottom, down = 1.6f, up = 1.0f)
    }

    // =====================================================================================
    // Crucifixos (arco com cotovelos levemente flexionados: FK no referencial do tórax)
    // =====================================================================================

    /** Antebraço se curva para o teto quando aberto e para o meio quando fechado (abraço). */
    private val HUG = v(-0.6, 0, 1).norm()
    /** Halter/pegador ao longo do tronco: palmas voltadas uma para a outra. */
    private val ALONG_TRUNK = V3.UP

    private fun flyOpen(elev: Number = 86, az: Number = 100, bend: Float = 22f) = fk(D.dir(elev, az), bend, bendTo = HUG, grip = ALONG_TRUNK)
    private fun flyClosed(elev: Number = 90, az: Number = -9, bend: Float = 16f) = fk(D.dir(elev, az), bend, bendTo = HUG, grip = ALONG_TRUNK)

    fun crucifixoRetoHalteres() = motion(View.DESTAQUE) {
        val base = lyingFlat()
        prop(flatBench(), Gear.dumbbells())
        repDown(base.both(arm = flyClosed()), base.both(arm = flyOpen()), down = 1.7f, up = 1.1f)
    }

    fun crucifixoInclinadoHalteres() = motion(View.DESTAQUE) {
        val base = reclined(30f)
        prop(inclineBench(30f), Gear.dumbbells())
        repDown(base.both(arm = flyClosed()), base.both(arm = flyOpen(az = 102)), down = 1.7f, up = 1.1f)
    }

    fun crucifixoDeclinadoHalteres() = motion(View.DESTAQUE) {
        val base = declined()
        prop(declineBench(), Gear.dumbbells())
        repDown(base.both(arm = flyClosed()), base.both(arm = flyOpen(az = 98)), down = 1.7f, up = 1.1f)
    }

    /** Duas polias do crossover nos lados, na altura [y], alinhadas em [z]. */
    private fun crossoverCables(y: Float, z: Float, x: Float = 0.95f): List<Prop> =
        listOf(Gear.cable(v(x, y, z), Side.L), Gear.cable(v(-x, y, z), Side.R))

    fun crucifixoRetoPolia() = motion(View.DESTAQUE) {
        val base = lyingFlat()
        val sh = shoulderL(base)
        crossoverCables(0.14f, sh.z).forEach { prop(it) }
        prop(flatBench())
        // Força na ida: abre (alongado) e fecha até as mãos se encontrarem sobre o peito.
        rep(base.both(arm = flyOpen(az = 98)), base.both(arm = flyClosed(az = -14)), toEnd = 1.1f, back = 1.7f)
    }

    fun crucifixoInclinadoPolia() = motion(View.DESTAQUE) {
        val base = reclined(30f)
        val sh = shoulderL(base)
        crossoverCables(0.14f, sh.z).forEach { prop(it) }
        prop(inclineBench(30f))
        rep(base.both(arm = flyOpen(az = 100)), base.both(arm = flyClosed(az = -14)), toEnd = 1.1f, back = 1.7f)
    }

    fun peckDeck() = motion(View.FRENTE) {
        val base = seated(-4f)
        val sh = shoulderL(base)
        val open = base.both(arm = flyOpen(elev = 88, az = 102, bend = 18f))
        val closed = base.both(arm = flyClosed(elev = 88, az = -12, bend = 18f))
        val sk = Rig.solve(base)
        val padC = sk.chestBase + sk.chestRot.apply(V3.BACK) * 0.165f + sk.chestRot.apply(V3.UP) * 0.05f
        val axleY = sh.y + 0.42f
        val machine = static(
            box(v(-0.2, 0.39, -0.14), v(0.2, 0.46, 0.26), Palette.PAD),
            br.com.rumoaos5km.motion.tiltedBox(padC, v(0.19, 0.34, 0.04), -4f, Palette.PAD),
            box(v(-0.05, 0, -0.05), v(0.05, 0.39, 0.05), Palette.FRAME),
            box(v(-0.3, 0, -0.6), v(0.3, 0.05, 0.3), Palette.FRAME),
            box(v(-0.06, 0, padC.z - 0.2f), v(0.06, axleY + 0.1f, padC.z - 0.08f), Palette.FRAME),
            box(v(-0.3, axleY + 0.04f, padC.z - 0.2f), v(0.3, axleY + 0.1f, sh.z + 0.05f), Palette.FRAME),
            box(v(-0.14, 0.05, padC.z - 0.5f), v(0.14, 0.7, padC.z - 0.3f), Palette.PLATE),
            box(v(-0.17, 0, padC.z - 0.53f), v(0.17, 1.9, padC.z - 0.48f), Palette.FRAME),
        )
        // Braços do aparelho: giram em eixos verticais acima dos ombros e descem até as pegadas.
        val arms = Prop { s ->
            listOf(Side.L, Side.R).flatMap { side ->
                val h = s.hand(side)
                val axle = v(0.2f * side.sign, axleY, sh.z)
                listOf(
                    br.com.rumoaos5km.motion.sphere(axle, 0.05f, Palette.DARK_METAL),
                    Rod(axle, v(h.x, axleY, h.z), 0.025f, Palette.FRAME),
                    Rod(v(h.x, axleY, h.z), h + v(0, 0.08, 0), 0.025f, Palette.FRAME),
                    Rod(h - v(0, 0.08, 0), h + v(0, 0.08, 0), 0.02f, Palette.DARK_METAL),
                )
            }
        }
        prop(machine, arms)
        rep(open, closed, toEnd = 1.0f, back = 1.6f, holdEnd = 1.0f)
    }

    // ------------------------------------------------------------------ Crossover em pé

    private fun standingStaggered(lean: Float): Pose =
        Pose(root = v(0, Body.HIP_Y - 0.04f, 0), pitch = lean, neckFlex = -lean * 0.4f)
            .side(Side.L, leg = foot(0.14, 0.24, pole = v(0.2, 0, 1)))
            .side(Side.R, leg = ik(0.14, 0.12, -0.26, pole = v(0.2, 0, 1), end = v(0, -0.45, 1).norm())) // calcanhar de trás elevado

    fun crossoverAlta() = motion(View.DESTAQUE) {
        val base = standingStaggered(14f)
        crossoverCables(2.15f, -0.25f).forEach { prop(it) }
        // De cima para baixo e para a frente, até as mãos se encontrarem na frente do quadril.
        val open = base.both(arm = fk(D.dir(128, 96), 22f, bendTo = HUG, grip = ALONG_TRUNK))
        val closed = base.both(arm = fk(D.dir(32, -14), 16f, bendTo = HUG, grip = ALONG_TRUNK))
        rep(open, closed, toEnd = 1.0f, back = 1.6f, holdEnd = 1.0f)
    }

    fun crossoverMedia() = motion(View.DESTAQUE) {
        val base = standingStaggered(9f)
        crossoverCables(1.42f, -0.25f).forEach { prop(it) }
        // Arco horizontal até a frente do peito.
        val open = base.both(arm = fk(D.dir(84, 104), 22f, bendTo = HUG, grip = ALONG_TRUNK))
        val closed = base.both(arm = fk(D.dir(80, -12), 16f, bendTo = HUG, grip = ALONG_TRUNK))
        rep(open, closed, toEnd = 1.0f, back = 1.6f, holdEnd = 1.0f)
    }

    fun crossoverBaixa() = motion(View.DESTAQUE) {
        val base = standingStaggered(2f)
        crossoverCables(0.14f, -0.2f).forEach { prop(it) }
        // De baixo para cima e para a frente, até a altura do queixo.
        val open = base.both(arm = fk(D.dir(32, 78), 20f, bendTo = HUG, grip = ALONG_TRUNK))
        val closed = base.both(arm = fk(D.dir(122, -10), 26f, bendTo = HUG, grip = ALONG_TRUNK))
        rep(open, closed, toEnd = 1.0f, back = 1.6f, holdEnd = 0.8f)
    }

    fun crossoverUnilateral() = motion(View.FRENTE) {
        // Polia na altura do ombro, à direita do atleta; a mão direita cruza um pouco a linha média.
        val base = Pose(root = v(0.04, Body.HIP_Y - 0.03f, 0), side = 4f).both(leg = foot(0.2, 0.0))
            .side(Side.L, arm = ik(0.17, 0.06, 0.03, frame = Frame.PELVIS, pole = v(1, 0, -0.6)))
        prop(Gear.cable(v(-1.05, 1.42, 0.05), Side.R))
        val open = base.side(Side.R, arm = fk(D.dir(86, 104), 20f, bendTo = HUG, grip = ALONG_TRUNK))
        val closed = base.side(Side.R, arm = fk(D.dir(84, -24), 16f, bendTo = HUG, grip = ALONG_TRUNK))
        rep(open, closed, toEnd = 1.0f, back = 1.6f, holdEnd = 0.6f)
    }

    fun supinoPoliaEmPe() = motion(View.LADO) {
        val base = standingStaggered(10f)
        val sh = shoulderL(base)
        crossoverCables(1.32f, -0.55f, x = 0.55f).forEach { prop(it) }
        val g = V3.UP
        // De costas para o aparelho: mãos ao lado do peito empurram à frente e se aproximam.
        val back = base.both(arm = ikAt(v(0.3, sh.y - 0.1f, sh.z + 0.04f), pole = v(0.6, -0.5, -1), grip = g))
        val front = base.both(arm = ikAt(v(0.1, sh.y - 0.07f, sh.z + 0.55f), pole = v(0.6, -0.5, -1), grip = g))
        rep(back, front, toEnd = 1.0f, back = 1.5f)
    }

    fun svendPress() = motion(View.LADO) {
        val base = Pose(root = v(0, Body.HIP_Y - 0.02f, 0)).both(leg = foot(0.14, 0.0))
        val sh = shoulderL(base)
        // Anilhas apertadas entre as palmas, na frente do peito; estende os braços mantendo a pressão.
        val palms = { z: Float -> ik(0.05, sh.y - 0.17f, z, pole = v(0.7, -1, -0.2), end = v(0, 0.35, 1).norm()) }
        val close = base.both(arm = palms(sh.z + 0.17f))
        val far = base.both(arm = palms(sh.z + 0.53f))
        val plates = Prop { s ->
            val c = (s.hand(Side.L) + s.hand(Side.R)) * 0.5f + v(0, 0.02, 0.03)
            listOf(
                br.com.rumoaos5km.motion.disc(c + v(0.012, 0, 0), V3.LEFT, 0.11f, 0.022f, Palette.PLATE_RIM, seeThrough = false),
                br.com.rumoaos5km.motion.disc(c - v(0.012, 0, 0), V3.LEFT, 0.11f, 0.022f, Palette.PLATE, seeThrough = false),
            )
        }
        prop(plates)
        hidden += View.CIMA
        rep(close, far, toEnd = 1.0f, back = 1.4f, holdEnd = 0.5f)
    }

    // ------------------------------------------------------------------ Pullover

    /** Halter seguro pela anilha de cima com as duas mãos. */
    private fun twoHandDumbbell() = Prop { s ->
        val c = (s.hand(Side.L) + s.hand(Side.R)) * 0.5f
        val ax = (s.arm(Side.L).endDir + s.arm(Side.R).endDir).norm()
        Gear.dumbbell(c - ax * 0.05f, ax, 1.25f)
    }

    fun pulloverHalter() = motion(View.LADO) {
        val base = lyingFlat()
        val top = base.both(arm = fk(D.dir(90, -15), 14f, bendTo = HUG))
        val back = base.both(arm = fk(D.dir(166, -15), 20f, bendTo = HUG))
        prop(flatBench(), twoHandDumbbell())
        repDown(top, back, down = 1.8f, up = 1.2f)
    }

    fun pulloverBarraW() = motion(View.LADO) {
        val base = lyingFlat()
        val top = base.both(arm = fk(D.dir(90, -6), 22f, bendTo = V3.FWD))
        val back = base.both(arm = fk(D.dir(164, -6), 30f, bendTo = V3.FWD))
        prop(flatBench(), Gear.barbell(length = 1.2f, plates = 1, plateR = 0.17f))
        repDown(top, back, down = 1.8f, up = 1.2f)
    }
}
