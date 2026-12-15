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

    /** Perfil completo, ou null se faltar algum campo. */
    fun profile(): Profile? {
        val h = heightCm ?: return null
        val y = birthYear ?: return null
        val s = sex ?: return null
        return Profile(h, Year.now().value - y, s)
    }
}

