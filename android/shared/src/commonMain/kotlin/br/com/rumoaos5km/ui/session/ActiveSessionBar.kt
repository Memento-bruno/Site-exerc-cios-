package br.com.rumoaos5km.ui.session

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.border
import br.com.rumoaos5km.ui.theme.HairlineColor
import br.com.rumoaos5km.ui.theme.PillShape
import br.com.rumoaos5km.ui.theme.sceneBackground
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.rumoaos5km.data.store.AppRepository
import br.com.rumoaos5km.domain.SessionFlow
import br.com.rumoaos5km.ui.theme.BrandBlue
import br.com.rumoaos5km.ui.theme.Ember
import br.com.rumoaos5km.ui.theme.MidnightNavy
import br.com.rumoaos5km.ui.theme.NumberStyles
import br.com.rumoaos5km.ui.theme.Spacing
import br.com.rumoaos5km.ui.theme.TextPrimary
import br.com.rumoaos5km.ui.theme.TextSecondary
import br.com.rumoaos5km.ui.theme.Warning
import kotlinx.coroutines.delay
import br.com.rumoaos5km.kmp.Duration
import br.com.rumoaos5km.kmp.Instant

/** Faixa acima da barra inferior quando há treino em andamento (some quando não há). */
@Composable
fun ActiveSessionBar(onOpen: () -> Unit) {
    val active by AppRepository.active.collectAsStateWithLifecycle()
    val rest by AppRepository.rest.collectAsStateWithLifecycle()
    val timer by SetTimerStore.timer.collectAsStateWithLifecycle()

    // Descanso vencido com o treino minimizado: o alarme já avisou; zera para a tela do treino não
    // tratar como um fim novo (nem vibrar de novo) quando a pessoa voltar.
    LaunchedEffect(rest.endsAt) {
        val end = rest.endsAt ?: return@LaunchedEffect
        val wait = Duration.between(Instant.now(), end).toMillis() + 2_000L
        if (wait > 0) delay(wait)
        if (AppRepository.rest.value.endsAt == end) AppRepository.skipRest()
    }

    val session = active ?: return
    val now = rememberNow(500L)

    val elapsed = SessionFlow.clock(Duration.between(session.start, now).seconds)
    val restLeft = rest.endsAt?.let { Duration.between(now, it).seconds }?.takeIf { it > 0 }
    // Cronômetro de série por tempo (prancha, alongamento) correndo ou pausado.
    val timerLeft = timer?.let { (it.leftMs(now) + 999L) / 1000L }?.takeIf { it > 0 }
    val spoken = buildString {
        append("Treino em andamento: ${session.name}, $elapsed")
        if (timerLeft != null) append(", série por tempo ${SessionFlow.clock(timerLeft)}")
        else if (restLeft != null) append(", descanso ${SessionFlow.clock(restLeft)}")
        append(". Toque para abrir.")
    }

    Row(
        modifier = Modifier
            .padding(horizontal = 14.dp)
            .padding(bottom = Spacing.sm)
            .fillMaxWidth()
            .clip(PillShape)
            .sceneBackground(shape = PillShape, glowX = 0.1f, glowY = 0.5f, glowAlpha = 0.3f)
            .border(1.dp, HairlineColor, PillShape)
            .clickable(role = Role.Button, onClickLabel = "Abrir treino", onClick = onOpen)
            .semantics(mergeDescendants = true) { contentDescription = spoken }
            .heightIn(min = 56.dp)
            .padding(start = Spacing.lg, end = Spacing.md, top = Spacing.sm, bottom = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        // Ponto "ao vivo" (Poppy Red é o destaque de gravação).
        Box(Modifier.size(10.dp).clip(CircleShape).background(Ember))
        Column(Modifier.weight(1f)) {
            Text(
                session.name,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                "Em andamento · $elapsed",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 1,
            )
        }
        if (timerLeft != null) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                Icon(Icons.Filled.Timer, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(20.dp))
                Text(SessionFlow.clock(timerLeft), style = NumberStyles.Inline, color = BrandBlue)
            }
        } else if (restLeft != null) {
            val tint = if (restLeft <= 10) Warning else BrandBlue
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                Icon(Icons.Filled.Timer, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                Text(SessionFlow.clock(restLeft), style = NumberStyles.Inline, color = tint)
            }
        }
        Icon(Icons.Filled.KeyboardArrowUp, contentDescription = null, tint = TextPrimary)
    }
}
