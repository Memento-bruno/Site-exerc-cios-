package br.com.rumoaos5km.ui.motion

import br.com.rumoaos5km.ui.theme.sceneBackground
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import br.com.rumoaos5km.data.catalog.Equipment
import br.com.rumoaos5km.motion.Camera
import br.com.rumoaos5km.motion.MotionRenderer
import br.com.rumoaos5km.motion.Palette
import br.com.rumoaos5km.motion.View
import br.com.rumoaos5km.motion.equipment.EquipmentModels
import br.com.rumoaos5km.ui.theme.Spacing
import br.com.rumoaos5km.ui.theme.TextSecondary
import br.com.rumoaos5km.ui.theme.TextTertiary
import kotlinx.coroutines.launch

/** Câmera dos aparelhos: a 3/4 das animações, um pouco mais de cima para ver assentos e plataformas. */
private const val EQUIP_PITCH = 18f

/** Graus por segundo do giro automático na visão grande. */
private const val SPIN_DEG_PER_S = 24f

private const val DEG_PER_PX = 0.35f

/** Miniatura parada do aparelho em 3D (lista de equipamentos). */
@Composable
fun EquipmentThumbnail(equipment: Equipment, modifier: Modifier = Modifier, size: Dp = 64.dp) {
    val shapes = remember(equipment) { EquipmentModels.of(equipment) }
    val bounds = remember(equipment) { MotionRenderer.bounds(shapes) }
    val clip = remember { Path() }
    val outline = remember { Path() }
    val poly = remember { Path() }
    Canvas(
        modifier
            .size(size)
            .sceneBackground(shape = MaterialTheme.shapes.medium, glowX = 0.5f, glowY = 0.4f, glowAlpha = 0.2f),
    ) {
        val cam = Camera(View.DESTAQUE.yaw, EQUIP_PITCH)
        val fit = MotionRenderer.fit(bounds, cam, this.size.width, this.size.height, pad = 0.06f)
        drawOps(MotionRenderer.still(shapes, cam, fit, density = density), clip, outline, poly)
    }
}

/**
 * Aparelho grande, girando devagar; arrastar gira a câmera e dois toques voltam ao ângulo inicial.
 * Traz o "Tenho na minha academia" para marcar sem voltar à lista.
 */
@Composable
fun EquipmentViewerDialog(
    equipment: Equipment,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val shapes = remember(equipment) { EquipmentModels.of(equipment) }
    val bounds = remember(equipment) { MotionRenderer.bounds(shapes) }
    val clip = remember { Path() }
    val outline = remember { Path() }
    val poly = remember { Path() }
    var spin by remember { mutableFloatStateOf(0f) }
    var spinning by remember { mutableStateOf(true) }
    val drag = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(equipment) {
        var last = withFrameNanos { it }
        while (true) {
            withFrameNanos { now ->
                if (spinning) spin += (now - last) / 1_000_000_000f * SPIN_DEG_PER_S
                last = now
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Column(Modifier.padding(Spacing.lg)) {
                Text(equipment.label, style = MaterialTheme.typography.titleLarge)
                Text(
                    equipment.kind.label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
                Box(
                    Modifier
                        .padding(top = Spacing.md)
                        .fillMaxWidth()
                        .height(300.dp)
                        .sceneBackground(shape = MaterialTheme.shapes.large, glowX = 0.5f, glowY = 0.35f, glowAlpha = 0.24f),
                ) {
                    Canvas(
                        Modifier
                            .fillMaxWidth()
                            .height(300.dp)
                            .semantics { contentDescription = "${equipment.label} em 3D. Arraste para girar." }
                            .pointerInput(equipment) {
                                detectHorizontalDragGestures(
                                    onDragStart = { spinning = false },
                                ) { change, dx ->
                                    change.consume()
                                    scope.launch { drag.snapTo(drag.value - dx * DEG_PER_PX) }
                                }
                            }
                            .pointerInput(equipment) {
                                detectTapGestures(
                                    onTap = { spinning = !spinning },
                                    onDoubleTap = {
                                        spinning = false
                                        spin = 0f
                                        scope.launch { drag.animateTo(0f, tween(400)) }
                                    },
                                )
                            },
                    ) {
                        // Enquadra pela câmera inicial: o aparelho não "pulsa" de tamanho ao girar.
                        val fit = MotionRenderer.fit(bounds, Camera(View.DESTAQUE.yaw, EQUIP_PITCH), size.width, size.height, pad = 0.12f)
                        val cam = Camera(View.DESTAQUE.yaw + spin + drag.value, EQUIP_PITCH)
                        drawOps(MotionRenderer.still(shapes, cam, fit, density = density), clip, outline, poly)
                    }
                }
                Text(
                    "Arraste para girar · toque para pausar",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextTertiary,
                    modifier = Modifier.padding(top = Spacing.xs),
                )
                Row(
                    Modifier
                        .padding(top = Spacing.sm)
                        .fillMaxWidth()
                        .toggleable(value = checked, role = Role.Checkbox, onValueChange = onCheckedChange),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Tenho na minha academia", style = MaterialTheme.typography.bodyLarge)
                    Checkbox(checked = checked, onCheckedChange = null)
                }
                TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) { Text("Fechar") }
            }
        }
    }
}
