package br.com.rumoaos5km.ui.builder

import br.com.rumoaos5km.kmp.Math
import br.com.rumoaos5km.data.catalog.Exercise
import br.com.rumoaos5km.data.catalog.ExerciseCatalog
import br.com.rumoaos5km.data.catalog.MuscleGroup
import br.com.rumoaos5km.data.catalog.Tracking
import br.com.rumoaos5km.data.model.PlannedSet
import br.com.rumoaos5km.data.model.SetType
import br.com.rumoaos5km.data.model.Workout
import br.com.rumoaos5km.data.model.WorkoutItem
import br.com.rumoaos5km.data.model.newId
import br.com.rumoaos5km.domain.Progression
import kotlin.math.roundToInt

/**
 * Regras do construtor sem Compose (testáveis fora do Android): números digitados, bi-sets,
 * reordenação, troca de exercício e estimativas da lista de treinos.
 */
object BuilderLogic {

    // ------------------------------------------------------------ Números digitados

    /** Aceita "62,5" ou "62.5". Devolve null se vazio, inválido, NaN/infinito ou negativo. */
    fun parseDecimal(text: String): Double? {
        val t = text.trim().replace(',', '.')
        if (t.isEmpty()) return null
        val v = t.toDoubleOrNull() ?: return null
        return v.takeIf { it.isFinite() && it >= 0.0 }
    }

    /** Inteiro não negativo (repetições, segundos, metros). */
    fun parseInt(text: String): Int? {
        val t = text.trim()
        if (t.isEmpty()) return null
        return t.toIntOrNull()?.takeIf { it >= 0 }
    }

    /** Só deixa dígitos e (se `decimal`) uma vírgula; ponto vira vírgula. Limita o tamanho. */
    fun sanitize(text: String, decimal: Boolean, maxLen: Int = 6): String {
        val sb = StringBuilder()
        var sep = false
        for (c in text) {
            when {
                c.isDigit() -> sb.append(c)
                decimal && (c == ',' || c == '.') && !sep -> { sb.append(','); sep = true }
                else -> Unit
            }
        }
        return sb.toString().take(maxLen)
    }

    /** 60.0 → "60"; 62.5 → "62,5"; null → "". */
    fun formatDecimal(v: Double?): String {
        if (v == null || !v.isFinite()) return ""
        if (v == Math.floor(v) && v < 1e9) return v.toLong().toString()
        val r = (v * 100).roundToInt() / 100.0
        return r.toString().trimEnd('0').trimEnd('.').replace('.', ',')
    }

    // ------------------------------------------------------------ Bi-sets

    /**
     * Arruma os grupos de bi-set depois de qualquer mudança: só vizinhos podem dividir um grupo
     * (um grupo partido vira dois) e grupo com um item só deixa de ser grupo.
     */
    fun normalizeSupersets(items: List<WorkoutItem>): List<WorkoutItem> {
        if (items.isEmpty()) return items
        // 1) Cada trecho contíguo com o mesmo número vira um grupo próprio.
        val runId = IntArray(items.size) { -1 }
        var next = 0
        for (i in items.indices) {
            val g = items[i].supersetGroup ?: continue
            runId[i] = if (i > 0 && items[i - 1].supersetGroup == g) runId[i - 1] else next++
        }
        // 2) Trechos de um item só não são bi-set.
        val sizes = HashMap<Int, Int>()
        runId.filter { it >= 0 }.forEach { sizes[it] = (sizes[it] ?: 0) + 1 }
        // 3) Renumera 1, 2, 3… na ordem em que aparecem.
        val renum = HashMap<Int, Int>()
        return items.mapIndexed { i, item ->
            val r = runId[i]
            val group = if (r >= 0 && (sizes[r] ?: 0) >= 2) renum.getOrPut(r) { renum.size + 1 } else null
            if (item.supersetGroup == group) item else item.copy(supersetGroup = group)
        }
    }

    /** Liga o item [index] ao próximo (cria ou estende o bi-set). */
    fun groupWithNext(items: List<WorkoutItem>, index: Int): List<WorkoutItem> {
        if (index !in items.indices || index + 1 > items.lastIndex) return items
        val a = items[index]
        val b = items[index + 1]
        val g = a.supersetGroup ?: b.supersetGroup ?: ((items.mapNotNull { it.supersetGroup }.maxOrNull() ?: 0) + 1)
        val old = b.supersetGroup
        val out = items.mapIndexed { i, it ->
            when {
                i == index || i == index + 1 -> it.copy(supersetGroup = g)
                // Junta o resto do grupo do próximo (vira tri-set).
                old != null && i > index + 1 && it.supersetGroup == old -> it.copy(supersetGroup = g)
                else -> it
            }
        }
        return normalizeSupersets(out)
    }

    /** Tira o item [index] do bi-set (os outros continuam juntos se sobrarem 2+ vizinhos). */
    fun ungroup(items: List<WorkoutItem>, index: Int): List<WorkoutItem> {
        if (index !in items.indices) return items
        val g = items[index].supersetGroup ?: return items
        // Os itens depois do removido ganham um número novo para não "colarem" nos de antes.
        val fresh = (items.mapNotNull { it.supersetGroup }.maxOrNull() ?: 0) + 1
        val out = items.mapIndexed { i, it ->
            when {
                i == index -> it.copy(supersetGroup = null)
                i > index && it.supersetGroup == g -> it.copy(supersetGroup = fresh)
                else -> it
            }
        }
        return normalizeSupersets(out)
    }

    /** true se o item [index] está ligado ao seguinte. */
    fun linkedToNext(items: List<WorkoutItem>, index: Int): Boolean {
        val g = items.getOrNull(index)?.supersetGroup ?: return false
        return items.getOrNull(index + 1)?.supersetGroup == g
    }

    /** Tamanho do grupo do item (1 = sozinho, 2 = bi-set, 3 = tri-set…). */
    fun groupSize(items: List<WorkoutItem>, index: Int): Int {
        val g = items.getOrNull(index)?.supersetGroup ?: return 1
        return items.count { it.supersetGroup == g }
    }

    // ------------------------------------------------------------ Lista

    /** Move um item uma posição (delta = -1 sobe, +1 desce). */
    fun move(items: List<WorkoutItem>, index: Int, delta: Int): List<WorkoutItem> {
        val to = index + delta
        if (index !in items.indices || to !in items.indices) return items
        val m = items.toMutableList()
        val x = m.removeAt(index)
        m.add(to, x)
        return normalizeSupersets(m)
    }

    /** Cópia do item logo abaixo dele (fora de bi-set). */
    fun duplicate(items: List<WorkoutItem>, index: Int): List<WorkoutItem> {
        val it = items.getOrNull(index) ?: return items
        val m = items.toMutableList()
        m.add(index + 1, it.copy(id = newId(), supersetGroup = null))
        return normalizeSupersets(m)
    }

    fun remove(items: List<WorkoutItem>, index: Int): List<WorkoutItem> {
        if (index !in items.indices) return items
        return normalizeSupersets(items.filterIndexed { i, _ -> i != index })
    }

    /** Descanso padrão de fábrica do Perfil. Enquanto o Perfil estiver nele, vale o do catálogo. */
    const val FACTORY_REST_SEC = 90

    /**
     * Descanso inicial de um exercício recém-adicionado. Regra única (é o que o texto de ajuda do
     * Perfil promete): se a pessoa mudou o "Descanso padrão" no Perfil (≠ 90 s), vale o dela em
     * todos os exercícios; senão vale o sugerido pelo catálogo para aquele exercício (90 s se não houver).
     */
    fun initialRestSec(ex: Exercise, profileRestSec: Int): Int = when {
        profileRestSec > 0 && profileRestSec != FACTORY_REST_SEC -> profileRestSec
        ex.defaultRestSec > 0 -> ex.defaultRestSec
        profileRestSec > 0 -> profileRestSec
        else -> FACTORY_REST_SEC
    }

    /** Novo item com as séries padrão do exercício. `profileRestSec` = `UserProfile.defaultRestSec`. */
    fun newItem(ex: Exercise, profileRestSec: Int): WorkoutItem = WorkoutItem(
        exerciseId = ex.id,
        sets = Progression.defaultSets(ex),
        restSec = initialRestSec(ex, profileRestSec),
    )

    /**
     * Troca o exercício mantendo o número de séries (e os tipos). Se a forma de registrar mudar
     * (repetições ↔ tempo), os valores viram os padrões do novo exercício.
     */
    fun swap(item: WorkoutItem, old: Exercise?, new: Exercise): WorkoutItem {
        val sameKind = old != null && isTimed(old.tracking) == isTimed(new.tracking)
        val base = Progression.defaultSets(new).firstOrNull() ?: PlannedSet(reps = 10)
        val sets = if (sameKind) {
            item.sets.map { if (new.tracking == Tracking.REPS) it.copy(weightKg = null) else it }
        } else {
            item.sets.map { s -> base.copy(type = s.type) }
        }
        return item.copy(exerciseId = new.id, sets = sets.ifEmpty { listOf(base) })
    }

    fun isTimed(t: Tracking): Boolean = when (t) {
        Tracking.TEMPO, Tracking.DISTANCIA_TEMPO -> true
        else -> false
    }

    /** Insere as séries de aquecimento sugeridas antes das séries de trabalho (substitui aquecimentos antigos). */
    fun withWarmups(item: WorkoutItem, stepKg: Double): WorkoutItem? {
        val work = item.sets.filter { it.type != SetType.AQUECIMENTO }
        val kg = work.mapNotNull { it.weightKg }.maxOrNull() ?: return null
        val warm = Progression.warmups(kg, if (stepKg > 0) stepKg else 2.5)
        if (warm.isEmpty()) return null
        return item.copy(sets = warm + work)
    }

    /** Resumo do card fechado: "4 × 8–12 · 90 s" / "3 × 30 s · 45 s". */
    fun summary(item: WorkoutItem, tracking: Tracking?): String {
        val n = item.sets.size
        val first = item.sets.firstOrNull { it.type != SetType.AQUECIMENTO } ?: item.sets.firstOrNull()
        val what = when {
            first == null -> ""
            tracking != null && isTimed(tracking) -> first.seconds?.let { formatSeconds(it) } ?: "tempo livre"
            first.reps != null && first.repsMax != null && first.repsMax > first.reps -> "${first.reps}–${first.repsMax}"
            first.reps != null -> "${first.reps}"
            else -> "livre"
        }
        val kg = first?.weightKg?.let { " · ${formatDecimal(it)} kg" }.orEmpty()
        val warm = item.sets.count { it.type == SetType.AQUECIMENTO }
        val warmTxt = if (warm > 0) " (+$warm aquec.)" else ""
        val series = if (n == 1) "1 série" else "$n"
        val main = if (n == 1) "$series de $what" else "$series × $what"
        return "$main$kg$warmTxt · descanso ${formatSeconds(item.restSec)}"
    }

    fun formatSeconds(sec: Int): String = when {
        sec <= 0 -> "0 s"
        sec < 60 -> "$sec s"
        sec % 60 == 0 -> "${sec / 60} min"
        else -> "${sec / 60} min ${sec % 60} s"
    }

    // ------------------------------------------------------------ Estimativas

    fun setCount(w: Workout): Int = w.items.sumOf { it.sets.size }

    /**
     * Duração estimada em minutos: ~3 s por repetição (ou o tempo da série), o descanso depois de
     * cada série (no bi-set, só no fim da rodada) e ~30 s de troca entre exercícios.
     */
    fun estimatedMinutes(w: Workout): Int {
        if (w.items.isEmpty()) return 0
        var sec = 0
        w.items.forEachIndexed { i, item ->
            val restsHere = !linkedToNext(w.items, i)
            item.sets.forEach { s ->
                val work = s.seconds ?: (((s.reps ?: 10) + (s.repsMax ?: s.reps ?: 10)) / 2 * 3)
                sec += work.coerceAtLeast(10)
                if (restsHere) sec += item.restSec.coerceAtLeast(0)
            }
            sec += 30
        }
        return ((sec + 59) / 60).coerceAtLeast(1)
    }

    /** Os [n] grupos musculares mais trabalhados (principal conta 2, secundário 1, por série). */
    fun topGroups(w: Workout, n: Int = 3, lookup: (String) -> Exercise? = { ExerciseCatalog.byId(it) }): List<MuscleGroup> {
        val score = HashMap<MuscleGroup, Int>()
        w.items.forEach { item ->
            val ex = lookup(item.exerciseId) ?: return@forEach
            val sets = item.sets.size.coerceAtLeast(1)
            ex.primary.map { it.group }.distinct().forEach { score[it] = (score[it] ?: 0) + 2 * sets }
            ex.secondary.map { it.group }.distinct().forEach { score[it] = (score[it] ?: 0) + sets }
        }
        return score.entries.sortedByDescending { it.value }.take(n).map { it.key }
    }

    /** "7 exercícios · 22 séries · ~60 min". */
    fun overview(w: Workout): String {
        val ex = w.items.size
        val sets = setCount(w)
        val exTxt = if (ex == 1) "1 exercício" else "$ex exercícios"
        val setTxt = if (sets == 1) "1 série" else "$sets séries"
        return if (ex == 0) "Sem exercícios" else "$exTxt · $setTxt · ~${estimatedMinutes(w)} min"
    }

    /** O motivo de não poder salvar, ou null se está tudo certo. */
    fun validationError(w: Workout): String? = when {
        w.name.isBlank() -> "Dê um nome ao treino para salvar."
        w.items.isEmpty() -> "Adicione pelo menos um exercício para salvar."
        w.items.any { it.sets.isEmpty() } -> "Todo exercício precisa de pelo menos uma série."
        else -> null
    }

    /** Limpa o rascunho antes de gravar: nome sem espaços nas pontas, faixa de reps coerente, bi-sets válidos. */
    fun cleaned(w: Workout): Workout = w.copy(
        name = w.name.trim(),
        notes = w.notes.trim(),
        items = normalizeSupersets(
            w.items.map { item ->
                item.copy(
                    notes = item.notes.trim(),
                    restSec = item.restSec.coerceIn(0, 3600),
                    sets = item.sets.map { s ->
                        val max = s.repsMax?.takeIf { s.reps != null && it > s.reps }
                        s.copy(repsMax = max, weightKg = s.weightKg?.takeIf { it.isFinite() && it >= 0 })
                    },
                )
            },
        ),
    )

    /** Igual ao original ignorando as datas (que mudam ao ir e voltar do JSON). */
    fun sameContent(a: Workout, b: Workout): Boolean =
        a.copy(createdAt = b.createdAt, updatedAt = b.updatedAt) == b
}
