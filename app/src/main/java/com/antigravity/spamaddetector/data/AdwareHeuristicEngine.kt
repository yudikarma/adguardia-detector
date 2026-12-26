package com.antigravity.spamaddetector.data

object AdwareHeuristicEngine {

    private val TRUSTED_INSTALLERS = setOf(
        "com.android.vending",              // Google Play Store
        "com.sec.android.app.samsungapps",  // Samsung Galaxy Store
        "com.xiaomi.market",                // Xiaomi GetApps
        "com.heytap.market",                // Oppo App Market
        "com.oppo.market",                  // Oppo App Market (legacy)
        "com.vivo.appstore",                // Vivo App Store
        "com.huawei.appmarket",             // Huawei AppGallery
        "com.amazon.venezia",               // Amazon Appstore
        "org.fdroid.fdroid"                 // F-Droid
    )

    private val AGGRESSIVE_AD_KEYWORDS = listOf(
        "airpush",
        "leadbolt",
        "popupad",
        "popad",
        "lockscreenad",
        "interstitial",
        "adactivity",
        "adoverlay",
        "appnext",
        "startapp",
        "mintegral",
        "applovin",
        "vungle",
        "inmobi",
        "adcolony"
    )

    data class AppAnalysisInput(
        val packageName: String,
        val isSystemApp: Boolean,
        val hasLauncherIcon: Boolean,
        val installerPackage: String?,
        val isDeviceAdmin: Boolean,
        val hasOverlayPermissionGranted: Boolean,
        val requestedPermissions: List<String>,
        val componentNames: List<String>
    )

    data class AnalysisResult(
        val score: Int,
        val riskLevel: RiskLevel,
        val signals: List<RiskSignal>,
        val isSideloaded: Boolean
    )

    fun isTrustedInstaller(installerPackage: String?): Boolean {
        if (installerPackage.isNullOrBlank()) return false
        return TRUSTED_INSTALLERS.contains(installerPackage)
    }

    fun analyze(input: AppAnalysisInput): AnalysisResult {
        val signals = mutableListOf<RiskSignal>()
        var score = 0

        val perms = input.requestedPermissions.toSet()
        val isSideloaded = !input.isSystemApp && !isTrustedInstaller(input.installerPackage)

        // 1. Hidden from app drawer (classic adware/trojan behavior)
        if (!input.isSystemApp && !input.hasLauncherIcon) {
            val weight = 35
            score += weight
            signals += RiskSignal(
                title = "Hidden from App Drawer",
                description = "This app has no launcher icon, making it hard to find and remove normally.",
                weight = weight,
                category = SignalCategory.HIDDEN_APP
            )
        }

        // 2. Active Device Admin (blocks standard uninstall until revoked)
        if (input.isDeviceAdmin) {
            val weight = 30
            score += weight
            signals += RiskSignal(
                title = "Device Administrator Active",
                description = "Has Device Admin privileges, which prevents normal uninstallation until disabled.",
                weight = weight,
                category = SignalCategory.DEVICE_ADMIN
            )
        }

        // 3. Display over other apps (SYSTEM_ALERT_WINDOW)
        val requestsOverlay = perms.contains("android.permission.SYSTEM_ALERT_WINDOW")
        if (input.hasOverlayPermissionGranted) {
            val weight = 25
            score += weight
            signals += RiskSignal(
                title = "Can Draw Over Other Apps",
                description = "Granted permission to show pop-ups on top of any screen or app.",
                weight = weight,
                category = SignalCategory.OVERLAY
            )
        } else if (requestsOverlay) {
            val weight = 12
            score += weight
            signals += RiskSignal(
                title = "Requests Overlay Permission",
                description = "Declares permission to draw windows over other apps.",
                weight = weight,
                category = SignalCategory.OVERLAY
            )
        }

        // 4. Sideloaded / Unknown installer
        if (isSideloaded) {
            val weight = 20
            score += weight
            val sourceLabel = input.installerPackage ?: "Direct APK / Browser / Unknown"
            signals += RiskSignal(
                title = "Sideloaded App",
                description = "Not installed from a trusted app store (source: $sourceLabel).",
                weight = weight,
                category = SignalCategory.SIDELOADED
            )
        }

        // 5. Can install other APKs silently/via prompt
        if (perms.contains("android.permission.REQUEST_INSTALL_PACKAGES")) {
            val weight = 15
            score += weight
            signals += RiskSignal(
                title = "Can Install Other Apps",
                description = "Can trigger installation of additional APK packages.",
                weight = weight,
                category = SignalCategory.INSTALLER
            )
        }

        // 6. Auto-starts on device boot
        val autoStarts = perms.contains("android.permission.RECEIVE_BOOT_COMPLETED")
        if (autoStarts) {
            val weight = 10
            score += weight
            signals += RiskSignal(
                title = "Auto-Starts on Boot",
                description = "Launches background services automatically when the phone powers on.",
                weight = weight,
                category = SignalCategory.PERSISTENCE
            )
        }

        // 7. Combo bonus: Overlay + Auto-start
        if ((input.hasOverlayPermissionGranted || requestsOverlay) && autoStarts) {
            val weight = 10
            score += weight
            signals += RiskSignal(
                title = "Persistent Pop-up Pattern",
                description = "Combines auto-start on boot with screen overlay capabilities.",
                weight = weight,
                category = SignalCategory.PERSISTENCE
            )
        }

        // 8. Known ad/popup SDK components
        val lowerComponents = input.componentNames.map { it.lowercase() }
        val matchedKeywords = AGGRESSIVE_AD_KEYWORDS.filter { kw ->
            lowerComponents.any { comp -> comp.contains(kw) }
        }
        if (matchedKeywords.isNotEmpty()) {
            val weight = 10
            score += weight
            signals += RiskSignal(
                title = "Contains Ad/Pop-up Components",
                description = "Detected ad-related components (${matchedKeywords.take(3).joinToString(", ")}).",
                weight = weight,
                category = SignalCategory.AD_SDK
            )
        }

        val clampedScore = score.coerceIn(0, 100)
        val riskLevel = when {
            clampedScore >= 55 -> RiskLevel.HIGH
            clampedScore >= 30 -> RiskLevel.MEDIUM
            clampedScore >= 10 -> RiskLevel.LOW
            else -> RiskLevel.SAFE
        }

        return AnalysisResult(
            score = clampedScore,
            riskLevel = riskLevel,
            signals = signals.sortedByDescending { it.weight },
            isSideloaded = isSideloaded
        )
    }
}
