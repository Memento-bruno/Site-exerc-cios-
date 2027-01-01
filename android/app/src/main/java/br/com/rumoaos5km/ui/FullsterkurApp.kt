package br.com.rumoaos5km.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import br.com.rumoaos5km.data.model.WorkoutSession
import br.com.rumoaos5km.data.store.AppRepository
import br.com.rumoaos5km.domain.Stats
import br.com.rumoaos5km.notify.RestAlarm
import br.com.rumoaos5km.ui.builder.WorkoutBuilderScreen
import br.com.rumoaos5km.ui.history.HistoryScreen
import br.com.rumoaos5km.ui.home.HomeScreen
import br.com.rumoaos5km.ui.library.ExerciseDetailScreen
import br.com.rumoaos5km.ui.library.LibraryScreen
import br.com.rumoaos5km.ui.plan.PlanWizardScreen
import br.com.rumoaos5km.domain.plan.Goal
import br.com.rumoaos5km.ui.report.ReportScreen
import br.com.rumoaos5km.ui.session.ActiveSessionBar
import br.com.rumoaos5km.ui.session.SessionScreen
import br.com.rumoaos5km.ui.session.SetTimerStore
import br.com.rumoaos5km.ui.settings.SettingsScreen
import br.com.rumoaos5km.ui.theme.BrandBlue
import br.com.rumoaos5km.ui.theme.BrandBlueLight
import br.com.rumoaos5km.ui.theme.Danger
import br.com.rumoaos5km.ui.theme.SurfaceLow
import br.com.rumoaos5km.ui.theme.TextPrimary
import br.com.rumoaos5km.ui.theme.TextSecondary
import br.com.rumoaos5km.ui.theme.onFill
import br.com.rumoaos5km.ui.workouts.WorkoutsScreen
import br.com.rumoaos5km.ui.drills.DrillSportScreen
import br.com.rumoaos5km.ui.drills.DrillsHomeScreen
import br.com.rumoaos5km.ui.run.RunPlanScreen
import br.com.rumoaos5km.data.catalog.Sport
import br.com.rumoaos5km.data.model.Workout
import java.time.Duration
import java.time.Instant

/** As abas da barra inferior, na ordem. */
enum class Tab(val route: String, val label: String, val icon: ImageVector, val selectedIcon: ImageVector) {
    Inicio("inicio", "Início", Icons.Outlined.Home, Icons.Filled.Home),
    Treinos("treinos", "Treinos", Icons.AutoMirrored.Outlined.List, Icons.AutoMirrored.Filled.List),
    Exercicios("exercicios", "Exercícios", Icons.Outlined.FitnessCenter, Icons.Filled.FitnessCenter),
    Historico("historico", "Histórico", Icons.Outlined.CalendarMonth, Icons.Filled.CalendarMonth),
    Perfil("perfil", "Perfil", Icons.Outlined.Person, Icons.Filled.Person),
}

/** Rotas fora das abas. */
object Routes {
    const val EXERCISE = "exercicio/{id}"
    const val BUILDER = "montar?id={id}"
    const val SESSION = "sessao"
    const val REPORT = "relatorio/{id}"
    const val PLAN = "sob-medida?objetivo={objetivo}"
    fun plan(goal: Goal? = null) = if (goal == null) "sob-medida" else "sob-medida?objetivo=${goal.name}"
    const val DRILLS = "drills"
    const val DRILL_SPORT = "drills/{sport}"
    const val RUN_PLAN = "corrida-plano"
    fun drillSport(s: Sport) = "drills/${s.name}"
    fun exercise(id: String) = "exercicio/$id"
    fun builder(id: String?) = if (id == null) "montar" else "montar?id=$id"
    fun report(id: String) = "relatorio/$id"
}

/**
 * Navegação do app. [openSessionRequest] muda (cresce) cada vez que a pessoa toca na notificação do
 * descanso: com treino em andamento, o app vai direto para a tela do treino.
 */
@Composable
fun FullsterkurApp(openSessionRequest: Int = 0) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val current = backStack?.destination
    val onTab = Tab.entries.any { t -> current?.hierarchy?.any { it.route == t.route } == true }

    val context = LocalContext.current

    // Pedido feito com um treino já aberto: guarda qual treino a pessoa quer começar até ela decidir.
    var pendingStart by remember { mutableStateOf<PendingStart?>(null) }

    // O resultado não importa: negar só tira a contagem na tela bloqueada, o treino segue normal.
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    fun openSession() {
        nav.navigate(Routes.SESSION) { launchSingleTop = true }
    }

    // Veio da notificação do descanso: abre o treino (se ele ainda existir).
    LaunchedEffect(openSessionRequest) {
        if (openSessionRequest > 0 && AppRepository.active.value != null) {
            runCatching { openSession() }
        }
    }

    /** Android 13+: pede a permissão de notificação uma única vez, no primeiro início de treino. */
    fun askNotificationsOnce() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) return
        val prefs = context.getSharedPreferences(UI_PREFS, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_NOTIFICATION_ASKED, false)) return
        prefs.edit().putBoolean(KEY_NOTIFICATION_ASKED, true).apply()
        runCatching { notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS) }
    }

    fun beginNew(workoutId: String?, built: Workout? = null) {
        askNotificationsOnce()
        AppRepository.startSession(built ?: workoutId?.let { AppRepository.workout(it) })
        openSession()
    }

    /**
     * Abre o treino ao vivo. Sem treino em andamento, começa o pedido. Com o mesmo treino já aberto,
     * só volta para ele. Com outro treino aberto, nunca começa sem perguntar.
     */
    fun startWorkout(workoutId: String?) {
        val active = AppRepository.active.value
        when {
            active == null -> beginNew(workoutId)
            active.workoutId == workoutId -> openSession()
            else -> pendingStart = PendingStart(workoutId)
        }
    }

    /** Começa um treino montado na hora (plano de corrida), que não está salvo em Treinos. */
    fun startBuilt(w: Workout) {
        val active = AppRepository.active.value
        when {
            active == null -> beginNew(w.id, w)
            active.workoutId == w.id -> openSession()
            else -> pendingStart = PendingStart(w.id, w)
        }
    }

    val activeSession by AppRepository.active.collectAsStateWithLifecycle()
    val pending = pendingStart
    val openSessionNow = activeSession
    // Se o treino aberto terminou enquanto o diálogo estava na tela, não há o que perguntar.
    if (pending != null && openSessionNow != null) {
        val target = pending.built?.name ?: pending.workoutId?.let { AppRepository.workout(it)?.name } ?: "Treino livre"
        ActiveWorkoutDialog(
            active = openSessionNow,
            targetName = target,
            onContinue = {
                pendingStart = null
                openSession()
            },
            onDiscardAndStart = {
                pendingStart = null
                // O descanso e o cronômetro do treino descartado não podem tocar no treino novo.
                RestAlarm.cancel(context)
                RestAlarm.clearEnd(context)
                SetTimerStore.clear()
                AppRepository.discardActive()
                beginNew(pending.workoutId, pending.built)
            },
            onDismiss = { pendingStart = null },
        )
    }

    Scaffold(
        bottomBar = {
            if (onTab) {
                Column {
                    // No Início o cartão "Treino em andamento" já mostra o treino aberto: sem faixa repetida.
                    if (current?.hierarchy?.any { it.route == Tab.Inicio.route } != true) ActiveSessionBar(onOpen = ::openSession)
                    PillNavBar(
                        selected = { tab -> current?.hierarchy?.any { it.route == tab.route } == true },
                        onSelect = { nav.goToTab(it) },
                    )
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = Tab.Inicio.route,
            modifier = Modifier.padding(padding),
        ) {
            composable(Tab.Inicio.route) {
                HomeScreen(
                    onStartWorkout = ::startWorkout,
                    onOpenSession = ::openSession,
                    onOpenWorkouts = { nav.goToTab(Tab.Treinos) },
                    onOpenHistory = { nav.goToTab(Tab.Historico) },
                    onOpenReport = { nav.navigate(Routes.report(it)) },
                    onCreateWorkout = { nav.navigate(Routes.builder(null)) },
                    onTailoredPlan = { nav.navigate(Routes.plan(it)) },
                )
            }
            composable(Tab.Treinos.route) {
                WorkoutsScreen(
                    onCreate = { nav.navigate(Routes.builder(null)) },
                    onGenerate = { nav.navigate(Routes.plan()) },
                    onRunPlan = { nav.navigate(Routes.RUN_PLAN) },
                    onEdit = { nav.navigate(Routes.builder(it)) },
                    onStart = ::startWorkout,
                )
            }
            composable(Tab.Exercicios.route) {
                LibraryScreen(
                    onOpenExercise = { nav.navigate(Routes.exercise(it)) },
                    onOpenDrills = { nav.navigate(Routes.DRILLS) },
                )
            }
            composable(Tab.Historico.route) {
                HistoryScreen(
                    onOpenSession = { nav.navigate(Routes.report(it)) },
                    onStartWorkout = { nav.goToTab(Tab.Treinos) },
                )
            }
            composable(Tab.Perfil.route) { SettingsScreen() }

            composable(Routes.EXERCISE) { entry ->
                ExerciseDetailScreen(
                    exerciseId = entry.arguments?.getString("id").orEmpty(),
                    onBack = { nav.popBackStack() },
                    onOpenExercise = { nav.navigate(Routes.exercise(it)) },
                )
            }
            composable(
                Routes.BUILDER,
                arguments = listOf(navArgument("id") { type = NavType.StringType; nullable = true; defaultValue = null }),
            ) { entry ->
                WorkoutBuilderScreen(
                    workoutId = entry.arguments?.getString("id"),
                    onBack = { nav.popBackStack() },
                    onOpenExercise = { nav.navigate(Routes.exercise(it)) },
                )
            }
            composable(
                Routes.PLAN,
                arguments = listOf(navArgument("objetivo") { type = NavType.StringType; nullable = true; defaultValue = null }),
            ) { entry ->
                val goal = Goal.entries.firstOrNull { it.name == entry.arguments?.getString("objetivo") }
                PlanWizardScreen(
                    onBack = { nav.popBackStack() },
                    // Depois de montado, o plano fica na aba Treinos (o Início mostra o treino do dia).
                    // Fecha o questionário antes: senão ele volta salvo quando a pessoa toca em Início.
                    onSaved = {
                        nav.popBackStack()
                        nav.goToTab(Tab.Treinos)
                    },
                    onOpenExercise = { nav.navigate(Routes.exercise(it)) },
                    initialGoal = goal,
                )
            }
            composable(Routes.DRILLS) {
                DrillsHomeScreen(
                    onBack = { nav.popBackStack() },
                    onOpenSport = { nav.navigate(Routes.drillSport(it)) },
                )
            }
            composable(Routes.DRILL_SPORT) { entry ->
                val sport = Sport.entries.firstOrNull { it.name == entry.arguments?.getString("sport") } ?: Sport.CORRIDA
                DrillSportScreen(
                    sport = sport,
                    onBack = { nav.popBackStack() },
                    onOpenExercise = { nav.navigate(Routes.exercise(it)) },
                    onOpenBuilder = { nav.navigate(Routes.builder(it)) },
                    onOpenRunPlan = { nav.navigate(Routes.RUN_PLAN) },
                )
            }
            composable(Routes.RUN_PLAN) {
                RunPlanScreen(
                    onBack = { nav.popBackStack() },
                    onStart = ::startBuilt,
                )
            }
            composable(Routes.SESSION) {
                SessionScreen(
                    onMinimize = { nav.popBackStack() },
                    onFinished = { id ->
                        nav.navigate(Routes.report(id)) { popUpTo(Routes.SESSION) { inclusive = true } }
                    },
                    onDiscarded = { nav.popBackStack() },
                    onOpenExercise = { nav.navigate(Routes.exercise(it)) },
                )
            }
            composable(Routes.REPORT) { entry ->
                ReportScreen(
                    sessionId = entry.arguments?.getString("id").orEmpty(),
                    onBack = { nav.popBackStack() },
                    onOpenExercise = { nav.navigate(Routes.exercise(it)) },
                )
            }
        }
    }
}

/** Treino que a pessoa pediu para começar enquanto outro estava aberto (null = treino livre). */
private data class PendingStart(val workoutId: String?, val built: Workout? = null)

private const val UI_PREFS = "interface"
private const val KEY_NOTIFICATION_ASKED = "notificacao_pedida"

/** "Você tem um treino em andamento": Continuar / Descartar e começar. Tocar fora cancela. */
@Composable
private fun ActiveWorkoutDialog(
    active: WorkoutSession,
    targetName: String,
    onContinue: () -> Unit,
    onDiscardAndStart: () -> Unit,
    onDismiss: () -> Unit,
) {
    val minutes = Duration.between(active.start, Instant.now()).toMinutes().coerceAtLeast(0)
    val done = active.entries.sumOf { e -> e.sets.count { it.done } }
    val doneText = when (done) {
        0 -> "nenhuma série feita"
        1 -> "1 série feita"
        else -> "$done séries feitas"
    }
    val elapsed = if (minutes < 1) "menos de 1 min" else Stats.formatDuration(minutes * 60)
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.Timer, contentDescription = null, tint = BrandBlueLight) },
        title = { Text("Você tem um treino em andamento") },
        text = {
            Text(
                "\u201c${active.name}\u201d está aberto há $elapsed, com $doneText. " +
                    "Continue de onde parou ou descarte para começar \u201c$targetName\u201d.",
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            TextButton(onClick = onContinue) { Text("Continuar", color = BrandBlueLight) }
        },
        dismissButton = {
            TextButton(onClick = onDiscardAndStart) { Text("Descartar e começar", color = Danger) }
        },
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        shape = MaterialTheme.shapes.large,
    )
}

private fun NavHostController.goToTab(tab: Tab) {
    navigate(tab.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/**
 * Menu em pílula flutuante: a aba ativa vira uma pílula Powder Blue com ícone e nome; as outras só ícone.
 */
@Composable
private fun PillNavBar(selected: (Tab) -> Boolean, onSelect: (Tab) -> Unit) {
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(androidx.compose.ui.graphics.Color.Transparent, br.com.rumoaos5km.ui.theme.RavenBlack)))
            .navigationBarsPadding()
            .padding(start = 14.dp, end = 14.dp, bottom = 14.dp)
            .height(br.com.rumoaos5km.ui.theme.Dimens.navBar)
            .clip(br.com.rumoaos5km.ui.theme.PillShape)
            .background(androidx.compose.ui.graphics.Color(0xF7121A21))
            .border(1.dp, br.com.rumoaos5km.ui.theme.HairlineColor, br.com.rumoaos5km.ui.theme.PillShape)
            .padding(6.dp)
            .selectableGroup(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Tab.entries.forEach { tab ->
            val isSel = selected(tab)
            val weight by androidx.compose.animation.core.animateFloatAsState(if (isSel) 2.4f else 1f, label = "navW")
            Row(
                modifier = Modifier
                    .weight(weight)
                    .fillMaxHeight()
                    .clip(br.com.rumoaos5km.ui.theme.PillShape)
                    .background(if (isSel) BrandBlue else androidx.compose.ui.graphics.Color.Transparent)
                    .selectable(
                        selected = isSel,
                        role = androidx.compose.ui.semantics.Role.Tab,
                        onClick = {
                            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                            onSelect(tab)
                        },
                    )
                    .semantics { contentDescription = tab.label },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(
                    if (isSel) tab.selectedIcon else tab.icon,
                    contentDescription = null,
                    tint = if (isSel) onFill(BrandBlue) else TextSecondary,
                    modifier = Modifier.size(22.dp),
                )
                if (isSel) {
                    Text(
                        tab.label,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold),
                        color = onFill(BrandBlue),
                        maxLines = 1,
                        modifier = Modifier.padding(start = 6.dp),
                    )
                }
            }
        }
    }
}
