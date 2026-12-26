package com.antigravity.spamaddetector

import com.antigravity.spamaddetector.data.AdwareHeuristicEngine
import com.antigravity.spamaddetector.data.RiskLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdwareHeuristicEngineTest {

    @Test
    fun `play store app with launcher icon and no risky permissions is safe`() {
        val result = AdwareHeuristicEngine.analyze(
            AdwareHeuristicEngine.AppAnalysisInput(
                packageName = "com.example.cleanapp",
                isSystemApp = false,
                hasLauncherIcon = true,
                installerPackage = "com.android.vending",
                isDeviceAdmin = false,
                hasOverlayPermissionGranted = false,
                requestedPermissions = listOf("android.permission.INTERNET"),
                componentNames = listOf("com.example.cleanapp.MainActivity")
            )
        )

        assertEquals(0, result.score)
        assertEquals(RiskLevel.SAFE, result.riskLevel)
        assertFalse(result.isSideloaded)
        assertTrue(result.signals.isEmpty())
    }

    @Test
    fun `hidden sideloaded app with overlay and boot receiver is high risk`() {
        val result = AdwareHeuristicEngine.analyze(
            AdwareHeuristicEngine.AppAnalysisInput(
                packageName = "com.fake.cleaner",
                isSystemApp = false,
                hasLauncherIcon = false,
                installerPackage = null,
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
        assertTrue(result.signals.any { it.title == "Hidden from App Drawer" })
        assertTrue(result.signals.any { it.title == "Can Draw Over Other Apps" })
    }

    @Test
    fun `device admin app flags device admin signal`() {
        val result = AdwareHeuristicEngine.analyze(
            AdwareHeuristicEngine.AppAnalysisInput(
                packageName = "com.stubborn.adware",
                isSystemApp = false,
                hasLauncherIcon = true,
                installerPackage = "com.android.vending",
                isDeviceAdmin = true,
                hasOverlayPermissionGranted = false,
                requestedPermissions = emptyList(),
                componentNames = emptyList()
            )
        )

        assertEquals(RiskLevel.MEDIUM, result.riskLevel)
        assertTrue(result.signals.any { it.title == "Device Administrator Active" })
    }
}
