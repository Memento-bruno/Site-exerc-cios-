package br.com.rumoaos5km.motion.library

import br.com.rumoaos5km.platform.Synchronized
import br.com.rumoaos5km.motion.Motion

/** Grupo de animações (um arquivo por equipe). */
interface MotionGroup {
    val name: String
    val motions: Map<String, () -> Motion>
}

/** Todas as animações, por id de exercício. */
object MotionLibrary {
    val groups: List<MotionGroup> = listOf(
        Exemplos,
        Peito,
        Costas,
        Ombros,
        Bracos,
        Quadriceps,
        PosteriorGluteo,
        Core,
        Calistenia,
        CardioFuncional,
        Alongamento,
        Mobilidade,
        // Drills de esportes e lutas
        FutebolAmericano,
        Basquete,
        Futebol,
        Corrida,
        Boxe,
        KravMaga,
        Karate,
        JiuJitsu,
    )

    private val builders: Map<String, () -> Motion> by lazy {
        val m = LinkedHashMap<String, () -> Motion>()
        for (g in groups) for ((id, b) in g.motions) {
            require(id !in m) { "Animação duplicada: $id (${g.name})" }
            m[id] = b
        }
        m
    }
    private val cache = HashMap<String, Motion>()

    val ids: Set<String> get() = builders.keys
    fun has(id: String) = id in builders
    fun idsOfGroup(name: String) = groups.first { it.name.equals(name, ignoreCase = true) }.motions.keys.toList()

    @Synchronized
    fun get(id: String): Motion? = cache[id] ?: builders[id]?.invoke()?.also { cache[id] = it }
}
