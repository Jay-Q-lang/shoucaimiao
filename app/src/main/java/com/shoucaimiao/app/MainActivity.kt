package com.shoucaimiao.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shoucaimiao.app.notification.HyperOsBadgeManager
import com.shoucaimiao.app.ui.MainViewModel
import com.shoucaimiao.app.ui.navigation.ShoucaimiaoNavApp
import com.shoucaimiao.app.ui.theme.ShoucaimiaoTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels {
        MainViewModel.factory((application as ShoucaimiaoApp).container)
    }

    private var openUrgentSignal by mutableIntStateOf(0)

    private val requestNotificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.refreshAndReconcile()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        checkIntentForUrgentReport(intent)
        requestNotificationPermissionIfNeeded()

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            ShoucaimiaoTheme(
                themeMode = uiState.settings.themeMode,
                themePalette = uiState.settings.themePalette,
                appLanguage = uiState.settings.appLanguage,
                onDarkThemeChanged = { isDark ->
                    val barStyle = if (isDark) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        )
                    }
                    enableEdgeToEdge(
                        statusBarStyle = barStyle,
                        navigationBarStyle = barStyle
                    )
                }
            ) {
                ShoucaimiaoNavApp(
                    viewModel = viewModel,
                    openUrgentReportSignal = openUrgentSignal,
                    onConsumeUrgentReportSignal = { openUrgentSignal = 0 }
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        // 每次打开 App / 回到前台时自动核对过期顺延并补发应发提醒
        viewModel.refreshAndReconcile()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        checkIntentForUrgentReport(intent)
    }

    private fun checkIntentForUrgentReport(intent: Intent?) {
        if (intent?.getBooleanExtra(HyperOsBadgeManager.EXTRA_OPEN_URGENT_REPORT, false) == true) {
            openUrgentSignal += 1
            intent.removeExtra(HyperOsBadgeManager.EXTRA_OPEN_URGENT_REPORT)
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                requestNotificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}
