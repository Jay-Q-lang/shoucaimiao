package com.shoucaimiao.app.ui.navigation

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.shoucaimiao.app.R
import com.shoucaimiao.app.ui.MainUiState
import com.shoucaimiao.app.ui.MainViewModel
import com.shoucaimiao.app.ui.editor.SubscriptionEditorScreen
import com.shoucaimiao.app.ui.home.HomeScreen
import com.shoucaimiao.app.ui.settings.HealthCheckScreen
import com.shoucaimiao.app.ui.settings.SettingsScreen
import com.shoucaimiao.app.ui.stats.StatsScreen
import com.shoucaimiao.app.ui.urgent.UrgentReportScreen

object AppRoutes {
    const val HOME = "home"
    const val URGENT = "urgent"
    const val STATS = "stats"
    const val SETTINGS = "settings"
    const val HEALTH_CHECK = "health_check"
    const val EDITOR_NEW = "editor/new"
    const val EDITOR_EDIT = "editor/{subId}"

    fun editorEdit(id: Long): String = "editor/$id"
}

private val TOP_LEVEL_ROUTES = setOf(
    AppRoutes.HOME,
    AppRoutes.URGENT,
    AppRoutes.STATS,
    AppRoutes.SETTINGS
)

@Composable
fun ShoucaimiaoNavApp(
    viewModel: MainViewModel,
    openUrgentReportSignal: Int,
    onConsumeUrgentReportSignal: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val toastMsg by viewModel.toastMessage.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val navController = rememberNavController()

    LaunchedEffect(toastMsg) {
        toastMsg?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            viewModel.consumeToast()
        }
    }

    LaunchedEffect(openUrgentReportSignal) {
        if (openUrgentReportSignal > 0) {
            navController.navigate(AppRoutes.URGENT) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
            onConsumeUrgentReportSignal()
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showBottomBar = currentRoute in TOP_LEVEL_ROUTES
    val pendingCount = uiState.pendingSubscriptions.size

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                val homeSelected = navBackStackEntry?.destination?.hierarchy?.any { it.route == AppRoutes.HOME } == true
                val urgentSelected = navBackStackEntry?.destination?.hierarchy?.any { it.route == AppRoutes.URGENT } == true
                val statsSelected = navBackStackEntry?.destination?.hierarchy?.any { it.route == AppRoutes.STATS } == true
                val settingsSelected = navBackStackEntry?.destination?.hierarchy?.any { it.route == AppRoutes.SETTINGS } == true

                NavigationBar {
                    NavigationBarItem(
                        selected = homeSelected,
                        onClick = { navigateTopLevel(AppRoutes.HOME) },
                        icon = {
                            Image(
                                painter = painterResource(id = R.drawable.ic_anime_nav_home),
                                contentDescription = "首页",
                                alpha = if (homeSelected) 1f else 0.65f,
                                modifier = Modifier.size(28.dp)
                            )
                        },
                        label = { Text("首页") }
                    )
                    NavigationBarItem(
                        selected = urgentSelected,
                        onClick = { navigateTopLevel(AppRoutes.URGENT) },
                        icon = {
                            BadgedBox(
                                badge = {
                                    if (pendingCount > 0) {
                                        Badge { Text(pendingCount.toString()) }
                                    }
                                }
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_anime_nav_urgent),
                                    contentDescription = "紧急报告",
                                    alpha = if (urgentSelected) 1f else 0.65f,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        },
                        label = { Text("紧急报告") }
                    )
                    NavigationBarItem(
                        selected = statsSelected,
                        onClick = { navigateTopLevel(AppRoutes.STATS) },
                        icon = {
                            Image(
                                painter = painterResource(id = R.drawable.ic_anime_nav_stats),
                                contentDescription = "统计",
                                alpha = if (statsSelected) 1f else 0.65f,
                                modifier = Modifier.size(28.dp)
                            )
                        },
                        label = { Text("统计") }
                    )
                    NavigationBarItem(
                        selected = settingsSelected,
                        onClick = { navigateTopLevel(AppRoutes.SETTINGS) },
                        icon = {
                            Image(
                                painter = painterResource(id = R.drawable.ic_anime_nav_settings),
                                contentDescription = "设置",
                                alpha = if (settingsSelected) 1f else 0.65f,
                                modifier = Modifier.size(28.dp)
                            )
                        },
                        label = { Text("设置") }
                    )
                }
            }
        }
    ) { shellPadding ->
        NavHost(
            navController = navController,
            startDestination = AppRoutes.HOME,
            modifier = Modifier.padding(bottom = shellPadding.calculateBottomPadding())
        ) {
            composable(AppRoutes.HOME) {
                HomeScreen(
                    uiState = uiState,
                    onAddClick = { navController.navigate(AppRoutes.EDITOR_NEW) },
                    onEditClick = { id -> navController.navigate(AppRoutes.editorEdit(id)) },
                    onOpenUrgentReport = { navigateTopLevel(AppRoutes.URGENT) },
                    onMarkRenewed = viewModel::markRenewed,
                    onMarkCancelled = viewModel::markCancelled,
                    onConfirmAutoRenewed = viewModel::confirmAutoRenewalChecked,
                    onReactivate = viewModel::reactivateSubscription
                )
            }

            composable(AppRoutes.URGENT) {
                UrgentReportScreen(
                    uiState = uiState,
                    onEditSubscription = { id -> navController.navigate(AppRoutes.editorEdit(id)) },
                    onMarkRenewed = viewModel::markRenewed,
                    onMarkCancelled = viewModel::markCancelled,
                    onSnooze = viewModel::snooze
                )
            }

            composable(AppRoutes.STATS) {
                StatsScreen(uiState = uiState)
            }

            composable(AppRoutes.SETTINGS) {
                SettingsScreen(
                    uiState = uiState,
                    onOpenHealthCheck = { navController.navigate(AppRoutes.HEALTH_CHECK) },
                    onUpdateReminderTime = viewModel::updateReminderTime,
                    onSetDailySummaryEnabled = viewModel::setDailySummaryEnabled,
                    onSetThemeMode = viewModel::setThemeMode,
                    onRefreshExchangeRates = viewModel::refreshExchangeRatesNow,
                    onImportSubscriptions = viewModel::replaceOrMergeImportedSubscriptions,
                    onShowMessage = viewModel::showMessage
                )
            }

            composable(AppRoutes.HEALTH_CHECK) {
                HealthCheckScreen(
                    uiState = uiState,
                    onBack = { navController.popBackStack() },
                    onSetAutostartConfirmed = viewModel::setAutostartConfirmed,
                    onSetBadgeConfirmed = viewModel::setBadgeConfirmed,
                    onSetRecentTaskLockConfirmed = viewModel::setRecentTaskLockConfirmed,
                    onSendTestNotification = viewModel::sendTestNotification
                )
            }

            composable(AppRoutes.EDITOR_NEW) {
                SubscriptionEditorScreen(
                    existing = null,
                    today = uiState.today,
                    rateTable = uiState.settings.exchangeRateTable,
                    isRefreshingRates = uiState.isRefreshingRates,
                    onRefreshRates = viewModel::refreshExchangeRatesNow,
                    onBack = { navController.popBackStack() },
                    onSave = { sub ->
                        viewModel.saveSubscription(sub) {
                            navController.popBackStack()
                        }
                    },
                    onDelete = {},
                    onMarkRenewed = viewModel::markRenewed,
                    onMarkCancelled = viewModel::markCancelled
                )
            }

            composable(
                route = AppRoutes.EDITOR_EDIT,
                arguments = listOf(navArgument("subId") { type = NavType.LongType })
            ) { backStackEntry ->
                val subId = backStackEntry.arguments?.getLong("subId") ?: 0L
                val target = uiState.allSubscriptions.firstOrNull { it.id == subId }
                if (target != null) {
                    SubscriptionEditorScreen(
                        existing = target,
                        today = uiState.today,
                        rateTable = uiState.settings.exchangeRateTable,
                        isRefreshingRates = uiState.isRefreshingRates,
                        onRefreshRates = viewModel::refreshExchangeRatesNow,
                        onBack = { navController.popBackStack() },
                        onSave = { sub ->
                            viewModel.saveSubscription(sub) {
                                navController.popBackStack()
                            }
                        },
                        onDelete = { sub ->
                            viewModel.deleteSubscription(sub) {
                                navController.popBackStack()
                            }
                        },
                        onMarkRenewed = viewModel::markRenewed,
                        onMarkCancelled = viewModel::markCancelled
                    )
                }
            }
        }
    }
}
