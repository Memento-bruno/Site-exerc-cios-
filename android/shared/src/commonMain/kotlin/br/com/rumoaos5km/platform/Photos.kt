package br.com.rumoaos5km.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap
import br.com.rumoaos5km.kmp.LocalDate

/*
 * Fotos (perfil e progresso do corpo): escolher, tirar, gravar e ler.
 * Tudo fica só no aparelho: no Android, em files/fotos/; na web, no armazenamento do navegador.
 */

/** Imagem escolhida ou tirada agora, ainda como arquivo (JPEG, PNG, HEIC...). */
class PickedPhoto(val bytes: ByteArray, /** Data em que a foto foi tirada, se o arquivo disser. */ val takenOn: LocalDate?)

/** Arquivos das fotos, por id. */
expect object PhotoStore {
    /** Reduz a imagem para no máximo [maxSide] px no lado maior, grava como [id] e devolve se deu certo. */
    suspend fun save(id: String, bytes: ByteArray, maxSide: Int): Boolean
    /** Lê a foto [id] reduzida para no máximo [maxSide] px (miniaturas gastam menos memória), ou null. */
    suspend fun load(id: String, maxSide: Int): ImageBitmap?
    fun delete(id: String)
}

/** Abre a galeria ou a câmera do aparelho. */
interface PhotoPicker {
    /** false onde ainda não há como escolher fotos (a tela esconde os botões). */
    val available: Boolean
    fun gallery()
    fun camera()
}

/** [onPicked] recebe a imagem escolhida; [onError] uma mensagem para a pessoa. */
@Composable
expect fun rememberPhotoPicker(onPicked: (PickedPhoto) -> Unit, onError: (String) -> Unit): PhotoPicker
