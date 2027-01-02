package br.com.rumoaos5km.motion.library

import br.com.rumoaos5km.kmp.Math
import br.com.rumoaos5km.motion.Body
import br.com.rumoaos5km.motion.Cable
import br.com.rumoaos5km.motion.Fk
import br.com.rumoaos5km.motion.Frame
import br.com.rumoaos5km.motion.mirror
import br.com.rumoaos5km.motion.Gear
import br.com.rumoaos5km.motion.Ik
import br.com.rumoaos5km.motion.Motion
import br.com.rumoaos5km.motion.Palette
import br.com.rumoaos5km.motion.Pose
import br.com.rumoaos5km.motion.Prop
import br.com.rumoaos5km.motion.Rig
import br.com.rumoaos5km.motion.Rod
import br.com.rumoaos5km.motion.Shape
import br.com.rumoaos5km.motion.Side
import br.com.rumoaos5km.motion.V3
import br.com.rumoaos5km.motion.View
import br.com.rumoaos5km.motion.box
import br.com.rumoaos5km.motion.capsule
import br.com.rumoaos5km.motion.rad
import br.com.rumoaos5km.motion.sphere
import br.com.rumoaos5km.motion.static
import br.com.rumoaos5km.motion.v
import kotlin.math.cos
import kotlin.math.sin

/** Animações do grupo Mobilidade. Lista de ids: android/tools/motion-preview/grupos/Mobilidade.txt */
object Mobilidade : MotionGroup {
    override val name = "Mobilidade"
    override val motions: Map<String, () -> Motion> = mapOf(
        // Em pé, membros superiores
        "rotacao-pescoco" to ::rotacaoPescoco,
        "circulo-ombros" to ::circuloOmbros,
        "circulo-bracos" to ::circuloBracos,
        "deslocamento-ombro-bastao" to ::deslocamentoOmbroBastao,
        "deslocamento-ombro-elastico" to ::deslocamentoOmbroElastico,
        "wall-slide" to ::wallSlide,
        "anjo-no-chao" to ::anjoNoChao,
        "band-pull-apart" to ::bandPullApart,
        "rotacao-externa-elastico" to ::rotacaoExternaElastico,
        "rotacao-punhos" to ::rotacaoPunhos,
        "ombro-cars" to ::ombroCars,
        // Quatro apoios
        "gato-vaca" to ::gatoVaca,
        "rotacao-toracica-quatro-apoios" to ::rotacaoToracicaQuatroApoios,
        "passar-a-linha" to ::passarALinha,
        "fire-hydrant" to ::fireHydrant,
        "perdigueiro" to ::perdigueiro,
        "quadril-cars-quatro-apoios" to ::quadrilCarsQuatroApoios,
        "scap-push-up" to ::scapPushUp,
        // No chão
        "livro-aberto" to ::livroAberto,
        "extensao-toracica-rolo" to ::extensaoToracicaRolo,
        "quadril-90-90" to ::quadril9090,
        "ponte-gluteo-ativacao" to ::ponteGluteoAtivacao,
        "clamshell-mini-band" to ::clamshellMiniBand,
        "dead-bug-mobilidade" to ::deadBugMobilidade,
        // Em pé: quadril, joelhos, tornozelos, aquecimento dinâmico
        "rotacao-quadril-em-pe" to ::rotacaoQuadrilEmPe,
        "cossaco-lento" to ::cossacoLento,
        "balanco-perna-frontal" to ::balancoPernaFrontal,
        "balanco-perna-lateral" to ::balancoPernaLateral,
        "avanco-com-rotacao" to ::avancoComRotacao,
        "joelho-na-parede-tornozelo" to ::joelhoNaParedeTornozelo,
        "rotacao-tornozelos" to ::rotacaoTornozelos,
        "rotacao-quadril-circulos" to ::rotacaoQuadrilCirculos,
        "rotacao-joelhos" to ::rotacaoJoelhos,
        "monster-walk" to ::monsterWalk,
        "agachamento-mobilidade-alcance" to ::agachamentoMobilidadeAlcance,
        "elevacao-joelho-caminhando" to ::elevacaoJoelhoCaminhando,
        "calcanhar-gluteo-caminhando" to ::calcanharGluteoCaminhando,
        "chute-reto-caminhando" to ::chuteRetoCaminhando,
        "inchworm" to ::inchworm,
        "worlds-greatest-stretch" to ::worldsGreatestStretch,
        // Rolo de espuma
        "rolo-quadriceps" to ::roloQuadriceps,
        "rolo-banda-iliotibial" to ::roloBandaIliotibial,
        "rolo-dorsal" to ::roloDorsal,
        "rolo-panturrilha" to ::roloPanturrilha,
        "rolo-gluteo" to ::roloGluteo,
        "rolo-toracica" to ::roloToracica,
        "rolo-posteriores" to ::roloPosteriores,
        "rolo-adutores" to ::roloAdutores,
    )

    // =================================================================== Ajudantes

    private const val MAT_Y = 0.016f

    /** Em pé, pés na largura do quadril, joelhos quase estendidos. */
    private fun stand(x: Float = 0.12f, root: V3 = v(0, Body.HIP_Y - 0.012f, 0)): Pose =
        Pose(root = root).both(leg = foot(x, root.z, end = v(0.12, 0, 1).norm()))

    /** Braço [s] (escrito para o lado real, sem espelhar) apontando para direções do MUNDO. */
    private fun armTo(p: Pose, s: Side, upper: V3, fore: V3? = null, grip: V3? = null): Fk {
        val cr = Rig.solve(p).chestRot
        val u = cr.inverseApply(upper.norm())
        if (fore == null) return Fk(u, 0f, grip = grip?.let { cr.inverseApply(it.norm()) })
        val f = cr.inverseApply(fore.norm())
        return Fk(u, Rig.angle(u, f), bendTo = f, grip = grip?.let { cr.inverseApply(it.norm()) })
    }

    /** Perna [s] (lado real) com coxa e canela em direções do MUNDO (convertidas para a bacia). */
    private fun legTo(p: Pose, thigh: V3, shin: V3, end: V3? = null): Fk {
        val pr = Rig.solve(p).pelvisRot
        val t = pr.inverseApply(thigh.norm())
        val c = pr.inverseApply(shin.norm())
        return Fk(t, Rig.angle(t, c), bendTo = c, end = end?.let { pr.inverseApply(it.norm()) })
    }

    /** Espelha uma direção do mundo para o lado direito (x negativo). */
    private fun R(x: Number, y: Number, z: Number) = v(-x.toFloat(), y, z)

    /** Bastão (madeira) entre as mãos. */
    private fun stick(len: Float = 1.5f) = Prop { s ->
        val a = s.hand(Side.L); val b = s.hand(Side.R)
        val c = (a + b) * 0.5f
        val ax = (a - b).norm()
        listOf<Shape>(Rod(c - ax * (len / 2), c + ax * (len / 2), 0.016f, Palette.WOOD))
    }

    /** Elástico entre as mãos (cede um pouco quando as mãos se aproximam). */
    private fun bandHands(rest: Float = 1.1f) = Prop { s ->
        val a = s.hand(Side.L); val b = s.hand(Side.R)
        val d = (a - b).len()
        val sag = ((rest - d) * 0.35f).coerceIn(0f, 0.12f)
        val m = (a + b) * 0.5f + V3.DOWN * sag
        listOf<Shape>(Cable(a, m, 4f, Palette.BAND), Cable(m, b, 4f, Palette.BAND))
    }

    /** Parede "vazada" (contorno + linhas) para não esconder o boneco nas câmeras de trás. */
    private fun wall(z: Float, width: Float = 1.3f, h: Float = 2.1f, x: Float = 0f): Prop {
        val w = width / 2
        val out = mutableListOf<Shape>()
        val zz = z
        out += Rod(v(x - w, 0, zz), v(x - w, h, zz), 0.02f, Palette.FRAME)
        out += Rod(v(x + w, 0, zz), v(x + w, h, zz), 0.02f, Palette.FRAME)
        out += Rod(v(x - w, h, zz), v(x + w, h, zz), 0.02f, Palette.FRAME)
        out += Rod(v(x - w, 0.01, zz), v(x + w, 0.01, zz), 0.02f, Palette.FRAME)
        var y = 0.3f
        while (y < h) { out += Cable(v(x - w, y, zz), v(x + w, y, zz), 1.2f, Palette.FLOOR_LINE + 0x00101010); y += 0.3f }
        return static(out)
    }

    /** Parede lateral (plano y-z) em x fixo. */
    private fun sideWall(x: Float, z0: Float = -0.6f, z1: Float = 0.6f, h: Float = 2.1f): Prop {
        val out = mutableListOf<Shape>()
        out += Rod(v(x, 0, z0), v(x, h, z0), 0.02f, Palette.FRAME)
        out += Rod(v(x, 0, z1), v(x, h, z1), 0.02f, Palette.FRAME)
        out += Rod(v(x, h, z0), v(x, h, z1), 0.02f, Palette.FRAME)
        out += Rod(v(x, 0.01, z0), v(x, 0.01, z1), 0.02f, Palette.FRAME)
        var y = 0.3f
        while (y < h) { out += Cable(v(x, y, z0), v(x, y, z1), 1.2f, Palette.FLOOR_LINE + 0x00101010); y += 0.3f }
        return static(out)
    }

    /** Lista de keys em ciclo com o mesmo tempo. */
    private fun MotionBuilder.loop(poses: List<Pose>, each: Float, effort: Float = 0.6f) {
        poses.forEach { key(it, hold = 0f, move = each, effort = effort, ease = br.com.rumoaos5km.motion.Ease.LINEAR) }
    }

    // =================================================================== Em pé: pescoço, ombros, braços

    /** Gira a cabeça devagar para a direita, volta, e para a esquerda. */
    fun rotacaoPescoco() = motion(View.FRENTE) {
        val base = stand().copy(shrugL = -0.15f, shrugR = -0.15f)
        key(base, hold = 0.3f, move = 1.5f, effort = 0.2f)
        key(base.copy(neckTwist = -68f), hold = 0.9f, move = 1.5f, effort = 0.8f)
        key(base, hold = 0.3f, move = 1.5f, effort = 0.2f)
        key(base.copy(neckTwist = 68f), hold = 0.9f, move = 1.5f, effort = 0.8f)
    }

    /** Ombros sobem, vão para trás, descem e voltam pela frente (2 voltas) e depois o contrário. */
    fun circuloOmbros() = motion(View.DESTAQUE) {
        val base = stand()
        val poses = mutableListOf<Pose>()
        for (dirSign in listOf(-1f, 1f)) repeat(2) {
            for (i in 0 until 8) {
                val th = rad(i * 45f)
                val sh = cos(th)
                val pr = dirSign * sin(th)
                poses += base.copy(shrugL = sh, shrugR = sh, protractL = pr, protractR = pr)
            }
        }
        loop(poses, each = 0.24f, effort = 0.7f)
        hidden += View.CIMA
    }

    /** Braços abertos na altura dos ombros: círculos para frente crescendo, depois para trás. */
    fun circuloBracos() = motion(View.DESTAQUE) {
        val base = stand()
        val poses = mutableListOf<Pose>()
        fun ring(r: Float, forward: Boolean) {
            for (i in 0 until 8) {
                val th = rad(i * 45f)
                val s = if (forward) 1f else -1f
                val d = D.dir(90 + r * cos(th), 88 - s * r * sin(th))
                poses += base.both(arm = fk(d, 4f, grip = V3.FWD))
            }
        }
        listOf(8f, 14f, 22f, 28f).forEach { ring(it, true) }
        listOf(28f, 22f, 14f, 8f).forEach { ring(it, false) }
        loop(poses, each = 0.15f, effort = 0.6f)
    }

    /** Arco do bastão: braços estendidos, da frente do quadril até atrás do corpo e volta. */
    private fun dislocate(alpha: Float, phis: List<Float>, prop: Prop) = motion(View.LADO) {
        val base = stand(0.15f).copy(neckFlex = 0f)
        fun at(phi: Float): Pose {
            val a = rad(alpha); val f = rad(phi)
            val d = v(sin(a), -cos(a) * cos(f), cos(a) * sin(f))
            val rib = if (phi > 150f) -0.3f else 0f
            return base.copy(protractL = rib, protractR = rib, shrugL = if (phi in 120f..280f) 0.5f else 0f, shrugR = if (phi in 120f..280f) 0.5f else 0f)
                .both(arm = fk(d, 0f))
        }
        val path = phis.map(::at)
        val all = path + path.subList(1, path.size - 1).reversed()
        all.forEachIndexed { i, p ->
            val endPoint = i == 0 || i == path.size - 1
            key(p, hold = if (endPoint) 0.4f else 0f, move = 0.75f, effort = if (i in 1 until path.size) 0.8f else 0.3f,
                ease = br.com.rumoaos5km.motion.Ease.LINEAR)
        }
        prop(prop)
    }

    fun deslocamentoOmbroBastao() = dislocate(40f, listOf(22f, 95f, 180f, 255f, 322f), stick(1.5f))

    fun deslocamentoOmbroElastico() = dislocate(47f, listOf(25f, 100f, 180f, 260f, 335f), bandHands(1.55f))

    /** Braços em W → Y (mesmos ângulos na parede e no chão). */
    private fun wArms(p: Pose, az: Float = 98f) = p.both(arm = fk(D.dir(70, az), 105f, bendTo = v(0, 1, -0.12).norm()))
    private fun yArms(p: Pose, az: Float = 98f) = p.both(arm = fk(D.dir(150, az), 12f, bendTo = v(0, 1, -0.12).norm()))

    /** Costas, cabeça e glúteos na parede; braços deslizam de W para Y. */
    fun wallSlide() = motion(View.FRENTE) {
        val base = Pose(root = v(0, 0.93, 0), protractL = -0.9f, protractR = -0.9f)
            .both(leg = foot(0.12, 0.17, end = v(0.12, 0, 1).norm()))
        rep(wArms(base, 114f), yArms(base.copy(shrugL = 0.3f, shrugR = 0.3f), 112f), toEnd = 1.4f, back = 1.6f)
        prop(wall(-0.135f))
    }

    /** Deitado de costas, joelhos dobrados; braços deslizam de W para cima no chão. */
    fun anjoNoChao() = motion(View.CIMA) {
        val base = Pose(root = v(0, 0.135, 0), pitch = -90f, protractL = -0.5f, protractR = -0.5f, neckFlex = -4f)
            .both(leg = foot(0.14, 0.5, pole = v(0.15, 1, 0.3), end = v(0.1, 0, 1).norm()))
        rep(wArms(base), yArms(base), toEnd = 1.5f, back = 1.7f)
        prop(Gear.mat(v(0, 0, 0.1), length = 1.9f))
    }

    /** Elástico à frente do peito; abre os braços até ele encostar no peito. */
    fun bandPullApart() = motion(View.DESTAQUE) {
        val base = stand()
        val start = base.copy(protractL = 0.3f, protractR = 0.3f).both(arm = fk(D.dir(88, 0), 0f))
        val end = base.copy(protractL = -1f, protractR = -1f).both(arm = fk(D.dir(88, 72), 0f))
        rep(start, end, toEnd = 1.0f, back = 1.6f)
        prop(bandHands(0.4f))
    }

    /** Cotovelo direito colado ao corpo a 90°; gira o antebraço para fora contra o elástico (preso à esquerda). */
    fun rotacaoExternaElastico() = motion(View.DESTAQUE) {
        val base = stand()
        val upper = D.dir(6, 60)
        val start = base.side(Side.R, arm = fk(upper, 90f, bendTo = v(-0.5, 0, 0.87).norm()))
        val end = base.side(Side.R, arm = fk(upper, 90f, bendTo = v(0.8, 0, 0.6).norm()))
        rep(start, end, toEnd = 1.1f, back = 1.6f)
        val anchor = v(0.85, 1.12, 0.32)
        prop(
            static(Rod(v(0.85, 0, 0.32), v(0.85, 1.6, 0.32), 0.03f, Palette.FRAME), sphere(anchor, 0.035f, Palette.DARK_METAL)),
            Prop { s -> listOf<Shape>(Cable(anchor, s.hand(Side.R), 4f, Palette.BAND)) },
        )
    }

    /** Dedos entrelaçados à frente do peito, punhos desenhando círculos. */
    fun rotacaoPunhos() = motion(View.DESTAQUE) {
        val base = stand()
        val poses = mutableListOf<Pose>()
        for (dirSign in listOf(1f, -1f)) repeat(2) {
            for (i in 0 until 8) {
                val th = rad(i * 45f) * dirSign
                val e = v(0.95f * sin(th), 0.95f * cos(th) + 0.35f, 0.8f).norm()
                val c = v(0.05f * sin(th), 1.25f + 0.05f * cos(th), 0.3f)
                poses += base.copy(
                    armL = Ik(c + v(0.03, 0, 0), pole = v(0.6, -0.6, -0.5), end = e),
                    armR = Ik(c + v(-0.03, 0, 0), pole = v(-0.6, -0.6, -0.5), end = e),
                )
            }
        }
        loop(poses, each = 0.2f, effort = 0.6f)
        hidden += View.CIMA
    }

    /** Braço direito: sobe pela frente, gira e desce por trás no maior círculo possível; depois o contrário. */
    fun ombroCars() = motion(View.LADO) {
        val base = stand()
        val dirs = listOf(D.dir(4, 0), D.dir(90, 0), D.dir(172, 0), D.dir(150, 110), D.dir(100, 150), D.dir(45, 172))
        fun p(d: V3) = base.side(Side.R, arm = fk(d, 2f))
        val seq = dirs + dirs.drop(1).reversed()
        // Ida (frente → cima → trás) e volta pelo caminho inverso.
        seq.forEachIndexed { i, d -> key(p(d), hold = if (i == 0) 0.4f else 0.05f, move = 0.9f, effort = 0.75f) }
    }

    // =================================================================== Quatro apoios

    private val HAND_Q = 0.56f

    /** Quatro apoios: mãos sob os ombros, joelhos sob o quadril. */
    private fun quad(pitch: Float = 82f, flex: Float = 0f, root: V3 = v(0, 0.49, 0), neck: Float = -14f): Pose =
        Pose(root = root, pitch = pitch, flex = flex, neckFlex = neck)
            .both(
                arm = ik(0.17, 0.035, HAND_Q, pole = v(0.3, 0, -1), end = V3.FWD),
                leg = ik(0.1, 0.06, -0.43, pole = v(0, -1, 0.25), end = v(0, -0.1, -1).norm()),
            )

    fun gatoVaca() = motion(View.LADO) {
        val vaca = quad(pitch = 94f, flex = -24f, neck = -38f)
        val gato = quad(pitch = 58f, flex = 35f, neck = 42f).copy(protractL = 0.6f, protractR = 0.6f)
        key(vaca, hold = 0.7f, move = 2.0f, effort = 0.5f)
        key(gato, hold = 0.7f, move = 2.0f, effort = 0.9f)
        prop(Gear.mat(v(0, 0, 0.1), length = 1.5f))
    }

    /** Mão direita atrás da cabeça: cotovelo vai em direção ao punho esquerdo e abre para o teto. */
    fun rotacaoToracicaQuatroApoios() = motion(View.DESTAQUE) {
        fun p(tw: Float, nt: Float, pole: V3) = quad().copy(twist = tw, neckTwist = nt)
            .copy(armR = Ik(v(-0.07, 0.15, -0.1), Frame.CHEST, pole = pole.norm()))
        rep(p(10f, 8f, v(0.4, -0.3, 1)), p(-42f, -32f, v(-1, 0, -0.3)), toEnd = 1.5f, back = 1.5f)
        prop(Gear.mat(v(0, 0, 0.1), length = 1.5f))
    }

    /** Braço direito abre para o teto e depois passa por baixo do corpo até o ombro apoiar. */
    fun passarALinha() = motion(View.DESTAQUE) {
        val base = quad()
        val sh = Rig.solve(base).arm(Side.R).root
        val floorHand = Ik(v(-0.17, 0.035, HAND_Q), pole = v(-0.3, 0, -1), end = V3.FWD)
        val open = base.copy(twist = -45f, neckTwist = -30f).let { it.copy(armR = Ik(Rig.solve(it).arm(Side.R).root + v(-0.1, 0.6, 0.0), pole = v(-1, 0, -0.3))) }
        val low = base.copy(twist = 10f, neckTwist = 0f, armR = Ik(v(-0.12, 0.12, 0.34), pole = v(-1, 0.4, -0.2)))
        val threadBody = base.copy(root = v(0, 0.47, -0.03), pitch = 110f, twist = 45f, flex = 5f, neckTwist = 30f, neckFlex = -5f)
        val shR = Rig.solve(threadBody).arm(Side.R).root
        val thread = threadBody.copy(armR = Ik(v(shR.x + 0.6f, 0.06f, shR.z - 0.02f), pole = v(0, 1, -0.3), end = v(1, 0, 0)))
            .let { it.copy(armL = Ik(v(0.17, 0.035, HAND_Q), pole = v(1, 0.3, -1), end = V3.FWD)) }
        @Suppress("UNUSED_VARIABLE") val unused = sh
        key(base.copy(armR = floorHand), hold = 0.3f, move = 1.2f, effort = 0.2f)
        key(open, hold = 0.5f, move = 1.0f, effort = 0.8f)
        key(low, hold = 0f, move = 1.2f, effort = 0.4f)
        key(thread, hold = 2.0f, move = 1.4f, effort = 0.9f)
        key(low, hold = 0f, move = 1.0f, effort = 0.4f)
        prop(Gear.mat(v(0, 0, 0.1), length = 1.5f))
    }

    /** Joelho direito sobe para o lado, dobrado, até a altura do quadril. */
    fun fireHydrant() = motion(View.TRAS) {
        val base = quad()
        val down = base.copy(legR = legTo(base, v(0, -1, 0.0), v(0, 0, -1), end = v(0, -0.1, -1)))
        val up = base.copy(legR = legTo(base, R(0.97, -0.12, 0.05), v(0, 0, -1), end = v(0, -0.1, -1)))
        rep(down, up, toEnd = 1.0f, back = 1.5f, holdEnd = 0.5f)
        prop(Gear.mat(v(0, 0, 0.1), length = 1.5f))
    }

    /** Braço direito à frente e perna esquerda atrás; segura e troca. */
    fun perdigueiro() = motion(View.LADO) {
        val base = quad()
        val sk = Rig.solve(base)
        val shR = sk.arm(Side.R).root
        val hipL = sk.leg(Side.L).root
        val a = base.copy(
            armR = Ik(shR + v(0, 0.03, 0.62), pole = v(-0.3, 1, 0), end = v(0, 0.05, 1).norm()),
            legL = Ik(hipL + v(0, 0.02, -0.86), pole = v(0, -1, 0), end = v(0, -1, -0.15).norm()),
        )
        alternate(base, a, toA = 1.3f, back = 1.1f, holdA = 2.0f, holdNeutral = 0.3f)
        prop(Gear.mat(v(0, 0, 0.1), length = 1.5f))
    }

    /** Joelho direito desenha o maior círculo possível; tronco parado. Depois inverte o sentido. */
    fun quadrilCarsQuatroApoios() = motion(View.DESTAQUE) {
        val base = quad()
        val e = v(0, -0.1, -1)
        val pts = listOf(
            R(0, -1, 0.0) to v(0, 0, -1),
            R(0.1, -0.6, 0.79) to v(0, -0.3, -1),
            R(0.75, -0.25, 0.6) to R(0.2, 0, -1),
            R(0.97, -0.15, 0.05) to v(0, 0, -1),
            R(0.72, 0.0, -0.7) to v(0, 0.6, -0.8),
            R(0.12, 0.05, -1) to v(0, 1, -0.1),
            R(0.05, -0.75, -0.65) to v(0, -0.2, -1),
        )
        val poses = pts.map { (t, c) -> base.copy(legR = legTo(base, t, c, end = e)) }
        val seq = poses + poses.drop(1).reversed()
        seq.forEachIndexed { i, p -> key(p, hold = if (i == 0 || i == poses.size - 1) 0.3f else 0f, move = 0.85f, effort = 0.8f) }
        prop(Gear.mat(v(0, 0, 0.1), length = 1.5f))
    }

    /** Prancha alta: escápulas se aproximam (peito desce) e se afastam (costas arredondam). */
    fun scapPushUp() = motion(View.LADO) {
        fun plank(angle: Float, prot: Float, flex: Float): Pose {
            val ankle = v(0, 0.2, -0.78)
            val dir = v(0, sin(rad(angle)), cos(rad(angle)))
            val root = ankle + dir * (Body.THIGH + Body.SHIN)
            return Pose(root = root, pitch = 90f - angle, flex = flex, neckFlex = -8f, protractL = prot, protractR = prot)
                .both(arm = ik(0.2, 0.035, 0.47, pole = v(0.3, 0, -1), end = V3.FWD), leg = fk(V3.DOWN, 0f))
        }
        rep(plank(12.5f, -1f, -2f), plank(18f, 1f, 6f), toEnd = 0.9f, back = 1.2f)
    }

    // =================================================================== No chão (deitado / sentado)

    /** Deitado sobre o lado ESQUERDO, cabeça para +z, de frente para -x (lado direito para cima). */
    private fun sideLying(): Pose = Pose(root = v(0, 0.17, 0), yaw = -90f, roll = -90f, side = 12f, neckSide = -16f)

    /** Rolo de espuma (ao longo de x) num ponto qualquer. */
    private fun roller(c: V3, alongX: Boolean = true): List<Shape> {
        val ax = if (alongX) V3.LEFT else V3.FWD
        return listOf(capsule(c - ax * 0.42f, c + ax * 0.42f, 0.075f, 0xFF2F5D7A.toInt(), extra = 0f))
    }

    /** Deitado de lado, joelhos a 90°: braço de cima abre em arco até o outro lado, olhar acompanha. */
    fun livroAberto() = motion(View.DESTAQUE) {
        val body = sideLying()
        fun legs(p: Pose) = p.copy(
            legL = legTo(p, v(-1, 0, 0), v(0, 0, -1), end = v(-0.4, 0, -1)),
            legR = legTo(p, v(-1, 0, 0), v(0, 0, -1), end = v(-0.4, 0, -1)),
        )
        fun pose(tw: Float, nt: Float, right: (Pose) -> V3): Pose {
            val b = legs(body.copy(twist = tw, neckTwist = nt))
            return b.copy(armL = armTo(b, Side.L, v(-1, -0.06, 0)), armR = armTo(b, Side.R, right(b)))
        }
        val closed = pose(0f, 0f) { b -> val sk = Rig.solve(b); (sk.arm(Side.L).root + v(-0.62, -0.03, 0.0)) - sk.arm(Side.R).root }
        val mid = pose(-38f, -20f) { v(-0.1, 1, 0) }
        val open = pose(-72f, -42f) { v(0.92, -0.4, 0) }
        key(closed, hold = 0.5f, move = 1.1f, effort = 0.2f)
        key(mid, hold = 0f, move = 1.1f, effort = 0.7f)
        key(open, hold = 1.2f, move = 1.1f, effort = 1f)
        key(mid, hold = 0f, move = 1.1f, effort = 0.6f)
        prop(Gear.mat(v(-0.1, 0, 0.2), length = 1.9f, width = 0.8f), static(br.com.rumoaos5km.motion.Ellipsoid(v(-0.02, 0.06, 0.72), br.com.rumoaos5km.motion.Rot.I, v(0.16, 0.06, 0.13), Palette.PAD)))
    }

    /** Rolo sob o meio das costas, mãos atrás da cabeça: estende a parte alta das costas sobre o rolo. */
    fun extensaoToracicaRolo() = motion(View.LADO) {
        val hands = ik(0.07, 0.15, -0.09, frame = Frame.CHEST, pole = v(0.35, 0.3, 1).norm())
        val feet = foot(0.15, 0.42, pole = v(0.1, 1, 0.3), end = v(0.1, 0, 1).norm())
        val start = Pose(root = v(0, 0.125, 0), pitch = -71f, flex = 5f, neckFlex = 12f).both(arm = hands, leg = feet)
        val end = Pose(root = v(0, 0.125, 0), pitch = -50f, flex = -35f, neckFlex = -12f).both(arm = hands, leg = feet)
        rep(start, end, toEnd = 1.6f, back = 1.6f, holdEnd = 1.0f)
        // O rolo fica sempre sob o meio das costas (rola um pouco junto).
        prop(Prop { sk -> roller(v(0, 0.075, (sk.neck + sk.chestRot.apply(v(0, -0.16, -0.118))).z)) }, Gear.mat(v(0, 0, -0.1), length = 1.9f))
    }

    /** Sentado com as pernas a 90°/90°: gira os joelhos para o outro lado trocando as pernas. */
    fun quadril9090() = motion(View.DESTAQUE) {
        val base = Pose(root = v(0, 0.09, 0), pitch = -6f, neckFlex = 6f)
            .both(arm = ik(0.23, 0.035, -0.28, pole = v(0.4, 0, -1), end = v(0.2, 0, -1).norm()))
        val ay = 0.064f
        // A: perna esquerda à frente (rotação externa), direita ao lado (rotação interna).
        val A = base.copy(
            yaw = 10f,
            legL = Ik(v(-0.06, ay, 0.6), pole = v(1, 0.15, 0.5).norm(), end = v(0.3, 0.2, 1).norm()),
            legR = Ik(v(-0.68, ay, -0.16), pole = v(-1, 0.15, 0.4).norm(), end = v(-0.6, 0.2, -1).norm()),
        )
        val B = A.mirrored()
        val mid = base.copy(
            legL = Ik(v(0.3, ay, 0.24), pole = v(0.2, 1, 0.4).norm(), end = v(0.1, -0.05, 1).norm()),
            legR = Ik(v(-0.3, ay, 0.24), pole = v(-0.2, 1, 0.4).norm(), end = v(-0.1, -0.05, 1).norm()),
        )
        key(A, hold = 1.0f, move = 1.0f, effort = 0.5f)
        key(mid, hold = 0f, move = 1.0f, effort = 0.8f)
        key(B, hold = 1.0f, move = 1.0f, effort = 0.5f)
        key(mid, hold = 0f, move = 1.0f, effort = 0.8f)
        prop(Gear.mat(v(0, 0, 0.1), length = 1.6f, width = 1.2f))
    }

    /** Deitado de costas: sobe o quadril até alinhar joelhos, quadril e ombros; segura 2 s. */
    fun ponteGluteoAtivacao() = motion(View.LADO) {
        val feet = foot(0.13, 0.36, pole = v(0.15, 1, 0.4), end = v(0.08, 0, 1).norm())
        fun at(a: Float): Pose {
            val neck = v(0, 0.125, -Body.TORSO)
            val root = neck + v(0, sin(rad(a)), cos(rad(a))) * Body.TORSO
            val p = Pose(root = root, pitch = -90f - a, neckFlex = a * 0.9f).both(leg = feet)
            return p.copy(armL = armTo(p, Side.L, v(0.18, -0.12, 1)), armR = armTo(p, Side.R, v(-0.18, -0.12, 1)))
        }
        rep(at(0f), at(29f), toEnd = 1.0f, back = 1.6f, holdEnd = 2.0f)
        prop(Gear.mat(v(0, 0, -0.1), length = 1.9f))
    }

    /** Deitado de lado com mini band: abre o joelho de cima mantendo os pés juntos. */
    fun clamshellMiniBand() = motion(View.DESTAQUE) {
        val body = sideLying().copy(neckSide = -4f)
        val sk = Rig.solve(body)
        val thigh = v(-0.707, 0, -0.707); val shin = v(0.707, 0, -0.707)
        val ankleL = sk.leg(Side.L).root + thigh * Body.THIGH + shin * Body.SHIN
        val ankleR = ankleL + v(0, 0.11, 0)
        val legL = Ik(ankleL, pole = v(-1, -0.15, 0).norm(), end = v(-0.3, 0, -1).norm())
        fun pose(pole: V3) = body.copy(
            legL = legL,
            legR = Ik(ankleR, pole = pole.norm(), end = v(-0.3, 0, -1).norm()),
            armL = armTo(body, Side.L, v(0, -0.02, 1)),
            armR = Ik(v(-0.16, 0.13, 0.02), Frame.PELVIS, pole = v(-0.6, 0.4, -1).norm()),
        )
        rep(pose(v(-1, -0.1, 0)), pose(v(-0.55, 0.85, 0)), toEnd = 1.0f, back = 1.5f, holdEnd = 1.0f)
        prop(Gear.miniBand(), Gear.mat(v(-0.1, 0, 0.1), length = 1.9f, width = 0.8f))
    }

    /** Deitado de costas, braços para o teto e joelhos a 90°: estende braço direito e perna esquerda. */
    fun deadBugMobilidade() = motion(View.LADO) {
        val base = Pose(root = v(0, 0.125, 0), pitch = -90f, neckFlex = 6f)
            .both(arm = fk(D.dir(90, 4), 0f), leg = fk(V3.FWD, 90f, bendTo = V3.DOWN))
        val a = base
            .side(Side.R, arm = fk(D.dir(168, 6), 0f))
            .side(Side.L, leg = fk(D.dir(14, 0), 3f))
        alternate(base, a, toA = 1.3f, back = 1.1f, holdA = 0.6f, holdNeutral = 0.3f)
        prop(Gear.mat(v(0, 0, -0.1), length = 1.9f))
    }

    // =================================================================== Em pé: membros inferiores

    /** Mão esquerda apoiada numa parede à esquerda (x = 0,6). */
    private val WALL_HAND_L = ik(0.56, 1.22, 0.06, pole = v(0.2, -1, -0.6), end = v(0.3, 1, 0.2).norm())

    /** Braços pendurados (IK no mundo, para poder trocar de alvo sem salto). */
    private fun hangL(z: Float = 0.03f) = ik(0.21, 0.83, z, pole = v(0.3, 0, -1))

    /** Abrir o portão: joelho direito sobe à frente, abre para o lado e desce; depois o sentido inverso. */
    fun rotacaoQuadrilEmPe() = motion(View.DESTAQUE) {
        val base = Pose(root = v(0, Body.HIP_Y, 0)).side(Side.L, arm = WALL_HAND_L, leg = foot(0.11, 0.0, end = v(0.1, 0, 1).norm()))
        val down = v(0, -1, 0)
        val pts = listOf(
            v(0, -1, 0.02) to down,
            v(0, 0.02, 1) to down,
            R(0.68, 0.02, 0.73) to down,
            R(1, 0.0, 0.08) to down,
            R(0.6, -0.8, 0.02) to down,
        )
        val poses = pts.map { (t, c) -> base.copy(legR = legTo(base, t, c, end = v(0, 0, 1))) }
        val seq = poses + poses.first() + poses.drop(1).reversed()
        seq.forEachIndexed { i, p ->
            val rest = i == 0 || i == poses.size
            key(p, hold = if (rest) 0.3f else 0.05f, move = 0.85f, effort = if (rest) 0.3f else 0.9f)
        }
        prop(sideWall(0.6f))
        hidden += View.CIMA
    }

    /** Pernas bem afastadas: desce para a direita (perna esquerda estendida, ponta do pé para cima), passa pelo meio e vai para a esquerda. */
    fun cossacoLento() = motion(View.FRENTE) {
        val hands = ik(0.04, -0.26, 0.3, frame = Frame.CHEST, pole = v(1, -0.6, 0).norm(), end = v(-0.3, 1, 0.3).norm())
        val toesOut = v(0.4, 0, 1).norm()
        val mid = Pose(root = v(0, 0.62, -0.06), pitch = 26f, flex = 6f, neckFlex = -18f)
            .both(arm = hands, leg = foot(0.55, 0.0, pole = v(0.6, 0.1, 1).norm(), end = toesOut))
        val right = Pose(root = v(-0.3, 0.42, -0.1), pitch = 32f, flex = 8f, neckFlex = -22f, roll = 4f)
            .both(arm = hands)
            .copy(
                legR = Ik(v(-0.55, Body.ANKLE_Y, 0), pole = v(-0.6, 0.1, 1).norm(), end = v(-0.4, 0, 1).norm()),
                legL = Ik(v(0.55, Body.ANKLE_Y + 0.01f, 0), pole = v(0, 1, 0.3).norm(), end = v(0.2, 0.85, 0.45).norm()),
            )
        key(mid, hold = 0.1f, move = 1.6f, effort = 0.5f)
        key(right, hold = 0.8f, move = 1.6f, effort = 1f)
        key(mid, hold = 0.1f, move = 1.6f, effort = 0.5f)
        key(right.mirrored(), hold = 0.8f, move = 1.6f, effort = 1f)
    }

    /** De lado para a parede (mão esquerda nela): perna direita balança para frente e para trás, cada vez mais alto. */
    fun balancoPernaFrontal() = motion(View.LADO) {
        val base = Pose(root = v(0, Body.HIP_Y, 0)).side(Side.L, arm = WALL_HAND_L, leg = foot(0.11, 0.0, end = v(0.1, 0, 1).norm()))
            .side(Side.R, arm = fk(D.dir(20, 0), 25f))
        fun leg(d: V3, bend: Float) = base.side(Side.R, leg = fk(d, bend))
        val mid = leg(D.dir(2, 0), 24f)
        for ((f, b) in listOf(45f to 22f, 62f to 30f, 78f to 36f)) {
            key(leg(D.dir(f, 0), 6f).side(Side.R, arm = fk(D.dir(25, 180), 15f)), hold = 0.06f, move = 0.32f, effort = 0.9f, ease = br.com.rumoaos5km.motion.Ease.IN)
            key(mid, hold = 0f, move = 0.32f, effort = 0.6f, ease = br.com.rumoaos5km.motion.Ease.OUT)
            key(leg(D.dir(b, 180), 12f).side(Side.R, arm = fk(D.dir(30, 0), 20f)), hold = 0.06f, move = 0.32f, effort = 0.9f, ease = br.com.rumoaos5km.motion.Ease.IN)
            key(mid, hold = 0f, move = 0.32f, effort = 0.6f, ease = br.com.rumoaos5km.motion.Ease.OUT)
        }
        prop(sideWall(0.6f))
        hidden += View.CIMA
    }

    /** De frente para a parede (mãos nela): perna direita balança para o lado e cruza à frente do corpo. */
    fun balancoPernaLateral() = motion(View.TRAS) {
        val base = Pose(root = v(0, Body.HIP_Y, 0), pitch = 4f)
            .both(arm = ik(0.24, 1.3, 0.5, pole = v(0.6, -1, -0.3).norm(), end = v(0, 1, 0.3).norm()))
            .side(Side.L, leg = foot(0.11, 0.0, end = v(0.1, 0, 1).norm()))
        fun leg(d: V3, bend: Float) = base.side(Side.R, leg = fk(d, bend))
        val mid = leg(D.dir(2, 0), 22f)
        for ((o, c) in listOf(26f to 22f, 38f to 30f, 48f to 36f)) {
            key(leg(D.dir(o, 92), 4f), hold = 0.06f, move = 0.32f, effort = 0.9f, ease = br.com.rumoaos5km.motion.Ease.IN)
            key(mid, hold = 0f, move = 0.32f, effort = 0.6f, ease = br.com.rumoaos5km.motion.Ease.OUT)
            key(leg(D.dir(c, -38), 8f), hold = 0.06f, move = 0.32f, effort = 0.9f, ease = br.com.rumoaos5km.motion.Ease.IN)
            key(mid, hold = 0f, move = 0.32f, effort = 0.6f, ease = br.com.rumoaos5km.motion.Ease.OUT)
        }
        prop(wall(0.62f))
    }

    /** Passo à frente em avanço, gira o tronco para o lado da perna da frente com os braços estendidos; volta e troca. */
    fun avancoComRotacao() = motion(View.DESTAQUE) {
        val arms = fk(D.dir(88, -6), 0f)
        val stand = Pose(root = v(0, Body.HIP_Y - 0.01f, 0)).both(arm = arms)
            .copy(legL = foot(0.12, 0.0, end = v(0.1, 0, 1).norm()), legR = foot(-0.12, 0.0, end = v(-0.1, 0, 1).norm()))
        val lift = stand.copy(root = v(0, 0.93, 0.12), legR = Ik(v(-0.12, 0.3, 0.38), pole = v(0, 0, 1), end = v(0, -0.3, 1).norm()))
        val lunge = stand.copy(
            root = v(0, 0.52, 0.32), pitch = 4f,
            legR = Ik(v(-0.12, Body.ANKLE_Y, 0.78), pole = v(-0.1, 0, 1).norm(), end = v(-0.1, 0, 1).norm()),
            legL = Ik(v(0.12, 0.15, 0.02), pole = v(0, -0.5, 1).norm(), end = v(0, -0.55, 1).norm()),
        )
        val twist = lunge.copy(twist = -58f, neckTwist = -12f)
        fun side(m: Boolean) {
            fun f(p: Pose) = if (m) p.mirrored() else p
            key(f(stand), hold = 0.2f, move = 0.5f, effort = 0.2f)
            key(f(lift), hold = 0f, move = 0.6f, effort = 0.4f)
            key(f(lunge), hold = 0.15f, move = 1.0f, effort = 0.8f)
            key(f(twist), hold = 0.7f, move = 1.0f, effort = 1f)
            key(f(lunge), hold = 0.1f, move = 0.7f, effort = 0.8f)
            key(f(lift), hold = 0f, move = 0.5f, effort = 0.4f)
        }
        side(false); side(true)
    }

    /** Pé direito a um palmo da parede: leva o joelho até tocar a parede sem tirar o calcanhar do chão. */
    fun joelhoNaParedeTornozelo() = motion(View.LADO) {
        val wallZ = 0.31f
        val hands = ik(0.22, 1.2, wallZ - 0.05f, pole = v(0.6, -1, -0.3).norm(), end = v(0, 1, 0.3).norm())
        fun p(root: V3, pitch: Float) = Pose(root = root, pitch = pitch).both(arm = hands).copy(
            legR = Ik(v(-0.1, Body.ANKLE_Y, 0), pole = v(-0.08, 0, 1).norm(), end = v(-0.1, 0, 1).norm()),
            legL = Ik(v(0.12, Body.ANKLE_Y, -0.45), pole = v(0.1, 0, 1).norm(), end = v(0.1, 0, 1).norm()),
        )
        rep(p(v(0, 0.9, -0.17), 4f), p(v(0, 0.78, -0.06), 8f), toEnd = 1.1f, back = 1.4f, holdEnd = 0.4f)
        prop(wall(wallZ))
    }

    /** Em pé com apoio na parede: pé direito no ar desenhando círculos com os dedos; depois o outro sentido. */
    fun rotacaoTornozelos() = motion(View.DESTAQUE) {
        val base = Pose(root = v(0, Body.HIP_Y, 0)).side(Side.L, arm = WALL_HAND_L, leg = foot(0.11, 0.0, end = v(0.1, 0, 1).norm()))
        val poses = mutableListOf<Pose>()
        for (dirSign in listOf(1f, -1f)) repeat(2) {
            for (i in 0 until 8) {
                val th = rad(i * 45f) * dirSign
                val e = v(-0.75f * sin(th), 0.75f * cos(th) - 0.1f, 1f).norm()
                poses += base.copy(legR = Fk(D.dir(52, 0), 52f, end = e))
            }
        }
        loop(poses, each = 0.24f, effort = 0.7f)
        prop(sideWall(0.6f))
    }

    /** Mãos na cintura, joelhos levemente dobrados: o quadril desenha círculos amplos (cabeça e pés parados). */
    fun rotacaoQuadrilCirculos() = motion(View.DESTAQUE) {
        val hands = ik(0.17, 0.12, 0.0, frame = Frame.PELVIS, pole = v(1, 0, -0.6).norm(), end = v(0, -1, 0.3).norm())
        val poses = mutableListOf<Pose>()
        for (dirSign in listOf(1f, -1f)) repeat(2) {
            for (i in 0 until 8) {
                val th = rad(i * 45f) * dirSign
                val sx = sin(th); val cz = cos(th)
                poses += Pose(
                    root = v(0.11f * sx, 0.9f, 0.09f * cz),
                    roll = -10f * sx, side = 17f * sx, pitch = -10f * cz, flex = 16f * cz,
                ).both(arm = hands, leg = foot(0.16, 0.0, pole = v(0.2, 0, 1).norm(), end = v(0.15, 0, 1).norm()))
            }
        }
        loop(poses, each = 0.3f, effort = 0.7f)
    }

    /** Pés juntos, mãos sobre os joelhos: os joelhos juntos fazem pequenos círculos. */
    fun rotacaoJoelhos() = motion(View.DESTAQUE) {
        val poses = mutableListOf<Pose>()
        for (dirSign in listOf(1f, -1f)) repeat(2) {
            for (i in 0 until 8) {
                val th = rad(i * 45f) * dirSign
                val sx = sin(th); val cz = cos(th)
                val body = Pose(root = v(0.05f * sx, 0.79f + 0.015f * cz, -0.14f + 0.03f * cz), pitch = 50f, flex = 14f, neckFlex = -28f)
                    .both(leg = foot(0.07, 0.0, end = v(0.05, 0, 1).norm()))
                    .let { it.copy(legL = (it.legL as Ik).copy(pole = v(0.12f + 0.9f * sx, 0, 1).norm()), legR = (it.legR as Ik).copy(pole = v(-0.12f + 0.9f * sx, 0, 1).norm())) }
                val sk = Rig.solve(body)
                fun onKnee(sd: Side) = sk.leg(sd).mid + v(0.01f * sd.sign, 0.05, 0.06)
                val kl = onKnee(Side.L); val kr = onKnee(Side.R)
                poses += body.copy(
                    armL = Ik(kl, pole = v(1, 0, -0.4).norm(), end = v(0, -0.6, 1).norm()),
                    armR = Ik(kr, pole = v(-1, 0, -0.4).norm(), end = v(0, -0.6, 1).norm()),
                )
            }
        }
        loop(poses, each = 0.28f, effort = 0.7f)
    }

    /** Semiagachamento com mini band: passos laterais mantendo a tensão (2 para a direita, 2 para a esquerda). */
    fun monsterWalk() = motion(View.FRENTE) {
        val hands = ik(0.05, -0.3, 0.3, frame = Frame.CHEST, pole = v(1, -0.6, -0.2).norm(), end = v(-0.4, 0.2, 1).norm())
        val toes = v(0.12, 0, 1).norm()
        fun p(cx: Float, lx: Float, ly: Float, rx: Float, ry: Float): Pose =
            Pose(root = v(cx, 0.8, -0.08), pitch = 20f, flex = 2f, neckFlex = -14f).both(arm = hands).copy(
                legL = Ik(v(lx, ly, 0), pole = v(0.3, 0, 1).norm(), end = toes),
                legR = Ik(v(rx, ry, 0), pole = v(-0.3, 0, 1).norm(), end = v(-0.12, 0, 1).norm()),
            )
        val y0 = Body.ANKLE_Y; val up = 0.16f
        val seq = mutableListOf<Pose>()
        var l = 0.15f; var r = -0.15f
        repeat(2) {
            seq += p((l + r) / 2, l, y0, r, y0)
            seq += p((l + r) / 2 - 0.05f, l, y0, r - 0.11f, up)
            r -= 0.22f
            seq += p((l + r) / 2, l, y0, r, y0)
            seq += p((l + r) / 2 - 0.05f, l - 0.11f, up, r, y0)
            l -= 0.22f
        }
        repeat(2) {
            seq += p((l + r) / 2, l, y0, r, y0)
            seq += p((l + r) / 2 + 0.05f, l + 0.11f, up, r, y0)
            l += 0.22f
            seq += p((l + r) / 2, l, y0, r, y0)
            seq += p((l + r) / 2 + 0.05f, l, y0, r + 0.11f, up)
            r += 0.22f
        }
        seq.forEachIndexed { i, ps -> key(ps, hold = if (i % 2 == 0) 0.08f else 0f, move = 0.32f, effort = 0.85f) }
        prop(Gear.miniBand())
    }

    /** Agachamento profundo, cotovelos empurrando os joelhos: um braço sobe girando o tronco, depois o outro. */
    fun agachamentoMobilidadeAlcance() = motion(View.DESTAQUE) {
        val prayer = ik(0.03, -0.24, 0.27, frame = Frame.CHEST, pole = v(1, -0.7, 0).norm(), end = v(-0.2, 1, 0.3).norm())
        val squat = Pose(root = v(0, 0.33, -0.13), pitch = 34f, flex = 14f, neckFlex = -16f)
            .both(arm = prayer, leg = foot(0.23, 0.0, pole = v(0.7, 0.2, 1).norm(), end = v(0.35, 0, 1).norm()))
        val reach = squat.copy(twist = -42f, neckTwist = -25f, neckFlex = -30f)
            .side(Side.R, arm = ik(0.2, 0.56, -0.02, frame = Frame.CHEST, pole = v(1, 0, -0.5).norm(), end = V3.UP))
        alternate(squat, reach, toA = 1.2f, back = 1.0f, holdA = 1.0f, holdNeutral = 0.3f)
    }

    /** Sequência alternada com pose intermediária: N → M → A → M → N' → M' → A' → M'. */
    private fun MotionBuilder.alternateVia(n: Pose, m: Pose, a: Pose, toA: Float, holdA: Float, holdN: Float = 0.15f) {
        for (p in listOf(Triple(n, m, a), Triple(n.mirrored(), m.mirrored(), a.mirrored()))) {
            key(p.first, hold = holdN, move = toA * 0.45f, effort = 0.2f)
            key(p.second, hold = 0f, move = toA * 0.55f, effort = 0.6f)
            key(p.third, hold = holdA, move = toA * 0.55f, effort = 1f)
            key(p.second, hold = 0f, move = toA * 0.45f, effort = 0.5f)
        }
    }

    /** Abraça o joelho direito ao peito subindo na ponta do pé esquerdo; solta e troca (no lugar). */
    fun elevacaoJoelhoCaminhando() = motion(View.LADO) {
        val n = Pose(root = v(0, Body.HIP_Y - 0.01f, 0)).copy(
            armL = hangL(), armR = mirror(hangL()),
            legL = foot(0.11, 0.0, end = v(0.08, 0, 1).norm()), legR = foot(-0.11, 0.0, end = v(-0.08, 0, 1).norm()),
        )
        val body = n.copy(
            root = v(0, Body.HIP_Y + 0.045f, 0.0),
            legL = Ik(v(0.11, 0.15, -0.03), pole = v(0, 0, 1), end = v(0.05, -0.6, 1).norm()),
            legR = Ik(v(-0.11, 0.84, 0.22), pole = v(0, 1, 1).norm(), end = v(0, -0.5, 1).norm()),
        )
        val sk = Rig.solve(body)
        val sh = lerpV(sk.leg(Side.R).mid, sk.leg(Side.R).end, 0.3f) + v(0, 0, 0.07)
        val a = body.copy(
            armL = Ik(sh + v(0.06, 0, 0), pole = v(1, -0.3, -0.3).norm(), end = v(-1, -0.3, 0).norm()),
            armR = Ik(sh + v(-0.09, -0.04, 0), pole = v(-1, -0.3, -0.3).norm(), end = v(1, -0.3, 0).norm()),
        )
        val m = lerpPoseSafe(n, a, 0.5f).copy(legR = Ik(v(-0.11, 0.35, 0.2), pole = v(0, 0.3, 1).norm(), end = v(0, -0.4, 1).norm()))
        alternateVia(n, m, a, toA = 1.3f, holdA = 0.6f)
    }

    /** Segura o pé de trás e leva o calcanhar ao glúteo, braço oposto para cima; solta e troca. */
    fun calcanharGluteoCaminhando() = motion(View.LADO) {
        val n = Pose(root = v(0, Body.HIP_Y - 0.01f, 0)).copy(
            armL = hangL(), armR = mirror(hangL()),
            legL = foot(0.11, 0.0, end = v(0.08, 0, 1).norm()), legR = foot(-0.11, 0.0, end = v(-0.08, 0, 1).norm()),
        )
        val ankle = v(-0.1, 0.9, -0.21)
        val a = n.copy(
            legR = Ik(ankle, pole = v(0, -1, 0.15).norm(), end = v(0, 0.35, -1).norm()),
            armR = Ik(ankle + v(-0.02, 0.0, -0.06), pole = v(-0.4, 0, -1).norm(), end = v(0, -0.5, -1).norm()),
            armL = Ik(v(0.2, 2.02, 0.06), pole = v(1, 0, 0)),
        )
        val m = n.copy(
            legR = Ik(v(-0.1, 0.45, -0.3), pole = v(0, -1, 0.2).norm(), end = v(0, -0.2, -1).norm()),
            armR = Ik(v(-0.24, 0.85, -0.22), pole = v(-0.4, 0, -1).norm()),
            armL = Ik(v(0.62, 1.35, 0.1), pole = v(0.3, -1, -0.3).norm()),
        )
        alternateVia(n, m, a, toA = 1.3f, holdA = 1.2f)
    }

    /** Braço direito à frente na altura do ombro; chuta a perna esquerda estendida em direção à mão; troca. */
    fun chuteRetoCaminhando() = motion(View.LADO) {
        val n = Pose(root = v(0, Body.HIP_Y - 0.01f, 0)).copy(
            armL = hangL(), armR = mirror(hangL()),
            legL = foot(0.11, 0.0, end = v(0.08, 0, 1).norm()), legR = foot(-0.11, 0.0, end = v(-0.08, 0, 1).norm()),
        )
        val a = n.copy(
            pitch = -6f,
            armR = Ik(v(-0.08, 1.4, 0.55), pole = v(-0.3, -1, 0).norm(), end = v(0, 0, 1)),
            armL = Ik(v(0.24, 0.9, -0.18), pole = v(0.3, 0, -1).norm()),
            legL = Ik(v(0.02, 0.86, 0.83), pole = v(0, 1, 0.3).norm(), end = v(0, 0.6, 1).norm()),
        )
        val m = lerpPoseSafe(n, a, 0.5f).copy(legL = Ik(v(0.05, 0.3, 0.6), pole = v(0, 0.5, 1).norm(), end = v(0, 0.2, 1).norm()))
        alternateVia(n, m, a, toA = 1.0f, holdA = 0.25f)
    }

    private fun lerpV(a: V3, b: V3, t: Float) = a + (b - a) * t
    private fun lerpPoseSafe(a: Pose, b: Pose, t: Float) = br.com.rumoaos5km.motion.lerpPose(a, b, t)

    // =================================================================== Sequências longas

    /** Em pé → mãos ao chão → caminha com as mãos até a prancha → caminha com os pés até as mãos → sobe → volta andando. */
    fun inchworm() = motion(View.LADO) {
        val hx = 0.17f
        /** Corpo conforme a distância mãos–pés: 0,4 m = dobrado sobre as pernas, 1,42 m = prancha. */
        fun body(f: Float, h: Float): Pose {
            val t = ((h - f - 0.4f) / 0.98f).coerceIn(0f, 1f)
            return Pose(
                root = v(0, 0.85f + (0.43f - 0.85f) * Math.pow(t.toDouble(), 1.2).toFloat(), f - 0.05f + 0.85f * t),
                pitch = 115f - 43f * t, flex = 40f * (1 - t), neckFlex = 12f * (1 - t) - 10f * t,
            )
        }
        fun toesOf(f: Float, h: Float) = ((h - f - 0.4f) / 0.98f).coerceIn(0f, 1f)
        fun legs(p: Pose, lz: Float, rz: Float, toes: Float, liftL: Boolean = false, liftR: Boolean = false): Pose {
            fun one(x: Float, z: Float, lift: Boolean, sx: Float): Ik {
                val y = Body.ANKLE_Y + 0.05f * toes + if (lift) 0.12f else 0f
                return Ik(v(x, y, z - 0.03f * toes), pole = v(0.1f * sx, 0, 1).norm(), end = v(0.08f * sx, -0.9f * toes, 1).norm())
            }
            return p.copy(legL = one(0.1f, lz, liftL, 1f), legR = one(-0.1f, rz, liftR, -1f))
        }
        fun hands(p: Pose, lz: Float, rz: Float, liftL: Boolean = false, liftR: Boolean = false) = p.copy(
            armL = Ik(v(hx, if (liftL) 0.14f else 0.035f, lz), pole = v(0.3, 0, -1).norm(), end = V3.FWD),
            armR = Ik(v(-hx, if (liftR) 0.14f else 0.035f, rz), pole = v(-0.3, 0, -1).norm(), end = V3.FWD),
        )
        fun quadruped(fl: Float, fr: Float, hl: Float, hr: Float, liftHL: Boolean = false, liftHR: Boolean = false, liftFL: Boolean = false, liftFR: Boolean = false): Pose {
            val f = (fl + fr) / 2; val h = (hl + hr) / 2
            return hands(legs(body(f, h), fl, fr, toesOf(f, h), liftFL, liftFR), hl, hr, liftHL, liftHR)
        }
        fun standAt(lz: Float, rz: Float, liftL: Boolean = false, liftR: Boolean = false): Pose {
            val z = (lz + rz) / 2
            val p = Pose(root = v(0, Body.HIP_Y - 0.015f - 0.1f * kotlin.math.abs(lz - rz) - (if (liftL || liftR) 0.02f else 0f), z)).copy(
                armL = Ik(v(0.21, 0.83, z + 0.03f), pole = v(0.3, 0, -1).norm()),
                armR = Ik(v(-0.21, 0.83, z + 0.03f), pole = v(-0.3, 0, -1).norm()),
            )
            return legs(p, lz, rz, 0f, liftL, liftR)
        }
        val seq = mutableListOf<Pair<Pose, Float>>()
        val h0 = 0.4f; val hEnd = 1.38f; val fEnd = 0.76f
        /** Meio do caminho entre em pé e mãos no chão (mãos na altura das canelas). */
        fun halfFold(f: Float) = Pose(root = v(0, 0.9, f - 0.07f), pitch = 70f, flex = 24f, neckFlex = 10f).let {
            legs(it, f, f, 0f).copy(
                armL = Ik(v(0.19, 0.42, f + 0.3f), pole = v(0.3, 0, -1).norm()),
                armR = Ik(v(-0.19, 0.42, f + 0.3f), pole = v(-0.3, 0, -1).norm()),
            )
        }
        seq += standAt(0f, 0f) to 0.4f
        seq += halfFold(0f) to 0f
        seq += quadruped(0f, 0f, h0, h0) to 0.3f
        var hl = h0; var hr = h0
        for (i in 1..3) {
            val tgt = h0 + (hEnd - h0) * i / 3
            seq += quadruped(0f, 0f, (hl + tgt) / 2, hr, liftHL = true) to 0f; hl = tgt
            seq += quadruped(0f, 0f, hl, hr) to 0f
            seq += quadruped(0f, 0f, hl, (hr + tgt) / 2, liftHR = true) to 0f; hr = tgt
            seq += quadruped(0f, 0f, hl, hr) to (if (i == 3) 0.6f else 0f)
        }
        var fl = 0f; var fr = 0f
        for (i in 1..3) {
            val tgt = fEnd * i / 3
            seq += quadruped((fl + tgt) / 2, fr, hEnd, hEnd, liftFL = true) to 0f; fl = tgt
            seq += quadruped(fl, fr, hEnd, hEnd) to 0f
            seq += quadruped(fl, (fr + tgt) / 2, hEnd, hEnd, liftFR = true) to 0f; fr = tgt
            seq += quadruped(fl, fr, hEnd, hEnd) to (if (i == 3) 0.3f else 0f)
        }
        // Sobe e volta andando para trás até o ponto de partida.
        seq += halfFold(fEnd) to 0f
        seq += standAt(fEnd, fEnd) to 0.3f
        var l = fEnd; var r = fEnd
        for (i in 1..2) {
            val tgt = fEnd * (2 - i) / 2
            seq += standAt((l + tgt) / 2, r, liftL = true) to 0f; l = tgt
            seq += standAt(l, r) to 0f
            seq += standAt(l, (r + tgt) / 2, liftR = true) to 0f; r = tgt
            seq += standAt(l, r) to 0f
        }
        seq.removeAt(seq.size - 1)
        seq.forEachIndexed { i, (p, h) ->
            val mv = when (i) { 0 -> 0.7f; 1 -> 0.6f; 2 -> 0.6f; seq.size - 1 -> 0.45f; else -> 0.42f }
            key(p, hold = h, move = mv, effort = 0.7f)
        }
        prop(Gear.mat(v(0, 0, 0.7), length = 2.2f, width = 0.7f))
    }

    private fun lerpF(a: Float, b: Float, t: Float) = a + (b - a) * t

    /** Avanço com a perna direita, mão esquerda no chão: cotovelo direito ao pé, abre o braço para o teto, mão ao chão, estende a perna da frente. */
    fun worldsGreatestStretch() = motion(View.DESTAQUE) {
        val legR = Ik(v(-0.15, Body.ANKLE_Y, 0.66), pole = v(-0.15, 0.2, 1).norm(), end = v(-0.1, 0, 1).norm())
        val legL = Ik(v(0.12, 0.13, -0.52), pole = v(0.05, -0.3, 1).norm(), end = v(0, -0.6, 1).norm())
        val handL = Ik(v(0.02, 0.035, 0.62), pole = v(0.5, 0, -1).norm(), end = V3.FWD)
        val lunge = Pose(root = v(0, 0.48, 0.1), pitch = 78f, flex = 15f, neckFlex = -16f).copy(
            legR = legR, legL = legL, armL = handL,
            armR = Ik(v(-0.36, 0.035, 0.62), pole = v(-0.5, 0, -1).norm(), end = V3.FWD),
        )
        val elbow = lunge.copy(pitch = 80f, flex = 22f, neckFlex = 0f,
            armR = Ik(v(-0.1, 0.42, 0.5), pole = v(-0.2, -1, 0.4).norm(), end = v(0.3, 0.4, -0.8).norm()))
        val openBody = lunge.copy(pitch = 74f, flex = 8f, twist = -62f, neckTwist = -40f, neckFlex = -18f)
        val shR = Rig.solve(openBody).arm(Side.R).root
        val open = openBody.copy(armR = Ik(shR + v(-0.08, 0.6, 0.0), pole = v(-0.3, 0, -1).norm(), end = V3.UP))
        val midBody = lunge.copy(twist = -30f, neckTwist = -15f)
        val mid = midBody.copy(armR = Ik(Rig.solve(midBody).arm(Side.R).root + v(-0.3, 0.25, -0.05), pole = v(-0.3, -1, -0.3).norm()))
        val hams = lunge.copy(
            root = v(0, 0.68, 0.02), pitch = 105f, flex = 25f, neckFlex = 5f,
            legR = legR.copy(end = v(-0.1, 0.5, 1).norm(), pole = v(-0.1, 0.4, 1).norm()),
        )
        key(lunge, hold = 0.3f, move = 1.0f, effort = 0.5f)
        key(elbow, hold = 0.6f, move = 0.8f, effort = 0.8f)
        key(mid, hold = 0f, move = 0.8f, effort = 0.8f)
        key(open, hold = 0.9f, move = 1.2f, effort = 1f)
        key(lunge, hold = 0.2f, move = 1.2f, effort = 0.6f)
        key(hams, hold = 0.9f, move = 1.2f, effort = 0.9f)
    }

    // =================================================================== Rolo de espuma

    private val ROLLER_Y = 0.075f

    /** Rolo parado no chão ao longo de x, em z. */
    private fun rollerX(z: Float, x: Float = 0f) = static(roller(v(x, ROLLER_Y, z)))

    /** De bruços nos antebraços, rolo sob as coxas: rola do quadril até logo acima do joelho. */
    fun roloQuadriceps() = motion(View.LADO) {
        fun at(d: Float): Pose {
            val p = Pose(root = v(0, 0.235, d), pitch = 76f, flex = -6f, neckFlex = -12f)
            return p.both(arm = ik(0.15, 0.045, 0.98, pole = v(0.2, -1, -0.6).norm(), end = V3.FWD)).copy(
                legL = legTo(p, v(0, 0.03, -1), v(0, 0.06, -1), end = v(0, -1, -0.3)),
                legR = legTo(p, v(0, 0.03, -1), v(0, 0.06, -1), end = v(0, -1, -0.3)),
            )
        }
        key(at(0.1f), hold = 0.8f, move = 2.2f, effort = 0.6f)
        key(at(0.36f), hold = 1.2f, move = 2.2f, effort = 1f)
        prop(rollerX(0f), Gear.mat(v(0, 0, 0.3), length = 2.0f))
    }

    /** Deitado sobre o lado direito no antebraço, rolo sob a lateral da coxa; pé esquerdo à frente controla a pressão. */
    fun roloBandaIliotibial() = motion(View.DESTAQUE) {
        fun at(d: Float): Pose {
            val p = Pose(root = v(0, 0.32, d - 0.031f), yaw = 90f, roll = 70f, neckSide = 12f)
            val sk = Rig.solve(p)
            return p.copy(
                legR = legTo(p, v(0, 0, -1), v(0, 0.02, -1), end = v(1, 0, -0.2)),
                legL = Ik(v(0.4, Body.ANKLE_Y, -0.12), pole = v(0.5, 1, 0).norm(), end = v(1, 0, -0.1).norm()),
                armR = Ik(v(0.3, 0.04, 0.6), pole = v(0, -1, -0.2).norm(), end = v(1, 0, 0)),
                armL = Ik(v(0.06, 0.16, 0.0), Frame.PELVIS, pole = v(1, 0.5, -1).norm()),
            ).also { @Suppress("UNUSED_EXPRESSION") sk }
        }
        key(at(0.1f), hold = 0.8f, move = 2.2f, effort = 0.6f)
        key(at(0.36f), hold = 1.2f, move = 2.2f, effort = 1f)
        prop(rollerX(0f), Gear.mat(v(0.1, 0, 0.2), length = 1.9f, width = 0.9f))
    }

    /** Deitado de lado com o rolo sob a axila e o braço estendido acima da cabeça; rola até o meio das costelas. */
    fun roloDorsal() = motion(View.DESTAQUE) {
        fun at(dz: Float): Pose {
            val p = Pose(root = v(0, 0.165, dz), yaw = 90f, roll = 68f, twist = -14f, neckSide = 10f)
            return p.copy(
                legR = legTo(p, v(0, -0.02, -1), v(0, 0, -1), end = v(1, 0, -0.2)),
                legL = Ik(v(0.38, Body.ANKLE_Y, -0.3), pole = v(0.5, 1, 0).norm(), end = v(1, 0, -0.1).norm()),
                armR = armTo(p, Side.R, v(0.1, -0.24, 1)),
                armL = Ik(v(0.32, 0.035, 0.42), pole = v(0.3, 1, -0.5).norm(), end = v(1, 0, 0.3).norm()),
            )
        }
        val a = at(0f); val b = at(0.14f)
        // Rolo sob a lateral do tórax, logo abaixo da axila na posição inicial.
        val sk = Rig.solve(a)
        val c = sk.neck + sk.chestRot.apply(v(-0.12, -0.1, 0))
        key(a, hold = 0.8f, move = 2.0f, effort = 0.6f)
        key(b, hold = 1.0f, move = 2.0f, effort = 1f)
        prop(rollerX(c.z, c.x), Gear.mat(v(0.1, 0, 0.1), length = 1.9f, width = 0.9f))
    }

    /** Sentado, mãos atrás, quadril elevado: rolo sob a panturrilha direita, perna esquerda cruzada por cima. */
    fun roloPanturrilha() = motion(View.LADO) {
        val zr = 0.6f
        fun at(d: Float): Pose {
            val p = Pose(root = v(0, 0.22, zr - d), pitch = -52f, flex = 10f, neckFlex = 16f)
            return p.both(arm = ik(0.2, 0.035, -0.48, pole = v(0.3, 0, -1).norm(), end = v(0, 0, -1)))
                .copy(
                    legR = legTo(p, v(0, -0.0, 1), v(0, -0.02, 1), end = v(0, 1, 0.2)),
                    legL = legTo(p, v(-0.2, 0.15, 1), v(-0.12, -0.05, 1), end = v(0, 1, 0.3)),
                )
        }
        key(at(0.82f), hold = 0.8f, move = 2.0f, effort = 0.6f)
        key(at(0.5f), hold = 1.0f, move = 2.0f, effort = 1f)
        prop(rollerX(zr), Gear.mat(v(0, 0, 0.2), length = 1.9f))
    }

    /** Sentado no rolo em "figura 4" (tornozelo direito sobre o joelho esquerdo), peso para a direita, rola o glúteo. */
    fun roloGluteo() = motion(View.DESTAQUE) {
        fun at(z: Float): Pose {
            val p = Pose(root = v(-0.03, 0.23, z), pitch = -56f, roll = 6f, flex = 10f, neckFlex = 22f).copy(
                legL = Ik(v(0.13, Body.ANKLE_Y, 0.5), pole = v(0.1, 1, 0.5).norm(), end = v(0.05, 0, 1).norm()),
                armR = Ik(v(-0.3, 0.035, -0.42), pole = v(-0.5, 0, -1).norm(), end = v(-0.3, 0, -1).norm()),
                armL = Ik(v(0.18, 0.035, -0.42), pole = v(0.5, 0, -1).norm(), end = v(0.3, 0, -1).norm()),
            )
            val knee = Rig.solve(p).leg(Side.L).mid
            return p.copy(legR = Ik(knee + v(-0.03, 0.09, -0.02), pole = v(-1, 0.4, 0.4).norm(), end = v(-0.2, 0.3, 1).norm()))
        }
        key(at(-0.06f), hold = 0.7f, move = 1.6f, effort = 0.6f)
        key(at(0.04f), hold = 0.9f, move = 1.6f, effort = 1f)
        prop(rollerX(0f), Gear.mat(v(0, 0, 0.1), length = 1.6f))
    }

    /** Rolo sob a parte alta das costas, braços cruzados no peito, quadril elevado: rola da base do pescoço ao meio das costas. */
    fun roloToracica() = motion(View.LADO) {
        val zr = 0f
        val arms = Pose().copy(
            armL = Ik(v(-0.13, -0.07, 0.15), Frame.CHEST, pole = v(0.6, -0.4, 1).norm(), end = v(-1, 0.3, 0).norm()),
            armR = Ik(v(0.12, -0.12, 0.17), Frame.CHEST, pole = v(-0.6, -0.4, 1).norm(), end = v(1, 0.3, 0).norm()),
        )
        fun at(rootZ: Float) = Pose(root = v(0, 0.27, rootZ), pitch = -90f, neckFlex = 14f)
            .both(leg = foot(0.15, 0.68, pole = v(0.1, 1, 0.3).norm(), end = v(0.08, 0, 1).norm()))
            .copy(armL = arms.armL, armR = arms.armR)
        key(at(zr + 0.44f), hold = 0.8f, move = 2.0f, effort = 0.6f)
        key(at(zr + 0.24f), hold = 1.0f, move = 2.0f, effort = 1f)
        prop(rollerX(zr), Gear.mat(v(0, 0, 0.2), length = 1.9f))
    }

    /** Sentado com o rolo sob a coxa direita, mãos atrás e quadril elevado; perna esquerda cruzada por cima. */
    fun roloPosteriores() = motion(View.LADO) {
        val zr = 0.3f
        fun at(d: Float): Pose {
            val p = Pose(root = v(0, 0.235, zr - d), pitch = -50f, flex = 10f, neckFlex = 16f)
            return p.both(arm = ik(0.2, 0.035, -0.38, pole = v(0.3, 0, -1).norm(), end = v(0, 0, -1)))
                .copy(
                    legR = legTo(p, v(0, 0, 1), v(0, -0.06, 1), end = v(0, 1, 0.2)),
                    legL = legTo(p, v(-0.18, 0.2, 1), v(-0.1, -0.1, 1), end = v(0, 1, 0.3)),
                )
        }
        key(at(0.08f), hold = 0.8f, move = 2.0f, effort = 0.6f)
        key(at(0.36f), hold = 1.0f, move = 2.0f, effort = 1f)
        prop(rollerX(zr), Gear.mat(v(0, 0, 0.1), length = 1.9f))
    }

    /** De bruços nos antebraços, rolo paralelo ao corpo sob a parte interna da coxa direita dobrada; rola do joelho à virilha. */
    fun roloAdutores() = motion(View.TRAS) {
        val xr = -0.5f
        fun at(d: Float): Pose {
            val slope = kotlin.math.asin(((0.235f - 0.13f) / d).coerceIn(-0.9f, 0.9f))
            val rootX = xr + 0.09f + d * cos(slope)
            val p = Pose(root = v(rootX, 0.13, 0), pitch = 74f, flex = -10f, neckFlex = -10f)
            return p.copy(
                armL = Ik(v(rootX + 0.15f, 0.045f, 0.95f), pole = v(0.2, -1, -0.6).norm(), end = V3.FWD),
                armR = Ik(v(rootX - 0.15f, 0.045f, 0.95f), pole = v(-0.2, -1, -0.6).norm(), end = V3.FWD),
                legL = legTo(p, v(0.05, 0.02, -1), v(0, 0.03, -1), end = v(0, -0.3, -1)),
                legR = legTo(p, v(-cos(slope), sin(slope), 0.05f), v(0, -0.3, -1), end = v(-0.3, -0.2, -1)),
            )
        }
        key(at(0.38f), hold = 0.8f, move = 2.0f, effort = 0.6f)
        key(at(0.2f), hold = 1.0f, move = 2.0f, effort = 1f)
        prop(static(roller(v(xr, ROLLER_Y, 0.05f), alongX = false)), Gear.mat(v(-0.2, 0, 0.3), length = 1.9f, width = 1.1f))
    }
}
