package com.shoucaimiao.app

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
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
import androidx.lifecycle.lifecycleScope
import com.shoucaimiao.app.data.vault.VaultBlobStore
import com.shoucaimiao.app.data.vault.VaultFileShredder
import com.shoucaimiao.app.data.vault.VaultSessionManager
import com.shoucaimiao.app.notification.HyperOsBadgeManager
import com.shoucaimiao.app.ui.MainViewModel
import com.shoucaimiao.app.ui.navigation.ShoucaimiaoNavApp
import com.shoucaimiao.app.ui.theme.ShoucaimiaoTheme
import com.shoucaimiao.app.ui.vault.VaultViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File

class MainActivity : ComponentActivity() {

    private val appContainer: AppContainer
        get() = (application as ShoucaimiaoApp).container

    private val viewModel: MainViewModel by viewModels {
        MainViewModel.factory(appContainer)
    }

    private val vaultViewModel: VaultViewModel by viewModels {
        VaultViewModel.factory(appContainer)
    }

    private var openUrgentSignal by mutableIntStateOf(0)
    private var backgroundedAtMonotonicMs: Long = 0L

    private val screenOffReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_SCREEN_OFF) {
                lifecycleScope.launch {
                    appContainer.vaultSessionManager.lockNow()
                }
            }
        }
    }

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
        ContextCompat.registerReceiver(
            this,
            screenOffReceiver,
            IntentFilter(Intent.ACTION_SCREEN_OFF),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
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
                    vaultViewModel = vaultViewModel,
                    openUrgentReportSignal = openUrgentSignal,
                    onConsumeUrgentReportSignal = { openUrgentSignal = 0 },
                    onSecureWindowRequired = { secure ->
                        if (secure) {
                            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                        } else {
                            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                        }
                    }
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        // 回到前台时复核 60s 敏感剪贴板清空、粉碎外部临时预览文件，并按切后台宽限期自动上锁
        appContainer.sensitiveClipboard.onAppForegrounded()
        lifecycleScope.launch(Dispatchers.IO) {
            VaultFileShredder.shredDirectoryChildren(
                File(cacheDir, VaultBlobStore.TEMP_EXTERNAL_SUBDIR)
            )
        }
        val bgAt = backgroundedAtMonotonicMs
        backgroundedAtMonotonicMs = 0L
        if (bgAt > 0L) {
            val graceSec = viewModel.uiState.value.settings.vaultGraceTimeoutSeconds
            if (appContainer.vaultSessionManager.shouldAutoLockOnResume(
                    backgroundedAtElapsedMs = bgAt,
                    graceSeconds = graceSec
                )
            ) {
                lifecycleScope.launch {
                    appContainer.vaultSessionManager.lockNow()
                }
            }
        }
        // 每次打开 App / 回到前台时自动核对过期顺延并补发应发提醒
        viewModel.refreshAndReconcile()
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            val nowMs = VaultSessionManager.monotonicNowMs()
            backgroundedAtMonotonicMs = nowMs
            val graceSec = viewModel.uiState.value.settings.vaultGraceTimeoutSeconds
            if (appContainer.vaultSessionManager.shouldLockImmediatelyOnStop(graceSec, nowMs)) {
                backgroundedAtMonotonicMs = 0L
                lifecycleScope.launch {
                    appContainer.vaultSessionManager.lockNow()
                }
            }
        }
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(screenOffReceiver) }
        super.onDestroy()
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
