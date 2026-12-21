package br.com.rumoaos5km.data.catalog

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.Normalizer

/** Filtros da biblioteca. Listas vazias não filtram. */
data class ExerciseFilter(
    val query: String = "",
    val categories: Set<Category> = emptySet(),
    val groups: Set<MuscleGroup> = emptySet(),
    val muscles: Set<Muscle> = emptySet(),
    val equipment: Set<Equipment> = emptySet(),
    val levels: Set<Level> = emptySet(),
)

/**
 * Biblioteca de exercícios, lida uma vez dos JSON em `assets/exercicios/`.
 * Chame [init] no início do app (MainActivity) antes de usar [all].
 */
object ExerciseCatalog {
    @Volatile
    private var items: List<Exercise> = emptyList()
    @Volatile
    private var index: Map<String, Exercise> = emptyMap()

    val all: List<Exercise> get() = items

    @Synchronized
    fun init(context: Context) {
        if (items.isNotEmpty()) return
        val am = context.assets
        val files = am.list("exercicios").orEmpty().filter { it.endsWith(".json") }.sorted()
        val list = files.flatMap { name ->
            val text = am.open("exercicios/$name").bufferedReader(Charsets.UTF_8).use { it.readText() }
            parse(text)
        }
        items = list.sortedBy { normalize(it.name) }
        index = list.associateBy { it.id }
    }

    fun byId(id: String): Exercise? = index[id]

    /** Variações do mesmo movimento (filhos de `id` e irmãos com o mesmo exercício base). */
    fun variationsOf(id: String): List<Exercise> {
        val ex = index[id] ?: return emptyList()
        val root = ex.variationOf ?: ex.id
        return items.filter { it.id != id && (it.id == root || it.variationOf == root) }
    }

    /** Exercícios parecidos para substituir: mesmo músculo principal, ordenados por semelhança. */
    fun alternativesFor(id: String, limit: Int = 12): List<Exercise> {
        val ex = index[id] ?: return emptyList()
        val main = ex.primary.toSet()
        return items.asSequence()
            .filter { it.id != id && it.category == ex.category && it.primary.any { m -> m in main } }
            .sortedByDescending { it.primary.count { m -> m in main } * 2 + it.secondary.count { m -> m in ex.secondary } }
            .take(limit)
            .toList()
    }

    fun search(filter: ExerciseFilter): List<Exercise> {
        val terms = normalize(filter.query).split(' ').filter { it.isNotBlank() }
        return items.filter { e ->
            (filter.categories.isEmpty() || e.category in filter.categories) &&
                (filter.levels.isEmpty() || e.level in filter.levels) &&
                (filter.groups.isEmpty() || e.primary.any { it.group in filter.groups }) &&
                (filter.muscles.isEmpty() || (e.primary + e.secondary).any { it in filter.muscles }) &&
                (filter.equipment.isEmpty() || e.equipment.all { it in filter.equipment || it == Equipment.PESO_CORPORAL }) &&
                (terms.isEmpty() || terms.all { t -> searchText(e).contains(t) })
        }
    }

    private val searchCache = HashMap<String, String>()

    private fun searchText(e: Exercise): String = synchronized(searchCache) {
        searchCache.getOrPut(e.id) {
            normalize(
                listOf(e.name, e.aliases.joinToString(" "), e.primary.joinToString(" ") { it.label },
                    e.equipment.joinToString(" ") { it.label }, e.category.label).joinToString(" "),
            )
        }
    }

    /** Minúsculas e sem acentos, para a busca achar "triceps" e "tríceps". */
    fun normalize(s: String): String =
        Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "")

    fun parse(text: String): List<Exercise> {
        val arr = JSONArray(text)
        return (0 until arr.length()).mapNotNull { i -> runCatching { fromJson(arr.getJSONObject(i)) }.getOrNull() }
    }

    private fun fromJson(o: JSONObject): Exercise = Exercise(
        id = o.getString("id"),
        name = o.getString("name"),
        category = Category.valueOf(o.getString("category")),
        primary = enums(o, "primary") { Muscle.valueOf(it) },
        secondary = enums(o, "secondary") { Muscle.valueOf(it) },
        equipment = enums(o, "equipment") { Equipment.valueOf(it) },
        level = Level.valueOf(o.getString("level")),
        mechanic = o.optStringOrNull("mechanic")?.let { Mechanic.valueOf(it) },
        tracking = Tracking.valueOf(o.getString("tracking")),
        met = o.getDouble("met"),
        unilateral = o.optBoolean("unilateral", false),
        steps = strings(o, "steps"),
        tips = strings(o, "tips"),
        mistakes = strings(o, "mistakes"),
        aliases = strings(o, "aliases"),
        variationOf = o.optStringOrNull("variationOf"),
        defaultSets = o.optInt("defaultSets", 3),
        defaultReps = o.optIntOrNull("defaultReps"),
        defaultSeconds = o.optIntOrNull("defaultSeconds"),
        defaultRestSec = o.optInt("defaultRestSec", 90),
    )

    private fun <T> enums(o: JSONObject, key: String, f: (String) -> T): List<T> {
        val a = o.optJSONArray(key) ?: return emptyList()
        return (0 until a.length()).mapNotNull { runCatching { f(a.getString(it)) }.getOrNull() }
    }

    private fun strings(o: JSONObject, key: String): List<String> {
        val a = o.optJSONArray(key) ?: return emptyList()
        return (0 until a.length()).map { a.getString(it) }
    }
}

internal fun JSONObject.optStringOrNull(key: String): String? =
    if (has(key) && !isNull(key)) getString(key) else null

internal fun JSONObject.optIntOrNull(key: String): Int? =
    if (has(key) && !isNull(key)) getInt(key) else null

internal fun JSONObject.optDoubleOrNull(key: String): Double? =
    if (has(key) && !isNull(key)) getDouble(key) else null
