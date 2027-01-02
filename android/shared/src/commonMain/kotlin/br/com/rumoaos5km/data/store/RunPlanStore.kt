package br.com.rumoaos5km.data.store

import br.com.rumoaos5km.platform.Synchronized
import br.com.rumoaos5km.data.model.newId
import br.com.rumoaos5km.domain.run.RunPlan
import br.com.rumoaos5km.domain.run.RunPlanGenerator
import br.com.rumoaos5km.domain.run.RunPlanJson
import br.com.rumoaos5km.domain.run.RunPlanRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import br.com.rumoaos5km.platform.Storage

/**
 * Plano de corrida ativo, em `dados/plano-corrida.json` (separado dos treinos).
 * Guarda só as respostas; as semanas são geradas de novo ao abrir.
 */
object RunPlanStore {
    private val _plan = MutableStateFlow<RunPlan?>(null)
    val plan: StateFlow<RunPlan?> = _plan.asStateFlow()
    private const val FILE = "plano-corrida.json"
    private var initialized = false

    @Synchronized
    fun init() {
        if (initialized) return
        initialized = true
        _plan.value = runCatching { Storage.read(FILE)?.let { RunPlanJson.fromJson(it) } }.getOrNull()
            ?.let { (id, r) -> RunPlanGenerator.generate(r, id) }
    }

    /** Cria (ou refaz) o plano. */
    fun save(request: RunPlanRequest): RunPlan {
        val id = newId().take(8)
        val p = RunPlanGenerator.generate(request, id)
        _plan.value = p
        val text = RunPlanJson.toJson(id, p.request)
        if (initialized) Storage.write(FILE, text)
        return p
    }

    fun delete() {
        _plan.value = null
        if (initialized) Storage.delete(FILE)
    }
}
