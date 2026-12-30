package com.antigravity.spamaddetector.data

import android.graphics.drawable.Drawable

enum class RiskLevel(val label: String, val priority: Int) {
    HIGH("High Risk", 3),
    MEDIUM("Suspicious", 2),
    LOW("Low Risk", 1),
    SAFE("Safe", 0)
}

enum class SignalCategory {
    MALWARE_DB,
    OVERLAY,
    HIDDEN_APP,
    SIDELOADED,
    PERSISTENCE,
    DEVICE_ADMIN,
    AD_SDK,
    INSTALLER
}

data class RiskSignal(
    val title: String,
    val description: String,
    val weight: Int,
    val category: SignalCategory
)

data class ScannedApp(
    val packageName: String,
    val appName: String,
    val versionName: String,
    val isSystemApp: Boolean,
    val hasLauncherIcon: Boolean,
    val installerPackage: String?,
    val isSideloaded: Boolean,
    val isDeviceAdmin: Boolean,
    val hasOverlayPermissionGranted: Boolean,
    val requestedPermissions: List<String>,
    val riskScore: Int,
    val riskLevel: RiskLevel,
    val riskSignals: List<RiskSignal>,
    val firstInstallTimeMs: Long,
    val lastUpdateTimeMs: Long,
    val malwareMatch: MalwareMatch? = null,
    val icon: Drawable? = null
)

data class RecentPopupEvent(
    val packageName: String,
    val appName: String,
    val className: String?,
    val timestampMs: Long,
    val riskLevel: RiskLevel,
    val isHiddenApp: Boolean,
    val isSideloaded: Boolean
)

data class PermissionStatus(
    val hasUsageStatsAccess: Boolean,
    val hasNotificationPermission: Boolean,
    val canRequestDeletePackages: Boolean = true
)
