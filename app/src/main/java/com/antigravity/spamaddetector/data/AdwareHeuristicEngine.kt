package com.antigravity.spamaddetector.data

object AdwareHeuristicEngine {

    private val TRUSTED_INSTALLERS = setOf(
        "com.android.vending",              // Google Play Store
        "com.sec.android.app.samsungapps",  // Samsung Galaxy Store
        "com.xiaomi.market",                // Xiaomi GetApps
        "com.xiaomi.mipicks",               // Xiaomi GetApps (global)
        "com.heytap.market",                // Oppo / Realme App Market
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
        "adoverlay"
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
        val isSideloaded: Boolean,
        val malwareMatch: MalwareMatch?
    )

    fun isTrustedInstaller(installerPackage: String?): Boolean {
        if (installerPackage.isNullOrBlank()) return false
        return TRUSTED_INSTALLERS.contains(installerPackage)
    }

    fun analyze(input: AppAnalysisInput): AnalysisResult {
        // System & OEM brand support services (Xiaomi, Oppo, Samsung, Vivo, etc.) are whitelisted.
        if (input.isSystemApp) {
            return AnalysisResult(
                score = 0,
                riskLevel = RiskLevel.SAFE,
                signals = emptyList(),
                isSideloaded = false,
                malwareMatch = null
            )
        }

        val signals = mutableListOf<RiskSignal>()
        var score = 0

        val perms = input.requestedPermissions.toSet()
        val isSideloaded = !isTrustedInstaller(input.installerPackage)
        val malwareMatch = KnownMalwareDatabase.matchMalware(
            packageName = input.packageName,
            componentNames = input.componentNames
        )

        // 1. Global Malware / Adware Database Match
        if (malwareMatch != null) {
            val weight = 70
            score += weight
            signals += RiskSignal(
                title = "Known Malware/Adware: ${malwareMatch.family}",
                description = "${malwareMatch.description} (${malwareMatch.reference})",
                weight = weight,
                category = SignalCategory.MALWARE_DB
            )
        }

        // 2. Installed from Unknown Source (browser link, WhatsApp, file manager, or sideloaded APK)
        if (isSideloaded) {
            val weight = 35
            score += weight
            val sourceLabel = formatInstallerLabel(input.installerPackage)
            signals += RiskSignal(
                title = "Installed from Unknown Source",
                description = "Not installed from Play Store or official brand store (source: $sourceLabel).",
                weight = weight,
                category = SignalCategory.SIDELOADED
            )
        }

        // 3. Hidden from app drawer (classic adware/trojan behavior)
        if (!input.hasLauncherIcon) {
            val weight = 35
            score += weight
            signals += RiskSignal(
                title = "Hidden from App Drawer",
                description = "This app has no launcher icon, making it hard to find and remove normally.",
                weight = weight,
                category = SignalCategory.HIDDEN_APP
            )
        }

        // 4. Active Device Admin (blocks standard uninstall until revoked)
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

        // 5. Display over other apps (SYSTEM_ALERT_WINDOW)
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
        } else if (requestsOverlay && isSideloaded) {
            val weight = 12
            score += weight
            signals += RiskSignal(
                title = "Requests Overlay Permission",
                description = "Sideloaded app declares permission to draw windows over other apps.",
                weight = weight,
                category = SignalCategory.OVERLAY
            )
        }

        // 6. Can install other APKs
        if (perms.contains("android.permission.REQUEST_INSTALL_PACKAGES") && isSideloaded) {
            val weight = 15
            score += weight
            signals += RiskSignal(
                title = "Can Install Other Apps",
                description = "Sideloaded app can trigger installation of additional APKs.",
                weight = weight,
                category = SignalCategory.INSTALLER
            )
        }

        // 7. Auto-starts on device boot (only weighted for sideloaded or hidden apps)
        val autoStarts = perms.contains("android.permission.RECEIVE_BOOT_COMPLETED")
        if (autoStarts && (isSideloaded || !input.hasLauncherIcon)) {
            val weight = 10
            score += weight
            signals += RiskSignal(
                title = "Auto-Starts on Boot",
                description = "Launches background services automatically when the phone powers on.",
                weight = weight,
                category = SignalCategory.PERSISTENCE
            )
        }

        // 8. Known aggressive ad/popup components
        val lowerComponents = input.componentNames.map { it.lowercase() }
        val matchedKeywords = AGGRESSIVE_AD_KEYWORDS.filter { kw ->
            lowerComponents.any { comp -> comp.contains(kw) }
        }
        if (matchedKeywords.isNotEmpty() && isSideloaded) {
            val weight = 10
            score += weight
            signals += RiskSignal(
                title = "Contains Pop-up Ad Components",
                description = "Detected aggressive ad components (${matchedKeywords.take(3).joinToString(", ")}).",
                weight = weight,
                category = SignalCategory.AD_SDK
            )
        }

        // Trusted store apps without a Malware DB match and without hidden/device-admin behavior
        // should not be falsely marked High Risk.
        val rawClamped = score.coerceIn(0, 100)
        val finalScore = if (!isSideloaded && malwareMatch == null && input.hasLauncherIcon && !input.isDeviceAdmin) {
            rawClamped.coerceAtMost(29)
        } else {
            rawClamped
        }

        val riskLevel = when {
            finalScore >= 55 -> RiskLevel.HIGH
            finalScore >= 30 -> RiskLevel.MEDIUM
            finalScore >= 10 -> RiskLevel.LOW
            else -> RiskLevel.SAFE
        }

        return AnalysisResult(
            score = finalScore,
            riskLevel = riskLevel,
            signals = signals.sortedByDescending { it.weight },
            isSideloaded = isSideloaded,
            malwareMatch = malwareMatch
        )
    }

    private fun formatInstallerLabel(installerPackage: String?): String {
        if (installerPackage.isNullOrBlank()) return "Direct APK / Unknown"
        return when {
            installerPackage.contains("chrome") -> "Chrome Browser ($installerPackage)"
            installerPackage.contains("browser") -> "Web Browser ($installerPackage)"
            installerPackage.contains("whatsapp") -> "WhatsApp ($installerPackage)"
            installerPackage.contains("telegram") -> "Telegram ($installerPackage)"
            installerPackage.contains("packageinstaller") -> "APK File / Link Click ($installerPackage)"
            else -> installerPackage
        }
    }
}
