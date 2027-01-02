package br.com.rumoaos5km.data.catalog

import br.com.rumoaos5km.platform.Synchronized
import kotlin.concurrent.Volatile
import br.com.rumoaos5km.kmp.JSONArray
import br.com.rumoaos5km.kmp.JSONObject
import br.com.rumoaos5km.kmp.stripAccents
import br.com.rumoaos5km.platform.locked

/**
 * Filtros da biblioteca. Conjuntos vazios não filtram.
 *
 * - [equipment]: "usa algum destes" (filtro da biblioteca: tocar em "Halteres" mostra exercícios com halter).
 * - [available]: "só o que dá para fazer com isto" (minha academia): todo equipamento do exercício precisa
 *   estar no conjunto; peso corporal sempre conta como disponível.
 */
/** Filtro rápido "com ou sem equipamento". */
enum class EquipmentMode(val label: String) {
    TODOS("Todos"),
    SEM("Sem equipamento"),
    COM("Com equipamento"),
}

data class ExerciseFilter(
    val query: String = "",
    val categories: Set<Category> = emptySet(),
    val groups: Set<MuscleGroup> = emptySet(),
    val muscles: Set<Muscle> = emptySet(),
    val equipment: Set<Equipment> = emptySet(),
    val levels: Set<Level> = emptySet(),
    val available: Set<Equipment> = emptySet(),
    val sports: Set<Sport> = emptySet(),
    /** Posições: o drill serve a alguma delas ou é geral do esporte (sem posição). */
    val positions: Set<Position> = emptySet(),
    val equipmentMode: EquipmentMode = EquipmentMode.TODOS,
)

/**
 * Biblioteca de exercícios, lida uma vez dos JSON em `composeResources/files/exercicios/`, mais os exercícios
 * criados pela pessoa ([setCustom], chamado pelo AppRepository).
 * Chame [init] no início do app (MainActivity) antes de usar [all].
 */
object ExerciseCatalog {
    @Volatile
    private var builtIn: List<Exercise> = emptyList()
    @Volatile
    private var custom: List<Exercise> = emptyList()
    @Volatile
    private var items: List<Exercise> = emptyList()
    @Volatile
    private var index: Map<String, Exercise> = emptyMap()

    /** Todos os exercícios (da biblioteca e próprios), em ordem alfabética. */
    val all: List<Exercise> get() = items

    /** true depois de [init] (a biblioteca já foi lida). */
    val isLoaded: Boolean get() = builtIn.isNotEmpty()

    /** Lê a biblioteca a partir do texto dos JSON (ver [loadBundledExercises]). */
    @Synchronized
    fun init(jsonTexts: List<String>) {
        if (builtIn.isNotEmpty()) return
        builtIn = jsonTexts.flatMap { text -> runCatching { parse(text) }.getOrDefault(emptyList()) }
        rebuild()
    }

    /** Troca a lista de exercícios próprios (ids que colidem com a biblioteca são ignorados). */
    @Synchronized
    fun setCustom(list: List<Exercise>) {
        val builtInIds = builtIn.map { it.id }.toSet()
        custom = list.filter { it.id !in builtInIds }.map { it.copy(custom = true) }
        rebuild()
    }

    private fun rebuild() {
        val list = builtIn + custom
        items = list.sortedBy { normalize(it.name) }
        index = list.associateBy { it.id }
        locked(searchCache) { searchCache.clear() }
    }

    fun byId(id: String): Exercise? = index[id]

    /** Variações do mesmo movimento (filhos de `id` e irmãos com o mesmo exercício base). */
    fun variationsOf(id: String): List<Exercise> {
        val ex = index[id] ?: return emptyList()
        val root = ex.variationOf ?: ex.id
        return items.filter { it.id != id && (it.id == root || it.variationOf == root) }
    }

    /**
     * Exercícios parecidos para substituir ("aparelho ocupado"): mesmo músculo principal, ordenados por
     * semelhança. Musculação, calistenia e funcional se substituem entre si (puxada ↔ barra fixa).
     * Com [available] não vazio, só sugere o que dá para fazer com esse equipamento.
     */
    fun alternativesFor(id: String, limit: Int = 12, available: Set<Equipment> = emptySet()): List<Exercise> {
        val ex = index[id] ?: return emptyList()
        val main = ex.primary.toSet()
        val cats = if (ex.category in STRENGTH) STRENGTH else setOf(ex.category)
        return items.asSequence()
            .filter { it.id != id && it.category in cats && it.primary.any { m -> m in main } }
            .filter { ex.sport == null || it.sport == ex.sport }
            .filter { available.isEmpty() || canDoWith(it, available) }
            .sortedByDescending {
                it.primary.count { m -> m in main } * 4 +
                    it.secondary.count { m -> m in ex.secondary } +
                    (if (it.category == ex.category) 2 else 0) +
                    (if (it.mechanic == ex.mechanic) 1 else 0)
            }
            .take(limit)
            .toList()
    }

    private val STRENGTH = setOf(Category.MUSCULACAO, Category.CALISTENIA, Category.FUNCIONAL)

    /** true se todo equipamento do exercício está em [available] (peso corporal sempre conta). */
    fun canDoWith(e: Exercise, available: Set<Equipment>): Boolean =
        e.equipment.all { it in available || it.isNone }

    /** Drills de um esporte (e posição, se dada), com o filtro de equipamento. */
    fun drills(sport: Sport, position: Position? = null, mode: EquipmentMode = EquipmentMode.TODOS): List<Exercise> =
        search(ExerciseFilter(sports = setOf(sport), positions = setOfNotNull(position), equipmentMode = mode))

    private fun matchesMode(e: Exercise, mode: EquipmentMode) = when (mode) {
        EquipmentMode.TODOS -> true
        EquipmentMode.SEM -> e.noEquipment
        EquipmentMode.COM -> !e.noEquipment
    }

    /** Busca com filtros. Com texto, quem tem o termo no começo do nome vem primeiro. */
    fun search(filter: ExerciseFilter): List<Exercise> {
        val q = normalize(filter.query).trim()
        val terms = q.split(' ').filter { it.isNotBlank() }
        val found = items.filter { e ->
            (filter.categories.isEmpty() || e.category in filter.categories) &&
                (filter.levels.isEmpty() || e.level in filter.levels) &&
                (filter.groups.isEmpty() || e.primary.any { it.group in filter.groups }) &&
                (filter.muscles.isEmpty() || (e.primary + e.secondary).any { it in filter.muscles }) &&
                (filter.equipment.isEmpty() || e.equipment.any { it in filter.equipment }) &&
                (filter.available.isEmpty() || canDoWith(e, filter.available)) &&
                (filter.sports.isEmpty() || e.sport in filter.sports) &&
                (filter.positions.isEmpty() || e.positions.isEmpty() || e.positions.any { it in filter.positions }) &&
                matchesMode(e, filter.equipmentMode) &&
                (terms.isEmpty() || terms.all { t -> searchText(e).contains(t) })
        }
        if (terms.isEmpty()) return found
        return found.sortedBy { e ->
            val n = normalize(e.name)
            when {
                n.startsWith(q) -> 0
                terms.all { n.contains(it) } -> 1
                else -> 2
            }
        }
    }

    private val searchCache = HashMap<String, String>()

    private fun searchText(e: Exercise): String = locked(searchCache) {
        searchCache.getOrPut(e.id) {
            normalize(
                listOf(
                    e.name, e.aliases.joinToString(" "),
                    e.primary.joinToString(" ") { it.label + " " + it.group.label },
                    e.secondary.joinToString(" ") { it.label },
                    e.equipment.joinToString(" ") { it.label }, e.category.label,
                    e.sport?.label.orEmpty(), e.positions.joinToString(" ") { it.label },
                ).joinToString(" "),
            )
        }
    }

    /** Minúsculas e sem acentos, para a busca achar "triceps" e "tríceps". */
    fun normalize(s: String): String =
        stripAccents(s.lowercase())

    /** Lê uma lista JSON de exercícios; itens inválidos são pulados. */
    fun parse(text: String): List<Exercise> {
        val arr = JSONArray(text)
        return (0 until arr.length()).mapNotNull { i ->
            arr.optJSONObject(i)?.let { o -> runCatching { fromJson(o) }.getOrNull() }
        }
    }

    /** Um exercício a partir do JSON (mesmo formato dos assets e dos exercícios próprios). */
    fun fromJson(o: JSONObject): Exercise = Exercise(
        id = o.getString("id"),
        name = o.getString("name"),
        category = Category.valueOf(o.getString("category")),
        primary = enums(o, "primary") { Muscle.valueOf(it) },
        secondary = enums(o, "secondary") { Muscle.valueOf(it) },
        equipment = enums(o, "equipment") { Equipment.valueOf(it) },
        level = runCatching { Level.valueOf(o.getString("level")) }.getOrDefault(Level.INICIANTE),
        mechanic = o.optStringOrNull("mechanic")?.let { runCatching { Mechanic.valueOf(it) }.getOrNull() },
        tracking = Tracking.valueOf(o.getString("tracking")),
        met = o.optDouble("met", 3.5).takeIf { !it.isNaN() && it > 0 } ?: 3.5,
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
        sport = o.optStringOrNull("sport")?.let { runCatching { Sport.valueOf(it) }.getOrNull() },
        positions = enums(o, "positions") { Position.valueOf(it) },
        custom = o.optBoolean("custom", false),
    )

    /** O inverso de [fromJson], usado para salvar exercícios próprios. */
    fun toJson(e: Exercise): JSONObject = JSONObject().apply {
        put("id", e.id); put("name", e.name); put("category", e.category.name)
        put("primary", JSONArray(e.primary.map { it.name }))
        put("secondary", JSONArray(e.secondary.map { it.name }))
        put("equipment", JSONArray(e.equipment.map { it.name }))
        put("level", e.level.name); e.mechanic?.let { put("mechanic", it.name) }
        put("tracking", e.tracking.name); put("met", if (e.met.isFinite() && e.met > 0) e.met else 3.5); put("unilateral", e.unilateral)
        put("steps", JSONArray(e.steps)); put("tips", JSONArray(e.tips)); put("mistakes", JSONArray(e.mistakes))
        put("aliases", JSONArray(e.aliases)); e.variationOf?.let { put("variationOf", it) }
        put("defaultSets", e.defaultSets); e.defaultReps?.let { put("defaultReps", it) }
        e.defaultSeconds?.let { put("defaultSeconds", it) }; put("defaultRestSec", e.defaultRestSec)
        e.sport?.let { put("sport", it.name) }
        if (e.positions.isNotEmpty()) put("positions", JSONArray(e.positions.map { it.name }))
        put("custom", e.custom)
    }

    private fun <T> enums(o: JSONObject, key: String, f: (String) -> T): List<T> {
        val a = o.optJSONArray(key) ?: return emptyList()
        return (0 until a.length()).mapNotNull { runCatching { f(a.getString(it)) }.getOrNull() }
    }

    private fun strings(o: JSONObject, key: String): List<String> {
        val a = o.optJSONArray(key) ?: return emptyList()
        return (0 until a.length()).map { a.optString(it, "") }.filter { it.isNotEmpty() }
    }
}

internal fun JSONObject.optStringOrNull(key: String): String? =
    if (has(key) && !isNull(key)) getString(key) else null

internal fun JSONObject.optIntOrNull(key: String): Int? =
    if (has(key) && !isNull(key)) getInt(key) else null

internal fun JSONObject.optDoubleOrNull(key: String): Double? =
    if (has(key) && !isNull(key)) getDouble(key).takeIf { !it.isNaN() && !it.isInfinite() } else null
