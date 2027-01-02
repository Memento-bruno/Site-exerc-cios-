package br.com.rumoaos5km.data.model

import br.com.rumoaos5km.kmp.LocalDate

/** Foto do corpo para acompanhar o progresso. A imagem fica em [br.com.rumoaos5km.platform.PhotoStore] com o mesmo id. */
data class ProgressPhoto(
    val id: String,
    val date: LocalDate,
    /** Peso do perfil quando a foto entrou (dá para ver a diferença ao comparar). */
    val weightKg: Double? = null,
    val note: String = "",
)
