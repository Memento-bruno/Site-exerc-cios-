package br.com.rumoaos5km.data.scale

import java.time.LocalDateTime
import kotlin.math.max
import kotlin.math.min

/**
 * Leitura do anúncio Bluetooth da Mi Body Composition Scale 2 (XMTZC05HM).
 * A balança não precisa de pareamento: a cada pesagem ela transmite, no serviço 0x181B,
 * 13 bytes com unidade, estado, data, impedância e peso. O Zepp Life continua funcionando junto.
 */
data class ScaleFrame(
    val kg: Double,
    /** Impedância (ohms) medida pelos pés; só vem alguns segundos depois do peso estabilizar. */
    val impedance: Int?,
    val stable: Boolean,
    /** A pessoa já desceu da balança. */
    val removed: Boolean,
    /** Data/hora no relógio da balança; serve para não salvar a mesma pesagem duas vezes. */
    val measuredAt: LocalDateTime?,
)

object MiScaleParser {
    /** UUID do serviço "Body Composition" onde a balança põe os dados. */
    const val SERVICE_UUID = "0000181b-0000-1000-8000-00805f9b34fb"

    fun parse(data: ByteArray): ScaleFrame? {
        if (data.size != 13) return null
        fun u8(i: Int) = data[i].toInt() and 0xFF
        fun u16(i: Int) = u8(i) or (u8(i + 1) shl 8)

        val ctrl0 = u8(0)
        val ctrl1 = u8(1)
        val removed = ctrl1 and (1 shl 7) != 0
        val stable = ctrl1 and (1 shl 5) != 0
        val hasImpedance = ctrl1 and (1 shl 1) != 0

        val raw = u16(11)
        val kg = if (ctrl0 and 0x01 != 0) raw / 100.0 * 0.45359237 else raw / 200.0
        if (kg <= 0.0 || kg > 200.0) return null

        val imp = u16(9).takeIf { hasImpedance && it in 1..2999 }
        val date = runCatching { LocalDateTime.of(u16(2), u8(4), u8(5), u8(6), u8(7), u8(8)) }.getOrNull()
        return ScaleFrame(kg, imp, stable, removed, date)
    }
}

enum class Sex { Masculino, Feminino }

data class Profile(val heightCm: Int, val age: Int, val sex: Sex)

data class Composition(
    val bodyFatPct: Double,
    val muscleKg: Double,
    val waterPct: Double,
    val boneKg: Double,
    val bmrKcal: Double,
    val visceralFat: Double,
    /** Massa magra = peso sem gordura (é o que o Health Connect chama de "lean body mass"). */
    val leanKg: Double,
    val bmi: Double,
)

/**
 * Fórmulas abertas que reproduzem o cálculo da Xiaomi a partir de peso + impedância
 * (as mesmas usadas pelo openScale e pelo projeto xiaomi_mi_scale). Os números podem
 * diferir um pouco do Zepp Life, que usa uma versão mais nova e fechada do algoritmo.
 */
object BodyCompositionCalc {
    private fun clamp(v: Double, lo: Double, hi: Double) = max(lo, min(hi, v))

    private fun lbmCoefficient(kg: Double, imp: Int, p: Profile): Double {
        val h = p.heightCm.toDouble()
        return (h * 9.058 / 100) * (h / 100) + kg * 0.32 + 12.226 - imp * 0.0068 - p.age * 0.0542
    }

    fun fatPct(kg: Double, imp: Int, p: Profile): Double {
        val female = p.sex == Sex.Feminino
        val const = when {
            female && p.age <= 49 -> 9.25
            female -> 7.25
            else -> 0.8
        }
        var coef = 1.0
        if (!female && kg < 61) coef = 0.98
        else if (female && kg > 60) { coef = 0.96; if (p.heightCm > 160) coef *= 1.03 }
        else if (female && kg < 50) { coef = 1.02; if (p.heightCm > 160) coef *= 1.03 }
        var fat = (1.0 - ((lbmCoefficient(kg, imp, p) - const) * coef) / kg) * 100
        if (fat > 63) fat = 75.0
        return clamp(fat, 5.0, 75.0)
    }

    fun boneKg(kg: Double, imp: Int, p: Profile): Double {
        val base = if (p.sex == Sex.Feminino) 0.245691014 else 0.18016894
        var bone = (base - lbmCoefficient(kg, imp, p) * 0.05158) * -1
        bone = if (bone > 2.2) bone + 0.1 else bone - 0.1
        if (p.sex == Sex.Feminino && bone > 5.1) bone = 8.0
        else if (p.sex == Sex.Masculino && bone > 5.2) bone = 8.0
        return clamp(bone, 0.5, 8.0)
    }

    fun bmr(kg: Double, p: Profile): Double {
        var b = if (p.sex == Sex.Feminino) {
            864.6 + kg * 10.2036 - p.heightCm * 0.39336 - p.age * 6.204
        } else {
            877.8 + kg * 14.916 - p.heightCm * 0.726 - p.age * 8.976
        }
        if (p.sex == Sex.Feminino && b > 2996) b = 5000.0
        else if (p.sex == Sex.Masculino && b > 2322) b = 5000.0
        return clamp(b, 500.0, 10000.0)
    }

    fun visceralFat(kg: Double, p: Profile): Double {
        val h = p.heightCm.toDouble()
        val v = if (p.sex == Sex.Feminino) {
            if (kg > (13 - h * 0.5) * -1) {
                val subsub = (h * 1.45 + h * 0.1158 * h) - 120
                (kg * 500 / subsub - 6) + p.age * 0.07
            } else {
                val sub = 0.691 + h * -0.0024 + h * -0.0024
                ((h * 0.027 - sub * kg) * -1) + p.age * 0.07 - p.age
            }
        } else {
            if (h < kg * 1.6) {
                val sub = (h * 0.4 - h * (h * 0.0826)) * -1
                (kg * 305 / (sub + 48)) - 2.9 + p.age * 0.15
            } else {
                val sub = 0.765 + h * -0.0015
                ((h * 0.143 - kg * sub) * -1) + p.age * 0.15 - 5.0
            }
        }
        return clamp(v, 1.0, 50.0)
    }

    fun compute(kg: Double, imp: Int, p: Profile): Composition {
        val fat = fatPct(kg, imp, p)
        val bone = boneKg(kg, imp, p)
        var muscle = kg - fat / 100 * kg - bone
        if (p.sex == Sex.Feminino && muscle >= 84) muscle = 120.0
        else if (p.sex == Sex.Masculino && muscle >= 93.5) muscle = 120.0
        muscle = clamp(muscle, 10.0, 120.0)
        var water = (100 - fat) * 0.7
        water *= if (water <= 50) 1.02 else 0.98
        if (water >= 65) water = 75.0
        water = clamp(water, 35.0, 75.0)
        val m = p.heightCm / 100.0
        return Composition(
            bodyFatPct = fat,
            muscleKg = muscle,
            waterPct = water,
            boneKg = bone,
            bmrKcal = bmr(kg, p),
            visceralFat = visceralFat(kg, p),
            leanKg = kg - fat / 100 * kg,
            bmi = kg / (m * m),
        )
    }
}
