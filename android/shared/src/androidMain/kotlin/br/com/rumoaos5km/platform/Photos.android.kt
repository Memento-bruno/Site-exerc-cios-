package br.com.rumoaos5km.platform

import android.content.ActivityNotFoundException
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.media.ExifInterface
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import br.com.rumoaos5km.kmp.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.File
import java.nio.ByteBuffer

actual object PhotoStore {
    private val dir: File by lazy { File(AndroidPlatform.context.filesDir, "fotos").apply { mkdirs() } }
    private fun file(id: String) = File(dir, "$id.jpg")

    actual suspend fun save(id: String, bytes: ByteArray, maxSide: Int): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            // ImageDecoder já gira a foto conforme o EXIF (câmera de lado) e lê HEIC.
            val bitmap = ImageDecoder.decodeBitmap(ImageDecoder.createSource(ByteBuffer.wrap(bytes))) { decoder, info, _ ->
                val w = info.size.width
                val h = info.size.height
                val scale = maxSide.toFloat() / maxOf(w, h)
                if (scale < 1f) decoder.setTargetSize((w * scale).toInt().coerceAtLeast(1), (h * scale).toInt().coerceAtLeast(1))
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
            val tmp = File(dir, "$id.tmp")
            tmp.outputStream().use { out -> check(bitmap.compress(Bitmap.CompressFormat.JPEG, 88, out)) }
            bitmap.recycle()
            check(tmp.renameTo(file(id)))
        }.isSuccess
    }

    actual suspend fun load(id: String, maxSide: Int): ImageBitmap? = withContext(Dispatchers.IO) {
        runCatching {
            val f = file(id)
            if (!f.exists()) return@runCatching null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(f.path, bounds)
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxSide) sample *= 2
            BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = sample })?.asImageBitmap()
        }.getOrNull()
    }

    actual fun delete(id: String) {
        val f = file(id)
        Thread { runCatching { f.delete() } }.start()
    }
}

/** Data do EXIF (DateTimeOriginal "2026:12:30 08:15:00"), se houver. */
private fun exifDate(bytes: ByteArray): LocalDate? = runCatching {
    val exif = ExifInterface(ByteArrayInputStream(bytes))
    val raw = exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL) ?: exif.getAttribute(ExifInterface.TAG_DATETIME)
    raw?.take(10)?.split(':')?.takeIf { it.size == 3 }?.let { (y, m, d) -> LocalDate.of(y.toInt(), m.toInt(), d.toInt()) }
}.getOrNull()

@Composable
actual fun rememberPhotoPicker(onPicked: (PickedPhoto) -> Unit, onError: (String) -> Unit): PhotoPicker {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val picked = rememberUpdatedState(onPicked)
    val err = rememberUpdatedState(onError)
    // Arquivo da câmera (em cache/compartilhar/, que o FileProvider já libera).
    val cameraFile = remember { File(File(context.cacheDir, "compartilhar").apply { mkdirs() }, "camera.jpg") }

    fun deliver(uri: Uri, fromCamera: Boolean) {
        scope.launch {
            val photo = withContext(Dispatchers.IO) {
                runCatching {
                    val bytes = if (fromCamera) cameraFile.readBytes().also { cameraFile.delete() }
                    else context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: error("sem arquivo")
                    PickedPhoto(bytes, if (fromCamera) null else exifDate(bytes))
                }.getOrNull()
            }
            if (photo == null) err.value("Não foi possível abrir a foto. Tente outra.") else picked.value(photo)
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) deliver(uri, fromCamera = false)
    }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) deliver(Uri.fromFile(cameraFile), fromCamera = true)
    }

    return remember(context, galleryLauncher, cameraLauncher) {
        object : PhotoPicker {
            override val available = true
            override fun gallery() {
                try {
                    galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                } catch (e: ActivityNotFoundException) {
                    err.value("Nenhum app de galeria foi encontrado.")
                }
            }
            override fun camera() {
                try {
                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.arquivos", cameraFile)
                    cameraLauncher.launch(uri)
                } catch (e: Exception) {
                    err.value("Nenhum app de câmera foi encontrado.")
                }
            }
        }
    }
}
