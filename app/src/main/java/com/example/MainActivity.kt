package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.screens.*
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.GameViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: GameViewModel = viewModel()
            val isNightMode by viewModel.isNightMode.collectAsState()
            MyApplicationTheme(darkTheme = isNightMode) {
                val navController = rememberNavController()

                NavHost(
                    navController = navController,
                    startDestination = "dashboard"
                ) {
                    composable("dashboard") {
                        DashboardScreen(
                            viewModel = viewModel,
                            onNavigateToPlayers = { navController.navigate("players_setup") },
                            onNavigateToRoles = { navController.navigate("roles_setup") },
                            onNavigateToSettings = { navController.navigate("settings") },
                            onContinueGame = { phase ->
                                val route = when (phase) {
                                    "day" -> "day_main"
                                    "night-queue" -> "night_queue"
                                    "night-action" -> "night_action"
                                    "morning" -> "morning_report"
                                    else -> "day_main"
                                }
                                navController.navigate(route)
                            }
                        )
                    }

                    composable("players_setup") {
                        PlayersSetupScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() },
                            onNavigateToDistribute = { navController.navigate("distribute") }
                        )
                    }

                    composable("distribute") {
                        DistributeScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() },
                            onNavigateToReveal = { navController.navigate("reveal") }
                        )
                    }

                    composable("reveal") {
                        RevealScreen(
                            viewModel = viewModel,
                            onBack = { navController.navigate("players_setup") { popUpTo("dashboard") } },
                            onStartGame = { navController.navigate("day_main") { popUpTo("dashboard") } }
                        )
                    }

                    composable("day_main") {
                        DayMainScreen(
                            viewModel = viewModel,
                            onNavigateBackToMenu = { navController.navigate("dashboard") { popUpTo("dashboard") } },
                            onNavigateToVote = { navController.navigate("vote_main") },
                            onNavigateToTimers = { navController.navigate("timers") },
                            onNavigateToReports = { viewModel.startNightPhase { navController.navigate("night_queue") } }, // Double-duty helper
                            onNavigateToNightQueue = { viewModel.startNightPhase { navController.navigate("night_queue") } }
                        )
                    }

                    composable("timers") {
                        TimersScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable("vote_main") {
                        VoteScreen(
                            viewModel = viewModel,
                            onBack = { navController.navigate("day_main") { popUpTo("day_main") } }
                        )
                    }

                    composable("night_queue") {
                        NightQueueScreen(
                            viewModel = viewModel,
                            onBack = { navController.navigate("day_main") { popUpTo("day_main") } },
                            onStartActions = { navController.navigate("night_action") }
                        )
                    }

                    composable("night_action") {
                        NightActionScreen(
                            viewModel = viewModel,
                            onProgress = { navController.navigate("morning_report") { popUpTo("day_main") } }
                        )
                    }

                    composable("morning_report") {
                        MorningReportScreen(
                            viewModel = viewModel,
                            onBackToDay = { viewModel.nextDayPhase { navController.navigate("day_main") { popUpTo("day_main") } } }
                        )
                    }

                    composable("roles_setup") {
                        RolesSetupScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() },
                            onNavigateToCreateRole = { roleId -> navController.navigate("create_role/$roleId") }
                        )
                    }

                    composable(
                        route = "create_role/{roleId}",
                        arguments = listOf(navArgument("roleId") { type = NavType.StringType })
                    ) { backStackEntry ->
                        val roleId = backStackEntry.arguments?.getString("roleId") ?: "new"
                        CreateRoleScreen(
                            viewModel = viewModel,
                            roleId = roleId,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable("settings") {
                        SettingsScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable("win_screen") {
                        WinScreen(
                            viewModel = viewModel,
                            onNewGame = {
                                viewModel.resetGame()
                                navController.navigate("players_setup") { popUpTo("dashboard") }
                            },
                            onReturnToGame = {
                                viewModel.setWinnerScreenActive(true)
                                navController.navigate("day_main") { popUpTo("day_main") }
                            },
                            onReturnToMenu = {
                                viewModel.resetGame()
                                navController.navigate("dashboard") { popUpTo("dashboard") }
                            }
                        )
                    }
                }
            }
        }
    }
}
