package br.com.rumoaos5km.data

import br.com.rumoaos5km.data.catalog.ExerciseCatalog
import br.com.rumoaos5km.data.store.AppRepository
import br.com.rumoaos5km.data.store.PhotoRepository
import br.com.rumoaos5km.data.store.RunPlanStore
import br.com.rumoaos5km.resources.Res
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

/** Arquivos da biblioteca em `composeResources/files/exercicios/` (o teste confere que a lista está completa). */
val EXERCISE_FILES = listOf(
    "alongamento-mobilidade.json",
    "calistenia-cardio.json",
    "drills-basquete.json",
    "drills-boxe.json",
    "drills-corrida.json",
    "drills-futebol-americano.json",
    "drills-futebol.json",
    "drills-jiu-jitsu.json",
    "drills-karate.json",
    "drills-krav-maga.json",
    "musculacao-inferior.json",
    "musculacao-superior.json",
)

/** Abertura do app: biblioteca de exercícios, depois os dados salvos. */
object AppStartup {
    /** Lê os JSON da biblioteca (no Android, do APK; na web, baixados do site). */
    suspend fun loadBundledExercises(): List<String> =
        EXERCISE_FILES.map { readResource("files/exercicios/$it").decodeToString() }

    /**
     * Lê um arquivo do app. Na web ele vem da internet e o download pode cair (no Safari o erro
     * aparece como "Load failed"): tenta de novo algumas vezes e, se não der, diz qual arquivo falhou.
     */
    suspend fun readResource(path: String, attempts: Int = 4): ByteArray {
        var last: Throwable? = null
        repeat(attempts) { i ->
            try {
                return Res.readBytes(path)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                last = e
                if (i < attempts - 1) delay(400L * (i + 1))
            }
        }
        throw IllegalStateException("não baixou $path (${last?.message ?: last})", last)
    }

    /** Chame uma vez, com o texto de [loadBundledExercises]. */
    fun init(exerciseJson: List<String>) {
        ExerciseCatalog.init(exerciseJson)
        AppRepository.init()
        RunPlanStore.init()
        PhotoRepository.init()
    }
}
