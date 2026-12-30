package com.antigravity.spamaddetector.data

import android.Manifest
import android.app.AppOpsManager
import android.app.admin.DevicePolicyManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AppScannerRepository(private val context: Context) {

    private val pm: PackageManager = context.packageManager

    fun checkPermissions(): PermissionStatus {
        val hasUsageStats = hasUsageStatsPermission()
        val hasNotifications = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        return PermissionStatus(
            hasUsageStatsAccess = hasUsageStats,
            hasNotificationPermission = hasNotifications,
            canRequestDeletePackages = true
        )
    }

    fun hasUsageStatsPermission(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    suspend fun scanInstalledApps(includeSystemApps: Boolean = false): List<ScannedApp> =
        withContext(Dispatchers.IO) {
            val activeAdmins = getActiveDeviceAdminPackages()
            val launcherPackages = getLauncherPackages()

            val flags = PackageManager.GET_PERMISSIONS or
                PackageManager.GET_ACTIVITIES or
                PackageManager.GET_RECEIVERS or
                PackageManager.GET_SERVICES

            val packages: List<PackageInfo> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(flags.toLong()))
            } else {
                @Suppress("DEPRECATION")
                pm.getInstalledPackages(flags)
            }

            packages.mapNotNull { pkgInfo ->
                val appInfo = pkgInfo.applicationInfo ?: return@mapNotNull null
                if (pkgInfo.packageName == context.packageName) return@mapNotNull null

                val hasSystemFlag = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                val hasUpdatedSystemFlag = (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
                val isSystemOrBrandWhitelisted = KnownMalwareDatabase.isWhitelistedSystemOrBrandApp(
                    packageName = pkgInfo.packageName,
                    hasSystemFlag = hasSystemFlag,
                    hasUpdatedSystemFlag = hasUpdatedSystemFlag,
                    sourceDir = appInfo.sourceDir
                )
                if (isSystemOrBrandWhitelisted && !includeSystemApps) return@mapNotNull null

                val appName = runCatching {
                    appInfo.loadLabel(pm).toString()
                }.getOrDefault(pkgInfo.packageName)

                val icon = runCatching {
                    appInfo.loadIcon(pm)
                }.getOrNull()

                val hasLauncher = launcherPackages.contains(pkgInfo.packageName)
                val installer = getInstallerPackage(pkgInfo.packageName)
                val isAdmin = activeAdmins.contains(pkgInfo.packageName)
                val requestedPerms = pkgInfo.requestedPermissions?.toList().orEmpty()
                val hasOverlay = hasOverlayPermission(appInfo.uid, pkgInfo.packageName, requestedPerms)

                val componentNames = buildList {
                    pkgInfo.activities?.forEach { add(it.name) }
                    pkgInfo.receivers?.forEach { add(it.name) }
                    pkgInfo.services?.forEach { add(it.name) }
                }

                val analysis = AdwareHeuristicEngine.analyze(
                    AdwareHeuristicEngine.AppAnalysisInput(
                        packageName = pkgInfo.packageName,
                        isSystemApp = isSystemOrBrandWhitelisted,
                        hasLauncherIcon = hasLauncher,
                        installerPackage = installer,
                        isDeviceAdmin = isAdmin,
                        hasOverlayPermissionGranted = hasOverlay,
                        requestedPermissions = requestedPerms,
                        componentNames = componentNames
                    )
                )

                ScannedApp(
                    packageName = pkgInfo.packageName,
                    appName = appName,
                    versionName = pkgInfo.versionName ?: "Unknown",
                    isSystemApp = isSystemOrBrandWhitelisted,
                    hasLauncherIcon = hasLauncher,
                    installerPackage = installer,
                    isSideloaded = analysis.isSideloaded,
                    isDeviceAdmin = isAdmin,
                    hasOverlayPermissionGranted = hasOverlay,
                    requestedPermissions = requestedPerms,
                    riskScore = analysis.score,
                    riskLevel = analysis.riskLevel,
                    riskSignals = analysis.signals,
                    firstInstallTimeMs = pkgInfo.firstInstallTime,
                    lastUpdateTimeMs = pkgInfo.lastUpdateTime,
                    malwareMatch = analysis.malwareMatch,
                    icon = icon
                )
            }.sortedWith(
                compareByDescending<ScannedApp> { it.riskScore }
                    .thenByDescending { it.firstInstallTimeMs }
                    .thenBy { it.appName.lowercase() }
            )
        }

    suspend fun getRecentPopupEvents(
        scannedAppsByPackage: Map<String, ScannedApp>,
        lookbackMinutes: Int = 60
    ): List<RecentPopupEvent> = withContext(Dispatchers.IO) {
        if (!hasUsageStatsPermission()) return@withContext emptyList()

        val usageStatsManager =
            context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val endTime = System.currentTimeMillis()
        val startTime = endTime - lookbackMinutes * 60_000L

        val events = usageStatsManager.queryEvents(startTime, endTime)
        val event = UsageEvents.Event()
        val defaultLauncher = getDefaultLauncherPackage()
        val results = mutableListOf<RecentPopupEvent>()

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val isForeground = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                event.eventType == UsageEvents.Event.ACTIVITY_RESUMED
            } else {
                @Suppress("DEPRECATION")
                event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
            }

            if (!isForeground) continue
            val pkg = event.packageName ?: continue
            if (pkg == context.packageName ||
                pkg == defaultLauncher ||
                pkg == "com.android.systemui" ||
                pkg == "com.android.settings"
            ) {
                continue
            }

            val scanned = scannedAppsByPackage[pkg]
            val appName = scanned?.appName ?: runCatching {
                val info = pm.getApplicationInfo(pkg, 0)
                info.loadLabel(pm).toString()
            }.getOrDefault(pkg)

            results += RecentPopupEvent(
                packageName = pkg,
                appName = appName,
                className = event.className,
                timestampMs = event.timeStamp,
                riskLevel = scanned?.riskLevel ?: RiskLevel.LOW,
                isHiddenApp = scanned?.let { !it.hasLauncherIcon && !it.isSystemApp } ?: false,
                isSideloaded = scanned?.isSideloaded ?: false
            )
        }

        // Collapse consecutive identical packages while keeping newest first
        val deduped = mutableListOf<RecentPopupEvent>()
        for (item in results.asReversed()) {
            if (deduped.lastOrNull()?.packageName != item.packageName) {
                deduped += item
            }
        }
        deduped
    }

    private fun getActiveDeviceAdminPackages(): Set<String> {
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
        return dpm?.activeAdmins?.map { it.packageName }?.toSet().orEmpty()
    }

    private fun getLauncherPackages(): Set<String> {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }
        return resolveInfos.mapNotNull { it.activityInfo?.packageName }.toSet()
    }

    private fun getDefaultLauncherPackage(): String? {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
        }
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.resolveActivity(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.resolveActivity(intent, 0)
        }
        return resolved?.activityInfo?.packageName
    }

    private fun getInstallerPackage(packageName: String): String? {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val info = pm.getInstallSourceInfo(packageName)
                info.initiatingPackageName
                    ?: info.installingPackageName
                    ?: info.originatingPackageName
            } else {
                @Suppress("DEPRECATION")
                pm.getInstallerPackageName(packageName)
            }
        }.getOrNull()
    }

    private fun hasOverlayPermission(
        uid: Int,
        packageName: String,
        requestedPerms: List<String>
    ): Boolean {
        if (!requestedPerms.contains("android.permission.SYSTEM_ALERT_WINDOW")) {
            return false
        }
        return runCatching {
            val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
            val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                appOps.unsafeCheckOpNoThrow(
                    AppOpsManager.OPSTR_SYSTEM_ALERT_WINDOW,
                    uid,
                    packageName
                )
            } else {
                @Suppress("DEPRECATION")
                appOps.checkOpNoThrow(
                    AppOpsManager.OPSTR_SYSTEM_ALERT_WINDOW,
                    uid,
                    packageName
                )
            }
            mode == AppOpsManager.MODE_ALLOWED
        }.getOrDefault(false)
    }
}
