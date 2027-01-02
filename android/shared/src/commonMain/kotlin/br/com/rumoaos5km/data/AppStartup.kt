package br.com.rumoaos5km.data

import br.com.rumoaos5km.data.catalog.ExerciseCatalog
import br.com.rumoaos5km.data.store.AppRepository
import br.com.rumoaos5km.data.store.PhotoRepository
import br.com.rumoaos5km.data.store.RunPlanStore
import br.com.rumoaos5km.resources.Res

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
        EXERCISE_FILES.map { Res.readBytes("files/exercicios/$it").decodeToString() }

    /** Chame uma vez, com o texto de [loadBundledExercises]. */
    fun init(exerciseJson: List<String>) {
        ExerciseCatalog.init(exerciseJson)
        AppRepository.init()
        RunPlanStore.init()
        PhotoRepository.init()
    }
}
