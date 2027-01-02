package br.com.rumoaos5km.platform

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.lang.ref.WeakReference
import java.util.concurrent.Executors

/** Contexto do app para as partes do Android. Chame [init] no onCreate da MainActivity. */
object AndroidPlatform {
    lateinit var context: Context
        private set
    private var activity: WeakReference<Activity>? = null

    fun init(context: Context) {
        this.context = context.applicationContext
        if (context is Activity) activity = WeakReference(context)
    }

    /** A Activity aberta (para abrir outras telas sem nova tarefa), ou o contexto do app. */
    fun activityOrApp(): Context = activity?.get()?.takeIf { !it.isFinishing } ?: context
}

actual object Storage {
    private val io = Executors.newSingleThreadExecutor()
    private val dir: File by lazy { File(AndroidPlatform.context.filesDir, "dados").apply { mkdirs() } }

    actual fun read(name: String): String? {
        val f = File(dir, name)
        if (!f.exists()) return null
        return runCatching { f.readText() }.getOrNull()
    }

    actual fun write(name: String, text: String) {
        val d = dir
        io.execute {
            // Uma falha de disco não pode matar a thread de escrita nem o app.
            runCatching {
                val tmp = File(d, "$name.tmp")
                tmp.writeText(text)
                if (!tmp.renameTo(File(d, name))) {
                    File(d, name).writeText(text); tmp.delete()
                }
            }
        }
    }

    actual fun delete(name: String) {
        val d = dir
        io.execute { runCatching { File(d, name).delete() } }
    }
}

actual object Prefs {
    private fun prefs(file: String) = AndroidPlatform.context.getSharedPreferences(file, Context.MODE_PRIVATE)
    actual fun getString(file: String, key: String): String? = prefs(file).getString(key, null)
    actual fun putString(file: String, key: String, value: String?) {
        prefs(file).edit().apply { if (value == null) remove(key) else putString(key, value) }.apply()
    }
    actual fun getBoolean(file: String, key: String, default: Boolean): Boolean = prefs(file).getBoolean(key, default)
    actual fun putBoolean(file: String, key: String, value: Boolean) {
        prefs(file).edit().putBoolean(key, value).apply()
    }
}

actual inline fun <T> locked(lock: Any, block: () -> T): T = synchronized(lock, block)

actual suspend fun <T> onIo(block: () -> T): T = withContext(Dispatchers.IO) { block() }

actual val isWeb: Boolean = false

actual val runsInMobileBrowserTab: Boolean = false

actual fun appVersion(): String = runCatching {
    val c = AndroidPlatform.context
    c.packageManager.getPackageInfo(c.packageName, 0).versionName
}.getOrNull() ?: "—"

@Composable
actual fun BackHandler(enabled: Boolean, onBack: () -> Unit) =
    androidx.activity.compose.BackHandler(enabled = enabled, onBack = onBack)

@Composable
actual fun KeepScreenOn(enabled: Boolean) {
    val view = LocalView.current
    DisposableEffect(enabled, view) {
        val window = view.context.findActivity()?.window
        if (enabled) window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }
}

/** Activity por trás de um Context (para a flag de tela ligada). */
private fun Context.findActivity(): Activity? {
    var c: Context? = this
    while (c is android.content.ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}

private const val UI_PREFS = "interface"
private const val KEY_NOTIFICATION_ASKED = "notificacao_pedida"

@Composable
actual fun rememberNotificationPermissionAsker(): () -> Unit {
    val context = LocalContext.current
    // O resultado não importa: negar só tira a contagem na tela bloqueada, o treino segue normal.
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    return remember(context, launcher) {
        {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                    PackageManager.PERMISSION_GRANTED
                val prefs = context.getSharedPreferences(UI_PREFS, Context.MODE_PRIVATE)
                if (!granted && !prefs.getBoolean(KEY_NOTIFICATION_ASKED, false)) {
                    prefs.edit().putBoolean(KEY_NOTIFICATION_ASKED, true).apply()
                    runCatching { launcher.launch(Manifest.permission.POST_NOTIFICATIONS) }
                }
            }
        }
    }
}

@Composable
actual fun rememberBackupActions(
    export: () -> String,
    onOpened: (Result<String>) -> Unit,
    message: (String) -> Unit,
): BackupActions {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val exportNow = rememberUpdatedState(export)
    val opened = rememberUpdatedState(onOpened)
    val msg = rememberUpdatedState(message)

    val saveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri: Uri? ->
        if (uri != null) scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val text = exportNow.value()
                    val out = context.contentResolver.openOutputStream(uri, "wt") ?: throw IllegalStateException("sem saída")
                    out.use { it.write(text.toByteArray(Charsets.UTF_8)) }
                }.isSuccess
            }
            msg.value(if (ok) "Backup salvo." else "Não foi possível salvar o backup. Tente de novo.")
        }
    }
    val openLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) scope.launch {
            val read = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { it.bufferedReader().readText() }
                        ?: throw IllegalArgumentException("Não foi possível abrir o arquivo.")
                }
            }
            opened.value(read)
        }
    }

    return remember(context, saveLauncher, openLauncher) {
        object : BackupActions {
            override fun save(fileName: String) {
                try { saveLauncher.launch(fileName) } catch (e: android.content.ActivityNotFoundException) {
                    msg.value("Nenhum app para salvar arquivos foi encontrado.")
                }
            }
            override fun open() {
                try { openLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) } catch (e: android.content.ActivityNotFoundException) {
                    msg.value("Nenhum app para abrir arquivos foi encontrado.")
                }
            }
            override fun share(fileName: String) {
                scope.launch {
                    val file = withContext(Dispatchers.IO) {
                        runCatching {
                            val dir = File(context.cacheDir, "compartilhar").apply { mkdirs() }
                            File(dir, fileName).apply { writeText(exportNow.value(), Charsets.UTF_8) }
                        }.getOrNull()
                    }
                    if (file == null) {
                        msg.value("Não foi possível preparar o backup. Tente de novo.")
                        return@launch
                    }
                    val sent = runCatching {
                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.arquivos", file)
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "application/json"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            putExtra(Intent.EXTRA_SUBJECT, "Backup do Fullsterkur")
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        val chooser = Intent.createChooser(send, "Enviar backup").apply {
                            if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(chooser)
                    }.isSuccess
                    if (!sent) msg.value("Nenhum app disponível para enviar o backup.")
                }
            }
        }
    }
}
actual typealias Synchronized = kotlin.jvm.Synchronized
