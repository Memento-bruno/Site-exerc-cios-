package br.com.rumoaos5km.ui.session

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import br.com.rumoaos5km.data.catalog.ExerciseCatalog
import br.com.rumoaos5km.data.catalog.Tracking
import br.com.rumoaos5km.data.model.LoggedSet
import br.com.rumoaos5km.data.model.SessionEntry
import br.com.rumoaos5km.data.model.SetType
import br.com.rumoaos5km.domain.PersonalRecord
import br.com.rumoaos5km.domain.SessionFlow
import br.com.rumoaos5km.domain.SetRef
import br.com.rumoaos5km.domain.Stats
import kotlinx.coroutines.delay
import java.time.Instant

/*
 * Utilidades do treino ao vivo compartilhadas entre SessionScreen e ActiveSessionBar.
 */

/** "Agora", atualizado a cada [periodMs]. Leia só no composable que mostra o tempo (recompõe só ele). */
@Composable
internal fun rememberNow(periodMs: Long = 250L): Instant {
    var now by remember { mutableStateOf(Instant.now()) }
    LaunchedEffect(periodMs) {
        while (true) {
            now = Instant.now()
            delay(periodMs)
        }
    }
    return now
}

/** Activity por trás de um Context (para a flag de tela ligada). */
internal fun Context.findActivity(): Activity? {
    var c: Context? = this
    while (c is ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}

internal fun exerciseName(id: String): String = ExerciseCatalog.byId(id)?.name ?: "Exercício removido"

/** Como registrar as séries do exercício (exercício removido = repetições e carga). */
internal fun trackingOf(exerciseId: String): Tracking = ExerciseCatalog.byId(exerciseId)?.tracking ?: Tracking.REPS_PESO

/** "62,5 kg × 10", "12 reps", "0:45", "1200 m · 5:00". */
internal fun describeSet(s: LoggedSet, tracking: Tracking): String {
    return when (tracking) {
        Tracking.REPS -> s.reps?.let { "$it reps" } ?: "—"
        Tracking.TEMPO -> s.seconds?.let { SessionFlow.clock(it.toLong()) } ?: "—"
        Tracking.DISTANCIA_TEMPO -> listOfNotNull(
            s.distanceM?.let { "$it m" },
            s.seconds?.let { SessionFlow.clock(it.toLong()) },
        ).joinToString(" · ").ifEmpty { "—" }
        else -> {
            val kg = s.weightKg
            val reps = s.reps
            when {
                kg != null && reps != null -> "${Stats.formatKg(kg)} kg × $reps"
                reps != null -> "$reps reps"
                kg != null -> "${Stats.formatKg(kg)} kg"
                else -> "—"
            }
        }
    }
}

/** Forma curta para a coluna "Anterior": "60 × 10". */
internal fun shortSet(s: LoggedSet?, tracking: Tracking): String {
    if (s == null) return "—"
    return when (tracking) {
        Tracking.REPS_PESO -> {
            val kg = s.weightKg
            val reps = s.reps
            when {
                kg != null && reps != null -> "${Stats.formatKg(kg)} × $reps"
                reps != null -> "$reps"
                kg != null -> Stats.formatKg(kg)
                else -> "—"
            }
        }
        else -> describeSet(s, tracking)
    }
}

/** Rótulo da série: "1", "2"… para trabalho; "A", "D", "F" para aquecimento, drop e falha. */
internal fun setBadge(entry: SessionEntry, index: Int): String {
    val s = entry.sets.getOrNull(index) ?: return ""
    return when (s.type) {
        SetType.NORMAL -> (SessionFlow.workIndex(entry, index) + 1).toString()
        else -> s.type.short.ifEmpty { (index + 1).toString() }
    }
}

/** "Supino reto · Série 3 · 62,5 kg × 10" para "Próxima: …". */
internal fun describeRef(entries: List<SessionEntry>, ref: SetRef?): String? {
    val e = entries.getOrNull(ref?.entry ?: return null) ?: return null
    val s = e.sets.getOrNull(ref.set) ?: return null
    val label = if (s.type == SetType.AQUECIMENTO) "Aquecimento" else "Série ${SessionFlow.workIndex(e, ref.set) + 1}"
    val values = describeSet(s, trackingOf(e.exerciseId))
    return listOf(exerciseName(e.exerciseId), label, values).filter { it != "—" }.joinToString(" · ")
}

/** Valor de um recorde para o banner: "80 kg", "1RM ~93 kg", "15 reps"… */
internal fun recordValue(r: PersonalRecord): String = when (r.kind) {
    PersonalRecord.Kind.CARGA -> "${Stats.formatKg(r.value)} kg"
    PersonalRecord.Kind.UM_RM -> "~${Stats.formatKg(Math.round(r.value * 2) / 2.0)} kg"
    PersonalRecord.Kind.REPS -> "${r.value.toInt()} reps"
    PersonalRecord.Kind.VOLUME -> Stats.formatVolume(r.value)
    PersonalRecord.Kind.TEMPO -> SessionFlow.clock(r.value.toLong())
    else -> Stats.formatKg(r.value)
}
