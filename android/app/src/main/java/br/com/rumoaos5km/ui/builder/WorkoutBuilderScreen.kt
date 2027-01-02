@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)

package br.com.rumoaos5km.ui.builder

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.rumoaos5km.data.catalog.Exercise
import br.com.rumoaos5km.data.catalog.ExerciseCatalog
import br.com.rumoaos5km.data.model.Workout
import br.com.rumoaos5km.data.model.WorkoutItem
import br.com.rumoaos5km.data.store.AppRepository
import br.com.rumoaos5km.data.store.Json
import br.com.rumoaos5km.ui.components.ConfirmDialog
import br.com.rumoaos5km.ui.components.EmptyState
import br.com.rumoaos5km.ui.components.Pill
import br.com.rumoaos5km.ui.components.PrimaryButton
import br.com.rumoaos5km.ui.components.SecondaryButton
import br.com.rumoaos5km.ui.components.TopBarBack
import br.com.rumoaos5km.ui.library.ExercisePicker
import br.com.rumoaos5km.ui.theme.BrandBlue
import br.com.rumoaos5km.ui.theme.BrandBlueLight
import br.com.rumoaos5km.ui.theme.CardBg
import br.com.rumoaos5km.ui.theme.CardHighest
import br.com.rumoaos5km.ui.theme.Danger
import br.com.rumoaos5km.ui.theme.Dimens
import br.com.rumoaos5km.ui.theme.OutlineColor
import br.com.rumoaos5km.ui.theme.OutlineSoft
import br.com.rumoaos5km.ui.theme.Spacing
import br.com.rumoaos5km.ui.theme.TextPrimary
import br.com.rumoaos5km.ui.theme.TextSecondary
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject

/** Guarda o rascunho na rotação/processo morto como texto JSON (data class não cabe no Bundle). */
private val WorkoutSaver = Saver<Workout, String>(
    save = { Json.workout(it).toString() },
    restore = { runCatching { Json.workout(JSONObject(it)) }.getOrNull() },
)

private const val PICK_ADD = "add"
private const val PICK_SWAP = "swap:"

private fun initialWorkout(workoutId: String?): Workout =
    workoutId?.let { AppRepository.workout(it) }
        ?: Workout(name = "", colorIndex = Math.floorMod(AppRepository.workouts.value.size, 8))

/** Construtor de treino. `workoutId == null` cria um novo. */
@Composable
fun WorkoutBuilderScreen(workoutId: String?, onBack: () -> Unit, onOpenExercise: (id: String) -> Unit) {
    val profile by AppRepository.profile.collectAsStateWithLifecycle()
    // Observa os exercícios próprios para o nome aparecer logo depois de criado no picker.
    val custom by AppRepository.customExercises.collectAsStateWithLifecycle()

    val original = rememberSaveable(workoutId, saver = WorkoutSaver) { initialWorkout(workoutId) }
    var draft by rememberSaveable(workoutId, stateSaver = WorkoutSaver) { mutableStateOf(original) }

    var expandedId by rememberSaveable { mutableStateOf<String?>(null) }
    var picker by rememberSaveable { mutableStateOf<String?>(null) }
    var swapSheetFor by rememberSaveable { mutableStateOf<String?>(null) }
    var showDiscard by rememberSaveable { mutableStateOf(false) }
    var triedSave by rememberSaveable { mutableStateOf(false) }
    var showNotes by rememberSaveable { mutableStateOf(original.notes.isNotBlank()) }

    val host = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val isNew = remember(draft.id) { AppRepository.workout(draft.id) == null }
    val dirty = !BuilderLogic.sameContent(draft, original)
    val items = draft.items

    // `custom` entra na chave para reler o catálogo quando a pessoa cria um exercício.
    val exercises: Map<String, Exercise?> = remember(items.map { it.exerciseId }, custom) {
        items.associate { it.exerciseId to ExerciseCatalog.byId(it.exerciseId) }
    }

    fun snack(message: String, action: String? = null, onAction: () -> Unit = {}) {
        scope.launch {
            host.currentSnackbarData?.dismiss()
            val result = withTimeoutOrNull(if (action != null) 8_000L else 4_000L) {
                host.showSnackbar(message, actionLabel = action, duration = SnackbarDuration.Indefinite)
            }
            if (result == SnackbarResult.ActionPerformed) onAction()
        }
    }

    fun setItems(f: (List<WorkoutItem>) -> List<WorkoutItem>) {
        draft = draft.copy(items = f(draft.items))
    }

    fun updateItem(id: String, f: (WorkoutItem) -> WorkoutItem) {
        setItems { list -> list.map { if (it.id == id) f(it) else it } }
    }

    fun tryExit() {
        if (dirty) showDiscard = true else onBack()
    }

    fun save() {
        val w = BuilderLogic.cleaned(draft)
        val error = BuilderLogic.validationError(w)
        if (error != null) {
            triedSave = true
            snack(error)
            return
        }
        AppRepository.saveWorkout(w)
        onBack()
    }

    fun addExercises(ids: List<String>) {
        val profileRest = profile.defaultRestSec
        val new = ids.mapNotNull { id -> ExerciseCatalog.byId(id)?.let { BuilderLogic.newItem(it, profileRest) } }
        if (new.isEmpty()) return
        setItems { it + new }
        triedSave = false
        snack(if (new.size == 1) "1 exercício adicionado" else "${new.size} exercícios adicionados")
    }

    fun swapTo(itemId: String, newId: String) {
        val ex = ExerciseCatalog.byId(newId) ?: return
        updateItem(itemId) { old -> BuilderLogic.swap(old, ExerciseCatalog.byId(old.exerciseId), ex) }
        snack("Trocado por ${ex.name}")
    }

    fun removeItem(index: Int) {
        val removed = draft.items.getOrNull(index) ?: return
        setItems { BuilderLogic.remove(it, index) }
        if (expandedId == removed.id) expandedId = null
        val name = exercises[removed.exerciseId]?.name ?: "Exercício"
        snack("$name removido", "Desfazer") {
            setItems { list ->
                val m = list.toMutableList()
                m.add(index.coerceIn(0, m.size), removed.copy(supersetGroup = null))
                m
            }
        }
    }

    BackHandler(enabled = dirty && picker == null && swapSheetFor == null) { showDiscard = true }

    Scaffold(
        modifier = Modifier.imePadding(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopBarBack(
                title = if (isNew) "Novo treino" else "Editar treino",
                subtitle = BuilderLogic.overview(draft),
                onBack = ::tryExit,
                actions = {
                    TextButton(onClick = ::save, modifier = Modifier.heightIn(min = Dimens.touch)) {
                        Text("Salvar", color = BrandBlueLight, style = MaterialTheme.typography.labelLarge)
                    }
                },
            )
        },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.background) {
                Column {
                    HorizontalDivider(color = OutlineSoft)
                    PrimaryButton(
                        text = "Adicionar exercício",
                        onClick = { picker = PICK_ADD },
                        icon = Icons.Filled.Add,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Spacing.screen, vertical = Spacing.sm),
                    )
                }
            }
        },
        snackbarHost = {
            SnackbarHost(host) { data ->
                Snackbar(snackbarData = data, containerColor = CardHighest, contentColor = TextPrimary, actionColor = BrandBlueLight)
            }
        },
    ) { inner ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.screen)
                .padding(bottom = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            // ------------------------------------------------ Nome, cor, dias e notas
            val nameError = triedSave && draft.name.isBlank()
            OutlinedTextField(
                value = draft.name,
                onValueChange = { draft = draft.copy(name = it.take(60)) },
                modifier = Modifier.fillMaxWidth().padding(top = Spacing.sm),
                placeholder = { Text("Nome do treino (ex.: Peito e tríceps)") },
                label = { Text("Nome do treino") },
                textStyle = MaterialTheme.typography.titleLarge.copy(color = TextPrimary),
                singleLine = true,
                isError = nameError,
                supportingText = if (nameError) ({ Text("Dê um nome ao treino para salvar.") }) else null,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                shape = MaterialTheme.shapes.small,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = BrandBlue,
                    unfocusedBorderColor = OutlineColor,
                    focusedLabelColor = BrandBlueLight,
                    unfocusedLabelColor = TextSecondary,
                    cursorColor = BrandBlue,
                    errorBorderColor = Danger,
                    errorLabelColor = Danger,
                    errorSupportingTextColor = Danger,
                ),
            )

            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                br.com.rumoaos5km.ui.components.BracketLabel("Cor")
                ColorChooser(selected = draft.colorIndex, onSelect = { draft = draft.copy(colorIndex = it) })
            }

            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                br.com.rumoaos5km.ui.components.BracketLabel("Dias da semana (opcional)")
                WeekdayBlocks(
                    selected = draft.weekdays,
                    color = br.com.rumoaos5km.ui.theme.workoutColor(draft.colorIndex),
                    onToggle = { day ->
                        draft = draft.copy(weekdays = if (day in draft.weekdays) draft.weekdays - day else draft.weekdays + day)
                    },
                )
            }

            if (showNotes) {
                OutlinedTextField(
                    value = draft.notes,
                    onValueChange = { draft = draft.copy(notes = it.take(500)) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Notas do treino") },
                    minLines = 2,
                    maxLines = 6,
                    shape = MaterialTheme.shapes.small,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BrandBlue,
                        unfocusedBorderColor = OutlineColor,
                        focusedLabelColor = BrandBlueLight,
                        unfocusedLabelColor = TextSecondary,
                        cursorColor = BrandBlue,
                    ),
                )
            } else {
                TextButton(onClick = { showNotes = true }, modifier = Modifier.heightIn(min = Dimens.touch)) {
                    Text("+ Adicionar notas", color = BrandBlueLight)
                }
            }

            HorizontalDivider(color = OutlineSoft)

            // ------------------------------------------------ Exercícios
            if (items.isEmpty()) {
                EmptyState(
                    icon = Icons.Filled.Add,
                    title = "Treino vazio",
                    // Sem botão aqui: o "Adicionar exercício" fixo embaixo é o único (antes havia dois, um escondido).
                    message = "Toque em \"Adicionar exercício\" embaixo para escolher da biblioteca. Você pode mudar séries, cargas e descanso de cada um.",
                )
                if (triedSave) {
                    Text(
                        "Adicione pelo menos um exercício para salvar.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Danger,
                    )
                }
            } else {
                Column {
                    var letter = 0
                    items.forEachIndexed { i, item ->
                        key(item.id) {
                            val inGroup = item.supersetGroup != null
                            val linked = BuilderLogic.linkedToNext(items, i)
                            val startsGroup = inGroup && items.getOrNull(i - 1)?.supersetGroup != item.supersetGroup
                            if (startsGroup) letter++
                            val groupLabel = if (inGroup) {
                                val size = BuilderLogic.groupSize(items, i)
                                val kind = when (size) { 2 -> "Bi-set"; 3 -> "Tri-set"; else -> "Circuito" }
                                "$kind ${('A' + (letter - 1).coerceIn(0, 25))}"
                            } else null
                            ExerciseItemCard(
                                item = item,
                                exercise = exercises[item.exerciseId],
                                position = i + 1,
                                isFirst = i == 0,
                                isLast = i == items.lastIndex,
                                inGroup = inGroup,
                                linkedToNext = linked,
                                groupLabel = groupLabel,
                                expanded = expandedId == item.id,
                                onToggle = { expandedId = if (expandedId == item.id) null else item.id },
                                onChange = { changed -> updateItem(item.id) { changed } },
                                onMoveUp = { setItems { BuilderLogic.move(it, i, -1) } },
                                onMoveDown = { setItems { BuilderLogic.move(it, i, +1) } },
                                onDuplicate = { setItems { BuilderLogic.duplicate(it, i) } },
                                onRemove = { removeItem(i) },
                                onSwap = { swapSheetFor = item.id },
                                onToggleGroup = {
                                    setItems { if (inGroup) BuilderLogic.ungroup(it, i) else BuilderLogic.groupWithNext(it, i) }
                                },
                                onWarmup = {
                                    val withWarm = BuilderLogic.withWarmups(item, profile.weightStepKg)
                                    if (withWarm == null) {
                                        snack("Defina uma carga de 20 kg ou mais nas séries para sugerir o aquecimento.")
                                    } else {
                                        updateItem(item.id) { withWarm }
                                        snack("2 séries de aquecimento adicionadas (50% e 70% da carga)")
                                    }
                                },
                                onOpenExercise = { onOpenExercise(item.exerciseId) },
                            )
                            if (linked) SupersetConnector() else if (i < items.lastIndex) Spacer(Modifier.height(Spacing.list))
                        }
                    }
                }
            }
        }
    }

    // ------------------------------------------------ Picker em tela cheia
    val pick = picker
    if (pick != null) {
        Dialog(
            onDismissRequest = { picker = null },
            // A janela do diálogo vai de borda a borda (no Android 15+ ela já vai, queira ou não):
            // o conteúdo se afasta sozinho da barra de status, dos botões do celular e do teclado,
            // senão o "Adicionar" do seletor fica escondido embaixo dos botões de navegação.
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background,
            ) {
                Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                ExercisePicker(
                    onDone = { ids ->
                        picker = null
                        if (pick.startsWith(PICK_SWAP)) {
                            ids.firstOrNull()?.let { swapTo(pick.removePrefix(PICK_SWAP), it) }
                        } else {
                            addExercises(ids)
                        }
                    },
                    onCancel = { picker = null },
                    title = if (pick.startsWith(PICK_SWAP)) "Trocar exercício" else "Adicionar exercícios",
                    singleSelect = pick.startsWith(PICK_SWAP),
                )
                }
            }
        }
    }

    // ------------------------------------------------ Trocar: alternativas
    val swapId = swapSheetFor
    val swapItem = swapId?.let { id -> items.firstOrNull { it.id == id } }
    if (swapItem != null) {
        SwapSheet(
            current = exercises[swapItem.exerciseId],
            available = profile.availableEquipment.isNotEmpty(),
            alternatives = remember(swapItem.exerciseId, profile.availableEquipment) {
                ExerciseCatalog.alternativesFor(swapItem.exerciseId, limit = 12, available = profile.availableEquipment)
            },
            onPick = { ex ->
                swapSheetFor = null
                swapTo(swapItem.id, ex.id)
            },
            onSearch = {
                swapSheetFor = null
                picker = PICK_SWAP + swapItem.id
            },
            onDismiss = { swapSheetFor = null },
        )
    }

    if (showDiscard) {
        ConfirmDialog(
            title = "Descartar alterações?",
            message = "As mudanças neste treino ainda não foram salvas.",
            confirmLabel = "Descartar",
            dismissLabel = "Continuar editando",
            onConfirm = onBack,
            onDismiss = { showDiscard = false },
            destructive = true,
        )
    }
}

@Composable
private fun SwapSheet(
    current: Exercise?,
    available: Boolean,
    alternatives: List<Exercise>,
    onPick: (Exercise) -> Unit,
    onSearch: () -> Unit,
    onDismiss: () -> Unit,
) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        containerColor = CardBg,
        contentColor = TextPrimary,
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = Spacing.screen)) {
            Text("Trocar exercício", style = MaterialTheme.typography.titleLarge)
            Text(
                buildString {
                    append(current?.let { "No lugar de ${it.name}. " } ?: "")
                    append("Mesmos músculos, as séries continuam.")
                    if (available) append(" Só com o que tem na sua academia.")
                },
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                modifier = Modifier.padding(top = Spacing.xs, bottom = Spacing.sm),
            )
        }
        if (alternatives.isEmpty()) {
            Text(
                "Nenhuma alternativa parecida. Busque na biblioteca.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                modifier = Modifier.padding(horizontal = Spacing.screen, vertical = Spacing.md),
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp),
                contentPadding = PaddingValues(bottom = Spacing.sm),
            ) {
                items(alternatives, key = { it.id }) { ex ->
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 64.dp)
                            .clickable(onClickLabel = "Trocar por ${ex.name}") { onPick(ex) }
                            .padding(horizontal = Spacing.screen, vertical = Spacing.sm),
                    ) {
                        Text(ex.name, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(
                            (ex.equipment.take(2).map { it.label } + ex.primary.take(2).map { it.label }).joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.screen, vertical = Spacing.md)) {
            SecondaryButton(
                text = "Buscar na biblioteca",
                onClick = onSearch,
                icon = Icons.Filled.Search,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(Modifier.height(Spacing.lg))
    }
}
