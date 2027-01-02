@file:OptIn(ExperimentalWasmJsInterop::class)

package br.com.rumoaos5km.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.browser.localStorage
import kotlinx.browser.window

/*
 * Versão web (Safari no iPhone): os dados ficam no localStorage do navegador, no próprio aparelho.
 */

private const val PREFIX = "fullsterkur.dados."
private const val PREFS_PREFIX = "fullsterkur.prefs."

actual object Storage {
    actual fun read(name: String): String? = runCatching { localStorage.getItem(PREFIX + name) }.getOrNull()
    actual fun write(name: String, text: String) {
        runCatching { localStorage.setItem(PREFIX + name, text) }.onFailure { WebAlerts.storageFull() }
    }
    actual fun delete(name: String) { runCatching { localStorage.removeItem(PREFIX + name) } }
}

actual object Prefs {
    private fun k(file: String, key: String) = "$PREFS_PREFIX$file.$key"
    actual fun getString(file: String, key: String): String? = runCatching { localStorage.getItem(k(file, key)) }.getOrNull()
    actual fun putString(file: String, key: String, value: String?) {
        runCatching { if (value == null) localStorage.removeItem(k(file, key)) else localStorage.setItem(k(file, key), value) }
    }
    actual fun getBoolean(file: String, key: String, default: Boolean): Boolean =
        getString(file, key)?.toBooleanStrictOrNull() ?: default
    actual fun putBoolean(file: String, key: String, value: Boolean) = putString(file, key, value.toString())
}

actual inline fun <T> locked(lock: Any, block: () -> T): T = block()

actual suspend fun <T> onIo(block: () -> T): T = block()

actual val isWeb: Boolean = true

actual fun appVersion(): String = WEB_VERSION

actual val runsInMobileBrowserTab: Boolean by lazy { jsMobileBrowserTab() }

/** Trocado pelo build (ver shared/build.gradle.kts); "web" quando roda local. */
internal const val WEB_VERSION = "web"

@Composable
actual fun BackHandler(enabled: Boolean, onBack: () -> Unit) {
    val current = rememberUpdatedState(onBack)
    DisposableEffect(enabled) {
        if (!enabled) return@DisposableEffect onDispose { }
        val token = WebBack.push { current.value() }
        onDispose { WebBack.remove(token) }
    }
}

@Composable
actual fun KeepScreenOn(enabled: Boolean) {
    DisposableEffect(enabled) {
        if (enabled) WebWakeLock.acquire()
        onDispose { if (enabled) WebWakeLock.release() }
    }
}

@Composable
actual fun rememberNotificationPermissionAsker(): () -> Unit = remember { {} }

@Composable
actual fun rememberBackupActions(
    export: () -> String,
    onOpened: (Result<String>) -> Unit,
    message: (String) -> Unit,
): BackupActions {
    val exportNow = rememberUpdatedState(export)
    val opened = rememberUpdatedState(onOpened)
    val msg = rememberUpdatedState(message)
    return remember {
        object : BackupActions {
            override fun save(fileName: String) {
                val ok = runCatching { webDownloadText(fileName, exportNow.value(), "application/json") }.isSuccess
                msg.value(if (ok) "Backup salvo em Downloads (Arquivos › Downloads no iPhone)." else "Não foi possível salvar o backup. Tente de novo.")
            }
            override fun open() {
                webPickTextFile { text, error ->
                    if (text != null) opened.value(Result.success(text))
                    else if (error != null) opened.value(Result.failure(IllegalArgumentException(error)))
                }
            }
            override fun share(fileName: String) {
                val text = runCatching { exportNow.value() }.getOrNull()
                if (text == null) { msg.value("Não foi possível preparar o backup. Tente de novo."); return }
                webShareText(fileName, text, "application/json", "Backup do Fullsterkur") { shared ->
                    if (!shared) {
                        webDownloadText(fileName, text, "application/json")
                        msg.value("Backup salvo em Downloads.")
                    }
                }
            }
        }
    }
}

/** Avisos da web que não têm tela própria. */
internal object WebAlerts {
    private var warned = false
    fun storageFull() {
        if (warned) return
        warned = true
        runCatching { window.alert("O armazenamento do navegador está cheio. Salve um backup no Perfil.") }
    }
}
