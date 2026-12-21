package br.com.rumoaos5km.motion

import br.com.rumoaos5km.data.catalog.Muscle

/** Câmeras oferecidas na tela do exercício. */
enum class View(val label: String, val yaw: Float, val pitch: Float) {
    DESTAQUE("3/4", -35f, 14f),
    FRENTE("Frente", 0f, 6f),
    LADO("Lado", -80f, 8f),
    TRAS("Trás", 180f, 10f),
    CIMA("Cima", 0f, 78f),
}

/**
 * Pose-chave da animação.
 * @param hold segundos parado nesta pose.
 * @param move segundos para ir desta pose até a próxima (a última volta para a primeira).
 * @param effort 0..1: quanto os músculos "acendem" nesta pose (1 = contração máxima).
 */
data class Key(
    val pose: Pose,
    val hold: Float = 0.25f,
    val move: Float = 1.2f,
    val ease: Ease = Ease.IN_OUT,
    val effort: Float = 0f,
)

/**
 * Animação de um exercício: poses-chave em loop + aparelhos.
 * @param view câmera inicial (a que mostra melhor o movimento).
 * @param yawOffset gira todas as câmeras (ex.: exercício feito de lado para a câmera).
 * @param props aparelhos e cargas, recalculados a cada quadro a partir do esqueleto.
 * @param highlight músculos extras a acender além dos do cadastro (raro).
 */
class Motion(
    val keys: List<Key>,
    val props: List<Prop> = emptyList(),
    val view: View = View.DESTAQUE,
    val yawOffset: Float = 0f,
    /** Câmeras que não fazem sentido (ex.: "Cima" num exercício em pé sem nada a mostrar). */
    val hiddenViews: Set<View> = emptySet(),
    val highlight: Set<Muscle> = emptySet(),
) {
    init {
        require(keys.isNotEmpty()) { "Animação sem poses" }
    }

    val duration: Float = keys.sumOf { (it.hold + it.move).toDouble() }.toFloat().coerceAtLeast(0.01f)

    /** Pose e esforço no instante [time] (segundos; o loop é automático). */
    fun sample(time: Float): Pair<Pose, Float> {
        if (keys.size == 1) return keys[0].pose to keys[0].effort
        var t = ((time % duration) + duration) % duration
        for (i in keys.indices) {
            val k = keys[i]
            if (t < k.hold) return k.pose to k.effort
            t -= k.hold
            if (t < k.move) {
                val n = keys[(i + 1) % keys.size]
                val u = k.ease.apply(t / k.move)
                return lerpPose(k.pose, n.pose, u) to lerp(k.effort, n.effort, u)
            }
            t -= k.move
        }
        return keys[0].pose to keys[0].effort
    }

    fun views(): List<View> = View.entries.filter { it !in hiddenViews }
}
