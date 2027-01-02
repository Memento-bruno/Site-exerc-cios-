@file:OptIn(ExperimentalMaterial3Api::class)

package br.com.rumoaos5km.ui.photos

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.rumoaos5km.data.model.ProgressPhoto
import br.com.rumoaos5km.data.store.AppRepository
import br.com.rumoaos5km.data.store.PhotoRepository
import br.com.rumoaos5km.kmp.DateTimeFormatter
import br.com.rumoaos5km.kmp.LocalDate
import br.com.rumoaos5km.kmp.Locale
import br.com.rumoaos5km.platform.BackHandler
import br.com.rumoaos5km.platform.rememberPhotoPicker
import br.com.rumoaos5km.ui.builder.BuilderLogic
import br.com.rumoaos5km.ui.components.BracketLabel
import br.com.rumoaos5km.ui.components.ConfirmDialog
import br.com.rumoaos5km.ui.components.EmptyState
import br.com.rumoaos5km.ui.components.PrimaryButton
import br.com.rumoaos5km.ui.components.SecondaryButton
import br.com.rumoaos5km.ui.components.TopBarBack
import br.com.rumoaos5km.ui.theme.Black
import br.com.rumoaos5km.ui.theme.BrandBlue
import br.com.rumoaos5km.ui.theme.BrandBlueLight
import br.com.rumoaos5km.ui.theme.CardBg
import br.com.rumoaos5km.ui.theme.CardHigh
import br.com.rumoaos5km.ui.theme.OutlineColor
import br.com.rumoaos5km.ui.theme.Spacing
import br.com.rumoaos5km.ui.theme.TextPrimary
import br.com.rumoaos5km.ui.theme.TextSecondary
import kotlinx.coroutines.launch
import kotlin.math.abs

private val PtBr: Locale = Locale.forLanguageTag("pt-BR")
private val ShortDate: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", PtBr)
private val LongDate: DateTimeFormatter = DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", PtBr)
private const val DAY_MS = 86_400_000L

/** Tamanho das miniaturas da grade e da foto aberta. */
private const val THUMB_SIDE = 420
private const val FULL_SIDE = PhotoRepository.PROGRESS_SIDE

/** Fotos do corpo com data: tirar/escolher, ver, mudar a data, apagar e comparar antes × depois. */
@Composable
fun ProgressPhotosScreen(onBack: () -> Unit) {
    val photos by PhotoRepository.progress.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var saving by remember { mutableStateOf(false) }
    var openId by remember { mutableStateOf<String?>(null) }
    var compare by remember { mutableStateOf<Pair<String, String>?>(null) }

    fun message(text: String) {
        scope.launch { snackbar.currentSnackbarData?.dismiss(); snackbar.showSnackbar(text) }
    }

    val picker = rememberPhotoPicker(
        onPicked = { picked ->
            saving = true
            scope.launch {
                val saved = PhotoRepository.addProgress(picked, AppRepository.profile.value.weightKg)
                saving = false
                if (saved == null) message("Não foi possível guardar a foto. Tente de novo.")
                else message("Foto de ${saved.date.format(LongDate)} guardada.")
            }
        },
        onError = ::message,
    )

    /** Mais antiga × mais recente; aberta uma foto, ela × a mais recente (ou a anterior, se ela for a mais recente). */
    fun startCompare(from: String? = null) {
        if (photos.size < 2) return
        val newest = photos.first().id
        compare = when (from) {
            null -> photos.last().id to newest
            newest -> photos[1].id to newest
            else -> from to newest
        }
    }

    Box(Modifier.fillMaxSize()) {
      Column(Modifier.fillMaxSize()) {
        TopBarBack(title = "Fotos do progresso", subtitle = "Só neste aparelho, fora do backup", onBack = onBack)
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = Spacing.screen, end = Spacing.screen, bottom = Spacing.xxl),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            if (!picker.available) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    EmptyState(
                        icon = Icons.Filled.AddPhotoAlternate,
                        title = "Em breve nesta versão",
                        message = "As fotos do progresso ainda não funcionam aqui. No app Android já dá para usar.",
                    )
                }
                return@LazyVerticalGrid
            }
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm), modifier = Modifier.padding(bottom = Spacing.md)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        PrimaryButton("Tirar foto", onClick = picker::camera, icon = Icons.Filled.PhotoCamera, enabled = !saving, modifier = Modifier.weight(1f))
                        SecondaryButton("Da galeria", onClick = picker::gallery, icon = Icons.Filled.PhotoLibrary, enabled = !saving, modifier = Modifier.weight(1f))
                    }
                    Text(
                        "Para comparar de verdade: mesma luz, mesmo lugar, mesma pose e a câmera na mesma altura.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                    if (photos.size >= 2) {
                        CompareBanner(photos.last(), photos.first(), onClick = { startCompare() })
                    }
                }
            }
            if (photos.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    EmptyState(
                        icon = Icons.Filled.AddPhotoAlternate,
                        title = "Nenhuma foto ainda",
                        message = "Tire a primeira hoje. Daqui a algumas semanas você compara com a nova, lado a lado.",
                    )
                }
            } else {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    BracketLabel("${photos.size} ${if (photos.size == 1) "foto" else "fotos"}", modifier = Modifier.padding(top = Spacing.sm))
                }
                items(photos, key = { it.id }) { p ->
                    PhotoThumb(p, onClick = { openId = p.id })
                }
            }
        }
      }

        if (saving) {
            Box(Modifier.fillMaxSize().background(Black.copy(alpha = 0.5f)), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = BrandBlue)
            }
        }

        val open = photos.firstOrNull { it.id == openId }
        if (open != null) {
            PhotoViewer(
                photo = open,
                canCompare = photos.size >= 2,
                onClose = { openId = null },
                onCompare = { openId = null; startCompare(open.id) },
                onDeleted = { openId = null; message("Foto apagada.") },
            )
        }

        compare?.let { (a, b) ->
            val before = photos.firstOrNull { it.id == a }
            val after = photos.firstOrNull { it.id == b }
            if (before != null && after != null) {
                CompareView(
                    photos = photos,
                    before = before,
                    after = after,
                    onChange = { x, y -> compare = x.id to y.id },
                    onClose = { compare = null },
                )
            } else {
                compare = null
            }
        }

        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).safeDrawingPadding())
    }
}

@Composable
private fun CompareBanner(oldest: ProgressPhoto, newest: ProgressPhoto, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(CardBg)
            .clickable(onClick = onClick)
            .padding(Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        Icon(Icons.Filled.Compare, contentDescription = null, tint = BrandBlueLight)
        Column(Modifier.weight(1f)) {
            Text("Comparar antes e depois", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Text(summary(oldest, newest), style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
    }
}

@Composable
private fun PhotoThumb(p: ProgressPhoto, onClick: () -> Unit) {
    val img = rememberPhotoBitmap(p.id, THUMB_SIDE)
    Box(
        Modifier
            .fillMaxWidth()
            .aspectRatio(3f / 4f)
            .clip(RoundedCornerShape(12.dp))
            .background(CardHigh)
            .clickable(onClickLabel = "Abrir foto de ${p.date.format(LongDate)}", onClick = onClick),
    ) {
        if (img != null) Image(img, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        Box(
            Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Transparent, Black.copy(alpha = 0.75f))))
                .padding(horizontal = Spacing.sm, vertical = Spacing.xs),
        ) {
            Text(p.date.format(ShortDate), style = MaterialTheme.typography.labelMedium, color = TextPrimary)
        }
    }
}

/** Foto aberta em tela cheia (desenhada sobre a tela, sem Dialog: ver nota dos insets no PR 18). */
@Composable
private fun PhotoViewer(
    photo: ProgressPhoto,
    canCompare: Boolean,
    onClose: () -> Unit,
    onCompare: () -> Unit,
    onDeleted: () -> Unit,
) {
    var editingDate by remember(photo.id) { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    BackHandler { if (editingDate) editingDate = false else onClose() }
    val img = rememberPhotoBitmap(photo.id, FULL_SIDE)

    Surface(Modifier.fillMaxSize(), color = Black) {
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.xs)) {
                IconButton(onClick = onClose) { Icon(Icons.Filled.Close, contentDescription = "Fechar", tint = TextPrimary) }
                Column(Modifier.weight(1f)) {
                    Text(photo.date.format(LongDate), style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    photo.weightKg?.let {
                        Text("${BuilderLogic.formatDecimal(it)} kg", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
                IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Filled.Delete, contentDescription = "Apagar foto", tint = TextSecondary) }
            }
            if (editingDate) {
                val state = rememberDatePickerState(
                    initialSelectedDateMillis = photo.date.toEpochDay() * DAY_MS,
                    selectableDates = object : androidx.compose.material3.SelectableDates {
                        override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis <= LocalDate.now().toEpochDay() * DAY_MS
                    },
                )
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                    DatePicker(
                        state = state,
                        title = { Text("Data da foto", modifier = Modifier.padding(start = Spacing.lg, top = Spacing.md)) },
                        showModeToggle = false,
                        colors = DatePickerDefaults.colors(containerColor = Black),
                    )
                    Row(Modifier.fillMaxWidth().padding(Spacing.md), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        SecondaryButton("Cancelar", onClick = { editingDate = false }, modifier = Modifier.weight(1f))
                        PrimaryButton(
                            "Salvar data",
                            onClick = {
                                state.selectedDateMillis?.let { ms ->
                                    PhotoRepository.updateProgress(photo.copy(date = LocalDate.ofEpochDay(ms.floorDiv(DAY_MS))))
                                }
                                editingDate = false
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            } else {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    if (img != null) {
                        Image(img, contentDescription = "Foto de ${photo.date.format(LongDate)}", contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
                    } else {
                        CircularProgressIndicator(color = BrandBlue)
                    }
                }
                Row(Modifier.fillMaxWidth().padding(Spacing.md), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    SecondaryButton("Mudar data", onClick = { editingDate = true }, icon = Icons.Filled.CalendarMonth, modifier = Modifier.weight(1f))
                    if (canCompare) PrimaryButton("Comparar", onClick = onCompare, icon = Icons.Filled.Compare, modifier = Modifier.weight(1f))
                }
            }
        }
    }

    if (confirmDelete) {
        ConfirmDialog(
            title = "Apagar esta foto?",
            message = "A foto de ${photo.date.format(LongDate)} sai do app e não dá para desfazer.",
            confirmLabel = "Apagar",
            destructive = true,
            onConfirm = { PhotoRepository.deleteProgress(photo.id); onDeleted() },
            onDismiss = { confirmDelete = false },
        )
    }
}

/** Antes × depois lado a lado, com as datas para trocar cada lado. */
@Composable
private fun CompareView(
    photos: List<ProgressPhoto>,
    before: ProgressPhoto,
    after: ProgressPhoto,
    onChange: (ProgressPhoto, ProgressPhoto) -> Unit,
    onClose: () -> Unit,
) {
    BackHandler(onBack = onClose)
    // Sempre a mais antiga à esquerda.
    val (left, right) = if (before.date <= after.date) before to after else after to before
    val chronological = remember(photos) { photos.reversed() }

    Surface(Modifier.fillMaxSize(), color = Black) {
        Column(Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState())) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.xs)) {
                IconButton(onClick = onClose) { Icon(Icons.Filled.Close, contentDescription = "Fechar", tint = TextPrimary) }
                Column(Modifier.weight(1f)) {
                    Text("Antes e depois", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text(summary(left, right), style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.sm), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                CompareSide("Antes", left, Modifier.weight(1f))
                CompareSide("Depois", right, Modifier.weight(1f))
            }
            Column(Modifier.padding(vertical = Spacing.md), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                BracketLabel("Antes", modifier = Modifier.padding(horizontal = Spacing.screen))
                DateChips(chronological, selected = left.id, disabled = right.id) { onChange(it, right) }
                BracketLabel("Depois", modifier = Modifier.padding(horizontal = Spacing.screen, vertical = Spacing.xs))
                DateChips(chronological, selected = right.id, disabled = left.id) { onChange(left, it) }
            }
        }
    }
}

@Composable
private fun CompareSide(label: String, photo: ProgressPhoto, modifier: Modifier) {
    val img = rememberPhotoBitmap(photo.id, 1000)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(3f / 4f).clip(RoundedCornerShape(12.dp)).background(CardHigh),
            contentAlignment = Alignment.Center,
        ) {
            if (img != null) {
                Image(img, contentDescription = "$label: ${photo.date.format(LongDate)}", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                CircularProgressIndicator(color = BrandBlue)
            }
        }
        Text(photo.date.format(ShortDate), style = MaterialTheme.typography.titleSmall, color = TextPrimary, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        photo.weightKg?.let {
            Text("${BuilderLogic.formatDecimal(it)} kg", style = MaterialTheme.typography.bodySmall, color = TextSecondary, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun DateChips(photos: List<ProgressPhoto>, selected: String, disabled: String, onPick: (ProgressPhoto) -> Unit) {
    // Abre com a data escolhida à vista (a mais recente fica no fim da lista).
    val state = rememberLazyListState(initialFirstVisibleItemIndex = (photos.indexOfFirst { it.id == selected } - 1).coerceAtLeast(0))
    LazyRow(
        state = state,
        contentPadding = PaddingValues(horizontal = Spacing.screen),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        items(photos, key = { it.id }) { p ->
            val isSel = p.id == selected
            val off = p.id == disabled
            Text(
                p.date.format(ShortDate),
                style = MaterialTheme.typography.labelLarge,
                color = when { isSel -> Black; off -> TextSecondary.copy(alpha = 0.4f); else -> TextPrimary },
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (isSel) BrandBlue else Color.Transparent)
                    .border(1.dp, if (isSel) BrandBlue else OutlineColor, RoundedCornerShape(50))
                    .clickable(enabled = !off && !isSel) { onPick(p) }
                    .padding(horizontal = Spacing.md, vertical = Spacing.sm),
            )
        }
    }
}

/** "87 dias entre as fotos · −3,5 kg". */
internal fun summary(a: ProgressPhoto, b: ProgressPhoto): String {
    val (old, new) = if (a.date <= b.date) a to b else b to a
    val days = new.date.toEpochDay() - old.date.toEpochDay()
    val span = when (days) {
        0L -> "No mesmo dia"
        1L -> "1 dia entre as fotos"
        else -> "$days dias entre as fotos"
    }
    val ow = old.weightKg
    val nw = new.weightKg
    if (ow == null || nw == null) return span
    val diff = ((nw - ow) * 10).let { kotlin.math.round(it) / 10 }
    val weight = when {
        diff == 0.0 -> "mesmo peso"
        diff > 0 -> "+${BuilderLogic.formatDecimal(diff)} kg"
        else -> "−${BuilderLogic.formatDecimal(abs(diff))} kg"
    }
    return "$span · $weight"
}
