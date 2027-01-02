package br.com.rumoaos5km.motion.library

import br.com.rumoaos5km.motion.Body
import br.com.rumoaos5km.motion.Cable
import br.com.rumoaos5km.motion.Fk
import br.com.rumoaos5km.motion.Frame
import br.com.rumoaos5km.motion.Ik
import br.com.rumoaos5km.motion.Limb
import br.com.rumoaos5km.motion.Motion
import br.com.rumoaos5km.motion.Palette
import br.com.rumoaos5km.motion.Pose
import br.com.rumoaos5km.motion.Prop
import br.com.rumoaos5km.motion.Rod
import br.com.rumoaos5km.motion.Rot
import br.com.rumoaos5km.motion.Side
import br.com.rumoaos5km.motion.V3
import br.com.rumoaos5km.motion.View
import br.com.rumoaos5km.motion.capsule
import br.com.rumoaos5km.motion.mirror
import br.com.rumoaos5km.motion.sphere
import br.com.rumoaos5km.motion.static
import br.com.rumoaos5km.motion.v

/** Animações dos drills do grupo Karate (exercícios em composeResources/files/exercicios/drills-karate.json). Lista de ids: android/tools/motion-preview/grupos/Karate.txt */
object Karate : MotionGroup {
    override val name = "Karate"
    override val motions: Map<String, () -> Motion> = mapOf(
        "karate-zenkutsu-dachi-deslocamento" to ::zenkutsuDeslocamento,
        "karate-kokutsu-dachi-deslocamento" to ::kokutsuDeslocamento,
        "karate-kiba-dachi-deslocamento-lateral" to ::kibaLateral,
        "karate-oi-zuki-deslocamento" to ::oiZuki,
        "karate-gyaku-zuki" to ::gyakuZuki,
        "karate-kizami-gyaku-zuki" to ::kizamiGyaku,
        "karate-gedan-barai-e-age-uke" to ::gedanAge,
        "karate-soto-uke-e-uchi-uke" to ::sotoUchi,
        "karate-mae-geri" to { maeGeri(false) },
        "karate-mawashi-geri" to { mawashiGeri(false) },
        "karate-yoko-geri-kekomi" to { yokoGeri(band = false) },
        "karate-ushiro-geri" to ::ushiroGeri,
        "karate-kihon-sequencia-age-uke-gyaku-zuki" to ::kihonSequencia,
        "karate-padrao-kihon-em-h" to ::padraoH,
        "karate-chute-alto-flexibilidade-ativa" to ::chuteAltoFlex,
        "karate-footwork-kumite" to ::footwork,
        "karate-mae-geri-no-saco" to { maeGeri(true) },
        "karate-mawashi-geri-no-saco" to { mawashiGeri(true) },
        "karate-kizami-gyaku-zuki-no-saco" to ::kizamiGyakuSaco,
        "karate-yoko-geri-lento-mini-band" to { yokoGeri(band = true) },
    )

    private const val A = Body.ANKLE_Y
    private val FWD = V3.FWD

    private fun ank(p: V3, pole: V3, end: V3? = null) = Ik(p, Frame.WORLD, pole, end)

    /** Braços: escreva os dois como se fossem o esquerdo. */
    private fun Pose.hands(l: Limb, r: Limb) = copy(armL = l, armR = mirror(r))

    /** Gira a pose inteira em torno do eixo vertical e desloca (para drills que mudam de direção). */
    private fun Limb.placed(r: Rot, off: V3): Limb = when (this) {
        is Ik -> if (frame == Frame.WORLD) copy(target = r.apply(target) + off, pole = pole?.let { r.apply(it) }, end = end?.let { r.apply(it) }, grip = grip?.let { r.apply(it) }) else this
        is Fk -> this
    }

    private fun Pose.placed(yawDeg: Float, off: V3 = V3.ZERO): Pose {
        val r = Rot.y(yawDeg)
        return copy(root = r.apply(root) + off, yaw = yaw + yawDeg, armL = armL.placed(r, off), armR = armR.placed(r, off),
            legL = legL.placed(r, off), legR = legR.placed(r, off))
    }

    // ------------------------------------------------------------ Braços (escritos para o esquerdo)

    private val HIKITE = fk(D.dir(22, 175), 125f)
    private fun punch(elev: Float = 82f) = fk(D.dir(elev, -14), 0f)
    private val GUARD_LEAD = fk(D.dir(62, -8), 78f)
    private val GUARD_REAR = fk(D.dir(28, 10), 130f)
    private val GEDAN_PREP = fk(D.dir(78, -55), 150f, bendTo = V3.UP)
    private val GEDAN_END = fk(D.dir(30, 18), 4f)
    private val AGE_PREP = fk(D.dir(40, -40), 95f)
    private val AGE_END = fk(D.dir(140, 14), 92f, bendTo = v(-1, 0.45, 0.35))
    private val SOTO_PREP = fk(D.dir(100, 115), 95f, bendTo = V3.UP)
    private val SOTO_END = fk(D.dir(62, 20), 95f, bendTo = V3.UP)
    private val UCHI_PREP = fk(D.dir(45, -65), 135f)
    private val UCHI_END = fk(D.dir(62, 40), 95f, bendTo = V3.UP)
    private val REACH_DOWN = fk(D.dir(35, -10), 6f)

    // ------------------------------------------------------------ Bases (pé esquerdo à frente, olhando +z)

    /** Zenkutsu-dachi: base longa, joelho da frente dobrado, perna de trás esticada. [hanmi] gira o quadril. */
    private fun zen(z: Float = 0f, hanmi: Float = 0f, s: Float = 1f) =
        Pose(root = v(0, 0.74f + (1 - s) * 0.22f, z + 0.1f * s), yaw = -hanmi, neckTwist = hanmi * 0.8f)
            .copy(legL = ank(v(0.15, A, z + 0.48f * s), v(0.1, 0, 1), FWD), legR = ank(v(-0.15, A, z - 0.42f * s), v(-0.2, 0, 1), v(-0.45, 0, 1).norm()))

    /** Kokutsu-dachi: peso sobre a perna de trás, quadril de lado. */
    private fun kok(z: Float = 0f) =
        Pose(root = v(-0.03, 0.72, z - 0.14), yaw = -55f, neckTwist = 45f)
            .copy(legL = ank(v(0.06, A, z + 0.38), v(0.1, 0, 1), FWD), legR = ank(v(-0.06, A, z - 0.42), v(-1, 0, 0.35), v(-1, 0, 0.2).norm()))

    /** Kiba-dachi: base larga e paralela, joelhos para fora. [x] = centro. */
    private fun kiba(x: Float = 0f, l: Float = 0.38f, r: Float = 0.38f, y: Float = 0.68f) =
        Pose(root = v(x + (l - r) / 2, y, -0.03))
            .copy(legL = ank(v(x + l, A, 0), v(0.8, 0, 1), v(0.15, 0, 1).norm()), legR = ank(v(x - r, A, 0), v(-0.8, 0, 1), v(-0.15, 0, 1).norm()))

    /** Base de kumite (meia-guarda), mais curta e alta. */
    private fun kumite(z: Float = 0f, lift: Float = 0f) =
        Pose(root = v(0, 0.86 + lift, z), yaw = -40f, neckTwist = 34f)
            .copy(legL = ank(v(0.1, A + lift * 0.8f, z + 0.33), v(0.2, 0, 1), if (lift > 0) v(0, -0.3, 1).norm() else FWD),
                legR = ank(v(-0.12, A + lift * 0.8f, z - 0.33), v(-0.3, 0, 1), if (lift > 0) v(-0.4, -0.3, 0.9).norm() else v(-0.5, 0, 0.9).norm()))
            .hands(GUARD_LEAD, GUARD_REAR)

    // ------------------------------------------------------------ Aparelhos

    private val BAG_RED = 0xFF7A2A26.toInt()
    private fun bag(x: Float, z: Float, r: Float = 0.18f) = static(
        Rod(v(x, 1.56, z), v(x, 2.3, z), 0.008f, Palette.DARK_METAL),
        capsule(v(x, 0.5, z), v(x, 1.55, z), r, BAG_RED, extra = 0f),
    )

    private val gloves = Prop { s -> listOf(sphere(s.hand(Side.L), 0.065f, 0xFFB0282A.toInt()), sphere(s.hand(Side.R), 0.065f, 0xFFB0282A.toInt())) }
    private val ankleBand = Prop { s -> listOf(Cable(s.leg(Side.L).end, s.leg(Side.R).end, 5f, Palette.BAND)) }

    // ================================================================== Bases com deslocamento

    fun zenkutsuDeslocamento() = motion(View.LADO) {
        val a = zen(0f).hands(HIKITE, HIKITE)
        val mid = Pose(root = v(0, 0.78, 0.52)).hands(HIKITE, HIKITE)
            .copy(legL = ank(v(0.15, A, 0.48), v(0.1, 0, 1), FWD), legR = ank(v(-0.04, A + 0.03, 0.5), v(-0.2, 0, 1), FWD))
        val b = zen(0.9f).mirrored().hands(HIKITE, HIKITE)
        key(a, hold = 0.45f, move = 0.5f, effort = 0.5f)
        key(mid, hold = 0f, move = 0.45f, effort = 0.6f)
        key(b, hold = 0.45f, move = 0.5f, effort = 0.5f)
        key(mid, hold = 0f, move = 0.45f, effort = 0.6f)
        hidden += View.CIMA
    }

    fun kokutsuDeslocamento() = motion(View.DESTAQUE) {
        val guardL = fk(D.dir(82, 12), 70f)
        val guardR = fk(D.dir(22, -25), 118f)
        val a = kok(0f).hands(guardL, guardR)
        val mid = Pose(root = v(0, 0.76, 0.32)).hands(fk(D.dir(40, -30), 110f), fk(D.dir(40, -30), 110f))
            .copy(legL = ank(v(0.06, A, 0.38), v(0.2, 0, 1), FWD), legR = ank(v(-0.02, A + 0.03, 0.36), v(-0.3, 0, 1), FWD))
        val b = kok(0.8f).mirrored().hands(guardL, guardR)
        key(a, hold = 0.5f, move = 0.55f, effort = 0.5f)
        key(mid, hold = 0f, move = 0.5f, effort = 0.6f)
        key(b, hold = 0.5f, move = 0.55f, effort = 0.5f)
        key(mid, hold = 0f, move = 0.5f, effort = 0.6f)
        hidden += View.CIMA
    }

    fun kibaLateral() = motion(View.FRENTE) {
        val fists = { p: Pose -> p.hands(HIKITE, HIKITE) }
        val k0 = fists(kiba(0f)).copy(neckTwist = 0f)
        val open = fists(kiba(0.15f, l = 0.53f, r = 0.23f, y = 0.72f)).copy(neckTwist = 50f)
        val k1 = kiba(0.3f).hands(punch(80f), HIKITE)
        val open2 = fists(kiba(0.15f, l = 0.23f, r = 0.53f, y = 0.72f)).copy(neckTwist = -50f)
        val k2 = kiba(0f).hands(HIKITE, punch(80f))
        key(k0, hold = 0.2f, move = 0.45f, effort = 0.5f)
        key(open, hold = 0f, move = 0.4f, effort = 0.6f)
        key(k1, hold = 0.4f, move = 0.45f, effort = 1f)
        key(open2, hold = 0f, move = 0.4f, effort = 0.6f)
        key(k2, hold = 0.4f, move = 0.45f, effort = 1f)
    }

    // ================================================================== Socos

    fun oiZuki() = motion(View.LADO) {
        val a = zen(0f).hands(punch(), HIKITE)
        val mid = Pose(root = v(0, 0.78, 0.52)).hands(fk(D.dir(70, -10), 30f), fk(D.dir(25, 170), 110f))
            .copy(legL = ank(v(0.15, A, 0.48), v(0.1, 0, 1), FWD), legR = ank(v(-0.04, A + 0.03, 0.5), v(-0.2, 0, 1), FWD))
        val b = zen(0.9f).hands(punch(), HIKITE).mirrored()
        key(a, hold = 0.5f, move = 0.4f, effort = 1f)
        key(mid, hold = 0f, move = 0.3f, effort = 0.6f)
        key(b, hold = 0.5f, move = 0.4f, effort = 1f)
        key(mid, hold = 0f, move = 0.3f, effort = 0.6f)
        hidden += View.CIMA
    }

    fun gyakuZuki() = motion(View.DESTAQUE) {
        val a = zen(0f, hanmi = 40f).hands(fk(D.dir(80, -6), 12f), HIKITE)
        val b = zen(0f, hanmi = -6f).hands(HIKITE, punch())
        rep(a, b, toEnd = 0.35f, back = 0.7f, holdStart = 0.5f, holdEnd = 0.35f)
        hidden += View.CIMA
    }

    private fun MotionBuilder.kizamiGyakuKeys(slide: Float) {
        val k0 = kumite(0f)
        val kz = kumite(slide).copy(yaw = -55f, neckTwist = 48f).hands(punch(98f), GUARD_REAR)
        val gy = kumite(slide * 0.7f).copy(root = v(0, 0.82, slide * 0.7f), yaw = 8f, neckTwist = -4f).hands(GUARD_REAR, punch(84f))
        key(k0, hold = 0.5f, move = 0.18f, effort = 0.4f)
        key(kz, hold = 0.25f, move = 0.2f, effort = 1f)
        key(kumite(slide * 0.8f), hold = 0f, move = 0.16f, effort = 0.6f)
        key(gy, hold = 0.35f, move = 0.5f, effort = 1f)
    }

    fun kizamiGyaku() = motion(View.DESTAQUE) {
        kizamiGyakuKeys(0.15f)
        hidden += View.CIMA
    }

    fun kizamiGyakuSaco() = motion(View.DESTAQUE) {
        prop(bag(0.02f, 0.86f), gloves)
        kizamiGyakuKeys(0.15f)
        hidden += View.CIMA
    }

    // ================================================================== Defesas

    fun gedanAge() = motion(View.DESTAQUE) {
        val k0 = zen(0f, hanmi = 10f).hands(GEDAN_PREP, REACH_DOWN)
        val k1 = zen(0f, hanmi = 38f).hands(GEDAN_END, HIKITE)
        val k2 = zen(0f, hanmi = 10f).hands(AGE_PREP, fk(D.dir(120, -20), 40f))
        val k3 = zen(0f, hanmi = 38f).hands(AGE_END, HIKITE)
        key(k0, hold = 0.2f, move = 0.35f, effort = 0.3f)
        key(k1, hold = 0.5f, move = 0.5f, effort = 1f)
        key(k2, hold = 0.15f, move = 0.35f, effort = 0.3f)
        key(k3, hold = 0.5f, move = 0.5f, effort = 1f)
        hidden += View.CIMA
    }

    fun sotoUchi() = motion(View.DESTAQUE) {
        val fwdArm = fk(D.dir(82, -10), 10f)
        val k0 = zen(0f, hanmi = 5f).hands(SOTO_PREP, fwdArm)
        val k1 = zen(0f, hanmi = 38f).hands(SOTO_END, HIKITE)
        val k2 = zen(0f, hanmi = 5f).hands(UCHI_PREP, fwdArm)
        val k3 = zen(0f, hanmi = 38f).hands(UCHI_END, HIKITE)
        key(k0, hold = 0.2f, move = 0.35f, effort = 0.3f)
        key(k1, hold = 0.5f, move = 0.5f, effort = 1f)
        key(k2, hold = 0.15f, move = 0.35f, effort = 0.3f)
        key(k3, hold = 0.5f, move = 0.5f, effort = 1f)
        hidden += View.CIMA
    }

    // ================================================================== Chutes

    fun maeGeri(saco: Boolean) = motion(View.LADO) {
        val base = zen(0f).hands(GUARD_LEAD, GUARD_REAR)
        val sup = ank(v(0.15, A, 0.48), v(0.1, 0, 1), FWD)
        val ch = Pose(root = v(0.04, 0.88, 0.36), pitch = -4f).hands(GUARD_LEAD, GUARD_REAR)
            .copy(legL = sup, legR = ank(v(-0.07, 0.45, 0.7), v(0, 0.3, 1)))
        val reachZ = if (saco) 1.08f else 1.2f
        val ext = ch.copy(root = v(0.04, 0.88, 0.38), pitch = -9f, legR = ank(v(-0.07, 0.93, reachZ), v(0, 0.3, 1), v(0, 0.35, 1).norm()))
        if (saco) prop(bag(-0.06f, 1.48f))
        val lift = ch.copy(root = v(0.03, 0.82, 0.24), legR = ank(v(-0.12, 0.36, 0.05), v(0, 0.2, 1), v(0, -0.5, 1).norm()))
        key(base, hold = 0.45f, move = 0.2f, effort = 0.4f)
        key(lift, hold = 0f, move = 0.14f, effort = 0.6f)
        key(ch, hold = 0.03f, move = 0.18f, effort = 0.8f)
        key(ext, hold = 0.3f, move = 0.2f, effort = 1f)
        key(ch, hold = 0.05f, move = 0.2f, effort = 0.7f)
        key(lift, hold = 0f, move = 0.2f, effort = 0.5f)
        hidden += View.CIMA
    }

    fun mawashiGeri(saco: Boolean) = motion(View.DESTAQUE) {
        val base = zen(0f).hands(GUARD_LEAD, GUARD_REAR)
        val sup = ank(v(0.15, A, 0.48), v(0.8, 0, 0.3), v(0.75, 0, -0.35).norm())
        val ch = Pose(root = v(0.1, 0.87, 0.38), yaw = 70f, roll = -18f, neckTwist = -55f).hands(GUARD_LEAD, GUARD_REAR)
            .copy(legL = sup, legR = ank(v(-0.33, 0.84, 0.74), v(0, 0.15, 1)))
        val ext = ch.copy(roll = -24f, legR = ank(v(-0.02, 0.98, 1.2), v(0, 1, 0.1), v(0.25, 0, 1).norm()))
        if (saco) prop(bag(0.3f, 1.3f))
        val lift = Pose(root = v(0.06, 0.84, 0.3), yaw = 30f, roll = -8f, neckTwist = -24f).hands(GUARD_LEAD, GUARD_REAR)
            .copy(legL = sup, legR = ank(v(-0.26, 0.42, 0.02), v(-0.3, 0.2, 1), v(0, -0.5, 1).norm()))
        key(base, hold = 0.45f, move = 0.2f, effort = 0.4f)
        key(lift, hold = 0f, move = 0.15f, effort = 0.6f)
        key(ch, hold = 0.03f, move = 0.2f, effort = 0.8f)
        key(ext, hold = 0.3f, move = 0.22f, effort = 1f)
        key(ch, hold = 0.05f, move = 0.2f, effort = 0.7f)
        key(lift, hold = 0f, move = 0.2f, effort = 0.5f)
        hidden += View.CIMA
    }

    fun yokoGeri(band: Boolean) = motion(View.FRENTE) {
        val arms = { p: Pose -> p.hands(fk(D.dir(40, 30), 110f), fk(D.dir(50, 20), 95f)) }
        val base = arms(kiba(0f)).copy(neckTwist = -70f)
        val sup = ank(v(0.38, A, 0), v(0.8, 0, 1), v(0.15, 0, 1).norm())
        val ch = arms(Pose(root = v(0.22, 0.86, 0), roll = -14f, neckTwist = -75f))
            .copy(legL = sup, legR = ank(v(0.18, 0.55, 0.16), v(-0.3, 0.5, 1)))
        val ext = ch.copy(roll = -24f, legR = ank(v(-0.66, 0.93, 0.03), v(0, 0.25, 1), v(0, -0.2, 1).norm()))
        if (band) {
            prop(ankleBand)
            key(base, hold = 0.4f, move = 0.6f, effort = 0.4f)
            key(ch, hold = 0.4f, move = 0.9f, effort = 0.8f)
            key(ext, hold = 0.7f, move = 0.9f, effort = 1f)
            key(ch, hold = 0.3f, move = 0.6f, effort = 0.8f)
        } else {
            key(base, hold = 0.45f, move = 0.3f, effort = 0.4f)
            key(ch, hold = 0.05f, move = 0.2f, effort = 0.8f)
            key(ext, hold = 0.3f, move = 0.22f, effort = 1f)
            key(ch, hold = 0.05f, move = 0.35f, effort = 0.7f)
        }
    }

    fun ushiroGeri() = motion(View.LADO) {
        val base = kumite(0f)
        val sup = { end: V3, pole: V3 -> ank(v(0.1, A, 0.33), pole, end) }
        val turn = Pose(root = v(0.06, 0.86, 0.2), yaw = -110f, neckTwist = -60f).hands(GUARD_LEAD, GUARD_REAR)
            .copy(legL = sup(v(-1, 0, 0.2).norm(), v(-1, 0, 0.2)), legR = ank(v(0.0, 0.3, 0.05), v(-0.6, -0.2, -0.6)))
        val ch = Pose(root = v(0.1, 0.86, 0.26), yaw = -180f, pitch = 14f, neckTwist = -70f).hands(GUARD_LEAD, GUARD_REAR)
            .copy(legL = sup(V3.BACK, v(0, 0, -1)), legR = ank(v(0.17, 0.5, 0.2), v(0, -0.2, -1)))
        val ext = ch.copy(pitch = 34f, neckFlex = -25f, legR = ank(v(0.19, 0.95, 1.08), v(0, -1, 0.1), v(0, -1, 0.35).norm()))
        key(base, hold = 0.5f, move = 0.3f, effort = 0.4f)
        key(turn, hold = 0f, move = 0.2f, effort = 0.7f)
        key(ch, hold = 0.03f, move = 0.2f, effort = 0.8f)
        key(ext, hold = 0.35f, move = 0.25f, effort = 1f)
        key(ch, hold = 0.05f, move = 0.25f, effort = 0.7f)
        key(turn, hold = 0f, move = 0.3f, effort = 0.5f)
        hidden += View.CIMA
    }

    // ================================================================== Sequências

    fun kihonSequencia() = motion(View.LADO) {
        val k0 = zen(0f, hanmi = 38f).hands(GEDAN_END, HIKITE)
        val feetMid = { p: Pose -> p.copy(legL = ank(v(0.15, A, 0.48), v(0.1, 0, 1), FWD), legR = ank(v(-0.04, A + 0.03, 0.5), v(-0.2, 0, 1), FWD)) }
        val mid1 = feetMid(Pose(root = v(0, 0.78, 0.52))).hands(fk(D.dir(70, -20), 60f), AGE_PREP)
        val k2 = zen(0.9f, hanmi = 38f).hands(AGE_END, HIKITE).mirrored()
        val k3 = zen(0.9f, hanmi = -6f).hands(HIKITE, punch()).mirrored()
        val mid2 = feetMid(Pose(root = v(0, 0.78, 0.52))).hands(GEDAN_PREP, fk(D.dir(60, -10), 30f))
        key(k0, hold = 0.5f, move = 0.35f, effort = 1f)
        key(mid1, hold = 0f, move = 0.3f, effort = 0.6f)
        key(k2, hold = 0.35f, move = 0.3f, effort = 1f)
        key(k3, hold = 0.45f, move = 0.35f, effort = 1f)
        key(mid2, hold = 0f, move = 0.35f, effort = 0.6f)
        hidden += View.CIMA
    }

    fun padraoH() = motion(View.FRENTE) {
        val sc = 0.75f
        val len = 0.9f * sc; val f = 0.48f * sc; val b = 0.42f * sc
        val x0 = len / 2
        val off = v(0, 0, -0.3)
        val k1 = zen(x0 - f, hanmi = 38f, s = sc).hands(GEDAN_END, HIKITE).placed(90f)
        val k2 = zen(x0 + len - f, s = sc).hands(punch(), HIKITE).mirrored().placed(90f)
        val k3 = zen(b - x0, hanmi = 38f, s = sc).hands(GEDAN_END, HIKITE).mirrored().placed(-90f, off)
        val k4 = zen(b - x0 + len, s = sc).hands(punch(), HIKITE).placed(-90f, off)
        // Giros: o pé que se move passa ao lado do pé parado, um pouco acima do chão.
        val turn1 = Pose(root = v(x0, 0.82, 0.0), yaw = 0f).hands(fk(D.dir(60, -20), 60f), GEDAN_PREP)
            .copy(legL = ank(v(x0, A, -0.15), v(0.3, 0, 1), V3.LEFT), legR = ank(v(x0 + 0.05f, A + 0.08f, 0.18f), v(0, 0, 1), FWD))
        val turn2 = Pose(root = v(x0 - len, 0.82, -0.2), yaw = 0f).hands(GEDAN_PREP, fk(D.dir(60, -20), 60f))
            .copy(legL = ank(v(x0 - len, A + 0.08f, 0.12f), v(0, 0, 1), FWD), legR = ank(v(x0 - len, A, -0.45), v(-0.3, 0, 1), V3.RIGHT))
        key(k1, hold = 0.45f, move = 0.45f, effort = 1f)
        key(k2, hold = 0.45f, move = 0.3f, effort = 1f)
        key(turn1, hold = 0f, move = 0.3f, effort = 0.6f)
        key(k3, hold = 0.45f, move = 0.45f, effort = 1f)
        key(k4, hold = 0.45f, move = 0.3f, effort = 1f)
        key(turn2, hold = 0f, move = 0.3f, effort = 0.6f)
    }

    // ================================================================== Flexibilidade e footwork

    fun chuteAltoFlex() = motion(View.DESTAQUE) {
        val standRoot = v(0.02, Body.HIP_Y - 0.02f, 0)
        val p0 = Pose(root = standRoot).hands(GUARD_LEAD, GUARD_REAR)
            .copy(legL = ank(v(0.12, A, 0.0), v(0.1, 0, 1), FWD), legR = mirror(fk(V3.DOWN, 3f)))
        val front = p0.copy(pitch = -4f, legR = mirror(fk(D.dir(125, -4), 0f)))
        val sideUp = p0.copy(roll = -16f, root = standRoot + v(0.04, 0, 0), legR = mirror(fk(D.dir(118, 88), 0f)))
        key(p0, hold = 0.3f, move = 0.9f, effort = 0.3f)
        key(front, hold = 0.6f, move = 1.0f, effort = 1f)
        key(p0, hold = 0.3f, move = 0.9f, effort = 0.3f)
        key(sideUp, hold = 0.6f, move = 1.0f, effort = 1f)
    }

    fun footwork() = motion(View.LADO) {
        val dn = kumite(0f)
        val up = kumite(0f, lift = 0.04f)
        val upF = kumite(0.35f, lift = 0.04f)
        val inF = kumite(0.35f).hands(punch(96f), GUARD_REAR).copy(yaw = -52f)
        key(dn, hold = 0f, move = 0.18f, effort = 0.5f)
        key(up, hold = 0f, move = 0.18f, effort = 0.5f)
        key(dn, hold = 0f, move = 0.18f, effort = 0.5f)
        key(upF, hold = 0f, move = 0.18f, effort = 0.8f)
        key(inF, hold = 0.12f, move = 0.18f, effort = 1f)
        key(upF, hold = 0f, move = 0.25f, effort = 0.8f)
        key(dn, hold = 0f, move = 0.18f, effort = 0.5f)
        key(up, hold = 0f, move = 0.18f, effort = 0.5f)
        hidden += View.CIMA
    }
}
