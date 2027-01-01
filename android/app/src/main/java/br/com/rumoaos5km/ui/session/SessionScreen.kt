@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)

package br.com.rumoaos5km.ui.session

import androidx.compose.foundation.border
import androidx.compose.ui.text.withStyle
import br.com.rumoaos5km.ui.components.BracketLabel
import br.com.rumoaos5km.ui.components.SegmentedProgress
import br.com.rumoaos5km.ui.motion.Mannequin
import br.com.rumoaos5km.ui.theme.HairlineColor
import br.com.rumoaos5km.ui.theme.PillShape
import br.com.rumoaos5km.ui.theme.sceneBackground
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.rumoaos5km.data.catalog.Exercise
import br.com.rumoaos5km.data.catalog.ExerciseCatalog
import br.com.rumoaos5km.data.catalog.Tracking
import br.com.rumoaos5km.data.model.LoggedSet
import br.com.rumoaos5km.data.model.SessionEntry
import br.com.rumoaos5km.data.model.SetType
import br.com.rumoaos5km.data.model.UserProfile
import br.com.rumoaos5km.data.model.WorkoutSession
import br.com.rumoaos5km.data.model.newId
import br.com.rumoaos5km.data.store.AppRepository
import br.com.rumoaos5km.data.store.RestState
import br.com.rumoaos5km.domain.Calories
import br.com.rumoaos5km.domain.PersonalRecord
import br.com.rumoaos5km.domain.Progression
import br.com.rumoaos5km.domain.SessionFlow
import br.com.rumoaos5km.domain.SetRef
import br.com.rumoaos5km.domain.Stats
import br.com.rumoaos5km.domain.Suggestion
import br.com.rumoaos5km.live.LiveActions
import br.com.rumoaos5km.notify.RestAlarm
import br.com.rumoaos5km.motion.library.MotionLibrary
import br.com.rumoaos5km.ui.motion.ExerciseAnimation
import br.com.rumoaos5km.ui.components.ConfirmDialog
import br.com.rumoaos5km.ui.components.EmptyState
import br.com.rumoaos5km.ui.components.NumberStepper
import br.com.rumoaos5km.ui.components.Pill
import br.com.rumoaos5km.ui.components.PrimaryButton
import br.com.rumoaos5km.ui.components.SecondaryButton
import br.com.rumoaos5km.ui.components.Tag
import br.com.rumoaos5km.ui.library.ExercisePicker
import br.com.rumoaos5km.ui.theme.Black
import br.com.rumoaos5km.ui.theme.BrandBlue
import br.com.rumoaos5km.ui.theme.BrandBlueLight
import br.com.rumoaos5km.ui.theme.CardBg
import br.com.rumoaos5km.ui.theme.CardHigh
import br.com.rumoaos5km.ui.theme.CardHighest
import br.com.rumoaos5km.ui.theme.Danger
import br.com.rumoaos5km.ui.theme.Dimens
import br.com.rumoaos5km.ui.theme.Ember
import br.com.rumoaos5km.ui.theme.EmberText
import br.com.rumoaos5km.ui.theme.Ice
import br.com.rumoaos5km.ui.theme.MidnightNavy
import br.com.rumoaos5km.ui.theme.NumberStyles
import br.com.rumoaos5km.ui.theme.Spacing
import br.com.rumoaos5km.ui.theme.Success
import br.com.rumoaos5km.ui.theme.TextPrimary
import br.com.rumoaos5km.ui.theme.TextSecondary
import br.com.rumoaos5km.ui.theme.TextTertiary
import br.com.rumoaos5km.ui.theme.Warning
import br.com.rumoaos5km.ui.theme.onFill
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val PICK_ADD = "add"
private const val PICK_SWAP = "swap:"

/** Treino ao vivo (o treino ativo em AppRepository.active). */
@Composable
fun SessionScreen(onMinimize: () -> Unit, onFinished: (sessionId: String) -> Unit, onDiscarded: () -> Unit, onOpenExercise: (id: String) -> Unit) {
    val active by AppRepository.active.collectAsStateWithLifecycle()
    val rest by AppRepository.rest.collectAsStateWithLifecycle()
    val profile by AppRepository.profile.collectAsStateWithLifecycle()
    val sessions by AppRepository.sessions.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val view = LocalView.current
    val haptic = LocalHapticFeedback.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // "add" = adicionar exercícios; "swap:<entryId>" = trocar por outro da biblioteca.
    var picker by rememberSaveable { mutableStateOf<String?>(null) }
    var swapFor by rememberSaveable { mutableStateOf<String?>(null) }
    var notesFor by rememberSaveable { mutableStateOf<String?>(null) }
    var removeFor by rememberSaveable { mutableStateOf<String?>(null) }
    var editing by remember { mutableStateOf<SetRef?>(null) }
    var lastDone by remember { mutableStateOf<SetRef?>(null) }
    var showFinish by rememberSaveable { mutableStateOf(false) }
    var showDiscard by rememberSaveable { mutableStateOf(false) }
    var showSessionNotes by rememberSaveable { mutableStateOf(false) }
    var closing by remember { mutableStateOf(false) }
    var dismissedSuggestions by remember { mutableStateOf(setOf<String>()) }
    // true = o editor foi aberto por "Concluir" com valores vazios: salvar também marca a série feita.
    var editingCompletes by remember { mutableStateOf(false) }
    val setTimer by SetTimerStore.timer.collectAsStateWithLifecycle()

    // Back do sistema = minimizar (o treino continua). Com o seletor aberto, fecha o seletor.
    BackHandler(enabled = picker == null) { onMinimize() }
    BackHandler(enabled = picker != null) { picker = null }

    // Tela sempre ligada durante o treino (respeita a preferência do Perfil).
    val keepOn = profile.keepScreenOn
    DisposableEffect(keepOn, view) {
        val window = view.context.findActivity()?.window
        if (keepOn) window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }

    // Ao abrir a tela, o aviso "Descanso acabou" já cumpriu o papel.
    LaunchedEffect(Unit) { RestAlarm.clearEnd(context) }

    /** Aviso de fim (descanso ou cronômetro) com o app na tela: háptico + vibração e som conforme o Perfil. */
    fun alertEnd() {
        RestAlarm.cancel(context)
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        val p = AppRepository.profile.value
        if (p.restAlertVibrate) RestAlarm.vibrate(context)
        if (p.restAlertSound) RestAlarm.playSound(context)
    }

    fun isResumed() = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)

    fun complete(ref: SetRef, done: Boolean) {
        if (!LiveActions.complete(context, ref, done) || !done) return
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        lastDone = ref
    }

    fun adjustRest(delta: Int) = LiveActions.adjustRest(context, delta)

    fun skipRest() = LiveActions.skipRest(context)

    // ---- Cronômetro das séries por tempo ----

    /** Agenda o aviso do fim do cronômetro (tela bloqueada / app minimizado). */
    fun scheduleTimerAlarm(t: SetTimer) {
        val ends = t.endsAt ?: return
        val cur = AppRepository.active.value?.entries.orEmpty()
        val name = cur.firstOrNull { it.id == t.entryId }?.let { exerciseName(it.exerciseId) } ?: "Série por tempo"
        RestAlarm.schedule(
            context, ends,
            title = "$name · série ${t.setIndex + 1}",
            next = "Toque para voltar ao treino",
            endTitle = "Tempo concluído",
            endText = "$name · série ${t.setIndex + 1} feita",
        )
    }

    /** Termina o cronômetro: grava o tempo real em `seconds` e marca a série como feita. */
    fun finishTimer(t: SetTimer, seconds: Int) {
        SetTimerStore.clear()
        RestAlarm.cancel(context)
        val cur = AppRepository.active.value ?: return
        val i = cur.entries.indexOfFirst { it.id == t.entryId }
        if (i < 0 || t.setIndex !in cur.entries[i].sets.indices) return
        val ref = SetRef(i, t.setIndex)
        AppRepository.updateActive { s ->
            s.copy(entries = SessionFlow.updateSet(s.entries, ref) { it.copy(seconds = seconds.coerceAtLeast(1)) })
        }
        complete(ref, true)
    }

    /** ▶ numa série por tempo: começa o cronômetro (ou pausa/continua, se já é o dessa série). */
    fun startTimer(ref: SetRef) {
        val cur = AppRepository.active.value ?: return
        val e = cur.entries.getOrNull(ref.entry) ?: return
        val secs = e.sets.getOrNull(ref.set)?.seconds ?: return
        if (secs <= 0) return
        val existing = SetTimerStore.timer.value
        if (existing != null && existing.entryId == e.id && existing.setIndex == ref.set) {
            if (existing.running) { SetTimerStore.pause(); RestAlarm.cancel(context) }
            else { SetTimerStore.resume(); SetTimerStore.timer.value?.let { scheduleTimerAlarm(it) } }
            return
        }
        // Começar a série encerra o descanso.
        AppRepository.skipRest()
        RestAlarm.cancel(context)
        RestAlarm.clearEnd(context)
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        SetTimerStore.start(e.id, ref.set, secs)
        SetTimerStore.timer.value?.let { scheduleTimerAlarm(it) }
    }

    fun pauseOrResumeTimer() {
        val t = SetTimerStore.timer.value ?: return
        if (t.running) {
            SetTimerStore.pause()
            RestAlarm.cancel(context)
        } else {
            SetTimerStore.resume()
            SetTimerStore.timer.value?.let { scheduleTimerAlarm(it) }
        }
    }

    fun cancelTimer() {
        SetTimerStore.clear()
        RestAlarm.cancel(context)
    }

    // Fim do descanso com o app aberto: o próprio app avisa e cancela o alarme (sem notificação duplicada).
    LaunchedEffect(rest.endsAt) {
        val end = rest.endsAt ?: return@LaunchedEffect
        val wait = Duration.between(Instant.now(), end).toMillis() - 250L
        if (wait > 0) delay(wait)
        if (AppRepository.rest.value.endsAt != end) return@LaunchedEffect
        // Descanso que já tinha acabado (ex.: a pessoa reabriu o treino depois): o alarme já avisou;
        // só limpa, sem vibrar de novo.
        val late = Duration.between(end, Instant.now()).toMillis() > 1_500L
        if (!late && isResumed()) alertEnd()
        AppRepository.skipRest()
    }

    // Fim do cronômetro da série por tempo: avisa (se na tela e na hora) e marca a série feita.
    LaunchedEffect(setTimer) {
        val t = setTimer ?: return@LaunchedEffect
        val end = t.endsAt ?: return@LaunchedEffect
        val wait = Duration.between(Instant.now(), end).toMillis()
        if (wait > 0) delay(wait)
        if (SetTimerStore.timer.value != t) return@LaunchedEffect
        val late = Duration.between(end, Instant.now()).toMillis() > 1_500L
        if (!late && isResumed()) alertEnd()
        finishTimer(t, t.totalSec)
    }

    val session = active
    if (session == null || closing) {
        if (!closing) {
            Column(Modifier.fillMaxSize().background(Black)) {
                EmptyState(
                    icon = Icons.Filled.Check,
                    title = "Nenhum treino em andamento",
                    message = "Inicie um treino pela aba Início ou Treinos.",
                    actionLabel = "Voltar",
                    onAction = onMinimize,
                )
            }
        }
        return
    }

    // Seletor de exercícios em tela cheia (feito pelo Time Biblioteca).
    val pick = picker
    if (pick != null) {
        ExercisePicker(
            onDone = { ids ->
                picker = null
                val chosen = ids.firstOrNull()
                if (pick == PICK_ADD) {
                    addExercises(ids, profile)
                } else if (pick.startsWith(PICK_SWAP) && chosen != null) {
                    swapExercise(pick.removePrefix(PICK_SWAP), chosen)
                }
            },
            onCancel = { picker = null },
            title = if (pick == PICK_ADD) "Adicionar exercícios" else "Trocar exercício",
            singleSelect = pick != PICK_ADD,
        )
        return
    }

    val entries = session.entries
    val next = SessionFlow.nextPending(entries, lastDone)
    val (doneCount, totalCount) = SessionFlow.progress(entries)

    // Recordes ao vivo: avisa só os novos (os que já existiam ao abrir a tela não repetem).
    val records = remember(session, sessions) { Stats.records(session, sessions) }
    var seenRecords by remember { mutableStateOf<Set<String>?>(null) }
    var banner by remember { mutableStateOf<PersonalRecord?>(null) }
    val recordKeys = records.map { "${it.exerciseId}|${it.kind.name}|${it.value}" }.toSet()
    LaunchedEffect(recordKeys) {
        val seen = seenRecords
        seenRecords = (seen ?: emptySet()) + recordKeys
        if (seen == null) return@LaunchedEffect
        val fresh = records.filter { "${it.exerciseId}|${it.kind.name}|${it.value}" !in seen }
        if (fresh.isNotEmpty()) {
            banner = fresh.firstOrNull { it.kind == PersonalRecord.Kind.CARGA } ?: fresh.first()
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }
    LaunchedEffect(banner) {
        if (banner != null) {
            delay(5_000)
            banner = null
        }
    }

    // Leva a lista até o exercício atual quando ele muda.
    val listState = rememberLazyListState()
    val currentEntry = next?.entry
    LaunchedEffect(currentEntry) {
        if (currentEntry != null && currentEntry in entries.indices) {
            runCatching { listState.animateScrollToItem(currentEntry) }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Black),
    ) {
        SessionTopBar(
            session = session,
            profile = profile,
            onMinimize = onMinimize,
            onFinish = { showFinish = true },
            onAddExercise = { picker = PICK_ADD },
            onNotes = { showSessionNotes = true },
            onDiscard = { showDiscard = true },
        )
        SessionHero(session, doneCount, totalCount)

        AnimatedVisibility(
            visible = banner != null,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            val r = banner
            if (r != null) RecordBanner(r, onClose = { banner = null })
        }

        Box(Modifier.weight(1f)) {
            if (entries.isEmpty()) {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                    EmptyState(
                        icon = Icons.Filled.Add,
                        title = "Comece adicionando um exercício",
                        message = "Registre as séries conforme for treinando.",
                        actionLabel = "Adicionar exercício",
                        onAction = { picker = PICK_ADD },
                        actionIcon = Icons.Filled.Add,
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = Spacing.screen, vertical = Spacing.md),
                    verticalArrangement = Arrangement.spacedBy(Spacing.list),
                ) {
                    itemsIndexed(entries, key = { _, e -> e.id }) { index, entry ->
                        val isCurrent = next?.entry == index
                        val nextSetHere = if (isCurrent) next?.set else null
                        val suggestion = if (nextSetHere != null) suggestionFor(entry, nextSetHere, profile) else null
                        val sugKey = "${entry.id}-$nextSetHere"
                        EntryCard(
                            entry = entry,
                            entries = entries,
                            index = index,
                            current = isCurrent,
                            suggestion = suggestion?.takeIf { sugKey !in dismissedSuggestions },
                            onApplySuggestion = { s ->
                                val setIdx = nextSetHere ?: return@EntryCard
                                AppRepository.updateActive { cur ->
                                    val i = cur.entries.indexOfFirst { it.id == entry.id }
                                    if (i < 0) cur else cur.copy(entries = SessionFlow.updateSet(cur.entries, SetRef(i, setIdx)) { set ->
                                        set.copy(
                                            reps = s.reps ?: set.reps,
                                            weightKg = s.weightKg ?: set.weightKg,
                                            seconds = s.seconds ?: set.seconds,
                                        )
                                    })
                                }
                                dismissedSuggestions = dismissedSuggestions + sugKey
                            },
                            onDismissSuggestion = { dismissedSuggestions = dismissedSuggestions + sugKey },
                            timer = setTimer?.takeIf { it.entryId == entry.id },
                            onToggle = { setIdx, done ->
                                val s = entry.sets.getOrNull(setIdx)
                                if (done && s != null && missingRequired(s, trackingOf(entry.exerciseId))) {
                                    // Sem kg/reps/tempo: abre o editor; salvar já conclui a série.
                                    editingCompletes = true
                                    editing = SetRef(index, setIdx)
                                } else {
                                    complete(SetRef(index, setIdx), done)
                                }
                            },
                            onStartTimer = { setIdx -> startTimer(SetRef(index, setIdx)) },
                            onEditSet = { setIdx ->
                                editingCompletes = false
                                editing = SetRef(index, setIdx)
                            },
                            onAddSet = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                AppRepository.updateActive { cur ->
                                    val i = cur.entries.indexOfFirst { it.id == entry.id }
                                    if (i < 0) cur else cur.copy(entries = SessionFlow.addSet(cur.entries, i))
                                }
                            },
                            onHowTo = { onOpenExercise(entry.exerciseId) },
                            onSwap = { swapFor = entry.id },
                            onNotes = { notesFor = entry.id },
                            onRemove = { removeFor = entry.id },
                        )
                    }
                    item(key = "rodape") {
                        SecondaryButton(
                            text = "Adicionar exercício",
                            onClick = { picker = PICK_ADD },
                            icon = Icons.Filled.Add,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }

        // Rodapé fixo: descanso grande ou "Concluir série" / "Finalizar treino".
        val restEnds = rest.endsAt
        val timerNow = setTimer
        Column(Modifier.fillMaxWidth().background(Black)) {
            if (timerNow != null) {
                val timerEntry = entries.firstOrNull { it.id == timerNow.entryId }
                SetTimerPanel(
                    timer = timerNow,
                    title = timerEntry?.let { "${exerciseName(it.exerciseId)} · série ${timerNow.setIndex + 1}" } ?: "Série por tempo",
                    onPauseResume = { pauseOrResumeTimer() },
                    onFinishNow = { finishTimer(timerNow, timerNow.elapsedSec()) },
                    onCancel = { cancelTimer() },
                )
            } else if (restEnds != null) {
                RestPanel(
                    rest = rest,
                    nextText = describeRef(entries, next),
                    onMinus = { adjustRest(-15) },
                    onPlus = { adjustRest(15) },
                    onSkip = { skipRest() },
                )
            } else if (entries.isNotEmpty()) {
                Column(Modifier.padding(horizontal = Spacing.screen, vertical = Spacing.md)) {
                    val nextText = describeRef(entries, next)
                    if (nextText != null) {
                        Text(
                            "Próxima: $nextText",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(bottom = Spacing.sm),
                        )
                    }
                    val nextEntry = next?.let { entries.getOrNull(it.entry) }
                    val nextSet = next?.let { nextEntry?.sets?.getOrNull(it.set) }
                    val nextTracking = nextEntry?.let { trackingOf(it.exerciseId) } ?: Tracking.REPS_PESO
                    val nextSecs = nextSet?.seconds?.takeIf { isTimed(nextTracking) && it > 0 }
                    if (next != null && nextSecs != null) {
                        PrimaryButton(
                            text = "Iniciar ${SessionFlow.clock(nextSecs.toLong())}",
                            onClick = { startTimer(next) },
                            icon = Icons.Filled.PlayArrow,
                            hero = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else if (next != null) {
                        PrimaryButton(
                            text = buildString {
                                append("Concluir série ${next.set + 1}")
                                val hint = nextSet?.let { shortSet(it, nextTracking) }
                                if (!hint.isNullOrBlank() && hint != "—") append(" · $hint")
                            },
                            onClick = {
                                if (nextSet != null && missingRequired(nextSet, nextTracking)) {
                                    editingCompletes = true
                                    editing = next
                                } else {
                                    complete(next, true)
                                }
                            },
                            icon = Icons.Filled.Check,
                            hero = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        PrimaryButton(
                            text = "Finalizar treino",
                            onClick = { showFinish = true },
                            icon = Icons.Filled.EmojiEvents,
                            hero = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }

    // ---------------- Folhas e diálogos ----------------

    val edit = editing
    if (edit != null) {
        val entry = entries.getOrNull(edit.entry)
        val set = entry?.sets?.getOrNull(edit.set)
        if (entry == null || set == null) {
            LaunchedEffect(edit) { editing = null }
        } else {
            SetEditorSheet(
                entry = entry,
                setIndex = edit.set,
                set = set,
                stepKg = profile.weightStepKg,
                saveLabel = if (editingCompletes && !set.done) "Salvar e concluir" else "Salvar",
                onDismiss = { editing = null; editingCompletes = false },
                onSave = { updated ->
                    AppRepository.updateActive { cur ->
                        val i = cur.entries.indexOfFirst { it.id == entry.id }
                        if (i < 0) cur else cur.copy(entries = SessionFlow.updateSet(cur.entries, SetRef(i, edit.set)) { updated })
                    }
                    val completeNow = editingCompletes && !set.done
                    editing = null
                    editingCompletes = false
                    if (completeNow) {
                        val i = AppRepository.active.value?.entries?.indexOfFirst { it.id == entry.id } ?: -1
                        if (i >= 0) complete(SetRef(i, edit.set), true)
                    }
                },
                onRemove = {
                    if (setTimer?.entryId == entry.id) cancelTimer()
                    AppRepository.updateActive { cur ->
                        val i = cur.entries.indexOfFirst { it.id == entry.id }
                        if (i < 0) cur else cur.copy(entries = SessionFlow.removeSet(cur.entries, SetRef(i, edit.set)))
                    }
                    lastDone = null
                    editing = null
                },
            )
        }
    }

    val swapId = swapFor
    if (swapId != null) {
        val entry = entries.firstOrNull { it.id == swapId }
        if (entry == null) {
            LaunchedEffect(swapId) { swapFor = null }
        } else {
            SwapSheet(
                entry = entry,
                profile = profile,
                onPick = { newExerciseId ->
                    swapExercise(swapId, newExerciseId)
                    swapFor = null
                },
                onSearch = {
                    swapFor = null
                    picker = PICK_SWAP + swapId
                },
                onDismiss = { swapFor = null },
            )
        }
    }

    val notesId = notesFor
    if (notesId != null) {
        val entry = entries.firstOrNull { it.id == notesId }
        if (entry == null) {
            LaunchedEffect(notesId) { notesFor = null }
        } else {
            NotesDialog(
                title = "Notas · ${exerciseName(entry.exerciseId)}",
                initial = entry.notes,
                placeholder = "Ex.: banco na posição 4, pegada fechada",
                onDismiss = { notesFor = null },
                onSave = { text ->
                    AppRepository.updateActive { cur ->
                        cur.copy(entries = cur.entries.map { if (it.id == notesId) it.copy(notes = text.trim()) else it })
                    }
                    notesFor = null
                },
            )
        }
    }

    if (showSessionNotes) {
        NotesDialog(
            title = "Notas do treino",
            initial = session.notes,
            placeholder = "Como foi o treino hoje?",
            onDismiss = { showSessionNotes = false },
            onSave = { text ->
                AppRepository.updateActive { it.copy(notes = text.trim()) }
                showSessionNotes = false
            },
        )
    }

    val removeId = removeFor
    if (removeId != null) {
        val entry = entries.firstOrNull { it.id == removeId }
        ConfirmDialog(
            title = "Remover exercício?",
            message = "${entry?.let { exerciseName(it.exerciseId) } ?: "Este exercício"} sai deste treino, com as séries registradas nele.",
            confirmLabel = "Remover",
            destructive = true,
            icon = Icons.Filled.Delete,
            onConfirm = {
                if (setTimer?.entryId == removeId) cancelTimer()
                AppRepository.updateActive { cur -> cur.copy(entries = cur.entries.filterNot { it.id == removeId }) }
                lastDone = null
            },
            onDismiss = { removeFor = null },
        )
    }

    if (showDiscard) {
        ConfirmDialog(
            title = "Descartar treino?",
            message = "As séries deste treino não serão salvas no histórico.",
            confirmLabel = "Descartar",
            destructive = true,
            icon = Icons.Filled.Delete,
            onConfirm = {
                closing = true
                SetTimerStore.clear()
                RestAlarm.cancel(context)
                RestAlarm.clearEnd(context)
                AppRepository.discardActive()
                onDiscarded()
            },
            onDismiss = { showDiscard = false },
        )
    }

    if (showFinish) {
        FinishDialog(
            session = session,
            doneCount = doneCount,
            pendingCount = totalCount - doneCount,
            onDismiss = { showFinish = false },
            onConfirm = { feeling, notes, endAt ->
                showFinish = false
                closing = true
                SetTimerStore.clear()
                RestAlarm.cancel(context)
                RestAlarm.clearEnd(context)
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                val saved = AppRepository.finishActive(notes = notes, feeling = feeling, endAt = endAt)
                if (saved == null) {
                    Toast.makeText(context, "Nenhuma série feita — treino descartado", Toast.LENGTH_LONG).show()
                    onDiscarded()
                } else {
                    onFinished(saved.id)
                }
            },
        )
    }
}

// ---------------------------------------------------------------- Ações (sem Compose)

private fun addExercises(ids: List<String>, profile: UserProfile) {
    if (ids.isEmpty()) return
    val newEntries = ids.map { id ->
        val ex = ExerciseCatalog.byId(id)
        val restSec = ex?.let { br.com.rumoaos5km.ui.builder.BuilderLogic.initialRestSec(it, profile.defaultRestSec) } ?: profile.defaultRestSec
        SessionFlow.newEntry(
            exerciseId = id,
            planned = ex?.let { Progression.defaultSets(it) }.orEmpty(),
            restSec = restSec,
            last = AppRepository.lastSetsFor(id),
        )
    }
    AppRepository.updateActive { it.copy(entries = it.entries + newEntries) }
}

private fun swapExercise(entryId: String, newExerciseId: String) {
    AppRepository.updateActive { cur ->
        val i = cur.entries.indexOfFirst { it.id == entryId }
        if (i < 0) cur
        else cur.copy(entries = SessionFlow.swapExercise(cur.entries, i, newExerciseId, AppRepository.lastSetsFor(newExerciseId)) { newId() })
    }
}

/** Séries registradas por tempo (prancha, alongamento, cardio) ganham cronômetro. */
private fun isTimed(tracking: Tracking): Boolean = tracking == Tracking.TEMPO || tracking == Tracking.DISTANCIA_TEMPO

/** true se falta o valor principal da série (concluir assim gravaria uma série vazia). */
private fun missingRequired(set: LoggedSet, tracking: Tracking): Boolean = when (tracking) {
    Tracking.REPS_PESO -> set.reps == null || set.weightKg == null
    Tracking.REPS -> set.reps == null
    Tracking.TEMPO -> set.seconds == null
    Tracking.DISTANCIA_TEMPO -> set.seconds == null && set.distanceM == null
    else -> false
}

/** Sugestão de progressão para a série [setIndex] (só séries de trabalho), ou null se nada mudaria. */
private fun suggestionFor(entry: SessionEntry, setIndex: Int, profile: UserProfile): Suggestion? {
    val ex = ExerciseCatalog.byId(entry.exerciseId) ?: return null
    val set = entry.sets.getOrNull(setIndex) ?: return null
    if (set.done || set.type == SetType.AQUECIMENTO || set.type == SetType.DROP) return null
    val last = AppRepository.lastSetsFor(entry.exerciseId) ?: return null
    val s = runCatching {
        Progression.suggest(ex, entry.planned.getOrNull(setIndex), last, SessionFlow.workIndex(entry, setIndex), profile.weightStepKg)
    }.getOrNull() ?: return null
    val changes = (s.reps != null && s.reps != set.reps) ||
        (s.weightKg != null && s.weightKg != set.weightKg) ||
        (s.seconds != null && s.seconds != set.seconds)
    return if (changes) s else null
}

// ---------------------------------------------------------------- Topo

@Composable
private fun SessionTopBar(
    session: WorkoutSession,
    profile: UserProfile,
    onMinimize: () -> Unit,
    onFinish: () -> Unit,
    onAddExercise: () -> Unit,
    onNotes: () -> Unit,
    onDiscard: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .padding(horizontal = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onMinimize) {
            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Minimizar treino")
        }
        Column(Modifier.weight(1f).padding(horizontal = Spacing.xs)) {
            Text(
                session.name,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() },
            )
            SessionKcal(session, profile)
        }
        TextButton(onClick = onFinish, modifier = Modifier.heightIn(min = Dimens.touch)) {
            Text("Finalizar", color = BrandBlueLight, style = MaterialTheme.typography.labelLarge)
        }
        Box {
            IconButton(onClick = { menu = true }) {
                Icon(Icons.Filled.MoreVert, contentDescription = "Mais opções")
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(
                    text = { Text("Adicionar exercício") },
                    leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    onClick = { menu = false; onAddExercise() },
                )
                DropdownMenuItem(
                    text = { Text("Notas do treino") },
                    leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                    onClick = { menu = false; onNotes() },
                )
                DropdownMenuItem(
                    text = { Text("Descartar treino", color = Danger) },
                    leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null, tint = Danger) },
                    onClick = { menu = false; onDiscard() },
                )
            }
        }
    }
}

/** Calorias parciais (em faixa), no subtítulo do topo. */
@Composable
private fun SessionKcal(session: WorkoutSession, profile: UserProfile) {
    val now = rememberNow(15_000L)
    val kcal = remember(session, profile, now.epochSecond / 15) {
        Calories.formatRange(runCatching { Calories.estimate(session, profile, now) }.getOrDefault(0.0))
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(Ember))
        Text(
            if (kcal != "—") "Ao vivo · $kcal (estimativa)" else "Ao vivo",
            style = MaterialTheme.typography.bodySmall,
            color = EmberText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Tempo do treino bem grande e as séries em segmentos. Só o relógio recompõe a cada segundo. */
@Composable
private fun SessionHero(session: WorkoutSession, done: Int, total: Int) {
    Column(Modifier.fillMaxWidth().padding(horizontal = Spacing.screen).padding(bottom = Spacing.md)) {
        Row(verticalAlignment = Alignment.Bottom) {
            SessionBigClock(session, Modifier.weight(1f))
            BracketLabel("Tempo de treino", modifier = Modifier.padding(bottom = 10.dp))
        }
        SegmentedProgress(
            done = done,
            total = total.coerceAtLeast(1),
            label = "séries",
            modifier = Modifier
                .padding(top = Spacing.sm)
                .semantics(mergeDescendants = true) { contentDescription = "$done de $total séries concluídas" },
        )
    }
}

@Composable
private fun SessionBigClock(session: WorkoutSession, modifier: Modifier = Modifier) {
    val now = rememberNow(1_000L)
    val elapsed = SessionFlow.clock(Duration.between(session.start, now).seconds)
    Text(
        elapsed,
        style = NumberStyles.Hero,
        color = TextPrimary,
        maxLines = 1,
        modifier = modifier.semantics { contentDescription = "Tempo de treino $elapsed" },
    )
}

@Composable
private fun RecordBanner(record: PersonalRecord, onClose: () -> Unit) {
    val text = "Novo recorde! ${exerciseName(record.exerciseId)} · ${record.kind.label}: ${recordValue(record)}"
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.screen, vertical = Spacing.sm)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.tertiary)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }
            .padding(start = Spacing.md, top = Spacing.xs, bottom = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = MaterialTheme.colorScheme.onTertiary)
        Text(
            text,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onTertiary,
            modifier = Modifier.weight(1f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        IconButton(onClick = onClose) {
            Icon(Icons.Filled.Close, contentDescription = "Fechar aviso de recorde", tint = MaterialTheme.colorScheme.onTertiary)
        }
    }
}

// ---------------------------------------------------------------- Exercício e séries

@Composable
private fun EntryCard(
    entry: SessionEntry,
    entries: List<SessionEntry>,
    index: Int,
    current: Boolean,
    suggestion: Suggestion?,
    onApplySuggestion: (Suggestion) -> Unit,
    onDismissSuggestion: () -> Unit,
    timer: SetTimer?,
    onToggle: (setIndex: Int, done: Boolean) -> Unit,
    onStartTimer: (setIndex: Int) -> Unit,
    onEditSet: (setIndex: Int) -> Unit,
    onAddSet: () -> Unit,
    onHowTo: () -> Unit,
    onSwap: () -> Unit,
    onNotes: () -> Unit,
    onRemove: () -> Unit,
) {
    val ex = ExerciseCatalog.byId(entry.exerciseId)
    val tracking = ex?.tracking ?: Tracking.REPS_PESO
    val last = remember(entry.exerciseId) { AppRepository.lastSetsFor(entry.exerciseId) }
    val block = SessionFlow.blockOf(entries, index)
    val inSuperset = block.last > block.first
    val container = if (current) MidnightNavy else CardBg
    var menu by remember { mutableStateOf(false) }
    var showMotion by remember { mutableStateOf(false) }
    val hasMotion = remember(entry.exerciseId) { MotionLibrary.has(entry.exerciseId) }

    if (showMotion && ex != null) {
        MotionSheet(ex, onDismiss = { showMotion = false })
    }

    Row(
        Modifier
            .fillMaxWidth()
            .then(
                if (current) {
                    Modifier.sceneBackground(shape = MaterialTheme.shapes.large, glowX = 0.5f, glowY = 0.12f, glowAlpha = 0.22f)
                } else {
                    Modifier.clip(MaterialTheme.shapes.medium).background(container)
                },
            )
            .drawBehind {
                // Barra do bi-set (cor + texto "Bi-set" no cabeçalho: a cor não é a única pista).
                if (inSuperset) drawRect(color = Ice, size = Size(4.dp.toPx(), size.height))
            },
    ) {
        Column(Modifier.weight(1f).padding(start = if (inSuperset) 4.dp else 0.dp).padding(vertical = Spacing.md)) {
            if (current && ex != null && hasMotion) {
                // O exercício da vez em cena: o boneco mostra o movimento enquanto a pessoa treina.
                Mannequin(
                    ex,
                    Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clickable(onClickLabel = "Ver o movimento em tela cheia") { showMotion = true },
                )
            }
            Row(
                Modifier.fillMaxWidth().padding(start = Spacing.md, end = Spacing.xs),
                verticalAlignment = Alignment.Top,
            ) {
                Column(Modifier.weight(1f).padding(top = Spacing.xs)) {
                    Text(
                        ex?.name ?: "Exercício removido",
                        style = if (current) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.semantics { heading() },
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                        modifier = Modifier.padding(top = Spacing.xs),
                    ) {
                        if (inSuperset) {
                            val size = block.last - block.first + 1
                            val letter = ('A' + (index - block.first)).toString()
                            Tag(if (size == 2) "Bi-set · $letter" else "Tri-set · $letter", color = Ice)
                        }
                        ex?.primary?.take(2)?.forEach { Tag(it.label, color = TextSecondary) }
                        if (entry.restSec > 0) Tag("Descanso ${SessionFlow.clock(entry.restSec.toLong())}", color = TextSecondary)
                    }
                }
                if (ex != null && hasMotion) {
                    IconButton(onClick = { showMotion = true }) {
                        Icon(Icons.Filled.PlayCircle, contentDescription = "Ver o movimento", tint = BrandBlueLight)
                    }
                }
                Box {
                    IconButton(onClick = { menu = true }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "Opções de ${ex?.name ?: "exercício"}")
                    }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        if (ex != null) {
                            DropdownMenuItem(
                                text = { Text("Como fazer") },
                                leadingIcon = { Icon(Icons.Outlined.Info, contentDescription = null) },
                                onClick = { menu = false; onHowTo() },
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Trocar exercício") },
                            leadingIcon = { Icon(Icons.Filled.SwapHoriz, contentDescription = null) },
                            onClick = { menu = false; onSwap() },
                        )
                        DropdownMenuItem(
                            text = { Text("Notas") },
                            leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                            onClick = { menu = false; onNotes() },
                        )
                        DropdownMenuItem(
                            text = { Text("Remover exercício", color = Danger) },
                            leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null, tint = Danger) },
                            onClick = { menu = false; onRemove() },
                        )
                    }
                }
            }

            if (entry.notes.isNotBlank()) {
                Text(
                    entry.notes,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    modifier = Modifier
                        .padding(horizontal = Spacing.md, vertical = Spacing.xs)
                        .clickable(onClickLabel = "Editar notas", onClick = onNotes),
                )
            }

            // Ações rápidas visíveis no exercício atual (trocar = "aparelho ocupado").
            if (current) {
                Row(
                    Modifier.padding(horizontal = Spacing.sm),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                ) {
                    if (ex != null) {
                        TextButton(onClick = onHowTo, modifier = Modifier.heightIn(min = Dimens.touch)) {
                            Icon(Icons.Outlined.Info, contentDescription = null, tint = BrandBlueLight, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(Spacing.xs))
                            Text("Como fazer", color = BrandBlueLight)
                        }
                    }
                    TextButton(onClick = onSwap, modifier = Modifier.heightIn(min = Dimens.touch)) {
                        Icon(Icons.Filled.SwapHoriz, contentDescription = null, tint = BrandBlueLight, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(Spacing.xs))
                        Text("Trocar", color = BrandBlueLight)
                    }
                }
            }

            if (suggestion != null) {
                ProgressionHint(suggestion, onApply = { onApplySuggestion(suggestion) }, onDismiss = onDismissSuggestion)
            }

            // Cabeçalho da tabela de séries.
            if (entry.sets.isNotEmpty()) {
                SetHeader(tracking)
            }
            entry.sets.forEachIndexed { i, set ->
                SetRow(
                    entry = entry,
                    index = i,
                    set = set,
                    tracking = tracking,
                    previous = SessionFlow.previousFor(entry, i, last),
                    timed = isTimed(tracking) && (set.seconds ?: 0) > 0,
                    timerHere = timer?.setIndex == i,
                    onToggle = { onToggle(i, !set.done) },
                    onStartTimer = { onStartTimer(i) },
                    onEdit = { onEditSet(i) },
                )
            }
            TextButton(
                onClick = onAddSet,
                modifier = Modifier.padding(start = Spacing.sm, top = Spacing.xs).heightIn(min = Dimens.touch),
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, tint = BrandBlueLight, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(Spacing.xs))
                Text("Adicionar série", color = BrandBlueLight)
            }
        }
    }
}

/** Animação do exercício por cima do treino, sem sair da sessão. */
@Composable
private fun MotionSheet(ex: Exercise, onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = CardBg) {
        Column(Modifier.padding(horizontal = Spacing.screen).padding(bottom = Spacing.lg)) {
            Text(
                ex.name,
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
                modifier = Modifier.padding(bottom = Spacing.md).semantics { heading() },
            )
            ExerciseAnimation(ex)
        }
    }
}

private val BadgeWidth = 32.dp
private val CheckSize = 64.dp

/** Rótulos das colunas conforme o tipo de registro do exercício. */
private fun columnsFor(tracking: Tracking): List<String> = when (tracking) {
    Tracking.REPS -> listOf("Reps")
    Tracking.TEMPO -> listOf("Tempo")
    Tracking.DISTANCIA_TEMPO -> listOf("Metros", "Tempo")
    else -> listOf("Kg", "Reps")
}

private fun cellValues(set: LoggedSet, tracking: Tracking): List<String> {
    fun reps() = set.reps?.toString() ?: "—"
    fun secs() = set.seconds?.let { SessionFlow.clock(it.toLong()) } ?: "—"
    return when (tracking) {
        Tracking.REPS -> listOf(reps())
        Tracking.TEMPO -> listOf(secs())
        Tracking.DISTANCIA_TEMPO -> listOf(set.distanceM?.toString() ?: "—", secs())
        else -> listOf(set.weightKg?.let { Stats.formatKg(it) } ?: "—", reps())
    }
}

@Composable
private fun SetHeader(tracking: Tracking) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = Spacing.sm, end = Spacing.sm, top = Spacing.sm, bottom = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        val style = MaterialTheme.typography.labelMedium
        Text("#", style = style, color = TextSecondary, modifier = Modifier.width(BadgeWidth), textAlign = TextAlign.Center, maxLines = 1)
        Text("Anterior", style = style, color = TextSecondary, modifier = Modifier.weight(0.9f), maxLines = 1)
        columnsFor(tracking).forEach {
            Text(it, style = style, color = TextSecondary, modifier = Modifier.weight(1f), textAlign = TextAlign.Center, maxLines = 1)
        }
        Spacer(Modifier.width(CheckSize))
    }
}

@Composable
private fun SetRow(
    entry: SessionEntry,
    index: Int,
    set: LoggedSet,
    tracking: Tracking,
    previous: LoggedSet?,
    timed: Boolean,
    timerHere: Boolean,
    onToggle: () -> Unit,
    onStartTimer: () -> Unit,
    onEdit: () -> Unit,
) {
    val rowBg by animateColorAsState(if (set.done) Success.copy(alpha = 0.15f) else Color.Transparent, label = "linhaSerie")
    val checkBg by animateColorAsState(if (set.done) Success else CardHighest, label = "checkSerie")
    val badge = setBadge(entry, index)
    val badgeColor = when (set.type) {
        SetType.AQUECIMENTO -> Warning
        SetType.NORMAL -> TextPrimary
        else -> BrandBlueLight
    }
    val label = if (set.type == SetType.NORMAL) "Série $badge" else "${set.type.label} (série ${index + 1})"
    Row(
        Modifier
            .fillMaxWidth()
            .background(rowBg)
            .padding(horizontal = Spacing.sm, vertical = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        Text(
            badge,
            style = MaterialTheme.typography.titleMedium,
            color = badgeColor,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(BadgeWidth).semantics { contentDescription = label },
        )
        Text(
            shortSet(previous, tracking),
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(0.9f)
                .semantics { contentDescription = "Anterior: ${previous?.let { describeSet(it, tracking) } ?: "sem registro"}" },
        )
        val columns = columnsFor(tracking)
        cellValues(set, tracking).forEachIndexed { c, value ->
            Box(
                Modifier
                    .weight(1f)
                    .height(Dimens.stepper)
                    .clip(MaterialTheme.shapes.small)
                    .background(CardHigh)
                    .clickable(role = Role.Button, onClickLabel = "Editar ${columns.getOrElse(c) { "" }}", onClick = onEdit)
                    .semantics { contentDescription = "${columns.getOrElse(c) { "" }}: $value" },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    value,
                    style = NumberStyles.Input.copy(fontSize = 22.sp),
                    color = if (value == "—") TextTertiary else TextPrimary,
                    maxLines = 1,
                )
            }
        }
        // Série por tempo pendente: ▶ inicia o cronômetro; segurar marca como feita sem cronômetro.
        val playMode = timed && !set.done
        val checkModifier = if (playMode) {
            Modifier
                .combinedClickable(
                    role = Role.Button,
                    onClickLabel = if (timerHere) "Pausar ou continuar o cronômetro" else "Iniciar cronômetro",
                    onLongClickLabel = "Marcar como feita sem cronômetro",
                    onLongClick = onToggle,
                    onClick = onStartTimer,
                )
                .semantics {
                    contentDescription = "$label: cronômetro de ${set.seconds?.let { SessionFlow.clock(it.toLong()) } ?: ""}"
                    stateDescription = if (timerHere) "Cronômetro ativo" else "Pendente"
                }
        } else {
            Modifier
                .clickable(role = Role.Checkbox, onClickLabel = if (set.done) "Desmarcar" else "Concluir", onClick = onToggle)
                .semantics {
                    contentDescription = "$label concluída"
                    stateDescription = if (set.done) "Feita" else "Pendente"
                }
        }
        Box(
            Modifier
                .size(CheckSize)
                .clip(MaterialTheme.shapes.medium)
                .background(if (timerHere && !set.done) MidnightNavy else checkBg)
                .then(checkModifier),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                when {
                    !playMode -> Icons.Filled.Check
                    timerHere -> Icons.Filled.Timer
                    else -> Icons.Filled.PlayArrow
                },
                contentDescription = null,
                tint = when {
                    set.done -> onFill(Success)
                    playMode -> BrandBlueLight
                    else -> TextSecondary
                },
                modifier = Modifier.size(Dimens.iconLarge),
            )
        }
    }
}

@Composable
private fun ProgressionHint(s: Suggestion, onApply: () -> Unit, onDismiss: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.sm, vertical = Spacing.xs)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .clickable(role = Role.Button, onClickLabel = "Aplicar sugestão", onClick = onApply)
            .padding(start = Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        Icon(Icons.Outlined.Lightbulb, contentDescription = null, tint = Ice, modifier = Modifier.size(20.dp))
        Column(Modifier.weight(1f).padding(vertical = Spacing.sm)) {
            Text(s.reason, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
            Text("Toque para aplicar", style = MaterialTheme.typography.labelMedium, color = Ice)
        }
        IconButton(onClick = onDismiss) {
            Icon(Icons.Filled.Close, contentDescription = "Dispensar sugestão", tint = TextSecondary)
        }
    }
}

// ---------------------------------------------------------------- Descanso

@Composable
private fun RestPanel(
    rest: RestState,
    nextText: String?,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    onSkip: () -> Unit,
) {
    val end = rest.endsAt ?: return
    val now = rememberNow(250L)
    // Sempre calculado a partir de endsAt (nunca decrementando um contador).
    val leftMs = Duration.between(now, end).toMillis().coerceAtLeast(0L)
    val leftSec = (leftMs + 999L) / 1000L
    val total = rest.totalSec.coerceAtLeast(1)
    val fraction = (leftMs / (total * 1000f)).coerceIn(0f, 1f)
    val ending = leftSec <= 10
    val ringColor by animateColorAsState(if (ending) Warning else BrandBlue, label = "anelDescanso")
    val text = SessionFlow.clock(leftSec)

    val backAt = remember(end) {
        java.time.format.DateTimeFormatter.ofPattern("HH:mm").format(end.atZone(java.time.ZoneId.systemDefault()))
    }
    val sheet = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .sceneBackground(glow = ringColor, shape = sheet, glowX = 0.5f, glowY = 0.32f, glowAlpha = 0.24f)
            .border(1.dp, HairlineColor, sheet)
            .padding(horizontal = Spacing.screen, vertical = Spacing.md),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(width = 36.dp, height = 4.dp).clip(PillShape).background(Color(0x33FFFFFF)))
        BracketLabel("Descanso", color = TextSecondary, modifier = Modifier.padding(top = Spacing.sm))
        Box(
            Modifier
                .padding(vertical = Spacing.sm)
                .size(210.dp)
                .semantics { contentDescription = "Descanso restante $text" },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val stroke = 6.dp.toPx()
                val inset = stroke / 2 + 6.dp.toPx()
                val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                drawArc(
                    color = Color(0x1AFFFFFF),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke),
                )
                // Brilho: o mesmo arco, largo e transparente, por baixo do traço.
                drawArc(
                    color = ringColor.copy(alpha = 0.18f),
                    startAngle = -90f,
                    sweepAngle = 360f * fraction,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke * 3.2f, cap = StrokeCap.Round),
                )
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = 360f * fraction,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                // Abaixo de 1 min o "0:" fica apagado: o olho vai direto aos segundos.
                val dimMinutes = leftSec < 60
                Text(
                    androidx.compose.ui.text.buildAnnotatedString {
                        val colon = text.indexOf(':')
                        if (dimMinutes && colon > 0) {
                            withStyle(androidx.compose.ui.text.SpanStyle(color = Color.White.copy(alpha = 0.6f))) { append(text.substring(0, colon + 1)) }
                            append(text.substring(colon + 1))
                        } else {
                            append(text)
                        }
                    },
                    style = NumberStyles.Timer.copy(fontSize = if (leftSec >= 600) 56.sp else 72.sp, lineHeight = 76.sp),
                    color = if (ending) Warning else TextPrimary,
                    maxLines = 1,
                )
                Text(
                    "de ${SessionFlow.clock(total.toLong())} · volta às $backAt",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
        }
        if (nextText != null) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = Spacing.md)
                    .clip(MaterialTheme.shapes.medium)
                    .background(Color(0x14FFFFFF))
                    .padding(horizontal = Spacing.md, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    BracketLabel("A seguir")
                    Text(
                        nextText,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RoundTextButton("−15", "Tirar 15 segundos", onMinus)
            PrimaryButton(text = "Pular descanso", onClick = onSkip, icon = Icons.Filled.SkipNext, hero = true, modifier = Modifier.weight(1f))
            RoundTextButton("+15", "Somar 15 segundos", onPlus)
        }
    }
}

/** Botão redondo de 64 dp com um número (−15 / +15 do descanso). */
@Composable
private fun RoundTextButton(label: String, description: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(64.dp)
            .clip(CircleShape)
            .background(Color(0x14FFFFFF))
            .border(1.dp, HairlineColor, CircleShape)
            .clickable(role = Role.Button, onClickLabel = description, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = NumberStyles.Inline, color = TextPrimary)
    }
}

/**
 * Cronômetro da série por tempo: conta para baixo a partir de [SetTimer.endsAt] (como o descanso).
 * Pausar / continuar, "Concluir" grava o tempo feito até aqui, "Cancelar" para sem marcar a série.
 */
@Composable
private fun SetTimerPanel(
    timer: SetTimer,
    title: String,
    onPauseResume: () -> Unit,
    onFinishNow: () -> Unit,
    onCancel: () -> Unit,
) {
    val now = rememberNow(250L)
    val leftMs = timer.leftMs(now)
    val leftSec = (leftMs + 999L) / 1000L
    val total = timer.totalSec.coerceAtLeast(1)
    val fraction = (leftMs / (total * 1000f)).coerceIn(0f, 1f)
    val ending = timer.running && leftSec <= 5
    val ringColor by animateColorAsState(
        when {
            !timer.running -> TextTertiary
            ending -> Warning
            else -> BrandBlue
        },
        label = "anelCronometro",
    )
    val text = SessionFlow.clock(leftSec)

    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .background(MidnightNavy)
            .padding(horizontal = Spacing.screen, vertical = Spacing.md),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            if (timer.running) "SÉRIE POR TEMPO" else "PAUSADO",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
        )
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimary,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = Spacing.xs),
        )
        Box(
            Modifier
                .padding(vertical = Spacing.sm)
                .size(180.dp)
                .semantics { contentDescription = "Tempo restante da série $text" },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val stroke = 8.dp.toPx()
                val inset = stroke / 2
                val arcSize = Size(size.width - stroke, size.height - stroke)
                drawArc(
                    color = CardHighest,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke),
                )
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = 360f * fraction,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text,
                    style = NumberStyles.Timer.copy(fontSize = if (leftSec >= 600) 48.sp else 60.sp, lineHeight = 64.sp),
                    color = if (ending) Warning else TextPrimary,
                    maxLines = 1,
                )
                Text(
                    "de ${SessionFlow.clock(total.toLong())}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SecondaryButton(text = "Cancelar", onClick = onCancel, hero = true, modifier = Modifier.weight(1f))
            PrimaryButton(
                text = if (timer.running) "Pausar" else "Continuar",
                onClick = onPauseResume,
                icon = if (timer.running) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                hero = true,
                modifier = Modifier.weight(1.2f),
            )
            SecondaryButton(text = "Concluir", onClick = onFinishNow, hero = true, modifier = Modifier.weight(1f))
        }
    }
}

// ---------------------------------------------------------------- Editar série

@Composable
private fun SetEditorSheet(
    entry: SessionEntry,
    setIndex: Int,
    set: LoggedSet,
    stepKg: Double,
    saveLabel: String,
    onDismiss: () -> Unit,
    onSave: (LoggedSet) -> Unit,
    onRemove: () -> Unit,
) {
    val tracking = trackingOf(entry.exerciseId)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var type by remember(entry.id, setIndex) { mutableStateOf(set.type) }
    var kg by remember(entry.id, setIndex) { mutableStateOf(set.weightKg ?: 0.0) }
    var reps by remember(entry.id, setIndex) { mutableStateOf(set.reps ?: 0) }
    var secs by remember(entry.id, setIndex) { mutableStateOf(set.seconds ?: 0) }
    var meters by remember(entry.id, setIndex) { mutableStateOf(set.distanceM ?: 0) }
    var typing by remember(entry.id, setIndex) { mutableStateOf<String?>(null) }
    val step = if (stepKg.isFinite() && stepKg > 0) stepKg else 2.5

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.screen)
                .padding(bottom = Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Text(
                "${exerciseName(entry.exerciseId)} · série ${index1(setIndex)}",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                SetType.entries.forEach { t ->
                    Pill(
                        text = t.label,
                        selected = type == t,
                        onClick = { type = t },
                        color = if (t == SetType.AQUECIMENTO) Warning else BrandBlueLight,
                    )
                }
            }
            val showKg = tracking == Tracking.REPS_PESO
            val showReps = tracking == Tracking.REPS_PESO || tracking == Tracking.REPS
            val showSecs = tracking == Tracking.TEMPO || tracking == Tracking.DISTANCIA_TEMPO
            val showMeters = tracking == Tracking.DISTANCIA_TEMPO
            if (showKg) {
                NumberStepper(value = kg, onValueChange = { kg = it }, step = step, label = "Carga", unit = "kg", onValueClick = { typing = "kg" })
                if (typing == "kg") NumberField(initial = Stats.formatKg(kg), current = kg, label = "Carga (kg)", decimal = true) { v -> v.toDoubleOrNull()?.let { kg = it } }
            }
            if (showReps) {
                NumberStepper(value = reps, onValueChange = { reps = it }, label = "Repetições", unit = "reps", max = 999, onValueClick = { typing = "reps" })
                if (typing == "reps") NumberField(initial = reps.toString(), current = reps.toDouble(), label = "Repetições", decimal = false) { v -> v.toDoubleOrNull()?.let { reps = it.toInt().coerceIn(0, 999) } }
            }
            if (showMeters) {
                NumberStepper(value = meters, onValueChange = { meters = it }, step = 100, label = "Distância", unit = "m", max = 100_000, onValueClick = { typing = "m" })
                if (typing == "m") NumberField(initial = meters.toString(), current = meters.toDouble(), label = "Distância (m)", decimal = false) { v -> v.toDoubleOrNull()?.let { meters = it.toInt().coerceIn(0, 100_000) } }
            }
            if (showSecs) {
                NumberStepper(value = secs, onValueChange = { secs = it }, step = 5, label = "Tempo", unit = "s", max = 36_000, onValueClick = { typing = "s" })
                if (typing == "s") NumberField(initial = secs.toString(), current = secs.toDouble(), label = "Tempo (segundos)", decimal = false) { v -> v.toDoubleOrNull()?.let { secs = it.toInt().coerceIn(0, 36_000) } }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalAlignment = Alignment.CenterVertically) {
                SecondaryButton(
                    text = "Remover série",
                    onClick = onRemove,
                    icon = Icons.Filled.Delete,
                    contentColor = Danger,
                    modifier = Modifier.weight(1f),
                )
                PrimaryButton(
                    text = saveLabel,
                    onClick = {
                        onSave(
                            set.copy(
                                type = type,
                                weightKg = if (showKg) kg.takeIf { it.isFinite() && it > 0.0 } else set.weightKg,
                                reps = if (showReps) reps.takeIf { it > 0 } else set.reps,
                                seconds = if (showSecs) secs.takeIf { it > 0 } else set.seconds,
                                distanceM = if (showMeters) meters.takeIf { it > 0 } else set.distanceM,
                            ),
                        )
                    },
                    icon = Icons.Filled.Check,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

private fun index1(i: Int) = i + 1

/**
 * Campo para digitar um número (aceita vírgula; rejeita NaN e negativos). [current] é o valor atual do
 * stepper: se ele mudar pelos botões − / +, o texto acompanha ([initial] já vem formatado com ele).
 */
@Composable
private fun NumberField(initial: String, current: Double, label: String, decimal: Boolean, onNumber: (String) -> Unit) {
    var text by remember { mutableStateOf(initial) }
    LaunchedEffect(current) {
        val typed = text.trim().replace(',', '.').toDoubleOrNull()
        if (typed != current) text = initial
    }
    OutlinedTextField(
        value = text,
        onValueChange = { raw ->
            text = raw
            val normalized = raw.trim().replace(',', '.')
            val v = normalized.toDoubleOrNull()
            if (v != null && v.isFinite() && v >= 0.0) onNumber(normalized)
        },
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number),
        modifier = Modifier.fillMaxWidth(),
    )
}

// ---------------------------------------------------------------- Trocar exercício

@Composable
private fun SwapSheet(
    entry: SessionEntry,
    profile: UserProfile,
    onPick: (String) -> Unit,
    onSearch: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val options = remember(entry.exerciseId, profile.availableEquipment) {
        val mine = ExerciseCatalog.alternativesFor(entry.exerciseId, 12, profile.availableEquipment)
        // Poucas opções na "minha academia": completa com o resto da biblioteca.
        if (mine.size >= 3 || profile.availableEquipment.isEmpty()) mine
        else (mine + ExerciseCatalog.alternativesFor(entry.exerciseId, 12)).distinctBy { it.id }.take(12)
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(Modifier.fillMaxWidth().padding(bottom = Spacing.lg)) {
            Text(
                "Trocar ${exerciseName(entry.exerciseId)}",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = Spacing.screen).semantics { heading() },
            )
            Text(
                "Mesmo músculo, outro equipamento. As ${entry.sets.size} séries continuam.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                modifier = Modifier.padding(horizontal = Spacing.screen, vertical = Spacing.xs),
            )
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
                if (options.isEmpty()) {
                    item {
                        Text(
                            "Nenhuma alternativa parecida. Busque na biblioteca.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            modifier = Modifier.padding(Spacing.screen),
                        )
                    }
                }
                itemsIndexed(options, key = { _, e -> e.id }) { _, ex ->
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 64.dp)
                            .clickable(role = Role.Button, onClickLabel = "Trocar por ${ex.name}") { onPick(ex.id) }
                            .padding(horizontal = Spacing.screen, vertical = Spacing.sm),
                    ) {
                        Text(ex.name, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(
                            (ex.equipment.take(2).map { it.label } + ex.primary.take(1).map { it.label }).joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            SecondaryButton(
                text = "Buscar na biblioteca",
                onClick = onSearch,
                icon = Icons.Filled.Search,
                modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.screen, vertical = Spacing.sm),
            )
        }
    }
}

// ---------------------------------------------------------------- Notas e finalizar

@Composable
private fun NotesDialog(title: String, initial: String, placeholder: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var text by rememberSaveable { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.take(500) },
                placeholder = { Text(placeholder) },
                minLines = 3,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = { TextButton(onClick = { onSave(text) }) { Text("Salvar", color = BrandBlueLight) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar", color = TextSecondary) } },
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = MaterialTheme.shapes.large,
    )
}

private val FeelingLabels = listOf("Muito cansado", "Cansado", "Normal", "Bem", "Ótimo")

@Composable
private fun FinishDialog(
    session: WorkoutSession,
    doneCount: Int,
    pendingCount: Int,
    onDismiss: () -> Unit,
    onConfirm: (feeling: Int?, notes: String, endAt: Instant?) -> Unit,
) {
    var feeling by rememberSaveable { mutableStateOf(session.feeling ?: 0) }
    var notes by rememberSaveable { mutableStateOf(session.notes) }
    // Treino esquecido aberto: sugere a hora da última série + 5 min.
    val suggestedEnd = remember { AppRepository.suggestedEnd() }
    val stale = Duration.between(suggestedEnd, Instant.now()).seconds > 60
    var useSuggested by rememberSaveable { mutableStateOf(true) }
    val timeFmt = remember { DateTimeFormatter.ofPattern("HH:mm", Locale.forLanguageTag("pt-BR")) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = BrandBlue) },
        title = { Text("Finalizar treino?") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                val summary = when {
                    doneCount == 0 -> "Nenhuma série marcada: o treino será descartado."
                    pendingCount > 0 -> "$doneCount séries feitas. As $pendingCount não marcadas ficam de fora."
                    else -> "$doneCount séries feitas. Mandou bem!"
                }
                Text(summary, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                if (doneCount > 0) {
                    Text("Como você se sentiu?", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                        (1..5).forEach { n ->
                            val selected = feeling == n
                            Box(
                                Modifier
                                    .size(Dimens.touch)
                                    .clip(CircleShape)
                                    .background(if (selected) BrandBlue else CardHighest)
                                    .clickable(role = Role.RadioButton, onClickLabel = FeelingLabels[n - 1]) {
                                        feeling = if (selected) 0 else n
                                    }
                                    .semantics {
                                        contentDescription = "$n de 5, ${FeelingLabels[n - 1]}"
                                        stateDescription = if (selected) "Selecionado" else "Não selecionado"
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    n.toString(),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (selected) onFill(BrandBlue) else TextPrimary,
                                )
                            }
                        }
                    }
                    Text(
                        if (feeling in 1..5) FeelingLabels[feeling - 1] else "Opcional",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it.take(500) },
                        label = { Text("Notas (opcional)") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (stale) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable(role = Role.Checkbox) { useSuggested = !useSuggested },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = useSuggested,
                                onCheckedChange = { useSuggested = it },
                                colors = CheckboxDefaults.colors(checkedColor = BrandBlue, checkmarkColor = Black),
                            )
                            Text(
                                "Parece que o treino ficou aberto. Encerrar às ${timeFmt.format(suggestedEnd.atZone(ZoneId.systemDefault()))} (última série + 5 min)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onConfirm(feeling.takeIf { it in 1..5 }, notes.trim(), if (stale && useSuggested) suggestedEnd else null)
            }) {
                Text(if (doneCount == 0) "Descartar" else "Finalizar", color = if (doneCount == 0) Danger else BrandBlueLight)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Continuar treinando", color = TextSecondary) } },
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = MaterialTheme.shapes.large,
    )
}
