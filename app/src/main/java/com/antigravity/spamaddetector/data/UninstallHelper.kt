package com.antigravity.spamaddetector.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings

object UninstallHelper {

    /**
     * Launches the standard Android system uninstall confirmation dialog.
     * Works on all Android devices without root or PC.
     */
    fun createUninstallIntent(packageName: String): Intent {
        return Intent(Intent.ACTION_DELETE).apply {
            data = Uri.parse("package:$packageName")
            putExtra(Intent.EXTRA_RETURN_RESULT, true)
        }
    }

    /**
     * Opens the system App Info page where the user can Force Stop, Disable, or Uninstall.
     */
    fun createAppDetailsIntent(packageName: String): Intent {
        return Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:$packageName")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    /**
     * Opens the "Display over other apps" settings screen for a specific package
     * so the user can immediately block pop-up overlays.
     */
    fun createOverlayPermissionIntent(packageName: String): Intent {
        return Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION).apply {
            data = Uri.parse("package:$packageName")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    /**
     * Opens Usage Access settings so the user can grant PACKAGE_USAGE_STATS without PC/root.
     */
    fun createUsageAccessSettingsIntent(context: Context): Intent {
        val specific = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return if (specific.resolveActivity(context.packageManager) != null) {
            specific
        } else {
            Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
    }

    /**
     * Opens Device Admin settings so the user can deactivate stubborn adware admins
     * before uninstalling.
     */
    fun createDeviceAdminSettingsIntent(context: Context): Intent {
        val directAdmin = Intent().apply {
            setClassName(
                "com.android.settings",
                "com.android.settings.DeviceAdminSettings"
            )
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return if (directAdmin.resolveActivity(context.packageManager) != null) {
            directAdmin
        } else {
            Intent(Settings.ACTION_SECURITY_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
    }
}
