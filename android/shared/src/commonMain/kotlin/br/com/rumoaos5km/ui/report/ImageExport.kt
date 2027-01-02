package br.com.rumoaos5km.ui.report

import androidx.compose.ui.graphics.layer.GraphicsLayer

/** Largura final da imagem exportada (padrão das redes sociais). */
internal const val EXPORT_WIDTH_PX = 1080

/** true se dá para salvar a imagem direto (galeria no Android 10+, download na web). */
internal expect val canSaveToGallery: Boolean

/** Texto mostrado depois de salvar. */
internal expect val SAVED_IMAGE_MESSAGE: String

/** Grava o card como PNG e abre o compartilhamento do sistema. */
internal expect suspend fun shareLayerImage(layer: GraphicsLayer, baseName: String)

/** Salva o card como PNG (galeria no Android, download na web). */
internal expect suspend fun saveLayerImage(layer: GraphicsLayer, baseName: String)
