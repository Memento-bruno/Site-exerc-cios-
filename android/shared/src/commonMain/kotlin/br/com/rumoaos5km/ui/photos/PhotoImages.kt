package br.com.rumoaos5km.ui.photos

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import br.com.rumoaos5km.platform.PhotoStore
import br.com.rumoaos5km.ui.theme.Black
import br.com.rumoaos5km.ui.theme.BrandBlue

/** Cache pequeno das fotos já abertas (id + tamanho), para a grade e o perfil não piscarem. */
private object PhotoCache {
    private const val MAX = 40
    private val map = LinkedHashMap<String, ImageBitmap>()
    fun get(key: String): ImageBitmap? = map[key]?.also { map.remove(key); map[key] = it }
    fun put(key: String, img: ImageBitmap) {
        map[key] = img
        while (map.size > MAX) map.remove(map.keys.first())
    }
}

/** A foto [id] reduzida a [maxSide] px, lida fora da thread da tela (null enquanto carrega ou sem foto). */
@Composable
fun rememberPhotoBitmap(id: String?, maxSide: Int): ImageBitmap? {
    val key = id?.let { "$it@$maxSide" }
    val img by produceState(key?.let { PhotoCache.get(it) }, key) {
        if (id == null || key == null) { value = null; return@produceState }
        PhotoCache.get(key)?.let { value = it; return@produceState }
        value = PhotoStore.load(id, maxSide)?.also { PhotoCache.put(key, it) }
    }
    return img
}

/** Iniciais do nome ("Bruno Felix" → "BF"), "?" sem nome. */
fun initialsOf(name: String): String =
    name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        .let { parts -> (parts.take(1) + parts.drop(1).takeLast(1)).joinToString("") { it.take(1).uppercase() } }
        .ifEmpty { "?" }

/**
 * Círculo do perfil: a foto, ou as iniciais em Powder Blue. Com [onClick] ganha o selo de câmera
 * (tocar abre as opções de foto).
 */
@Composable
fun ProfileAvatar(
    name: String,
    photoId: String?,
    size: Dp,
    modifier: Modifier = Modifier,
    initialsStyle: TextStyle = MaterialTheme.typography.headlineSmall,
    onClick: (() -> Unit)? = null,
    clickLabel: String? = null,
) {
    val img = rememberPhotoBitmap(photoId, 512)
    Box(modifier.size(size)) {
        Box(
            Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(BrandBlue)
                .let { if (onClick != null) it.clickable(onClickLabel = clickLabel, role = Role.Button, onClick = onClick) else it },
            contentAlignment = Alignment.Center,
        ) {
            if (img != null) {
                Image(img, contentDescription = "Foto do perfil", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                Text(initialsOf(name), style = initialsStyle, color = Black)
            }
        }
        if (onClick != null) {
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .size(size * 0.36f)
                    .clip(CircleShape)
                    .background(Black)
                    .border(2.dp, BrandBlue, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.PhotoCamera, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(size * 0.2f))
            }
        }
    }
}
