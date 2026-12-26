package com.antigravity.spamaddetector.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.antigravity.spamaddetector.MainActivity
import com.antigravity.spamaddetector.data.AppScannerRepository
import com.antigravity.spamaddetector.data.RiskLevel
import com.antigravity.spamaddetector.data.UninstallHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class PopupAdWatcherService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var lastAlertedPackage: String? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        startForeground(NOTIFICATION_ID, buildMonitoringNotification("Watching for pop-up ad culprits…"))

        scope.launch {
            val repo = AppScannerRepository(applicationContext)
            var lastCheckedTime = System.currentTimeMillis() - 5_000L
            val riskMap = repo.scanInstalledApps(includeSystemApps = false)
                .associateBy { it.packageName }

            while (isActive) {
                if (repo.hasUsageStatsPermission()) {
                    val now = System.currentTimeMillis()
                    val usageStatsManager =
                        getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
                    val events = usageStatsManager.queryEvents(lastCheckedTime, now)
                    val event = UsageEvents.Event()

                    while (events.hasNextEvent()) {
                        events.getNextEvent(event)
                        val isForeground = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            event.eventType == UsageEvents.Event.ACTIVITY_RESUMED
                        } else {
                            @Suppress("DEPRECATION")
                            event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
                        }
                        if (isForeground) {
                            val pkg = event.packageName ?: continue
                            val scanned = riskMap[pkg]
                            if (scanned != null &&
                                (scanned.riskLevel == RiskLevel.HIGH || scanned.riskLevel == RiskLevel.MEDIUM) &&
                                pkg != lastAlertedPackage
                            ) {
                                lastAlertedPackage = pkg
                                updateAlertNotification(scanned.appName, scanned.packageName)
                            }
                        }
                    }
                    lastCheckedTime = now
                }
                delay(3_000L)
            }
        }

        return START_STICKY
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Pop-up Ad Watcher",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Monitors foreground app switches to catch pop-up adware."
        }
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }

    private fun buildMonitoringNotification(text: String): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, PopupAdWatcherService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("AdGuardia Live Monitor")
            .setContentText(text)
            .setContentIntent(openAppIntent)
            .addAction(0, "Stop", stopIntent)
            .setOngoing(true)
            .build()
    }

    private fun updateAlertNotification(appName: String, packageName: String) {
        val uninstallIntent = PendingIntent.getActivity(
            this,
            packageName.hashCode(),
            UninstallHelper.createUninstallIntent(packageName),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("Suspicious Pop-up: $appName")
            .setContentText("Recently jumped to foreground. Tap Uninstall to remove.")
            .setContentIntent(openAppIntent)
            .addAction(0, "Uninstall", uninstallIntent)
            .setOngoing(true)
            .build()

        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(NOTIFICATION_ID, notification)
    }

    companion object {
        const val CHANNEL_ID = "popup_ad_watcher"
        const val NOTIFICATION_ID = 4042
        const val ACTION_STOP = "com.antigravity.spamaddetector.STOP_WATCHER"
    }
}
