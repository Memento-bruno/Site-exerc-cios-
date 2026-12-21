package br.com.rumoaos5km.motion.library

import br.com.rumoaos5km.motion.Body
import br.com.rumoaos5km.motion.Ease
import br.com.rumoaos5km.motion.Fk
import br.com.rumoaos5km.motion.Frame
import br.com.rumoaos5km.motion.Ik
import br.com.rumoaos5km.motion.Key
import br.com.rumoaos5km.motion.Limb
import br.com.rumoaos5km.motion.Motion
import br.com.rumoaos5km.motion.Pose
import br.com.rumoaos5km.motion.Prop
import br.com.rumoaos5km.motion.Side
import br.com.rumoaos5km.motion.V3
import br.com.rumoaos5km.motion.View
import br.com.rumoaos5km.motion.v

/*
 * Linguagem curta para escrever as animações. Guia completo: android/tools/motion-preview/README.md
 */

/** Atalhos de direção (referencial do tronco para braços, da bacia para pernas). */
object D {
    val DOWN = V3.DOWN
    val UP = V3.UP
    val FWD = V3.FWD
    val BACK = V3.BACK
    /** Para fora do corpo, escrito para o lado ESQUERDO (o espelho cuida do direito). */
    val OUT = V3.LEFT
    val IN = V3.RIGHT

    /**
     * Direção por ângulos (lado ESQUERDO), no referencial do tronco (braços) ou da bacia (pernas).
     * @param elev graus a partir de "para baixo": 0 = para baixo, 90 = horizontal, 180 = para cima.
     * @param az para onde aponta na horizontal: 0 = frente, 90 = para fora (lado), 180 = para trás, -90 = cruzando à frente do corpo.
     */
    fun dir(elev: Number, az: Number = 0): V3 {
        val e = br.com.rumoaos5km.motion.rad(elev.toFloat())
        val a = br.com.rumoaos5km.motion.rad(az.toFloat())
        return v(kotlin.math.sin(e) * kotlin.math.sin(a), -kotlin.math.cos(e), kotlin.math.sin(e) * kotlin.math.cos(a)).norm()
    }
}

/** Braço/perna por direção (FK). */
fun fk(dir: V3, bend: Float = 0f, bendTo: V3? = null, end: V3? = null, grip: V3? = null) = Fk(dir, bend, bendTo, end, grip)

/** Mão/tornozelo num ponto (IK). */
fun ik(x: Number, y: Number, z: Number, frame: Frame = Frame.WORLD, pole: V3? = null, end: V3? = null, grip: V3? = null) =
    Ik(v(x, y, z), frame, pole, end, grip)

/** Tornozelo apoiado no chão em (x, z). */
fun foot(x: Number, z: Number, pole: V3? = null, end: V3? = null) = Ik(v(x, Body.ANKLE_Y, z), Frame.WORLD, pole, end)

/** Construtor de animação. */
class MotionBuilder {
    val keys = mutableListOf<Key>()
    var props = mutableListOf<Prop>()
    var view: View = View.DESTAQUE
    var yawOffset = 0f
    var hidden = mutableSetOf<View>()

    fun key(pose: Pose, hold: Float = 0.25f, move: Float = 1.2f, effort: Float = 0f, ease: Ease = Ease.IN_OUT) {
        keys += Key(pose, hold, move, ease, effort)
    }

    fun prop(vararg p: Prop) { props.addAll(p) }

    /**
     * Repetição: [start] (posição inicial, músculo alongado) → [end] (contração) → volta.
     * [toEnd] segundos na ida, [back] na volta.
     */
    fun rep(start: Pose, end: Pose, toEnd: Float = 1.0f, back: Float = 1.5f, holdStart: Float = 0.35f, holdEnd: Float = 0.3f, startEffort: Float = 0.15f) {
        key(start, hold = holdStart, move = toEnd, effort = startEffort)
        key(end, hold = holdEnd, move = back, effort = 1f)
    }

    /** Repetição em que a fase de força é a VOLTA (ex.: agachamento: desce [start→bottom] e sobe com força). */
    fun repDown(top: Pose, bottom: Pose, down: Float = 1.5f, up: Float = 1.0f, holdTop: Float = 0.35f, holdBottom: Float = 0.2f) {
        key(top, hold = holdTop, move = down, effort = 0.2f)
        key(bottom, hold = holdBottom, move = up, effort = 1f)
    }

    /** Sustentação (prancha, alongamento): entra em [hold] a partir de [from] e segura. */
    fun hold(from: Pose, hold: Pose, seconds: Float = 2.6f, enter: Float = 1.4f, effort: Float = 0.9f) {
        key(from, hold = 0.5f, move = enter, effort = 0.1f)
        key(hold, hold = seconds, move = enter, effort = effort)
    }

    /** Alternado: faz [a] e depois a versão espelhada (lados trocados). */
    fun alternate(neutral: Pose, a: Pose, toA: Float = 0.9f, back: Float = 0.9f, holdA: Float = 0.25f, holdNeutral: Float = 0.15f) {
        key(neutral, hold = holdNeutral, move = toA, effort = 0.2f)
        key(a, hold = holdA, move = back, effort = 1f)
        key(neutral.mirrored(), hold = holdNeutral, move = toA, effort = 0.2f)
        key(a.mirrored(), hold = holdA, move = back, effort = 1f)
    }

    /** Ciclo contínuo (corrida, bike, polichinelo): poses em sequência, todas com o mesmo tempo. */
    fun cycle(vararg poses: Pose, each: Float = 0.3f, effort: Float = 0.8f, ease: Ease = Ease.LINEAR) {
        poses.forEach { key(it, hold = 0f, move = each, effort = effort, ease = ease) }
    }

    fun build() = Motion(keys.toList(), props.toList(), view, yawOffset, hidden.toSet())
}

fun motion(view: View = View.DESTAQUE, block: MotionBuilder.() -> Unit): Motion =
    MotionBuilder().apply { this.view = view }.apply(block).build()

/** Mesmo membro nos dois lados (escreva o ESQUERDO). */
fun Pose.both(arm: Limb? = null, leg: Limb? = null): Pose {
    var p = this
    if (arm != null) p = p.arms(arm)
    if (leg != null) p = p.legs(leg)
    return p
}

/** Ajuste de um lado só. */
fun Pose.side(s: Side, arm: Limb? = null, leg: Limb? = null): Pose {
    var p = this
    if (arm != null) p = p.withArm(s, if (s == Side.L) arm else br.com.rumoaos5km.motion.mirror(arm))
    if (leg != null) p = p.withLeg(s, if (s == Side.L) leg else br.com.rumoaos5km.motion.mirror(leg))
    return p
}
