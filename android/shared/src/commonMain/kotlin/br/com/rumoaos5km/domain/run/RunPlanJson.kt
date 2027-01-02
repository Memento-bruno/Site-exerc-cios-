package br.com.rumoaos5km.domain.run

import br.com.rumoaos5km.kmp.JSONArray
import br.com.rumoaos5km.kmp.JSONObject
import br.com.rumoaos5km.kmp.LocalDate

/** O plano salvo guarda só as respostas e o id: as semanas são geradas de novo (o gerador é determinístico). */
object RunPlanJson {
    fun toJson(id: String, r: RunPlanRequest): String = JSONObject().apply {
        put("id", id)
        put("currentKm", r.currentKm)
        r.easyPaceSec?.let { put("easyPaceSec", it) }
        put("targetKm", r.targetKm)
        put("weekdays", JSONArray(r.weekdays.sorted()))
        put("weeks", r.weeks)
        put("startDate", r.startDate.toString())
    }.toString()

    fun fromJson(text: String): Pair<String, RunPlanRequest>? = runCatching {
        val o = JSONObject(text)
        val a = o.getJSONArray("weekdays")
        o.getString("id") to RunPlanRequest(
            currentKm = o.getDouble("currentKm"),
            easyPaceSec = if (o.has("easyPaceSec")) o.getInt("easyPaceSec") else null,
            targetKm = o.getDouble("targetKm"),
            weekdays = (0 until a.length()).map { a.getInt(it) }.toSet(),
            weeks = o.getInt("weeks"),
            startDate = LocalDate.parse(o.getString("startDate")),
        )
    }.getOrNull()
}
