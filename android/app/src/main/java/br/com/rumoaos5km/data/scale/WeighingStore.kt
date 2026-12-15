package br.com.rumoaos5km.data.scale

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.Instant

/** Uma pesagem guardada no app. Os campos de composição só existem quando a balança mediu a impedância. */
data class Weighing(
    val time: Instant,
    val kg: Double,
    /** Data/hora no relógio da balança, para não guardar a mesma pesagem duas vezes. */
    val scaleId: String,
    val impedance: Int? = null,
    val composition: Composition? = null,
)

/**
 * Histórico de pesagens, guardado só no celular (arquivo JSON no armazenamento do app).
 * Não usa Health Connect nem Samsung Health.
 */
class WeighingStore(context: Context) {
    private val file = File(context.filesDir, "pesagens.json")

    @Synchronized
    fun all(): List<Weighing> {
        if (!file.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(file.readText())
            (0 until arr.length()).map { fromJson(arr.getJSONObject(it)) }.sortedBy { it.time }
        }.getOrDefault(emptyList())
    }

    fun latest(): Weighing? = all().lastOrNull()

    /** Guarda a pesagem; se já existe uma com o mesmo `scaleId`, substitui. */
    @Synchronized
    fun save(w: Weighing) {
        val list = all().filterNot { it.scaleId == w.scaleId } + w
        val arr = JSONArray()
        list.sortedBy { it.time }.forEach { arr.put(toJson(it)) }
        val tmp = File(file.parentFile, "pesagens.json.tmp")
        tmp.writeText(arr.toString())
        tmp.renameTo(file)
    }

    @Synchronized
    fun delete(scaleId: String) {
        val list = all().filterNot { it.scaleId == scaleId }
        val arr = JSONArray()
        list.forEach { arr.put(toJson(it)) }
        file.writeText(arr.toString())
    }

    private fun toJson(w: Weighing) = JSONObject().apply {
        put("t", w.time.toEpochMilli())
        put("kg", w.kg)
        put("id", w.scaleId)
        w.impedance?.let { put("imp", it) }
        w.composition?.let { c ->
            put("c", JSONObject().apply {
                put("fat", c.bodyFatPct); put("muscle", c.muscleKg); put("water", c.waterPct)
                put("bone", c.boneKg); put("bmr", c.bmrKcal); put("visceral", c.visceralFat)
                put("lean", c.leanKg); put("bmi", c.bmi)
            })
        }
    }

    private fun fromJson(o: JSONObject) = Weighing(
        time = Instant.ofEpochMilli(o.getLong("t")),
        kg = o.getDouble("kg"),
        scaleId = o.getString("id"),
        impedance = if (o.has("imp")) o.getInt("imp") else null,
        composition = o.optJSONObject("c")?.let { c ->
            Composition(
                bodyFatPct = c.getDouble("fat"), muscleKg = c.getDouble("muscle"), waterPct = c.getDouble("water"),
                boneKg = c.getDouble("bone"), bmrKcal = c.getDouble("bmr"), visceralFat = c.getDouble("visceral"),
                leanKg = c.getDouble("lean"), bmi = c.getDouble("bmi"),
            )
        },
    )
}
