package com.shoucaimiao.app.ui.navigation

import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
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
import com.shoucaimiao.app.domain.model.MemoTemplate
import com.shoucaimiao.app.ui.MainViewModel
import com.shoucaimiao.app.ui.editor.SubscriptionEditorScreen
import com.shoucaimiao.app.ui.home.HomeScreen
import com.shoucaimiao.app.ui.i18n.LocalAppStrings
import com.shoucaimiao.app.ui.settings.HealthCheckScreen
import com.shoucaimiao.app.ui.settings.SettingsScreen
import com.shoucaimiao.app.ui.stats.StatsScreen
import com.shoucaimiao.app.ui.theme.LocalAlertColors
import com.shoucaimiao.app.ui.urgent.UrgentReportScreen
import com.shoucaimiao.app.ui.vault.VaultAttachmentViewerScreen
import com.shoucaimiao.app.ui.vault.VaultDetailScreen
import com.shoucaimiao.app.ui.vault.VaultEditorScreen
import com.shoucaimiao.app.ui.vault.VaultRootScreen
import com.shoucaimiao.app.ui.vault.VaultViewModel

object AppRoutes {
    const val HOME = "home"
    const val URGENT = "urgent"
    const val MEMO = "memo"
    const val STATS = "stats"
    const val SETTINGS = "settings"
    const val HEALTH_CHECK = "health_check"
    const val EDITOR_NEW = "editor/new"
    const val EDITOR_EDIT = "editor/{subId}"
    const val MEMO_DETAIL = "memo/detail/{memoId}"
    const val MEMO_EDITOR_NEW = "memo/editor/new?template={template}&subId={subId}"
    const val MEMO_EDITOR_EDIT = "memo/editor/{memoId}"
    const val MEMO_VIEWER = "memo/viewer/{memoId}/{attId}"

    fun editorEdit(id: Long): String = "editor/$id"
    fun memoDetail(id: Long): String = "memo/detail/$id"
    fun memoEditorNew(template: MemoTemplate, subId: Long? = null): String =
        "memo/editor/new?template=${template.name}&subId=${subId ?: -1L}"
    fun memoEditorEdit(id: Long): String = "memo/editor/$id"
    fun memoViewer(memoId: Long, attId: String): String = "memo/viewer/$memoId/$attId"
}

private val TOP_LEVEL_ROUTES = setOf(
    AppRoutes.HOME,
    AppRoutes.URGENT,
    AppRoutes.MEMO,
    AppRoutes.STATS,
    AppRoutes.SETTINGS
)

private sealed interface PendingVaultNavigation {
    data class ViewForSubscription(val subId: Long) : PendingVaultNavigation
    data class CreateForSubscription(val subId: Long) : PendingVaultNavigation
}

@Composable
fun ShoucaimiaoNavApp(
    viewModel: MainViewModel,
    vaultViewModel: VaultViewModel,
    openUrgentReportSignal: Int,
    onConsumeUrgentReportSignal: () -> Unit,
    onSecureWindowRequired: (Boolean) -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val vaultState by vaultViewModel.uiState.collectAsStateWithLifecycle()
    val toastMsg by viewModel.toastMessage.collectAsStateWithLifecycle()
    val vaultToastMsg by vaultViewModel.toastMessage.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val alerts = LocalAlertColors.current
    val context = LocalContext.current
    val navController = rememberNavController()
    var pendingVaultNav by remember { mutableStateOf<PendingVaultNavigation?>(null) }

    LaunchedEffect(toastMsg) {
        toastMsg?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            viewModel.consumeToast()
        }
    }

    LaunchedEffect(vaultToastMsg) {
        vaultToastMsg?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            vaultViewModel.consumeToast()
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
    val pendingCount = uiState.urgentBadgeCount

    LaunchedEffect(vaultState.isUnlocked, currentRoute) {
        val isVaultRoute = currentRoute?.startsWith("memo") == true
        onSecureWindowRequired(vaultState.isUnlocked || isVaultRoute)
    }

    LaunchedEffect(vaultState.isUnlocked, vaultState.pendingRecoveryCodeToConfirm, pendingVaultNav) {
        val action = pendingVaultNav
        if (action != null && vaultState.isUnlocked && vaultState.pendingRecoveryCodeToConfirm == null) {
            pendingVaultNav = null
            when (action) {
                is PendingVaultNavigation.ViewForSubscription -> {
                    vaultViewModel.focusSubscriptionMemos(action.subId)
                }

                is PendingVaultNavigation.CreateForSubscription -> {
                    navController.navigate(
                        AppRoutes.memoEditorNew(MemoTemplate.ACCOUNT, action.subId)
                    )
                }
            }
        }
    }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val navItemColors = NavigationBarItemDefaults.colors(
        indicatorColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
        selectedTextColor = MaterialTheme.colorScheme.primary,
        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottomBar) {
                val homeSelected = navBackStackEntry?.destination?.hierarchy?.any { it.route == AppRoutes.HOME } == true
                val urgentSelected = navBackStackEntry?.destination?.hierarchy?.any { it.route == AppRoutes.URGENT } == true
                val memoSelected = navBackStackEntry?.destination?.hierarchy?.any { it.route == AppRoutes.MEMO } == true
                val statsSelected = navBackStackEntry?.destination?.hierarchy?.any { it.route == AppRoutes.STATS } == true
                val settingsSelected = navBackStackEntry?.destination?.hierarchy?.any { it.route == AppRoutes.SETTINGS } == true

                Column {
                    HorizontalDivider(
                        thickness = 0.75.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp
                    ) {
                        NavigationBarItem(
                            selected = homeSelected,
                            onClick = { navigateTopLevel(AppRoutes.HOME) },
                            colors = navItemColors,
                            icon = {
                                PennyCatNavIcon(
                                    resId = R.drawable.ic_anime_nav_home,
                                    contentDescription = strings.navHome,
                                    selected = homeSelected
                                )
                            },
                            label = {
                                Text(
                                    text = strings.navHome,
                                    fontWeight = if (homeSelected) FontWeight.SemiBold else FontWeight.Normal
                                )
                            }
                        )
                        NavigationBarItem(
                            selected = urgentSelected,
                            onClick = { navigateTopLevel(AppRoutes.URGENT) },
                            colors = navItemColors,
                            icon = {
                                BadgedBox(
                                    badge = {
                                        if (pendingCount > 0) {
                                            Badge(
                                                containerColor = alerts.urgentText,
                                                contentColor = MaterialTheme.colorScheme.surface
                                            ) {
                                                Text(pendingCount.toString())
                                            }
                                        }
                                    }
                                ) {
                                    PennyCatNavIcon(
                                        resId = R.drawable.ic_anime_nav_urgent,
                                        contentDescription = strings.navUrgent,
                                        selected = urgentSelected
                                    )
                                }
                            },
                            label = {
                                Text(
                                    text = strings.navUrgent,
                                    fontWeight = if (urgentSelected) FontWeight.SemiBold else FontWeight.Normal
                                )
                            }
                        )
                        NavigationBarItem(
                            selected = memoSelected,
                            onClick = { navigateTopLevel(AppRoutes.MEMO) },
                            colors = navItemColors,
                            icon = {
                                PennyCatNavIcon(
                                    resId = R.drawable.ic_anime_nav_memo,
                                    contentDescription = strings.navVault,
                                    selected = memoSelected
                                )
                            },
                            label = {
                                Text(
                                    text = strings.navVault,
                                    maxLines = 1,
                                    fontWeight = if (memoSelected) FontWeight.SemiBold else FontWeight.Normal
                                )
                            }
                        )
                        NavigationBarItem(
                            selected = statsSelected,
                            onClick = { navigateTopLevel(AppRoutes.STATS) },
                            colors = navItemColors,
                            icon = {
                                PennyCatNavIcon(
                                    resId = R.drawable.ic_anime_nav_stats,
                                    contentDescription = strings.navStats,
                                    selected = statsSelected
                                )
                            },
                            label = {
                                Text(
                                    text = strings.navStats,
                                    fontWeight = if (statsSelected) FontWeight.SemiBold else FontWeight.Normal
                                )
                            }
                        )
                        NavigationBarItem(
                            selected = settingsSelected,
                            onClick = { navigateTopLevel(AppRoutes.SETTINGS) },
                            colors = navItemColors,
                            icon = {
                                PennyCatNavIcon(
                                    resId = R.drawable.ic_anime_nav_settings,
                                    contentDescription = strings.navSettings,
                                    selected = settingsSelected
                                )
                            },
                            label = {
                                Text(
                                    text = strings.navSettings,
                                    fontWeight = if (settingsSelected) FontWeight.SemiBold else FontWeight.Normal
                                )
                            }
                        )
                    }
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
                    onConfirmAutoRenewed = viewModel::confirmAutoRenewalChecked,
                    onSnooze = viewModel::snooze
                )
            }

            composable(AppRoutes.MEMO) {
                VaultRootScreen(
                    vaultViewModel = vaultViewModel,
                    vaultState = vaultState,
                    subscriptions = uiState.allSubscriptions,
                    graceTimeoutSeconds = uiState.settings.vaultGraceTimeoutSeconds,
                    onUpdateGraceTimeout = viewModel::setVaultGraceTimeoutSeconds,
                    onCreateMemo = { template, subId ->
                        navController.navigate(AppRoutes.memoEditorNew(template, subId))
                    },
                    onOpenMemoDetail = { memoId ->
                        navController.navigate(AppRoutes.memoDetail(memoId))
                    },
                    onOpenSubscription = { subId ->
                        navController.navigate(AppRoutes.editorEdit(subId))
                    }
                )
            }

            composable(
                route = AppRoutes.MEMO_DETAIL,
                arguments = listOf(navArgument("memoId") { type = NavType.LongType })
            ) { backStackEntry ->
                val memoId = backStackEntry.arguments?.getLong("memoId") ?: 0L
                val memo = vaultState.allDecryptedMemos.firstOrNull { it.id == memoId }
                val linkedSub = memo?.linkedSubscriptionId?.let { sid ->
                    uiState.allSubscriptions.firstOrNull { it.id == sid }
                }
                VaultDetailScreen(
                    memo = memo,
                    isVaultUnlocked = vaultState.isUnlocked,
                    linkedSubscription = linkedSub,
                    vaultViewModel = vaultViewModel,
                    onBack = { navController.popBackStack() },
                    onEdit = { id -> navController.navigate(AppRoutes.memoEditorEdit(id)) },
                    onOpenViewer = { mId, attId ->
                        navController.navigate(AppRoutes.memoViewer(mId, attId))
                    },
                    onOpenSubscription = { subId ->
                        navController.navigate(AppRoutes.editorEdit(subId))
                    }
                )
            }

            composable(
                route = AppRoutes.MEMO_EDITOR_NEW,
                arguments = listOf(
                    navArgument("template") {
                        type = NavType.StringType
                        defaultValue = MemoTemplate.BLANK.name
                    },
                    navArgument("subId") {
                        type = NavType.LongType
                        defaultValue = -1L
                    }
                )
            ) { backStackEntry ->
                val tplStr = backStackEntry.arguments?.getString("template") ?: MemoTemplate.BLANK.name
                val template = runCatching { MemoTemplate.valueOf(tplStr) }.getOrDefault(MemoTemplate.BLANK)
                val rawSubId = backStackEntry.arguments?.getLong("subId") ?: -1L
                val subId = rawSubId.takeIf { it > 0L }
                VaultEditorScreen(
                    existing = null,
                    template = template,
                    preselectedSubscriptionId = subId,
                    isVaultUnlocked = vaultState.isUnlocked,
                    subscriptions = uiState.allSubscriptions,
                    vaultViewModel = vaultViewModel,
                    onBack = { navController.popBackStack() },
                    onSaved = { savedId ->
                        navController.popBackStack()
                        navController.navigate(AppRoutes.memoDetail(savedId))
                    }
                )
            }

            composable(
                route = AppRoutes.MEMO_EDITOR_EDIT,
                arguments = listOf(navArgument("memoId") { type = NavType.LongType })
            ) { backStackEntry ->
                val memoId = backStackEntry.arguments?.getLong("memoId") ?: 0L
                val existingMemo = vaultState.allDecryptedMemos.firstOrNull { it.id == memoId }
                VaultEditorScreen(
                    existing = existingMemo,
                    template = MemoTemplate.BLANK,
                    preselectedSubscriptionId = existingMemo?.linkedSubscriptionId,
                    isVaultUnlocked = vaultState.isUnlocked,
                    subscriptions = uiState.allSubscriptions,
                    vaultViewModel = vaultViewModel,
                    onBack = { navController.popBackStack() },
                    onSaved = { navController.popBackStack() }
                )
            }

            composable(
                route = AppRoutes.MEMO_VIEWER,
                arguments = listOf(
                    navArgument("memoId") { type = NavType.LongType },
                    navArgument("attId") { type = NavType.StringType }
                )
            ) { backStackEntry ->
                val memoId = backStackEntry.arguments?.getLong("memoId") ?: 0L
                val attId = backStackEntry.arguments?.getString("attId") ?: ""
                val memo = vaultState.allDecryptedMemos.firstOrNull { it.id == memoId }
                val att = memo?.attachments?.firstOrNull { it.id == attId }
                VaultAttachmentViewerScreen(
                    attachment = att,
                    isVaultUnlocked = vaultState.isUnlocked,
                    vaultViewModel = vaultViewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(AppRoutes.STATS) {
                StatsScreen(
                    uiState = uiState,
                    onAddPayment = viewModel::addManualPayment,
                    onUpdatePayment = viewModel::updatePaymentRecord,
                    onDeletePayment = viewModel::deletePaymentRecord
                )
            }

            composable(AppRoutes.SETTINGS) {
                SettingsScreen(
                    uiState = uiState,
                    vaultState = vaultState,
                    vaultViewModel = vaultViewModel,
                    onOpenHealthCheck = { navController.navigate(AppRoutes.HEALTH_CHECK) },
                    onNavigateToVault = { navigateTopLevel(AppRoutes.MEMO) },
                    onUpdateReminderTime = viewModel::updateReminderTime,
                    onSetDailySummaryEnabled = viewModel::setDailySummaryEnabled,
                    onSetThemeMode = viewModel::setThemeMode,
                    onSetThemePalette = viewModel::setThemePalette,
                    onSetAppLanguage = viewModel::setAppLanguage,
                    onSetVaultGraceTimeout = viewModel::setVaultGraceTimeoutSeconds,
                    onRefreshExchangeRates = viewModel::refreshExchangeRatesNow,
                    onBuildJsonBackup = viewModel::exportJsonBackupString,
                    onImportBackupBundle = viewModel::replaceOrMergeImportedBackup,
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
                    val linkedMemoCount = vaultState.memoCountsBySubscription[target.id] ?: 0
                    val subPayments = uiState.paymentRecords.filter { it.subscriptionId == target.id }
                    SubscriptionEditorScreen(
                        existing = target,
                        today = uiState.today,
                        rateTable = uiState.settings.exchangeRateTable,
                        isRefreshingRates = uiState.isRefreshingRates,
                        onRefreshRates = viewModel::refreshExchangeRatesNow,
                        linkedMemoCount = linkedMemoCount,
                        onViewLinkedMemos = {
                            if (vaultState.isUnlocked) {
                                vaultViewModel.focusSubscriptionMemos(target.id)
                                navigateTopLevel(AppRoutes.MEMO)
                            } else {
                                pendingVaultNav = PendingVaultNavigation.ViewForSubscription(target.id)
                                navigateTopLevel(AppRoutes.MEMO)
                            }
                        },
                        onAddLinkedMemo = {
                            if (vaultState.isUnlocked) {
                                navigateTopLevel(AppRoutes.MEMO)
                                navController.navigate(
                                    AppRoutes.memoEditorNew(MemoTemplate.ACCOUNT, target.id)
                                )
                            } else {
                                pendingVaultNav = PendingVaultNavigation.CreateForSubscription(target.id)
                                navigateTopLevel(AppRoutes.MEMO)
                            }
                        },
                        paymentRecords = subPayments,
                        spendSummary = uiState.subscriptionSpendMap[target.id],
                        onAddPayment = viewModel::addManualPayment,
                        onUpdatePayment = viewModel::updatePaymentRecord,
                        onDeletePayment = viewModel::deletePaymentRecord,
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

@Composable
private fun PennyCatNavIcon(
    @DrawableRes resId: Int,
    contentDescription: String,
    selected: Boolean
) {
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.12f else 1.0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "navCatScale"
    )
    Image(
        painter = painterResource(id = resId),
        contentDescription = contentDescription,
        alpha = if (selected) 1f else 0.62f,
        modifier = Modifier
            .size(27.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
    )
}
