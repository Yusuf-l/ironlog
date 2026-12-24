package com.ironlog.fitnesstracker.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.ironlog.fitnesstracker.ui.history.HistoryScreen
import com.ironlog.fitnesstracker.ui.history.HistoryViewModel
import com.ironlog.fitnesstracker.ui.home.HomeScreen
import com.ironlog.fitnesstracker.ui.home.HomeViewModel
import com.ironlog.fitnesstracker.ui.progress.ProgressScreen
import com.ironlog.fitnesstracker.ui.progress.ProgressViewModel
import com.ironlog.fitnesstracker.ui.settings.SettingsScreen
import com.ironlog.fitnesstracker.ui.settings.SettingsViewModel
import com.ironlog.fitnesstracker.ui.theme.SurfaceCard
import com.ironlog.fitnesstracker.ui.workout.WorkoutScreen
import com.ironlog.fitnesstracker.ui.workout.WorkoutViewModel

enum class IronLogDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    HOME("home", "Home", Icons.Default.Home),
    WORKOUT("workout", "Workout", Icons.Default.FitnessCenter),
    HISTORY("history", "History", Icons.Default.History),
    PROGRESS("progress", "Progress", Icons.AutoMirrored.Filled.ShowChart),
    SETTINGS("settings", "Settings", Icons.Default.Settings)
}

@Composable
fun IronLogRootApp() {
    val navController = rememberNavController()
    // Activity-scoped WorkoutViewModel so editing a historical workout from History switches cleanly to Workout tab
    val workoutViewModel: WorkoutViewModel = hiltViewModel()

    fun navigateTopLevel(dest: IronLogDestination) {
        navController.navigate(dest.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    Scaffold(
        bottomBar = {
            NavigationBar(containerColor = SurfaceCard) {
                IronLogDestination.entries.forEach { dest ->
                    val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            if (dest == IronLogDestination.WORKOUT && !selected) {
                                // Clear historical edit mode if user manually taps Workout tab
                                if (workoutViewModel.uiState.value.isHistoricalEdit) {
                                    workoutViewModel.openWorkoutForEdit(null)
                                }
                            }
                            navigateTopLevel(dest)
                        },
                        icon = { Icon(dest.icon, contentDescription = dest.label) },
                        label = { Text(dest.label, maxLines = 1) }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = IronLogDestination.HOME.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(IronLogDestination.HOME.route) {
                val homeVm: HomeViewModel = hiltViewModel()
                HomeScreen(
                    viewModel = homeVm,
                    onNavigateToWorkout = {
                        workoutViewModel.openWorkoutForEdit(null)
                        navigateTopLevel(IronLogDestination.WORKOUT)
                    },
                    onNavigateToHistory = { navigateTopLevel(IronLogDestination.HISTORY) },
                    onNavigateToProgress = { navigateTopLevel(IronLogDestination.PROGRESS) }
                )
            }
            composable(IronLogDestination.WORKOUT.route) {
                WorkoutScreen(
                    viewModel = workoutViewModel,
                    onDoneHistoricalEdit = { navigateTopLevel(IronLogDestination.HISTORY) }
                )
            }
            composable(IronLogDestination.HISTORY.route) {
                val historyVm: HistoryViewModel = hiltViewModel()
                HistoryScreen(
                    viewModel = historyVm,
                    onEditWorkout = { workoutId ->
                        workoutViewModel.openWorkoutForEdit(workoutId)
                        navigateTopLevel(IronLogDestination.WORKOUT)
                    }
                )
            }
            composable(IronLogDestination.PROGRESS.route) {
                val progressVm: ProgressViewModel = hiltViewModel()
                ProgressScreen(viewModel = progressVm)
            }
            composable(IronLogDestination.SETTINGS.route) {
                val settingsVm: SettingsViewModel = hiltViewModel()
                SettingsScreen(viewModel = settingsVm)
            }
        }
    }
}
