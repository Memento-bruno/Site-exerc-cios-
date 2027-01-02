package br.com.rumoaos5km.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap

// TODO(web): escolher/tirar foto com <input type=file capture> e guardar no IndexedDB.
// Enquanto isso, a versão web esconde os botões de foto (available = false).

actual object PhotoStore {
    actual suspend fun save(id: String, bytes: ByteArray, maxSide: Int): Boolean = false
    actual suspend fun load(id: String, maxSide: Int): ImageBitmap? = null
    actual fun delete(id: String) {}
}

@Composable
actual fun rememberPhotoPicker(onPicked: (PickedPhoto) -> Unit, onError: (String) -> Unit): PhotoPicker = remember {
    object : PhotoPicker {
        override val available = false
        override fun gallery() {}
        override fun camera() {}
    }
}
