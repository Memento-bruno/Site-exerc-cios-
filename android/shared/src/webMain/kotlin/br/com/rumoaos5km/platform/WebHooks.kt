package br.com.rumoaos5km.platform

import br.com.rumoaos5km.kmp.Instant

/**
 * Na web o aviso do fim do descanso só toca com o app aberto (o próprio treino ao vivo chama
 * vibrar/som quando o tempo acaba). Não há notificação com a tela bloqueada.
 */
internal object WebHooks : PlatformHooks {
    override fun restSchedule(endsAt: Instant, title: String, next: String?, endTitle: String, endText: String?) {}
    override fun vibrate() = webVibrate()
    override fun playSound() = webBeep()
    override fun canNotify(): Boolean = false
    override fun toast(text: String) = WebToast.show(text)
}

/** Mensagem curta no rodapé (o Toast do Android), mostrada pelo App da web. */
object WebToast {
    var listener: ((String) -> Unit)? = null
    fun show(text: String) { listener?.invoke(text) }
}
