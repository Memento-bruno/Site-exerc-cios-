package br.com.rumoaos5km.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import br.com.rumoaos5km.data.store.AppRepository
import br.com.rumoaos5km.ui.builder.WorkoutBuilderScreen
import br.com.rumoaos5km.ui.history.HistoryScreen
import br.com.rumoaos5km.ui.home.HomeScreen
import br.com.rumoaos5km.ui.library.ExerciseDetailScreen
import br.com.rumoaos5km.ui.library.LibraryScreen
import br.com.rumoaos5km.ui.report.ReportScreen
import br.com.rumoaos5km.ui.session.ActiveSessionBar
import br.com.rumoaos5km.ui.session.SessionScreen
import br.com.rumoaos5km.ui.settings.SettingsScreen
import br.com.rumoaos5km.ui.workouts.WorkoutsScreen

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
    fun exercise(id: String) = "exercicio/$id"
    fun builder(id: String?) = if (id == null) "montar" else "montar?id=$id"
    fun report(id: String) = "relatorio/$id"
}

@Composable
fun RumoApp() {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val current = backStack?.destination
    val onTab = Tab.entries.any { t -> current?.hierarchy?.any { it.route == t.route } == true }

    /** Abre o treino ao vivo; começa um novo se não houver treino em andamento. */
    fun startWorkout(workoutId: String?) {
        if (AppRepository.active.value == null) {
            AppRepository.startSession(workoutId?.let { AppRepository.workout(it) })
        }
        nav.navigate(Routes.SESSION) { launchSingleTop = true }
    }

    Scaffold(
        bottomBar = {
            if (onTab) {
                Column {
                    ActiveSessionBar(onOpen = { nav.navigate(Routes.SESSION) { launchSingleTop = true } })
                    NavigationBar {
                        Tab.entries.forEach { tab ->
                            val selected = current?.hierarchy?.any { it.route == tab.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { nav.goToTab(tab) },
                                icon = { Icon(if (selected) tab.selectedIcon else tab.icon, contentDescription = null) },
                                label = { Text(tab.label) },
                            )
                        }
                    }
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
                    onOpenSession = { nav.navigate(Routes.SESSION) { launchSingleTop = true } },
                    onOpenWorkouts = { nav.goToTab(Tab.Treinos) },
                    onOpenHistory = { nav.goToTab(Tab.Historico) },
                    onOpenReport = { nav.navigate(Routes.report(it)) },
                )
            }
            composable(Tab.Treinos.route) {
                WorkoutsScreen(
                    onCreate = { nav.navigate(Routes.builder(null)) },
                    onEdit = { nav.navigate(Routes.builder(it)) },
                    onStart = ::startWorkout,
                )
            }
            composable(Tab.Exercicios.route) {
                LibraryScreen(onOpenExercise = { nav.navigate(Routes.exercise(it)) })
            }
            composable(Tab.Historico.route) {
                HistoryScreen(onOpenSession = { nav.navigate(Routes.report(it)) })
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

private fun NavHostController.goToTab(tab: Tab) {
    navigate(tab.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
