@file:OptIn(ExperimentalWasmJsInterop::class, ExperimentalEncodingApi::class)

package br.com.rumoaos5km.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import kotlinx.coroutines.suspendCancellableCoroutine
import org.jetbrains.skia.Image
import kotlin.coroutines.resume
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/*
 * Fotos na web (Safari no iPhone): o navegador abre a galeria ou a câmera por um <input type=file>,
 * reduz a imagem num <canvas> (o Safari já gira conforme o EXIF e lê HEIC) e guarda o JPEG no
 * IndexedDB do aparelho, no banco "fullsterkur-fotos". Nada sai do aparelho.
 */

/** Tamanho com que a foto escolhida chega ao app, antes de [PhotoStore.save] reduzir de novo. */
private const val PICK_SIDE = 2048

private fun jsPickPhoto(camera: Boolean, maxSide: Int, done: (String?, String?) -> Unit): Unit = js(
    """{
    var input = document.createElement('input');
    input.type = 'file';
    input.accept = 'image/*';
    if (camera) input.setAttribute('capture', 'environment');
    input.style.display = 'none';
    input.onchange = function () {
        var f = input.files && input.files[0];
        input.remove();
        if (!f) return;
        window.__fsReduz(f, maxSide, function (b64) {
            if (b64) done(b64, null); else done(null, 'Não foi possível abrir a foto. Tente outra.');
        });
    };
    document.body.appendChild(input);
    input.click();
}"""
)

/** Instala as funções de imagem e de IndexedDB usadas abaixo (uma vez só). */
private fun jsInstallPhotoHelpers(): Unit = js(
    """{
    if (window.__fsReduz) return;
    // Lê um Blob/File de imagem e devolve JPEG em base64 com no máximo maxSide px no lado maior.
    window.__fsReduz = function (blob, maxSide, done) {
        var url = URL.createObjectURL(blob);
        var img = new Image();
        img.onload = function () {
            try {
                var w = img.naturalWidth, h = img.naturalHeight;
                var s = Math.min(1, maxSide / Math.max(w, h));
                var c = document.createElement('canvas');
                c.width = Math.max(1, Math.round(w * s)); c.height = Math.max(1, Math.round(h * s));
                var g = c.getContext('2d');
                g.imageSmoothingQuality = 'high';
                g.drawImage(img, 0, 0, c.width, c.height);
                var d = c.toDataURL('image/jpeg', 0.88);
                URL.revokeObjectURL(url);
                done(d.indexOf(',') > 0 ? d.substring(d.indexOf(',') + 1) : null);
            } catch (e) { URL.revokeObjectURL(url); done(null); }
        };
        img.onerror = function () { URL.revokeObjectURL(url); done(null); };
        img.src = url;
    };
    window.__fsB64Blob = function (b64) {
        var bin = atob(b64); var arr = new Uint8Array(bin.length);
        for (var i = 0; i < bin.length; i++) arr[i] = bin.charCodeAt(i);
        return new Blob([arr], { type: 'image/jpeg' });
    };
    window.__fsFotosDb = function (cb) {
        if (window.__fsDb) { cb(window.__fsDb); return; }
        try {
            var r = indexedDB.open('fullsterkur-fotos', 1);
            r.onupgradeneeded = function () { r.result.createObjectStore('fotos'); };
            r.onsuccess = function () { window.__fsDb = r.result; cb(r.result); };
            r.onerror = function () { cb(null); };
        } catch (e) { cb(null); }
    };
}"""
)

private fun jsSavePhoto(id: String, b64: String, maxSide: Int, done: (Boolean) -> Unit): Unit = js(
    """{
    window.__fsReduz(window.__fsB64Blob(b64), maxSide, function (small) {
        if (!small) { done(false); return; }
        window.__fsFotosDb(function (db) {
            if (!db) { done(false); return; }
            try {
                var tx = db.transaction('fotos', 'readwrite');
                tx.objectStore('fotos').put(small, id);
                tx.oncomplete = function () { done(true); };
                tx.onerror = function () { done(false); };
                tx.onabort = function () { done(false); };
            } catch (e) { done(false); }
        });
    });
}"""
)

private fun jsLoadPhoto(id: String, maxSide: Int, done: (String?) -> Unit): Unit = js(
    """{
    window.__fsFotosDb(function (db) {
        if (!db) { done(null); return; }
        try {
            var r = db.transaction('fotos', 'readonly').objectStore('fotos').get(id);
            r.onsuccess = function () {
                var b64 = r.result;
                if (!b64) { done(null); return; }
                // Miniaturas: reduz antes de passar para o app (gasta menos memória).
                if (maxSide >= 2048) { done(b64); return; }
                window.__fsReduz(window.__fsB64Blob(b64), maxSide, function (small) { done(small || b64); });
            };
            r.onerror = function () { done(null); };
        } catch (e) { done(null); }
    });
}"""
)

private fun jsDeletePhoto(id: String): Unit = js(
    """{
    window.__fsFotosDb(function (db) {
        if (!db) return;
        try { db.transaction('fotos', 'readwrite').objectStore('fotos').delete(id); } catch (e) {}
    });
}"""
)

private val helpers by lazy { jsInstallPhotoHelpers() }

actual object PhotoStore {
    actual suspend fun save(id: String, bytes: ByteArray, maxSide: Int): Boolean {
        helpers
        val b64 = Base64.encode(bytes)
        return suspendCancellableCoroutine { cont ->
            jsSavePhoto(id, b64, maxSide) { ok -> if (cont.isActive) cont.resume(ok) }
        }
    }

    actual suspend fun load(id: String, maxSide: Int): ImageBitmap? {
        helpers
        val b64 = suspendCancellableCoroutine<String?> { cont ->
            jsLoadPhoto(id, maxSide) { s -> if (cont.isActive) cont.resume(s) }
        } ?: return null
        return runCatching { Image.makeFromEncoded(Base64.decode(b64)).toComposeImageBitmap() }.getOrNull()
    }

    actual fun delete(id: String) {
        helpers
        jsDeletePhoto(id)
    }
}

@Composable
actual fun rememberPhotoPicker(onPicked: (PickedPhoto) -> Unit, onError: (String) -> Unit): PhotoPicker {
    val picked = rememberUpdatedState(onPicked)
    val err = rememberUpdatedState(onError)
    return remember {
        object : PhotoPicker {
            override val available = true
            private fun pick(camera: Boolean) {
                helpers
                jsPickPhoto(camera, PICK_SIDE) { b64, error ->
                    val bytes = b64?.let { runCatching { Base64.decode(it) }.getOrNull() }
                    // O navegador não informa a data da foto: fica a de hoje.
                    if (bytes != null) picked.value(PickedPhoto(bytes, null))
                    else err.value(error ?: "Não foi possível abrir a foto. Tente outra.")
                }
            }
            override fun gallery() = pick(camera = false)
            override fun camera() = pick(camera = true)
        }
    }
}
