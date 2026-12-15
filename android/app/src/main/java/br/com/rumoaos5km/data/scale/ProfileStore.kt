package br.com.rumoaos5km.data.scale

import android.content.Context
import java.time.Year

/** Altura, ano de nascimento e sexo, guardados só no celular. Usados no cálculo da composição corporal. */
class ProfileStore(context: Context) {
    private val prefs = context.getSharedPreferences("perfil", Context.MODE_PRIVATE)

    var heightCm: Int?
        get() = prefs.getInt("altura_cm", 0).takeIf { it > 0 }
        set(v) = prefs.edit().putInt("altura_cm", v ?: 0).apply()

    var birthYear: Int?
        get() = prefs.getInt("ano_nascimento", 0).takeIf { it > 0 }
        set(v) = prefs.edit().putInt("ano_nascimento", v ?: 0).apply()

    var sex: Sex?
        get() = prefs.getString("sexo", null)?.let { runCatching { Sex.valueOf(it) }.getOrNull() }
        set(v) = prefs.edit().putString("sexo", v?.name).apply()

    /** Meta diária de passos (padrão 8.000). */
    var stepsGoal: Int
        get() = prefs.getInt("meta_passos", 8000)
        set(v) = prefs.edit().putInt("meta_passos", v).apply()

    /** Perfil completo, ou null se faltar algum campo. */
    fun profile(): Profile? {
        val h = heightCm ?: return null
        val y = birthYear ?: return null
        val s = sex ?: return null
        return Profile(h, Year.now().value - y, s)
    }
}

/** Guarda os números da última pesagem que o Health Connect não tem campo para guardar. */
class LastWeighingStore(context: Context) {
    private val prefs = context.getSharedPreferences("ultima_pesagem", Context.MODE_PRIVATE)

    data class Extras(val timeMillis: Long, val muscleKg: Double, val visceralFat: Double)

    fun save(timeMillis: Long, c: Composition) {
        prefs.edit()
            .putLong("tempo", timeMillis)
            .putFloat("musculo", c.muscleKg.toFloat())
            .putFloat("visceral", c.visceralFat.toFloat())
            .apply()
    }

    fun load(): Extras? {
        val t = prefs.getLong("tempo", 0L).takeIf { it > 0 } ?: return null
        return Extras(t, prefs.getFloat("musculo", 0f).toDouble(), prefs.getFloat("visceral", 0f).toDouble())
    }
}
