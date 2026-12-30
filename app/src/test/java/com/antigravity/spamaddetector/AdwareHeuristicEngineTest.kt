package com.antigravity.spamaddetector

import com.antigravity.spamaddetector.data.AdwareHeuristicEngine
import com.antigravity.spamaddetector.data.KnownMalwareDatabase
import com.antigravity.spamaddetector.data.RiskLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AdwareHeuristicEngineTest {

    @Test
    fun `xiaomi oppo samsung system and brand apps are whitelisted`() {
        assertTrue(
            KnownMalwareDatabase.isWhitelistedSystemOrBrandApp(
                packageName = "com.miui.securitycenter",
                hasSystemFlag = true,
                hasUpdatedSystemFlag = true,
                sourceDir = "/data/app/com.miui.securitycenter/base.apk"
            )
        )
        assertTrue(
            KnownMalwareDatabase.isWhitelistedSystemOrBrandApp(
                packageName = "com.coloros.safecenter",
                hasSystemFlag = false,
                hasUpdatedSystemFlag = false,
                sourceDir = "/data/app/com.coloros.safecenter/base.apk"
            )
        )
        assertTrue(
            KnownMalwareDatabase.isWhitelistedSystemOrBrandApp(
                packageName = "com.samsung.android.mdx",
                hasSystemFlag = false,
                hasUpdatedSystemFlag = false,
                sourceDir = "/product/priv-app/Mdx/Mdx.apk"
            )
        )

        val result = AdwareHeuristicEngine.analyze(
            AdwareHeuristicEngine.AppAnalysisInput(
                packageName = "com.miui.daemon",
                isSystemApp = true,
                hasLauncherIcon = false,
                installerPackage = null,
                isDeviceAdmin = false,
                hasOverlayPermissionGranted = true,
                requestedPermissions = listOf(
                    "android.permission.SYSTEM_ALERT_WINDOW",
                    "android.permission.RECEIVE_BOOT_COMPLETED"
                ),
                componentNames = emptyList()
            )
        )
        assertEquals(0, result.score)
        assertEquals(RiskLevel.SAFE, result.riskLevel)
    }

    @Test
    fun `play store app with overlay is not falsely marked high risk`() {
        val result = AdwareHeuristicEngine.analyze(
            AdwareHeuristicEngine.AppAnalysisInput(
                packageName = "com.example.chatheads",
                isSystemApp = false,
                hasLauncherIcon = true,
                installerPackage = "com.android.vending",
                isDeviceAdmin = false,
                hasOverlayPermissionGranted = true,
                requestedPermissions = listOf(
                    "android.permission.SYSTEM_ALERT_WINDOW",
                    "android.permission.RECEIVE_BOOT_COMPLETED"
                ),
                componentNames = listOf("com.example.chatheads.MainActivity")
            )
        )

        assertTrue(result.riskLevel == RiskLevel.LOW || result.riskLevel == RiskLevel.SAFE)
        assertFalse(result.isSideloaded)
    }

    @Test
    fun `sideloaded app from unknown source with overlay is high risk`() {
        val result = AdwareHeuristicEngine.analyze(
            AdwareHeuristicEngine.AppAnalysisInput(
                packageName = "com.fake.cleaner",
                isSystemApp = false,
                hasLauncherIcon = false,
                installerPackage = "com.android.chrome",
                isDeviceAdmin = false,
                hasOverlayPermissionGranted = true,
                requestedPermissions = listOf(
                    "android.permission.SYSTEM_ALERT_WINDOW",
                    "android.permission.RECEIVE_BOOT_COMPLETED"
                ),
                componentNames = listOf("com.fake.cleaner.PopupAdActivity")
            )
        )

        assertTrue(result.score >= 80)
        assertEquals(RiskLevel.HIGH, result.riskLevel)
        assertTrue(result.isSideloaded)
        assertTrue(result.signals.any { it.title == "Installed from Unknown Source" })
    }

    @Test
    fun `global malware database match flags high risk with family name`() {
        val result = AdwareHeuristicEngine.analyze(
            AdwareHeuristicEngine.AppAnalysisInput(
                packageName = "com.example.wallpaper",
                isSystemApp = false,
                hasLauncherIcon = true,
                installerPackage = "com.android.vending",
                isDeviceAdmin = false,
                hasOverlayPermissionGranted = false,
                requestedPermissions = emptyList(),
                componentNames = listOf("com.spinok.sdk.SpinOkReceiver")
            )
        )

        assertEquals(RiskLevel.HIGH, result.riskLevel)
        assertNotNull(result.malwareMatch)
        assertEquals("SpinOk", result.malwareMatch?.family)
    }
}
