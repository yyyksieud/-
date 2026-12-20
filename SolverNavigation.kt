package com.solverai.app.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.History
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
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.solverai.app.ui.screens.CameraScreen
import com.solverai.app.ui.screens.HistoryScreen
import com.solverai.app.ui.screens.SettingsScreen
import com.solverai.app.ui.screens.SolutionDetailScreen
import com.solverai.app.ui.screens.SolveScreen
import com.solverai.app.ui.viewmodel.SolverViewModel

private sealed class Tab(val route: String, val label: String, val icon: ImageVector) {
    data object Solve : Tab("solve", "Решить", Icons.Default.AutoAwesome)
    data object History : Tab("history", "История", Icons.Default.History)
    data object Settings : Tab("settings", "Настройки", Icons.Default.Settings)
}

@Composable
fun SolverNavigation(viewModel: SolverViewModel) {
    val navController = rememberNavController()
    val tabs = listOf(Tab.Solve, Tab.History, Tab.Settings)
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showBottomBar = tabs.any { it.route == currentRoute }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    tabs.forEach { tab ->
                        val selected = navBackStackEntry?.destination?.hierarchy?.any {
                            it.route == tab.route
                        } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(Tab.Solve.route) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Tab.Solve.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Tab.Solve.route) {
                SolveScreen(
                    viewModel = viewModel,
                    onOpenCamera = { navController.navigate("camera") },
                    onSolved = { id -> navController.navigate("detail/$id") },
                    onOpenSettings = { navController.navigate(Tab.Settings.route) }
                )
            }
            composable("camera") {
                CameraScreen(
                    onPhotoCaptured = { uri ->
                        viewModel.onImageSelected(uri)
                        navController.popBackStack()
                    },
                    onClose = { navController.popBackStack() }
                )
            }
            composable(
                route = "detail/{id}",
                arguments = listOf(navArgument("id") { type = NavType.LongType })
            ) { entry ->
                val id = entry.arguments?.getLong("id") ?: 0L
                SolutionDetailScreen(
                    recordId = id,
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onOpenSimplified = { newId -> navController.navigate("detail/$newId") }
                )
            }
            composable(Tab.History.route) {
                HistoryScreen(
                    viewModel = viewModel,
                    onOpenRecord = { record ->
                        viewModel.openRecord(record)
                        navController.navigate("detail/${record.id}")
                    }
                )
            }
            composable(Tab.Settings.route) {
                SettingsScreen(viewModel = viewModel)
            }
        }
    }
}
