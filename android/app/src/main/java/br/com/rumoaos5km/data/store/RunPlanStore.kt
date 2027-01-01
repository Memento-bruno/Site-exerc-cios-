package br.com.rumoaos5km.data.store

import android.content.Context
import br.com.rumoaos5km.data.model.newId
import br.com.rumoaos5km.domain.run.RunPlan
import br.com.rumoaos5km.domain.run.RunPlanGenerator
import br.com.rumoaos5km.domain.run.RunPlanJson
import br.com.rumoaos5km.domain.run.RunPlanRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.util.concurrent.Executors

/**
 * Plano de corrida ativo, em `dados/plano-corrida.json` (separado dos treinos).
 * Guarda só as respostas; as semanas são geradas de novo ao abrir.
 */
object RunPlanStore {
    private val _plan = MutableStateFlow<RunPlan?>(null)
    val plan: StateFlow<RunPlan?> = _plan.asStateFlow()
    private val io = Executors.newSingleThreadExecutor()
    private var file: File? = null

    @Synchronized
    fun init(context: Context) {
        if (file != null) return
        val f = File(File(context.filesDir, "dados").apply { mkdirs() }, "plano-corrida.json")
        file = f
        _plan.value = runCatching { if (f.exists()) RunPlanJson.fromJson(f.readText()) else null }.getOrNull()
            ?.let { (id, r) -> RunPlanGenerator.generate(r, id) }
    }

    /** Cria (ou refaz) o plano. */
    fun save(request: RunPlanRequest): RunPlan {
        val id = newId().take(8)
        val p = RunPlanGenerator.generate(request, id)
        _plan.value = p
        val text = RunPlanJson.toJson(id, p.request)
        file?.let { f -> io.execute { runCatching { f.writeText(text) } } }
        return p
    }

    fun delete() {
        _plan.value = null
        file?.let { f -> io.execute { f.delete() } }
    }
}
