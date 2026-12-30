package com.antigravity.spamaddetector.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.antigravity.spamaddetector.data.AppScannerRepository
import com.antigravity.spamaddetector.data.PermissionStatus
import com.antigravity.spamaddetector.data.RecentPopupEvent
import com.antigravity.spamaddetector.data.RiskLevel
import com.antigravity.spamaddetector.data.ScannedApp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppFilter(val label: String) {
    ALL("All"),
    RISKY("High & Medium"),
    SIDELOADED("Unknown Source"),
    HIDDEN("Hidden"),
    OVERLAY("Overlay")
}

data class MainUiState(
    val isScanning: Boolean = true,
    val apps: List<ScannedApp> = emptyList(),
    val recentEvents: List<RecentPopupEvent> = emptyList(),
    val permissions: PermissionStatus = PermissionStatus(
        hasUsageStatsAccess = false,
        hasNotificationPermission = true
    ),
    val searchQuery: String = "",
    val selectedFilter: AppFilter = AppFilter.ALL,
    val selectedApp: ScannedApp? = null,
    val isWatcherRunning: Boolean = false,
    val statusMessage: String? = null
) {
    val highRiskCount: Int get() = apps.count { it.riskLevel == RiskLevel.HIGH }
    val mediumRiskCount: Int get() = apps.count { it.riskLevel == RiskLevel.MEDIUM }
    val safeCount: Int get() = apps.count { it.riskLevel == RiskLevel.SAFE || it.riskLevel == RiskLevel.LOW }

    val filteredApps: List<ScannedApp>
        get() = apps.filter { app ->
            val matchesQuery = searchQuery.isBlank() ||
                app.appName.contains(searchQuery, ignoreCase = true) ||
                app.packageName.contains(searchQuery, ignoreCase = true)
            val matchesFilter = when (selectedFilter) {
                AppFilter.ALL -> true
                AppFilter.RISKY -> app.riskLevel == RiskLevel.HIGH || app.riskLevel == RiskLevel.MEDIUM
                AppFilter.HIDDEN -> !app.hasLauncherIcon && !app.isSystemApp
                AppFilter.SIDELOADED -> app.isSideloaded
                AppFilter.OVERLAY -> app.hasOverlayPermissionGranted ||
                    app.requestedPermissions.contains("android.permission.SYSTEM_ALERT_WINDOW")
            }
            matchesQuery && matchesFilter
        }
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AppScannerRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    init {
        refreshAll()
    }

    fun refreshPermissions() {
        val status = repository.checkPermissions()
        _uiState.update { it.copy(permissions = status) }
        if (status.hasUsageStatsAccess && _uiState.value.apps.isNotEmpty()) {
            refreshRecentEvents()
        }
    }

    fun refreshAll() {
        viewModelScope.launch {
            _uiState.update { it.copy(isScanning = true) }
            val perms = repository.checkPermissions()
            val scanned = repository.scanInstalledApps(includeSystemApps = false)
            val map = scanned.associateBy { it.packageName }
            val events = if (perms.hasUsageStatsAccess) {
                repository.getRecentPopupEvents(map, lookbackMinutes = 60)
            } else {
                emptyList()
            }
            _uiState.update { state ->
                val updatedSelected = state.selectedApp?.let { sel ->
                    scanned.find { it.packageName == sel.packageName }
                }
                state.copy(
                    isScanning = false,
                    apps = scanned,
                    recentEvents = events,
                    permissions = perms,
                    selectedApp = updatedSelected
                )
            }
        }
    }

    fun refreshRecentEvents() {
        viewModelScope.launch {
            val map = _uiState.value.apps.associateBy { it.packageName }
            val events = repository.getRecentPopupEvents(map, lookbackMinutes = 60)
            _uiState.update { it.copy(recentEvents = events) }
        }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun onFilterChange(filter: AppFilter) {
        _uiState.update { it.copy(selectedFilter = filter) }
    }

    fun selectApp(app: ScannedApp?) {
        _uiState.update { it.copy(selectedApp = app) }
    }

    fun selectAppByPackage(packageName: String) {
        val found = _uiState.value.apps.find { it.packageName == packageName }
        _uiState.update { it.copy(selectedApp = found) }
    }

    fun setWatcherRunning(running: Boolean) {
        _uiState.update { it.copy(isWatcherRunning = running) }
    }

    fun setStatusMessage(message: String?) {
        _uiState.update { it.copy(statusMessage = message) }
    }
}
