package com.antigravity.spamaddetector

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import com.antigravity.spamaddetector.data.UninstallHelper
import com.antigravity.spamaddetector.service.PopupAdWatcherService
import com.antigravity.spamaddetector.ui.MainViewModel
import com.antigravity.spamaddetector.ui.screens.MainScreen
import com.antigravity.spamaddetector.ui.theme.SpamAdDetectorTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    private val uninstallLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        when (result.resultCode) {
            Activity.RESULT_OK -> {
                viewModel.setStatusMessage("App uninstalled successfully.")
                viewModel.selectApp(null)
            }
            Activity.RESULT_CANCELED -> {
                viewModel.setStatusMessage(
                    "Uninstall canceled or blocked. If blocked, check Device Admin in the removal sheet."
                )
            }
        }
        viewModel.refreshAll()
    }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.refreshPermissions()
        if (granted) {
            viewModel.setStatusMessage("Notification permission granted.")
        } else {
            viewModel.setStatusMessage("Notification permission denied. Live watcher alerts won't show.")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            SpamAdDetectorTheme {
                val state by viewModel.uiState.collectAsState()
                MainScreen(
                    state = state,
                    onRefresh = { viewModel.refreshAll() },
                    onSearchChange = { viewModel.onSearchQueryChange(it) },
                    onFilterChange = { viewModel.onFilterChange(it) },
                    onSelectApp = { viewModel.selectApp(it) },
                    onSelectPackage = { viewModel.selectAppByPackage(it) },
                    onUninstallApp = { pkg ->
                        uninstallLauncher.launch(UninstallHelper.createUninstallIntent(pkg))
                    },
                    onOpenAppSettings = { pkg ->
                        startActivity(UninstallHelper.createAppDetailsIntent(pkg))
                    },
                    onOpenOverlaySettings = { pkg ->
                        startActivity(UninstallHelper.createOverlayPermissionIntent(pkg))
                    },
                    onOpenDeviceAdminSettings = {
                        startActivity(UninstallHelper.createDeviceAdminSettingsIntent(this))
                    },
                    onRequestUsageAccess = {
                        startActivity(UninstallHelper.createUsageAccessSettingsIntent(this))
                    },
                    onRequestNotifications = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    onToggleWatcher = { enabled ->
                        toggleWatcherService(enabled)
                    },
                    onDismissStatusMessage = { viewModel.setStatusMessage(null) }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshPermissions()
    }

    private fun toggleWatcherService(enabled: Boolean) {
        val intent = Intent(this, PopupAdWatcherService::class.java)
        if (enabled) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !viewModel.uiState.value.permissions.hasNotificationPermission
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            ContextCompat.startForegroundService(this, intent)
            viewModel.setWatcherRunning(true)
            viewModel.setStatusMessage("Live Pop-up Watcher started.")
        } else {
            intent.action = PopupAdWatcherService.ACTION_STOP
            startService(intent)
            viewModel.setWatcherRunning(false)
            viewModel.setStatusMessage("Live Pop-up Watcher stopped.")
        }
    }
}
