package br.com.rumoaos5km.motion

import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.sqrt

/** Medidas do boneco (≈1,78 m). Use estas constantes ao posicionar alvos e aparelhos. */
object Body {
    const val UPPER_ARM = 0.29f
    const val FOREARM = 0.26f
    /** Do punho ao centro da pegada (onde fica a barra ou o halter). */
    const val GRIP = 0.075f
    const val THIGH = 0.44f
    const val SHIN = 0.43f
    /** Altura do tornozelo com o pé apoiado no chão. */
    const val ANKLE_Y = 0.085f
    /** Altura do quadril (articulação) em pé. */
    const val HIP_Y = ANKLE_Y + SHIN + THIGH
    /** Meia distância entre as articulações do quadril. */
    const val HIP_HALF = 0.09f
    /** Meia distância entre as articulações dos ombros. */
    const val SHOULDER_HALF = 0.185f
    /** Do quadril até a base do pescoço, com a coluna reta. */
    const val TORSO = 0.54f
    /** Altura dos ombros em pé. */
    const val SHOULDER_Y = HIP_Y + TORSO - 0.04f
    /** Comprimento do pé (calcanhar à ponta). */
    const val FOOT = 0.25f
}

/** Referencial em que um alvo ou uma direção é escrito. */
enum class Frame {
    /** Mundo: chão em y = 0. */
    WORLD,
    /** Bacia: acompanha posição e giro do quadril. */
    PELVIS,
    /** Tórax: acompanha a coluna (ex.: barra apoiada nas costas). */
    CHEST,
}

/** Lado do corpo. */
enum class Side(val sign: Float) {
    L(1f), R(-1f);

    val other get() = if (this == L) R else L
}

/**
 * Como um membro (braço ou perna) é posicionado.
 * - [Fk]: pela direção do segmento proximal e pelo ângulo de dobra (cotovelo/joelho).
 * - [Ik]: pelo ponto onde a mão/tornozelo deve estar; o cotovelo/joelho é resolvido sozinho.
 */
sealed interface Limb {
    /** Direção da mão/pé; null = automático. Mesmo referencial da direção/alvo. */
    val end: V3?
    /** Eixo do objeto segurado (halter, pegador). null = lateral (de um lado ao outro do corpo). */
    val grip: V3?
}

/**
 * Cinemática direta.
 * @param dir direção do braço/coxa. Braços: no referencial do TÓRAX. Pernas: no da BACIA.
 * @param bend dobra do cotovelo/joelho em graus (0 = esticado).
 * @param bendTo para onde o antebraço/canela vai ao dobrar (braços: frente; pernas: trás).
 */
data class Fk(
    val dir: V3,
    val bend: Float = 0f,
    val bendTo: V3? = null,
    override val end: V3? = null,
    override val grip: V3? = null,
) : Limb

/**
 * Cinemática inversa.
 * @param target braços: centro da pegada da mão. Pernas: tornozelo (no chão, y = [Body.ANKLE_Y]).
 * @param pole para onde o cotovelo/joelho aponta (braços: em geral trás/fora; pernas: frente).
 */
data class Ik(
    val target: V3,
    val frame: Frame = Frame.WORLD,
    val pole: V3? = null,
    override val end: V3? = null,
    override val grip: V3? = null,
) : Limb

/**
 * Pose completa do boneco. Ângulos em graus.
 * - root: posição do centro do quadril (articulações) no mundo.
 * - yaw: para onde o corpo está virado (positivo = gira para a esquerda do atleta).
 * - pitch: inclinação da bacia para a frente (90 = deitado de bruços com a cabeça para a frente;
 *   -90 = deitado de costas com a cabeça para trás, ou seja, para -z).
 * - roll: inclinação lateral da bacia (positivo = topo vai para a direita do atleta).
 * - flex/side/twist: coluna (flexão para a frente, inclinação para a direita, giro para a esquerda).
 * - shrug/protract: escápulas (-1..1): elevar/deprimir e levar à frente/retrair.
 */
data class Pose(
    val root: V3 = v(0, Body.HIP_Y, 0),
    val yaw: Float = 0f,
    val pitch: Float = 0f,
    val roll: Float = 0f,
    val flex: Float = 0f,
    val side: Float = 0f,
    val twist: Float = 0f,
    val neckFlex: Float = 0f,
    val neckSide: Float = 0f,
    val neckTwist: Float = 0f,
    val shrugL: Float = 0f,
    val shrugR: Float = 0f,
    val protractL: Float = 0f,
    val protractR: Float = 0f,
    val armL: Limb = Fk(V3.DOWN, 8f),
    val armR: Limb = Fk(V3.DOWN, 8f),
    val legL: Limb = Fk(V3.DOWN, 2f),
    val legR: Limb = Fk(V3.DOWN, 2f),
) {
    fun arm(s: Side) = if (s == Side.L) armL else armR
    fun leg(s: Side) = if (s == Side.L) legL else legR
    fun withArm(s: Side, l: Limb) = if (s == Side.L) copy(armL = l) else copy(armR = l)
    fun withLeg(s: Side, l: Limb) = if (s == Side.L) copy(legL = l) else copy(legR = l)
    fun arms(l: Limb) = copy(armL = l, armR = mirror(l))
    fun legs(l: Limb) = copy(legL = l, legR = mirror(l))

    /** Mesma pose com os lados trocados (útil para exercícios alternados). */
    fun mirrored(): Pose = copy(
        root = root.mirrorX(), yaw = -yaw, roll = -roll, side = -side, twist = -twist,
        neckSide = -neckSide, neckTwist = -neckTwist,
        shrugL = shrugR, shrugR = shrugL, protractL = protractR, protractR = protractL,
        armL = mirror(armR), armR = mirror(armL), legL = mirror(legR), legR = mirror(legL),
    )
}

/** Espelha a especificação de um membro (a escrita é do lado esquerdo, vira a do direito e vice-versa). */
fun mirror(l: Limb): Limb = when (l) {
    is Fk -> l.copy(dir = l.dir.mirrorX(), bendTo = l.bendTo?.mirrorX(), end = l.end?.mirrorX(), grip = l.grip?.mirrorX())
    is Ik -> l.copy(target = l.target.mirrorX(), pole = l.pole?.mirrorX(), end = l.end?.mirrorX(), grip = l.grip?.mirrorX())
}

fun lerpLimb(a: Limb, b: Limb, t: Float): Limb = when {
    a is Fk && b is Fk -> Fk(
        dir = slerpDir(a.dir, b.dir, t),
        bend = lerp(a.bend, b.bend, t),
        bendTo = lerpOpt(a.bendTo, b.bendTo, t),
        end = lerpOpt(a.end, b.end, t),
        grip = lerpOpt(a.grip, b.grip, t),
    )
    a is Ik && b is Ik && a.frame == b.frame -> Ik(
        target = lerp(a.target, b.target, t),
        frame = a.frame,
        pole = lerpOpt(a.pole, b.pole, t),
        end = lerpOpt(a.end, b.end, t),
        grip = lerpOpt(a.grip, b.grip, t),
    )
    // Modos diferentes: troca na metade (o validador avisa para evitar).
    else -> if (t < 0.5f) a else b
}

private fun lerpOpt(a: V3?, b: V3?, t: Float): V3? = when {
    a == null && b == null -> null
    a == null -> if (t < 0.5f) null else b
    b == null -> if (t < 0.5f) a else null
    else -> slerpOrLerp(a, b, t)
}

/** Direções (comprimento ~1) giram; vetores quaisquer interpolam reto. */
private fun slerpOrLerp(a: V3, b: V3, t: Float): V3 =
    if (abs(a.len() - 1f) < 0.05f && abs(b.len() - 1f) < 0.05f) slerpDir(a, b, t) else lerp(a, b, t)

fun lerpPose(a: Pose, b: Pose, t: Float) = Pose(
    root = lerp(a.root, b.root, t),
    yaw = lerp(a.yaw, b.yaw, t),
    pitch = lerp(a.pitch, b.pitch, t),
    roll = lerp(a.roll, b.roll, t),
    flex = lerp(a.flex, b.flex, t),
    side = lerp(a.side, b.side, t),
    twist = lerp(a.twist, b.twist, t),
    neckFlex = lerp(a.neckFlex, b.neckFlex, t),
    neckSide = lerp(a.neckSide, b.neckSide, t),
    neckTwist = lerp(a.neckTwist, b.neckTwist, t),
    shrugL = lerp(a.shrugL, b.shrugL, t),
    shrugR = lerp(a.shrugR, b.shrugR, t),
    protractL = lerp(a.protractL, b.protractL, t),
    protractR = lerp(a.protractR, b.protractR, t),
    armL = lerpLimb(a.armL, b.armL, t),
    armR = lerpLimb(a.armR, b.armR, t),
    legL = lerpLimb(a.legL, b.legL, t),
    legR = lerpLimb(a.legR, b.legR, t),
)

/** Um braço ou perna já resolvido no mundo. */
class LimbState(
    val root: V3,
    val mid: V3,
    val end: V3,
    /** Ponta da mão (pegada) ou ponta do pé. */
    val tip: V3,
    val endDir: V3,
    /** Lado "da frente" do segmento (bíceps / quadríceps). */
    val front: V3,
    val grip: V3,
)

/** Esqueleto resolvido para uma pose. */
class Skeleton(
    val pose: Pose,
    val pelvis: V3,
    val pelvisRot: Rot,
    val waist: V3,
    val lumbarRot: Rot,
    val chestBase: V3,
    val chestRot: Rot,
    val neck: V3,
    val neckRot: Rot,
    val head: V3,
    val arms: Map<Side, LimbState>,
    val legs: Map<Side, LimbState>,
) {
    fun arm(s: Side) = arms.getValue(s)
    fun leg(s: Side) = legs.getValue(s)
    /** Centro da pegada da mão. */
    fun hand(s: Side) = arm(s).tip
    fun frameRot(f: Frame) = when (f) {
        Frame.WORLD -> Rot.I
        Frame.PELVIS -> pelvisRot
        Frame.CHEST -> chestRot
    }
    fun frameOrigin(f: Frame) = when (f) {
        Frame.WORLD -> V3.ZERO
        Frame.PELVIS -> pelvis
        Frame.CHEST -> neck
    }
}

object Rig {
    fun solve(p: Pose): Skeleton {
        val pr = Rot.y(p.yaw) * Rot.z(p.roll) * Rot.x(p.pitch)
        val pelvis = p.root
        val waist = pelvis + pr.apply(v(0, 0.10, 0))
        val lr = pr * Rot.x(p.flex * 0.45f) * Rot.z(p.side * 0.45f) * Rot.y(p.twist * 0.4f)
        val chestBase = waist + lr.apply(v(0, 0.17, 0))
        val cr = lr * Rot.x(p.flex * 0.55f) * Rot.z(p.side * 0.55f) * Rot.y(p.twist * 0.6f)
        val neck = chestBase + cr.apply(v(0, Body.TORSO - 0.27f, 0))
        val nr = cr * Rot.x(p.neckFlex) * Rot.z(p.neckSide) * Rot.y(p.neckTwist)
        val head = neck + nr.apply(v(0, 0.165, 0.018))

        fun origin(f: Frame) = when (f) { Frame.WORLD -> V3.ZERO; Frame.PELVIS -> pelvis; Frame.CHEST -> neck }
        fun rot(f: Frame) = when (f) { Frame.WORLD -> Rot.I; Frame.PELVIS -> pr; Frame.CHEST -> cr }

        val arms = Side.entries.associateWith { s ->
            val shrug = if (s == Side.L) p.shrugL else p.shrugR
            val prot = if (s == Side.L) p.protractL else p.protractR
            val shoulder = neck + cr.apply(v(Body.SHOULDER_HALF * s.sign, -0.04f + 0.045f * shrug, -0.012f + 0.045f * prot))
            solveLimb(
                spec = p.arm(s), root = shoulder, upper = Body.UPPER_ARM, lower = Body.FOREARM,
                parentRot = cr, defaultBend = V3.FWD, defaultPole = v(0.35f * s.sign, -0.2f, -1f),
                origin = ::origin, rot = ::rot, isArm = true, side = s, pelvisRot = pr,
            )
        }
        val legs = Side.entries.associateWith { s ->
            val hip = pelvis + pr.apply(v(Body.HIP_HALF * s.sign, 0, 0))
            solveLimb(
                spec = p.leg(s), root = hip, upper = Body.THIGH, lower = Body.SHIN,
                parentRot = pr, defaultBend = V3.BACK, defaultPole = v(0.15f * s.sign, 0, 1f),
                origin = ::origin, rot = ::rot, isArm = false, side = s, pelvisRot = pr,
            )
        }
        return Skeleton(p, pelvis, pr, waist, lr, chestBase, cr, neck, nr, head, arms, legs)
    }

    private fun solveLimb(
        spec: Limb,
        root: V3,
        upper: Float,
        lower: Float,
        parentRot: Rot,
        defaultBend: V3,
        defaultPole: V3,
        origin: (Frame) -> V3,
        rot: (Frame) -> Rot,
        isArm: Boolean,
        side: Side,
        pelvisRot: Rot,
    ): LimbState {
        val mid: V3
        val end: V3
        val hint: V3 // lado "da frente" sugerido quando o membro está esticado
        val specRot: Rot
        when (spec) {
            is Fk -> {
                specRot = parentRot
                val du = parentRot.apply(spec.dir).norm()
                mid = root + du * upper
                val bendTo = parentRot.apply(spec.bendTo ?: defaultBend).norm()
                var axis = du cross bendTo
                if (axis.len() < 1e-3f) axis = du cross parentRot.apply(if (isArm) V3.UP else V3.FWD)
                val df = Rot.axisAngle(axis.norm(), spec.bend).apply(du).norm()
                end = mid + df * lower
                hint = if (isArm) bendTo else -bendTo
            }
            is Ik -> {
                specRot = rot(spec.frame)
                val tipTarget = origin(spec.frame) + specRot.apply(spec.target)
                val pole = specRot.apply(spec.pole ?: defaultPole).norm()
                if (isArm) {
                    // O alvo é a pegada: o punho fica atrás dela na direção da mão (que depende do antebraço).
                    val fixed = spec.end?.let { specRot.apply(it).norm() }
                    var handDir = fixed ?: (tipTarget - root).norm()
                    var sol = twoBone(root, tipTarget - handDir * Body.GRIP, upper, lower, pole)
                    if (fixed == null) repeat(3) {
                        handDir = (sol.second - sol.first).norm()
                        sol = twoBone(root, tipTarget - handDir * Body.GRIP, upper, lower, pole)
                    }
                    mid = sol.first; end = sol.second
                } else {
                    val (m, e) = twoBone(root, tipTarget, upper, lower, pole)
                    mid = m; end = e
                }
                hint = if (isArm) -pole else pole
            }
        }
        val du = (mid - root).norm()
        val df = (end - mid).norm()
        val perpLower = df - du * (df dot du)
        val perpHint = (hint - du * (hint dot du)).norm()
        val front = if (isArm) (perpLower + perpHint * 0.15f).norm() else (-perpLower + perpHint * 0.15f).norm()

        val endDir: V3 = spec.end?.let { specRot.apply(it).norm() } ?: if (isArm) {
            df
        } else {
            // Pé: na horizontal para a frente do corpo quando o alvo está no mundo; senão perpendicular à canela.
            val fwd = if (spec is Ik && spec.frame == Frame.WORLD) {
                val f = pelvisRot.apply(V3.FWD); v(f.x, 0, f.z).let { if (it.len() < 0.2f) pelvisRot.apply(V3.UP) else it }
            } else pelvisRot.apply(V3.FWD)
            (fwd - df * (fwd dot df)).let { if (it.len() < 1e-3f) front else it }.norm()
        }
        val tip = if (isArm) end + endDir * Body.GRIP else end + endDir * (Body.FOOT - 0.06f)
        val grip = spec.grip?.let { specRot.apply(it).norm() } ?: run {
            // Padrão: eixo lateral do tronco, perpendicular à mão.
            val lat = parentRot.apply(V3.LEFT)
            (lat - endDir * (lat dot endDir)).let { if (it.len() < 1e-3f) front cross endDir else it }.norm()
        }
        return LimbState(root, mid, end, tip, endDir, front, grip)
    }

    /** IK analítica de dois ossos. Devolve (cotovelo/joelho, punho/tornozelo). */
    fun twoBone(root: V3, target: V3, a: Float, b: Float, pole: V3): Pair<V3, V3> {
        val toT = target - root
        val dRaw = toT.len()
        val d = dRaw.coerceIn(abs(a - b) + 1e-3f, a + b - 1e-4f)
        val u = if (dRaw < 1e-5f) V3.DOWN else toT * (1f / dRaw)
        val cosA = ((a * a + d * d - b * b) / (2 * a * d)).coerceIn(-1f, 1f)
        val sinA = sqrt(1 - cosA * cosA)
        var w = pole - u * (pole dot u)
        if (w.len() < 1e-4f) w = (if (abs(u.y) < 0.9f) V3.UP else V3.FWD).let { it - u * (it dot u) }
        val vv = w.norm()
        val mid = root + u * (a * cosA) + vv * (a * sinA)
        val end = root + u * d
        return mid to end
    }

    /** Ângulo (graus) entre dois vetores. */
    fun angle(a: V3, b: V3) = deg(acos((a.norm() dot b.norm()).coerceIn(-1f, 1f)))
}
