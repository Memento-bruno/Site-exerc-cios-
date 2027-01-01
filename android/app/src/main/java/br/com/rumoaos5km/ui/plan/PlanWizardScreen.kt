@file:OptIn(ExperimentalLayoutApi::class)

package br.com.rumoaos5km.ui.plan

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.rumoaos5km.data.catalog.ExerciseCatalog
import br.com.rumoaos5km.data.model.SetType
import br.com.rumoaos5km.data.model.Sex
import br.com.rumoaos5km.data.model.UserProfile
import br.com.rumoaos5km.data.model.WorkoutItem
import br.com.rumoaos5km.data.store.AppRepository
import br.com.rumoaos5km.domain.plan.EquipmentPreset
import br.com.rumoaos5km.domain.plan.Experience
import br.com.rumoaos5km.domain.plan.Feasibility
import br.com.rumoaos5km.domain.plan.Focus
import br.com.rumoaos5km.domain.plan.GeneratedDay
import br.com.rumoaos5km.domain.plan.GeneratedPlan
import br.com.rumoaos5km.domain.plan.Goal
import br.com.rumoaos5km.domain.plan.GoalCheck
import br.com.rumoaos5km.domain.plan.Limitation
import br.com.rumoaos5km.domain.plan.PlanJson
import br.com.rumoaos5km.domain.plan.PlanRequest
import br.com.rumoaos5km.domain.plan.WorkoutGenerator
import br.com.rumoaos5km.ui.components.NumberStepper
import br.com.rumoaos5km.ui.components.Pill
import br.com.rumoaos5km.ui.components.PrimaryButton
import br.com.rumoaos5km.ui.components.SecondaryButton
import br.com.rumoaos5km.ui.components.SectionTitle
import br.com.rumoaos5km.ui.components.StatTile
import br.com.rumoaos5km.ui.components.TopBarBack
import br.com.rumoaos5km.ui.settings.EquipmentSheet
import br.com.rumoaos5km.ui.theme.BrandBlue
import br.com.rumoaos5km.ui.theme.BrandBlueLight
import br.com.rumoaos5km.ui.theme.CardBg
import br.com.rumoaos5km.ui.theme.CardHigh
import br.com.rumoaos5km.ui.theme.Danger
import br.com.rumoaos5km.ui.theme.Dimens
import br.com.rumoaos5km.ui.theme.Ember
import br.com.rumoaos5km.ui.theme.OutlineColor
import br.com.rumoaos5km.ui.theme.Spacing
import br.com.rumoaos5km.ui.theme.Success
import br.com.rumoaos5km.ui.theme.TextPrimary
import br.com.rumoaos5km.ui.theme.TextSecondary
import br.com.rumoaos5km.ui.theme.TextTertiary
import br.com.rumoaos5km.ui.theme.Warning
import br.com.rumoaos5km.ui.theme.legibleAccent
import br.com.rumoaos5km.ui.theme.workoutColor
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val PREFS = "treino_sob_medida"
private const val KEY_LAST = "ultimas_respostas"
/** Perguntas essenciais: objetivo, equipamentos e quantas vezes por semana. */
private const val STEPS = 3
/** Passo opcional "Mais detalhes" (experiência, dores, corpo e meta). */
private const val DETAILS = 3
/** Resultado. */
private const val RESULT = 4

private val RequestSaver = Saver<PlanRequest, String>(
    save = { PlanJson.toJson(it) },
    restore = { PlanJson.fromJson(it) },
)

/**
 * "Treino sob medida": três perguntas (objetivo, equipamentos disponíveis e quantas vezes por semana),
 * um passo opcional de detalhes (experiência, dores, corpo e meta) e o resultado com a leitura da meta
 * e os treinos prontos para salvar. [initialGoal] vem do Início, quando a pessoa já tocou num objetivo:
 * o questionário abre direto na segunda pergunta.
 */
@Composable
fun PlanWizardScreen(
    onBack: () -> Unit,
    onSaved: (count: Int) -> Unit,
    onOpenExercise: (String) -> Unit,
    initialGoal: Goal? = null,
) {
    val context = LocalContext.current
    val profile by AppRepository.profile.collectAsStateWithLifecycle()
    var request by rememberSaveable(stateSaver = RequestSaver) {
        val base = initialRequest(context, AppRepository.profile.value)
        mutableStateOf(if (initialGoal != null) withGoal(base, initialGoal) else base)
    }
    var step by rememberSaveable { mutableIntStateOf(if (initialGoal != null) 1 else 0) }
    // De onde a pessoa chegou no resultado: Voltar no resultado volta para lá.
    var cameFromDetails by rememberSaveable { mutableStateOf(false) }
    var showEquipment by rememberSaveable { mutableStateOf(false) }

    fun back() {
        when {
            step == RESULT -> step = if (cameFromDetails) DETAILS else STEPS - 1
            step == DETAILS -> step = STEPS - 1
            initialGoal != null && step == 1 -> onBack()
            step > 0 -> step--
            else -> onBack()
        }
    }
    fun showResult(fromDetails: Boolean) {
        cameFromDetails = fromDetails
        step = RESULT
    }
    BackHandler(onBack = ::back)

    if (showEquipment) {
        EquipmentSheet(
            saved = profile.availableEquipment,
            onChange = { AppRepository.saveProfile(AppRepository.profile.value.copy(availableEquipment = it)) },
            onDismiss = { showEquipment = false },
        )
    }

    // O equipamento efetivo depende do conjunto escolhido e da "Minha academia" atual do perfil.
    val resolved = request.copy(equipment = request.preset.equipment(profile.availableEquipment))
    val plan: GeneratedPlan? = remember(resolved, step) {
        if (step == RESULT) WorkoutGenerator.generate(resolved, ExerciseCatalog.all) else null
    }

    Column(Modifier.fillMaxSize()) {
        TopBarBack(
            title = "Treino sob medida",
            onBack = ::back,
        )
        // "01 / 03" grande e os passos em segmentos.
        Row(
            Modifier.fillMaxWidth().padding(horizontal = Spacing.screen).padding(bottom = Spacing.sm),
            verticalAlignment = Alignment.Bottom,
        ) {
            if (step < STEPS) {
                br.com.rumoaos5km.ui.components.TwoToneNumber(
                    "%02d".format(step + 1),
                    "/ %02d".format(STEPS),
                    style = br.com.rumoaos5km.ui.theme.NumberStyles.Stat,
                    modifier = Modifier.weight(1f),
                )
            } else {
                Text(
                    if (step == DETAILS) "Opcional" else "Pronto",
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f),
                )
            }
            br.com.rumoaos5km.ui.components.BracketLabel(stepTitle(step), modifier = Modifier.padding(bottom = 6.dp))
        }
        br.com.rumoaos5km.ui.components.SegmentedProgress(
            done = (step + 1).coerceAtMost(STEPS),
            total = STEPS,
            modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.screen),
        )
        val scroll = rememberScrollState()
        LaunchedEffect(step) { scroll.scrollTo(0) }
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scroll)
                .padding(horizontal = Spacing.screen, vertical = Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            when (step) {
                0 -> GoalStep(request) { request = it }
                1 -> PlaceStep(request, profile, onEditGym = { showEquipment = true }) { request = it }
                2 -> {
                    RoutineStep(request) { request = it }
                    DetailsShortcut(onClick = { step = DETAILS })
                }
                DETAILS -> {
                    Hint("Nada aqui é obrigatório. Quanto mais o app souber, mais certeiro fica o treino e a leitura da meta.")
                    ExperienceStep(request) { request = it }
                    LimitationsQuestion(request) { request = it }
                    BodyStep(request) { request = it }
                }
                else -> if (plan != null) {
                    ResultStep(
                        plan = plan,
                        onChange = { request = it },
                        onOpenExercise = onOpenExercise,
                    )
                    if (!cameFromDetails) DetailsShortcut(onClick = { step = DETAILS })
                }
            }
            Spacer(Modifier.height(Spacing.md))
        }
        Surface(color = MaterialTheme.colorScheme.background, tonalElevation = 0.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = Spacing.screen, vertical = Spacing.sm),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                if (step < RESULT) {
                    if (step > 0) SecondaryButton(text = "Voltar", onClick = ::back, modifier = Modifier.weight(1f))
                    val last = step >= STEPS - 1
                    PrimaryButton(
                        text = if (last) "Montar treinos" else "Continuar",
                        onClick = { if (last) showResult(fromDetails = step == DETAILS) else step++ },
                        icon = if (last) Icons.Filled.AutoAwesome else Icons.AutoMirrored.Filled.ArrowForward,
                        modifier = Modifier.weight(if (step > 0) 1.6f else 1f),
                    )
                } else if (plan != null) {
                    SecondaryButton(
                        text = "Outra versão",
                        onClick = { request = request.copy(variant = request.variant + 1) },
                        icon = Icons.Filled.Refresh,
                        modifier = Modifier.weight(1f),
                    )
                    PrimaryButton(
                        text = if (plan.days.size == 1) "Salvar treino" else "Salvar ${plan.days.size} treinos",
                        onClick = {
                            save(context, plan, resolved)
                            onSaved(plan.days.size)
                        },
                        icon = Icons.Filled.Save,
                        modifier = Modifier.weight(1.15f),
                    )
                }
            }
        }
    }
}

private fun stepTitle(step: Int) = when (step) {
    0 -> "Objetivo"
    1 -> "Equipamentos"
    2 -> "Vezes por semana"
    DETAILS -> "Mais detalhes"
    else -> "Seu plano"
}

/** Troca o objetivo e tira o peso-alvo quando ele não faz sentido no objetivo novo. */
internal fun withGoal(r: PlanRequest, g: Goal): PlanRequest =
    r.copy(goal = g, targetWeightKg = if (g.usesTargetWeight) r.targetWeightKg else null)

/** Últimas respostas salvas do "Treino sob medida" (null = a pessoa nunca salvou um plano). */
fun lastPlanAnswers(context: Context): PlanRequest? =
    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_LAST, null)?.let { runCatching { PlanJson.fromJson(it) }.getOrNull() }

// ---------------------------------------------------------------------------- Estado inicial e salvar

private fun initialRequest(context: Context, profile: UserProfile): PlanRequest {
    val saved = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_LAST, null)?.let { PlanJson.fromJson(it) }
    val base = saved ?: PlanRequest(
        weekdays = PlanRequest.defaultWeekdays(profile.weeklyGoal),
        preset = if (profile.availableEquipment.isNotEmpty()) EquipmentPreset.MINHA_ACADEMIA else EquipmentPreset.ACADEMIA_COMPLETA,
    )
    // O perfil é a fonte mais nova para o corpo.
    return base.copy(
        weightKg = profile.weightKg ?: base.weightKg,
        heightCm = profile.heightCm ?: base.heightCm,
        sex = profile.sex ?: base.sex,
        age = profile.age() ?: base.age,
        variant = 0,
    )
}

private fun save(context: Context, plan: GeneratedPlan, request: PlanRequest) {
    // Do último para o primeiro: o "A" fica no topo da lista.
    plan.toWorkouts().asReversed().forEach { AppRepository.saveWorkout(it) }
    val p = AppRepository.profile.value
    AppRepository.saveProfile(
        p.copy(
            weightKg = request.weightKg ?: p.weightKg,
            heightCm = request.heightCm ?: p.heightCm,
            sex = request.sex ?: p.sex,
            birthYear = request.age?.let { LocalDate.now().year - it } ?: p.birthYear,
            weeklyGoal = request.daysPerWeek,
        ),
    )
    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_LAST, PlanJson.toJson(request)).apply()
}

// ---------------------------------------------------------------------------- Passos

@Composable
private fun GoalStep(r: PlanRequest, onChange: (PlanRequest) -> Unit) {
    Question("Qual é o seu objetivo principal?", "Escolha um. O treino, as séries e o descanso mudam conforme a resposta.")
    Goal.entries.forEach { g ->
        OptionCard(
            title = g.label,
            description = g.description,
            selected = r.goal == g,
            onClick = { onChange(withGoal(r, g)) },
        )
    }
}

@Composable
private fun ExperienceStep(r: PlanRequest, onChange: (PlanRequest) -> Unit) {
    Question("Há quanto tempo você treina?", "Iniciantes recebem exercícios mais simples e guiados por máquina.")
    Experience.entries.forEach { e ->
        OptionCard(e.label, e.description, r.experience == e, onClick = { onChange(r.copy(experience = e)) })
    }
    if (r.goal != Goal.MOBILIDADE) {
        Question("Quer priorizar alguma parte do corpo?", null)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Focus.entries.forEach { f ->
                Pill(text = f.label, selected = r.focus == f, onClick = { onChange(r.copy(focus = f)) })
            }
        }
    }
}

private val WEEKDAY_SHORT = listOf("Seg", "Ter", "Qua", "Qui", "Sex", "Sáb", "Dom")

@Composable
private fun RoutineStep(r: PlanRequest, onChange: (PlanRequest) -> Unit) {
    Question("Quantas vezes por semana você vai treinar?", "O app escolhe a divisão dos treinos por aqui. Pode ajustar os dias abaixo.")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        (PlanRequest.MIN_DAYS..PlanRequest.MAX_DAYS).forEach { n ->
            Pill(
                text = "$n dias",
                selected = r.weekdays.size == n,
                onClick = { onChange(r.copy(weekdays = PlanRequest.defaultWeekdays(n))) },
            )
        }
    }
    Text("Quais dias?", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = Spacing.sm))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        WEEKDAY_SHORT.forEachIndexed { i, label ->
            val day = i + 1
            val on = day in r.weekdays
            Pill(
                text = label,
                selected = on,
                onClick = {
                    val next = if (on) r.weekdays - day else r.weekdays + day
                    if (next.size in PlanRequest.MIN_DAYS..PlanRequest.MAX_DAYS) onChange(r.copy(weekdays = next))
                },
            )
        }
    }
    Hint("Entre ${PlanRequest.MIN_DAYS} e ${PlanRequest.MAX_DAYS} dias. Um dia de descanso entre os treinos ajuda a recuperar.")

    Question("Quanto tempo você tem por treino?", "Contando o aquecimento. O app corta ou acrescenta exercícios para caber.")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        PlanRequest.MINUTE_OPTIONS.forEach { m ->
            Pill(text = "$m min", selected = r.minutes == m, onClick = { onChange(r.copy(minutes = m)) })
        }
    }
}

@Composable
private fun PlaceStep(r: PlanRequest, profile: UserProfile, onEditGym: () -> Unit, onChange: (PlanRequest) -> Unit) {
    Question("Quais equipamentos você tem?", "Só entram exercícios que dá para fazer com o que você tem.")
    EquipmentPreset.entries.forEach { p ->
        val description = if (p == EquipmentPreset.MINHA_ACADEMIA) {
            if (profile.availableEquipment.isEmpty()) "Você ainda não marcou nada: conta como academia completa."
            else "${profile.availableEquipment.size} equipamentos marcados no seu perfil."
        } else {
            p.description
        }
        OptionCard(p.label, description, r.preset == p, onClick = {
            onChange(r.copy(preset = p))
            // Sem nada marcado ainda, "Minha academia" já abre a lista para marcar.
            if (p == EquipmentPreset.MINHA_ACADEMIA && profile.availableEquipment.isEmpty()) onEditGym()
        }) {
            if (p == EquipmentPreset.MINHA_ACADEMIA) {
                TextButton(onClick = {
                    onChange(r.copy(preset = p))
                    onEditGym()
                }) { Text(if (profile.availableEquipment.isEmpty()) "Marcar meus equipamentos" else "Editar lista de equipamentos", color = BrandBlueLight) }
            }
        }
    }
}

@Composable
private fun LimitationsQuestion(r: PlanRequest, onChange: (PlanRequest) -> Unit) {
    Question("Tem alguma dor ou limitação?", "O app tira os exercícios que mais forçam essas regiões.")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Pill(text = "Nenhuma", selected = r.limitations.isEmpty(), onClick = { onChange(r.copy(limitations = emptySet())) })
        Limitation.entries.forEach { l ->
            val on = l in r.limitations
            Pill(
                text = l.label,
                selected = on,
                onClick = { onChange(r.copy(limitations = if (on) r.limitations - l else r.limitations + l)) },
            )
        }
    }
    if (r.limitations.isNotEmpty()) {
        Hint("Dor que não passa precisa de avaliação de um médico ou fisioterapeuta. Pare o exercício se doer.")
    }
}

@Composable
private fun BodyStep(r: PlanRequest, onChange: (PlanRequest) -> Unit) {
    var editing by remember { mutableStateOf<NumberField?>(null) }

    Question("Sobre você", "Usamos para calcular calorias e se o prazo é realista. Fica só no seu celular.")
    NumberStepper(
        value = r.weightKg ?: 70.0,
        onValueChange = { onChange(r.copy(weightKg = it)) },
        step = 0.5, min = 30.0, max = 250.0,
        label = "Peso atual", unit = "kg",
        onValueClick = { editing = NumberField.WEIGHT },
    )
    NumberStepper(
        value = r.heightCm ?: 170,
        onValueChange = { onChange(r.copy(heightCm = it)) },
        min = 120, max = 230,
        label = "Altura", unit = "cm",
        onValueClick = { editing = NumberField.HEIGHT },
    )
    NumberStepper(
        value = r.age ?: 30,
        onValueChange = { onChange(r.copy(age = it)) },
        min = 14, max = 95,
        label = "Idade", unit = "anos",
        onValueClick = { editing = NumberField.AGE },
    )
    Text("Sexo", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Sex.entries.forEach { s -> Pill(text = s.label, selected = r.sex == s, onClick = { onChange(r.copy(sex = s)) }) }
    }

    Question("Sua meta", null)
    if (r.goal.usesTargetWeight) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = Dimens.touch)
                .clickable(role = Role.Switch) {
                    onChange(r.copy(targetWeightKg = if (r.targetWeightKg == null) defaultTarget(r) else null))
                },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Tenho um peso que quero alcançar", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Switch(
                checked = r.targetWeightKg != null,
                onCheckedChange = null,
                colors = SwitchDefaults.colors(checkedTrackColor = BrandBlue),
            )
        }
        val target = r.targetWeightKg
        if (target != null) {
            NumberStepper(
                value = target,
                onValueChange = { onChange(r.copy(targetWeightKg = it)) },
                step = 0.5, min = 30.0, max = 250.0,
                label = "Peso-alvo", unit = "kg",
                onValueClick = { editing = NumberField.TARGET },
            )
        }
    }
    NumberStepper(
        value = r.weeks,
        onValueChange = { onChange(r.copy(weeks = it)) },
        min = 2, max = 104,
        label = "Em quanto tempo quer chegar lá?", unit = if (r.weeks == 1) "semana" else "semanas",
        onValueClick = { editing = NumberField.WEEKS },
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        listOf(4 to "1 mês", 8 to "2 meses", 12 to "3 meses", 26 to "6 meses", 52 to "1 ano").forEach { (w, label) ->
            Pill(text = label, selected = r.weeks == w, onClick = { onChange(r.copy(weeks = w)) })
        }
    }
    Hint("Até ${dateIn(r.weeks)}.")

    editing?.let { field ->
        NumberInputDialog(
            field = field,
            current = when (field) {
                NumberField.WEIGHT -> r.weightKg ?: 70.0
                NumberField.TARGET -> r.targetWeightKg ?: defaultTarget(r)
                NumberField.HEIGHT -> (r.heightCm ?: 170).toDouble()
                NumberField.AGE -> (r.age ?: 30).toDouble()
                NumberField.WEEKS -> r.weeks.toDouble()
            },
            onDone = { v ->
                editing = null
                if (v != null) {
                    onChange(
                        when (field) {
                            NumberField.WEIGHT -> r.copy(weightKg = v.coerceIn(30.0, 250.0))
                            NumberField.TARGET -> r.copy(targetWeightKg = v.coerceIn(30.0, 250.0))
                            NumberField.HEIGHT -> r.copy(heightCm = v.toInt().coerceIn(120, 230))
                            NumberField.AGE -> r.copy(age = v.toInt().coerceIn(14, 95))
                            NumberField.WEEKS -> r.copy(weeks = v.toInt().coerceIn(2, 104))
                        },
                    )
                }
            },
        )
    }
}

private fun defaultTarget(r: PlanRequest): Double {
    val w = r.weightKg ?: 70.0
    return when (r.goal) {
        Goal.HIPERTROFIA -> w + 3.0
        Goal.EMAGRECER -> w - 5.0
        else -> w - 2.0
    }
}

private fun dateIn(weeks: Int): String =
    LocalDate.now().plusWeeks(weeks.toLong()).format(DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", Locale.forLanguageTag("pt-BR")))

private enum class NumberField(val label: String, val unit: String, val decimals: Boolean) {
    WEIGHT("Peso atual", "kg", true),
    TARGET("Peso-alvo", "kg", true),
    HEIGHT("Altura", "cm", false),
    AGE("Idade", "anos", false),
    WEEKS("Prazo", "semanas", false),
}

@Composable
private fun NumberInputDialog(field: NumberField, current: Double, onDone: (Double?) -> Unit) {
    val initial = if (field.decimals) {
        if (current == Math.floor(current)) current.toLong().toString() else current.toString().replace('.', ',')
    } else {
        current.toLong().toString()
    }
    var text by remember { mutableStateOf(initial) }
    val parsed = text.trim().replace(',', '.').toDoubleOrNull()
    AlertDialog(
        onDismissRequest = { onDone(null) },
        title = { Text(field.label) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { v -> text = v.filter { it.isDigit() || it == ',' || it == '.' }.take(6) },
                singleLine = true,
                suffix = { Text(field.unit) },
                keyboardOptions = KeyboardOptions(keyboardType = if (field.decimals) KeyboardType.Decimal else KeyboardType.Number),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = BrandBlue, cursorColor = BrandBlue),
            )
        },
        confirmButton = {
            TextButton(onClick = { onDone(parsed) }, enabled = parsed != null) { Text("OK", color = BrandBlueLight) }
        },
        dismissButton = {
            TextButton(onClick = { onDone(null) }) { Text("Cancelar", color = TextSecondary) }
        },
    )
}

// ---------------------------------------------------------------------------- Resultado

@Composable
private fun ResultStep(plan: GeneratedPlan, onChange: (PlanRequest) -> Unit, onOpenExercise: (String) -> Unit) {
    val r = plan.request
    val a = plan.analysis
    val color = feasibilityColor(a.feasibility)

    // Leitura da meta.
    Card(
        colors = CardDefaults.cardColors(containerColor = CardBg),
        border = BorderStroke(Dimens.stroke, color.copy(alpha = 0.6f)),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(Modifier.padding(Spacing.md), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Icon(
                    if (a.feasibility == Feasibility.REALISTA) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                    contentDescription = null,
                    tint = legibleAccent(color),
                    modifier = Modifier.size(20.dp),
                )
                Text(a.feasibility.label.uppercase(), style = MaterialTheme.typography.labelMedium, color = legibleAccent(color))
            }
            Text(a.headline, style = MaterialTheme.typography.titleLarge)
            a.details.forEach { Bullet(it) }
            val suggestedWeeks = a.suggestedWeeks
            if (suggestedWeeks != null && suggestedWeeks != r.weeks) {
                PrimaryButton(
                    text = "Usar ${GoalCheck.weeksText(suggestedWeeks)}",
                    onClick = { onChange(r.copy(weeks = suggestedWeeks.coerceIn(2, 104), variant = r.variant)) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            val suggestedTarget = a.suggestedTargetKg
            if (suggestedTarget != null) {
                PrimaryButton(
                    text = "Mirar em ${GoalCheck.kg(suggestedTarget)}",
                    onClick = { onChange(r.copy(targetWeightKg = suggestedTarget)) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    // Números do dia a dia.
    val kcal = a.kcalPerDay ?: a.maintenanceKcal
    if (kcal != null || a.proteinG != null) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            StatTile(
                label = if (a.kcalPerDay != null) "Comer por dia" else "Seu gasto/dia",
                value = kcal?.let { formatInt(it) },
                unit = "kcal",
                accent = Ember,
                modifier = Modifier.weight(1f),
            )
            StatTile(
                label = "Proteína/dia",
                value = a.proteinG?.let { "${it.first}–${it.last}" },
                unit = "g",
                modifier = Modifier.weight(1f),
            )
        }
        a.weeklyChangeKg?.let { w ->
            Hint(
                (if (w < 0) "Ritmo: perder " else "Ritmo: ganhar ") + GoalCheck.kg(kotlin.math.abs(w)) + " por semana. " +
                    "Calorias e proteína são estimativas; um nutricionista ajusta para você.",
            )
        }
    }

    // Divisão.
    SectionTitle("Sua divisão: ${plan.splitName}")
    Text(plan.splitWhy, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
    plan.warnings.forEach { Bullet(it, color = Warning) }

    var expanded by rememberSaveable { mutableIntStateOf(0) }
    plan.days.forEachIndexed { i, d ->
        DayCard(
            day = d,
            expanded = expanded == i,
            onToggle = { expanded = if (expanded == i) -1 else i },
            onOpenExercise = onOpenExercise,
        )
    }

    // Linha do tempo.
    SectionTitle("Como vão ser as ${GoalCheck.weeksText(r.weeks)}")
    a.phases.forEach { ph ->
        Column(Modifier.padding(bottom = Spacing.xs)) {
            Text(ph.title, style = MaterialTheme.typography.titleSmall, color = BrandBlueLight)
            Text(ph.text, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
    }
    Hint("Os treinos ficam salvos na aba Treinos e podem ser editados como qualquer outro. Este plano orienta, mas não substitui um profissional de educação física.")
}

@Composable
private fun DayCard(day: GeneratedDay, expanded: Boolean, onToggle: () -> Unit, onOpenExercise: (String) -> Unit) {
    val color = workoutColor(day.colorIndex)
    val days = day.weekdays.sorted().joinToString(", ") { WEEKDAY_SHORT[it - 1] }
    Card(
        colors = CardDefaults.cardColors(containerColor = CardBg),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(Spacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(day.name, style = MaterialTheme.typography.titleMedium, color = legibleAccent(color), maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${day.items.size} exercícios · ~${day.estimatedMinutes} min" + if (days.isNotEmpty()) " · $days" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
                Icon(
                    if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) "Recolher" else "Ver exercícios",
                    tint = TextSecondary,
                )
            }
            if (expanded) {
                Column(Modifier.padding(start = Spacing.md, end = Spacing.md, bottom = Spacing.md)) {
                    day.items.forEach { item -> ItemRow(item, onOpenExercise) }
                }
            }
        }
    }
}

@Composable
private fun ItemRow(item: WorkoutItem, onOpenExercise: (String) -> Unit) {
    val ex = ExerciseCatalog.byId(item.exerciseId)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.touch)
            .clickable { onOpenExercise(item.exerciseId) }
            .padding(vertical = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(ex?.name ?: item.exerciseId, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
            Text(doseText(item), style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            if (item.notes.isNotBlank()) {
                Text(item.notes, style = MaterialTheme.typography.bodySmall, color = TextTertiary)
            }
        }
        if (item.supersetGroup != null) {
            Text("BI-SET", style = MaterialTheme.typography.labelSmall, color = BrandBlueLight, modifier = Modifier.padding(start = Spacing.sm))
        }
    }
}

/** "3 × 8–12 · descanso 90 s", "1 × 20 min", com o aquecimento na frente. */
private fun doseText(item: WorkoutItem): String {
    val warm = item.sets.count { it.type == SetType.AQUECIMENTO }
    val work = item.sets.filter { it.type != SetType.AQUECIMENTO }
    val s = work.firstOrNull() ?: return ""
    val what = when {
        s.seconds != null && s.seconds >= 120 -> "${s.seconds / 60} min"
        s.seconds != null -> "${s.seconds} s"
        s.repsMax != null && s.repsMax != s.reps -> "${s.reps}–${s.repsMax}"
        else -> "${s.reps ?: "—"}"
    }
    val parts = mutableListOf<String>()
    if (warm > 0) parts += "$warm aquec."
    parts += if (work.size == 1 && s.seconds != null && s.seconds >= 120) what else "${work.size} × $what"
    if (item.restSec > 0 && !(work.size == 1 && s.seconds != null)) parts += "descanso ${item.restSec} s"
    return parts.joinToString(" · ")
}

private fun formatInt(v: Int): String = String.format(Locale.forLanguageTag("pt-BR"), "%,d", v)

private fun feasibilityColor(f: Feasibility): Color = when (f) {
    Feasibility.REALISTA -> Success
    Feasibility.PUXADO -> Warning
    Feasibility.IRREAL -> Warning
    Feasibility.NAO_RECOMENDADO -> Danger
}

// ---------------------------------------------------------------------------- Peças

@Composable
private fun Question(title: String, subtitle: String?) {
    Column(Modifier.padding(top = Spacing.sm)) {
        Text(title, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
        if (subtitle != null) {
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary, modifier = Modifier.padding(top = Spacing.xs))
        }
    }
}

/** Link para o passo opcional, no fim da terceira pergunta. */
@Composable
private fun DetailsShortcut(onClick: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = CardBg),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth().padding(top = Spacing.sm).clickable(onClick = onClick),
    ) {
        Row(Modifier.padding(Spacing.md), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Quer deixar ainda mais certeiro?", style = MaterialTheme.typography.titleSmall)
                Text(
                    "Opcional: experiência, dores, peso e prazo da meta.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = BrandBlueLight)
        }
    }
}

@Composable
private fun Hint(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = TextTertiary)
}

@Composable
private fun Bullet(text: String, color: Color = TextSecondary) {
    Row {
        Text("•", color = color, modifier = Modifier.padding(end = Spacing.sm))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = color)
    }
}

@Composable
private fun OptionCard(
    title: String,
    description: String,
    selected: Boolean,
    onClick: () -> Unit,
    icon: ImageVector? = null,
    extra: @Composable () -> Unit = {},
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = if (selected) BrandBlue.copy(alpha = 0.12f) else CardBg),
        border = BorderStroke(if (selected) Dimens.strokeSelected else Dimens.stroke, if (selected) BrandBlue else OutlineColor),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .semantics { this.selected = selected },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .clickable(role = Role.RadioButton, onClick = onClick)
                .padding(Spacing.md),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                if (icon != null) Icon(icon, contentDescription = null, tint = BrandBlueLight)
                Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                if (selected) Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(22.dp))
            }
            Text(description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary, modifier = Modifier.padding(top = Spacing.xs))
            extra()
        }
    }
}
