package br.com.rumoaos5km.motion.library

import br.com.rumoaos5km.motion.Body
import br.com.rumoaos5km.motion.Box
import br.com.rumoaos5km.motion.Cable
import br.com.rumoaos5km.motion.Fk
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
import br.com.rumoaos5km.motion.lerp
import br.com.rumoaos5km.motion.sphere
import br.com.rumoaos5km.motion.v

/** Animações do grupo Alongamento. Lista de ids: android/tools/motion-preview/grupos/Alongamento.txt */
object Alongamento : MotionGroup {
    override val name = "Alongamento"
    override val motions: Map<String, () -> Motion> = mapOf(
        // Pescoço e ombros
        "alongamento-pescoco-flexao" to ::pescocoFlexao,
        "alongamento-trapezio-superior" to ::trapezioSuperior,
        "alongamento-levantador-escapula" to ::levantadorEscapula,
        "alongamento-peitoral-maos-atras" to ::peitoralMaosAtras,
        "alongamento-deltoide-posterior-cruzado" to ::deltoidePosteriorCruzado,
        "alongamento-deltoide-anterior-bastao" to ::deltoideAnteriorBastao,
        "alongamento-triceps-acima-cabeca" to ::tricepsAcimaCabeca,
        "alongamento-flexores-punho" to ::flexoresPunho,
        "alongamento-extensores-punho" to ::extensoresPunho,
        "alongamento-romboides-abraco" to ::romboidesAbraco,
        "alongamento-dorsal-lateral-em-pe" to ::dorsalLateralEmPe,
        // Paredes, aparelhos e quatro apoios (membros superiores)
        "alongamento-peitoral-parede" to ::peitoralParede,
        "alongamento-peitoral-porta" to ::peitoralPorta,
        "alongamento-peitoral-bola-suica" to ::peitoralBolaSuica,
        "alongamento-peitoral-espaldar" to ::peitoralEspaldar,
        "alongamento-sleeper" to ::sleeper,
        "alongamento-rotadores-toalha" to ::rotadoresToalha,
        "alongamento-ombro-rotacao-externa-parede" to ::ombroRotacaoExternaParede,
        "alongamento-triceps-parede" to ::tricepsParede,
        "alongamento-biceps-parede" to ::bicepsParede,
        "alongamento-biceps-sentado" to ::bicepsSentado,
        "alongamento-punhos-quatro-apoios" to ::punhosQuatroApoios,
        "alongamento-dorsal-barra-fixa" to ::dorsalBarraFixa,
        "alongamento-dorsal-espaldar" to ::dorsalEspaldar,
        "alongamento-dorsal-bola-suica" to ::dorsalBolaSuica,
        // Tronco: lombar, oblíquos, abdômen e posturas no chão
        "alongamento-lombar-joelhos-ao-peito" to ::lombarJoelhosAoPeito,
        "alongamento-lombar-sentado-flexao" to ::lombarSentadoFlexao,
        "alongamento-torcao-lombar-deitado" to ::torcaoLombarDeitado,
        "alongamento-obliquos-sentado-torcao" to ::obliquosSentadoTorcao,
        "alongamento-lateral-bola-suica" to ::lateralBolaSuica,
        "alongamento-abdomen-cobra" to ::abdomenCobra,
        "alongamento-esfinge" to ::esfinge,
        "alongamento-abdomen-bola-suica" to ::abdomenBolaSuica,
        "postura-crianca" to ::posturaCrianca,
        "postura-crianca-lateral" to ::posturaCriancaLateral,
        "postura-cachorro-olhando-baixo" to ::cachorroOlhandoBaixo,
        "postura-cachorro-olhando-cima" to ::cachorroOlhandoCima,
        // Quadril, coxas e glúteos
        "alongamento-psoas-ajoelhado" to ::psoasAjoelhado,
        "alongamento-psoas-em-pe" to ::psoasEmPe,
        "alongamento-sofa" to ::sofa,
        "alongamento-quadriceps-em-pe" to ::quadricepsEmPe,
        "alongamento-quadriceps-deitado-lado" to ::quadricepsDeitadoLado,
        "alongamento-quadriceps-elastico" to ::quadricepsElastico,
        "alongamento-posteriores-em-pe" to ::posterioresEmPe,
        "alongamento-posteriores-sentado" to ::posterioresSentado,
        "alongamento-posteriores-deitado-elastico" to ::posterioresDeitadoElastico,
        "alongamento-posteriores-banco" to ::posterioresBanco,
        "alongamento-posteriores-pernas-afastadas" to ::posterioresPernasAfastadas,
        "alongamento-figura-4-deitado" to ::figura4Deitado,
        "alongamento-figura-4-sentado" to ::figura4Sentado,
        "alongamento-piriforme" to ::piriforme,
        "alongamento-pombo" to ::pombo,
        "alongamento-gluteo-medio-cruzado-em-pe" to ::gluteoMedioCruzado,
        // Adutores, panturrilha, tibial e posturas
        "alongamento-borboleta" to ::borboleta,
        "alongamento-sapo" to ::sapo,
        "alongamento-adutores-lateral-em-pe" to ::adutoresLateralEmPe,
        "alongamento-adutores-parede" to ::adutoresParede,
        "alongamento-abdutores-tfl-deitado" to ::abdutoresTflDeitado,
        "alongamento-panturrilha-parede" to ::panturrilhaParede,
        "alongamento-soleo-parede" to ::soleoParede,
        "alongamento-panturrilha-degrau" to ::panturrilhaDegrau,
        "alongamento-panturrilha-elastico" to ::panturrilhaElastico,
        "alongamento-tibial-ajoelhado" to ::tibialAjoelhado,
        "alongamento-tibial-em-pe" to ::tibialEmPe,
        "postura-pinca-em-pe" to ::posturaPinca,
        "postura-lagarto" to ::posturaLagarto,
        "postura-borboleta-deitada" to ::borboletaDeitada,
        "postura-agachamento-profundo" to ::agachamentoProfundo,
    )
}

// =====================================================================================
// Ajudantes de geometria
// =====================================================================================

private val L = Side.L
private val R = Side.R

/** Parede translúcida (não esconde o boneco nas câmeras que olham através dela). */
private val WALL = 0x5C70869A.toInt()
private val WALL_EDGE = 0xFF4A5C6C.toInt()

private fun pelvisRot(p: Pose) = Rot.y(p.yaw) * Rot.z(p.roll) * Rot.x(p.pitch)
private fun Pose.hipW(s: Side) = root + pelvisRot(this).apply(v(Body.HIP_HALF * s.sign, 0, 0))
private fun Pose.sk(): Skeleton = Rig.solve(this)
private fun Skeleton.headPt(local: V3) = head + neckRot.apply(local)
private fun mid(a: V3, b: V3) = (a + b) * 0.5f

/** Braço por direções no MUNDO (braço e antebraço); vira FK no referencial do tórax. */
private fun Pose.armDirsW(s: Side, upper: V3, fore: V3, end: V3? = null, grip: V3? = null, straightHint: V3 = V3.FWD): Pose {
    val cr = sk().chestRot
    val u = upper.norm()
    val f = fore.norm()
    val bend = Rig.angle(u, f)
    val bt = if (bend > 3f) cr.inverseApply(f) else straightHint
    return withArm(s, Fk(cr.inverseApply(u), bend, bt, end?.let { cr.inverseApply(it.norm()) }, grip?.let { cr.inverseApply(it.norm()) }))
}

/**
 * Braço em FK que leva a pegada da mão até [tip] (mundo). [pole] (referencial do tórax, lado real)
 * diz para onde vai o cotovelo. FK interpola girando, então a mão não atravessa o corpo.
 */
private fun Pose.reach(s: Side, tip: V3, pole: V3, end: V3? = null, grip: V3? = null): Pose {
    val skel = sk()
    val sh = skel.arm(s).root
    val poleW = skel.chestRot.apply(pole).norm()
    var hd = end?.norm() ?: (tip - sh).norm()
    var r = Rig.twoBone(sh, tip - hd * Body.GRIP, Body.UPPER_ARM, Body.FOREARM, poleW)
    if (end == null) repeat(3) {
        hd = (r.second - r.first).norm()
        r = Rig.twoBone(sh, tip - hd * Body.GRIP, Body.UPPER_ARM, Body.FOREARM, poleW)
    }
    return armDirsW(s, r.first - sh, r.second - r.first, end, grip)
}

/** Braço em IK no mundo (mão fixa em algo parado), sem espelhar. */
private fun Pose.handW(s: Side, tip: V3, pole: V3, end: V3? = null, grip: V3? = null) =
    withArm(s, Ik(tip, Frame.WORLD, pole, end, grip))

/** Perna por pontos no mundo (joelho e tornozelo); vira FK no referencial da bacia. */
private fun Pose.legFkW(s: Side, knee: V3, ankle: V3, end: V3? = null, straightHint: V3 = V3.BACK): Pose {
    val pr = pelvisRot(this)
    val h = hipW(s)
    val u = (knee - h).norm()
    val f = (ankle - knee).norm()
    val bend = Rig.angle(u, f)
    val bt = if (bend > 3f) pr.inverseApply(f) else straightHint
    return withLeg(s, Fk(pr.inverseApply(u), bend, bt, end?.let { pr.inverseApply(it.norm()) }))
}

/** Perna em FK que leva o tornozelo a [ankle] com o joelho para [pole] (mundo). */
private fun Pose.legReach(s: Side, ankle: V3, pole: V3, end: V3? = null): Pose {
    val h = hipW(s)
    val (k, a) = Rig.twoBone(h, ankle, Body.THIGH, Body.SHIN, pole.norm())
    return legFkW(s, k, a, end)
}

/** Perna em IK no mundo: tornozelo em [ankle], joelho para o lado de [knee]. Sem espelhar. */
private fun Pose.legK(s: Side, ankle: V3, knee: V3, end: V3? = null): Pose {
    val m = mid(hipW(s), ankle)
    return withLeg(s, Ik(ankle, Frame.WORLD, (knee - m).norm(), end))
}

/** [legK] nos dois lados (escreva o lado esquerdo, x positivo). */
private fun Pose.legsK(ankle: V3, knee: V3, end: V3? = null) =
    legK(L, ankle, knee, end).legK(R, ankle.mirrorX(), knee.mirrorX(), end?.mirrorX())

/** Mãos apoiadas nas coxas (sentado). */
private fun Pose.handsOnThighs(): Pose {
    val skel = sk()
    fun pt(s: Side) = skel.leg(s).let { it.root + (it.mid - it.root) * 0.7f } + v(0, 0.09, 0)
    return reach(L, pt(L), v(0.6, -0.3, -0.6)).reach(R, pt(R), v(-0.6, -0.3, -0.6))
}

/** Tornozelo no chão um pouco mais alto (canela inclinada: o pé gira e afundaria). */
private fun footB(x: Number, z: Number, pole: V3? = null, end: V3? = V3.FWD) = Ik(v(x, 0.095, z), Frame.WORLD, pole, end)

private fun stand(w: Float = 0.12f) = Pose().both(leg = foot(w, 0.0))
/** Em pé com os pés fixos apontando para a frente (o tronco pode girar sem girar os pés). */
private fun standFixed(w: Float = 0.12f) = Pose().both(leg = foot(w, 0.0, end = V3.FWD))

/** Sentado num banco reto (transversal), pés no chão. */
private fun sitting() = Pose(root = v(0, 0.52, 0)).both(leg = foot(0.15, 0.44, pole = v(0.1, 0.4, 1)))
private fun seatBench() = Gear.flatBench(v(0, 0, -0.02), length = 1.0f, h = 0.44f, yaw = 90f)

// ---------------------------------------------------------------- Cenário

/** Parede vertical paralela ao plano x (face em z = [face]); [away] = +1 se a parede fica para +z. */
private fun wallZ(face: Float, away: Float, x0: Float = -0.75f, x1: Float = 0.75f, h: Float = 2.1f): Prop {
    val z0 = minOf(face, face + 0.05f * away)
    val z1 = maxOf(face, face + 0.05f * away)
    return static(
        box(v(x0, 0, z0), v(x1, h, z1), WALL),
        Rod(v(x0, h, face), v(x1, h, face), 0.012f, WALL_EDGE),
        Rod(v(x0, 0.01, face), v(x1, 0.01, face), 0.012f, WALL_EDGE),
    )
}

/** Parede vertical paralela ao plano z (face em x = [face]); [away] = +1 se a parede fica para +x. */
private fun wallX(face: Float, away: Float, z0: Float = -0.75f, z1: Float = 0.75f, h: Float = 2.1f): Prop {
    val x0 = minOf(face, face + 0.05f * away)
    val x1 = maxOf(face, face + 0.05f * away)
    return static(
        box(v(x0, 0, z0), v(x1, h, z1), WALL),
        Rod(v(face, h, z0), v(face, h, z1), 0.012f, WALL_EDGE),
        Rod(v(face, 0.01, z0), v(face, 0.01, z1), 0.012f, WALL_EDGE),
    )
}

/** Espaldar (barras de parede) com degraus ao longo de x, no plano z = [z]. */
private fun espaldar(z: Float, x0: Float = -0.5f, x1: Float = 0.5f): Prop {
    val out = mutableListOf<Shape>()
    for (x in listOf(x0, x1)) out += box(v(x - 0.035f, 0, z - 0.04f), v(x + 0.035f, 2.45f, z + 0.04f), Palette.WOOD)
    var y = 0.15f
    while (y < 2.42f) { out += Rod(v(x0, y, z), v(x1, y, z), 0.016f, Palette.WOOD); y += 0.15f }
    return static(*out.toTypedArray())
}

private val BALL = 0xFF3A6E8F.toInt()

/** Ajoelhado: joelhos no chão em z = [kz], peito dos pés no chão atrás. */
private fun Pose.kneelLegs(kz: Float = 0f, w: Float = 0.12f) =
    legsK(v(w, 0.07, kz - 0.43), v(w, 0.06, kz), end = v(0, -0.3, -1))

private fun static(vararg s: Shape) = br.com.rumoaos5km.motion.static(*s)

/** Bastão de madeira entre as mãos. */
private fun stick(length: Float = 1.25f) = Prop { s ->
    val a = s.hand(L)
    val b = s.hand(R)
    val c = mid(a, b)
    val ax = (a - b).let { if (it.len() < 1e-3f) s.chestRot.apply(V3.LEFT) else it }.norm()
    listOf(Rod(c - ax * (length / 2), c + ax * (length / 2), 0.017f, Palette.WOOD))
}

// =====================================================================================
// Pescoço, ombros e braços
// =====================================================================================

/** Sentado, queixo ao peito e mãos entrelaçadas atrás da cabeça (só o peso dos braços). */
private fun pescocoFlexao() = motion(View.LADO) {
    val rest = sitting().handsOnThighs()
    val chin = sitting().copy(neckFlex = 30f).handsOnThighs()
    val hold = sitting().copy(neckFlex = 50f, shrugL = -0.3f, shrugR = -0.3f).let { p ->
        val h = p.sk()
        p.reach(L, h.headPt(v(0.035, 0.05, -0.13)), v(1, 0.1, 0.9))
            .reach(R, h.headPt(v(-0.035, 0.05, -0.13)), v(-1, 0.1, 0.9))
    }
    prop(seatBench())
    key(rest, hold = 0.4f, move = 1.3f, effort = 0.1f)
    key(chin, hold = 0.3f, move = 1.3f, effort = 0.5f)
    key(hold, hold = 3.0f, move = 1.6f, effort = 0.9f)
    hidden += View.CIMA
}

/** Sentado segurando o banco com a mão esquerda; inclina e gira a cabeça para a direita, mão direita apoia. */
private fun trapezioSuperior() = motion(View.FRENTE) {
    fun holdBench(p: Pose) = p.reach(L, v(0.27, 0.45, 0.13), v(0.3, 0, -1), end = V3.DOWN)
    val base = holdBench(sitting().copy(shrugL = -0.5f)).let { it.reach(R, it.sk().leg(R).let { l -> l.root + (l.mid - l.root) * 0.7f } + v(0, 0.09, 0), v(-0.6, -0.3, -0.6)) }
    val stretch = holdBench(sitting().copy(neckSide = 36f, neckTwist = -14f, shrugL = -0.6f)).let { p ->
        p.reach(R, p.sk().headPt(v(0.075, 0.07, 0.0)), v(-1, 0.6, 0.3))
    }
    prop(seatBench())
    hold(base, stretch, seconds = 3f)
    hidden += View.CIMA
}

/** Sentado: gira a cabeça 45° para a direita, olha para o bolso e a mão direita puxa a nuca. */
private fun levantadorEscapula() = motion(View.DESTAQUE) {
    fun leftArm(p: Pose) = p.armDirsW(L, v(0.15, -1, 0.25), v(0.15, -1, 0.35))
    val base = leftArm(sitting()).let { it.reach(R, it.sk().leg(R).let { l -> l.root + (l.mid - l.root) * 0.7f } + v(0, 0.09, 0), v(-0.6, -0.3, -0.6)) }
    val stretch = leftArm(sitting().copy(neckTwist = -40f, neckFlex = 34f, neckSide = 8f, shrugL = -0.4f)).let { p ->
        p.reach(R, p.sk().headPt(v(0.02, 0.07, -0.09)), v(-0.8, 1, 0.5))
    }
    prop(seatBench())
    hold(base, stretch, seconds = 3f)
    hidden += View.CIMA
}

/** Em pé, mãos entrelaçadas atrás das costas; aproxima as escápulas e eleva as mãos. */
private fun peitoralMaosAtras() = motion(View.LADO) {
    val rest = stand()
    val clasp = stand().both(arm = fk(D.dir(24, 222), 6f))
    val lift = stand().copy(protractL = -1f, protractR = -1f, shrugL = -0.2f, shrugR = -0.2f, neckFlex = -4f)
        .both(arm = fk(D.dir(50, 204), 4f))
    key(rest, hold = 0.4f, move = 1.2f, effort = 0.1f)
    key(clasp, hold = 0.3f, move = 1.3f, effort = 0.4f)
    key(lift, hold = 3.0f, move = 1.6f, effort = 0.9f)
    hidden += View.CIMA
}

/** Braço direito cruzado à frente do peito, a mão esquerda puxa pelo cotovelo. */
private fun deltoidePosteriorCruzado() = motion(View.FRENTE) {
    fun pull(p: Pose): Pose {
        val s = p.sk()
        val a = s.arm(R)
        val tip = a.mid + (a.end - a.mid).norm() * 0.05f + v(0.0, 0.0, 0.06)
        return p.reach(L, tip, v(0.6, -1, -0.2))
    }
    val rest = stand()
    val light = pull(stand().side(R, arm = fk(D.dir(88, -38), 4f)))
    val stretch = pull(stand().copy(protractR = 0.3f, shrugR = -0.2f, twist = 6f).side(R, arm = fk(D.dir(86, -66), 4f)))
    key(rest, hold = 0.4f, move = 1.3f, effort = 0.1f)
    key(light, hold = 0.3f, move = 1.2f, effort = 0.4f)
    key(stretch, hold = 3.0f, move = 1.6f, effort = 0.9f)
    hidden += View.CIMA
}

/** Bastão atrás do corpo, braços estendidos: eleva para trás sem inclinar o tronco. */
private fun deltoideAnteriorBastao() = motion(View.LADO) {
    val g = V3.LEFT
    val low = stand().both(arm = fk(D.dir(19, 180), 3f, grip = g))
    val high = stand().copy(protractL = -0.8f, protractR = -0.8f).both(arm = fk(D.dir(56, 180), 3f, grip = g))
    prop(stick())
    hold(low, high, seconds = 3f, enter = 1.6f)
    hidden += View.CIMA
}

/** Braço direito para cima com o cotovelo dobrado; a mão esquerda puxa o cotovelo para trás da cabeça. */
private fun tricepsAcimaCabeca() = motion(View.TRAS) {
    fun pull(p: Pose): Pose {
        val e = p.sk().arm(R).mid
        return p.reach(L, e + v(0.05, 0.03, 0.02), v(1, 0.7, 0.3))
    }
    val rest = stand()
    val up = pull(stand().side(R, arm = fk(D.dir(164, 22), 140f, bendTo = V3.BACK)))
    val stretch = pull(stand().copy(neckFlex = -4f).side(R, arm = fk(D.dir(170, -18), 155f, bendTo = V3.BACK)))
    key(rest, hold = 0.4f, move = 1.4f, effort = 0.1f)
    key(up, hold = 0.3f, move = 1.2f, effort = 0.4f)
    key(stretch, hold = 3.0f, move = 1.6f, effort = 0.9f)
    hidden += View.CIMA
}

/** Braço estendido à frente; a outra mão puxa os dedos (palma para cima) ou o dorso (palma para baixo). */
private fun wristStretch(palmUp: Boolean) = motion(View.LADO) {
    val upper = v(0.12, 0, 1) // braço direito, levemente para dentro
    val front = if (palmUp) V3.UP else V3.DOWN
    val endStraight = upper
    val endBent = v(0, -1, -0.45)
    fun grab(p: Pose, bent: Boolean): Pose {
        val a = p.sk().arm(R)
        val tip = if (palmUp) a.tip + v(0.0, -0.02, 0.045) else a.end + v(0.0, 0.03, 0.035)
        return if (bent) p.reach(L, tip, v(0.7, -1, -0.3), end = if (palmUp) v(-0.3, 0.6, 0.2) else v(-0.6, -0.5, 0.3)) else p
    }
    val rest = stand()
    val reachOut = stand().armDirsW(R, upper, upper, end = endStraight, straightHint = front)
    val stretch = grab(stand().copy(shrugR = -0.2f).armDirsW(R, upper, upper, end = endBent, straightHint = front), true)
    key(rest, hold = 0.4f, move = 1.2f, effort = 0.1f)
    key(reachOut, hold = 0.3f, move = 1.2f, effort = 0.3f)
    key(stretch, hold = 3.0f, move = 1.5f, effort = 0.9f)
    hidden += View.CIMA
}

private fun flexoresPunho() = wristStretch(palmUp = true)
private fun extensoresPunho() = wristStretch(palmUp = false)

/** Abraça os próprios ombros, arredonda a parte alta das costas e leva o queixo ao peito. */
private fun romboidesAbraco() = motion(View.LADO) {
    fun hug(p: Pose): Pose {
        val s = p.sk()
        val shR = s.arm(R).root
        val shL = s.arm(L).root
        val back = s.chestRot.apply(v(0, 0.02, -0.07))
        return p.reach(L, shR + back + s.chestRot.apply(v(-0.03, 0.03, 0)), v(0.1, 0.35, 1))
            .reach(R, shL + back + s.chestRot.apply(v(0.03, -0.03, 0)), v(-0.1, -0.45, 1))
    }
    val rest = stand()
    val light = hug(stand().copy(protractL = 0.5f, protractR = 0.5f))
    val round = hug(stand().copy(flex = 22f, protractL = 1f, protractR = 1f, neckFlex = 24f))
    key(rest, hold = 0.4f, move = 1.4f, effort = 0.1f)
    key(light, hold = 0.3f, move = 1.3f, effort = 0.4f)
    key(round, hold = 3.0f, move = 1.6f, effort = 0.9f)
    hidden += View.CIMA
}

/** Pés juntos, braço direito para cima, a mão esquerda segura o punho e o tronco inclina para a esquerda. */
private fun dorsalLateralEmPe() = motion(View.FRENTE) {
    fun holdWrist(p: Pose) = p.reach(L, p.sk().arm(R).end + v(0.02, -0.03, 0.03), v(1, 0.5, 0.4))
    val rest = stand(0.07f)
    val up = holdWrist(stand(0.07f).copy(side = -4f).side(R, arm = fk(D.dir(168, -30), 10f)))
    val lean = holdWrist(stand(0.07f).copy(side = -30f, roll = 0f, root = v(-0.03, Body.HIP_Y, 0)).side(R, arm = fk(D.dir(164, -50), 10f)))
    key(rest, hold = 0.4f, move = 1.4f, effort = 0.1f)
    key(up, hold = 0.3f, move = 1.3f, effort = 0.4f)
    key(lean, hold = 3.0f, move = 1.6f, effort = 0.9f)
    hidden += View.CIMA
}

// =====================================================================================
// Paredes, aparelhos e quatro apoios (membros superiores)
// =====================================================================================

/** De lado para a parede (à direita), antebraço apoiado com o cotovelo na altura do ombro; gira o tronco para longe. */
private fun peitoralParede() = motion(View.DESTAQUE) {
    fun feet(p: Pose) = p.side(L, leg = footB(0.12, -0.05)).side(R, leg = foot(0.12, 0.22, end = V3.FWD))
    fun arm(p: Pose) = p.handW(R, v(-0.48, 1.79, -0.02), pole = v(-1, -0.8, 0), end = V3.UP)
    val base = arm(feet(Pose(root = v(0, 0.94, 0.06))))
    val stretch = arm(feet(Pose(root = v(0, 0.93, 0.1), yaw = 28f, twist = 18f, shrugR = -0.3f)))
    prop(wallX(-0.53f, -1f, z0 = -0.6f, z1 = 0.6f))
    hold(base, stretch, seconds = 3f)
    hidden += View.CIMA
}

/** No vão da porta com os antebraços nos batentes; passa o peso para a frente. */
private fun peitoralPorta() = motion(View.DESTAQUE) {
    fun feet(p: Pose) = p.side(L, leg = footB(0.12, 0.32, pole = v(0.1, 0, 1))).side(R, leg = footB(0.12, -0.1))
    fun arms(p: Pose) = p.handW(L, v(0.475, 1.79, 0.0), pole = v(1, -0.8, -0.3), end = V3.UP)
        .handW(R, v(-0.475, 1.79, 0.0), pole = v(-1, -0.8, -0.3), end = V3.UP)
    val base = arms(feet(Pose(root = v(0, 0.94, 0.0))))
    val lean = arms(feet(Pose(root = v(0, 0.91, 0.2), pitch = 5f, shrugL = -0.3f, shrugR = -0.3f)))
    val door = mutableListOf<Shape>()
    for (sg in listOf(-1f, 1f)) door += box(v(sg * 0.52f - 0.04f, 0, 0.05), v(sg * 0.52f + 0.04f, 2.1f, 0.16), Palette.WOOD)
    door += box(v(-0.56, 2.1, 0.05), v(0.56, 2.18, 0.16), Palette.WOOD)
    door += box(v(-0.95, 0, 0.08), v(-0.56, 2.18, 0.13), WALL)
    door += box(v(0.56, 0, 0.08), v(0.95, 2.18, 0.13), WALL)
    prop(static(*door.toTypedArray()))
    hold(base, lean, seconds = 3f, enter = 1.6f)
    hidden += View.CIMA
}

/** Ajoelhado ao lado da bola, braço direito aberto sobre ela, mão esquerda no chão; o peito desce. */
private fun peitoralBolaSuica() = motion(View.DESTAQUE) {
    // Bola à esquerda (do lado direito ela esconderia o corpo nas câmeras 3/4 e Lado).
    fun arms(p: Pose) = p.handW(R, v(-0.2, 0.03, 0.5), pole = v(-0.6, 0, -1), end = V3.FWD)
        .handW(L, v(0.8, 0.645, 0.48), pole = v(0, 1, -0.2), end = V3.LEFT)
    val base = arms(Pose(root = v(0, 0.5, 0), pitch = 80f, neckFlex = -15f).kneelLegs())
    val stretch = arms(Pose(root = v(0, 0.5, 0), pitch = 96f, flex = 6f, neckFlex = -10f, twist = -6f).kneelLegs())
    prop(Gear.mat(v(0, 0, 0.1), length = 1.5f, width = 0.7f), Gear.swissBall(v(0.64, 0.3, 0.48), 0.3f))
    hold(base, stretch, seconds = 3f)
}

/** De costas para o espaldar, mãos na barra à altura do quadril; desce o corpo à frente. */
private fun peitoralEspaldar() = motion(View.LADO) {
    fun hands(p: Pose) = p.handW(L, v(0.25, 0.95, -0.27), pole = v(0.5, 0, -1)).handW(R, v(-0.25, 0.95, -0.27), pole = v(-0.5, 0, -1))
    fun feet(p: Pose) = p.both(leg = footB(0.12, 0.22, pole = v(0.15, 0, 1)))
    val base = hands(feet(Pose(root = v(0, 0.93, 0.06))))
    val low = hands(feet(Pose(root = v(0, 0.72, 0.2), pitch = 6f, protractL = -0.6f, protractR = -0.6f)))
    prop(espaldar(-0.3f))
    hold(base, low, seconds = 3f, enter = 1.6f)
    hidden += View.CIMA
}

/** Deitado sobre o ombro direito, braço a 90° e cotovelo a 90°; a mão esquerda leva o antebraço ao chão. */
private fun sleeper() = motion(View.LADO) {
    val body = Pose(root = v(0, 0.24, 0), roll = 90f, neckSide = 6f).both(leg = fk(D.dir(35, 0), 45f))
    fun pose(fore: V3): Pose {
        val p = body.armDirsW(R, v(0, 0.08, 1), fore)
        val a = p.sk().arm(R)
        val fd = (a.end - a.mid).norm()
        val n = v(-fd.y, fd.x, 0).norm()
        return p.reach(L, a.end - fd * 0.03f + n * 0.07f, v(1, 0, -0.3))
    }
    val start = pose(v(0, 1, 0))
    val stretch = pose(v(0.88, 0.47, 0))
    prop(
        Gear.mat(v(-0.15, 0, 0.1), length = 1.9f, width = 0.8f, alongX = true),
        static(box(v(-0.84, 0, -0.14), v(-0.6, 0.15, 0.16), Palette.PAD)),
    )
    hold(start, stretch, seconds = 3f, enter = 1.8f)
}

/** Toalha: mão direita acima da cabeça, esquerda atrás da lombar; puxa para baixo e depois para cima. */
private fun rotadoresToalha() = motion(View.TRAS) {
    fun left(p: Pose, y: Float) = p.reach(L, v(-0.02, y, -0.2), v(1, -0.2, -0.7))
    val rest = stand()
    val set = left(stand().side(R, arm = fk(D.dir(170, 18), 145f, bendTo = V3.BACK)), 1.08f)
    val down = left(stand().copy(shrugL = -0.3f).side(R, arm = fk(D.dir(165, 14), 158f, bendTo = V3.BACK)), 0.97f)
    val up = left(stand().copy(shrugR = 0.3f).side(R, arm = fk(D.dir(176, 18), 130f, bendTo = V3.BACK)), 1.2f)
    // Toalha só aparece quando a mão direita já está no alto (nas costas).
    prop(Prop { s -> if (s.hand(R).y < s.neck.y) emptyList() else listOf(Cable(s.hand(R), s.hand(L), 7f, 0xFFE6E0D2.toInt())) })
    key(rest, hold = 0.4f, move = 1.5f, effort = 0.1f)
    key(set, hold = 0.3f, move = 1.2f, effort = 0.4f)
    key(down, hold = 2.4f, move = 1.4f, effort = 0.9f)
    key(up, hold = 2.4f, move = 1.5f, effort = 0.9f)
    hidden += View.CIMA
}

/** De frente para o batente, palma apoiada e cotovelo a 90° colado ao corpo; gira o tronco para longe. */
private fun ombroRotacaoExternaParede() = motion(View.TRAS) {
    fun arm(p: Pose) = p.handW(R, v(-0.21, 1.17, 0.33), pole = v(-0.3, -1, -0.2), end = V3.FWD)
    val feet = standFixed()
    val base = arm(feet)
    val stretch = arm(feet.copy(yaw = 24f, twist = 12f))
    prop(static(
        box(v(-0.17, 0, 0.26), v(-0.09, 2.05, 0.47), WALL),
        Rod(v(-0.17, 0, 0.26), v(-0.17, 2.05, 0.26), 0.014f, Palette.WOOD),
        box(v(-0.09, 0, 0.42), v(0.8, 2.05, 0.47), WALL),
    ))
    hold(base, stretch, seconds = 3f)
    hidden += View.CIMA
}

/** De frente para a parede, cotovelo direito dobrado apoiado acima da cabeça; aproxima o peito. */
private fun tricepsParede() = motion(View.LADO) {
    val wz = 0.15f
    fun arm(p: Pose): Pose {
        val sh = p.sk().arm(R).root
        val dz = wz - 0.045f - sh.z
        val e = v(sh.x + 0.03f, sh.y + kotlin.math.sqrt(maxOf(0.01f, 0.29f * 0.29f - dz * dz - 0.0009f)), wz - 0.045f)
        return p.armDirsW(R, e - sh, v(0.1, -0.85, -0.5))
    }
    val rest = Pose(root = v(0, Body.HIP_Y, -0.04)).both(leg = foot(0.12, -0.04))
    val up = arm(rest)
    val lean = arm(Pose(root = v(0, 0.945, 0.0), pitch = 3f, neckFlex = 12f).both(leg = foot(0.12, -0.04)))
    prop(wallZ(wz, 1f))
    key(rest, hold = 0.4f, move = 1.4f, effort = 0.1f)
    key(up, hold = 0.3f, move = 1.3f, effort = 0.4f)
    key(lean, hold = 3f, move = 1.6f, effort = 0.9f)
    hidden += View.CIMA
}

/** De lado para a parede, palma apoiada pouco abaixo do ombro e cotovelo estendido; gira o tronco para longe. */
private fun bicepsParede() = motion(View.DESTAQUE) {
    fun arm(p: Pose) = p.handW(R, v(-0.69, 1.34, -0.1), pole = v(0, -1, 0), end = V3.BACK)
    val base = arm(standFixed())
    val stretch = arm(standFixed().copy(yaw = 22f, twist = 12f))
    prop(wallX(-0.715f, -1f, z0 = -0.6f, z1 = 0.6f))
    hold(base, stretch, seconds = 3f)
    hidden += View.CIMA
}

/** Sentado, mãos atrás com os dedos para trás; o quadril desliza para a frente com os cotovelos estendidos. */
private fun bicepsSentado() = motion(View.LADO) {
    fun arms(p: Pose) = p.handW(L, v(0.2, 0.05, -0.18), pole = v(0.3, 0, -1), end = v(0, -0.25, -1))
        .handW(R, v(-0.2, 0.05, -0.18), pole = v(-0.3, 0, -1), end = v(0, -0.25, -1))
    fun legs(p: Pose) = p.legsK(v(0.14, 0.085, 0.7), v(0.14, 0.5, 0.35))
    val base = arms(legs(Pose(root = v(0, 0.1, 0))))
    val slide = arms(legs(Pose(root = v(0, 0.1, 0.12), protractL = -0.7f, protractR = -0.7f, neckFlex = -5f)))
    prop(Gear.mat(v(0, 0, 0.1), length = 1.4f))
    hold(base, slide, seconds = 3f, enter = 1.6f)
}

/** Quatro apoios com os dedos apontando para os joelhos; leva o quadril para trás. */
private fun punhosQuatroApoios() = motion(View.LADO) {
    fun hands(p: Pose) = p.handW(L, v(0.19, 0.03, 0.52), pole = v(0.2, 0, 1), end = V3.BACK)
        .handW(R, v(-0.19, 0.03, 0.52), pole = v(-0.2, 0, 1), end = V3.BACK)
    val base = hands(Pose(root = v(0, 0.5, 0), pitch = 80f, neckFlex = -20f).kneelLegs())
    val back = hands(Pose(root = v(0, 0.46, -0.186), pitch = 86f, neckFlex = -15f).kneelLegs())
    prop(Gear.mat(v(0, 0, 0.05), length = 1.5f))
    hold(base, back, seconds = 3f)
}

/** Pendurado na barra com pegada pronada; sai do caixote e deixa o corpo pender. */
private fun dorsalBarraFixa() = motion(View.DESTAQUE) {
    val bar = 2.22f
    fun hands(p: Pose) = p.handW(L, v(0.25, bar, 0), pole = v(0.6, -0.2, -0.3), end = V3.UP)
        .handW(R, v(-0.25, bar, 0), pole = v(-0.6, -0.2, -0.3), end = V3.UP)
    val stand = hands(Pose(root = v(0, 1.13, 0)).legsK(v(0.12, 0.285, 0.0), v(0.12, 0.7, 0.2)))
    val hang = hands(Pose(root = v(0, 1.06, 0), shrugL = 0.7f, shrugR = 0.7f, neckFlex = 5f).legsK(v(0.1, 0.42, -0.3), v(0.1, 0.62, 0.12)))
    prop(Gear.pullUpBar(y = bar), Gear.step(v(0, 0, 0), half = v(0.3, 0.1, 0.25)))
    hold(stand, hang, seconds = 3f, enter = 1.5f)
}

/** De frente para o espaldar, mãos na barra; leva o quadril para trás e afunda o peito. */
private fun dorsalEspaldar() = motion(View.LADO) {
    fun hands(p: Pose) = p.handW(L, v(0.22, 0.9, 0.52), pole = v(0.6, -0.5, -0.3)).handW(R, v(-0.22, 0.9, 0.52), pole = v(-0.6, -0.5, -0.3))
    fun feet(p: Pose) = p.both(leg = foot(0.12, -0.45, pole = v(0.1, 0, 1)))
    val base = hands(feet(Pose(root = v(0, 0.93, -0.4), pitch = 55f, neckFlex = -10f)))
    val stretch = hands(feet(Pose(root = v(0, 0.9, -0.56), pitch = 88f, flex = -8f)))
    prop(espaldar(0.55f))
    hold(base, stretch, seconds = 3f, enter = 1.6f)
}

/** Ajoelhado de frente para a bola, mãos sobre ela; rola a bola à frente e afunda o peito. */
private fun dorsalBolaSuica() = motion(View.LADO) {
    fun hands(p: Pose, z: Float) = p.handW(L, v(0.15, 0.66, z), pole = v(0.5, -0.3, -1), end = V3.FWD)
        .handW(R, v(-0.15, 0.66, z), pole = v(-0.5, -0.3, -1), end = V3.FWD)
    val base = hands(Pose(root = v(0, 0.5, 0), pitch = 45f, neckFlex = -10f).kneelLegs(), 0.8f)
    val stretch = hands(Pose(root = v(0, 0.5, 0), pitch = 95f, flex = -10f, neckFlex = 5f).kneelLegs(), 1.06f)
    prop(Gear.mat(v(0, 0, 0.2), length = 1.6f))
    prop(Prop { s -> listOf(sphere(v(0, 0.32, mid(s.hand(L), s.hand(R)).z + 0.02f), 0.32f, BALL)) })
    hold(base, stretch, seconds = 3f, enter = 1.6f)
}

// =====================================================================================
// Tronco: lombar, oblíquos, abdômen e posturas no chão
// =====================================================================================

/** Deitado de costas (cabeça para -z). */
private fun supine(y: Float = 0.13f) = Pose(root = v(0, y, 0), pitch = -90f)
/** Deitado de bruços (cabeça para +z), pernas estendidas com o peito do pé no chão. */
private fun prone(z: Float = 0f) = Pose(root = v(0, 0.12, z), pitch = 90f).both(leg = fk(V3.DOWN, 0f, end = V3.DOWN))
/** Sentado no chão. */
private fun floorSit(z: Float = 0f) = Pose(root = v(0, 0.1, z))
private fun Pose.armsT() = armDirsW(L, v(1, 0, -0.05), v(1, 0, 0.05), straightHint = V3.UP).armDirsW(R, v(-1, 0, -0.05), v(-1, 0, 0.05), straightHint = V3.UP)
private fun Pose.armsAlongBody() = armDirsW(L, v(0.25, 0, 1), v(0.12, 0, 1)).armDirsW(R, v(-0.25, 0, 1), v(-0.12, 0, 1))
private fun matZ(z: Float = 0.1f, len: Float = 1.9f) = Gear.mat(v(0, 0, z), length = len, width = 0.7f)

/** Deitado de costas, traz os joelhos ao peito e abraça a parte de trás das coxas. */
private fun lombarJoelhosAoPeito() = motion(View.LADO) {
    val hook = supine().armsAlongBody().legFkW(L, v(0.13, 0.45, 0.3), v(0.13, 0.085, 0.55)).legFkW(R, v(-0.13, 0.45, 0.3), v(-0.13, 0.085, 0.55))
    fun hug(p: Pose): Pose {
        val s = p.sk()
        fun pt(side: Side): V3 {
            val l = s.leg(side)
            val t = (l.mid - l.root).norm()
            val back = (t cross v(1, 0, 0)).let { if (it.z < 0) -it else it }.norm()
            return l.root + (l.mid - l.root) * 0.78f + back * 0.1f
        }
        return p.reach(L, pt(L), v(1, 0, -0.2)).reach(R, pt(R), v(-1, 0, -0.2))
    }
    val legsUp = supine(0.14f).copy(pitch = -100f, flex = 8f, neckFlex = 6f)
        .legFkW(L, v(0.12, 0.49, -0.22), v(0.12, 0.33, 0.18))
        .legFkW(R, v(-0.12, 0.49, -0.22), v(-0.12, 0.33, 0.18))
    prop(matZ(0.0f))
    hold(hook, hug(legsUp), seconds = 3f, enter = 1.6f)
}

/** Sentado na beira do banco com os pés afastados; o tronco cai entre as pernas e os braços pendem. */
private fun lombarSentadoFlexao() = motion(View.LADO) {
    fun base(p: Pose) = p.both(leg = foot(0.36, 0.42, pole = v(0.6, 0.4, 1)))
    val up = base(Pose(root = v(0, 0.52, 0))).handsOnThighs()
    val fold = base(Pose(root = v(0, 0.52, 0), pitch = 38f, flex = 68f, neckFlex = 32f))
        .let { p -> p.reach(L, v(0.16, 0.07, 0.3), v(1, 0, 0)).reach(R, v(-0.16, 0.07, 0.3), v(-1, 0, 0)) }
    prop(seatBench())
    hold(up, fold, seconds = 3f, enter = 1.8f)
}

/** Deitado de costas com os braços em cruz; o joelho direito cruza para a esquerda, olhar para a direita. */
private fun torcaoLombarDeitado() = motion(View.CIMA) {
    val flat = supine().armsT().legReach(L, v(0.12, 0.09, 0.86), V3.UP).legReach(R, v(-0.12, 0.09, 0.86), V3.UP)
    val knee = supine().armsT().legReach(L, v(0.12, 0.09, 0.86), V3.UP).legReach(R, v(-0.13, 0.085, 0.52), v(0, 1, 0.3))
    val twist = Pose(root = v(0, 0.15, 0), pitch = -90f, roll = -40f, twist = -40f, neckTwist = -50f).armsT()
        .legReach(L, v(0.14, 0.09, 0.86), V3.UP)
        .legFkW(R, v(0.2, 0.11, 0.32), v(0.3, 0.09, 0.72))
    prop(Gear.mat(v(0, 0, 0.1), length = 1.9f, width = 1.0f))
    key(flat, hold = 0.4f, move = 1.2f, effort = 0.1f)
    key(knee, hold = 0.2f, move = 1.5f, effort = 0.3f)
    key(twist, hold = 3f, move = 1.5f, effort = 0.9f)
    key(knee, hold = 0.2f, move = 1.2f, effort = 0.3f)
}

/** Sentado, pé direito por fora do joelho esquerdo; abraça o joelho e gira o tronco para a direita. */
private fun obliquosSentadoTorcao() = motion(View.DESTAQUE) {
    fun legs(p: Pose) = p.legReach(L, v(0.1, 0.09, 0.85), V3.UP)
        .withLeg(R, Ik(v(0.2, 0.085, 0.42), Frame.WORLD, v(0, 1, 0.3), V3.FWD))
        .handW(R, v(-0.18, 0.04, -0.28), pole = v(-0.3, 0, -1), end = v(-0.2, -0.3, -1))
    fun hug(p: Pose): Pose {
        val k = p.sk().leg(R).mid
        return p.reach(L, k + v(-0.08, -0.06, -0.02), v(0.2, -0.2, 1))
    }
    val base = hug(legs(floorSit()))
    val twist = hug(legs(floorSit().copy(twist = -48f, neckTwist = -25f)))
    prop(matZ(0.2f, 1.6f))
    hold(base, twist, seconds = 3f, enter = 1.6f)
}

/** Ajoelhado ao lado da bola (à esquerda), deita a lateral do tronco sobre ela, perna direita estendida, braço por cima da cabeça. */
private fun lateralBolaSuica() = motion(View.FRENTE) {
    fun legs(p: Pose) = p.legK(L, v(0.16, 0.1, -0.43), v(0.16, 0.12, 0.0), end = v(0, -0.3, -1))
        .withLeg(R, Ik(v(-0.78, 0.09, 0.05), Frame.WORLD, v(0, 1, 0.5), v(0, 0.2, 1)))
    val upright = legs(Pose(root = v(0, 0.5, 0)))
    val lean = legs(Pose(root = v(0.06, 0.52, 0), roll = -32f, side = -45f, neckSide = -10f))
        .side(R, arm = fk(D.dir(172, 10), 12f))
        .let { it.armDirsW(L, v(0.5, -0.6, 0.5), v(0.3, -0.5, 0.8)) }
    // Bola encostada na lateral esquerda do tórax e apoiada no chão.
    val s = lean.sk()
    val c = s.neck + s.chestRot.apply(v(0, -0.2, 0))
    val dl = s.chestRot.apply(V3.LEFT)
    val r = ((c.y + 0.16f * dl.y) / (1f - dl.y)).coerceIn(0.24f, 0.36f)
    val ball = c + dl * (0.16f + r)
    prop(matZ(0.0f, 1.4f), Gear.swissBall(v(ball.x, r, ball.z), r))
    hold(upright, lean, seconds = 3f, enter = 1.8f)
}

/** De bruços, mãos ao lado do peito; empurra o chão e eleva o peito com o quadril no chão. */
private fun abdomenCobra() = motion(View.LADO) {
    fun hands(p: Pose) = p.handW(L, v(0.27, 0.03, 0.38), pole = v(0.4, 1, -0.4), end = V3.FWD)
        .handW(R, v(-0.27, 0.03, 0.38), pole = v(-0.4, 1, -0.4), end = V3.FWD)
    val down = hands(prone().copy(neckFlex = 10f))
    val up = hands(prone().copy(pitch = 88f, flex = -46f, neckFlex = -12f, shrugL = -0.4f, shrugR = -0.4f))
    prop(matZ(-0.15f))
    hold(down, up, seconds = 3f, enter = 1.8f)
}

/** De bruços apoiado nos antebraços com os cotovelos sob os ombros; eleva o peito. */
private fun esfinge() = motion(View.LADO) {
    val low = prone().copy(flex = -10f, neckFlex = 8f).forearmsOnFloor()
    val up = prone().copy(pitch = 88f, flex = -38f, neckFlex = -8f, shrugL = -0.3f, shrugR = -0.3f).forearmsOnFloor()
    prop(matZ(-0.1f))
    hold(low, up, seconds = 3f, enter = 1.6f)
}

/** Antebraços no chão apontando para a frente, cotovelo o mais perto possível de baixo do ombro. */
private fun Pose.forearmsOnFloor(elbowY: Float = 0.05f, drop: Float = -0.04f): Pose {
    var p = this
    for (side in Side.entries) {
        val sh = p.sk().arm(side).root
        val dy = (sh.y - elbowY).coerceAtMost(0.285f)
        val dz = kotlin.math.sqrt(maxOf(0.0025f, 0.29f * 0.29f - dy * dy))
        val e = v(sh.x + 0.02f * side.sign, elbowY, sh.z + dz)
        p = p.armDirsW(side, e - sh, v(-0.08f * side.sign, drop, 1), end = V3.FWD)
    }
    return p
}

/** Costas sobre a bola com os pés no chão; leva os braços acima da cabeça e deixa o corpo envolver a bola. */
private fun abdomenBolaSuica() = motion(View.LADO) {
    fun legs(p: Pose) = p.legsK(v(0.15, 0.095, 0.62), v(0.15, 0.6, 0.45), end = V3.FWD)
    val semi = legs(Pose(root = v(0, 0.75, 0.12), pitch = -78f)).let { p ->
        val s = p.sk()
        val belly = s.waist + s.lumbarRot.apply(v(0, 0.1, 0.12))
        p.reach(L, belly + v(0.08, 0, 0), v(1, -0.3, 0)).reach(R, belly + v(-0.08, 0, 0), v(-1, -0.3, 0))
    }
    val arch = legs(Pose(root = v(0, 0.75, 0.1), pitch = -100f, flex = -40f, neckFlex = -15f))
        .armDirsW(L, v(0.2, -0.45, -1), v(0.12, -0.5, -1)).armDirsW(R, v(-0.2, -0.45, -1), v(-0.12, -0.5, -1))
    prop(Gear.swissBall(v(0, 0.32, 0), 0.32f))
    hold(semi, arch, seconds = 3f, enter = 1.8f)
}

/** Ajoelhado (joelhos afastados, dedões juntos) sentado nos calcanhares. */
private fun Pose.childLegs() = legsK(v(0.06, 0.075, -0.15), v(0.2, 0.065, 0.25), end = v(0, -0.3, -1))
private fun childFold(side: Float = 0f) = Pose(root = v(0, 0.27, -0.12), pitch = 76f, flex = 24f, side = side, neckFlex = 10f).childLegs()

/** Postura da criança: sentado nos calcanhares, tronco à frente, braços estendidos no chão e testa apoiada. */
private fun posturaCrianca() = motion(View.LADO) {
    val sit = Pose(root = v(0, 0.27, -0.12)).childLegs().handsOnThighs()
    val fold = childFold().let { p -> p.reach(L, v(0.22, 0.04, 0.97), v(1, 0.6, 0), end = V3.FWD).reach(R, v(-0.22, 0.04, 0.97), v(-1, 0.6, 0), end = V3.FWD) }
    prop(matZ(0.2f))
    hold(sit, fold, seconds = 3f, enter = 1.8f)
}

/** Da postura da criança, as mãos caminham para a esquerda e a lateral direita alonga. */
private fun posturaCriancaLateral() = motion(View.CIMA) {
    fun arms(p: Pose, dx: Float) = p.reach(L, v(0.22 + dx, 0.05, 0.97 - dx * 0.4f), v(1, 0.6, 0), end = V3.FWD)
        .reach(R, v(-0.22 + dx, 0.08 + dx * 0.12f, 0.97 - dx * 0.2f), v(-1, 0.8, 0), end = V3.FWD)
    val center = arms(childFold(), 0f)
    val left = arms(childFold(side = -26f).copy(twist = 6f), 0.42f)
    prop(matZ(0.2f))
    hold(center, left, seconds = 3f, enter = 1.6f)
}

/** Dos quatro apoios, eleva o quadril em V invertido, peito para as coxas e calcanhares para o chão. */
private fun cachorroOlhandoBaixo() = motion(View.LADO) {
    fun hands(p: Pose) = p.handW(L, v(0.21, 0.03, 0.6), pole = v(0.4, 0, -1), end = V3.FWD)
        .handW(R, v(-0.21, 0.03, 0.6), pole = v(-0.4, 0, -1), end = V3.FWD)
    val quad = hands(Pose(root = v(0, 0.5, -0.02), pitch = 80f, neckFlex = -20f)
        .legsK(v(0.1, 0.2, -0.44), v(0.1, 0.06, -0.04), end = v(0, -1, 0.3)))
    val dog = hands(Pose(root = v(0, 0.84, -0.14), pitch = 135f, flex = -12f, neckFlex = 5f)
        .legsK(v(0.1, 0.11, -0.53), v(0.1, 0.6, -0.2), end = v(0, -0.45, 1)))
    prop(matZ(0.1f))
    hold(quad, dog, seconds = 3f, enter = 1.8f)
}

/** De bruços, mãos ao lado da cintura; estende os braços e eleva tronco e coxas (só mãos e peito dos pés no chão). */
private fun cachorroOlhandoCima() = motion(View.LADO) {
    fun legs(p: Pose) = p.legsK(v(0.1, 0.07, -0.82), v(0.1, 0.0, -0.4), end = v(0, -0.4, -1))
    val upBody = legs(Pose(root = v(0, 0.25, 0.03), pitch = 77f, flex = -44f, neckFlex = -14f, shrugL = -0.4f, shrugR = -0.4f))
    val sh = upBody.sk().arm(L).root
    fun hands(p: Pose) = p.handW(L, v(sh.x + 0.04f, 0.03, sh.z + 0.02f), pole = v(0.3, 0, -1), end = V3.FWD)
        .handW(R, v(-sh.x - 0.04f, 0.03, sh.z + 0.02f), pole = v(-0.3, 0, -1), end = V3.FWD)
    val down = hands(legs(Pose(root = v(0, 0.12, 0.04), pitch = 90f, neckFlex = 6f)))
    prop(matZ(-0.15f, 2.0f))
    hold(down, hands(upBody), seconds = 3f, enter = 1.6f)
}

// =====================================================================================
// Quadril, coxas e glúteos
// =====================================================================================

/** Mãos na cintura (cotovelos para fora). */
private fun Pose.handsOnHips(): Pose {
    val pr = pelvisRot(this)
    fun pt(sd: Side) = hipW(sd) + pr.apply(v(0.08f * sd.sign, 0.14f, 0.0f))
    return reach(L, pt(L), v(1, -0.2, -0.4)).reach(R, pt(R), v(-1, -0.2, -0.4))
}

/** Ponto no meio do peito do pé (para a mão segurar). */
private fun Skeleton.footMid(sd: Side) = leg(sd).let { (it.end + it.tip) * 0.5f }

/** Ajoelhado com o joelho direito no chão e o pé esquerdo à frente; avança o quadril com o tronco ereto. */
private fun psoasAjoelhado() = motion(View.LADO) {
    val knee = v(-0.1, 0.065, -0.15)
    fun legs(p: Pose) = p.legK(R, v(-0.1, 0.075, -0.58), knee, end = v(0, -0.3, -1))
        .withLeg(L, footB(0.12, 0.42, pole = v(0.1, 0.2, 1)))
    val base = legs(Pose(root = v(0, 0.505, -0.15))).handsOnHips()
    val fwd = legs(Pose(root = v(0, 0.478, 0.0), pitch = -6f, flex = 4f)).handsOnHips()
    prop(matZ(0.0f, 1.4f))
    hold(base, fwd, seconds = 3f, enter = 1.6f)
}

/** Passo longo com o calcanhar de trás elevado; contrai o glúteo de trás e leva o quadril à frente. */
private fun psoasEmPe() = motion(View.LADO) {
    fun legs(p: Pose) = p.withLeg(L, footB(0.12, 0.35, pole = v(0.1, 0, 1)))
        .withLeg(R, Ik(v(-0.12, 0.14, -0.4), Frame.WORLD, v(0, 0, 1), v(0, -0.6, 1)))
    val base = legs(Pose(root = v(0, 0.86, -0.03))).handsOnHips()
    val fwd = legs(Pose(root = v(0, 0.82, 0.06), pitch = -8f, flex = 4f)).handsOnHips()
    hold(base, fwd, seconds = 3f, enter = 1.6f)
    hidden += View.CIMA
}

/** Couch stretch: joelho direito no chão junto à parede e peito do pé apoiado nela; eleva o tronco. */
private fun sofa() = motion(View.LADO) {
    val knee = v(-0.1, 0.065, -0.4)
    fun legs(p: Pose) = p.legK(R, v(-0.1, 0.48, -0.46), knee, end = V3.UP)
        .withLeg(L, footB(0.12, 0.28, pole = v(0.1, 0.2, 1)))
    val low = legs(Pose(root = v(0, 0.446, -0.18), pitch = 40f, neckFlex = -10f)).let { p ->
        p.reach(L, v(0.32, 0.03, 0.3), v(1, 0, -0.3), end = V3.FWD).reach(R, v(-0.08, 0.03, 0.32), v(-1, 0, -0.3), end = V3.FWD)
    }
    val tall = legs(Pose(root = v(0, 0.503, -0.362), pitch = 0f, flex = 5f, neckFlex = 4f)).let { p ->
        val k = p.sk().leg(L).mid + v(0, 0.07, 0)
        p.reach(L, k + v(0.04, 0, 0), v(1, -0.3, -0.3)).reach(R, k + v(-0.05, 0, 0), v(-1, -0.3, -0.3))
    }
    prop(matZ(-0.05f, 1.2f), wallZ(-0.5f, -1f, x0 = -0.6f, x1 = 0.6f))
    hold(low, tall, seconds = 3f, enter = 1.8f)
}

/** Em pé com a mão na parede; dobra o joelho direito e leva o calcanhar ao glúteo, joelhos alinhados. */
private fun quadricepsEmPe() = motion(View.LADO) {
    fun base(p: Pose) = p.withLeg(L, foot(0.1, 0.0, end = V3.FWD)).handW(L, v(0.57, 1.3, 0.05), pole = v(0.5, -1, -0.3), end = v(0.3, 0.6, 0.6))
    val stand = base(Pose(root = v(0.02, Body.HIP_Y - 0.01f, 0))).side(R, leg = fk(V3.DOWN, 3f))
    val pull = base(Pose(root = v(0.02, Body.HIP_Y - 0.01f, 0), pitch = -3f)).side(R, leg = fk(D.dir(6, 180), 152f)).let { p ->
        p.reach(R, p.sk().footMid(R), v(-0.4, -0.2, -1))
    }
    prop(wallX(0.6f, 1f, z0 = -0.5f, z1 = 0.6f))
    hold(stand, pull, seconds = 3f, enter = 1.5f)
    hidden += View.CIMA
}

/** Deitado sobre o lado esquerdo, cabeça no braço de baixo; segura o pé de cima e leva o calcanhar ao glúteo. */
private fun quadricepsDeitadoLado() = motion(View.CIMA) {
    val body = Pose(root = v(0, 0.24, 0), roll = -90f, neckSide = -14f)
        .armDirsW(L, v(1, 0.05, 0.12), v(0.3, 0.05, 1))
        .side(L, leg = fk(D.dir(32, 0), 60f))
    val start = body.side(R, leg = fk(D.dir(10, 0), 15f))
    val stretch = body.side(R, leg = fk(D.dir(14, 180), 148f)).let { p -> p.reach(R, p.sk().footMid(R), v(0, 1, -0.6)) }
    prop(Gear.mat(v(0.1, 0, 0.1), length = 1.9f, width = 0.8f, alongX = true))
    hold(start, stretch, seconds = 3f, enter = 1.6f)
}

/** De bruços com o elástico no tornozelo direito, pontas sobre o ombro; puxa o calcanhar ao glúteo. */
private fun quadricepsElastico() = motion(View.LADO) {
    fun upper(p: Pose, lift: Float): Pose {
        val q = p.forearmsOnFloor()
        val sh = q.sk().arm(R).root
        return q.reach(R, sh + v(-0.03, 0.24 + lift, -0.02 - lift), v(-0.3, 1, -1))
    }
    val bent = upper(prone().copy(flex = -12f, neckFlex = 10f).side(R, leg = fk(V3.DOWN, 70f, end = V3.DOWN)), 0f)
    val pulled = upper(prone().copy(flex = -14f, neckFlex = 10f).side(R, leg = fk(V3.DOWN, 138f, end = V3.DOWN)), 0.05f)
    prop(matZ(-0.15f))
    prop(Prop { s -> listOf(Cable(s.hand(R), s.leg(R).end, 3.5f, Palette.BAND)) })
    hold(bent, pulled, seconds = 3f, enter = 1.5f)
}

/** Calcanhar direito à frente com a ponta do pé para cima; inclina o tronco pelo quadril com as costas retas. */
private fun posterioresEmPe() = motion(View.LADO) {
    fun legs(p: Pose) = p.withLeg(L, footB(0.12, 0.0, pole = v(0.1, 0, 1)))
        .withLeg(R, Ik(v(-0.12, 0.09, 0.34), Frame.WORLD, v(0, 0.3, 1), v(0, 0.8, 0.6)))
    fun hands(p: Pose): Pose {
        val l = p.sk().leg(R)
        val t = l.root + (l.mid - l.root) * 0.75f + v(0, 0.08, 0)
        return p.reach(L, t + v(0.06, 0, 0), v(1, -0.3, -0.3)).reach(R, t + v(-0.06, 0, 0), v(-1, -0.3, -0.3))
    }
    val up = hands(legs(Pose(root = v(0, 0.87, -0.03))))
    val hinge = hands(legs(Pose(root = v(0, 0.82, -0.1), pitch = 45f, neckFlex = -12f)))
    hold(up, hinge, seconds = 3f, enter = 1.6f)
    hidden += View.CIMA
}

/** Sentado com as pernas estendidas; inclina o tronco pelo quadril e segura as canelas. */
private fun posterioresSentado() = motion(View.LADO) {
    fun legs(p: Pose) = p.legsK(v(0.08, 0.09, 0.86), v(0.08, 0.2, 0.43))
    val up = legs(floorSit()).handsOnThighs()
    val fold = legs(floorSit().copy(pitch = 45f, flex = 24f, neckFlex = 8f)).let { p ->
        p.reach(L, v(0.12, 0.16, 0.66), v(1, -0.2, -0.3)).reach(R, v(-0.12, 0.16, 0.66), v(-1, -0.2, -0.3))
    }
    prop(matZ(0.2f, 1.5f))
    hold(up, fold, seconds = 3f, enter = 1.8f)
}

/** Deitado de costas com o elástico na sola do pé direito; eleva a perna estendida e puxa. */
private fun posterioresDeitadoElastico() = motion(View.LADO) {
    fun hands(p: Pose): Pose {
        val s = p.sk()
        val sole = s.footMid(R)
        fun t(sd: Side) = lerp(s.arm(sd).root, sole, 0.42f)
        return p.reach(L, t(L), v(1, -0.3, 0)).reach(R, t(R), v(-1, -0.3, 0))
    }
    val low = hands(supine().side(R, leg = fk(D.dir(55, 0), 4f)))
    val high = hands(supine().side(R, leg = fk(D.dir(96, 0), 0f)))
    prop(matZ(0.1f))
    prop(Prop { s -> val sole = s.footMid(R); listOf(Cable(s.hand(L), sole, 3.5f, Palette.BAND), Cable(s.hand(R), sole, 3.5f, Palette.BAND)) })
    hold(low, high, seconds = 3f, enter = 1.6f)
}

/** Calcanhar direito sobre um banco baixo com o joelho estendido; inclina o tronco com as costas retas. */
private fun posterioresBanco() = motion(View.LADO) {
    fun legs(p: Pose) = p.withLeg(L, foot(0.12, 0.0, end = V3.FWD))
        .withLeg(R, Ik(v(-0.12, 0.47, 0.72), Frame.WORLD, v(0, 1, 0.2), v(0, 0.9, 0.4)))
    fun hands(p: Pose): Pose {
        val l = p.sk().leg(R)
        val t = l.root + (l.mid - l.root) * 0.9f + v(0, 0.07, 0)
        return p.reach(L, t + v(0.06, 0, 0), v(1, -0.3, -0.3)).reach(R, t + v(-0.06, 0, 0), v(-1, -0.3, -0.3))
    }
    val up = hands(legs(Pose(root = v(0, 0.93, 0))))
    val hinge = hands(legs(Pose(root = v(0, 0.93, 0), pitch = 42f, neckFlex = -12f)))
    prop(Gear.flatBench(v(0, 0, 0.78), length = 0.9f, h = 0.42f, yaw = 90f))
    hold(up, hinge, seconds = 3f, enter = 1.6f)
    hidden += View.CIMA
}

/** Sentado com as pernas bem afastadas; inclina o tronco à frente com as mãos no chão. */
private fun posterioresPernasAfastadas() = motion(View.DESTAQUE) {
    fun legs(p: Pose) = p.legsK(v(0.66, 0.09, 0.64), v(0.38, 0.3, 0.32))
    val up = legs(floorSit()).let { p -> p.reach(L, v(0.2, 0.03, 0.28), v(1, 0, -0.5), end = V3.FWD).reach(R, v(-0.2, 0.03, 0.28), v(-1, 0, -0.5), end = V3.FWD) }
    val fold = legs(floorSit().copy(pitch = 46f, flex = 22f, neckFlex = 6f)).let { p ->
        p.reach(L, v(0.2, 0.04, 0.78), v(1, 0.3, -0.3), end = V3.FWD).reach(R, v(-0.2, 0.04, 0.78), v(-1, 0.3, -0.3), end = V3.FWD)
    }
    prop(Gear.mat(v(0, 0, 0.3), length = 1.3f, width = 1.6f))
    hold(up, fold, seconds = 3f, enter = 1.8f)
}

/** Deitado, tornozelo direito sobre o joelho esquerdo; segura atrás da coxa esquerda e traz as pernas ao peito. */
private fun figura4Deitado() = motion(View.DESTAQUE) {
    fun cross(p: Pose): Pose {
        val k = p.sk().leg(L).mid
        return p.legReach(R, k + v(-0.05, 0.09, 0.0), v(-1, 0.4, 0.2))
    }
    val start = cross(supine().armsAlongBody().legFkW(L, v(0.13, 0.45, 0.3), v(0.13, 0.085, 0.55)))
    val pulled = cross(supine(0.135f).copy(pitch = -96f, neckFlex = 4f).legFkW(L, v(0.13, 0.56, -0.06), v(0.13, 0.55, 0.37))).let { p ->
        val l = p.sk().leg(L)
        val t = l.root + (l.mid - l.root) * 0.8f + v(0, 0, 0.09)
        p.reach(L, t + v(0.06, 0, 0), v(1, 0, -0.2)).reach(R, t + v(-0.06, 0, 0), v(-1, 0, -0.2))
    }
    prop(matZ(0.0f))
    hold(start, pulled, seconds = 3f, enter = 1.6f)
}

/** Sentado no banco, tornozelo direito sobre o joelho esquerdo; inclina o tronco com as costas retas. */
private fun figura4Sentado() = motion(View.DESTAQUE) {
    fun pose(p: Pose): Pose {
        val k = p.sk().leg(L).mid
        val q = p.legReach(R, k + v(-0.03, 0.1, 0.0), v(-1, 0.3, 0.2))
        val s = q.sk()
        return q.reach(R, s.leg(R).mid + v(0, 0.08, 0), v(-1, -0.6, 0.3)).reach(L, s.leg(R).end + v(0.02, 0.07, 0), v(1, -0.6, 0.3))
    }
    val up = pose(sitting())
    val lean = pose(sitting().copy(pitch = 38f, neckFlex = -12f))
    prop(seatBench())
    hold(up, lean, seconds = 3f, enter = 1.6f)
    hidden += View.CIMA
}

/** Deitado de costas; o joelho direito, seguro pelas duas mãos, vai em direção ao ombro esquerdo. */
private fun piriforme() = motion(View.DESTAQUE) {
    fun hold2(p: Pose): Pose {
        val k = p.sk().leg(R).mid
        return p.reach(L, k + v(0.05, 0.07, 0.02), v(1, 0, -0.3)).reach(R, k + v(-0.04, 0.05, 0.07), v(-1, 0, -0.3))
    }
    val up = hold2(supine().legFkW(R, v(-0.09, 0.46, -0.29), v(-0.09, 0.33, 0.12)))
    val across = hold2(supine().copy(neckFlex = 4f).legFkW(R, v(0.11, 0.45, -0.22), v(0.24, 0.3, 0.16)))
    prop(matZ(0.0f))
    hold(up, across, seconds = 3f, enter = 1.6f)
}

/** Postura do pombo: canela direita à frente, perna esquerda estendida atrás; desce o tronco sobre a perna da frente. */
private fun pombo() = motion(View.DESTAQUE) {
    fun legs(p: Pose) = p.legK(R, v(0.12, 0.075, 0.2), v(-0.25, 0.065, 0.35), end = v(1, -0.2, 0))
        .legK(L, v(0.15, 0.07, -0.85), v(0.13, 0.0, -0.42), end = v(0, -0.3, -1))
    val tall = legs(Pose(root = v(0, 0.19, 0), pitch = 18f)).let { p ->
        p.reach(L, v(0.3, 0.03, 0.3), v(1, 0, -0.3), end = V3.FWD).reach(R, v(-0.34, 0.03, 0.3), v(-1, 0, -0.3), end = V3.FWD)
    }
    val low = legs(Pose(root = v(0, 0.19, 0), pitch = 72f, flex = 16f, neckFlex = 6f)).forearmsOnFloor()
    prop(matZ(0.0f))
    hold(tall, low, seconds = 3f, enter = 1.8f)
}

/** De lado para a parede (à direita), cruza a perna de dentro por trás e empurra o quadril para a parede. */
private fun gluteoMedioCruzado() = motion(View.FRENTE) {
    fun base(p: Pose) = p.withLeg(L, foot(0.0, 0.06, end = V3.FWD)).withLeg(R, foot(0.1, -0.15, end = v(0.2, 0, 1)))
        .handW(R, v(-0.6, 1.25, 0.0), pole = v(-0.5, -1, -0.3))
    val start = base(Pose(root = v(0.04, 0.92, -0.04)))
    val push = base(Pose(root = v(-0.12, 0.88, -0.04), roll = -7f, side = -16f))
    prop(wallX(-0.63f, -1f, z0 = -0.4f, z1 = 0.4f))
    hold(start.handsLeftHip(), push.handsLeftHip(), seconds = 3f, enter = 1.6f)
    hidden += View.CIMA
}

private fun Pose.handsLeftHip(): Pose {
    val t = hipW(L) + pelvisRot(this).apply(v(0.08, 0.14, 0.0))
    return reach(L, t, v(1, -0.2, -0.4))
}

// =====================================================================================
// Adutores, panturrilha, tibial e posturas
// =====================================================================================

/** Sentado com as solas dos pés unidas; segura os pés, cresce a coluna e deixa os joelhos caírem. */
private fun borboleta() = motion(View.FRENTE) {
    fun pose(p: Pose, kneeY: Float) = p.legsK(v(0.06, 0.09, 0.36), v(0.45, kneeY, 0.25), end = v(-0.2, 0, 1)).let { q ->
        q.reach(L, v(0.07, 0.13, 0.42), v(1, -0.5, 0.2)).reach(R, v(-0.07, 0.13, 0.42), v(-1, -0.5, 0.2))
    }
    val up = pose(floorSit(), 0.36f)
    val down = pose(floorSit().copy(pitch = 24f, flex = 12f, neckFlex = 6f), 0.14f)
    prop(matZ(0.15f, 1.2f))
    hold(up, down, seconds = 3f, enter = 1.8f)
}

/** Quatro apoios com os joelhos bem afastados e tornozelos alinhados; desce aos antebraços e leva o quadril para trás. */
private fun sapo() = motion(View.DESTAQUE) {
    fun legs(p: Pose) = p.legsK(v(0.45, 0.075, -0.43), v(0.45, 0.065, 0.0), end = v(1, -0.3, -0.3))
    val hands = legs(Pose(root = v(0, 0.31, 0), pitch = 55f, neckFlex = -15f)).let { p ->
        p.reach(L, v(0.2, 0.03, 0.45), v(1, 0, -0.4), end = V3.FWD).reach(R, v(-0.2, 0.03, 0.45), v(-1, 0, -0.4), end = V3.FWD)
    }
    val low = legs(Pose(root = v(0, 0.26, -0.15), pitch = 88f, neckFlex = -10f)).forearmsOnFloor(0.058f, 0.0f)
    val mid = legs(Pose(root = v(0, 0.29, -0.08), pitch = 72f, neckFlex = -12f)).forearmsOnFloor(0.17f, 0.1f)
    prop(Gear.mat(v(0, 0, 0.0), length = 1.5f, width = 1.3f))
    key(hands, hold = 0.6f, move = 1.0f, effort = 0.3f)
    key(mid, hold = 0.05f, move = 1.0f, effort = 0.6f)
    key(low, hold = 3f, move = 1.6f, effort = 0.9f)
    key(mid, hold = 0.05f, move = 1.2f, effort = 0.6f)
}

/** Pernas bem afastadas; dobra o joelho direito e leva o quadril para a direita com a perna esquerda estendida. */
private fun adutoresLateralEmPe() = motion(View.FRENTE) {
    fun feet(p: Pose) = p.both(leg = foot(0.45, 0.0, pole = v(0.4, 0, 1), end = v(0.15, 0, 1)))
    val wide = feet(Pose(root = v(0, 0.86, 0))).let { p -> p.reach(L, p.sk().leg(L).mid + v(0, 0.12, 0.05), v(1, -0.3, -0.3)).reach(R, p.sk().leg(R).mid + v(0, 0.12, 0.05), v(-1, -0.3, -0.3)) }
    val lunge = feet(Pose(root = v(-0.25, 0.66, -0.03), pitch = 20f, neckFlex = -8f)).let { p ->
        val k = p.sk().leg(R).mid + v(0, 0.08, 0.02)
        p.reach(L, k + v(0.06, 0, 0), v(1, -0.3, -0.3)).reach(R, k + v(-0.05, 0, 0), v(-1, -0.3, -0.3))
    }
    hold(wide, lunge, seconds = 3f, enter = 1.6f)
    hidden += View.CIMA
}

/** Deitado com as pernas estendidas para cima apoiadas na parede; afasta as pernas e deixa a gravidade agir. */
private fun adutoresParede() = motion(View.TRAS) {
    val body = supine().armDirsW(L, v(0.7, 0, 0.7), v(0.7, 0, 0.7), straightHint = V3.UP).armDirsW(R, v(-0.7, 0, 0.7), v(-0.7, 0, 0.7), straightHint = V3.UP)
    val closed = body.both(leg = fk(D.dir(88, 4), 0f))
    val open = body.both(leg = fk(D.dir(88, 40), 0f))
    prop(matZ(-0.45f, 1.1f), wallZ(0.105f, 1f, x0 = -0.9f, x1 = 0.9f, h = 1.3f))
    hold(closed, open, seconds = 3.2f, enter = 2f)
}

/** Deitado com os braços abertos; a perna direita estendida cruza o corpo para a esquerda e a mão esquerda a segura. */
private fun abdutoresTflDeitado() = motion(View.CIMA) {
    val flat = supine().armsT().both(leg = fk(V3.DOWN, 0f))
    fun legR(p: Pose, dir: V3): Pose {
        val h = p.hipW(R)
        val d = dir.norm()
        return p.legFkW(R, h + d * Body.THIGH, h + d * (Body.THIGH + Body.SHIN), straightHint = V3.BACK)
    }
    val up = legR(flat, v(0, 1, 0.25))
    val across = legR(Pose(root = v(0, 0.14, 0), pitch = -90f, roll = -22f, twist = -22f, neckTwist = -20f).armsT().side(L, leg = fk(V3.DOWN, 0f)), v(0.62, 0.28, 0.72))
        .let { p -> val l = p.sk().leg(R); p.reach(L, lerp(l.mid, l.end, 0.45f) + v(0, 0.06, 0), v(1, 0, -0.3)) }
    prop(Gear.mat(v(0, 0, 0.1), length = 1.9f, width = 1.0f))
    key(flat, hold = 0.4f, move = 1.2f, effort = 0.1f)
    key(up, hold = 0.2f, move = 1.3f, effort = 0.4f)
    key(across, hold = 3f, move = 1.3f, effort = 0.9f)
    key(up, hold = 0.2f, move = 1.2f, effort = 0.4f)
}

/** Mãos na parede, perna direita atrás estendida com o calcanhar no chão; dobra o joelho da frente e leva o quadril à parede. */
private fun wallCalf(soleus: Boolean) = motion(View.LADO) {
    fun hands(p: Pose) = p.handW(L, v(0.25, 1.35, 0.62), pole = v(0.4, -1, -0.3), end = V3.UP)
        .handW(R, v(-0.25, 1.35, 0.62), pole = v(-0.4, -1, -0.3), end = V3.UP)
    val backZ = if (soleus) -0.15f else -0.36f
    fun feet(p: Pose) = p.withLeg(L, footB(0.12, 0.2, pole = v(0.1, 0, 1))).withLeg(R, footB(0.12, backZ, pole = v(0.1, 0, 1)).let { it.copy(target = it.target.mirrorX(), pole = it.pole?.mirrorX()) })
    val start = hands(feet(Pose(root = v(0, if (soleus) 0.86f else 0.86f, -0.02), pitch = 8f)))
    val lean = if (soleus) hands(feet(Pose(root = v(0, 0.75, 0.02), pitch = 10f)))
    else hands(feet(Pose(root = v(0, 0.82, 0.06), pitch = 15f)))
    prop(wallZ(0.65f, 1f))
    hold(start, lean, seconds = 3f, enter = 1.6f)
    hidden += View.CIMA
}

private fun panturrilhaParede() = wallCalf(soleus = false)
private fun soleoParede() = wallCalf(soleus = true)

/** Ponta dos pés na borda do step, segurando no corrimão; os calcanhares descem abaixo do degrau. */
private fun panturrilhaDegrau() = motion(View.LADO) {
    fun hands(p: Pose) = p.handW(L, v(0.25, 1.2, 0.36), pole = v(0.5, -1, -0.5)).handW(R, v(-0.25, 1.2, 0.36), pole = v(-0.5, -1, -0.5))
    val up = hands(Pose(root = v(0, 1.15, 0)).both(leg = Ik(v(0.12, 0.285, 0.02), Frame.WORLD, V3.FWD, V3.FWD)))
    val down = hands(Pose(root = v(0, 1.085, -0.01)).both(leg = Ik(v(0.12, 0.22, -0.01), Frame.WORLD, V3.FWD, v(0, 0.45, 1))))
    prop(
        Gear.step(v(0, 0, 0.25), half = v(0.35, 0.1, 0.25)),
        static(
            Rod(v(0.45, 0, 0.36), v(0.45, 1.2, 0.36), 0.022f, Palette.FRAME),
            Rod(v(-0.45, 0, 0.36), v(-0.45, 1.2, 0.36), 0.022f, Palette.FRAME),
            Rod(v(-0.45, 1.2, 0.36), v(0.45, 1.2, 0.36), 0.018f, Palette.METAL),
        ),
    )
    hold(up, down, seconds = 3f, enter = 1.5f)
    hidden += View.CIMA
}

/** Sentado com a perna direita estendida e o elástico na planta do pé; puxa a ponta do pé em sua direção. */
private fun panturrilhaElastico() = motion(View.LADO) {
    fun pose(p: Pose, foot: V3, pull: Float): Pose {
        val q = p.withLeg(R, Ik(v(-0.09, 0.09, 0.86), Frame.WORLD, V3.UP, foot)).legK(L, v(0.16, 0.085, 0.45), v(0.16, 0.45, 0.25))
        return q.reach(L, v(0.06, 0.42 + pull * 0.04f, 0.34 - pull * 0.1f), v(1, -0.5, -0.2)).reach(R, v(-0.08, 0.42 + pull * 0.04f, 0.34 - pull * 0.1f), v(-1, -0.5, -0.2))
    }
    val relaxed = pose(floorSit().copy(pitch = -4f), v(0, 0.55, 1), 0f)
    val pulled = pose(floorSit().copy(pitch = -6f), v(0, 1, 0.2), 1f)
    prop(matZ(0.25f, 1.4f))
    prop(Prop { s -> val f = s.leg(R).tip; listOf(Cable(s.hand(L), f, 3.5f, Palette.BAND), Cable(s.hand(R), f, 3.5f, Palette.BAND)) })
    hold(relaxed, pulled, seconds = 3f, enter = 1.4f)
}

/** Sentado nos calcanhares com o peito dos pés no chão; mãos atrás e eleva os joelhos. */
private fun tibialAjoelhado() = motion(View.LADO) {
    fun pose(p: Pose, kneeY: Float, kneeZ: Float) = p.legsK(v(0.1, 0.075, -0.23), v(0.12, kneeY, kneeZ), end = v(0, -0.2, -1))
        .handW(L, v(0.2, 0.03, -0.5), pole = v(0.3, 0, -1), end = V3.BACK)
        .handW(R, v(-0.2, 0.03, -0.5), pole = v(-0.3, 0, -1), end = V3.BACK)
    val down = pose(Pose(root = v(0, 0.25, -0.2), pitch = -45f, neckFlex = 20f), 0.065f, 0.18f)
    val up = pose(Pose(root = v(0, 0.27, -0.22), pitch = -52f, neckFlex = 20f), 0.2f, 0.176f)
    prop(matZ(-0.1f, 1.3f))
    hold(down, up, seconds = 3f, enter = 1.4f)
}

/** Em pé com a mão na parede; o pé direito vai para trás com o peito do pé no chão e o tornozelo é empurrado para baixo. */
private fun tibialEmPe() = motion(View.LADO) {
    fun base(p: Pose) = p.withLeg(L, foot(0.1, 0.0, end = V3.FWD)).handW(L, v(0.57, 1.3, 0.05), pole = v(0.5, -1, -0.3), end = v(0.3, 0.6, 0.6))
    val touch = base(Pose(root = v(0.02, 0.9, 0))).withLeg(R, Ik(v(-0.1, 0.19, -0.3), Frame.WORLD, v(0, 0, 1), v(0, -0.9, -0.4)))
    val press = base(Pose(root = v(0.02, 0.88, 0.01))).withLeg(R, Ik(v(-0.1, 0.11, -0.28), Frame.WORLD, v(0, 0, 1), v(0, -0.12, -1)))
    prop(wallX(0.6f, 1f, z0 = -0.5f, z1 = 0.6f))
    hold(touch, press, seconds = 3f, enter = 1.4f)
    hidden += View.CIMA
}

/** Em pé, inclina o tronco à frente com os joelhos flexionados, deixa pender segurando os cotovelos e estende os joelhos. */
private fun posturaPinca() = motion(View.LADO) {
    fun feet(p: Pose) = p.both(leg = foot(0.1, 0.0, pole = v(0.1, 0, 1), end = V3.FWD))
    fun arms(p: Pose) = p.armDirsW(L, v(-0.35, -1, 0.05), v(-1, 0.06, 0.12)).armDirsW(R, v(0.35, -1, 0.05), v(1, -0.06, -0.04))
    val stand = feet(Pose())
    val bent = arms(feet(Pose(root = v(0, 0.82, -0.12), pitch = 74f, flex = 44f, neckFlex = 22f)))
    val straight = arms(feet(Pose(root = v(0, 0.9, -0.1), pitch = 80f, flex = 50f, neckFlex = 24f)))
    key(stand, hold = 0.4f, move = 1.6f, effort = 0.1f)
    key(bent, hold = 0.6f, move = 1.4f, effort = 0.5f)
    key(straight, hold = 3f, move = 2f, effort = 0.9f)
    hidden += View.CIMA
}

/** Avanço com o pé direito à frente e joelho esquerdo no chão; mãos por dentro do pé direito e depois antebraços no chão. */
private fun posturaLagarto() = motion(View.DESTAQUE) {
    fun legs(p: Pose) = p.withLeg(R, footB(-0.3, 0.5, pole = v(-0.6, 0.3, 1)))
        .legK(L, v(0.16, 0.075, -0.88), v(0.16, 0.065, -0.45), end = v(0, -0.3, -1))
    val hands = legs(Pose(root = v(0.1, 0.38, -0.15), pitch = 68f, neckFlex = -15f)).let { p ->
        p.reach(L, v(0.24, 0.03, 0.6), v(1, 0, -0.3), end = V3.FWD).reach(R, v(-0.02, 0.03, 0.62), v(-1, 0, -0.3), end = V3.FWD)
    }
    val low = legs(Pose(root = v(0.1, 0.33, -0.1), pitch = 86f, flex = 6f, neckFlex = -10f)).forearmsOnFloor()
    prop(matZ(-0.1f, 1.9f))
    hold(hands, low, seconds = 3f, enter = 1.8f)
}

/** Deitado de costas, solas dos pés unidas e joelhos caindo para os lados; mãos sobre o abdômen. */
private fun borboletaDeitada() = motion(View.FRENTE) {
    fun pose(kneeX: Float, kneeY: Float) = supine().legsK(v(0.06, 0.1, 0.55), v(kneeX, kneeY, 0.33), end = v(-0.25, 0.3, 1)).let { p ->
        val s = p.sk()
        p.reach(L, s.waist + s.lumbarRot.apply(v(0.07, 0.06, 0.15)), v(1, -0.3, -0.3)).reach(R, s.waist + s.lumbarRot.apply(v(-0.07, 0.02, 0.15)), v(-1, -0.3, -0.3))
    }
    prop(matZ(0.0f))
    hold(pose(0.14f, 0.5f), pose(0.46f, 0.15f), seconds = 3.2f, enter = 2f)
}

/** Agachamento profundo com os calcanhares no chão, mãos unidas à frente do peito e cotovelos afastando os joelhos. */
private fun agachamentoProfundo() = motion(View.FRENTE) {
    fun feet(p: Pose) = p.both(leg = foot(0.25, 0.0, pole = v(0.7, 0, 1), end = v(0.45, 0, 1)))
    fun palms(p: Pose): Pose {
        val s = p.sk()
        val c = s.neck + s.chestRot.apply(v(0, -0.2, 0.22))
        return p.reach(L, c + v(0.012, 0, 0), v(1, -0.6, 0.2), end = s.chestRot.apply(v(-0.3, 1, 0.2))).reach(R, c + v(-0.012, 0, 0), v(-1, -0.6, 0.2), end = s.chestRot.apply(v(0.3, 1, 0.2)))
    }
    val stand = feet(Pose(root = v(0, 0.93, 0)))
    val squat = palms(feet(Pose(root = v(0, 0.36, -0.1), pitch = 28f, flex = -6f, neckFlex = -10f)))
    hold(stand, squat, seconds = 3f, enter = 2f)
    hidden += View.CIMA
}
