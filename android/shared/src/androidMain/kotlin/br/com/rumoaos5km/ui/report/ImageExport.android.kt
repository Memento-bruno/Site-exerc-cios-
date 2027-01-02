package br.com.rumoaos5km.ui.report

import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.core.content.FileProvider
import br.com.rumoaos5km.platform.AndroidPlatform
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.roundToInt

/*
 * Exportação dos cards do relatório: GraphicsLayer → Bitmap ARGB_8888 (com alfa) → PNG.
 * Tudo offline; o compartilhamento usa o FileProvider "${packageName}.arquivos" (cache/compartilhar/).
 */


/** "Salvar na galeria" só existe no Android 10+ (MediaStore com RELATIVE_PATH, sem permissão). */
internal actual val canSaveToGallery: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q

/**
 * Converte o que foi gravado na [layer] num Bitmap de software ARGB_8888 com 1080 px de largura.
 * O card já é gravado na resolução final (ver ShareCardPreview); o ajuste abaixo só corrige
 * arredondamento de 1–2 px. O fundo transparente é preservado (nada é pintado por baixo).
 */
private suspend fun captureLayer(layer: GraphicsLayer): Bitmap {
    val image = layer.toImageBitmap()
    // Pode vir como bitmap de hardware: copiar para ARGB_8888 permite comprimir e manter o alfa.
    val soft = image.asAndroidBitmap().copy(Bitmap.Config.ARGB_8888, false)
        ?: error("Falha ao copiar a imagem")
    if (soft.width <= 0 || soft.height <= 0) error("Imagem vazia")
    if (soft.width == EXPORT_WIDTH_PX) return soft
    val h = (soft.height * EXPORT_WIDTH_PX.toFloat() / soft.width).roundToInt().coerceAtLeast(1)
    val scaled = Bitmap.createScaledBitmap(soft, EXPORT_WIDTH_PX, h, true)
    if (scaled != soft) soft.recycle()
    return scaled
}

/** Grava o PNG em cache/compartilhar/ e abre o seletor de compartilhamento. */
private suspend fun sharePng(context: Context, bitmap: Bitmap, baseName: String) {
    val file = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "compartilhar").apply { mkdirs() }
        // Limpa imagens antigas para o cache não crescer.
        dir.listFiles()?.filter { it.name.endsWith(".png") }?.forEach { it.delete() }
        val f = File(dir, "$baseName.png")
        FileOutputStream(f).use { out ->
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) error("Falha ao gravar o PNG")
        }
        f
    }
    val uri = FileProvider.getUriForFile(context, context.packageName + ".arquivos", file)
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        clipData = ClipData.newRawUri("Fullsterkur", uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val chooser = Intent.createChooser(send, "Compartilhar treino").apply {
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        if (context !is android.app.Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(chooser)
}

/** Salva o PNG em Imagens/Fullsterkur pela MediaStore (Android 10+, sem permissão). */
@RequiresApi(Build.VERSION_CODES.Q)
private suspend fun saveToGallery(context: Context, bitmap: Bitmap, baseName: String) {
    withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "$baseName.png")
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Fullsterkur")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val collection = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val uri = resolver.insert(collection, values) ?: error("Sem acesso à galeria")
        try {
            val ok = resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            } ?: false
            if (!ok) error("Falha ao gravar o PNG")
            val done = ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }
            resolver.update(uri, done, null, null)
        } catch (t: Throwable) {
            resolver.delete(uri, null, null)
            throw t
        }
    }
}

internal actual val SAVED_IMAGE_MESSAGE: String = "Imagem salva em Imagens › Fullsterkur"

internal actual suspend fun shareLayerImage(layer: GraphicsLayer, baseName: String) =
    sharePng(AndroidPlatform.activityOrApp(), captureLayer(layer), baseName)

internal actual suspend fun saveLayerImage(layer: GraphicsLayer, baseName: String) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) error("Sem galeria")
    saveToGallery(AndroidPlatform.context, captureLayer(layer), baseName)
}
