package br.com.rumoaos5km.motion.library

import br.com.rumoaos5km.kmp.Math
import br.com.rumoaos5km.motion.Body
import br.com.rumoaos5km.motion.Box
import br.com.rumoaos5km.motion.Cable
import br.com.rumoaos5km.motion.Fk
import br.com.rumoaos5km.motion.Frame
import br.com.rumoaos5km.motion.Gear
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
import br.com.rumoaos5km.motion.box
import br.com.rumoaos5km.motion.capsule
import br.com.rumoaos5km.motion.disc
import br.com.rumoaos5km.motion.sphere
import br.com.rumoaos5km.motion.static
import br.com.rumoaos5km.motion.tiltedBox
import br.com.rumoaos5km.motion.v
import kotlin.math.sqrt

/** Animações do grupo Costas. Lista de ids: android/tools/motion-preview/grupos/Costas.txt */
object Costas : MotionGroup {
    override val name = "Costas"
    override val motions: Map<String, () -> Motion> = mapOf(
        // Barra fixa e variações
        "barra-fixa-pronada" to ::barraFixaPronada,
        "barra-fixa-supinada" to ::barraFixaSupinada,
        "barra-fixa-neutra" to ::barraFixaNeutra,
        "barra-fixa-aberta" to ::barraFixaAberta,
        "barra-fixa-negativa" to ::barraFixaNegativa,
        "barra-fixa-arqueiro" to ::barraFixaArqueiro,
        "escapula-na-barra" to ::escapulaNaBarra,
        "suspensao-na-barra" to ::suspensaoNaBarra,
        "barra-fixa-com-carga" to ::barraFixaComCarga,
        "barra-supinada-com-carga" to ::barraSupinadaComCarga,
        "barra-fixa-assistida-gravitron" to ::barraGravitron,
        // Ginástica: muscle-up, skin the cat e alavancas
        "muscle-up-na-barra" to ::muscleUpBarra,
        "muscle-up-nas-argolas" to ::muscleUpArgolas,
        "skin-the-cat" to ::skinTheCat,
        "tuck-front-lever" to ::tuckFrontLever,
        "front-lever-avancado-tuck" to ::frontLeverAdvTuck,
        "front-lever-straddle" to ::frontLeverStraddle,
        "front-lever" to ::frontLever,
        "back-lever" to ::backLever,
        "tuck-back-lever" to ::tuckBackLever,
        // Remadas livres em pé
        "remada-curvada-barra" to ::remadaCurvadaBarra,
        "remada-curvada-supinada" to ::remadaCurvadaSupinada,
        "remada-pendlay" to ::remadaPendlay,
        "remada-curvada-halteres" to ::remadaCurvadaHalteres,
        "remada-curvada-smith" to ::remadaCurvadaSmith,
        "remada-gorila-kettlebell" to ::remadaGorila,
        "remada-cavalinho" to ::remadaCavalinho,
        "remada-meadows" to ::remadaMeadows,
        "levantamento-terra-parcial-rack" to ::rackPull,
        // Remadas e elevações com apoio no banco
        "remada-unilateral-halter" to ::remadaSerrote,
        "remada-kroc" to ::remadaKroc,
        "remada-apoiada-banco-inclinado" to ::remadaApoiadaInclinado,
        "remada-prona-banco-barra" to ::sealRow,
        "elevacao-y-banco-inclinado" to ::elevacaoY,
        "encolhimento-banco-inclinado" to ::encolhimentoInclinado,
        // Puxadas na polia alta e pulldowns
        "puxada-frente-aberta" to ::puxadaAberta,
        "puxada-triangulo" to ::puxadaTriangulo,
        "puxada-supinada" to ::puxadaSupinada,
        "puxada-pegada-neutra-aberta" to ::puxadaNeutraAberta,
        "puxada-unilateral-polia" to ::puxadaUnilateral,
        "pulldown-articulado" to ::pulldownArticulado,
        "pulldown-bracos-estendidos" to ::pulldownBracosEstendidos,
        "pullover-corda-polia" to ::pulloverCorda,
        // Remadas na polia, máquinas e peso corporal
        "remada-baixa-triangulo" to ::remadaBaixaTriangulo,
        "remada-baixa-pegada-aberta" to ::remadaBaixaAberta,
        "remada-baixa-unilateral" to ::remadaBaixaUnilateral,
        "remada-polia-em-pe-unilateral" to ::remadaPoliaEmPe,
        "remada-maquina-articulada" to ::remadaMaquina,
        "remada-maquina-unilateral" to ::remadaMaquinaUnilateral,
        "remada-invertida" to ::remadaInvertida,
        "remada-invertida-trx" to ::remadaTrx,
        // Encolhimentos
        "encolhimento-barra" to ::encolhimentoBarra,
        "encolhimento-halteres" to ::encolhimentoHalteres,
        "encolhimento-smith" to ::encolhimentoSmith,
        "encolhimento-barra-atras" to ::encolhimentoBarraAtras,
        "encolhimento-barra-hexagonal" to ::encolhimentoHexagonal,
        "encolhimento-polia" to ::encolhimentoPolia,
        "encolhimento-unilateral-halter" to ::encolhimentoUnilateral,
        "encolhimento-kettlebell" to ::encolhimentoKettlebell,
    )

    // =====================================================================================
    // Ajudantes gerais
    // =====================================================================================

    /** Altura da barra fixa. */
    private const val BY = 2.32f

    /**
     * Ajusta a altura do quadril para que a mão esquerda alcance [hand] (mundo) com o braço quase
     * esticado ([slack] = quanto falta para esticar de vez). A mão aponta para [handDir].
     */
    private fun hangFit(p: Pose, hand: V3, handDir: V3 = V3.UP, slack: Float = 0.012f): Pose {
        val sk = Rig.solve(p.copy(root = v(p.root.x, 0, p.root.z)))
        val sh = sk.arm(Side.L).root
        val wrist = hand - handDir.norm() * Body.GRIP
        val reach = Body.UPPER_ARM + Body.FOREARM - slack
        val dx = wrist.x - sh.x
        val dz = wrist.z - sh.z
        val dy = sqrt((reach * reach - dx * dx - dz * dz).coerceAtLeast(0.01f))
        val rootY = wrist.y - dy - sh.y
        return p.copy(root = v(p.root.x, rootY, p.root.z))
    }

    /** Ajusta a altura do quadril para o queixo passar [y] (topo da barra fixa). */
    private fun chinAt(p: Pose, y: Float): Pose {
        val sk = Rig.solve(p.copy(root = v(p.root.x, 0, p.root.z)))
        val chin = sk.head.y - 0.07f
        return p.copy(root = v(p.root.x, y - chin, p.root.z))
    }

    /** Pernas penduradas (barra fixa): leve flexão dos joelhos. */
    private val hangLegs = fk(D.dir(6, 0), 18f)

    /** Pernas juntas e levemente à frente (chin-up). */
    private val hangLegsFwd = fk(D.dir(20, 0), 30f)

    /** Estrutura de barra fixa: colunas atrás do atleta (z = -0,55) e braços até a barra. */
    private fun pullPosts(width: Float): List<Shape> {
        val w = width / 2 + 0.05f
        val zb = -0.55f
        return listOf(
            Rod(v(-w, 0, zb), v(-w, BY + 0.14f, zb), 0.03f, Palette.FRAME),
            Rod(v(w, 0, zb), v(w, BY + 0.14f, zb), 0.03f, Palette.FRAME),
            Rod(v(-w, BY + 0.14f, zb), v(w, BY + 0.14f, zb), 0.025f, Palette.FRAME),
            Rod(v(-w, BY + 0.1f, zb), v(-w, BY + 0.03f, 0), 0.022f, Palette.FRAME),
            Rod(v(w, BY + 0.1f, zb), v(w, BY + 0.03f, 0), 0.022f, Palette.FRAME),
            box(v(-w - 0.08f, 0, zb - 0.3f), v(-w + 0.08f, 0.04, zb + 0.2f), Palette.FRAME),
            box(v(w - 0.08f, 0, zb - 0.3f), v(w + 0.08f, 0.04, zb + 0.2f), Palette.FRAME),
        )
    }

    /** Barra fixa reta ao longo de x, na altura [BY]. */
    private fun pullFrame(width: Float = 1.4f) = static(
        pullPosts(width) + listOf(
            Rod(v(-width / 2 - 0.05f, BY, 0), v(width / 2 + 0.05f, BY, 0), 0.016f, Palette.METAL),
            Rod(v(-width / 2 - 0.05f, BY, 0), v(-width / 2 - 0.05f, BY + 0.03f, 0), 0.02f, Palette.FRAME),
            Rod(v(width / 2 + 0.05f, BY, 0), v(width / 2 + 0.05f, BY + 0.03f, 0), 0.02f, Palette.FRAME),
        ),
    )

    /** Barra com alças paralelas (pegada neutra) em x = ±[hx], ao longo de z. */
    private fun neutralFrame(hx: Float, width: Float = 1.4f) = static(
        pullPosts(width) + listOf(
            Rod(v(-width / 2 - 0.05f, BY + 0.03f, 0), v(width / 2 + 0.05f, BY + 0.03f, 0), 0.022f, Palette.FRAME),
            Rod(v(hx, BY - 0.1f, -0.13f), v(hx, BY - 0.1f, 0.13f), 0.017f, Palette.METAL),
            Rod(v(-hx, BY - 0.1f, -0.13f), v(-hx, BY - 0.1f, 0.13f), 0.017f, Palette.METAL),
            Rod(v(hx, BY - 0.1f, -0.12f), v(hx, BY + 0.03f, 0f), 0.013f, Palette.DARK_METAL),
            Rod(v(hx, BY - 0.1f, 0.12f), v(hx, BY + 0.03f, 0f), 0.013f, Palette.DARK_METAL),
            Rod(v(-hx, BY - 0.1f, -0.12f), v(-hx, BY + 0.03f, 0f), 0.013f, Palette.DARK_METAL),
            Rod(v(-hx, BY - 0.1f, 0.12f), v(-hx, BY + 0.03f, 0f), 0.013f, Palette.DARK_METAL),
        ),
    )

    /** Cinto de carga com corrente e anilha pendurada à frente das coxas. */
    private fun dipBelt() = Prop { s ->
        val pr = s.pelvisRot
        val front = s.pelvis + pr.apply(v(0, 0.06, 0.13))
        val l = s.pelvis + pr.apply(v(0.15, 0.08, 0.02))
        val r = s.pelvis + pr.apply(v(-0.15, 0.08, 0.02))
        val plate = v(front.x, front.y - 0.42f, front.z + 0.06f)
        val top = plate + v(0, 0.2, 0)
        listOf(
            Cable(l, front, 4f, Palette.DARK_METAL),
            Cable(r, front, 4f, Palette.DARK_METAL),
            Cable(front, top, 2f, Palette.METAL),
            disc(plate, V3.FWD, 0.2f, 0.04f, Palette.PLATE_RIM),
            sphere(plate, 0.035f, Palette.DARK_METAL),
        )
    }

    // =====================================================================================
    // Barra fixa
    // =====================================================================================

    /**
     * Barra fixa genérica: pendurado com braços estendidos → queixo acima da barra.
     * @param hw meia distância entre as mãos.
     * @param poleTop para onde os cotovelos apontam no topo (fora = pronada, frente = supinada).
     */
    private fun pullUpPair(
        hw: Float,
        poleTop: V3,
        grip: V3? = null,
        legs: Limb = hangLegs,
        leanTop: Float = -12f,
        topZ: Float = -0.05f,
        hy: Float = BY,
        legsTop: Limb? = fk(D.dir(4, 180), 22f),
    ): Pair<Pose, Pose> {
        val hand = v(hw, hy, 0)
        fun arm(pole: V3) = ik(hw, hy, 0, pole = pole, end = V3.UP, grip = grip)
        val bottom = hangFit(
            Pose(root = v(0, 1.2, 0.0), shrugL = 0.55f, shrugR = 0.55f, neckFlex = -6f)
                .both(arm = arm(v(0.9, -0.3, 0.1)), leg = legs),
            hand,
        )
        val top = chinAt(
            Pose(
                root = v(0, 1.7, topZ), pitch = leanTop, flex = -6f, neckFlex = -14f,
                shrugL = -0.7f, shrugR = -0.7f, protractL = -0.6f, protractR = -0.6f,
            ).both(arm = arm(poleTop), leg = legsTop ?: legs),
            hy + 0.03f,
        )
        return bottom to top
    }

    fun barraFixaPronada() = motion(View.DESTAQUE) {
        val (bottom, top) = pullUpPair(0.33f, v(0.9, -1, 0.15))
        prop(pullFrame())
        rep(bottom, top, toEnd = 1.1f, back = 1.7f)
    }

    fun barraFixaSupinada() = motion(View.DESTAQUE) {
        val (bottom, top) = pullUpPair(0.2f, v(0.25, -1, 0.9), legs = hangLegsFwd, leanTop = -8f, legsTop = fk(D.dir(10, 0), 30f))
        prop(pullFrame())
        rep(bottom, top, toEnd = 1.1f, back = 1.7f)
    }

    fun barraFixaNeutra() = motion(View.DESTAQUE) {
        val (bottom, top) = pullUpPair(0.24f, v(0.45, -1, 0.7), grip = V3.FWD, leanTop = -10f, hy = BY - 0.1f)
        prop(neutralFrame(0.24f))
        rep(bottom, top, toEnd = 1.1f, back = 1.7f)
    }

    fun barraFixaAberta() = motion(View.TRAS) {
        val (bottom, top) = pullUpPair(0.46f, v(1, -0.7, 0.05), leanTop = -14f)
        prop(pullFrame(1.6f))
        rep(bottom, top, toEnd = 1.2f, back = 1.8f)
    }

    fun barraFixaComCarga() = motion(View.DESTAQUE) {
        val legs = fk(D.dir(4, 0), 35f)
        val (bottom, top) = pullUpPair(0.36f, v(0.9, -1, 0.15), legs = legs, legsTop = null)
        prop(pullFrame(), dipBelt())
        rep(bottom, top, toEnd = 1.2f, back = 1.8f)
    }

    fun barraSupinadaComCarga() = motion(View.DESTAQUE) {
        val legs = fk(D.dir(4, 0), 35f)
        val (bottom, top) = pullUpPair(0.2f, v(0.25, -1, 0.9), legs = legs, leanTop = -8f, legsTop = null)
        prop(pullFrame(), dipBelt())
        rep(bottom, top, toEnd = 1.2f, back = 2.4f)
    }

    /** Pendurado: só as escápulas descem e se juntam, cotovelos esticados; o corpo sobe uns centímetros. */
    fun escapulaNaBarra() = motion(View.LADO) {
        val hand = v(0.3, BY, 0)
        val arm = ik(0.3, BY, 0, pole = v(0.9, -0.3, 0.1), end = V3.UP)
        val down = hangFit(Pose(root = v(0, 1.2, 0), shrugL = 1f, shrugR = 1f, protractL = 0.3f, protractR = 0.3f, neckFlex = -4f).both(arm = arm, leg = hangLegs), hand, slack = 0.004f)
        val up = hangFit(
            Pose(root = v(0, 1.2, 0.0), pitch = -5f, flex = -6f, shrugL = -1f, shrugR = -1f, protractL = -0.7f, protractR = -0.7f, neckFlex = -8f)
                .both(arm = arm, leg = hangLegs),
            hand, slack = 0.004f,
        )
        prop(pullFrame())
        rep(down, up, toEnd = 0.8f, back = 1.4f, holdEnd = 1.0f)
    }

    /** Dead hang: entra na suspensão com ombros ativos e sustenta. */
    fun suspensaoNaBarra() = motion(View.DESTAQUE) {
        val hand = v(0.25, BY, 0)
        val arm = ik(0.25, BY, 0, pole = v(0.9, -0.3, 0.1), end = V3.UP)
        val relaxed = hangFit(Pose(root = v(0, 1.2, 0), shrugL = 1f, shrugR = 1f, neckFlex = 4f).both(arm = arm, leg = fk(D.dir(3, 0), 6f)), hand, slack = 0.004f)
        val active = hangFit(Pose(root = v(0, 1.2, 0), shrugL = 0.35f, shrugR = 0.35f, protractL = -0.2f, protractR = -0.2f, neckFlex = -2f).both(arm = arm, leg = hangLegs), hand, slack = 0.004f)
        prop(pullFrame())
        hold(relaxed, active, seconds = 3.5f, enter = 1.0f, effort = 0.8f)
    }

    /** Arqueiro: puxa em direção à mão direita, braço esquerdo quase esticado; alterna. */
    fun barraFixaArqueiro() = motion(View.TRAS) {
        val hw = 0.56f
        val hand = v(hw, BY, 0)
        val arm = ik(hw, BY, 0, pole = v(1, -0.6, 0.1), end = V3.UP)
        val hang = hangFit(Pose(root = v(0, 1.2, 0), shrugL = 0.5f, shrugR = 0.5f, neckFlex = -6f).both(arm = arm, leg = hangLegs), hand)
        // Topo: corpo deslocado para a direita (x negativo), queixo perto da mão direita.
        val topBase = Pose(
            root = v(-0.24, 1.7, -0.04), pitch = -8f, roll = -6f, flex = -4f, neckFlex = -10f, neckTwist = -15f,
            shrugL = 0.1f, shrugR = -0.7f, protractL = -0.2f, protractR = -0.6f,
        ).both(leg = hangLegs)
            .side(Side.L, arm = ik(hw, BY, 0, pole = v(1, -0.2, 0.2), end = v(0.4, 1, 0)))
            .side(Side.R, arm = ik(hw, BY, 0, pole = v(0.7, -1, 0.3), end = V3.UP))
        val top = chinAt(topBase, BY - 0.05f)
        prop(pullFrame(1.8f))
        val hangL = hang.copy(armL = ik(hw, BY, 0, pole = v(1, -0.2, 0.2), end = v(0.4, 1, 0)), armR = mirror(ik(hw, BY, 0, pole = v(0.7, -1, 0.3), end = V3.UP)))
        alternate(hangL, top, toA = 1.3f, back = 1.7f, holdNeutral = 0.3f)
    }

    /** Negativa: sobe na caixa até o queixo passar a barra, tira os pés e desce em ~4 s. */
    fun barraFixaNegativa() = motion(View.LADO) {
        val boxTop = 0.8f
        val ankleBox = boxTop + Body.ANKLE_Y
        val hand = v(0.3, BY, 0)
        fun arm(pole: V3) = ik(0.3, BY, 0, pole = pole, end = V3.UP)
        val topArms = v(0.6, -1, 0.35)
        val topBase = Pose(root = v(0, 1.7, -0.06), pitch = -10f, flex = -6f, neckFlex = -12f, shrugL = -0.6f, shrugR = -0.6f, protractL = -0.5f, protractR = -0.5f)
            .both(arm = arm(topArms))
        val top0 = chinAt(topBase, BY + 0.03f)
        val ry = top0.root.y
        val onBox = top0.both(leg = ik(0.11, ankleBox, -0.29, pole = v(0.1, 0, 1)))
        val offBox = top0.both(leg = ik(0.11, ry - 0.8f, 0.03, pole = v(0.1, 0, 1)))
        val bottom0 = hangFit(Pose(root = v(0, 1.2, 0), shrugL = 0.5f, shrugR = 0.5f, neckFlex = -6f).both(arm = arm(v(0.9, -0.3, 0.1))), hand)
        val by = bottom0.root.y
        val bottom = bottom0.both(leg = ik(0.11, by - 0.8f, 0.04, pole = v(0.1, 0, 1)))
        val kneesUp = bottom0.both(leg = ik(0.11, ankleBox + 0.12f, 0.1, pole = v(0.1, 0, 1)))
        val land = bottom0.both(leg = ik(0.11, ankleBox, -0.29, pole = v(0.1, 0, 1)))
        prop(pullFrame(), static(box(v(-0.3, 0, -0.62), v(0.3, boxTop, -0.15), Palette.WOOD)))
        key(onBox, hold = 0.4f, move = 0.5f, effort = 0.5f)
        key(offBox, hold = 0.3f, move = 4.0f, effort = 1f, ease = br.com.rumoaos5km.motion.Ease.LINEAR)
        key(bottom, hold = 0.4f, move = 0.6f, effort = 0.4f)
        key(kneesUp, hold = 0f, move = 0.5f, effort = 0.3f)
        key(land, hold = 0.3f, move = 1.2f, effort = 0.2f)
    }

    /** Gravitron: ajoelhado na plataforma que sobe junto e ajuda a subir. */
    fun barraGravitron() = motion(View.DESTAQUE) {
        val legs = fk(D.dir(0, 0), 92f)
        val (bottom, top) = pullUpPair(0.36f, v(0.9, -1, 0.15), legs = legs, leanTop = -6f, legsTop = null)
        val machine = static(
            box(v(-0.62, 0, -0.75), v(-0.5, BY + 0.25f, -0.6), Palette.FRAME),
            box(v(0.5, 0, -0.75), v(0.62, BY + 0.25f, -0.6), Palette.FRAME),
            box(v(-0.62, BY + 0.15f, -0.75), v(0.62, BY + 0.25f, -0.6), Palette.FRAME),
            Rod(v(-0.56, BY + 0.18f, -0.6), v(-0.5, BY, 0.0), 0.02f, Palette.FRAME),
            Rod(v(0.56, BY + 0.18f, -0.6), v(0.5, BY, 0.0), 0.02f, Palette.FRAME),
            Rod(v(-0.5, BY, 0), v(0.5, BY, 0), 0.017f, Palette.METAL),
            box(v(-0.62, 0, -0.75), v(0.62, 0.06, 0.4), Palette.FRAME),
        )
        // Plataforma de joelhos presa às canelas, com braço até a coluna.
        val pad = Prop { s ->
            val kl = s.leg(Side.L).mid
            val kr = s.leg(Side.R).mid
            val y = minOf(kl.y, kr.y) - 0.07f
            val zc = (s.leg(Side.L).mid.z + s.leg(Side.L).end.z) / 2
            listOf(
                Box(v(0, y, zc), Rot.I, v(0.22f, 0.035f, 0.2f), Palette.PAD),
                Rod(v(0, y - 0.03f, zc - 0.2f), v(0, y - 0.03f, -0.6f), 0.025f, Palette.DARK_METAL),
            )
        }
        prop(machine, pad)
        rep(bottom, top, toEnd = 1.2f, back = 1.7f)
    }


    /** Ombro (esquerdo por padrão) já resolvido para a pose. */
    private fun shoulder(p: Pose, s: Side = Side.L) = Rig.solve(p).arm(s).root

    /** Ponto para a mão com o braço pendurado na vertical abaixo do ombro (afastado [dx] para fora). */
    private fun hangBelow(p: Pose, dx: Float = 0f, dz: Float = 0f, reach: Float = 0.6f): V3 {
        val sh = shoulder(p)
        val dy = sqrt((reach * reach - dx * dx - dz * dz).coerceAtLeast(0.01f))
        return v(sh.x + dx, sh.y - dy, sh.z + dz)
    }

    /** Ponto na frente do tronco: [x] para o lado, [up] ao longo da coluna a partir da cintura, [out] para a frente do abdômen. */
    private fun torsoPoint(p: Pose, x: Float, up: Float, out: Float): V3 {
        val sk = Rig.solve(p)
        return sk.waist + sk.lumbarRot.apply(v(x, up, out))
    }

    /** Ajusta a altura do quadril para a mão esquerda alcançar [hand] com o braço quase esticado. */
    private fun dropTo(p: Pose, hand: V3, reach: Float = 0.59f): Pose {
        val sh = shoulder(p)
        val dx = hand.x - sh.x; val dz = hand.z - sh.z
        val dy = sqrt((reach * reach - dx * dx - dz * dz).coerceAtLeast(0.01f))
        return p.copy(root = p.root + v(0, hand.y + dy - sh.y, 0))
    }

    private fun ikAt(t: V3, pole: V3? = null, end: V3? = null, grip: V3? = null) = ik(t.x, t.y, t.z, pole = pole, end = end, grip = grip)

    /** Base curvada (hinge): pés fixos, joelhos levemente flexionados, tronco inclinado [pitch] graus. */
    private fun hinge(pitch: Float, rootY: Float, rootZ: Float, footX: Float = 0.14f, footZ: Float = 0.02f, neck: Float = -18f) =
        Pose(root = v(0, rootY, rootZ), pitch = pitch, neckFlex = neck)
            .both(leg = foot(footX, footZ, pole = v(0.25, 0, 1), end = v(0.15, 0, 1)))

    /**
     * Remada curvada com barra/halteres: braços pendurados → mãos na altura [up] do abdômen.
     * Devolve (início, fim).
     */
    private fun bentRow(
        base: Pose,
        hw: Float,
        up: Float,
        pole0: V3,
        pole1: V3,
        end0: V3? = V3.DOWN,
        end1: V3? = V3.DOWN,
        grip: V3? = null,
        out: Float = 0.17f,
        dz0: Float = 0f,
        topPitch: Float = 0f,
    ): Pair<Pose, Pose> {
        val shX = Body.SHOULDER_HALF
        val start0 = base.copy(shrugL = 0.2f, shrugR = 0.2f, protractL = 0.6f, protractR = 0.6f)
        val h0 = hangBelow(start0, dx = hw - shX, dz = dz0)
        val start = start0.both(arm = ikAt(h0, pole0, end0, grip))
        val end0p = base.copy(pitch = base.pitch + topPitch, shrugL = -0.1f, shrugR = -0.1f, protractL = -0.9f, protractR = -0.9f, flex = -4f)
        val h1 = torsoPoint(end0p, hw, up, out)
        val end = end0p.both(arm = ikAt(h1, pole1, end1, grip))
        return start to end
    }

    // =====================================================================================
    // Remadas livres em pé
    // =====================================================================================

    fun remadaCurvadaBarra() = motion(View.DESTAQUE) {
        val base = hinge(52f, 0.85f, -0.17f)
        val (a, b) = bentRow(base, 0.29f, 0.04f, v(0.6, 0.2, -1), v(0.7, 0.6, -1))
        prop(Gear.barbell())
        rep(a, b, toEnd = 0.9f, back = 1.5f, holdEnd = 0.9f)
    }

    fun remadaCurvadaSupinada() = motion(View.DESTAQUE) {
        val base = hinge(42f, 0.87f, -0.15f)
        val (a, b) = bentRow(base, 0.2f, -0.04f, v(0.2, 0.2, -1), v(0.25, 0.6, -1))
        prop(Gear.barbell())
        rep(a, b, toEnd = 0.9f, back = 1.5f, holdEnd = 0.9f)
    }

    /** Pendlay: tronco quase paralelo, cada repetição sai da barra parada no chão. */
    fun remadaPendlay() = motion(View.DESTAQUE) {
        val base0 = hinge(78f, 0.78f, -0.26f, footX = 0.15f, neck = -30f)
        val sh0 = shoulder(base0.copy(shrugL = 0.2f, shrugR = 0.2f, protractL = 0.6f, protractR = 0.6f))
        val floor = v(0.3, 0.225, sh0.z)
        val base = dropTo(base0.copy(shrugL = 0.2f, shrugR = 0.2f, protractL = 0.6f, protractR = 0.6f), floor).copy(shrugL = 0f, shrugR = 0f, protractL = 0f, protractR = 0f)
        val start = base.copy(shrugL = 0.2f, shrugR = 0.2f, protractL = 0.6f, protractR = 0.6f).both(arm = ikAt(floor, v(0.6, 0.2, -1), V3.DOWN))
        val topP = base.copy(shrugL = -0.1f, shrugR = -0.1f, protractL = -0.9f, protractR = -0.9f, flex = -4f)
        val top = topP.both(arm = ikAt(torsoPoint(topP, 0.3f, 0.2f, 0.17f), v(0.7, 0.4, -1), V3.DOWN))
        prop(Gear.barbell())
        key(start, hold = 0.6f, move = 0.5f, effort = 0.2f, ease = br.com.rumoaos5km.motion.Ease.OUT)
        key(top, hold = 0.15f, move = 1.0f, effort = 1f)
    }

    fun remadaCurvadaHalteres() = motion(View.LADO) {
        val base = hinge(45f, 0.86f, -0.15f)
        val (a, b) = bentRow(base, 0.2f, -0.06f, v(0.3, 0.2, -1), v(0.35, 0.6, -1), grip = V3.FWD, out = 0.05f)
        val bb = b.both(arm = ikAt(torsoPoint(b, 0.24f, -0.06f, 0.03f), v(0.35, 0.6, -1), V3.DOWN, V3.FWD))
        prop(Gear.dumbbells())
        rep(a, bb, toEnd = 0.9f, back = 1.5f, holdEnd = 0.9f)
    }

    /** Smith: a barra corre num trilho vertical (mãos sobem e descem em linha reta). */
    fun remadaCurvadaSmith() = motion(View.DESTAQUE) {
        val base = hinge(45f, 0.86f, -0.2f)
        val (_, b) = bentRow(base, 0.3f, 0.03f, v(0.6, 0.2, -1), v(0.7, 0.6, -1))
        val hTop = (b.armL as br.com.rumoaos5km.motion.Ik).target
        val a0 = base.copy(shrugL = 0.2f, shrugR = 0.2f, protractL = 0.6f, protractR = 0.6f)
        val sh = shoulder(a0)
        val dz = hTop.z - sh.z
        val hb = v(hTop.x, sh.y - sqrt(0.6f * 0.6f - dz * dz - (hTop.x - sh.x) * (hTop.x - sh.x)), hTop.z)
        val a = a0.both(arm = ikAt(hb, v(0.6, 0.2, -1), V3.DOWN))
        val railZ = hTop.z
        prop(
            static(
                Rod(v(-0.75, 0, railZ), v(-0.75, 1.85, railZ), 0.025f, Palette.METAL),
                Rod(v(0.75, 0, railZ), v(0.75, 1.85, railZ), 0.025f, Palette.METAL),
                box(v(-0.85, 0, railZ - 0.15f), v(-0.65, 1.95, railZ - 0.08f), Palette.FRAME),
                box(v(0.65, 0, railZ - 0.15f), v(0.85, 1.95, railZ - 0.08f), Palette.FRAME),
                box(v(-0.85, 1.85, railZ - 0.15f), v(0.85, 1.95, railZ - 0.08f), Palette.FRAME),
            ),
            Prop { s ->
                val y = (s.hand(Side.L).y + s.hand(Side.R).y) / 2
                Gear.bar(v(0, y, railZ), V3.LEFT, 1.5f, 1, 0.2f) + listOf(
                    box(v(-0.8, y - 0.04f, railZ - 0.04f), v(-0.7, y + 0.04f, railZ + 0.04f), Palette.DARK_METAL),
                    box(v(0.7, y - 0.04f, railZ - 0.04f), v(0.8, y + 0.04f, railZ + 0.04f), Palette.DARK_METAL),
                )
            },
        )
        rep(a, b, toEnd = 0.9f, back = 1.5f, holdEnd = 0.9f)
    }

    /** Gorila: kettlebells no chão entre os pés afastados; puxa um enquanto o outro fica apoiado; alterna. */
    fun remadaGorila() = motion(View.DESTAQUE) {
        val base0 = Pose(root = v(0, 0.74, -0.12), pitch = 62f, neckFlex = -24f)
            .both(leg = foot(0.33, 0.06, pole = v(0.6, 0, 1), end = v(0.4, 0, 1)))
        val shG = shoulder(base0.copy(shrugL = 0.1f, shrugR = 0.1f, protractL = 0.4f, protractR = 0.4f))
        val floorL = v(0.13, 0.26, shG.z)
        val base = dropTo(base0.copy(shrugL = 0.1f, shrugR = 0.1f, protractL = 0.4f, protractR = 0.4f), floorL).copy(shrugL = 0f, shrugR = 0f, protractL = 0f, protractR = 0f)
        val arm0 = ikAt(floorL, v(0.5, 0.3, -1), V3.DOWN, V3.FWD)
        val neutral = base.copy(shrugL = 0.1f, shrugR = 0.1f, protractL = 0.4f, protractR = 0.4f).both(arm = arm0)
        // Direita puxa: ombro direito retrai, tronco gira um pouco para a direita.
        val pullP = base.copy(twist = -10f, protractR = -0.9f, protractL = 0.5f, shrugL = 0.1f, shrugR = -0.1f)
        val hR = torsoPoint(pullP, -0.2f, -0.02f, 0.05f)
        val pull = pullP.both(arm = arm0).side(Side.R, arm = ik(-hR.x, hR.y, hR.z, pole = v(0.3, 0.7, -1), end = V3.DOWN, grip = V3.FWD))
        prop(Gear.kettlebell(Side.L, Side.R))
        alternate(neutral, pull, toA = 0.9f, back = 1.3f, holdA = 0.5f)
    }

    /** T-bar (cavalinho): barra presa na landmine atrás, entre as pernas, triângulo sob a ponta carregada. */
    fun remadaCavalinho() = motion(View.LADO) {
        val base = Pose(root = v(0, 0.8, -0.18), pitch = 50f, neckFlex = -18f)
            .both(leg = foot(0.2, 0.0, pole = v(0.35, 0, 1), end = v(0.25, 0, 1)))
        val a0 = base.copy(shrugL = 0.2f, shrugR = 0.2f, protractL = 0.6f, protractR = 0.6f)
        val ha = hangBelow(a0, dx = -0.12f)
        val a = a0.both(arm = ikAt(ha, v(0.3, 0.2, -1), V3.DOWN, V3.FWD))
        val b0 = base.copy(shrugL = -0.1f, shrugR = -0.1f, protractL = -0.9f, protractR = -0.9f, flex = -4f)
        val hb = torsoPoint(b0, 0.07f, 0.12f, 0.17f)
        val b = b0.both(arm = ikAt(v(0.07f, hb.y, ha.z), v(0.3, 0.6, -1), V3.DOWN, V3.FWD))
        val pivot = v(0, 0.06, -1.25)
        prop(
            static(sphere(pivot, 0.06f, Palette.DARK_METAL), box(v(-0.12, 0, -1.37), v(0.12, 0.03, -1.13), Palette.FRAME)),
            Prop { s ->
                val m = (s.hand(Side.L) + s.hand(Side.R)) * 0.5f
                val barPt = m + v(0, 0.05, 0)
                val d = (barPt - pivot).norm()
                val tip = barPt + d * 0.45f
                listOf(
                    Rod(pivot, tip, 0.016f, Palette.METAL),
                    disc(barPt + d * 0.26f, d, 0.2f, 0.05f, Palette.PLATE_RIM),
                    disc(barPt + d * 0.32f, d, 0.16f, 0.04f, Palette.PLATE),
                    Rod(s.hand(Side.L), s.hand(Side.R), 0.014f, Palette.DARK_METAL),
                    Rod(m, barPt, 0.012f, Palette.DARK_METAL),
                )
            },
        )
        rep(a, b, toEnd = 0.9f, back = 1.5f, holdEnd = 0.9f)
    }

    /** Meadows: de lado para a ponta da barra (landmine à direita), base escalonada, antebraço esquerdo na coxa. */
    fun remadaMeadows() = motion(View.DESTAQUE) {
        val base = Pose(root = v(0, 0.82, -0.05), pitch = 48f, roll = -4f, twist = -6f, neckFlex = -18f)
            .side(Side.L, leg = foot(0.17, 0.42, pole = v(0.3, 0, 1), end = v(0.2, 0, 1)))
            .side(Side.R, leg = foot(0.14, -0.38, pole = v(0.3, 0, 1), end = v(0.3, 0, 1)))
        // Antebraço esquerdo apoiado na coxa da frente.
        fun leftOnThigh(p: Pose): Pose {
            val sk = Rig.solve(p)
            val l = sk.leg(Side.L)
            val t = lerp3(l.root, l.mid, 0.75f) + v(-0.02, 0.1, 0.02)
            return p.side(Side.L, arm = ik(t.x, t.y, t.z, pole = v(0.6, 0.2, -0.4), end = v(-0.3, -0.4, 1)))
        }
        val a0 = base.copy(shrugR = 0.3f, protractR = 0.7f)
        val ha = hangBelow(a0.mirrored()).let { v(-it.x, it.y, it.z) }
        val a = leftOnThigh(a0.side(Side.R, arm = ik(-ha.x, ha.y, ha.z, pole = v(0.5, 0.2, -1), end = V3.DOWN)))
        val b0 = base.copy(twist = -16f, shrugR = 0.1f, protractR = -1f)
        val hb = torsoPoint(b0, -0.26f, 0.22f, 0.12f)
        val b = leftOnThigh(b0.side(Side.R, arm = ik(-hb.x, hb.y, hb.z, pole = v(0.4, 1, -0.6), end = V3.DOWN)))
        val pivot = v(-1.55, 0.06, ha.z)
        prop(
            static(sphere(pivot, 0.06f, Palette.DARK_METAL), box(v(-1.67, 0, ha.z - 0.12f), v(-1.43, 0.03, ha.z + 0.12f), Palette.FRAME)),
            Prop { s ->
                val h = s.hand(Side.R)
                val d = (h - pivot).norm()
                listOf(
                    Rod(pivot, h + d * 0.05f, 0.016f, Palette.METAL),
                    disc(h - d * 0.12f, d, 0.225f, 0.05f, Palette.PLATE_RIM),
                    disc(h - d * 0.18f, d, 0.18f, 0.04f, Palette.PLATE),
                    Rod(h - d * 0.09f, h - d * 0.07f, 0.03f, Palette.DARK_METAL),
                )
            },
        )
        rep(a, b, toEnd = 0.9f, back = 1.5f, holdEnd = 0.8f)
    }

    /** Rack pull: barra apoiada nos pinos logo acima dos joelhos; estende o quadril até ficar ereto. */
    fun rackPull() = motion(View.DESTAQUE) {
        val legs = foot(0.13, 0.0, pole = v(0.2, 0, 1), end = v(0.15, 0, 1))
        val topP = Pose(root = v(0, Body.HIP_Y - 0.01f, 0), shrugL = -0.1f, shrugR = -0.1f, protractL = -0.6f, protractR = -0.6f).both(leg = legs)
        val ht = hangBelow(topP, dx = 0.08f, dz = 0.1f)
        val top = topP.both(arm = ikAt(ht, v(0.4, 0, -1), V3.DOWN))
        val botP = Pose(root = v(0, 0.84, -0.2), pitch = 42f, neckFlex = -14f, shrugL = 0.2f, shrugR = 0.2f, protractL = 0.3f, protractR = 0.3f).both(leg = legs)
        val hb0 = hangBelow(botP, dx = 0.08f)
        val hb = v(hb0.x, hb0.y, maxOf(hb0.z, 0.1f))
        val bottom = botP.both(arm = ikAt(hb, v(0.4, 0, -1), V3.DOWN))
        val pinY = hb.y - 0.03f
        prop(
            static(
                box(v(-0.6, 0, hb.z - 0.06f), v(-0.5, pinY - 0.02f, hb.z + 0.06f), Palette.FRAME),
                box(v(0.5, 0, hb.z - 0.06f), v(0.6, pinY - 0.02f, hb.z + 0.06f), Palette.FRAME),
                Rod(v(-0.6, pinY - 0.02f, hb.z - 0.12f), v(-0.6, pinY - 0.02f, hb.z + 0.12f), 0.015f, Palette.DARK_METAL),
                Rod(v(0.6, pinY - 0.02f, hb.z - 0.12f), v(0.6, pinY - 0.02f, hb.z + 0.12f), 0.015f, Palette.DARK_METAL),
                box(v(-0.7, 0, -0.3), v(-0.4, 0.03, 0.5), Palette.FRAME),
                box(v(0.4, 0, -0.3), v(0.7, 0.03, 0.5), Palette.FRAME),
            ),
            Gear.barbell(),
        )
        repDown(top, bottom, down = 1.6f, up = 1.2f, holdTop = 0.7f, holdBottom = 0.4f)
    }


    // =====================================================================================
    // Remadas e elevações com apoio no banco
    // =====================================================================================

    /** Serrote: joelho e mão esquerdos no banco, tronco paralelo ao chão, rema com a direita. */
    fun remadaSerrote() = motion(View.DESTAQUE) {
        val bh = 0.43f
        val base = Pose(root = v(0, 0.92, -0.2), pitch = 84f, neckFlex = -10f)
            .side(Side.L, leg = ik(0.09, bh + 0.07f, -0.62, pole = v(0, -1, 0.3), end = v(0, -0.25, -1)))
            .side(Side.R, leg = foot(0.27, -0.2, pole = v(0.3, 0, 1), end = v(0.2, 0, 1)))
            .side(Side.L, arm = ik(0.19, bh + 0.03f, 0.36, pole = v(0.3, 0, -1), end = V3.FWD))
        val a0 = base.copy(shrugR = 0.4f, protractR = 0.8f, twist = 4f)
        val ha = hangBelow(a0.mirrored()).let { v(-it.x, it.y, it.z) }
        val a = a0.side(Side.R, arm = ik(-ha.x, ha.y, ha.z, pole = v(0.3, 0.2, -1), end = V3.DOWN, grip = V3.FWD))
        val b0 = base.copy(twist = -8f, shrugR = 0f, protractR = -1f)
        val hb = torsoPoint(b0, -0.23f, -0.02f, 0.1f)
        val b = b0.side(Side.R, arm = ik(-hb.x, hb.y, hb.z, pole = v(0.2, 1, -0.5), end = V3.DOWN, grip = V3.FWD))
        prop(Gear.flatBench(v(0.1, 0, -0.1), length = 1.25f, h = bh), Gear.dumbbells(Side.R))
        rep(a, b, toEnd = 1.0f, back = 1.5f, holdEnd = 0.8f)
    }

    /** Kroc: mão esquerda no banco, pés afastados, tronco ~30° do chão; puxada forte com leve impulso. */
    fun remadaKroc() = motion(View.DESTAQUE) {
        val base = Pose(root = v(0, 0.84, -0.18), pitch = 58f, neckFlex = -16f)
            .side(Side.L, leg = foot(0.24, 0.12, pole = v(0.3, 0, 1), end = v(0.25, 0, 1)))
            .side(Side.R, leg = foot(0.2, -0.32, pole = v(0.3, 0, 1), end = v(0.35, 0, 1)))
        val shK = shoulder(base)
        val lh = v(0.22f, shK.y - 0.5f, shK.z + 0.22f)
        val bh = lh.y - 0.03f
        fun leftHand(p: Pose) = p.side(Side.L, arm = ik(lh.x, lh.y, lh.z, pole = v(0.4, 0, -1), end = V3.FWD))
        val a0 = base.copy(shrugR = 0.4f, protractR = 0.8f, twist = 8f)
        val ha = hangBelow(a0.mirrored()).let { v(-it.x, it.y, it.z) }
        val a = leftHand(a0.side(Side.R, arm = ik(-ha.x, ha.y, ha.z, pole = v(0.3, 0.2, -1), end = V3.DOWN, grip = V3.FWD)))
        val b0 = base.copy(pitch = 52f, twist = -14f, shrugR = 0f, protractR = -1f, root = v(0, 0.85, -0.18))
        val hb = torsoPoint(b0, -0.23f, -0.02f, 0.1f)
        val b = leftHand(b0.side(Side.R, arm = ik(-hb.x, hb.y, hb.z, pole = v(0.2, 1, -0.5), end = V3.DOWN, grip = V3.FWD)))
        prop(Gear.flatBench(v(0.2, 0, lh.z + 0.45f), length = 1.2f, h = bh), Gear.dumbbells(Side.R, size = 1.25f))
        rep(a, b, toEnd = 0.6f, back = 1.0f, holdEnd = 0.15f, holdStart = 0.15f)
    }

    /** Banco com estofado inclinado [deg]° (peito apoiado), extremo baixo em [low]. */
    private const val PAD_DEG = 35f
    private val padLow = v(0, 0.72, -0.1)
    private val padDir = v(0, kotlin.math.sin(br.com.rumoaos5km.motion.rad(PAD_DEG)), kotlin.math.cos(br.com.rumoaos5km.motion.rad(PAD_DEG)))
    private val padNormal = v(0, kotlin.math.cos(br.com.rumoaos5km.motion.rad(PAD_DEG)), -kotlin.math.sin(br.com.rumoaos5km.motion.rad(PAD_DEG)))

    private fun chestPadBench(len: Float = 0.72f): StaticProp {
        val c = padLow + padDir * (len / 2)
        val top = padLow + padDir * len
        return static(
            tiltedBox(c, v(0.15, 0.04, len / 2), -PAD_DEG, Palette.PAD),
            Rod(padLow - padNormal * 0.04f + padDir * 0.1f, v(0, 0.03, padLow.z + 0.05f), 0.03f, Palette.FRAME),
            Rod(top - padNormal * 0.04f - padDir * 0.12f, v(0, 0.03, top.z - 0.05f), 0.03f, Palette.FRAME),
            box(v(-0.22, 0, padLow.z - 0.05f), v(0.22, 0.04, top.z + 0.05f), Palette.FRAME),
        )
    }

    /** Deitado de bruços no estofado inclinado, pés no chão atrás. */
    private fun proneIncline(neck: Float = -12f): Pose {
        val root = padLow + padNormal * 0.17f + padDir * 0.02f
        return Pose(root = root, pitch = 90f - PAD_DEG, neckFlex = neck)
            .both(leg = foot(0.13, padLow.z - 0.32f, pole = v(0.2, 0, 1), end = v(0.15, -0.2, 1)))
    }

    fun remadaApoiadaInclinado() = motion(View.LADO) {
        val base = proneIncline()
        val a0 = base.copy(shrugL = 0.3f, shrugR = 0.3f, protractL = 0.8f, protractR = 0.8f)
        val ha = hangBelow(a0, dx = 0.03f)
        val a = a0.both(arm = ikAt(ha, v(0.3, 0.2, -1), V3.DOWN, V3.FWD))
        val b0 = base.copy(shrugL = 0f, shrugR = 0f, protractL = -1f, protractR = -1f)
        val sb = shoulder(b0)
        val hb = v(sb.x + 0.06f, sb.y - 0.26f, sb.z - 0.2f)
        val b = b0.both(arm = ikAt(hb, v(0.4, 1, -0.6), V3.DOWN, V3.FWD))
        prop(chestPadBench(), Gear.dumbbells())
        rep(a, b, toEnd = 1.0f, back = 1.5f, holdEnd = 0.9f)
    }

    /** Elevação em Y: braços sobem à frente e para fora até alinhar com o tronco, polegares para cima. */
    fun elevacaoY() = motion(View.DESTAQUE) {
        val base = proneIncline(neck = -8f)
        val down = base.copy(shrugL = 0.2f, shrugR = 0.2f, protractL = 0.5f, protractR = 0.5f)
            .both(arm = fk(D.dir(57, 8), 8f, grip = V3.FWD))
        val up = base.copy(shrugL = 0.1f, shrugR = 0.1f, protractL = -0.5f, protractR = -0.5f)
            .both(arm = fk(D.dir(158, 36), 6f, grip = V3.UP))
        prop(chestPadBench(), Gear.dumbbells(size = 0.7f))
        rep(down, up, toEnd = 1.1f, back = 1.6f, holdEnd = 0.5f)
    }

    /** Encolhimento deitado no inclinado: braços pendurados, escápulas se juntam e sobem um pouco. */
    fun encolhimentoInclinado() = motion(View.LADO) {
        val base = proneIncline(neck = -10f)
        val arm = fk(D.dir(57, 6), 4f, grip = V3.FWD)
        val down = base.copy(shrugL = -0.1f, shrugR = -0.1f, protractL = 0.9f, protractR = 0.9f).both(arm = arm)
        val up = base.copy(shrugL = 0.6f, shrugR = 0.6f, protractL = -1f, protractR = -1f).both(arm = arm)
        prop(chestPadBench(), Gear.dumbbells())
        rep(down, up, toEnd = 0.8f, back = 1.3f, holdEnd = 1.0f)
    }

    /** Seal row: deitado de bruços num banco alto, puxa a barra até tocar embaixo do banco. */
    fun sealRow() = motion(View.DESTAQUE) {
        val bh = 0.92f
        val base = Pose(root = v(0, bh + 0.11f, -0.25), pitch = 90f, neckFlex = -18f)
            .both(leg = fk(D.dir(2, 0), 4f, end = v(0, -1, -0.5)))
        val a0 = base.copy(shrugL = 0.4f, shrugR = 0.4f, protractL = 0.8f, protractR = 0.8f)
        val ha = hangBelow(a0, dx = 0.12f)
        val a = a0.both(arm = ikAt(ha, v(0.6, 0.2, -1), V3.DOWN))
        val b0 = base.copy(shrugL = 0f, shrugR = 0f, protractL = -1f, protractR = -1f)
        val hb = v(ha.x, bh - 0.12f, ha.z - 0.05f)
        val b = b0.both(arm = ikAt(hb, v(0.7, 1, -0.5), V3.DOWN))
        prop(
            static(
                box(v(-0.14, bh - 0.08f, -1.15), v(0.14, bh, 0.12), Palette.PAD),
                box(v(-0.05, 0, -1.0), v(0.05, bh - 0.08f, -0.9), Palette.FRAME),
                box(v(-0.05, 0, -0.05), v(0.05, bh - 0.08f, 0.05), Palette.FRAME),
                box(v(-0.25, 0, -1.0), v(0.25, 0.04, -0.9), Palette.FRAME),
                box(v(-0.25, 0, -0.05), v(0.25, 0.04, 0.05), Palette.FRAME),
            ),
            Gear.barbell(plates = 1),
        )
        rep(a, b, toEnd = 0.9f, back = 1.5f, holdEnd = 0.6f)
    }


    // =====================================================================================
    // Puxadas (polia alta) e pulldowns
    // =====================================================================================

    private const val SEAT_Y = 0.46f

    /** Sentado no puxador: coxas presas sob o rolo, pés no chão. */
    private fun latSeated(lean: Float = -10f) = Pose(root = v(0, SEAT_Y + 0.09f, 0), pitch = lean, neckFlex = -4f)
        .both(leg = foot(0.14, 0.47, pole = v(0.2, 0.3, 1), end = v(0.1, 0, 1)))

    /** Estrutura do puxador alto: torre à frente, braço até a roldana sobre as mãos, banco e rolo das coxas. */
    private fun latMachine(pulley: V3, withSeat: Boolean = true): StaticProp {
        val out = mutableListOf<Shape>(
            Rod(v(-0.32, 0, 0.9), v(-0.32, 2.45, 0.9), 0.03f, Palette.FRAME),
            Rod(v(0.32, 0, 0.9), v(0.32, 2.45, 0.9), 0.03f, Palette.FRAME),
            Rod(v(-0.32, 2.45, 0.9), v(0.32, 2.45, 0.9), 0.03f, Palette.FRAME),
            Rod(v(0, 2.45, 0.9), v(pulley.x, 2.42, pulley.z), 0.03f, Palette.FRAME),
            sphere(v(0, 2.45, 0.9), 0.045f, Palette.DARK_METAL),
            box(v(-0.14, 0.04, 0.84), v(0.14, 0.5, 0.96), Palette.PLATE),
            Rod(v(-0.1, 0.5, 0.9), v(-0.1, 2.45, 0.9), 0.008f, Palette.DARK_METAL),
            Rod(v(0.1, 0.5, 0.9), v(0.1, 2.45, 0.9), 0.008f, Palette.DARK_METAL),
            Cable(v(0, 0.5, 0.9), v(0, 2.45, 0.9)),
            sphere(v(pulley.x, 2.35, pulley.z), 0.05f, Palette.DARK_METAL),
            box(v(-0.4, 0, -0.25), v(0.4, 0.04, 1.05), Palette.FRAME),
        )
        if (withSeat) {
            out += box(v(-0.2, SEAT_Y - 0.08f, -0.2), v(0.2, SEAT_Y, 0.2), Palette.PAD)
            out += box(v(-0.04, 0.04, -0.04), v(0.04, SEAT_Y - 0.08f, 0.04), Palette.FRAME)
            out += capsule(v(-0.25, 0.78, 0.33), v(0.25, 0.78, 0.33), 0.06f, Palette.PAD, extra = 0f)
            out += Rod(v(0, 0.78, 0.36), v(0, 0.78, 0.82), 0.025f, Palette.FRAME)
        }
        return static(out)
    }

    /** Barra do puxador entre as mãos (mais longa que a pegada, pontas caídas) + cabo até a roldana. */
    private fun latBar(pulley: V3, extra: Float = 0.16f) = Prop { s ->
        val a = s.hand(Side.L); val b = s.hand(Side.R)
        val m = (a + b) * 0.5f
        val ax = (a - b).norm()
        val ea = a + ax * extra; val eb = b - ax * extra
        listOf(
            Cable(v(pulley.x, 2.35, pulley.z), m + v(0, 0.02, 0)),
            Rod(a, ea, 0.014f, Palette.METAL),
            Rod(b, eb, 0.014f, Palette.METAL),
            Rod(a, b, 0.014f, Palette.METAL),
            Rod(ea, ea + v(0, -0.06, 0), 0.014f, Palette.METAL),
            Rod(eb, eb + v(0, -0.06, 0), 0.014f, Palette.METAL),
        )
    }

    /** Ponto na frente do peito (a partir da base do pescoço): [down] para baixo, [out] para a frente. */
    private fun chestPoint(p: Pose, x: Float, down: Float, out: Float): V3 {
        val sk = Rig.solve(p)
        return sk.neck + sk.chestRot.apply(v(x, -down, out))
    }

    /** Puxada genérica: braços estendidos acima → mãos na parte alta do peito. */
    private fun pulldownPair(hw: Float, pole1: V3, grip: V3? = null, down: Float = 0.12f, out: Float = 0.2f, lean: Float = -12f): Pair<Pose, Pose> {
        val base = latSeated(lean)
        val a0 = base.copy(pitch = -6f, shrugL = 1f, shrugR = 1f, neckFlex = -10f)
        val sh = shoulder(a0)
        val dx = hw - sh.x
        val dz = 0.1f
        val ha = v(hw, sh.y + sqrt(0.6f * 0.6f - dx * dx - dz * dz), sh.z + dz)
        val a = a0.both(arm = ikAt(ha, v(1, -0.3, 0.1), V3.UP, grip))
        val b0 = base.copy(flex = -8f, shrugL = -0.7f, shrugR = -0.7f, protractL = -0.8f, protractR = -0.8f, neckFlex = -8f)
        val hb = chestPoint(b0, hw, down, out)
        val b = b0.both(arm = ikAt(hb, pole1, V3.UP, grip))
        return a to b
    }

    fun puxadaAberta() = motion(View.DESTAQUE) {
        val (a, b) = pulldownPair(0.42f, v(0.8, -1, -0.4), down = 0.16f)
        val pulley = v(0, 2.35, (a.armL as br.com.rumoaos5km.motion.Ik).target.z)
        prop(latMachine(pulley), latBar(pulley, 0.2f))
        rep(a, b, toEnd = 1.0f, back = 1.6f, holdEnd = 0.4f)
    }

    fun puxadaSupinada() = motion(View.DESTAQUE) {
        val (a, b) = pulldownPair(0.2f, v(0.2, -1, 0.2), down = 0.14f, out = 0.22f)
        val pulley = v(0, 2.35, (a.armL as br.com.rumoaos5km.motion.Ik).target.z)
        prop(latMachine(pulley), latBar(pulley, 0.4f))
        rep(a, b, toEnd = 1.0f, back = 1.6f, holdEnd = 0.4f)
    }

    fun puxadaTriangulo() = motion(View.LADO) {
        val (a, b) = pulldownPair(0.06f, v(0.3, -1, -0.2), grip = V3.FWD, down = 0.16f, out = 0.22f, lean = -16f)
        val pulley = v(0, 2.35, (a.armL as br.com.rumoaos5km.motion.Ik).target.z)
        val tri = Prop { s ->
            val l = s.hand(Side.L); val r = s.hand(Side.R)
            val m = (l + r) * 0.5f
            val up = (v(pulley.x, 2.35, pulley.z) - m).norm()
            val apex = m + up * 0.16f
            listOf(
                Cable(v(pulley.x, 2.35, pulley.z), apex),
                Rod(l + v(0, 0, -0.06), l + v(0, 0, 0.06), 0.014f, Palette.METAL),
                Rod(r + v(0, 0, -0.06), r + v(0, 0, 0.06), 0.014f, Palette.METAL),
                Rod(l, apex, 0.012f, Palette.METAL),
                Rod(r, apex, 0.012f, Palette.METAL),
            )
        }
        prop(latMachine(pulley), tri)
        rep(a, b, toEnd = 1.0f, back = 1.6f, holdEnd = 0.4f)
    }

    fun puxadaNeutraAberta() = motion(View.DESTAQUE) {
        val (a, b) = pulldownPair(0.3f, v(0.5, -1, 0.1), grip = V3.FWD, down = 0.02f, out = 0.14f)
        val pulley = v(0, 2.35, (a.armL as br.com.rumoaos5km.motion.Ik).target.z)
        val bar = Prop { s ->
            val l = s.hand(Side.L); val r = s.hand(Side.R)
            val m = (l + r) * 0.5f
            val ax = (l - r).norm()
            val top = 0.09f
            listOf(
                Cable(v(pulley.x, 2.35, pulley.z), m + v(0, top, 0)),
                Rod(l + v(0, top, 0) + ax * 0.12f, r + v(0, top, 0) - ax * 0.12f, 0.014f, Palette.METAL),
                Rod(l + v(0, 0, -0.07), l + v(0, 0, 0.07), 0.014f, Palette.METAL),
                Rod(r + v(0, 0, -0.07), r + v(0, 0, 0.07), 0.014f, Palette.METAL),
                Rod(l + v(0, 0, -0.07), l + v(0, top, 0), 0.01f, Palette.METAL),
                Rod(l + v(0, 0, 0.07), l + v(0, top, 0), 0.01f, Palette.METAL),
                Rod(r + v(0, 0, -0.07), r + v(0, top, 0), 0.01f, Palette.METAL),
                Rod(r + v(0, 0, 0.07), r + v(0, top, 0), 0.01f, Palette.METAL),
            )
        }
        prop(latMachine(pulley), bar)
        rep(a, b, toEnd = 1.0f, back = 1.6f, holdEnd = 0.4f)
    }

    /** Unilateral: braço direito estendido acima puxa o cotovelo para baixo até a mão ao lado do peito. */
    fun puxadaUnilateral() = motion(View.DESTAQUE) {
        val base = latSeated(-6f)
        val restL = fk(D.dir(20, 10), 70f, bendTo = v(-0.3, 0, 1))
        val a0 = base.copy(side = 10f, shrugR = 1f, protractR = 0.2f, neckFlex = -8f).both(arm = restL)
        val shR = shoulder(a0, Side.R)
        val ha = v(shR.x - 0.08f, shR.y + 0.58f, shR.z + 0.1f)
        val a = a0.side(Side.R, arm = ik(-ha.x, ha.y, ha.z, pole = v(1, -0.3, 0.1), end = V3.UP, grip = V3.FWD))
        val b0 = base.copy(side = -4f, shrugR = -0.6f, protractR = -0.8f, neckFlex = -6f).both(arm = restL)
        val hb = chestPoint(b0, -0.22f, 0.1f, 0.12f)
        val b = b0.side(Side.R, arm = ik(-hb.x, hb.y, hb.z, pole = v(0.4, -1, -0.4), end = V3.UP, grip = v(0.6, 0, 1)))
        val pulley = v(ha.x, 2.35, ha.z)
        prop(
            latMachine(pulley),
            Prop { s -> listOf(Cable(v(pulley.x, 2.35, pulley.z), s.hand(Side.R) + v(0, 0.05, 0)), sphere(s.hand(Side.R) + v(0, 0.05, 0), 0.025f, Palette.DARK_METAL)) },
        )
        rep(a, b, toEnd = 1.0f, back = 1.6f, holdEnd = 0.4f)
    }

    /** Pulldown articulado: pegadas presas a alavancas que descem em arco. */
    fun pulldownArticulado() = motion(View.DESTAQUE) {
        val base = latSeated(-8f)
        val a0 = base.copy(pitch = -4f, shrugL = 1f, shrugR = 1f, neckFlex = -8f)
        val sh = shoulder(a0)
        val ha = v(0.4, sh.y + 0.52f, sh.z + 0.22f)
        val a = a0.both(arm = ikAt(ha, v(1, -0.3, 0), V3.UP, v(0.3, 0, 1)))
        val b0 = base.copy(flex = -6f, shrugL = -0.7f, shrugR = -0.7f, protractL = -0.8f, protractR = -0.8f)
        val sb = shoulder(b0)
        val hb = v(0.33, sb.y + 0.02f, sb.z + 0.08f)
        val b = b0.both(arm = ikAt(hb, v(0.6, -1, -0.5), V3.UP, v(0.3, 0, 1)))
        val pl = v(0.42, 1.55, -0.55)
        val pr = v(-0.42, 1.55, -0.55)
        prop(
            static(
                box(v(-0.2, SEAT_Y - 0.08f, -0.2), v(0.2, SEAT_Y, 0.2), Palette.PAD),
                box(v(-0.04, 0.04, -0.04), v(0.04, SEAT_Y - 0.08f, 0.04), Palette.FRAME),
                capsule(v(-0.25, 0.78, 0.33), v(0.25, 0.78, 0.33), 0.06f, Palette.PAD, extra = 0f),
                Rod(v(0, 0.78, 0.36), v(0, 0.78, 0.7), 0.025f, Palette.FRAME),
                box(v(-0.06, 0, 0.66), v(0.06, 0.82, 0.76), Palette.FRAME),
                box(v(-0.55, 0, -0.65), v(-0.45, 1.6, -0.5), Palette.FRAME),
                box(v(0.45, 0, -0.65), v(0.55, 1.6, -0.5), Palette.FRAME),
                box(v(-0.55, 0, -0.65), v(0.55, 0.04, 0.76), Palette.FRAME),
                box(v(-0.3, 0.04, -0.75), v(-0.1, 0.5, -0.6), Palette.PLATE),
                box(v(0.1, 0.04, -0.75), v(0.3, 0.5, -0.6), Palette.PLATE),
            ),
            Prop { s ->
                val l = s.hand(Side.L); val r = s.hand(Side.R)
                listOf(
                    sphere(pl, 0.05f, Palette.DARK_METAL), sphere(pr, 0.05f, Palette.DARK_METAL),
                    Rod(pl, l + v(0, 0.08, 0), 0.03f, Palette.FRAME), Rod(pr, r + v(0, 0.08, 0), 0.03f, Palette.FRAME),
                    Rod(l + v(0, 0.08, 0), l + v(0, -0.05, 0), 0.016f, Palette.METAL),
                    Rod(r + v(0, 0.08, 0), r + v(0, -0.05, 0), 0.016f, Palette.METAL),
                )
            },
        )
        rep(a, b, toEnd = 1.0f, back = 1.6f, holdEnd = 0.4f)
    }

    /** Em pé de frente para a polia alta: braços quase estendidos descem em arco da cabeça até as coxas. */
    fun pulldownBracosEstendidos() = motion(View.LADO) {
        val legs = foot(0.13, -0.05, pole = v(0.2, 0, 1), end = v(0.15, 0, 1))
        val base = Pose(root = v(0, 0.93, -0.12), pitch = 22f, neckFlex = -10f).both(leg = legs)
        val a = base.copy(shrugL = 0.8f, shrugR = 0.8f).both(arm = fk(D.dir(165, 12), 14f, bendTo = V3.FWD, end = null))
        val b = base.copy(shrugL = -0.4f, shrugR = -0.4f, protractL = -0.3f, protractR = -0.3f)
            .both(arm = fk(D.dir(14, 12), 14f, bendTo = V3.FWD))
        val anchor = v(0, 2.15, 0.95)
        prop(Gear.cable(anchor, toMiddle = true, handle = "barra", column = false), weightTower(anchor))
        rep(a, b, toEnd = 1.1f, back = 1.6f, holdEnd = 0.5f)
    }

    /** Pullover com corda: tronco inclinado, braços estendidos à frente → mãos ao lado do quadril. */
    fun pulloverCorda() = motion(View.LADO) {
        val legs = foot(0.15, -0.05, pole = v(0.3, 0, 1), end = v(0.15, 0, 1))
        val base = Pose(root = v(0, 0.88, -0.2), pitch = 42f, neckFlex = -14f).both(leg = legs)
        val a = base.copy(shrugL = 0.7f, shrugR = 0.7f).both(arm = fk(D.dir(172, 4), 12f, grip = V3.FWD))
        val b = base.copy(shrugL = -0.3f, shrugR = -0.3f, protractL = -0.4f, protractR = -0.4f)
            .both(arm = fk(D.dir(10, 26), 10f, grip = V3.FWD))
        val anchor = v(0, 2.15, 1.05)
        prop(Gear.cable(anchor, toMiddle = true, handle = "corda", column = false), weightTower(anchor))
        rep(a, b, toEnd = 1.1f, back = 1.6f, holdEnd = 0.6f)
    }

    /** Torre de polia vazada (duas colunas finas, pilha de anilhas embaixo) logo atrás da roldana [anchor]. */
    private fun weightTower(anchor: V3): StaticProp {
        val z = anchor.z + 0.12f
        val top = maxOf(anchor.y + 0.15f, 1.0f)
        return static(
            Rod(v(anchor.x - 0.3f, 0, z), v(anchor.x - 0.3f, top, z), 0.03f, Palette.FRAME),
            Rod(v(anchor.x + 0.3f, 0, z), v(anchor.x + 0.3f, top, z), 0.03f, Palette.FRAME),
            Rod(v(anchor.x - 0.3f, top, z), v(anchor.x + 0.3f, top, z), 0.03f, Palette.FRAME),
            Rod(v(anchor.x, top, z), anchor, 0.025f, Palette.FRAME),
            box(v(anchor.x - 0.14f, 0.04, z - 0.06f), v(anchor.x + 0.14f, 0.5, z + 0.06f), Palette.PLATE),
            Cable(v(anchor.x, 0.5, z), v(anchor.x, top, z)),
            box(v(anchor.x - 0.4f, 0, z - 0.25f), v(anchor.x + 0.4f, 0.04, z + 0.2f), Palette.FRAME),
        )
    }


    // =====================================================================================
    // Remadas na polia baixa, máquinas e peso corporal
    // =====================================================================================

    /** Bissecção: acha x em [lo, hi] com f(x) = 0 (f muda de sinal). */
    private fun solve(lo0: Float, hi0: Float, f: (Float) -> Float): Float {
        var lo = lo0; var hi = hi0
        val flo = f(lo)
        repeat(40) {
            val m = (lo + hi) / 2
            if ((f(m) > 0) == (flo > 0)) lo = m else hi = m
        }
        return (lo + hi) / 2
    }

    private val rowAnchor = v(0, 0.5, 1.18)

    /** Sentado na remada baixa: banco comprido, pés na plataforma à frente. */
    private fun cableRowSeated(pitch: Float) = Pose(root = v(0, 0.5, 0), pitch = pitch, neckFlex = -2f)
        .both(leg = ik(0.14, 0.4, 0.8, pole = v(0.2, 1, 0.2), end = v(0.1, 1, 0.35)))

    private fun cableRowStation() = static(
        box(v(-0.16, 0.34, -0.55), v(0.16, 0.41, 0.45), Palette.PAD),
        box(v(-0.05, 0, -0.45), v(0.05, 0.34, -0.35), Palette.FRAME),
        box(v(-0.05, 0, 0.25), v(0.05, 0.34, 0.35), Palette.FRAME),
        box(v(-0.3, 0, -0.55), v(0.3, 0.04, 1.3), Palette.FRAME),
        tiltedBox(v(0, 0.36, 0.9), v(0.28, 0.22, 0.02), -18f, Palette.DARK_METAL),
        Rod(v(0, 0.04, 0.95), v(0, 0.5, 1.12), 0.025f, Palette.FRAME),
    )

    /** Remada baixa genérica (início: tronco ereto, braços estendidos; fim: mãos no abdômen). */
    private fun cableRowPair(hw: Float, up: Float, pole1: V3, grip: V3? = null, out: Float = 0.17f): Pair<Pose, Pose> {
        val a0 = cableRowSeated(6f).copy(shrugL = 0.2f, shrugR = 0.2f, protractL = 1f, protractR = 1f)
        val sh = shoulder(a0)
        val d = (rowAnchor + v(hw, 0, 0) - sh).norm()
        val ha = sh + d * 0.6f
        val a = a0.both(arm = ikAt(ha, v(0.6, -1, -0.2), d, grip))
        val b0 = cableRowSeated(-6f).copy(flex = -6f, shrugL = -0.1f, shrugR = -0.1f, protractL = -1f, protractR = -1f)
        val hb = torsoPoint(b0, hw, up, out)
        val b = b0.both(arm = ikAt(hb, pole1, v(0, -0.1, 1), grip))
        return a to b
    }

    fun remadaBaixaTriangulo() = motion(View.LADO) {
        val (a, b) = cableRowPair(0.06f, 0.06f, v(0.2, -0.3, -1), grip = V3.UP)
        val tri = Prop { s ->
            val l = s.hand(Side.L); val r = s.hand(Side.R)
            val m = (l + r) * 0.5f
            val apex = m + (rowAnchor - m).norm() * 0.15f
            listOf(
                Cable(rowAnchor, apex),
                Rod(l + v(0, -0.06, 0), l + v(0, 0.06, 0), 0.014f, Palette.METAL),
                Rod(r + v(0, -0.06, 0), r + v(0, 0.06, 0), 0.014f, Palette.METAL),
                Rod(l, apex, 0.012f, Palette.METAL), Rod(r, apex, 0.012f, Palette.METAL),
            )
        }
        prop(cableRowStation(), weightTower(rowAnchor), tri)
        rep(a, b, toEnd = 1.0f, back = 1.6f, holdEnd = 0.9f)
    }

    fun remadaBaixaAberta() = motion(View.DESTAQUE) {
        val (a, b) = cableRowPair(0.33f, 0.26f, v(1, 0.2, -0.6), out = 0.2f)
        prop(cableRowStation(), weightTower(rowAnchor), latBar(rowAnchor.copy(y = 2.35f), 0.12f).let { _ ->
            Prop { s ->
                val l = s.hand(Side.L); val r = s.hand(Side.R)
                val ax = (l - r).norm()
                listOf(Cable(rowAnchor, (l + r) * 0.5f), Rod(l + ax * 0.12f, r - ax * 0.12f, 0.014f, Palette.METAL))
            }
        })
        rep(a, b, toEnd = 1.0f, back = 1.6f, holdEnd = 0.9f)
    }

    fun remadaBaixaUnilateral() = motion(View.DESTAQUE) {
        val (a2, b2) = cableRowPair(0.12f, 0.04f, v(0.2, -0.2, -1), grip = V3.UP)
        val restL = fk(D.dir(25, 15), 60f, bendTo = v(-0.2, 0, 1))
        val a = a2.copy(twist = -12f, protractL = 0f, shrugL = 0f).both(arm = restL)
            .let { p ->
                val sh = shoulder(p, Side.R)
                val anc = rowAnchor + v(-0.1, 0, 0)
                val d = (anc - sh).norm()
                val h = sh + d * 0.6f
                p.copy(protractR = 1f).side(Side.R, arm = ik(-h.x, h.y, h.z, pole = v(0.6, -1, -0.2), end = v(-d.x, d.y, d.z), grip = V3.UP))
            }
        val b = b2.copy(twist = 10f, protractL = 0f, shrugL = 0f).both(arm = restL)
            .let { p ->
                val h = torsoPoint(p, -0.2f, 0.02f, 0.1f)
                p.side(Side.R, arm = ik(-h.x, h.y, h.z, pole = v(0.1, -0.2, -1), end = V3.FWD, grip = V3.UP))
            }
        val anc = rowAnchor + v(-0.1, 0, 0)
        prop(cableRowStation(), weightTower(rowAnchor), Prop { s -> listOf(Cable(anc, s.hand(Side.R)), sphere(s.hand(Side.R), 0.03f, Palette.DARK_METAL)) })
        rep(a, b, toEnd = 1.0f, back = 1.6f, holdEnd = 0.8f)
    }

    /** Em pé, base escalonada (esquerda à frente), polia na altura do peito; rema com a direita. */
    fun remadaPoliaEmPe() = motion(View.DESTAQUE) {
        val anchor = v(-0.2, 1.25, 1.25)
        val base = Pose(root = v(0, 0.9, 0), pitch = 8f, neckFlex = -2f)
            .side(Side.L, leg = foot(0.13, 0.3, pole = v(0.2, 0, 1), end = v(0.1, 0, 1)))
            .side(Side.R, leg = foot(0.13, -0.32, pole = v(0.2, 0, 1), end = v(0.25, 0, 1)))
            .side(Side.L, arm = fk(D.dir(30, 40), 85f, bendTo = v(-0.6, 0, 0.5)))
        val a0 = base.copy(twist = 14f, protractR = 1f, shrugR = 0.2f)
        val sh = shoulder(a0, Side.R)
        val d = (anchor - sh).norm()
        val ha = sh + d * 0.6f
        val a = a0.side(Side.R, arm = ik(-ha.x, ha.y, ha.z, pole = v(0.5, -1, -0.2), end = v(-d.x, d.y, d.z), grip = V3.UP))
        val b0 = base.copy(twist = -10f, protractR = -1f, shrugR = -0.1f, pitch = 4f)
        val hb = torsoPoint(b0, -0.22f, 0.12f, 0.08f)
        val b = b0.side(Side.R, arm = ik(-hb.x, hb.y, hb.z, pole = v(0.1, -0.2, -1), end = V3.FWD, grip = V3.UP))
        prop(weightTower(anchor), Prop { s -> listOf(Cable(anchor, s.hand(Side.R)), sphere(s.hand(Side.R), 0.03f, Palette.DARK_METAL)) })
        rep(a, b, toEnd = 1.0f, back = 1.6f, holdEnd = 0.8f)
    }

    /** Máquina de remada articulada: sentado, peito no apoio, pegadas presas a alavancas que giram no alto. */
    private fun rowMachine(sides: List<Side>, unilateral: Boolean) = run {
        val seat = Pose(root = v(0, 0.58, -0.05), pitch = 6f, neckFlex = 0f)
            .both(leg = foot(0.16, 0.3, pole = v(0.3, 0.2, 1), end = v(0.15, 0, 1)))
        val restL = fk(D.dir(10, 20), 10f)
        fun withArms(p: Pose, start: Boolean): Pose {
            var q = p
            for (sd in Side.entries) {
                val working = sd in sides
                if (!working) { q = q.side(sd, arm = restL); continue }
                val pp = if (sd == Side.L) q else q.mirrored()
                val h = if (start) {
                    val sh = shoulder(pp)
                    v(0.2f, sh.y - 0.12f, sh.z + 0.58f)
                } else {
                    val sh = shoulder(pp)
                    v(0.24f, sh.y - 0.16f, sh.z + 0.14f)
                }
                q = q.side(sd, arm = ik(h.x, h.y, h.z, pole = if (start) v(0.7, -1, -0.2) else v(0.3, -0.2, -1), end = V3.FWD, grip = V3.UP))
            }
            return q
        }
        val prot = if (unilateral) 0f else 1f
        val a = withArms(seat.copy(protractL = prot, protractR = 1f, shrugR = 0.2f, shrugL = 0.2f, twist = if (unilateral) 8f else 0f), true)
        val b = withArms(seat.copy(protractL = if (unilateral) 0f else -1f, protractR = -1f, flex = -6f, twist = if (unilateral) -8f else 0f), false)
        a to b
    }

    private fun rowMachineProps(seat: Pose): List<Prop> {
        val sk = Rig.solve(seat)
        val chest = sk.neck + sk.chestRot.apply(v(0, -0.2, 0.17))
        val pivots = mapOf(Side.L to v(0.24, 1.75, 0.38), Side.R to v(-0.24, 1.75, 0.38))
        return listOf(
            static(
                box(v(-0.2, 0.42, -0.25), v(0.2, 0.5, 0.15), Palette.PAD),
                box(v(-0.04, 0.04, -0.1), v(0.04, 0.42, -0.02), Palette.FRAME),
                Box(v(0, chest.y, chest.z + 0.06f), Rot.I, v(0.17f, 0.17f, 0.05f), Palette.PAD),
                box(v(-0.04, 0.04, chest.z + 0.11f), v(0.04, chest.y, chest.z + 0.17f), Palette.FRAME),
                box(v(-0.45, 0, 0.75), v(-0.35, 1.85, 0.85), Palette.FRAME),
                box(v(0.35, 0, 0.75), v(0.45, 1.85, 0.85), Palette.FRAME),
                box(v(-0.45, 1.78, 0.3), v(0.45, 1.86, 0.85), Palette.FRAME),
                box(v(-0.5, 0, -0.3), v(0.5, 0.04, 0.9), Palette.FRAME),
            ),
            Prop { s ->
                Side.entries.flatMap { sd ->
                    val h = s.hand(sd)
                    val pv = pivots.getValue(sd)
                    listOf(
                        sphere(pv, 0.05f, Palette.DARK_METAL),
                        Rod(pv, h + v(0, 0.09, 0), 0.028f, Palette.FRAME),
                        Rod(h + v(0, 0.09, 0), h + v(0, -0.06, 0), 0.016f, Palette.METAL),
                        disc(pv + v(sd.sign * 0.08f, 0, 0), V3.LEFT, 0.11f, 0.03f, Palette.PLATE_RIM, seeThrough = false),
                    )
                }
            },
        )
    }

    fun remadaMaquina() = motion(View.DESTAQUE) {
        val (a, b) = rowMachine(listOf(Side.L, Side.R), false)
        rowMachineProps(a).forEach { prop(it) }
        rep(a, b, toEnd = 1.0f, back = 1.6f, holdEnd = 0.9f)
    }

    fun remadaMaquinaUnilateral() = motion(View.DESTAQUE) {
        val (a0, b0) = rowMachine(listOf(Side.R), true)
        // Pegada esquerda fica parada na frente (alavanca solta); mão esquerda apoiada na lateral do apoio.
        rowMachineProps(a0).let { list ->
            prop(list[0])
            prop(Prop { s ->
                val h = s.hand(Side.R)
                val pv = v(-0.24, 1.75, 0.38)
                val pl = v(0.24, 1.75, 0.38)
                val restHandle = v(0.2, 1.06, 0.55)
                listOf(
                    sphere(pv, 0.05f, Palette.DARK_METAL), sphere(pl, 0.05f, Palette.DARK_METAL),
                    Rod(pv, h + v(0, 0.09, 0), 0.028f, Palette.FRAME),
                    Rod(h + v(0, 0.09, 0), h + v(0, -0.06, 0), 0.016f, Palette.METAL),
                    Rod(pl, restHandle + v(0, 0.09, 0), 0.028f, Palette.FRAME),
                    Rod(restHandle + v(0, 0.09, 0), restHandle + v(0, -0.06, 0), 0.016f, Palette.METAL),
                )
            })
        }
        rep(a0, b0, toEnd = 1.0f, back = 1.6f, holdEnd = 0.8f)
    }

    /** Corpo reto apoiado nos calcanhares em [ankleZ], inclinado [deg] graus do chão, cabeça para -z (de costas). */
    private fun supineLine(deg: Float, ankleZ: Float): Pose {
        val r = br.com.rumoaos5km.motion.rad(deg)
        val dir = v(0, kotlin.math.sin(r), -kotlin.math.cos(r))
        val root = v(0, Body.ANKLE_Y, ankleZ) + dir * (Body.THIGH + Body.SHIN)
        return Pose(root = root, pitch = -(90f - deg), neckFlex = 10f).both(leg = fk(V3.DOWN, 0f, end = V3.FWD))
    }

    /** Remada australiana: barra do Smith/rack na altura da cintura; peito sobe até a barra. */
    fun remadaInvertida() = motion(View.LADO) {
        val by = 1.1f
        val hw = 0.3f
        // Topo: peito na barra.
        val topDeg = solve(15f, 60f) { d -> chestPoint(supineLine(d, 0f), 0f, 0.13f, 0.14f).y - (by - 0.03f) }
        val zA = -chestPoint(supineLine(topDeg, 0f), 0f, 0.13f, 0.14f).z
        // Base: braços estendidos.
        val botDeg = solve(2f, topDeg) { d ->
            val sh = shoulder(supineLine(d, zA))
            (v(hw, by - Body.GRIP, 0f) - sh).len() - (Body.UPPER_ARM + Body.FOREARM - 0.01f)
        }
        val arm = { pole: V3 -> ik(hw, by, 0, pole = pole, end = V3.UP) }
        val bottom = supineLine(botDeg, zA).copy(shrugL = 0.5f, shrugR = 0.5f, protractL = 0.8f, protractR = 0.8f).both(arm = arm(v(0.8, -0.3, 0.3)))
        val top = supineLine(topDeg, zA).copy(protractL = -1f, protractR = -1f, neckFlex = 14f).both(arm = arm(v(0.6, -0.6, 0.6)))
        prop(
            static(
                Rod(v(-0.8, by, 0), v(0.8, by, 0), 0.016f, Palette.METAL),
                Rod(v(-0.75, 0, -0.05), v(-0.75, by + 0.15f, -0.05), 0.022f, Palette.FRAME),
                Rod(v(0.75, 0, -0.05), v(0.75, by + 0.15f, -0.05), 0.022f, Palette.FRAME),
                box(v(-0.85, 0, -0.3), v(-0.65, 0.04, 0.25), Palette.FRAME),
                box(v(0.65, 0, -0.3), v(0.85, 0.04, 0.25), Palette.FRAME),
                box(v(-0.79, by - 0.05f, -0.07), v(-0.71, by - 0.016f, 0.04), Palette.DARK_METAL),
                box(v(0.71, by - 0.05f, -0.07), v(0.79, by - 0.016f, 0.04), Palette.DARK_METAL),
            ),
        )
        rep(bottom, top, toEnd = 1.0f, back = 1.5f, holdEnd = 0.6f)
    }

    /** TRX: inclinado para trás com o corpo reto, pés à frente; puxa o peito até as mãos (pegada neutra). */
    fun remadaTrx() = motion(View.LADO) {
        fun lean(deg: Float): Pose {
            val r = br.com.rumoaos5km.motion.rad(deg)
            val dir = v(0, kotlin.math.cos(r), -kotlin.math.sin(r))
            val root = v(0, Body.ANKLE_Y, 0.0) + dir * (Body.THIGH + Body.SHIN)
            return Pose(root = root, pitch = -deg, neckFlex = 6f).both(leg = fk(V3.DOWN, 0f, end = v(0, 0.5, 1)))
        }
        val topDeg = 28f
        val topP = lean(topDeg).copy(protractL = -1f, protractR = -1f)
        val hTop = chestPoint(topP, 0.2f, 0.16f, 0.12f)
        val anchor = v(0, 2.45, hTop.z + 0.75f)
        val strap = (anchor - hTop).len()
        val botDeg = solve(topDeg, 70f) { d ->
            (anchor - shoulder(lean(d))).len() - (strap + 0.6f)
        }
        val botP = lean(botDeg).copy(protractL = 0.8f, protractR = 0.8f, shrugL = 0.3f, shrugR = 0.3f)
        val sh = shoulder(botP)
        val dB = (anchor - sh).norm()
        val hBot = sh + dB * 0.6f
        val bottom = botP.both(arm = ikAt(hBot, v(0.6, -1, -0.2), dB, V3.UP))
        val top = topP.both(arm = ikAt(hTop, v(0.3, -0.4, -1), v(0, 0.3, 1).norm(), V3.UP))
        prop(
            static(sphere(anchor, 0.04f, Palette.DARK_METAL), box(v(-0.3, 2.45, anchor.z - 0.05f), v(0.3, 2.5, anchor.z + 0.05f), Palette.FRAME)),
            Prop { s ->
                listOf(Side.L, Side.R).flatMap { sd ->
                    val h = s.hand(sd)
                    listOf(Cable(anchor, h, 3.2f, 0xFF2A2F33.toInt()), Rod(h + v(0, -0.06, 0), h + v(0, 0.06, 0), 0.018f, 0xFF2A2F33.toInt()))
                }
            },
        )
        rep(bottom, top, toEnd = 1.0f, back = 1.5f, holdEnd = 0.6f)
    }


    // =====================================================================================
    // Encolhimentos
    // =====================================================================================

    private val standLegs = foot(0.13, 0.0, pole = v(0.2, 0, 1), end = v(0.12, 0, 1))

    /** Em pé, braços estendidos (FK: a carga sobe junto com os ombros). */
    private fun shrugPair(arm: Limb, back: Float = 0f, armR: Limb? = null): Pair<Pose, Pose> {
        val base = Pose(root = v(0, Body.HIP_Y - 0.01f, 0), neckFlex = 2f).both(arm = arm, leg = standLegs)
            .let { if (armR != null) it.side(Side.R, arm = armR) else it }
        val down = base.copy(shrugL = -0.7f, shrugR = -0.7f, protractL = 0.15f, protractR = 0.15f)
        val up = base.copy(shrugL = 1f, shrugR = 1f, protractL = -back, protractR = -back, neckFlex = 0f)
        return down to up
    }

    fun encolhimentoBarra() = motion(View.FRENTE) {
        val (a, b) = shrugPair(fk(D.dir(12, 28), 3f, end = V3.DOWN))
        prop(Gear.barbell())
        rep(a, b, toEnd = 0.7f, back = 1.3f, holdEnd = 1.0f)
    }

    fun encolhimentoHalteres() = motion(View.FRENTE) {
        val (a, b) = shrugPair(fk(D.dir(5, 85), 3f, end = V3.DOWN, grip = V3.FWD))
        prop(Gear.dumbbells())
        rep(a, b, toEnd = 0.7f, back = 1.3f, holdEnd = 1.0f)
    }

    fun encolhimentoKettlebell() = motion(View.FRENTE) {
        val (a, b) = shrugPair(fk(D.dir(6, 85), 3f, end = V3.DOWN, grip = V3.FWD))
        prop(Gear.kettlebell(Side.L, Side.R))
        rep(a, b, toEnd = 0.7f, back = 1.3f, holdEnd = 1.0f)
    }

    /** Smith: barra presa ao trilho vertical, à frente das coxas. */
    fun encolhimentoSmith() = motion(View.DESTAQUE) {
        val (a, b) = shrugPair(fk(D.dir(12, 26), 3f, end = V3.DOWN))
        val z = Rig.solve(a).hand(Side.L).z
        prop(
            static(
                Rod(v(-0.75, 0, z), v(-0.75, 1.85, z), 0.025f, Palette.METAL),
                Rod(v(0.75, 0, z), v(0.75, 1.85, z), 0.025f, Palette.METAL),
                box(v(-0.85, 0, z - 0.15f), v(-0.65, 1.95, z - 0.08f), Palette.FRAME),
                box(v(0.65, 0, z - 0.15f), v(0.85, 1.95, z - 0.08f), Palette.FRAME),
                box(v(-0.85, 1.85, z - 0.15f), v(0.85, 1.95, z - 0.08f), Palette.FRAME),
            ),
            Prop { s ->
                val h = (s.hand(Side.L) + s.hand(Side.R)) * 0.5f
                Gear.bar(v(0, h.y, z), V3.LEFT, 1.5f, 1, 0.2f) + listOf(
                    box(v(-0.8, h.y - 0.04f, z - 0.04f), v(-0.7, h.y + 0.04f, z + 0.04f), Palette.DARK_METAL),
                    box(v(0.7, h.y - 0.04f, z - 0.04f), v(0.8, h.y + 0.04f, z + 0.04f), Palette.DARK_METAL),
                )
            },
        )
        rep(a, b, toEnd = 0.7f, back = 1.3f, holdEnd = 1.0f)
    }

    /** Barra atrás do corpo (retirada do rack às costas); ombros sobem e vão levemente para trás. */
    fun encolhimentoBarraAtras() = motion(View.TRAS) {
        val (a, b) = shrugPair(fk(D.dir(17, 160), 3f, end = V3.DOWN), back = 0.6f)
        val hz = Rig.solve(a).hand(Side.L).z
        val hy = Rig.solve(a).hand(Side.L).y
        prop(
            static(
                Rod(v(-0.6, 0, hz - 0.45f), v(-0.6, 1.6, hz - 0.45f), 0.03f, Palette.FRAME),
                Rod(v(0.6, 0, hz - 0.45f), v(0.6, 1.6, hz - 0.45f), 0.03f, Palette.FRAME),
                box(v(-0.63, hy + 0.04f, hz - 0.45f), v(-0.57, hy + 0.08f, hz - 0.3f), Palette.DARK_METAL),
                box(v(0.57, hy + 0.04f, hz - 0.45f), v(0.63, hy + 0.08f, hz - 0.3f), Palette.DARK_METAL),
                box(v(-0.7, 0, hz - 0.6f), v(-0.5, 0.04, hz - 0.3f), Palette.FRAME),
                box(v(0.5, 0, hz - 0.6f), v(0.7, 0.04, hz - 0.3f), Palette.FRAME),
            ),
            Gear.barbell(),
        )
        rep(a, b, toEnd = 0.7f, back = 1.3f, holdEnd = 1.0f)
    }

    /** Barra hexagonal: pegada neutra nas alças laterais, armação em volta do atleta. */
    fun encolhimentoHexagonal() = motion(View.DESTAQUE) {
        val (a, b) = shrugPair(fk(D.dir(6, 90), 3f, end = V3.DOWN, grip = V3.FWD))
        prop(Prop { s ->
            val l = s.hand(Side.L); val r = s.hand(Side.R)
            val y = (l.y + r.y) / 2
            val zc = (l.z + r.z) / 2
            val pts = listOf(v(0.42, y, zc - 0.3f), v(0.42, y, zc + 0.3f), v(0.15, y, zc + 0.48f), v(-0.15, y, zc + 0.48f), v(-0.42, y, zc + 0.3f), v(-0.42, y, zc - 0.3f), v(-0.15, y, zc - 0.48f), v(0.15, y, zc - 0.48f))
            val out = mutableListOf<Shape>()
            for (i in pts.indices) out += Rod(pts[i], pts[(i + 1) % pts.size], 0.016f, Palette.METAL)
            out += Rod(v(l.x, y, zc - 0.3f), v(l.x, y, zc + 0.3f), 0.016f, Palette.METAL)
            out += Rod(v(r.x, y, zc - 0.3f), v(r.x, y, zc + 0.3f), 0.016f, Palette.METAL)
            out += Rod(v(0.42, y, zc), v(0.75, y, zc), 0.016f, Palette.METAL)
            out += Rod(v(-0.42, y, zc), v(-0.75, y, zc), 0.016f, Palette.METAL)
            out += disc(v(0.62, y, zc), V3.LEFT, 0.225f, 0.05f, Palette.PLATE_RIM)
            out += disc(v(-0.62, y, zc), V3.LEFT, 0.225f, 0.05f, Palette.PLATE_RIM)
            out
        })
        rep(a, b, toEnd = 0.7f, back = 1.3f, holdEnd = 1.0f)
    }

    /** Crossover com as polias embaixo, um pegador em cada mão ao lado do corpo. */
    fun encolhimentoPolia() = motion(View.FRENTE) {
        val (a, b) = shrugPair(fk(D.dir(9, 88), 3f, end = V3.DOWN, grip = V3.FWD))
        val al = v(0.85, 0.15, 0.0)
        val ar = v(-0.85, 0.15, 0.0)
        prop(
            static(
                box(v(0.85, 0, -0.12), v(1.0, 2.2, 0.12), Palette.FRAME),
                box(v(-1.0, 0, -0.12), v(-0.85, 2.2, 0.12), Palette.FRAME),
                box(v(-1.0, 2.15, -0.12), v(1.0, 2.25, 0.12), Palette.FRAME),
                sphere(al, 0.05f, Palette.DARK_METAL), sphere(ar, 0.05f, Palette.DARK_METAL),
            ),
            Prop { s ->
                listOf(
                    Cable(al, s.hand(Side.L)), Cable(ar, s.hand(Side.R)),
                    Rod(s.hand(Side.L) + v(0, 0, -0.06), s.hand(Side.L) + v(0, 0, 0.06), 0.016f, Palette.METAL),
                    Rod(s.hand(Side.R) + v(0, 0, -0.06), s.hand(Side.R) + v(0, 0, 0.06), 0.016f, Palette.METAL),
                )
            },
        )
        rep(a, b, toEnd = 0.7f, back = 1.3f, holdEnd = 1.0f)
    }

    /** Unilateral: halter na direita; mão esquerda apoiada num suporte firme ao lado. */
    fun encolhimentoUnilateral() = motion(View.FRENTE) {
        val post = v(0.62, 1.05, 0.0)
        val left = ik(post.x - 0.03f, post.y, post.z, pole = v(0.3, -0.5, -1), end = v(1, 0, 0.2))
        val base = Pose(root = v(0, Body.HIP_Y - 0.01f, 0), neckFlex = 2f)
            .both(leg = standLegs)
            .side(Side.L, arm = left)
            .side(Side.R, arm = fk(D.dir(5, 85), 3f, end = V3.DOWN, grip = V3.FWD))
        val down = base.copy(shrugR = -0.7f, shrugL = 0f, protractR = 0.15f)
        val up = base.copy(shrugR = 1f, shrugL = 0f, protractR = 0f)
        prop(
            static(
                box(v(0.6, 0, -0.04), v(0.68, 1.3, 0.04), Palette.FRAME),
                box(v(0.56, 0, -0.25), v(0.86, 0.04, 0.25), Palette.FRAME),
            ),
            Gear.dumbbells(Side.R),
        )
        rep(down, up, toEnd = 0.7f, back = 1.3f, holdEnd = 1.0f)
    }


    // =====================================================================================
    // Ginástica: muscle-up, skin the cat, front/back lever
    // =====================================================================================

    /** Altura das argolas (pegada). */
    private const val RY = 2.4f
    private const val RING_X = 0.27f

    /**
     * Pendura o corpo pela mão esquerda em [hand], com o braço esticado ([reach] até a pegada) formando
     * [alpha] graus com a vertical (positivo = ombro vai para +z em relação à mão).
     */
    private fun hangArc(p: Pose, hand: V3, alpha: Float, reach: Float = 0.615f): Pose {
        val sk = Rig.solve(p.copy(root = V3.ZERO))
        val off = sk.arm(Side.L).root
        val dx = hand.x - off.x
        val ryz = sqrt((reach * reach - dx * dx).coerceAtLeast(0.01f))
        val a = br.com.rumoaos5km.motion.rad(alpha)
        val sh = v(off.x, hand.y - ryz * kotlin.math.cos(a), hand.z + ryz * kotlin.math.sin(a))
        return p.copy(root = sh - off)
    }

    /** Argolas: tiras do teto até cada mão, com o aro em volta da pegada. */
    private fun rings(top: Float = 3.05f) = Prop { s ->
        val out = mutableListOf<Shape>()
        for (sd in Side.entries) {
            val h = s.hand(sd)
            val anchor = v(sd.sign * RING_X, top, 0f)
            val up = (anchor - h).norm()
            val c = h + up * 0.05f
            val side = (up cross V3.LEFT).let { if (it.len() < 0.1f) V3.FWD else it.norm() }
            val n = 12
            for (i in 0 until n) {
                val a0 = 2 * Math.PI.toFloat() * i / n
                val a1 = 2 * Math.PI.toFloat() * (i + 1) / n
                val p0 = c + up * (0.09f * kotlin.math.cos(a0)) + side * (0.09f * kotlin.math.sin(a0))
                val p1 = c + up * (0.09f * kotlin.math.cos(a1)) + side * (0.09f * kotlin.math.sin(a1))
                out += Rod(p0, p1, 0.012f, Palette.WOOD)
            }
            out += Cable(c + up * 0.09f, anchor, 3f, 0xFF2A2F33.toInt())
        }
        out += Rod(v(-0.6, top, 0), v(0.6, top, 0), 0.03f, Palette.FRAME)
        out
    }

    /** Sequência de poses com tempos iguais (arco suave), ida e volta. */
    private fun MotionBuilder.arcThere(poses: List<Pose>, each: Float, effortFrom: Float, effortTo: Float) {
        poses.forEachIndexed { i, p ->
            val e = effortFrom + (effortTo - effortFrom) * i / (poses.size - 1).coerceAtLeast(1)
            key(p, hold = 0f, move = each, effort = e, ease = br.com.rumoaos5km.motion.Ease.LINEAR)
        }
    }

    private val tuckLegs = fk(D.dir(140, 0), 145f)
    private val advTuckLegs = fk(D.dir(95, 0), 105f)
    private val straddleLegs = fk(D.dir(4, 38), 0f, end = v(0.3, 0, 1))
    private val straightLegs = fk(D.dir(0, 3), 0f, end = v(0, 0, 1))

    /** Barra (ou argolas) segurada por mãos em x = ±[hx], altura [hy], z = 0. */
    private fun leverArms(hx: Float, hy: Float) = ik(hx, hy, 0, pole = v(0.8, -0.2, 0), end = null)

    /**
     * Entra no front lever a partir do pendurado (corpo gira até a horizontal de barriga para cima) e sustenta.
     */
    private fun frontLeverMotion(legs: Limb, flex: Float, hipFlex: Boolean = false) = motion(View.LADO) {
        val hx = 0.27f
        val hand = v(hx, BY, 0)
        val arms = leverArms(hx, BY)
        val hang = hangArc(Pose(shrugL = 0.5f, shrugR = 0.5f, neckFlex = -4f).both(arm = arms, leg = hangLegs), hand, 0f)
        val steps = listOf(0f, 0.25f, 0.5f, 0.75f, 1f)
        val poses = steps.map { t ->
            val pitch = -90f * t
            val alpha = -32f * t
            val l = if (t == 0f) hangLegs else legs
            hangArc(
                Pose(pitch = pitch, flex = flex * t, neckFlex = -4f - 6f * t, shrugL = 0.5f - 1.3f * t, shrugR = 0.5f - 1.3f * t, protractL = -0.5f * t, protractR = -0.5f * t)
                    .both(arm = arms, leg = l),
                hand, alpha,
            )
        }
        prop(pullFrame())
        key(hang, hold = 0.6f, move = 0.35f, effort = 0.2f)
        poses.drop(1).dropLast(1).forEachIndexed { i, p -> key(p, hold = 0f, move = 0.35f, effort = 0.4f + 0.2f * i, ease = br.com.rumoaos5km.motion.Ease.LINEAR) }
        key(poses.last(), hold = 3.0f, move = 1.4f, effort = 1f)
    }

    fun tuckFrontLever() = frontLeverMotion(tuckLegs, 22f)
    fun frontLeverAdvTuck() = frontLeverMotion(advTuckLegs, 0f)
    fun frontLeverStraddle() = frontLeverMotion(straddleLegs, 0f).let { it }
    fun frontLever() = frontLeverMotion(straightLegs, 0f)

    /** Rotação de corpo nas argolas (ângulo da bacia) com o ombro sob a mão. */
    private fun ringRot(pitch: Float, alpha: Float, legs: Limb, flex: Float = 0f, shrug: Float = 0.3f): Pose {
        val hand = v(RING_X, RY, 0)
        return hangArc(
            Pose(pitch = pitch, flex = flex, neckFlex = -6f, shrugL = shrug, shrugR = shrug).both(arm = leverArms(RING_X, RY), leg = legs),
            hand, alpha, reach = 0.6f,
        )
    }

    /** Skin the cat: grupa, passa as pernas entre os braços, gira até o pendurado alemão e volta. */
    fun skinTheCat() = motion(View.LADO) {
        val seq = listOf(
            ringRot(0f, 0f, hangLegs),
            ringRot(-15f, 0f, tuckLegs, flex = 20f),
            ringRot(-70f, -8f, tuckLegs, flex = 30f),
            ringRot(-125f, -4f, tuckLegs, flex = 30f),
            ringRot(-180f, 0f, tuckLegs, flex = 25f),
            ringRot(-230f, 6f, fk(D.dir(150, 0), 120f), flex = 15f, shrug = 0.6f),
            ringRot(-275f, 8f, fk(D.dir(110, 0), 60f), flex = 0f, shrug = 0.8f),
        )
        prop(rings())
        key(seq[0], hold = 0.5f, move = 0.6f, effort = 0.2f)
        for (i in 1 until seq.size - 1) key(seq[i], hold = 0f, move = 0.6f, effort = 0.6f, ease = br.com.rumoaos5km.motion.Ease.LINEAR)
        key(seq.last(), hold = 1.2f, move = 0.6f, effort = 1f)
        for (i in seq.size - 2 downTo 1) key(seq[i], hold = 0f, move = 0.6f, effort = 0.7f, ease = br.com.rumoaos5km.motion.Ease.LINEAR)
    }

    /** Back lever: skin the cat até de cabeça para baixo, desce até o corpo ficar horizontal de barriga para baixo e sustenta. */
    private fun backLeverMotion(legs: Limb, flex: Float) = motion(View.LADO) {
        val seq = listOf(
            ringRot(0f, 0f, hangLegs),
            ringRot(-20f, 0f, tuckLegs, flex = 20f),
            ringRot(-80f, -8f, tuckLegs, flex = 30f),
            ringRot(-135f, -4f, tuckLegs, flex = 25f),
            ringRot(-180f, 0f, tuckLegs, flex = 15f),
            ringRot(-180f, 0f, legs, flex = flex),
            ringRot(-225f, 25f, legs, flex = flex, shrug = 0.1f),
            ringRot(-270f, 58f, legs, flex = flex, shrug = -0.2f),
        )
        prop(rings())
        key(seq[0], hold = 0.5f, move = 0.6f, effort = 0.2f)
        for (i in 1 until seq.size - 1) key(seq[i], hold = if (i == 5) 0.3f else 0f, move = 0.6f, effort = 0.6f, ease = br.com.rumoaos5km.motion.Ease.LINEAR)
        key(seq.last(), hold = 3.0f, move = 0.7f, effort = 1f)
        for (i in seq.size - 2 downTo 1) key(seq[i], hold = 0f, move = 0.6f, effort = 0.6f, ease = br.com.rumoaos5km.motion.Ease.LINEAR)
    }

    fun backLever() = backLeverMotion(fk(D.dir(0, 2), 0f, end = v(0, 0, 1)), 0f)
    fun tuckBackLever() = backLeverMotion(tuckLegs, 18f)

    /**
     * Muscle-up: pendurado → puxada explosiva (barra ao quadril) → tronco passa por cima → apoio com braços
     * estendidos → volta controlada.
     */
    private fun muscleUpKeys(hx: Float, hy: Float, ringsMode: Boolean): List<Pair<Pose, Float>> {
        val hand = v(hx, hy, 0)
        fun arm(pole: V3, end: V3?, z: Float = 0f, x: Float = hx) = ik(x, hy, z, pole = pole, end = end)
        val hang = hangFit(Pose(root = v(0, 1.2, 0), shrugL = 0.6f, shrugR = 0.6f, neckFlex = -4f).both(arm = arm(v(0.9, -0.3, 0.1), V3.UP), leg = fk(D.dir(8, 180), 15f)), hand)
        // Puxada alta: corpo atrás da barra, inclinado para trás, barra na altura do umbigo/costelas.
        val pullBase = Pose(pitch = -24f, flex = -4f, neckFlex = -6f, shrugL = -0.8f, shrugR = -0.8f, protractL = -0.6f, protractR = -0.6f)
            .both(arm = arm(v(0.4, -1, -0.6), V3.UP), leg = fk(D.dir(28, 0), 25f))
        val pull = run {
            val sk = Rig.solve(pullBase.copy(root = V3.ZERO))
            val rib = sk.neck + sk.chestRot.apply(v(0, -0.3, 0.14))
            pullBase.copy(root = v(0, hy - 0.02f, -0.06f) - rib)
        }
        // Transição: ombros chegam sobre a barra, tronco inclinado à frente, cotovelos bem dobrados apontando para trás.
        val transBase = Pose(pitch = 32f, flex = 12f, neckFlex = -10f, shrugL = 0.3f, shrugR = 0.3f, protractL = 0.4f, protractR = 0.4f)
            .both(arm = arm(v(0.3, 0.6, -1), V3.FWD, x = if (ringsMode) hx - 0.04f else hx), leg = fk(D.dir(20, 0), 30f))
        val trans = run {
            val sk = Rig.solve(transBase.copy(root = V3.ZERO))
            val sh = sk.arm(Side.L).root
            transBase.copy(root = v(0, hy + 0.06f, 0.06f) - v(0, sh.y, sh.z))
        }
        // Apoio: braços estendidos, barra no quadril.
        val supBase = Pose(pitch = 12f, neckFlex = -6f, shrugL = -0.6f, shrugR = -0.6f, protractL = 0.1f, protractR = 0.1f)
            .both(arm = arm(v(0.2, 0.2, -1), V3.FWD, x = if (ringsMode) hx - 0.04f else hx), leg = fk(D.dir(12, 0), 10f))
        val sup = run {
            val sk = Rig.solve(supBase.copy(root = V3.ZERO))
            val sh = sk.arm(Side.L).root
            val reach = Body.UPPER_ARM + Body.FOREARM - 0.01f
            val wrist = v(hx, hy + 0.02f, -Body.GRIP)
            supBase.copy(root = v(0, wrist.y + reach - sh.y, wrist.z + 0.02f - sh.z))
        }
        // Meio da transição (peito na altura da barra, ainda atrás).
        val mid = lerpPose(pull, trans, 0.5f).let { it.copy(root = it.root + v(0, 0.06, -0.06)) }
        return listOf(hang to 0.2f, pull to 0.9f, mid to 1f, trans to 1f, sup to 1f)
    }

    fun muscleUpBarra() = motion(View.LADO) {
        val k = muscleUpKeys(0.27f, BY, false)
        prop(pullFrame())
        key(k[0].first, hold = 0.5f, move = 0.55f, effort = 0.2f)
        key(k[1].first, hold = 0f, move = 0.3f, effort = 0.9f)
        key(k[2].first, hold = 0f, move = 0.35f, effort = 1f)
        key(k[3].first, hold = 0.1f, move = 0.6f, effort = 1f)
        key(k[4].first, hold = 0.7f, move = 0.9f, effort = 0.6f)
        key(k[3].first, hold = 0.1f, move = 0.5f, effort = 0.8f)
        key(k[2].first, hold = 0f, move = 0.5f, effort = 0.8f)
        key(k[1].first, hold = 0f, move = 0.9f, effort = 0.6f)
    }

    fun muscleUpArgolas() = motion(View.LADO) {
        val k = muscleUpKeys(0.2f, RY, true)
        prop(rings())
        key(k[0].first, hold = 0.5f, move = 0.8f, effort = 0.2f)
        key(k[1].first, hold = 0f, move = 0.4f, effort = 0.9f)
        key(k[2].first, hold = 0f, move = 0.5f, effort = 1f)
        key(k[3].first, hold = 0.2f, move = 0.8f, effort = 1f)
        key(k[4].first, hold = 0.7f, move = 1.0f, effort = 0.6f)
        key(k[3].first, hold = 0.1f, move = 0.6f, effort = 0.8f)
        key(k[2].first, hold = 0f, move = 0.6f, effort = 0.8f)
        key(k[1].first, hold = 0f, move = 1.0f, effort = 0.6f)
    }

    private fun lerpPose(a: Pose, b: Pose, t: Float) = br.com.rumoaos5km.motion.lerpPose(a, b, t)

    private fun lerp3(a: V3, b: V3, t: Float) = br.com.rumoaos5km.motion.lerp(a, b, t)

    private fun mirror(l: Limb) = br.com.rumoaos5km.motion.mirror(l)
}
