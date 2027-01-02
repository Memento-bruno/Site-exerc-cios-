@file:OptIn(ExperimentalWasmJsInterop::class)

package br.com.rumoaos5km.platform

import kotlinx.browser.window
import org.w3c.dom.events.Event

/*
 * Pontes pequenas para APIs do navegador (download, abrir arquivo, compartilhar, tela ligada, som).
 */

private fun jsDownload(name: String, dataUrlOrText: String, mime: String, isBase64: Boolean): Unit = js(
    """{
    var blob;
    if (isBase64) {
        var bin = atob(dataUrlOrText); var arr = new Uint8Array(bin.length);
        for (var i = 0; i < bin.length; i++) arr[i] = bin.charCodeAt(i);
        blob = new Blob([arr], { type: mime });
    } else {
        blob = new Blob([dataUrlOrText], { type: mime });
    }
    var url = URL.createObjectURL(blob);
    var a = document.createElement('a');
    a.href = url; a.download = name; a.style.display = 'none';
    document.body.appendChild(a); a.click();
    setTimeout(function () { URL.revokeObjectURL(url); a.remove(); }, 4000);
}"""
)

private fun jsShare(name: String, data: String, mime: String, title: String, isBase64: Boolean, done: (Boolean) -> Unit): Unit = js(
    """{
    try {
        var blob;
        if (isBase64) {
            var bin = atob(data); var arr = new Uint8Array(bin.length);
            for (var i = 0; i < bin.length; i++) arr[i] = bin.charCodeAt(i);
            blob = new Blob([arr], { type: mime });
        } else {
            blob = new Blob([data], { type: mime });
        }
        var file = new File([blob], name, { type: mime });
        if (navigator.canShare && navigator.canShare({ files: [file] })) {
            navigator.share({ files: [file], title: title })
                .then(function () { done(true); })
                .catch(function (e) { done(e && e.name === 'AbortError'); });
        } else {
            done(false);
        }
    } catch (e) { done(false); }
}"""
)

private fun jsPickText(done: (String?, String?) -> Unit): Unit = js(
    """{
    var input = document.createElement('input');
    input.type = 'file';
    input.accept = '.json,application/json,text/plain';
    input.style.display = 'none';
    input.onchange = function () {
        var f = input.files && input.files[0];
        input.remove();
        if (!f) { done(null, null); return; }
        var r = new FileReader();
        r.onload = function () { done(String(r.result), null); };
        r.onerror = function () { done(null, 'Não foi possível abrir o arquivo.'); };
        r.readAsText(f);
    };
    document.body.appendChild(input);
    input.click();
}"""
)

internal fun webDownloadText(name: String, text: String, mime: String) = jsDownload(name, text, mime, false)
internal fun webDownloadBase64(name: String, base64: String, mime: String) = jsDownload(name, base64, mime, true)
internal fun webShareText(name: String, text: String, mime: String, title: String, done: (Boolean) -> Unit) =
    jsShare(name, text, mime, title, false, done)
internal fun webShareBase64(name: String, base64: String, mime: String, title: String, done: (Boolean) -> Unit) =
    jsShare(name, base64, mime, title, true, done)
internal fun webPickTextFile(done: (String?, String?) -> Unit) = jsPickText(done)

// ---------------------------------------------------------------- Tela ligada

private fun jsWakeLock(on: Boolean): Unit = js(
    """{
    try {
        if (on) {
            if (!navigator.wakeLock) return;
            var req = function () {
                navigator.wakeLock.request('screen').then(function (l) { window.__fsWake = l; }).catch(function () {});
            };
            req();
            if (!window.__fsWakeVis) {
                window.__fsWakeVis = function () { if (document.visibilityState === 'visible' && window.__fsWakeWanted) req(); };
                document.addEventListener('visibilitychange', window.__fsWakeVis);
            }
            window.__fsWakeWanted = true;
        } else {
            window.__fsWakeWanted = false;
            if (window.__fsWake) { window.__fsWake.release().catch(function () {}); window.__fsWake = null; }
        }
    } catch (e) {}
}"""
)

internal object WebWakeLock {
    private var count = 0
    fun acquire() { if (count++ == 0) jsWakeLock(true) }
    fun release() { if (count > 0 && --count == 0) jsWakeLock(false) }
}

// ---------------------------------------------------------------- Som e vibração

private fun jsBeep(): Unit = js(
    """{
    try {
        var C = window.AudioContext || window.webkitAudioContext;
        if (!C) return;
        var ctx = window.__fsAudio || (window.__fsAudio = new C());
        if (ctx.state === 'suspended') ctx.resume();
        var t = ctx.currentTime;
        [0, 0.28, 0.56].forEach(function (d, i) {
            var o = ctx.createOscillator(); var g = ctx.createGain();
            o.type = 'sine'; o.frequency.value = i === 2 ? 1175 : 880;
            g.gain.setValueAtTime(0.0001, t + d);
            g.gain.exponentialRampToValueAtTime(0.35, t + d + 0.02);
            g.gain.exponentialRampToValueAtTime(0.0001, t + d + 0.22);
            o.connect(g); g.connect(ctx.destination);
            o.start(t + d); o.stop(t + d + 0.25);
        });
    } catch (e) {}
}"""
)

/** Destrava o áudio no primeiro toque (o Safari só toca som depois de um gesto da pessoa). */
private fun jsUnlockAudio(): Unit = js(
    """{
    var unlock = function () {
        try {
            var C = window.AudioContext || window.webkitAudioContext;
            if (!C) return;
            var ctx = window.__fsAudio || (window.__fsAudio = new C());
            if (ctx.state === 'suspended') ctx.resume();
            var b = ctx.createBuffer(1, 1, 22050); var s = ctx.createBufferSource();
            s.buffer = b; s.connect(ctx.destination); s.start(0);
        } catch (e) {}
    };
    window.addEventListener('pointerdown', unlock, { once: true, capture: true });
    window.addEventListener('touchend', unlock, { once: true, capture: true });
}"""
)

private fun jsVibrate(): Unit = js("{ try { if (navigator.vibrate) navigator.vibrate([0, 450, 180, 450, 180, 650]); } catch (e) {} }")

internal fun webBeep() = jsBeep()
internal fun webVibrate() = jsVibrate()
internal fun webUnlockAudio() = jsUnlockAudio()

// ---------------------------------------------------------------- Voltar

/** Pilha dos "voltar" abertos (diálogos, seletor): o voltar do navegador fecha o de cima. */
internal object WebBack {
    private val stack = mutableListOf<Pair<Int, () -> Unit>>()
    private var nextToken = 1
    private var listening = false

    fun push(onBack: () -> Unit): Int {
        if (!listening) {
            listening = true
            window.addEventListener("popstate", { _: Event -> onPop() })
        }
        val token = nextToken++
        if (stack.isEmpty()) runCatching { window.history.pushState(null, "", window.location.href) }
        stack.add(token to onBack)
        return token
    }

    fun remove(token: Int) { stack.removeAll { it.first == token } }

    private fun onPop() {
        val top = stack.lastOrNull() ?: return
        top.second()
        if (stack.isNotEmpty()) runCatching { window.history.pushState(null, "", window.location.href) }
    }
}

// ---------------------------------------------------------------- Abertura

private fun jsMarkReady(): Unit = js(
    """{
    window.__fsPronto = true;
    var c = document.getElementById('carregando');
    if (c && c.parentNode) c.parentNode.removeChild(c);
}"""
)

private fun jsReportFailure(msg: String): Unit = js(
    """{
    try { (window.__fsErros || []).push(msg); if (window.__fsMostraFalha) window.__fsMostraFalha(); } catch (e) {}
}"""
)

/** O app desenhou a primeira tela: tira o "Abrindo…". */
internal fun webMarkReady() = jsMarkReady()

/** Mostra a tela de falha com [msg] (ver index.html). */
internal fun webReportFailure(msg: String) = jsReportFailure(msg)

// ---------------------------------------------------------------- Dados guardados de vez

/**
 * Pede ao navegador para não apagar os dados do app quando faltar espaço ou depois de dias sem uso
 * (navigator.storage.persist). No iPhone, o app aberto pelo ícone já fica protegido; no Safari, ajuda.
 */
private fun jsPersistStorage(): Unit = js(
    """{
    try { if (navigator.storage && navigator.storage.persist) navigator.storage.persist().catch(function () {}); } catch (e) {}
}"""
)

internal fun webPersistStorage() = jsPersistStorage()

internal fun jsMobileBrowserTab(): Boolean = js(
    """(function () {
    try {
        var standalone = window.navigator.standalone === true ||
            (window.matchMedia && window.matchMedia('(display-mode: standalone)').matches);
        var mobile = /iPhone|iPad|iPod|Android/i.test(navigator.userAgent) ||
            (navigator.platform === 'MacIntel' && navigator.maxTouchPoints > 1);
        return mobile && !standalone;
    } catch (e) { return false; }
})()"""
)
