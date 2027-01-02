package br.com.rumoaos5km.motion

import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/*
 * Matemática do boneco. Kotlin puro (sem Android), para rodar igual no app e na
 * ferramenta de prévia em JVM (android/tools/motion-preview).
 *
 * Eixos do mundo: x = lado ESQUERDO do atleta, y = para cima, z = para a FRENTE do atleta.
 * Unidades em metros e ângulos em graus nas APIs públicas.
 */

data class V3(val x: Float, val y: Float, val z: Float) {
    operator fun plus(o: V3) = V3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: V3) = V3(x - o.x, y - o.y, z - o.z)
    operator fun times(s: Float) = V3(x * s, y * s, z * s)
    operator fun unaryMinus() = V3(-x, -y, -z)
    infix fun dot(o: V3) = x * o.x + y * o.y + z * o.z
    infix fun cross(o: V3) = V3(y * o.z - z * o.y, z * o.x - x * o.z, x * o.y - y * o.x)
    fun len() = sqrt(x * x + y * y + z * z)
    fun norm(): V3 {
        val l = len()
        return if (l < 1e-6f) V3(0f, 1f, 0f) else V3(x / l, y / l, z / l)
    }
    /** Espelha no plano sagital (troca esquerda e direita). */
    fun mirrorX() = V3(-x, y, z)

    companion object {
        val ZERO = V3(0f, 0f, 0f)
        val UP = V3(0f, 1f, 0f)
        val DOWN = V3(0f, -1f, 0f)
        val FWD = V3(0f, 0f, 1f)
        val BACK = V3(0f, 0f, -1f)
        /** Lado esquerdo do atleta. */
        val LEFT = V3(1f, 0f, 0f)
        /** Lado direito do atleta. */
        val RIGHT = V3(-1f, 0f, 0f)
    }
}

fun v(x: Number, y: Number, z: Number) = V3(x.toFloat(), y.toFloat(), z.toFloat())

fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t
fun lerp(a: V3, b: V3, t: Float) = V3(lerp(a.x, b.x, t), lerp(a.y, b.y, t), lerp(a.z, b.z, t))

/** Interpolação esférica entre duas direções (para membros que giram muito). */
fun slerpDir(a: V3, b: V3, t: Float): V3 {
    val an = a.norm()
    val bn = b.norm()
    val d = (an dot bn).coerceIn(-1f, 1f)
    if (d > 0.9995f) return lerp(an, bn, t).norm()
    if (d < -0.9995f) {
        // Opostos: gira por um eixo perpendicular qualquer.
        val axis = (if (kotlin.math.abs(an.x) < 0.9f) V3.LEFT else V3.UP).cross(an).norm()
        return Rot.axisAngle(axis, 180f * t).apply(an)
    }
    val th = acos(d)
    val s = sin(th)
    val wa = sin((1 - t) * th) / s
    val wb = sin(t * th) / s
    return (an * wa + bn * wb).norm()
}

fun rad(deg: Float) = deg * (PI.toFloat() / 180f)
fun deg(rad: Float) = rad * (180f / PI.toFloat())

/** Matriz de rotação 3×3 (colunas = eixos locais x, y, z escritos no mundo). */
data class Rot(val cx: V3, val cy: V3, val cz: V3) {
    fun apply(p: V3) = cx * p.x + cy * p.y + cz * p.z
    operator fun times(o: Rot) = Rot(apply(o.cx), apply(o.cy), apply(o.cz))
    fun transpose() = Rot(V3(cx.x, cy.x, cz.x), V3(cx.y, cy.y, cz.y), V3(cx.z, cy.z, cz.z))
    /** Leva um ponto do mundo para o referencial local. */
    fun inverseApply(p: V3) = V3(cx dot p, cy dot p, cz dot p)

    companion object {
        val I = Rot(V3.LEFT, V3.UP, V3.FWD)

        /** Inclina para a frente: o eixo y vai para +z quando o ângulo é positivo. */
        fun x(deg: Float): Rot {
            val c = cos(rad(deg)); val s = sin(rad(deg))
            return Rot(V3(1f, 0f, 0f), V3(0f, c, s), V3(0f, -s, c))
        }

        /** Gira em torno do eixo vertical: a frente (z) vai para +x (esquerda) quando positivo. */
        fun y(deg: Float): Rot {
            val c = cos(rad(deg)); val s = sin(rad(deg))
            return Rot(V3(c, 0f, -s), V3(0f, 1f, 0f), V3(s, 0f, c))
        }

        /** Inclina de lado: o eixo y vai para -x (direita do atleta) quando positivo. */
        fun z(deg: Float): Rot {
            val c = cos(rad(deg)); val s = sin(rad(deg))
            return Rot(V3(c, s, 0f), V3(-s, c, 0f), V3(0f, 0f, 1f))
        }

        fun axisAngle(axis: V3, deg: Float): Rot {
            val a = axis.norm()
            val c = cos(rad(deg)); val s = sin(rad(deg)); val t = 1 - c
            val (x, y, z) = a
            return Rot(
                V3(t * x * x + c, t * x * y + s * z, t * x * z - s * y),
                V3(t * x * y - s * z, t * y * y + c, t * y * z + s * x),
                V3(t * x * z + s * y, t * y * z - s * x, t * z * z + c),
            )
        }

        /** Base ortonormal com o eixo y na direção [up] e o z o mais perto possível de [fwdHint]. */
        fun fromUpFwd(up: V3, fwdHint: V3): Rot {
            val y = up.norm()
            var f = fwdHint - y * (fwdHint dot y)
            if (f.len() < 1e-4f) {
                val alt = if (kotlin.math.abs(y.z) < 0.9f) V3.FWD else V3.DOWN
                f = alt - y * (alt dot y)
            }
            val z = f.norm()
            val x = y cross z
            return Rot(x, y, z)
        }
    }
}

/** Curvas de aceleração usadas entre as poses-chave. */
enum class Ease {
    LINEAR, IN_OUT, OUT, IN;

    fun apply(t: Float): Float {
        val u = t.coerceIn(0f, 1f)
        return when (this) {
            LINEAR -> u
            IN_OUT -> u * u * (3 - 2 * u)
            OUT -> 1 - (1 - u) * (1 - u)
            IN -> u * u
        }
    }
}

fun smoothstep(e0: Float, e1: Float, x: Float): Float {
    val t = ((x - e0) / (e1 - e0)).coerceIn(0f, 1f)
    return t * t * (3 - 2 * t)
}
