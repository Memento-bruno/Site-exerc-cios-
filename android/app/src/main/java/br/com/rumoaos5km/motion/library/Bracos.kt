package br.com.rumoaos5km.motion.library

import br.com.rumoaos5km.motion.Body
import br.com.rumoaos5km.motion.Box
import br.com.rumoaos5km.motion.Cable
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
import br.com.rumoaos5km.motion.Skeleton
import br.com.rumoaos5km.motion.V3
import br.com.rumoaos5km.motion.View
import br.com.rumoaos5km.motion.box
import br.com.rumoaos5km.motion.disc
import br.com.rumoaos5km.motion.lerp
import br.com.rumoaos5km.motion.sphere
import br.com.rumoaos5km.motion.static
import br.com.rumoaos5km.motion.v

/** Animações do grupo Bracos. Lista de ids: android/tools/motion-preview/grupos/Bracos.txt */
object Bracos : MotionGroup {
    override val name = "Bracos"
    override val motions: Map<String, () -> Motion> = mapOf(
        // Bíceps em pé
        "rosca-direta-barra" to ::roscaDiretaBarra,
        "rosca-direta-barra-w" to ::roscaDiretaBarraW,
        "rosca-alternada-halteres" to ::roscaAlternada,
        "rosca-simultanea-halteres" to ::roscaSimultanea,
        "rosca-martelo-halteres" to ::roscaMartelo,
        "rosca-martelo-cruzada" to ::roscaMarteloCruzada,
        "rosca-martelo-corda" to ::roscaMarteloCorda,
        "rosca-direta-polia" to ::roscaDiretaPolia,
        "rosca-unilateral-polia" to ::roscaUnilateralPolia,
        "rosca-bayesian" to ::roscaBayesian,
        "rosca-polia-alta-duplo" to ::roscaPoliaAltaDuplo,
        "rosca-21" to ::rosca21,
        "rosca-drag" to ::roscaDrag,
        "rosca-zottman" to ::roscaZottman,
        "rosca-direta-elastico" to ::roscaDiretaElastico,
        "rosca-inversa-barra-w" to ::roscaInversaBarraW,
        "rosca-inversa-polia" to ::roscaInversaPolia,
        // Bíceps sentado / apoiado
        "rosca-scott-barra-w" to ::roscaScottBarraW,
        "rosca-scott-halter-unilateral" to ::roscaScottUnilateral,
        "rosca-scott-maquina" to ::roscaScottMaquina,
        "rosca-maquina" to ::roscaMaquina,
        "rosca-concentrada" to ::roscaConcentrada,
        "rosca-inclinada-halteres" to ::roscaInclinada,
        "rosca-spider" to ::roscaSpider,
        "triceps-maquina" to ::tricepsMaquina,
        // Tríceps na polia / acima da cabeça
        "triceps-pulley-barra" to ::tricepsPulleyBarra,
        "triceps-corda" to ::tricepsCorda,
        "triceps-pulley-barra-v" to ::tricepsPulleyBarraV,
        "triceps-pulley-inverso" to ::tricepsPulleyInverso,
        "triceps-unilateral-polia" to ::tricepsUnilateralPolia,
        "triceps-cross-polia" to ::tricepsCrossPolia,
        "triceps-frances-halter" to ::tricepsFrancesHalter,
        "triceps-frances-unilateral" to ::tricepsFrancesUnilateral,
        "triceps-frances-barra-w" to ::tricepsFrancesBarraW,
        "triceps-overhead-corda" to ::tricepsOverheadCorda,
        // Tríceps deitado / supinos fechados
        "triceps-testa-barra-w" to ::tricepsTestaBarraW,
        "triceps-testa-halteres" to ::tricepsTestaHalteres,
        "triceps-testa-polia" to ::tricepsTestaPolia,
        "triceps-testa-inclinado" to ::tricepsTestaInclinado,
        "triceps-tate-press" to ::tricepsTatePress,
        "supino-fechado-barra" to ::supinoFechadoBarra,
        "supino-fechado-smith" to ::supinoFechadoSmith,
        "jm-press" to ::jmPress,
        // Coices e mergulhos
        "triceps-coice-halter" to ::tricepsCoiceHalter,
        "triceps-coice-polia" to ::tricepsCoicePolia,
        "mergulho-maquina" to ::mergulhoMaquina,
        "mergulho-banco-com-carga" to ::mergulhoBancoComCarga,
        // Antebraço e pegada
        "rosca-punho-barra" to ::roscaPunhoBarra,
        "rosca-punho-halter" to ::roscaPunhoHalter,
        "rosca-punho-inversa-barra" to ::roscaPunhoInversaBarra,
        "rosca-punho-atras-corpo" to ::roscaPunhoAtrasCorpo,
        "rolo-de-punho" to ::roloDePunho,
        "pinca-anilhas" to ::pincaAnilhas,
        "sustentacao-halteres" to ::sustentacaoHalteres,
        "rotacao-punho-halter" to ::rotacaoPunhoHalter,
    )

    // ================================================================ Ajudantes

    /** Tornozelo no chão com o pé plano (o pé automático do motor aponta a ponta para o chão quando a canela inclina). */
    private fun flatFoot(x: Number, z: Number, pole: V3? = null, toesOut: Float = 0.12f) = foot(x, z, pole, v(toesOut, 0, 1).norm())

    /** Em pé, pés na largura do quadril, joelhos destravados. */
    private fun stand(feetX: Float = 0.12f, rootZ: Float = 0f, pitch: Float = 0f): Pose =
        Pose(root = v(0, Body.HIP_Y - 0.015f, rootZ), pitch = pitch).both(leg = flatFoot(feetX, 0.02, pole = v(0.2, 0, 1)))

    /**
     * Eixo do halter em pegada neutra (martelo): perpendicular ao antebraço, no plano em que ele dobra.
     * Mesma conta do motor para o FK: assim o halter gira junto com o antebraço.
     */
    private fun neutralGrip(dir: V3, bend: Float, bendTo: V3 = V3.FWD): V3 {
        val du = dir.norm()
        var axis = du cross bendTo.norm()
        if (axis.len() < 1e-3f) axis = du cross V3.UP
        return Rot.axisAngle(axis.norm(), bend + 90f).apply(du).norm()
    }

    /** Braço da rosca (FK, referencial do tronco). Pegada supinada = halter de lado a lado. */
    private fun curlArm(bend: Float, elev: Float = 5f, az: Float = 25f, grip: V3? = V3.LEFT, bendTo: V3? = null) =
        fk(D.dir(elev, az), bend, bendTo, grip = grip)

    private fun hammerArm(bend: Float, elev: Float = 5f, az: Float = 10f, bendTo: V3 = V3.FWD) =
        fk(D.dir(elev, az), bend, bendTo, grip = neutralGrip(D.dir(elev, az), bend, bendTo))

    /** Coluna de polia (torre) com a roldana voltada para o atleta. */
    private fun tower(x: Float, z: Float, h: Float = 2.25f) =
        static(
            box(v(x - 0.08f, 0, z - 0.08f), v(x + 0.08f, h, z + 0.08f), Palette.FRAME),
            box(v(x - 0.2f, 0, z - 0.2f), v(x + 0.2f, 0.04f, z + 0.2f), Palette.FRAME),
        )

    /** Polia baixa (caixa curta no chão) à frente/atrás do atleta: devolve o aparelho e o ponto da roldana. */
    private fun lowPulley(x: Float, z: Float): Pair<Prop, V3> {
        val dz = if (z > 0) -1f else 1f
        val p = static(
            box(v(x - 0.1f, 0, z - 0.1f), v(x + 0.1f, 0.34f, z + 0.1f), Palette.FRAME),
            box(v(x - 0.22f, 0, z - 0.22f), v(x + 0.22f, 0.03f, z + 0.22f), Palette.FRAME),
        )
        return p to v(x, 0.28f, z + dz * 0.12f)
    }

    /** Direção escrita no mundo convertida para o referencial do tronco desta pose (para FK). */
    private fun Pose.toChest(w: V3): V3 = Rig.solve(this).chestRot.inverseApply(w).norm()

    /** Sentado: quadril em [rootY], pés no chão. */
    private fun seated(rootY: Float, rootZ: Float = 0f, pitch: Float = 0f, feetX: Float = 0.16f, feetZ: Float = 0.3f): Pose =
        Pose(root = v(0, rootY, rootZ), pitch = pitch).both(leg = flatFoot(feetX, feetZ, pole = v(0.2, 0.3, 1)))

    /** Assento (caixa) logo abaixo da bacia da pose. */
    private fun seatFor(p: Pose, halfX: Float = 0.19f, halfZ: Float = 0.2f, back: Boolean = false): List<Shape> {
        val r = p.root
        val top = r.y - 0.072f
        val out = mutableListOf<Shape>(
            box(v(-halfX, top - 0.08f, r.z - halfZ), v(halfX, top, r.z + halfZ), Palette.PAD),
            box(v(-0.05f, 0, r.z - 0.05f), v(0.05f, top - 0.08f, r.z + 0.05f), Palette.FRAME),
            box(v(-0.25f, 0, r.z - 0.25f), v(0.25f, 0.03f, r.z + 0.25f), Palette.FRAME),
        )
        if (back) out += box(v(-0.2f, top, r.z - halfZ - 0.08f), v(0.2f, top + 0.62f, r.z - halfZ), Palette.PAD)
        return out
    }

    /**
     * Estofado inclinado sob os braços (banco Scott / máquinas de braço), calculado a partir da pose:
     * fica colado na parte de trás dos braços, das axilas até os cotovelos.
     */
    private fun armPad(p: Pose, sides: List<Side> = listOf(Side.L, Side.R), halfW: Float = 0.3f, from: Float = 0.08f): List<Shape> {
        val s = Rig.solve(p)
        val sh = sides.map { s.arm(it).root }.reduce { a, b -> a + b } * (1f / sides.size)
        val el = sides.map { s.arm(it).mid }.reduce { a, b -> a + b } * (1f / sides.size)
        val along = v(0, (el - sh).y, (el - sh).z).norm()
        val nrm = (V3.UP - along * (V3.UP dot along)).norm()
        val len = (el - sh).len() - from + 0.03f
        val c = sh + along * (from + len / 2) - nrm * 0.1f
        val axes = Rot(V3.LEFT, nrm, V3.LEFT cross nrm)
        val under = c - nrm * 0.05f
        return listOf(
            Box(c, axes, v(halfW, 0.05f, len / 2), Palette.PAD),
            Rod(v(c.x, 0, under.z + 0.05f), under, 0.035f, Palette.FRAME),
            box(v(c.x - 0.25f, 0, under.z - 0.15f), v(c.x + 0.25f, 0.03f, under.z + 0.25f), Palette.FRAME),
        )
    }

    /** Alavancas da máquina de braço: giram no eixo do cotovelo e acompanham a mão. */
    private fun armLevers(p: Pose, sides: List<Side> = listOf(Side.L, Side.R), stackX: Float = 0.75f) : List<Prop> {
        val s0 = Rig.solve(p)
        val piv = sides.associateWith { s0.arm(it).mid + V3.LEFT * (0.12f * it.sign) }
        val levers = Prop { s ->
            sides.flatMap { side ->
                val o = V3.LEFT * side.sign
                val h = s.hand(side)
                listOf(
                    disc(piv.getValue(side), o, 0.075f, 0.035f, Palette.DARK_METAL, seeThrough = false),
                    Rod(piv.getValue(side), h + o * 0.12f, 0.022f, Palette.FRAME),
                    Rod(h - o * 0.05f, h + o * 0.12f, 0.017f, Palette.METAL),
                )
            }
        }
        val first = piv.getValue(sides.first())
        val stack = Gear.weightStack(v(stackX, 0, -0.35f))
        return listOf(levers, stack)
    }

    /**
     * Banco com encosto inclinado. Cópia corrigida de Gear.inclineBench: lá o encosto desce para o chão
     * (Rot.x(-angle) aplicado a -z aponta para baixo). Aqui ele sobe para trás (-z) com [angle] graus.
     */
    private fun inclineBench(seat: V3, angle: Float, backLen: Float = 0.85f, yaw: Float = 0f, padHalfW: Float = 0.15f): Prop {
        val r = Rot.y(yaw)
        val out = mutableListOf<Shape>()
        val seatC = seat + r.apply(v(0, -0.04, 0.12))
        out += Box(seatC, r, v(0.15f, 0.04f, 0.2f), Palette.PAD)
        val tilt = Rot.x(angle)
        val dir = r.apply(tilt.apply(v(0, 0, -1)))
        val back0 = seat + r.apply(v(0, -0.02, -0.06))
        out += Box(back0 + dir * (backLen / 2), r * tilt, v(padHalfW, 0.04f, backLen / 2), Palette.PAD)
        out += Box(v(seatC.x, seatC.y / 2 - 0.02f, seatC.z), r, v(0.04f, seatC.y / 2 - 0.02f, 0.04f), Palette.FRAME)
        val backEnd = back0 + dir * (backLen * 0.7f)
        val foot = backEnd + r.apply(v(0, 0, -0.15))
        out += Rod(v(foot.x, 0, foot.z), backEnd - dir * 0.0f - V3.UP * 0.05f, 0.025f, Palette.FRAME)
        out += Box(v(seatC.x, 0.02f, seatC.z), r, v(0.24f, 0.02f, 0.3f), Palette.FRAME)
        out += Rod(v(seatC.x, 0.03f, seatC.z), v(foot.x, 0.03f, foot.z), 0.025f, Palette.FRAME)
        return static(out)
    }

    /**
     * Polia em qualquer altura sem tapar o atleta: coluna ao lado (em x + [side]) e braço horizontal
     * até a roldana em [anchor].
     */
    private fun pulleyPost(anchor: V3, side: Float = 0.6f): Prop {
        val tx = anchor.x + side
        val top = maxOf(anchor.y + 0.25f, 2.3f)
        return static(
            box(v(tx - 0.08f, 0, anchor.z - 0.08f), v(tx + 0.08f, top, anchor.z + 0.08f), Palette.FRAME),
            box(v(tx - 0.22f, 0, anchor.z - 0.22f), v(tx + 0.22f, 0.03f, anchor.z + 0.22f), Palette.FRAME),
            box(v(minOf(anchor.x, tx) - 0.04f, anchor.y + 0.05f, anchor.z - 0.04f), v(maxOf(anchor.x, tx) + 0.04f, anchor.y + 0.12f, anchor.z + 0.04f), Palette.FRAME),
        )
    }

    /** Puxador em V: cabo até o vértice e duas hastes inclinadas até as mãos. */
    private fun vBar(anchor: V3) = Prop { s ->
        val a = s.hand(Side.L)
        val b = s.hand(Side.R)
        val m = (a + b) * 0.5f
        val up = (anchor - m).norm()
        val apex = m + up * 0.1f
        val ax = (a - b).norm()
        listOf(
            Cable(anchor, apex),
            sphere(anchor, 0.045f, Palette.DARK_METAL),
            Rod(apex, a + ax * 0.03f - up * 0.03f, 0.014f, Palette.METAL),
            Rod(apex, b - ax * 0.03f - up * 0.03f, 0.014f, Palette.METAL),
        )
    }

    /** Um halter segurado pelas duas mãos (francês): eixo ao longo das mãos, carga "pendurada" nas palmas. */
    private fun twoHandDumbbell(size: Float = 1.15f) = Prop { s ->
        val c0 = (s.hand(Side.L) + s.hand(Side.R)) * 0.5f
        val d = (s.arm(Side.L).endDir + s.arm(Side.R).endDir).norm()
        Gear.dumbbell(c0 - d * 0.02f, d, size)
    }

    /** Barra W: zigue-zague no plano perpendicular aos antebraços, mãos nas partes anguladas. */
    private fun wBar(plateR: Float = 0.17f, plates: Boolean = true) = Prop { s -> wBarShapes(s, plateR, plates) }

    private fun wBarShapes(s: Skeleton, plateR: Float, plates: Boolean): List<Shape> {
        val a = s.hand(Side.L)
        val b = s.hand(Side.R)
        val c = (a + b) * 0.5f
        val ax = (a - b).let { if (it.len() < 1e-3f) s.chestRot.apply(V3.LEFT) else it }.norm()
        val hd = (s.arm(Side.L).endDir + s.arm(Side.R).endDir).let { if (it.len() < 1e-3f) V3.UP else it.norm() }
        val n = (ax cross hd).let { if (it.len() < 1e-3f) V3.FWD else it.norm() }
        val prof = listOf(0f to 0f, 0.06f to 0f, 0.11f to 0.03f, 0.17f to 0f, 0.22f to 0.03f, 0.28f to 0f, 0.6f to 0f)
        val out = mutableListOf<Shape>()
        for (sg in listOf(-1f, 1f)) {
            for (i in 0 until prof.size - 1) {
                val (t0, o0) = prof[i]
                val (t1, o1) = prof[i + 1]
                out += Rod(c + ax * (sg * t0) + n * o0, c + ax * (sg * t1) + n * o1, if (t0 >= 0.28f) 0.02f else 0.013f, Palette.METAL)
            }
            out += Rod(c + ax * (sg * 0.33f), c + ax * (sg * 0.35f), 0.03f, Palette.DARK_METAL)
            if (plates) out += disc(c + ax * (sg * 0.42f), ax, plateR, 0.035f, Palette.PLATE_RIM)
        }
        return out
    }

    // ================================================================ Bíceps em pé

    fun roscaDiretaBarra() = motion(View.DESTAQUE) {
        val base = stand()
        val down = base.both(arm = curlArm(8f, elev = 4f, grip = null))
        val up = base.both(arm = curlArm(135f, elev = 9f, grip = null))
        prop(Gear.barbell(length = 2.0f, plates = 1, plateR = 0.17f))
        rep(down, up, toEnd = 1.1f, back = 2.2f, holdEnd = 0.8f)
        hidden += View.CIMA
    }

    fun roscaDiretaBarraW() = motion(View.DESTAQUE) {
        val base = stand()
        // Mãos na parte angulada interna (mais fechada que na barra reta).
        val down = base.both(arm = curlArm(8f, elev = 4f, az = 5f, grip = null, bendTo = v(-0.12, 0, 1)))
        val up = base.both(arm = curlArm(138f, elev = 9f, az = 5f, grip = null, bendTo = v(-0.12, 0, 1)))
        prop(wBar())
        rep(down, up, toEnd = 1.1f, back = 2.2f, holdEnd = 0.5f)
        hidden += View.CIMA
    }

    fun roscaAlternada() = motion(View.DESTAQUE) {
        val base = stand()
        // Embaixo pegada neutra (palmas para o corpo); sobe girando para supinada.
        val neutral = base.both(arm = fk(D.dir(4, 10), 8f, grip = V3.FWD))
        val a = neutral.side(Side.R, arm = fk(D.dir(9, 10), 138f, grip = V3.LEFT))
        prop(Gear.dumbbells())
        alternate(neutral, a, toA = 1.0f, back = 1.8f, holdA = 0.45f, holdNeutral = 0.25f)
        hidden += View.CIMA
    }

    fun roscaSimultanea() = motion(View.DESTAQUE) {
        val base = stand()
        val down = base.both(arm = curlArm(8f, elev = 13f, az = 70f))
        val up = base.both(arm = curlArm(140f, elev = 10f, az = 40f))
        prop(Gear.dumbbells())
        rep(down, up, toEnd = 1.1f, back = 2.2f, holdEnd = 0.9f)
        hidden += View.CIMA
    }

    fun roscaMartelo() = motion(View.LADO) {
        val base = stand()
        val down = base.both(arm = hammerArm(8f, elev = 4f))
        val up = base.both(arm = hammerArm(135f, elev = 9f))
        prop(Gear.dumbbells())
        rep(down, up, toEnd = 1.1f, back = 2.2f, holdEnd = 0.6f)
        hidden += View.CIMA
    }

    fun roscaMarteloCruzada() = motion(View.FRENTE) {
        val base = stand()
        val across = v(-0.65, 0, 0.75).norm()
        val neutral = base.both(arm = hammerArm(8f, elev = 4f, az = 5f, bendTo = across))
        val a = neutral.side(Side.R, arm = hammerArm(128f, elev = 9f, az = 5f, bendTo = across))
        prop(Gear.dumbbells())
        alternate(neutral, a, toA = 1.0f, back = 1.8f, holdA = 0.4f, holdNeutral = 0.25f)
        hidden += View.CIMA
    }

    fun roscaMarteloCorda() = motion(View.LADO) {
        val base = stand()
        val inward = v(-0.3, 0, 1).norm()
        val down = base.both(arm = hammerArm(10f, elev = 4f, az = 5f, bendTo = inward))
        val up = base.both(arm = hammerArm(132f, elev = 9f, az = 5f, bendTo = inward))
        val (st, a) = lowPulley(0f, 0.8f)
        prop(st, Gear.cable(a, toMiddle = true, handle = "corda", column = false))
        rep(down, up, toEnd = 1.1f, back = 2.0f, holdEnd = 0.6f)
        hidden += View.CIMA
    }

    fun roscaDiretaPolia() = motion(View.LADO) {
        val base = stand()
        val down = base.both(arm = curlArm(10f, elev = 4f, az = 12f, grip = null))
        val up = base.both(arm = curlArm(135f, elev = 9f, az = 12f, grip = null))
        val (st, a) = lowPulley(0f, 0.8f)
        prop(st, Gear.cable(a, toMiddle = true, column = false))
        rep(down, up, toEnd = 1.1f, back = 2.0f, holdEnd = 0.6f)
        hidden += View.CIMA
    }

    fun roscaUnilateralPolia() = motion(View.LADO) {
        val base = stand().both(arm = fk(D.dir(6, 20), 12f))
        val down = base.side(Side.R, arm = curlArm(10f, elev = 4f, az = 15f))
        val up = base.side(Side.R, arm = curlArm(138f, elev = 9f, az = 15f))
        val (st, a) = lowPulley(-0.22f, 0.8f)
        prop(st, Gear.cable(a, Side.R, column = false))
        rep(down, up, toEnd = 1.1f, back = 2.0f, holdEnd = 0.6f)
        hidden += View.CIMA
    }

    fun roscaBayesian() = motion(View.LADO) {
        // De costas para a polia baixa, passo à frente, braço direito estendido atrás do corpo.
        val base = Pose(root = v(0, Body.HIP_Y - 0.045f, 0.03), pitch = 5f)
            .side(Side.L, leg = flatFoot(0.12, 0.24, pole = v(0.1, 0, 1)))
            .side(Side.R, leg = flatFoot(0.12, -0.14, pole = v(0.1, 0, 1)))
            .both(arm = fk(D.dir(12, 15), 20f))
        val down = base.side(Side.R, arm = curlArm(6f, elev = 30f, az = 165f, bendTo = v(0.35, 0, 1)))
        val up = base.side(Side.R, arm = curlArm(125f, elev = 30f, az = 165f, bendTo = v(0.35, 0, 1)))
        val (st, a) = lowPulley(-0.25f, -0.85f)
        prop(st, Gear.cable(a, Side.R, column = false))
        rep(down, up, toEnd = 1.1f, back = 2.0f, holdEnd = 0.5f)
        hidden += View.CIMA
    }

    fun roscaPoliaAltaDuplo() = motion(View.FRENTE) {
        val base = stand(feetX = 0.15f)
        val open = base.both(arm = fk(D.dir(92, 86), 10f, bendTo = V3.UP, grip = V3.FWD))
        val curl = base.both(arm = fk(D.dir(92, 86), 128f, bendTo = V3.UP, grip = V3.FWD))
        prop(
            tower(1.2f, 0f), tower(-1.2f, 0f),
            Gear.cable(v(1.1, 1.85, 0), Side.L, column = false),
            Gear.cable(v(-1.1, 1.85, 0), Side.R, column = false),
        )
        rep(open, curl, toEnd = 1.1f, back = 1.8f, holdEnd = 0.9f)
    }

    fun rosca21() = motion(View.DESTAQUE) {
        val base = stand()
        val bottom = base.both(arm = curlArm(8f, elev = 4f, az = 5f, grip = null, bendTo = v(-0.12, 0, 1)))
        val mid = base.both(arm = curlArm(88f, elev = 6f, az = 5f, grip = null, bendTo = v(-0.12, 0, 1)))
        val top = base.both(arm = curlArm(138f, elev = 9f, az = 5f, grip = null, bendTo = v(-0.12, 0, 1)))
        prop(wBar())
        // 1ª fase: de baixo até a metade; 2ª: da metade ao topo; 3ª: completa.
        key(bottom, hold = 0.2f, move = 0.8f, effort = 0.2f)
        key(mid, hold = 0.15f, move = 1.0f, effort = 1f)
        key(bottom, hold = 0.2f, move = 0.8f, effort = 0.2f)
        key(mid, hold = 0.15f, move = 0.8f, effort = 0.6f)
        key(top, hold = 0.25f, move = 1.0f, effort = 1f)
        key(mid, hold = 0.15f, move = 1.2f, effort = 0.6f)
        key(bottom, hold = 0.2f, move = 1.1f, effort = 0.2f)
        key(top, hold = 0.25f, move = 2.0f, effort = 1f)
        hidden += View.CIMA
    }

    fun roscaDrag() = motion(View.DESTAQUE) {
        // Barra rente ao corpo: as mãos sobem pela frente do tronco e os cotovelos vão para trás.
        val base = stand()
        val pole = v(0.35, -0.2, -1)
        val down = base.both(arm = ik(0.2, 0.84, 0.15, pole = pole))
        val up = base.both(arm = ik(0.2, 1.2, 0.185, pole = pole))
        prop(Gear.barbell(length = 2.0f, plates = 1, plateR = 0.17f))
        rep(down, up, toEnd = 1.2f, back = 2.0f, holdEnd = 0.5f)
        hidden += View.CIMA
    }

    fun roscaZottman() = motion(View.DESTAQUE) {
        val base = stand()
        val d = D.dir(13, 70)
        val u = D.dir(10, 40)
        fun arm(dir: V3, bend: Float, grip: V3) = base.both(arm = fk(dir, bend, grip = grip))
        val bottomSup = arm(d, 8f, V3.LEFT)
        val topSup = arm(u, 135f, V3.LEFT)
        val topTurn = arm(u, 135f, neutralGrip(u, 135f))
        val topPro = arm(u, 135f, V3.RIGHT)
        val bottomPro = arm(d, 8f, V3.RIGHT)
        val bottomTurn = arm(d, 8f, neutralGrip(d, 8f))
        prop(Gear.dumbbells())
        key(bottomSup, hold = 0.3f, move = 1.1f, effort = 0.2f)
        key(topSup, hold = 0.2f, move = 0.35f, effort = 1f)
        key(topTurn, hold = 0f, move = 0.35f, effort = 0.8f)
        key(topPro, hold = 0.2f, move = 2.3f, effort = 0.8f)
        key(bottomPro, hold = 0.15f, move = 0.35f, effort = 0.3f)
        key(bottomTurn, hold = 0f, move = 0.35f, effort = 0.2f)
        hidden += View.CIMA
    }

    fun roscaDiretaElastico() = motion(View.DESTAQUE) {
        val base = stand(feetX = 0.13f)
        val down = base.both(arm = curlArm(10f, elev = 4f, az = 20f))
        val up = base.both(arm = curlArm(138f, elev = 9f, az = 20f))
        prop(Gear.band(null))
        rep(down, up, toEnd = 1.1f, back = 2.0f, holdEnd = 0.9f)
        hidden += View.CIMA
    }

    fun roscaInversaBarraW() = motion(View.DESTAQUE) {
        val base = stand()
        // Pegada pronada na largura dos ombros (partes anguladas externas), punhos retos.
        val down = base.both(arm = curlArm(8f, elev = 4f, az = 28f, grip = null))
        val up = base.both(arm = curlArm(130f, elev = 9f, az = 28f, grip = null))
        prop(wBar(plateR = 0.14f))
        rep(down, up, toEnd = 1.1f, back = 2.2f, holdEnd = 0.4f)
        hidden += View.CIMA
    }

    fun roscaInversaPolia() = motion(View.LADO) {
        val base = stand()
        val down = base.both(arm = curlArm(10f, elev = 4f, az = 28f, grip = null))
        val up = base.both(arm = curlArm(128f, elev = 9f, az = 28f, grip = null))
        val (st, a) = lowPulley(0f, 0.8f)
        prop(st, Gear.cable(a, toMiddle = true, column = false))
        rep(down, up, toEnd = 1.1f, back = 2.0f, holdEnd = 0.4f)
        hidden += View.CIMA
    }

    // ================================================================ Bíceps sentado / apoiado

    private fun scottBase() = seated(0.64f, rootZ = -0.12f, pitch = 12f, feetX = 0.22f, feetZ = 0.05f).copy(flex = 4f, neckFlex = 6f)

    fun roscaScottBarraW() = motion(View.LADO) {
        val base = scottBase()
        val down = base.both(arm = curlArm(18f, elev = 42f, az = 12f, grip = null, bendTo = v(-0.1, 0, 1)))
        val up = base.both(arm = curlArm(108f, elev = 42f, az = 12f, grip = null, bendTo = v(-0.1, 0, 1)))
        prop(static(seatFor(base) + armPad(down)), wBar(plateR = 0.15f))
        rep(down, up, toEnd = 1.1f, back = 2.2f, holdEnd = 0.4f)
    }

    fun roscaScottUnilateral() = motion(View.LADO) {
        val base = scottBase().both(arm = fk(D.dir(20, 40), 25f))
        val down = base.side(Side.R, arm = curlArm(18f, elev = 42f, az = 4f))
        val up = base.side(Side.R, arm = curlArm(110f, elev = 42f, az = 4f))
        prop(static(seatFor(base) + armPad(down, listOf(Side.R), halfW = 0.15f)), Gear.dumbbells(Side.R))
        rep(down, up, toEnd = 1.1f, back = 2.4f, holdEnd = 0.5f)
    }

    fun roscaScottMaquina() = motion(View.DESTAQUE) {
        val base = scottBase()
        val down = base.both(arm = curlArm(18f, elev = 42f, az = 14f, grip = null))
        val up = base.both(arm = curlArm(112f, elev = 42f, az = 14f, grip = null))
        prop(static(seatFor(base) + armPad(down)))
        armLevers(down).forEach { prop(it) }
        rep(down, up, toEnd = 1.1f, back = 2.0f, holdEnd = 0.4f)
    }

    fun roscaMaquina() = motion(View.DESTAQUE) {
        // Máquina de bíceps com tronco reto e braços quase na horizontal sobre o apoio.
        val base = seated(0.6f, rootZ = -0.12f, pitch = 2f, feetZ = 0.32f).copy(neckFlex = 4f)
        val down = base.both(arm = curlArm(12f, elev = 66f, az = 14f, grip = null))
        val up = base.both(arm = curlArm(122f, elev = 66f, az = 14f, grip = null))
        prop(static(seatFor(base) + armPad(down)))
        armLevers(down).forEach { prop(it) }
        rep(down, up, toEnd = 1.1f, back = 2.0f, holdEnd = 0.4f)
    }

    fun tricepsMaquina() = motion(View.DESTAQUE) {
        // Braços apoiados, cotovelos no eixo: empurra as pegadas para baixo/frente estendendo os cotovelos.
        val base = seated(0.6f, rootZ = -0.12f, pitch = 5f, feetZ = 0.32f).copy(neckFlex = 4f)
        val bent = base.both(arm = fk(D.dir(56, 16), 118f, grip = V3.UP))
        val ext = base.both(arm = fk(D.dir(56, 16), 8f, grip = V3.UP))
        prop(static(seatFor(base, back = true) + armPad(bent)))
        armLevers(bent).forEach { prop(it) }
        rep(bent, ext, toEnd = 1.0f, back = 1.8f, holdEnd = 0.6f)
    }

    fun roscaConcentrada() = motion(View.LADO) {
        // Sentado na ponta do banco, pernas afastadas, cotovelo direito na parte interna da coxa direita.
        val sit = Pose(root = v(0, 0.52, -0.05), pitch = 28f, flex = 18f, neckFlex = 12f)
            .both(leg = flatFoot(0.34, 0.42, pole = v(0.6, 0.3, 1)))
            .both(arm = ik(0.27, 0.61, 0.2, pole = v(0.4, -0.2, -1)))
        val upper = sit.toChest(v(-0.02, -1, 0.12))
        val toBody = sit.toChest(v(-0.25, 0.1, -1))
        val down = sit.side(Side.R, arm = fk(upper, 10f, toBody, grip = V3.LEFT))
        val up = sit.side(Side.R, arm = fk(upper, 138f, toBody, grip = V3.LEFT))
        prop(Gear.flatBench(v(0, 0, -0.5), length = 1.1f), Gear.dumbbells(Side.R))
        rep(down, up, toEnd = 1.2f, back = 2.2f, holdEnd = 0.6f)
    }

    fun roscaInclinada() = motion(View.LADO) {
        // Banco a 55°, braços pendurados na vertical (cotovelos para o chão).
        val lie = Pose(root = v(0, 0.52, 0.06), pitch = -35f, neckFlex = 4f)
            .both(leg = flatFoot(0.17, 0.58, pole = v(0.2, 0.3, 1)))
        val hang = lie.toChest(v(0.07, -1, 0))
        val fwd = lie.toChest(V3.FWD)
        val down = lie.both(arm = fk(hang, 5f, fwd, grip = V3.LEFT))
        val up = lie.both(arm = fk(hang, 132f, fwd, grip = V3.LEFT))
        prop(inclineBench(v(0, 0.45, 0), angle = 55f), Gear.dumbbells())
        rep(down, up, toEnd = 1.1f, back = 2.4f, holdEnd = 0.4f)
    }

    fun roscaSpider() = motion(View.LADO) {
        // De bruços no banco a 45° (encosto subindo para a frente), braços pendurados à frente do banco.
        val lie = Pose(root = v(0, 0.713, -0.169), pitch = 45f, neckFlex = -28f)
            .both(leg = flatFoot(0.34, -0.5, pole = v(0.4, 0, 1)))
        val hang = lie.toChest(V3.DOWN)
        val fwd = lie.toChest(V3.FWD)
        val down = lie.both(arm = fk(hang, 5f, fwd, grip = V3.LEFT))
        val up = lie.both(arm = fk(hang, 138f, fwd, grip = V3.LEFT))
        prop(inclineBench(v(0, 0.45, -0.3), angle = 45f, backLen = 0.5f, yaw = 180f, padHalfW = 0.19f), Gear.dumbbells())
        rep(down, up, toEnd = 1.1f, back = 2.0f, holdEnd = 1.0f)
    }

    // ================================================================ Tríceps na polia alta

    private fun pushBase() = stand(feetX = 0.13f).copy(pitch = 10f, root = v(0, Body.HIP_Y - 0.035f, -0.03f))
    private val pushPole = v(0.25, 0, -1)
    private val highAnchor = v(0, 2.15, 0.5)

    fun tricepsPulleyBarra() = motion(View.LADO) {
        val base = pushBase()
        val bent = base.both(arm = ik(0.17, -0.33, 0.3, Frame.CHEST, pole = pushPole))
        val ext = base.both(arm = ik(0.18, -0.63, 0.08, Frame.CHEST, pole = pushPole))
        prop(pulleyPost(highAnchor), Gear.cable(highAnchor, toMiddle = true, column = false))
        rep(bent, ext, toEnd = 1.0f, back = 1.8f, holdEnd = 0.8f)
        hidden += View.CIMA
    }

    fun tricepsCorda() = motion(View.LADO) {
        val base = pushBase()
        // Mãos juntas em cima; no fim as pontas da corda se abrem para os lados.
        val bent = base.both(arm = ik(0.07, -0.32, 0.3, Frame.CHEST, pole = pushPole, grip = V3.FWD))
        val ext = base.both(arm = ik(0.21, -0.62, 0.07, Frame.CHEST, pole = pushPole, grip = V3.FWD))
        prop(pulleyPost(highAnchor), Gear.cable(highAnchor, toMiddle = true, handle = "corda", column = false))
        rep(bent, ext, toEnd = 1.0f, back = 1.8f, holdEnd = 0.8f)
        hidden += View.CIMA
    }

    fun tricepsPulleyBarraV() = motion(View.LADO) {
        val base = pushBase()
        val bent = base.both(arm = ik(0.075, -0.33, 0.3, Frame.CHEST, pole = pushPole))
        val ext = base.both(arm = ik(0.085, -0.62, 0.1, Frame.CHEST, pole = pushPole))
        prop(pulleyPost(highAnchor), vBar(highAnchor))
        rep(bent, ext, toEnd = 1.0f, back = 1.8f, holdEnd = 0.8f)
        hidden += View.CIMA
    }

    fun tricepsPulleyInverso() = motion(View.LADO) {
        // Pegada supinada: começa um pouco mais alto e mantém os punhos retos.
        val base = pushBase()
        val bent = base.both(arm = ik(0.19, -0.27, 0.3, Frame.CHEST, pole = pushPole))
        val ext = base.both(arm = ik(0.2, -0.63, 0.08, Frame.CHEST, pole = pushPole))
        prop(pulleyPost(highAnchor), Gear.cable(highAnchor, toMiddle = true, column = false))
        rep(bent, ext, toEnd = 1.0f, back = 1.8f, holdEnd = 0.8f)
        hidden += View.CIMA
    }

    fun tricepsUnilateralPolia() = motion(View.LADO) {
        val anchor = v(-0.2, 2.15, 0.5)
        val base = pushBase().copy(pitch = 6f).both(arm = fk(D.dir(8, 30), 15f))
        val bent = base.side(Side.R, arm = ik(0.19, -0.33, 0.3, Frame.CHEST, pole = pushPole, grip = V3.FWD))
        val ext = base.side(Side.R, arm = ik(0.2, -0.63, 0.08, Frame.CHEST, pole = pushPole, grip = V3.FWD))
        prop(pulleyPost(anchor, side = -0.6f), Gear.cable(anchor, Side.R, column = false))
        rep(bent, ext, toEnd = 1.0f, back = 1.8f, holdEnd = 0.8f)
        hidden += View.CIMA
    }

    fun tricepsCrossPolia() = motion(View.FRENTE) {
        // Polia alta do lado esquerdo; a mão direita segura o cabo cruzando à frente do peito e estende para a direita.
        val anchor = v(0.95, 1.85, 0.15)
        val base = stand(feetX = 0.14f).both(arm = fk(D.dir(10, 20), 15f))
        val across = v(-1, 0.1, 0.25).norm()
        val bent = base.side(Side.R, arm = fk(D.dir(78, 40), 122f, across))
        val ext = base.side(Side.R, arm = fk(D.dir(78, 40), 6f, across))
        prop(pulleyPost(anchor, side = 0.2f), Gear.cable(anchor, Side.R, column = false))
        rep(bent, ext, toEnd = 1.0f, back = 1.8f, holdEnd = 0.6f)
    }

    // ================================================================ Tríceps acima da cabeça

    /** Sentado no banco com encosto quase vertical. */
    private fun uprightSeat() = Pose(root = v(0, 0.52, 0.07), pitch = -4f).both(leg = flatFoot(0.2, 0.47, pole = v(0.3, 0.3, 1)))
    private val overPole = v(0.08, 1, 0.6)

    fun tricepsFrancesHalter() = motion(View.LADO) {
        val sit = uprightSeat()
        val top = sit.both(arm = ik(0.045, 0.56, 0.06, Frame.CHEST, pole = overPole))
        val low = sit.both(arm = ik(0.045, 0.15, -0.18, Frame.CHEST, pole = overPole))
        prop(inclineBench(v(0, 0.45, 0), angle = 85f, backLen = 0.7f), twoHandDumbbell())
        repDown(top, low, down = 1.8f, up = 1.1f)
    }

    fun tricepsFrancesUnilateral() = motion(View.LADO) {
        val base = stand(feetX = 0.13f).both(arm = fk(D.dir(8, 25), 15f))
        val top = base.side(Side.R, arm = ik(0.11, 0.57, 0.05, Frame.CHEST, pole = overPole, grip = V3.FWD))
        val low = base.side(Side.R, arm = ik(-0.02, 0.15, -0.17, Frame.CHEST, pole = overPole, grip = v(0, 0.8, -0.6)))
        prop(Gear.dumbbells(Side.R))
        repDown(top, low, down = 1.8f, up = 1.1f)
        hidden += View.CIMA
    }

    fun tricepsFrancesBarraW() = motion(View.LADO) {
        val sit = uprightSeat()
        val top = sit.both(arm = ik(0.085, 0.56, 0.06, Frame.CHEST, pole = overPole))
        val low = sit.both(arm = ik(0.085, 0.15, -0.18, Frame.CHEST, pole = overPole))
        prop(inclineBench(v(0, 0.45, 0), angle = 85f, backLen = 0.7f), wBar(plateR = 0.12f))
        repDown(top, low, down = 1.8f, up = 1.1f)
    }

    fun tricepsOverheadCorda() = motion(View.LADO) {
        // De costas para a polia, passo à frente, tronco levemente inclinado; estende à frente e para cima.
        val anchor = v(0, 1.35, -0.75)
        val base = Pose(root = v(0, Body.HIP_Y - 0.05f, 0.04), pitch = 30f, neckFlex = -16f)
            .side(Side.L, leg = flatFoot(0.13, 0.3, pole = v(0.1, 0, 1)))
            .side(Side.R, leg = flatFoot(0.13, -0.15, pole = v(0.1, 0, 1)))
        val bent = base.both(arm = ik(0.07, 0.12, -0.17, Frame.CHEST, pole = overPole, grip = V3.FWD))
        val ext = base.both(arm = ik(0.1, 0.5, 0.28, Frame.CHEST, pole = overPole, grip = V3.FWD))
        prop(pulleyPost(anchor), Gear.cable(anchor, toMiddle = true, handle = "corda", column = false))
        rep(bent, ext, toEnd = 1.0f, back = 1.8f, holdEnd = 0.5f)
        hidden += View.CIMA
    }

    // ================================================================ Tríceps deitado / supinos fechados

    /** Deitado no banco reto (cabeça para -z), como no supino do exemplo. */
    private fun lying() = Pose(root = v(0, 0.56, 0.36), pitch = -90f, neckFlex = 8f)
        .both(leg = flatFoot(0.3, 0.78, pole = v(0.3, 1, 0.4)))
    private fun flatBenchLying() = Gear.flatBench(v(0, 0, -0.02), length = 1.25f)

    /** Suportes do supino na cabeceira do banco. */
    private fun benchUprights() = static(
        Rod(v(0.5, 0, -0.4), v(0.5, 1.2, -0.4), 0.025f, Palette.FRAME),
        Rod(v(-0.5, 0, -0.4), v(-0.5, 1.2, -0.4), 0.025f, Palette.FRAME),
        Box(v(0.5, 1.12, -0.35), Rot.I, v(0.03f, 0.02f, 0.05f), Palette.DARK_METAL),
        Box(v(-0.5, 1.12, -0.35), Rot.I, v(0.03f, 0.02f, 0.05f), Palette.DARK_METAL),
        box(v(-0.56, 0, -0.46), v(0.56, 0.03, -0.34), Palette.FRAME),
    )

    fun tricepsTestaBarraW() = motion(View.DESTAQUE) {
        val lie = lying()
        val dir = D.dir(98, -10)
        val top = lie.both(arm = fk(dir, 5f, V3.UP))
        val low = lie.both(arm = fk(dir, 106f, V3.UP))
        prop(flatBenchLying(), wBar(plateR = 0.14f))
        repDown(top, low, down = 1.8f, up = 1.1f)
    }

    fun tricepsTestaHalteres() = motion(View.DESTAQUE) {
        val lie = lying()
        val dir = D.dir(94, 0)
        val top = lie.both(arm = fk(dir, 5f, V3.UP, grip = neutralGrip(dir, 5f, V3.UP)))
        val low = lie.both(arm = fk(dir, 112f, V3.UP, grip = neutralGrip(dir, 112f, V3.UP)))
        prop(flatBenchLying(), Gear.dumbbells())
        repDown(top, low, down = 1.8f, up = 1.1f)
    }

    fun tricepsTestaPolia() = motion(View.LADO) {
        // Cabeça perto da polia baixa: a barra vai para trás da cabeça puxada pelo cabo.
        val lie = lying()
        val dir = D.dir(108, -10)
        val top = lie.both(arm = fk(dir, 5f, V3.UP))
        val low = lie.both(arm = fk(dir, 118f, V3.UP))
        val (st, a) = lowPulley(0f, -1.15f)
        prop(flatBenchLying(), st, wBar(plates = false), Prop { s -> listOf(Cable(a, (s.hand(Side.L) + s.hand(Side.R)) * 0.5f)) })
        repDown(top, low, down = 1.8f, up = 1.1f)
    }

    fun tricepsTestaInclinado() = motion(View.LADO) {
        val lie = Pose(root = v(0, 0.52, 0.075), pitch = -55f, neckFlex = 6f)
            .both(leg = flatFoot(0.2, 0.58, pole = v(0.3, 0.4, 1)))
        val dir = D.dir(104, -10)
        val top = lie.both(arm = fk(dir, 5f, V3.UP))
        val low = lie.both(arm = fk(dir, 116f, V3.UP))
        prop(inclineBench(v(0, 0.45, 0), angle = 35f), wBar(plateR = 0.14f))
        repDown(top, low, down = 1.8f, up = 1.1f)
    }

    fun tricepsTatePress() = motion(View.FRENTE) {
        // Halteres acima do peito, palmas para os pés; cotovelos abrem e os halteres tocam o peito.
        val lie = lying()
        val pole = v(1, -0.2, 0.3)
        val top = lie.both(arm = ik(0.17, 0.0, 0.6, Frame.CHEST, pole = pole, grip = V3.LEFT))
        val low = lie.both(arm = ik(0.12, -0.08, 0.21, Frame.CHEST, pole = pole, grip = V3.LEFT))
        prop(flatBenchLying(), Gear.dumbbells())
        repDown(top, low, down = 2.0f, up = 1.2f)
    }

    fun supinoFechadoBarra() = motion(View.DESTAQUE) {
        val lie = lying()
        val pole = v(0.3, -1, 0.55)
        val top = lie.both(arm = ik(0.2, 1.16, -0.1, pole = pole))
        val bottom = lie.both(arm = ik(0.2, 0.75, 0.03, pole = pole))
        prop(flatBenchLying(), benchUprights(), Gear.barbell())
        repDown(top, bottom, down = 1.7f, up = 1.0f)
    }

    fun supinoFechadoSmith() = motion(View.DESTAQUE) {
        // No Smith a barra corre na vertical, presa aos trilhos.
        val lie = lying()
        val pole = v(0.3, -1, 0.55)
        val top = lie.both(arm = ik(0.2, 1.16, 0.0, pole = pole))
        val bottom = lie.both(arm = ik(0.2, 0.75, 0.0, pole = pole))
        val rails = static(
            Rod(v(0.62, 0, 0.0), v(0.62, 2.1, 0.0), 0.025f, Palette.FRAME),
            Rod(v(-0.62, 0, 0.0), v(-0.62, 2.1, 0.0), 0.025f, Palette.FRAME),
            box(v(-0.66, 2.08, -0.04), v(0.66, 2.14, 0.04), Palette.FRAME),
            box(v(-0.7, 0, -0.3), v(-0.54, 0.03, 0.3), Palette.FRAME),
            box(v(0.54, 0, -0.3), v(0.7, 0.03, 0.3), Palette.FRAME),
        )
        val carriage = Prop { s ->
            val y = (s.hand(Side.L).y + s.hand(Side.R).y) * 0.5f
            listOf(
                Box(v(0.62, y, 0.0), Rot.I, v(0.04f, 0.06f, 0.04f), Palette.DARK_METAL),
                Box(v(-0.62, y, 0.0), Rot.I, v(0.04f, 0.06f, 0.04f), Palette.DARK_METAL),
            )
        }
        prop(flatBenchLying(), rails, Gear.barbell(length = 1.5f, plates = 0), carriage,
            Gear.barbellAt(length = 1.9f, plates = 1) { s -> ((s.hand(Side.L) + s.hand(Side.R)) * 0.5f) to V3.LEFT })
        repDown(top, bottom, down = 1.7f, up = 1.0f)
    }

    fun jmPress() = motion(View.LADO) {
        // Desce a barra em direção ao queixo dobrando os cotovelos à frente (para os pés).
        val lie = lying()
        val pole = v(0.25, -0.35, 1)
        val top = lie.both(arm = ik(0.17, 1.15, -0.12, pole = pole))
        val bottom = lie.both(arm = ik(0.17, 0.84, -0.22, pole = pole))
        prop(flatBenchLying(), benchUprights(), Gear.barbell(plates = 1))
        repDown(top, bottom, down = 1.7f, up = 1.0f)
    }

    // ================================================================ Coices e mergulhos

    fun tricepsCoiceHalter() = motion(View.LADO) {
        // Joelho e mão esquerdos no banco, tronco paralelo ao chão; braço direito colado ao tronco.
        val base = Pose(root = v(0, 0.93, -0.05), pitch = 82f, neckFlex = -18f)
            .side(Side.L, leg = ik(0.12, 0.52, -0.47, pole = v(0, -1, 0.25), end = v(0, -0.2, -1)))
            .side(Side.R, leg = flatFoot(0.27, 0.08, pole = v(0.2, 0, 1)))
            .side(Side.L, arm = ik(0.17, 0.52, 0.52, pole = v(0.3, 0, -1), end = V3.FWD))
        val dir = D.dir(6, 80)
        val bent = base.side(Side.R, arm = fk(dir, 92f, grip = neutralGrip(dir, 92f)))
        val ext = base.side(Side.R, arm = fk(dir, 3f, grip = neutralGrip(dir, 3f)))
        prop(Gear.flatBench(v(0.12, 0, 0.05), length = 1.3f), Gear.dumbbells(Side.R))
        rep(bent, ext, toEnd = 0.9f, back = 1.6f, holdEnd = 0.8f)
    }

    fun tricepsCoicePolia() = motion(View.LADO) {
        // Polia baixa à frente, tronco inclinado, mão esquerda na coxa; o braço direito estende para trás.
        val base = Pose(root = v(0, 0.84, -0.12), pitch = 50f, neckFlex = -18f)
            .side(Side.L, leg = flatFoot(0.13, 0.28, pole = v(0.1, 0, 1)))
            .side(Side.R, leg = flatFoot(0.13, -0.12, pole = v(0.1, 0, 1)))
            .side(Side.L, arm = ik(0.15, 0.66, 0.28, pole = v(0.4, 0, -1)))
        val dir = D.dir(8, 80)
        val bent = base.side(Side.R, arm = fk(dir, 92f, grip = neutralGrip(dir, 92f)))
        val ext = base.side(Side.R, arm = fk(dir, 3f, grip = neutralGrip(dir, 3f)))
        val (st, a) = lowPulley(-0.5f, 0.85f)
        prop(st, Gear.cable(a, Side.R, column = false))
        rep(bent, ext, toEnd = 0.9f, back = 1.6f, holdEnd = 0.8f)
    }

    fun mergulhoMaquina() = motion(View.LADO) {
        // Sentado com as costas apoiadas, empurra as pegadas para baixo até estender os cotovelos.
        val sit = seated(0.55f, rootZ = 0f, pitch = 0f, feetX = 0.17f, feetZ = 0.38f).copy(neckFlex = 3f)
        val pole = v(0.3, 0, -1)
        val up = sit.both(arm = ik(0.27, 0.65, 0.12, pole = pole, grip = V3.FWD))
        val down = sit.both(arm = ik(0.25, 0.47, 0.06, pole = pole, grip = V3.FWD))
        val handles = Prop { s ->
            listOf(Side.L, Side.R).flatMap { side ->
                val pv = v(0.3f * side.sign, 0.56f, 0.55f)
                val h = s.hand(side)
                listOf(
                    sphere(pv, 0.05f, Palette.DARK_METAL),
                    Rod(pv, h + V3.LEFT * (0.03f * side.sign), 0.024f, Palette.FRAME),
                    Rod(h - V3.FWD * 0.06f, h + V3.FWD * 0.06f, 0.018f, Palette.METAL),
                )
            }
        }
        prop(static(seatFor(sit, back = true) + listOf(
            box(v(-0.4, 0, 0.5), v(0.4, 0.04, 0.62), Palette.FRAME),
            Rod(v(0.36, 0, 0.55), v(0.36, 0.6, 0.55), 0.03f, Palette.FRAME),
            Rod(v(-0.36, 0, 0.55), v(-0.36, 0.6, 0.55), 0.03f, Palette.FRAME),
        )), handles, Gear.weightStack(v(0.75f, 0, -0.35f)))
        rep(up, down, toEnd = 1.0f, back = 1.8f, holdEnd = 0.5f)
    }

    fun mergulhoBancoComCarga() = motion(View.LADO) {
        // Mãos na borda do banco de trás, calcanhares no banco da frente, anilha sobre as coxas.
        val hands = ik(0.2, 0.47, -0.27, pole = v(0.15, 0.2, -1), end = v(0, -0.35, 1))
        val heel = ik(0.12, 0.5, 0.66, pole = v(0.1, 1, 0.2), end = v(0.1, 0.6, 1))
        val top = Pose(root = v(0, 0.52, -0.1), pitch = 4f, neckFlex = 2f).both(arm = hands, leg = heel)
        val bottom = Pose(root = v(0, 0.37, -0.05), pitch = 6f, neckFlex = 2f).both(arm = hands, leg = heel)
        val plate = Prop { s ->
            val c = (lerp(s.leg(Side.L).root, s.leg(Side.L).mid, 0.5f) + lerp(s.leg(Side.R).root, s.leg(Side.R).mid, 0.5f)) * 0.5f
            val n = (s.leg(Side.L).front + s.leg(Side.R).front).norm()
            listOf(disc(c + n * 0.11f, n, 0.2f, 0.04f, Palette.PLATE_RIM, seeThrough = false))
        }
        prop(Gear.flatBench(v(0, 0, -0.32), length = 1.1f, yaw = 90f), Gear.flatBench(v(0, 0, 0.72), length = 1.1f, yaw = 90f), plate)
        repDown(top, bottom, down = 1.6f, up = 1.0f)
    }

    // ================================================================ Antebraço e pegada

    /** Sentado na ponta do banco, tronco à frente, antebraços apoiados nas coxas. */
    private fun wristSeat() = Pose(root = v(0, 0.52, -0.08), pitch = 32f, flex = 12f, neckFlex = 22f)
        .both(leg = flatFoot(0.15, 0.36, pole = v(0.15, 0.3, 1)))

    /** Punho parado em [wrist]; a mão aponta para [hand] (mundo). */
    private fun onWrist(wrist: V3, hand: V3, grip: V3? = null, pole: V3 = v(0.2, -1, -0.3)) =
        hand.norm().let { e -> ik(wrist.x + e.x * Body.GRIP, wrist.y + e.y * Body.GRIP, wrist.z + e.z * Body.GRIP, pole = pole, end = e, grip = grip) }

    private val wristL = v(0.13, 0.665, 0.43)

    /** Flexão/extensão de punho com 4 poses (o punho não sai do lugar no meio do arco). */
    private fun MotionBuilder.wristRep(base: Pose, from: V3, to: V3, sides: List<Side>, grip: V3? = null, rest: Pose.() -> Pose = { this }) {
        fun at(h: V3): Pose {
            var p = base
            for (sd in sides) p = p.side(sd, arm = onWrist(wristL, h, grip))
            return p.rest()
        }
        val mid = (from.norm() + to.norm()).norm()
        key(at(from), hold = 0.35f, move = 0.5f, effort = 0.2f)
        key(at(mid), hold = 0f, move = 0.5f, effort = 0.7f)
        key(at(to), hold = 0.4f, move = 0.8f, effort = 1f)
        key(at(mid), hold = 0f, move = 0.8f, effort = 0.6f)
    }

    fun roscaPunhoBarra() = motion(View.LADO) {
        val base = wristSeat()
        prop(Gear.flatBench(v(0, 0, -0.55), length = 1.1f), Gear.barbell(length = 1.3f, plates = 1, plateR = 0.13f))
        wristRep(base, v(0, -0.85, 0.5), v(0, 0.8, 0.6), listOf(Side.L, Side.R))
    }

    fun roscaPunhoHalter() = motion(View.LADO) {
        val base = wristSeat().side(Side.L, arm = onWrist(wristL, v(0, -0.2, 1)))
        prop(Gear.flatBench(v(0, 0, -0.55), length = 1.1f), Gear.dumbbells(Side.R))
        wristRep(base, v(0, -0.85, 0.5), v(0, 0.8, 0.6), listOf(Side.R), grip = V3.LEFT)
    }

    fun roscaPunhoInversaBarra() = motion(View.LADO) {
        // Palmas para baixo: a mão sobe estendendo o punho (amplitude menor que na rosca de punho).
        val base = wristSeat()
        prop(Gear.flatBench(v(0, 0, -0.55), length = 1.1f), Gear.barbell(length = 1.3f, plates = 1, plateR = 0.11f))
        wristRep(base, v(0, -0.75, 0.66), v(0, 0.6, 0.8), listOf(Side.L, Side.R))
    }

    fun roscaPunhoAtrasCorpo() = motion(View.LADO) {
        // Barra atrás do corpo, palmas para trás: a flexão do punho leva a barra para trás e para cima.
        val base = stand(feetX = 0.13f)
        val dir = D.dir(12, 172)
        val down = base.both(arm = fk(dir, 2f, end = v(0, -0.88, 0.48).norm()))
        val up = base.both(arm = fk(dir, 2f, end = v(0, -0.2, -0.98).norm()))
        prop(Gear.barbell(length = 1.3f, plates = 1, plateR = 0.13f))
        rep(down, up, toEnd = 0.9f, back = 1.6f, holdEnd = 0.5f)
        hidden += View.CIMA
    }

    fun roloDePunho() = motion(View.DESTAQUE) {
        // Braços estendidos à frente; as mãos giram o bastão alternadamente e a anilha sobe enrolando a corda.
        // O progresso da corda vai no neckTwist (0..1 grau, invisível): o motor não passa o tempo aos aparelhos.
        val base = stand(feetX = 0.14f)
        val dir = D.dir(88, 8)
        fun turn(leftFlexed: Boolean, progress: Float): Pose {
            val flex = v(0, -0.75, 0.66).norm()
            val ext = v(0, 0.55, 0.83).norm()
            return base.copy(neckTwist = progress)
                .side(Side.L, arm = fk(dir, 0f, end = if (leftFlexed) flex else ext))
                .side(Side.R, arm = fk(dir, 0f, end = if (leftFlexed) ext else flex))
        }
        val roller = Prop { s ->
            val a = s.hand(Side.L)
            val b = s.hand(Side.R)
            val ax = (a - b).norm()
            val c = (a + b) * 0.5f
            val pr = s.pose.neckTwist.coerceIn(0f, 1f)
            val plateY = c.y - (1.05f - 0.7f * pr)
            listOf(
                Rod(a + ax * 0.06f, b - ax * 0.06f, 0.018f, Palette.WOOD),
                disc(c, ax, 0.024f + 0.018f * pr, 0.07f, Palette.CABLE, seeThrough = false),
                Cable(c + V3.DOWN * (0.024f + 0.018f * pr), v(c.x, plateY + 0.12f, c.z), 2f, Palette.CABLE),
                disc(v(c.x, plateY, c.z), V3.FWD, 0.12f, 0.035f, Palette.PLATE_RIM),
            )
        }
        prop(roller)
        val n = 8
        for (i in 0..n) key(turn(i % 2 == 0, i / n.toFloat()), hold = 0.05f, move = 0.42f, effort = 0.9f)
        for (i in n - 1 downTo 1) key(turn(i % 2 == 0, i / n.toFloat()), hold = 0.05f, move = 0.5f, effort = 0.6f)
        hidden += View.CIMA
    }

    /** Duas anilhas lisas presas pela borda na mão (pinça). */
    private fun pinchedPlates(side: Side) = Prop { s ->
        val t = s.hand(side)
        val ax = V3.LEFT
        val c = t + V3.DOWN * 0.11f
        listOf(
            disc(c + ax * 0.014f, ax, 0.13f, 0.022f, Palette.PLATE_RIM, seeThrough = false),
            disc(c - ax * 0.014f, ax, 0.13f, 0.022f, Palette.PLATE_RIM, seeThrough = false),
        )
    }

    fun pincaAnilhas() = motion(View.FRENTE) {
        // Pega as anilhas do chão agachando e sustenta em pé com o braço estendido ao lado do corpo.
        val stance = flatFoot(0.15, 0.02, pole = v(0.3, 0, 1))
        val standUp = Pose(root = v(0, Body.HIP_Y - 0.015f, 0), shrugR = -0.25f)
            .both(leg = stance).both(arm = fk(D.dir(6, 90), 8f)).side(Side.R, arm = fk(D.dir(12, 90), 2f))
        val low = Pose(root = v(0, 0.6, -0.2), pitch = 34f, flex = 6f, neckFlex = -18f)
            .both(leg = stance).both(arm = fk(D.dir(10, 60), 8f)).side(Side.R, arm = fk(D.dir(16, 80), 2f))
        prop(pinchedPlates(Side.R))
        hold(low, standUp, seconds = 3.2f, enter = 1.5f)
        hidden += View.CIMA
    }

    fun sustentacaoHalteres() = motion(View.FRENTE) {
        // Pega os halteres do chão com a coluna neutra, sobe e sustenta com os ombros baixos.
        val stance = flatFoot(0.14, 0.02, pole = v(0.3, 0, 1))
        val g = V3.FWD
        val low = Pose(root = v(0, 0.47, -0.25), pitch = 42f, flex = 4f, neckFlex = -22f)
            .both(leg = stance, arm = ik(0.3, 0.25, 0.08, pole = v(0.3, 0, -1), grip = g))
        val top = Pose(root = v(0, Body.HIP_Y - 0.015f, 0), shrugL = -0.25f, shrugR = -0.25f, protractL = -0.25f, protractR = -0.25f)
            .both(leg = stance, arm = ik(0.27, 0.78, 0.0, pole = v(0.3, 0, -1), grip = g))
        prop(Gear.dumbbells(size = 1.3f))
        hold(low, top, seconds = 3.2f, enter = 1.4f)
        hidden += View.CIMA
    }

    /** Halter segurado por uma ponta só: cabo saindo da mão e a carga na outra ponta. */
    private fun endLoadedDumbbell(side: Side) = Prop { s ->
        val t = s.hand(side)
        val g = s.arm(side).grip
        listOf(
            Rod(t - g * 0.04f, t + g * 0.2f, 0.016f, Palette.METAL),
            disc(t + g * 0.2f, g, 0.07f, 0.06f, Palette.BELL),
        )
    }

    fun rotacaoPunhoHalter() = motion(View.FRENTE) {
        // Antebraço direito na coxa, halter vertical; gira para dentro, volta, gira para fora.
        val base = wristSeat().side(Side.L, arm = onWrist(wristL, v(0, -0.2, 1)))
        val e = v(0, -0.1, 1)
        fun rot(deg: Float): Pose {
            val r = br.com.rumoaos5km.motion.rad(deg)
            val g = v(-kotlin.math.sin(r), kotlin.math.cos(r), 0)
            return base.side(Side.R, arm = onWrist(wristL, e, grip = g))
        }
        key(rot(0f), hold = 0.3f, move = 1.1f, effort = 0.3f)
        key(rot(70f), hold = 0.3f, move = 1.1f, effort = 0.9f)
        key(rot(0f), hold = 0.3f, move = 1.1f, effort = 0.3f)
        key(rot(-70f), hold = 0.3f, move = 1.1f, effort = 0.9f)
        prop(Gear.flatBench(v(0, 0, -0.55), length = 1.1f), endLoadedDumbbell(Side.R))
    }
}
