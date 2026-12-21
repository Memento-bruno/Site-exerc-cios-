package br.com.rumoaos5km.motion.library

import br.com.rumoaos5km.motion.Body
import br.com.rumoaos5km.motion.Box
import br.com.rumoaos5km.motion.Ease
import br.com.rumoaos5km.motion.Fk
import br.com.rumoaos5km.motion.Frame
import br.com.rumoaos5km.motion.Gear
import br.com.rumoaos5km.motion.Ik
import br.com.rumoaos5km.motion.Motion
import br.com.rumoaos5km.motion.Palette
import br.com.rumoaos5km.motion.Pose
import br.com.rumoaos5km.motion.Rig
import br.com.rumoaos5km.motion.Rod
import br.com.rumoaos5km.motion.Rot
import br.com.rumoaos5km.motion.Shape
import br.com.rumoaos5km.motion.Side
import br.com.rumoaos5km.motion.Skeleton
import br.com.rumoaos5km.motion.StaticProp
import br.com.rumoaos5km.motion.V3
import br.com.rumoaos5km.motion.View
import br.com.rumoaos5km.motion.box
import br.com.rumoaos5km.motion.lerp
import br.com.rumoaos5km.motion.rad
import br.com.rumoaos5km.motion.static
import br.com.rumoaos5km.motion.v
import kotlin.math.cos
import kotlin.math.sin

/** Animações do grupo Calistenia. Lista de ids: android/tools/motion-preview/grupos/Calistenia.txt */
object Calistenia : MotionGroup {
    override val name = "Calistenia"
    override val motions: Map<String, () -> Motion> = mapOf(
        // Pernas (peso corporal)
        "agachamento-livre-peso-corporal" to ::agachamentoLivre,
        "agachamento-sumo-peso-corporal" to ::agachamentoSumo,
        "agachamento-pistol" to ::pistol,
        "pistol-no-banco" to ::pistolNoBanco,
        "agachamento-shrimp" to ::shrimp,
        "agachamento-cossaco" to ::cossaco,
        "agachamento-sissy" to ::sissy,
        "agachamento-bulgaro-peso-corporal" to ::bulgaro,
        "afundo-peso-corporal" to ::afundo,
        "afundo-reverso-peso-corporal" to ::afundoReverso,
        "afundo-lateral-peso-corporal" to ::afundoLateral,
        "avanco-caminhando-peso-corporal" to ::avancoCaminhando,
        "panturrilha-unilateral-degrau" to ::panturrilhaDegrau,
        // Empurrar / equilíbrio sobre as mãos
        "flexao-pike" to ::flexaoPike,
        "flexao-pike-pes-elevados" to ::flexaoPikePesElevados,
        "flexao-pseudo-planche" to ::flexaoPseudoPlanche,
        "planche-lean" to ::plancheLean,
        "parada-do-sapo" to ::paradaDoSapo,
        "tuck-planche" to ::tuckPlanche,
        "straddle-planche" to ::straddlePlanche,
        "parada-de-mao-na-parede" to ::paradaDeMaoNaParede,
        "parada-de-mao-livre" to ::paradaDeMaoLivre,
        "flexao-parada-de-mao" to ::flexaoParadaDeMao,
        // Sustentações e core
        "l-sit" to ::lSit,
        "tuck-l-sit" to ::tuckLSit,
        "l-sit-nas-paralelas" to ::lSitParalelas,
        "hollow-body-hold" to ::hollowBody,
        "arch-hold" to ::archHold,
        "dragon-flag" to ::dragonFlag,
        "flexao-nordica" to ::flexaoNordica,
        // Barra fixa / espaldar
        "elevacao-de-pernas-na-barra" to ::elevacaoPernasBarra,
        "elevacao-de-joelhos-na-barra" to ::elevacaoJoelhosBarra,
        "toes-to-bar" to ::toesToBar,
        "limpador-de-para-brisa" to ::limpadorDeParaBrisa,
        "elevacao-de-pernas-no-espaldar" to ::elevacaoPernasEspaldar,
        "bandeira-humana" to ::bandeiraHumana,
    )

    // =====================================================================================
    // Ajudantes de geometria
    // =====================================================================================

    private fun sk(p: Pose): Skeleton = Rig.solve(p)

    /** Meio dos ombros (articulações). */
    private fun shoulderMid(s: Skeleton) = (s.arm(Side.L).root + s.arm(Side.R).root) * 0.5f

    /** Meio dos quadris (articulações) = root. */
    private fun hipMid(s: Skeleton) = s.pelvis

    /** Desloca o root para que o ponto [f] do esqueleto caia em [target]. */
    private fun Pose.anchorAt(target: V3, f: (Skeleton) -> V3 = ::shoulderMid): Pose {
        val s = sk(this)
        return copy(root = root + (target - f(s)))
    }

    /** Perna em FK que leva o tornozelo ao ponto [ankle] do mundo (joelho para [pole]). */
    private fun Pose.legTo(side: Side, ankle: V3, pole: V3, end: V3? = null): Pose {
        val s = sk(this)
        val hip = s.leg(side).root
        val (knee, a) = Rig.twoBone(hip, ankle, Body.THIGH, Body.SHIN, pole.norm())
        val thigh = (knee - hip).norm()
        val shin = (a - knee).norm()
        val r = s.pelvisRot
        val bend = Rig.angle(thigh, shin)
        val bendTo = if (bend < 1f) null else r.inverseApply(shin)
        return withLeg(side, Fk(r.inverseApply(thigh), bend, bendTo, end?.let { r.inverseApply(it.norm()) }))
    }

    /** Braço em FK que leva o centro da pegada ao ponto [grip] do mundo. */
    private fun Pose.armTo(side: Side, grip: V3, pole: V3, end: V3? = null): Pose {
        val s = sk(this)
        val sh = s.arm(side).root
        var hand = end?.norm() ?: (grip - sh).norm()
        var sol = Rig.twoBone(sh, grip - hand * Body.GRIP, Body.UPPER_ARM, Body.FOREARM, pole.norm())
        if (end == null) repeat(3) {
            hand = (sol.second - sol.first).norm()
            sol = Rig.twoBone(sh, grip - hand * Body.GRIP, Body.UPPER_ARM, Body.FOREARM, pole.norm())
        }
        val (elbow, wrist) = sol
        val upper = (elbow - sh).norm()
        val fore = (wrist - elbow).norm()
        val r = s.chestRot
        val bend = Rig.angle(upper, fore)
        val bendTo = if (bend < 1f) null else r.inverseApply(fore)
        return withArm(side, Fk(r.inverseApply(upper), bend, bendTo, end?.let { r.inverseApply(it.norm()) }))
    }

    /** Troca os braços (qualquer modo) por IK no referencial do tórax, com a mesma posição resolvida. */
    private fun Pose.armsInChest(): Pose {
        val s = sk(this)
        var p = this
        for (side in Side.entries) {
            val a = s.arm(side)
            val r = s.chestRot
            val mid = (a.root + a.end) * 0.5f
            val pole = r.inverseApply((a.mid - mid).let { if (it.len() < 1e-3f) r.apply(V3.BACK) else it }.norm())
            p = p.withArm(side, Ik(r.inverseApply(a.tip - s.neck), Frame.CHEST, pole = pole, end = r.inverseApply(a.endDir)))
        }
        return p
    }

    /** Converte um ponto do mundo para o referencial da bacia desta pose. */
    private fun Pose.toPelvis(p: V3): V3 { val s = sk(this); return s.pelvisRot.inverseApply(p - s.pelvis) }

    /** Converte uma direção do mundo para o referencial da bacia. */
    private fun Pose.dirToPelvis(d: V3): V3 = sk(this).pelvisRot.inverseApply(d.norm())

    /** Converte uma direção do mundo para o referencial do tórax. */
    private fun Pose.dirToChest(d: V3): V3 = sk(this).chestRot.inverseApply(d.norm())

    /** Vetor unitário no plano y-z, [deg] graus a partir da vertical para cima, inclinando para +z. */
    private fun yz(deg: Float) = v(0, cos(rad(deg)), sin(rad(deg)))

    // =====================================================================================
    // Aparelhos montados aqui
    // =====================================================================================

    /** Altura das barras do espaldar. */
    private const val RUNG0 = 0.14f
    private const val RUNG_STEP = 0.155f
    private fun rungY(i: Int) = RUNG0 + RUNG_STEP * i

    /**
     * Espaldar (barras de parede). [alongX] = barras ao longo de x (atleta de frente/de costas para ele);
     * senão ao longo de z (espaldar ao lado do atleta). [at] = posição da linha das barras (x ou z).
     */
    private fun espaldar(at: Float, alongX: Boolean, center: Float = 0f, width: Float = 0.9f, rungs: Int = 14): StaticProp {
        val out = mutableListOf<Shape>()
        val w = width / 2
        val top = rungY(rungs - 1) + 0.1f
        fun p(along: Float, y: Float, off: Float = 0f) = if (alongX) v(center + along, y, at + off) else v(at + off, y, center + along)
        // Montantes (atrás das barras, presos à parede)
        for (sgn in listOf(-1f, 1f)) {
            val a = p(sgn * (w + 0.03f), 0f, 0f)
            val b = p(sgn * (w + 0.03f), top, 0f)
            out += Rod(a, b, 0.035f, Palette.WOOD)
        }
        for (i in 0 until rungs) out += Rod(p(-w, rungY(i)), p(w, rungY(i)), 0.017f, Palette.WOOD)
        return static(out)
    }

    /** Paralettes: duas barrinhas ao longo de z em x = ±[hw], pegada a [h] do chão. */
    private fun paralettes(hw: Float = 0.25f, h: Float = PAR_H, z: Float = 0f, len: Float = 0.42f): StaticProp {
        val out = mutableListOf<Shape>()
        for (x in listOf(-hw, hw)) {
            out += Rod(v(x, h, z - len / 2 + 0.04f), v(x, h, z + len / 2 - 0.04f), 0.017f, Palette.METAL)
            out += Rod(v(x, h, z - len / 2 + 0.04f), v(x, 0.02, z - len / 2), 0.02f, Palette.FRAME)
            out += Rod(v(x, h, z + len / 2 - 0.04f), v(x, 0.02, z + len / 2), 0.02f, Palette.FRAME)
            out += Rod(v(x, 0.02, z - len / 2 - 0.03f), v(x, 0.02, z + len / 2 + 0.03f), 0.022f, Palette.FRAME)
        }
        return static(out)
    }
    private const val PAR_H = 0.24f

    /** Parede vista em "aramado" (não esconde o boneco): contorno, rodapé e linhas de painel. */
    private fun wall(z: Float, half: Float = 0.9f, h: Float = 2.4f): StaticProp {
        val out = mutableListOf<Shape>()
        out += box(v(-half, 0, z - 0.02), v(half, 0.12, z + 0.02), Palette.FRAME)
        for (x in listOf(-half, half)) out += Rod(v(x, 0, z), v(x, h, z), 0.02f, Palette.FRAME)
        var y = 0.5f
        while (y < h) { out += Rod(v(-half, y, z), v(half, y, z), 0.008f, Palette.FRAME); y += 0.45f }
        out += Rod(v(-half, h, z), v(half, h, z), 0.02f, Palette.FRAME)
        var x = -half + 0.3f
        while (x < half - 0.1f) { out += Rod(v(x, 0.12, z), v(x, h, z), 0.006f, Palette.FRAME); x += 0.3f }
        return static(out)
    }

    // =====================================================================================
    // Pernas
    // =====================================================================================

    /** Pés na largura dos ombros; desce passando da paralela com os braços à frente. */
    fun agachamentoLivre() = motion(View.LADO) {
        val toes = v(0.3, 0, 1).norm()
        val top = Pose(root = v(0, Body.HIP_Y - 0.02f, 0))
            .both(arm = fk(D.dir(88, 8), 6f), leg = foot(0.17, 0.02, pole = v(0.35, 0, 1), end = toes))
        val bottom = top.copy(root = v(0, 0.44, -0.24), pitch = 40f, flex = 10f, neckFlex = -22f)
            .both(arm = fk(D.dir(128, 8), 6f), leg = foot(0.17, 0.02, pole = v(0.45, 0, 1), end = toes))
        repDown(top, bottom, down = 1.6f, up = 1.0f)
    }

    /** Base bem aberta, pontas para fora, tronco ereto e mãos à frente do peito. */
    fun agachamentoSumo() = motion(View.FRENTE) {
        val toes = v(0.9, 0, 1).norm()
        val hands = ik(0.05, -0.22, 0.25, frame = Frame.CHEST, pole = v(1, -0.6, -0.4))
        val top = Pose(root = v(0, 0.9, 0))
            .both(arm = hands, leg = foot(0.38, 0.0, pole = v(0.9, 0, 1), end = toes))
        val bottom = top.copy(root = v(0, 0.52, -0.06), pitch = 12f, flex = 2f, neckFlex = -6f)
            .both(arm = hands, leg = foot(0.38, 0.0, pole = v(1.0, 0.1, 0.9), end = toes))
        repDown(top, bottom, down = 1.6f, up = 1.0f)
    }

    /** Apoio numa perna, a outra estendida à frente; desce até o quadril passar do joelho. */
    private fun pistolPoses(bottomY: Float, bottomZ: Float, bottomPitch: Float, bottomFlex: Float): Pair<Pose, Pose> {
        val stance = foot(0.07, 0.02, pole = v(0.15, 0, 1), end = v(0.1, 0, 1).norm())
        val top = Pose(root = v(0.03, Body.HIP_Y - 0.02f, 0), pitch = 4f)
            .both(arm = fk(D.dir(88, 6), 6f))
            .side(Side.L, leg = stance)
            .side(Side.R, leg = fk(D.dir(42, 0), 4f))
        val bottom = top.copy(root = v(0.03, bottomY, bottomZ), pitch = bottomPitch, flex = bottomFlex, neckFlex = -18f)
            .both(arm = fk(D.dir(130, 6), 6f))
            .side(Side.L, leg = foot(0.07, 0.02, pole = v(0.2, 0, 1), end = v(0.1, 0, 1).norm()))
            .side(Side.R, leg = fk(D.dir(90 + bottomPitch + 4f, 0), 6f))
        // Perna direita trabalha (o espelho troca os lados).
        return top.mirrored() to bottom.mirrored()
    }

    fun pistol() = motion(View.LADO) {
        val (top, bottom) = pistolPoses(0.37f, -0.2f, 40f, 16f)
        repDown(top, bottom, down = 2.0f, up = 1.2f)
    }

    fun pistolNoBanco() = motion(View.LADO) {
        val (top, bottom) = pistolPoses(0.53f, -0.2f, 30f, 10f)
        prop(Gear.flatBench(v(0, 0, -0.29), length = 1.0f, h = 0.44f, yaw = 90f))
        key(top, hold = 0.35f, move = 1.8f, effort = 0.2f)
        key(bottom, hold = 0.35f, move = 1.1f, effort = 0.9f)
    }

    /**
     * Shrimp: apoio na perna direita; a mão esquerda segura o pé esquerdo atrás (joelho dobrado) e o
     * joelho de trás desce até tocar levemente o chão.
     */
    fun shrimp() = motion(View.LADO) {
        fun build(root: V3, pitch: Float, flex: Float, armFwd: Float): Pose {
            var p = Pose(root = root, pitch = pitch, flex = flex, neckFlex = -10f, shrugR = -0.6f)
                .side(Side.L, leg = foot(0.07, 0.04, pole = v(0.15, 0, 1), end = v(0.1, 0, 1).norm()))
                .side(Side.L, arm = fk(D.dir(armFwd, -4), 6f))
            // Pé de trás junto ao glúteo, ao alcance da mão (braço estendido para trás e para baixo).
            val sh = sk(p).arm(Side.R).root
            val ankle = sh + v(0.02, -0.92, -0.36).norm() * 0.5f
            p = p.legTo(Side.R, ankle, v(0, -1, 0.35), end = v(-0.1, 0.25, -1))
            val l = sk(p).leg(Side.R)
            val grab = l.end + (l.tip - l.end) * 0.35f
            return p.withArm(Side.R, Ik(p.toPelvis(grab), Frame.PELVIS, pole = p.dirToPelvis(v(-0.4, 0.3, -1)), end = p.dirToPelvis(v(0, -0.6, -1))))
        }
        // Escrito com apoio na esquerda; espelhado no fim (direita trabalha).
        val top = build(v(0.04, 0.93, 0.0), 8f, 2f, 92f)
        val bottom = build(v(0.05, 0.52, -0.12), 26f, 6f, 112f)
        repDown(top.mirrored(), bottom.mirrored(), down = 1.9f, up = 1.2f)
    }

    /** Base bem larga; agacha sobre uma perna com a outra estendida (ponta do pé para cima) e alterna. */
    fun cossaco() = motion(View.FRENTE) {
        val hands = ik(0.05, -0.22, 0.25, frame = Frame.CHEST, pole = v(1, -0.6, -0.4))
        val outL = v(0.45, 0, 1).norm()
        val outR = v(-0.45, 0, 1).norm()
        val neutral = Pose(root = v(0, 0.86, 0))
            .both(arm = hands)
            .side(Side.L, leg = foot(0.52, 0.0, pole = v(0.5, 0, 1), end = outL))
            .side(Side.R, leg = foot(0.52, 0.0, pole = v(0.5, 0, 1), end = outL))
        val down = neutral.copy(root = v(0.32, 0.47, -0.12), pitch = 30f, roll = 8f, flex = 6f, neckFlex = -14f)
            .both(arm = hands)
            .withLeg(Side.L, Ik(v(0.52, Body.ANKLE_Y, 0), pole = v(0.5, 0, 1), end = outL))
            .withLeg(Side.R, Ik(v(-0.52, Body.ANKLE_Y + 0.01f, 0), pole = v(0, 1, 0.3), end = v(-0.15, 0.95, 0.3).norm()))
        @Suppress("UNUSED_VARIABLE") val unused = outR
        alternate(neutral, down, toA = 1.5f, back = 1.1f, holdA = 0.3f, holdNeutral = 0.2f)
    }

    /** Sissy: na ponta dos pés, segurando o espaldar; joelhos à frente e corpo inclinado para trás em linha. */
    fun sissy() = motion(View.LADO) {
        val ankleL = v(0.11, 0.16, 0.06); val ankleR = v(-0.11, 0.16, 0.06)
        val toes = v(0, -0.55, 1).norm()
        val grip = v(0.5, rungY(6), 0.05)
        fun legs(p: Pose, pole: V3) = p.withLeg(Side.L, Ik(ankleL, pole = pole, end = toes)).withLeg(Side.R, Ik(ankleR, pole = pole.mirrorX(), end = toes))
        val hand = ik(grip.x, grip.y, grip.z, pole = v(0.3, -1, -0.4), grip = V3.FWD)
        val top = legs(Pose(root = v(0, 1.0, 0.04), neckFlex = 0f), v(0.1, 0, 1))
            .withArm(Side.L, hand).side(Side.R, arm = fk(D.dir(85, 15), 8f))
        // Fundo: canela ~55° à frente, coxa e tronco em linha inclinados para trás.
        val shinDir = yz(58f)
        val knee = v(0, ankleL.y, ankleL.z) + shinDir * Body.SHIN
        val thighBack = yz(-32f)
        val hip = knee + thighBack * Body.THIGH
        val bottom = legs(Pose(root = v(0, hip.y, hip.z), pitch = -32f, neckFlex = 18f), v(0.1, 0, 1))
            .withArm(Side.L, hand).side(Side.R, arm = fk(D.dir(62, 15), 10f))
        prop(espaldar(0.62f, alongX = false, center = 0.05f, width = 0.8f))
        repDown(top, bottom, down = 2.0f, up = 1.2f)
    }

    /** Búlgaro: peito do pé de trás sobre o banco; desce o joelho de trás em direção ao chão. */
    fun bulgaro() = motion(View.LADO) {
        // Escrito com a esquerda na frente; espelhado (direita trabalha).
        val rear = Ik(v(-0.1, 0.52, -0.56), pole = v(0, -1, 0.35), end = v(0, 0.25, -1).norm())
        val front = foot(0.11, 0.3, pole = v(0.1, 0, 1), end = V3.FWD)
        val arms = fk(D.dir(10, 20), 10f)
        val top = Pose(root = v(0, 0.88, -0.05), pitch = 6f)
            .both(arm = arms).side(Side.L, leg = front).withLeg(Side.R, rear)
        val bottom = top.copy(root = v(0, 0.52, -0.1), pitch = 12f, neckFlex = -4f)
            .both(arm = fk(D.dir(14, 20), 14f)).side(Side.L, leg = foot(0.11, 0.3, pole = v(0.1, 0, 1), end = V3.FWD)).withLeg(Side.R, rear)
        prop(Gear.flatBench(v(0, 0, -0.62), length = 1.0f, h = 0.44f, yaw = 90f))
        repDown(top.mirrored(), bottom.mirrored(), down = 1.6f, up = 1.0f)
    }

    // ----- Afundos: passos com pé que sai do chão (poses intermediárias com o pé no ar) -----

    private fun handsOnHips() = ik(0.2, 0.08, 0.06, frame = Frame.PELVIS, pole = v(1, 0.2, -0.6), end = v(-0.4, -0.8, 0.3).norm())

    /** Afundo à frente: a direita dá o passo, desce e volta. */
    fun afundo() = motion(View.LADO) {
        val arms = handsOnHips()
        val fwd = V3.FWD
        val toesDown = v(0, -0.6, 1).norm()
        fun pose(root: V3, l: Ik, r: Ik, pitch: Float = 2f) = Pose(root = root, pitch = pitch).both(arm = arms).withLeg(Side.L, l).withLeg(Side.R, r)
        val stand = pose(v(0, 0.94, 0), Ik(v(0.11, 0.085, 0), end = fwd), Ik(v(-0.11, 0.085, 0), end = fwd))
        val lift = pose(v(0, 0.92, 0.06), Ik(v(0.11, 0.085, 0), end = fwd), Ik(v(-0.12, 0.3, 0.35), pole = v(0, 0.3, 1), end = v(0, -0.2, 1).norm()))
        val land = pose(v(0, 0.84, 0.3), Ik(v(0.11, 0.13, 0), pole = v(0.1, 0, 1), end = toesDown), Ik(v(-0.12, 0.085, 0.66), end = fwd))
        val bottom = pose(v(0, 0.5, 0.31), Ik(v(0.11, 0.13, 0), pole = v(0.1, -0.2, 1), end = toesDown), Ik(v(-0.12, 0.085, 0.66), end = fwd), pitch = 4f)
        key(stand, hold = 0.3f, move = 0.45f, effort = 0.1f)
        key(lift, hold = 0f, move = 0.4f, effort = 0.3f)
        key(land, hold = 0.1f, move = 1.0f, effort = 0.5f)
        key(bottom, hold = 0.2f, move = 0.9f, effort = 1f)
        key(land, hold = 0.05f, move = 0.4f, effort = 0.8f)
        key(lift, hold = 0f, move = 0.4f, effort = 0.4f)
    }

    /** Afundo reverso: a esquerda dá o passo para trás; a direita (frente) trabalha. */
    fun afundoReverso() = motion(View.LADO) {
        val arms = handsOnHips()
        val fwd = V3.FWD
        val toesDown = v(0, -0.6, 1).norm()
        fun pose(root: V3, l: Ik, r: Ik, pitch: Float = 4f) = Pose(root = root, pitch = pitch).both(arm = arms).withLeg(Side.L, l).withLeg(Side.R, r)
        val stand = pose(v(0, 0.94, 0), Ik(v(0.11, 0.085, 0), end = fwd), Ik(v(-0.11, 0.085, 0), end = fwd))
        val lift = pose(v(0, 0.92, -0.04), Ik(v(0.12, 0.3, -0.3), pole = v(0, -0.3, 1), end = v(0, -0.7, 1).norm()), Ik(v(-0.11, 0.085, 0), end = fwd))
        val land = pose(v(0, 0.84, -0.33), Ik(v(0.12, 0.13, -0.66), pole = v(0.1, 0, 1), end = toesDown), Ik(v(-0.11, 0.085, 0), end = fwd))
        val bottom = pose(v(0, 0.5, -0.34), Ik(v(0.12, 0.13, -0.66), pole = v(0.1, -0.2, 1), end = toesDown), Ik(v(-0.11, 0.085, 0), end = fwd), pitch = 6f)
        key(stand, hold = 0.3f, move = 0.45f, effort = 0.1f)
        key(lift, hold = 0f, move = 0.4f, effort = 0.3f)
        key(land, hold = 0.1f, move = 1.0f, effort = 0.5f)
        key(bottom, hold = 0.2f, move = 0.9f, effort = 1f)
        key(land, hold = 0.05f, move = 0.4f, effort = 0.8f)
        key(lift, hold = 0f, move = 0.4f, effort = 0.4f)
    }

    /** Afundo lateral: a direita dá o passo para o lado, quadril para trás, esquerda estendida. */
    fun afundoLateral() = motion(View.FRENTE) {
        val fwd = V3.FWD
        val hands = ik(0.05, -0.22, 0.25, frame = Frame.CHEST, pole = v(1, -0.6, -0.4))
        fun pose(root: V3, l: Ik, r: Ik, pitch: Float = 2f, roll: Float = 0f, neck: Float = 0f) =
            Pose(root = root, pitch = pitch, roll = roll, neckFlex = neck).both(arm = hands).withLeg(Side.L, l).withLeg(Side.R, r)
        val lf = Ik(v(0.12, 0.085, 0), pole = v(0.2, 0, 1), end = fwd)
        val stand = pose(v(0, 0.94, 0), lf, Ik(v(-0.12, 0.085, 0), end = fwd))
        val lift = pose(v(0.02, 0.93, 0), lf, Ik(v(-0.42, 0.26, 0.04), pole = v(-0.3, 0.2, 1), end = fwd))
        val land = pose(v(-0.42, 0.88, 0), lf, Ik(v(-0.95, 0.085, 0), pole = v(-0.2, 0, 1), end = fwd))
        val bottom = pose(v(-0.64, 0.64, -0.21), lf, Ik(v(-0.95, 0.085, 0), pole = v(-0.3, 0, 1), end = fwd), pitch = 34f, neck = -14f)
        key(stand, hold = 0.3f, move = 0.45f, effort = 0.1f)
        key(lift, hold = 0f, move = 0.45f, effort = 0.3f)
        key(land, hold = 0.1f, move = 1.0f, effort = 0.5f)
        key(bottom, hold = 0.2f, move = 0.9f, effort = 1f)
        key(land, hold = 0.05f, move = 0.45f, effort = 0.8f)
        key(lift, hold = 0f, move = 0.4f, effort = 0.4f)
    }

    /** Avanço caminhando: afundo, passa a perna de trás direto para o próximo passo, alternando. */
    fun avancoCaminhando() = motion(View.LADO) {
        val arms = handsOnHips()
        val fwd = V3.FWD
        val toesDown = v(0, -0.6, 1).norm()
        val step = 0.68f
        /** Fundo do afundo com a perna [front] à frente, pé da frente em z = [zf]. */
        fun lunge(front: Side, zf: Float): Pose {
            val f = Ik(v(-0.12f * front.sign * -1f, 0.085f, zf), pole = v(0.1f * front.sign, 0f, 1f), end = fwd)
            val b = Ik(v(-0.12f * front.sign, 0.13f, zf - step), pole = v(0.1f * -front.sign, -0.2f, 1f), end = toesDown)
            return Pose(root = v(0, 0.52, zf - step / 2 + 0.02f), pitch = 4f).both(arm = arms).withLeg(front, f).withLeg(front.other, b)
        }
        /** Em pé sobre [stance] (pé em z = [zs]); a outra perna passa no ar. */
        fun pass(stance: Side, zs: Float): Pose {
            val s = Ik(v(0.12f * stance.sign, 0.085f, zs), pole = v(0.1f * stance.sign, 0f, 1f), end = fwd)
            val sw = Ik(v(-0.12f * stance.sign, 0.3f, zs + 0.06f), pole = v(0f, 0.3f, 1f), end = v(0, -0.3, 1).norm())
            return Pose(root = v(0, 0.92, zs + 0.03f), pitch = 3f).both(arm = arms).withLeg(stance, s).withLeg(stance.other, sw)
        }
        val z0 = -0.6f
        key(lunge(Side.R, z0), hold = 0.2f, move = 0.8f, effort = 1f)
        key(pass(Side.R, z0), hold = 0f, move = 0.7f, effort = 0.5f)
        key(lunge(Side.L, z0 + step), hold = 0.2f, move = 0.8f, effort = 1f)
        key(pass(Side.L, z0 + step), hold = 0f, move = 0.7f, effort = 0.5f)
        // Repete a partir do mesmo ponto (o loop recomeça mais atrás).
        key(lunge(Side.R, z0 + 2 * step), hold = 0.25f, move = 0.02f, effort = 1f)
    }

    /** Ponta do pé direito na borda do degrau; calcanhar desce abaixo da borda e sobe na ponta. */
    fun panturrilhaDegrau() = motion(View.LADO) {
        val stepTop = 0.2f
        val tip = v(-0.1, stepTop + 0.035f, 0.15)
        fun ankle(footDeg: Float): Pair<V3, V3> {
            val d = v(0, sin(rad(footDeg)), cos(rad(footDeg)))
            return (tip - d * 0.19f) to d
        }
        val grip = v(0.52, rungY(7), 0.12)
        fun pose(footDeg: Float, lift: Float): Pose {
            val (a, d) = ankle(footDeg)
            return Pose(root = v(-0.06, a.y + 0.855f, a.z - 0.02f), roll = -2f)
                .withLeg(Side.R, Ik(a, pole = v(0, 0, 1), end = d))
                .withLeg(Side.L, Fk(D.dir(12, -10), 75f))
                .withArm(Side.L, Ik(grip, pole = v(0.3, -1, -0.5), grip = V3.FWD))
                .side(Side.R, arm = ik(0.2, 0.08, 0.06, frame = Frame.PELVIS, pole = v(1, 0.2, -0.6), end = v(-0.4, -0.8, 0.3).norm()))
                .let { it.copy(root = it.root + v(0, lift, 0)) }
        }
        val bottom = pose(30f, 0f)
        val top = pose(-46f, 0f)
        prop(Gear.step(v(-0.05, 0, 0.25), v(0.3, stepTop / 2, 0.2)), espaldar(0.66f, alongX = false, center = 0.1f, width = 0.8f))
        hidden += View.CIMA
        key(bottom, hold = 0.3f, move = 1.0f, effort = 0.2f)
        key(top, hold = 1.0f, move = 1.6f, effort = 1f)
    }

    // =====================================================================================
    // Empurrar e equilíbrio sobre as mãos
    // =====================================================================================

    /** Pose com o meio dos ombros em [s] (y, z), inclinação [pitch] e coluna [flex]. */
    private fun at(s: V3, pitch: Float, flex: Float = 0f, neck: Float = 0f, protract: Float = 0f, shrug: Float = 0f): Pose =
        Pose(root = v(0, 1, 0), pitch = pitch, flex = flex, neckFlex = neck, protractL = protract, protractR = protract, shrugL = shrug, shrugR = shrug)
            .anchorAt(s)

    /** Corpo reto em prancha: ombros em [s], tornozelos (na ponta dos pés) em [ankleY]/[ankleZ]. */
    private fun plank(s: V3, ankleY: Float, ankleZ: Float, protract: Float = 0f, neck: Float = -8f, toes: V3 = v(0, -0.75, 0.66).norm()): Pose {
        val d = v(0, s.y - ankleY, s.z - ankleZ).norm()
        val pitch = 90f - br.com.rumoaos5km.motion.deg(kotlin.math.asin(d.y))
        val p = at(s, pitch, neck = neck, protract = protract)
        return p.withLeg(Side.L, Ik(v(0.1, ankleY, ankleZ), pole = v(0, -1, 0.2), end = toes))
            .withLeg(Side.R, Ik(v(-0.1, ankleY, ankleZ), pole = v(0, -1, 0.2), end = toes))
    }

    /** Mãos espalmadas no chão (dedos para [fingers], escrito para a esquerda); [gz] = centro da mão. */
    private fun palms(p: Pose, hw: Float, gz: Float, fingers: V3 = V3.FWD, pole: V3 = v(0.5, 0, -1)): Pose {
        val f = fingers.norm()
        return p.withArm(Side.L, Ik(v(hw, 0.03, gz), pole = pole, end = f))
            .withArm(Side.R, Ik(v(-hw, 0.03, gz), pole = pole.mirrorX(), end = f.mirrorX()))
    }

    /** Flexão pike: V invertido, cabeça desce à frente das mãos (triângulo) e empurra de volta. */
    fun flexaoPike() = motion(View.LADO) {
        val toes = v(0, -0.6, 1).norm()
        fun legs(p: Pose) = p.withLeg(Side.L, Ik(v(0.1, 0.12, -0.9), pole = V3.FWD, end = toes))
            .withLeg(Side.R, Ik(v(-0.1, 0.12, -0.9), pole = V3.FWD, end = toes))
        val top = palms(legs(at(v(0, 0.58, 0.0), 118f, flex = 4f, neck = 8f, shrug = 0.3f)), 0.2f, 0.075f)
        val bottom = palms(legs(at(v(0, 0.29, 0.1), 140f, flex = 4f, neck = 4f)), 0.2f, 0.075f)
        prop(Gear.mat(v(0, 0, -0.35), length = 1.6f))
        repDown(top, bottom, down = 1.5f, up = 1.0f)
    }

    /** Pés na caixa, quadril sobre os ombros; desce o topo da cabeça até perto do chão. */
    fun flexaoPikePesElevados() = motion(View.LADO) {
        val boxTop = 0.5f
        val toes = v(0, -1, 0.2).norm()
        fun legs(p: Pose) = p.withLeg(Side.L, Ik(v(0.1, boxTop + 0.17f, -0.82), pole = V3.DOWN, end = toes))
            .withLeg(Side.R, Ik(v(-0.1, boxTop + 0.17f, -0.82), pole = V3.DOWN, end = toes))
        val pole = v(0.3, 0, -1)
        val top = palms(legs(at(v(0, 0.58, 0.0), 165f, flex = 4f, neck = 10f, shrug = 0.3f)), 0.19f, 0.075f, pole = pole)
        val bottom = palms(legs(at(v(0, 0.3, 0.07), 172f, flex = 2f, neck = 6f)), 0.19f, 0.075f, pole = pole)
        prop(Gear.step(v(0, 0, -0.86), v(0.3, boxTop / 2, 0.2)))
        repDown(top, bottom, down = 1.6f, up = 1.0f)
    }

    /** Pseudo planche: mãos na altura da cintura, dedos para fora, ombros bem à frente das mãos. */
    fun flexaoPseudoPlanche() = motion(View.LADO) {
        val fingers = v(0.85, 0, -0.5)
        val pole = v(0.3, 0, -1)
        val top = palms(plank(v(0, 0.45, 0.52), 0.17f, -0.84f, protract = 1f), 0.2f, 0.19f, fingers, pole)
        val bottom = palms(plank(v(0, 0.26, 0.55), 0.17f, -0.82f, protract = 0.6f, neck = -4f), 0.2f, 0.19f, fingers, pole)
        prop(Gear.mat(v(0, 0, -0.2), length = 1.7f))
        repDown(top, bottom, down = 1.6f, up = 1.1f)
    }

    /** Planche lean: da prancha com braços estendidos, inclina até os ombros passarem bem das mãos. */
    fun plancheLean() = motion(View.LADO) {
        val fingers = v(0.8, 0, -0.6)
        val pole = v(0.4, 0, -1)
        // Rola sobre a ponta dos pés: o tornozelo avança junto.
        val start = palms(plank(v(0, 0.58, 0.06), 0.2f, -1.27f, protract = 0.6f, toes = v(0, -0.85, 0.5).norm()), 0.2f, 0.03f, fingers, pole)
        val lean = palms(plank(v(0, 0.56, 0.22), 0.18f, -1.1f, protract = 1f, neck = -14f, toes = v(0, -1, -0.25).norm()), 0.2f, 0.03f, fingers, pole)
        prop(Gear.mat(v(0, 0, -0.55), length = 1.8f))
        hold(start, lean, seconds = 3f, enter = 1.6f)
    }

    /** Frog stand: joelhos apoiados atrás dos cotovelos, peso nas mãos e pés fora do chão. */
    fun paradaDoSapo() = motion(View.LADO) {
        val pole = v(0.45, -0.1, -1)
        fun hands(p: Pose) = palms(p, 0.19f, 0.075f, V3.FWD, pole)
        val crouchBase = hands(at(v(0, 0.47, 0.0), 62f, flex = 22f, neck = -12f))
        val crouch = crouchBase
            .legTo(Side.L, v(0.15, 0.085, -0.38), v(1, 0.2, 0.7), end = v(0.3, 0, 1))
            .legTo(Side.R, v(-0.15, 0.085, -0.38), v(-1, 0.2, 0.7), end = v(-0.3, 0, 1))
        val frogBase = hands(at(v(0, 0.45, 0.13), 98f, flex = 26f, neck = -22f))
        val s = sk(frogBase)
        fun knees(p: Pose, side: Side): Pose {
            val elbow = s.arm(side).mid
            val knee = elbow + v(0.05f * side.sign, 0.08f, -0.03f)
            val ankle = knee + v(-0.25f * side.sign, 0.3f, -0.9f).norm() * Body.SHIN
            val hip = s.leg(side).root
            // Ajusta o "alvo do tornozelo" para que o joelho caia no ponto escolhido.
            val (k, _) = Rig.twoBone(hip, ankle, Body.THIGH, Body.SHIN, (knee - (hip + ankle) * 0.5f).norm())
            @Suppress("UNUSED_VARIABLE") val unused = k
            return p.legTo(side, ankle, (knee - (hip + ankle) * 0.5f).norm(), end = v(0, 0.6, -1))
        }
        val frog = knees(knees(frogBase, Side.L), Side.R)
        prop(Gear.mat(v(0, 0, -0.1), length = 1.2f))
        hold(crouch, frog, seconds = 2.8f, enter = 1.5f)
    }

    /** Tuck planche nas paralettes: joelhos junto ao peito, braços estendidos, costas arredondadas. */
    fun tuckPlanche() = motion(View.LADO) {
        fun grips(p: Pose) = p.withArm(Side.L, Ik(v(0.25, PAR_H, 0), pole = v(0.3, 0, -1), end = V3.DOWN, grip = V3.FWD))
            .withArm(Side.R, Ik(v(-0.25, PAR_H, 0), pole = v(-0.3, 0, -1), end = V3.DOWN, grip = V3.FWD))
        val lean = 18f
        val reach = 0.62f
        val crouch = grips(at(v(0, PAR_H + reach * 0.99f, 0.05), 70f, flex = 25f, neck = -10f, protract = 0.6f))
            .legTo(Side.L, v(0.13, 0.085, -0.36), v(0.5, 0.2, 1), end = v(0.2, 0, 1))
            .legTo(Side.R, v(-0.13, 0.085, -0.36), v(-0.5, 0.2, 1), end = v(-0.2, 0, 1))
        val tuck = grips(at(v(0, PAR_H + reach * cos(rad(lean)), reach * sin(rad(lean))), 74f, flex = 30f, neck = -18f, protract = 1f))
            .both(leg = fk(D.dir(132, 10), 145f))
        prop(paralettes())
        hold(crouch, tuck, seconds = 2.6f, enter = 1.5f)
    }

    /** Straddle planche nas paralettes: corpo paralelo ao chão e pernas estendidas e abertas. */
    fun straddlePlanche() = motion(View.DESTAQUE) {
        fun grips(p: Pose) = p.withArm(Side.L, Ik(v(0.25, PAR_H, 0), pole = v(0.3, 0, -1), end = V3.DOWN, grip = V3.FWD))
            .withArm(Side.R, Ik(v(-0.25, PAR_H, 0), pole = v(-0.3, 0, -1), end = V3.DOWN, grip = V3.FWD))
        val reach = 0.62f
        val lean = 34f
        val start = grips(at(v(0, PAR_H + reach * cos(rad(15f)), reach * sin(rad(15f))), 74f, neck = -10f, protract = 0.8f))
            .legTo(Side.L, v(0.5, 0.17, -1.1), v(0, -1, 0.2), end = v(0.2, -0.75, 0.6))
            .legTo(Side.R, v(-0.5, 0.17, -1.1), v(0, -1, 0.2), end = v(-0.2, -0.75, 0.6))
        val planche = grips(at(v(0, PAR_H + reach * cos(rad(lean)), reach * sin(rad(lean))), 90f, flex = 2f, neck = -14f, protract = 1f))
            .both(leg = fk(D.dir(48, 90), 0f, end = v(0, -1, 0.2)))
        prop(paralettes())
        hold(start, planche, seconds = 2.6f, enter = 1.6f)
    }

    // ----- Paradas de mão (vistas: Frente mostra o peito do atleta invertido) -----

    /** Parada: ombros sobre as mãos em [s], inclinação [pitch] (180 = vertical; >180 = quadril para +z). */
    private fun handstand(s: V3, pitch: Float, heelZ: Float?, flex: Float = 0f, shrug: Float = 0.8f): Pose {
        var p = at(s, pitch, flex = flex, neck = 6f, shrug = shrug)
        val hips = sk(p)
        for (side in Side.entries) {
            val hip = hips.leg(side).root
            if (heelZ == null) {
                p = p.withLeg(side, Fk(V3.DOWN, 0f))
            } else {
                val dz = heelZ - hip.z
                val dy = kotlin.math.sqrt((0.865f * 0.865f - dz * dz).coerceAtLeast(0.01f))
                p = p.legTo(side, v(0.07f * side.sign, hip.y + dy, heelZ), v(0, 0, -1), end = v(0, 0.3, -1))
            }
        }
        return p
    }

    private fun handsDown(p: Pose, gz: Float = 0.075f, pole: V3 = v(0.4, 0, -1)) = palms(p, 0.17f, gz, V3.FWD, pole)

    /** Pike de entrada (mãos no chão, quadril alto): esquerda no chão; direita no chão ou já subindo. */
    private fun pikeEntry(rightUp: Boolean): Pose {
        var p = at(v(0, 0.6, 0.0), 125f, neck = 8f, shrug = 0.4f)
        p = p.legTo(Side.L, v(0.1, 0.15, -0.62), V3.FWD, end = v(0, -0.45, 1))
        p = if (rightUp) p.withLeg(Side.R, Fk(D.dir(150, 180), 6f))
        else p.legTo(Side.R, v(-0.1, 0.15, -0.62), V3.FWD, end = v(0, -0.45, 1))
        return p
    }

    /** Parada de mão na parede (de costas para a parede, calcanhares apoiados). */
    fun paradaDeMaoNaParede() = motion(View.LADO) {
        val wallZ = 0.27f
        val pike = handsDown(pikeEntry(false))
        val kick = handsDown(at(v(0, 0.6, 0.02), 158f, neck = 8f, shrug = 0.6f)
            .legTo(Side.L, v(0.1, 0.25, -0.5), V3.FWD, end = v(0, -0.6, 1))
            .withLeg(Side.R, Fk(v(0, -0.2, -1).norm(), 4f)))
        val up = handsDown(handstand(v(0, 0.6, 0.03), 186f, wallZ - 0.06f))
        prop(Gear.mat(v(0, 0, -0.2), length = 1.4f), wall(wallZ))
        key(pike, hold = 0.5f, move = 0.8f, effort = 0.2f)
        key(kick, hold = 0.05f, move = 0.9f, effort = 0.6f)
        key(up, hold = 3.0f, move = 0.9f, effort = 0.95f)
        key(kick, hold = 0.05f, move = 0.8f, effort = 0.6f)
        yawOffset = 180f
    }

    /** Parada de mão livre: chuta uma perna, junta as pernas na vertical e equilibra. */
    fun paradaDeMaoLivre() = motion(View.LADO) {
        val pike = handsDown(pikeEntry(false))
        val kick = handsDown(at(v(0, 0.6, 0.02), 158f, neck = 8f, shrug = 0.6f)
            .legTo(Side.L, v(0.1, 0.25, -0.5), V3.FWD, end = v(0, -0.6, 1))
            .withLeg(Side.R, Fk(v(0, -0.2, -1).norm(), 4f)))
        val up = handsDown(handstand(v(0, 0.6, 0.0), 180f, null, flex = 0f))
        prop(Gear.mat(v(0, 0, -0.2), length = 1.4f))
        key(pike, hold = 0.5f, move = 0.8f, effort = 0.2f)
        key(kick, hold = 0.05f, move = 1.0f, effort = 0.6f)
        key(up, hold = 3.0f, move = 0.9f, effort = 0.95f)
        key(kick, hold = 0.05f, move = 0.8f, effort = 0.6f)
        yawOffset = 180f
    }

    /** Flexão em parada de mão na parede: cabeça desce até tocar o colchonete, à frente das mãos. */
    fun flexaoParadaDeMao() = motion(View.LADO) {
        val wallZ = 0.33f
        val pole = v(0.5, 0, -1)
        val top = handsDown(handstand(v(0, 0.6, 0.03), 186f, wallZ - 0.06f), pole = pole)
        val bottom = handsDown(handstand(v(0, 0.33, 0.1), 192f, wallZ - 0.06f, shrug = 0f), pole = pole)
        prop(Gear.mat(v(0, 0, -0.2), length = 1.4f), wall(wallZ))
        repDown(top, bottom, down = 1.8f, up = 1.2f)
        yawOffset = 180f
    }

    // =====================================================================================
    // Sustentações e core
    // =====================================================================================

    private fun parGrips(p: Pose, hw: Float = 0.25f, y: Float = PAR_H, pole: V3 = v(0.2, 0, -1)) =
        p.withArm(Side.L, Ik(v(hw, y, 0), pole = pole, end = V3.DOWN, grip = V3.FWD))
            .withArm(Side.R, Ik(v(-hw, y, 0), pole = pole.mirrorX(), end = V3.DOWN, grip = V3.FWD))

    /** L-sit nas paralettes: sai sentado, estende os braços, tira o quadril e eleva as pernas unidas. */
    fun lSit() = motion(View.LADO) {
        val sit = parGrips(Pose(root = v(0, 0.135, -0.02), pitch = 2f).both(leg = fk(D.dir(92, 0), 0f, end = v(0, 0.3, 1))))
        val pitch = 8f
        val l = parGrips(at(v(0, PAR_H + 0.6f, 0.03), pitch, neck = -4f, shrug = -0.6f))
            .both(leg = fk(D.dir(90 + pitch + 2f, 0), 0f, end = v(0, 0.2, 1)))
        prop(paralettes())
        hold(sit, l, seconds = 3f, enter = 1.2f)
    }

    /** Tuck L-sit: como o L-sit, mas com os joelhos dobrados junto ao peito. */
    fun tuckLSit() = motion(View.LADO) {
        val sit = parGrips(Pose(root = v(0, 0.135, -0.02), pitch = 2f))
            .legTo(Side.L, v(0.1, 0.085, 0.38), v(0, 1, 0.3), end = V3.FWD)
            .legTo(Side.R, v(-0.1, 0.085, 0.38), v(0, 1, 0.3), end = V3.FWD)
        val pitch = 6f
        val tuck = parGrips(at(v(0, PAR_H + 0.6f, 0.03), pitch, flex = 6f, neck = -4f, shrug = -0.6f))
            .both(leg = fk(D.dir(132, 0), 128f))
        prop(paralettes())
        hold(sit, tuck, seconds = 3f, enter = 1.2f)
    }

    /** L-sit nas paralelas: apoio com braços estendidos e pernas unidas elevadas até a horizontal. */
    fun lSitParalelas() = motion(View.LADO) {
        val y = 1.15f
        fun grips(p: Pose) = parGrips(p, 0.25f, y)
        val support = grips(at(v(0, y + 0.6f, 0.02), 2f, shrug = -0.5f)).both(leg = fk(D.dir(6, 0), 4f))
        val pitch = 8f
        val l = grips(at(v(0, y + 0.6f, 0.04), pitch, neck = -4f, shrug = -0.6f)).both(leg = fk(D.dir(90 + pitch + 2f, 0), 0f, end = v(0, 0.2, 1)))
        prop(Gear.parallels(y = y, halfWidth = 0.25f, length = 1.1f))
        hold(support, l, seconds = 3f, enter = 1.3f)
    }

    /** Hollow body: deitado de costas, lombar no chão, ombros e pernas estendidas elevados, braços nas orelhas. */
    fun hollowBody() = motion(View.LADO) {
        val flat = Pose(root = v(0, 0.135, 0.15), pitch = -90f)
            .both(arm = fk(D.dir(178, 8), 4f), leg = fk(D.dir(2, 0), 0f, end = v(0, 0.6, 1)))
        val hollow = Pose(root = v(0, 0.135, 0.15), pitch = -86f, flex = 24f, neckFlex = 14f)
            .both(arm = fk(D.dir(170, 8), 4f), leg = fk(D.dir(30, 0), 0f, end = v(0, 0.6, 1)))
        prop(Gear.mat(v(0, 0, 0.05), length = 2.1f))
        hold(flat, hollow, seconds = 3f, enter = 1.2f)
    }

    /** Arch hold: de bruços, eleva braços estendidos, peito e pernas, olhando para o chão. */
    fun archHold() = motion(View.LADO) {
        val flat = Pose(root = v(0, 0.135, -0.15), pitch = 90f, neckFlex = 0f)
            .both(arm = fk(D.dir(178, 175), 4f), leg = fk(D.dir(2, 180), 0f, end = v(0, -1, 0.4)))
        val arch = Pose(root = v(0, 0.135, -0.15), pitch = 90f, flex = -22f, neckFlex = 4f)
            .both(arm = fk(D.dir(162, 172), 4f), leg = fk(D.dir(20, 180), 0f, end = v(0, -1, 0.4)))
        prop(Gear.mat(v(0, 0, -0.05), length = 2.1f))
        hold(flat, arch, seconds = 3f, enter = 1.2f)
    }

    /** Dragon flag: apoiado só na parte alta das costas, corpo reto sobe e desce devagar. */
    fun dragonFlag() = motion(View.LADO) {
        val benchH = 0.44f
        val contact = v(0, benchH + 0.015f, -0.33)
        fun upperBack(s: Skeleton) = s.neck + s.chestRot.apply(v(0, -0.13, -0.115))
        fun body(pitch: Float): Pose {
            val p = Pose(root = v(0, 1, 0), pitch = pitch, neckFlex = -(pitch + 90f) * 0.85f, shrugL = 0.2f, shrugR = 0.2f)
                .both(leg = fk(V3.DOWN, 0f, end = v(0, 0.4, 1)))
                .anchorAt(contact, ::upperBack)
            return p.withArm(Side.L, Ik(v(0.17, benchH - 0.03f, -0.56), pole = v(0.6, 1, 0.3)))
                .withArm(Side.R, Ik(v(-0.17, benchH - 0.03f, -0.56), pole = v(-0.6, 1, 0.3)))
        }
        prop(Gear.flatBench(v(0, 0, 0.0), length = 1.25f, h = benchH))
        repDown(body(-152f), body(-101f), down = 3.0f, up = 1.4f)
    }

    /** Flexão nórdica: ajoelhado com os calcanhares presos no espaldar, desce reto devagar, apoia as mãos e volta. */
    fun flexaoNordica() = motion(View.LADO) {
        val kneeY = 0.07f
        fun kneel(theta: Float, arms: (Pose) -> Pose): Pose {
            val hip = v(0, kneeY, 0) + yz(theta) * Body.THIGH
            var p = Pose(root = hip, pitch = theta, neckFlex = theta * 0.15f)
            p = arms(p).armsInChest()
            for (side in Side.entries) {
                val knee = v(0.1f * side.sign, kneeY, 0f)
                val ankle = v(0.1f * side.sign, 0.075f, -0.43f)
                val h = sk(p).leg(side).root
                p = p.legTo(side, ankle, (knee - (h + ankle) * 0.5f).norm(), end = v(0, -0.15, -1))
            }
            return p
        }
        val chest: (Pose) -> Pose = { it.both(arm = fk(D.dir(28, -35), 125f)) }
        fun reach(theta: Float) = { p: Pose ->
            val s = sk(p)
            val ground = s.arm(Side.L).root.z + 0.16f
            p.armTo(Side.L, v(0.24, 0.09, ground), v(0.4, 0, -1), end = V3.FWD)
                .armTo(Side.R, v(-0.24, 0.09, ground), v(-0.4, 0, -1), end = V3.FWD)
        }
        val top = kneel(0f, chest)
        val d1 = kneel(15f, chest)
        val d2 = kneel(30f, chest)
        val d3 = kneel(44f, chest)
        val low = kneel(58f, chest)
        val prep = kneel(64f) { it.both(arm = fk(D.dir(118, 12), 15f)) }
        val catch = kneel(71f, reach(71f))
        val push = kneel(50f) { it.both(arm = fk(D.dir(40, 10), 30f)) }
        val back1 = kneel(25f, chest)
        prop(Gear.mat(v(0, 0, 0.2), length = 1.6f), espaldar(-0.47f, alongX = true, width = 0.8f, rungs = 9))
        key(top, hold = 0.4f, move = 0.9f, effort = 0.3f, ease = Ease.IN)
        key(d1, hold = 0f, move = 0.8f, effort = 0.6f, ease = Ease.LINEAR)
        key(d2, hold = 0f, move = 0.8f, effort = 0.8f, ease = Ease.LINEAR)
        key(d3, hold = 0f, move = 0.8f, effort = 1f, ease = Ease.LINEAR)
        key(low, hold = 0f, move = 0.4f, effort = 1f, ease = Ease.LINEAR)
        key(prep, hold = 0f, move = 0.35f, effort = 1f)
        key(catch, hold = 0.25f, move = 0.8f, effort = 0.6f)
        key(push, hold = 0f, move = 0.7f, effort = 0.9f, ease = Ease.LINEAR)
        key(back1, hold = 0f, move = 0.6f, effort = 0.9f, ease = Ease.OUT)
    }

    // =====================================================================================
    // Barra fixa e espaldar
    // =====================================================================================

    private const val BAR_Y = 2.25f

    private fun hangGrips(p: Pose, y: Float = BAR_Y, z: Float = 0f, hw: Float = 0.27f) =
        p.withArm(Side.L, Ik(v(hw, y, z), pole = v(1, 0, -0.4), end = V3.UP))
            .withArm(Side.R, Ik(v(-hw, y, z), pole = v(-1, 0, -0.4), end = V3.UP))

    private val HANG_S = v(0, BAR_Y - 0.61f, 0.0)

    private fun hang(pitch: Float, flex: Float, shoulders: V3 = HANG_S): Pose =
        at(shoulders, pitch, flex = flex, neck = -flex * 0.3f, shrug = -0.25f)

    private fun hanging(): Pose = hangGrips(hang(0f, 0f)).both(leg = fk(D.dir(4, 0), 3f, end = v(0, -0.6, 1)))

    /** Elevação de pernas na barra: pernas estendidas até a horizontal, enrolando a pelve no topo. */
    fun elevacaoPernasBarra() = motion(View.LADO) {
        val top = hangGrips(hang(-20f, 14f)).both(leg = fk(D.dir(98, 0), 0f, end = v(0, 0.3, 1)))
        prop(Gear.pullUpBar(BAR_Y))
        rep(hanging(), top, toEnd = 1.1f, back = 1.8f)
    }

    /** Elevação de joelhos na barra: joelhos ao peito e pelve enrolada. */
    fun elevacaoJoelhosBarra() = motion(View.LADO) {
        val top = hangGrips(hang(-24f, 20f)).both(leg = fk(D.dir(122, 0), 118f, end = v(0, -0.3, 1)))
        prop(Gear.pullUpBar(BAR_Y))
        rep(hanging(), top, toEnd = 1.0f, back = 1.7f)
    }

    /** Pernas estendidas apontando para um ponto (bar) a partir do quadril. */
    private fun Pose.legsAt(point: V3, spread: Float = 0.08f, end: V3 = v(0, 0.4, 1)): Pose {
        var p = this
        val s = sk(p)
        for (side in Side.entries) {
            val hip = s.leg(side).root
            val tgt = point + v(spread * side.sign, 0, 0)
            val ankle = hip + (tgt - hip).norm() * 0.862f
            p = p.legTo(side, ankle, s.pelvisRot.apply(V3.FWD), end = s.pelvisRot.apply(end))
        }
        return p
    }

    /** Escolhe a inclinação que deixa o ponto [point] a uma perna de distância do quadril. */
    private fun pitchToReach(point: V3, flex: Float, from: Float, to: Float): Float {
        var best = from; var err = Float.MAX_VALUE
        var pch = from
        while (pch >= to) {
            val p = hang(pch, flex)
            val e = kotlin.math.abs((point - p.root).len() - 0.95f)
            if (e < err) { err = e; best = pch }
            pch -= 1f
        }
        return best
    }

    /** Toes to bar: pernas estendidas sobem até os pés tocarem a barra, tronco enrolado. */
    fun toesToBar() = motion(View.LADO) {
        val flex = 34f
        val touch = v(0, BAR_Y - 0.06f, 0.12)
        val pitch = pitchToReach(touch, flex, -20f, -90f)
        val top = hangGrips(hang(pitch, flex)).legsAt(touch)
        val start = hangGrips(hang(0f, 0f)).both(leg = fk(D.dir(4, 0), 3f, end = v(0, -0.6, 1)))
            .let { it }
        // Mesmo modo (FK) nas pernas das duas poses.
        val startFk = start.legsAt(start.root + v(0, -1, 0.06), end = v(0, -0.6, 1))
        prop(Gear.pullUpBar(BAR_Y))
        rep(startFk, top, toEnd = 1.2f, back = 1.8f, holdEnd = 0.25f)
    }

    /** Limpador de para-brisa: pernas unidas lá em cima, giram de um lado ao outro. */
    fun limpadorDeParaBrisa() = motion(View.FRENTE) {
        val flex = 26f
        val up = v(0, BAR_Y - 0.25f, 0.2)
        val pitch = pitchToReach(up, flex, -20f, -90f)
        val center = hangGrips(hang(pitch, flex)).legsAt(up, spread = 0.07f)
        fun side(deg: Float): Pose {
            val base = hang(pitch, flex).copy(yaw = deg, twist = -deg * 0.85f)
            val p = base.anchorAt(HANG_S)
            // Pernas iguais às do centro (referencial da bacia): só a bacia gira.
            return hangGrips(p.copy(legL = center.legL, legR = center.legR))
        }
        prop(Gear.pullUpBar(BAR_Y))
        key(center, hold = 0.2f, move = 1.1f, effort = 0.7f)
        key(side(62f), hold = 0.3f, move = 1.1f, effort = 1f)
        key(center, hold = 0.2f, move = 1.1f, effort = 0.7f)
        key(side(-62f), hold = 0.3f, move = 1.1f, effort = 1f)
    }

    /** Elevação de pernas no espaldar: de costas para ele, segurando a barra mais alta, costas apoiadas. */
    fun elevacaoPernasEspaldar() = motion(View.LADO) {
        val rungs = 14
        val topY = rungY(rungs - 1)
        val wallZ = -0.2f
        fun grips(p: Pose) = hangGrips(p, topY, wallZ, 0.3f)
        val s0 = v(0, topY - 0.58f, -0.06)
        val hangP = grips(at(s0, 0f, shrug = -0.2f)).both(leg = fk(D.dir(3, 0), 2f, end = v(0, -0.6, 1)))
        val top = grips(at(s0, -10f, flex = 8f, neck = -4f, shrug = -0.2f)).both(leg = fk(D.dir(98, 0), 0f, end = v(0, 0.3, 1)))
        prop(espaldar(wallZ - 0.02f, alongX = true, width = 0.9f, rungs = rungs))
        rep(hangP, top, toEnd = 1.1f, back = 1.8f)
    }

    /** Bandeira humana: mãos afastadas no poste, braço de cima puxa e o de baixo empurra; corpo horizontal. */
    fun bandeiraHumana() = motion(View.FRENTE) {
        val s = v(0.55, 1.18, 0)
        fun flag(roll: Float, legs: Float): Pose {
            val sh = lerp(v(0.42, 1.15, 0), s, ((roll - 56f) / 34f).coerceIn(0f, 1f))
            val p = Pose(root = v(1, 1, 0), roll = roll, neckSide = -roll * 0.1f).anchorAt(sh)
            return p.withArm(Side.L, Ik(v(0.03, 1.58, 0), pole = v(0, 1, -0.4), grip = V3.UP))
                .withArm(Side.R, Ik(v(0.03, 0.76, 0), pole = v(0, -1, -0.4), grip = V3.UP))
                .withLeg(Side.L, Fk(D.dir(legs, 90), 0f, end = v(0, -0.3, 1).norm()))
                .withLeg(Side.R, Fk(D.dir(legs, -90), 0f, end = v(0, -0.3, 1).norm()))
        }
        prop(static(
            Rod(v(0, 0, 0), v(0, 2.5, 0), 0.028f, Palette.METAL),
            box(v(-0.2, 0, -0.2), v(0.2, 0.03, 0.2), Palette.FRAME),
        ))
        hold(flag(56f, 6f), flag(90f, 1f), seconds = 2.6f, enter = 1.4f)
    }
}
