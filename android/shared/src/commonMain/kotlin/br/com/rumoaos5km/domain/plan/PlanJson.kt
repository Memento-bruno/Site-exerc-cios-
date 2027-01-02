package br.com.rumoaos5km.domain.plan

import br.com.rumoaos5km.data.catalog.Equipment
import br.com.rumoaos5km.data.model.Sex
import br.com.rumoaos5km.kmp.JSONArray
import br.com.rumoaos5km.kmp.JSONObject

/** Respostas do questionário em JSON: guardam a última vez (para preencher de novo) e o estado da tela. */
object PlanJson {
    fun toJson(r: PlanRequest): String = JSONObject().apply {
        put("goal", r.goal.name)
        put("experience", r.experience.name)
        put("focus", r.focus.name)
        put("weekdays", JSONArray(r.weekdays.sorted()))
        put("minutes", r.minutes)
        put("preset", r.preset.name)
        put("equipment", JSONArray(r.equipment.map { it.name }))
        put("limitations", JSONArray(r.limitations.map { it.name }))
        r.weightKg?.let { put("weightKg", it) }
        r.heightCm?.let { put("heightCm", it) }
        r.sex?.let { put("sex", it.name) }
        r.age?.let { put("age", it) }
        r.targetWeightKg?.let { put("targetWeightKg", it) }
        put("weeks", r.weeks)
        put("variant", r.variant)
    }.toString()

    fun fromJson(text: String): PlanRequest? = runCatching {
        val o = JSONObject(text)
        val d = PlanRequest()
        PlanRequest(
            goal = enumOr(o.optString("goal"), d.goal),
            experience = enumOr(o.optString("experience"), d.experience),
            focus = enumOr(o.optString("focus"), d.focus),
            weekdays = ints(o.optJSONArray("weekdays")).filter { it in 1..7 }.toSet().ifEmpty { d.weekdays },
            minutes = o.optInt("minutes", d.minutes),
            preset = enumOr(o.optString("preset"), d.preset),
            equipment = strings(o.optJSONArray("equipment")).mapNotNull { n -> Equipment.entries.firstOrNull { it.name == n } }.toSet()
                .ifEmpty { d.equipment },
            limitations = strings(o.optJSONArray("limitations")).mapNotNull { n -> Limitation.entries.firstOrNull { it.name == n } }.toSet(),
            weightKg = if (o.has("weightKg")) o.getDouble("weightKg") else null,
            heightCm = if (o.has("heightCm")) o.getInt("heightCm") else null,
            sex = if (o.has("sex")) Sex.entries.firstOrNull { it.name == o.getString("sex") } else null,
            age = if (o.has("age")) o.getInt("age") else null,
            targetWeightKg = if (o.has("targetWeightKg")) o.getDouble("targetWeightKg") else null,
            weeks = o.optInt("weeks", d.weeks),
            variant = o.optInt("variant", 0),
        )
    }.getOrNull()

    private inline fun <reified T : Enum<T>> enumOr(name: String, fallback: T): T =
        enumValues<T>().firstOrNull { it.name == name } ?: fallback

    private fun ints(a: JSONArray?): List<Int> = if (a == null) emptyList() else (0 until a.length()).map { a.getInt(it) }

    private fun strings(a: JSONArray?): List<String> = if (a == null) emptyList() else (0 until a.length()).map { a.getString(it) }
}
