package br.com.rumoaos5km.platform

import androidx.compose.runtime.Composable
import br.com.rumoaos5km.kmp.Instant

/*
 * O que muda entre o app Android e a versão web (iPhone). O código comum só fala com isto.
 */

/** Arquivos de dados do app (no Android, `files/dados/`; na web, o armazenamento do navegador). */
expect object Storage {
    fun read(name: String): String?
    /** Grava sem travar a tela (no Android, numa thread só de escrita, na ordem pedida). */
    fun write(name: String, text: String)
    fun delete(name: String)
}

/** Preferências pequenas (as SharedPreferences do Android). */
expect object Prefs {
    fun getString(file: String, key: String): String?
    fun putString(file: String, key: String, value: String?)
    fun getBoolean(file: String, key: String, default: Boolean): Boolean
    fun putBoolean(file: String, key: String, value: Boolean)
}

/** `synchronized` no Android; na web (uma thread só) roda direto. */
expect inline fun <T> locked(lock: Any, block: () -> T): T

/** Roda trabalho de disco fora da thread da tela (Dispatchers.IO no Android). */
expect suspend fun <T> onIo(block: () -> T): T

/** Nome curto da plataforma, para textos ("celular" / "navegador"). */
expect val isWeb: Boolean

/** Versão do app para a tela de Perfil. */
expect fun appVersion(): String

/**
 * true quando o app está aberto numa aba do navegador do celular, e não pelo ícone instalado.
 * No iPhone isso importa: o que fica só no Safari pode ser apagado pelo sistema depois de alguns
 * dias sem abrir o site, e não passa para o app instalado. No Android (APK) é sempre false.
 */
expect val runsInMobileBrowserTab: Boolean

/** Ações do sistema que só existem em cada plataforma. O app instala a sua ao abrir. */
interface PlatformHooks {
    /** Agenda o aviso do fim do descanso (tela bloqueada / app minimizado). */
    fun restSchedule(endsAt: Instant, title: String, next: String?, endTitle: String, endText: String?) {}
    fun restCancel() {}
    fun restClearEnd() {}
    fun vibrate() {}
    fun playSound() {}
    fun canNotify(): Boolean = false
    fun openNotificationSettings() {}
    /** O widget/aviso ao vivo volta a contar o tempo do exercício. */
    fun markExerciseStart() {}
    fun toast(text: String) {}
}

object Platform {
    var hooks: PlatformHooks = object : PlatformHooks {}
}

/** O alarme do descanso (no Android: AlarmManager + notificação; na web: só com o app aberto). */
object RestAlarm {
    fun schedule(
        endsAt: Instant,
        title: String,
        next: String?,
        endTitle: String = "Descanso acabou",
        endText: String? = null,
    ) = Platform.hooks.restSchedule(endsAt, title, next, endTitle, endText)

    fun cancel() = Platform.hooks.restCancel()
    fun clearEnd() = Platform.hooks.restClearEnd()
    fun vibrate() = Platform.hooks.vibrate()
    fun playSound() = Platform.hooks.playSound()
    fun canNotify(): Boolean = Platform.hooks.canNotify()
    fun openNotificationSettings() = Platform.hooks.openNotificationSettings()
}

/** Botão/gesto de voltar do sistema. */
@Composable
expect fun BackHandler(enabled: Boolean = true, onBack: () -> Unit)

/** Tela sempre ligada enquanto [enabled] (treino ao vivo). */
@Composable
expect fun KeepScreenOn(enabled: Boolean)

/** Devolve uma função que pede a permissão de notificação uma única vez (no primeiro treino). */
@Composable
expect fun rememberNotificationPermissionAsker(): () -> Unit

/** Salvar, abrir e enviar o backup (arquivo .json). */
interface BackupActions {
    /** Salva o texto num arquivo escolhido pela pessoa. */
    fun save(fileName: String)
    /** Abre um arquivo; [onText] recebe o conteúdo lido (ou o erro). */
    fun open()
    /** Envia por outro app (Android) ou compartilha/baixa (web). */
    fun share(fileName: String)
}

/**
 * [export] gera o texto do backup; [onOpened] recebe o texto do arquivo aberto (ou a falha);
 * [message] mostra o resultado para a pessoa.
 */
@Composable
expect fun rememberBackupActions(
    export: () -> String,
    onOpened: (Result<String>) -> Unit,
    message: (String) -> Unit,
): BackupActions


/** `@Synchronized` do JVM no Android; sem efeito na web (uma thread só). */
@OptIn(ExperimentalMultiplatform::class)
@OptionalExpectation
@Target(AnnotationTarget.FUNCTION, AnnotationTarget.PROPERTY_GETTER, AnnotationTarget.PROPERTY_SETTER)
expect annotation class Synchronized()
