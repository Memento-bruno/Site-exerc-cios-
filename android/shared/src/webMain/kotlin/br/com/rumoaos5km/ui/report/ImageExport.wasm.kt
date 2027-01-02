package br.com.rumoaos5km.ui.report

import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import br.com.rumoaos5km.platform.webDownloadBase64
import br.com.rumoaos5km.platform.webShareBase64
import kotlinx.coroutines.suspendCancellableCoroutine
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import kotlin.coroutines.resume
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

internal actual val canSaveToGallery: Boolean = true

internal actual val SAVED_IMAGE_MESSAGE: String = "Imagem baixada. No iPhone, ela fica em Arquivos › Downloads."

@OptIn(ExperimentalEncodingApi::class)
private suspend fun pngBase64(layer: GraphicsLayer): String {
    val bitmap = layer.toImageBitmap().asSkiaBitmap()
    val data = Image.makeFromBitmap(bitmap).encodeToData(EncodedImageFormat.PNG) ?: error("Falha ao gerar o PNG")
    return Base64.encode(data.bytes)
}

internal actual suspend fun shareLayerImage(layer: GraphicsLayer, baseName: String) {
    val b64 = pngBase64(layer)
    val shared = suspendCancellableCoroutine { cont ->
        webShareBase64("$baseName.png", b64, "image/png", "Treino no Fullsterkur") { ok -> if (cont.isActive) cont.resume(ok) }
    }
    if (!shared) webDownloadBase64("$baseName.png", b64, "image/png")
}

internal actual suspend fun saveLayerImage(layer: GraphicsLayer, baseName: String) {
    webDownloadBase64("$baseName.png", pngBase64(layer), "image/png")
}
