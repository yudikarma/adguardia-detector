package com.antigravity.spamaddetector.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.text.format.DateUtils
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.antigravity.spamaddetector.data.RecentPopupEvent
import com.antigravity.spamaddetector.data.RiskLevel
import com.antigravity.spamaddetector.data.ScannedApp
import com.antigravity.spamaddetector.ui.AppFilter
import com.antigravity.spamaddetector.ui.MainUiState
import com.antigravity.spamaddetector.ui.theme.RiskHighColor
import com.antigravity.spamaddetector.ui.theme.RiskHighContainer
import com.antigravity.spamaddetector.ui.theme.RiskLowColor
import com.antigravity.spamaddetector.ui.theme.RiskLowContainer
import com.antigravity.spamaddetector.ui.theme.RiskMediumColor
import com.antigravity.spamaddetector.ui.theme.RiskMediumContainer
import com.antigravity.spamaddetector.ui.theme.RiskSafeColor
import com.antigravity.spamaddetector.ui.theme.RiskSafeContainer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    state: MainUiState,
    onRefresh: () -> Unit,
    onSearchChange: (String) -> Unit,
    onFilterChange: (AppFilter) -> Unit,
    onSelectApp: (ScannedApp?) -> Unit,
    onSelectPackage: (String) -> Unit,
    onUninstallApp: (String) -> Unit,
    onOpenAppSettings: (String) -> Unit,
    onOpenOverlaySettings: (String) -> Unit,
    onOpenDeviceAdminSettings: () -> Unit,
    onRequestUsageAccess: () -> Unit,
    onRequestNotifications: () -> Unit,
    onToggleWatcher: (Boolean) -> Unit,
    onDismissStatusMessage: () -> Unit
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.statusMessage) {
        state.statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            onDismissStatusMessage()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "AdGuardia Detector",
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "No Root • No PC Required",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onRefresh) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Rescan apps"
                        )
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.Security, contentDescription = null) },
                    label = { Text("Threat Scan") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.History, contentDescription = null) },
                    label = { Text("Pop-up Catcher") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.Shield, contentDescription = null) },
                    label = { Text("Permissions") }
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                0 -> ScannerTab(
                    state = state,
                    onSearchChange = onSearchChange,
                    onFilterChange = onFilterChange,
                    onSelectApp = onSelectApp,
                    onUninstallApp = onUninstallApp,
                    onRequestUsageAccess = onRequestUsageAccess
                )

                1 -> PopupCatcherTab(
                    state = state,
                    onRequestUsageAccess = onRequestUsageAccess,
                    onToggleWatcher = onToggleWatcher,
                    onSelectPackage = onSelectPackage,
                    onUninstallApp = onUninstallApp,
                    onRefresh = onRefresh
                )

                2 -> PermissionsAndGuideTab(
                    state = state,
                    onRequestUsageAccess = onRequestUsageAccess,
                    onRequestNotifications = onRequestNotifications,
                    onOpenDeviceAdminSettings = onOpenDeviceAdminSettings
                )
            }
        }
    }

    state.selectedApp?.let { app ->
        ModalBottomSheet(
            onDismissRequest = { onSelectApp(null) }
        ) {
            AppRemovalSheet(
                app = app,
                onUninstall = { onUninstallApp(app.packageName) },
                onOpenAppSettings = { onOpenAppSettings(app.packageName) },
                onOpenOverlaySettings = { onOpenOverlaySettings(app.packageName) },
                onOpenDeviceAdminSettings = onOpenDeviceAdminSettings
            )
        }
    }
}

@Composable
private fun ScannerTab(
    state: MainUiState,
    onSearchChange: (String) -> Unit,
    onFilterChange: (AppFilter) -> Unit,
    onSelectApp: (ScannedApp) -> Unit,
    onUninstallApp: (String) -> Unit,
    onRequestUsageAccess: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SummaryCard(
                highCount = state.highRiskCount,
                mediumCount = state.mediumRiskCount,
                safeCount = state.safeCount,
                totalCount = state.apps.size
            )
        }

        if (!state.permissions.hasUsageStatsAccess) {
            item {
                UsageAccessPromptCard(onGrantClick = onRequestUsageAccess)
            }
        }

        item {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onSearchChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search app name or package…") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AppFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = state.selectedFilter == filter,
                        onClick = { onFilterChange(filter) },
                        label = { Text(filter.label) }
                    )
                }
            }
        }

        if (state.isScanning) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Scanning installed apps for adware signals…")
                    }
                }
            }
        } else if (state.filteredApps.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = RiskSafeColor,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "No matching apps found",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Try switching the filter or clearing your search.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        } else {
            items(state.filteredApps, key = { it.packageName }) { app ->
                ScannedAppCard(
                    app = app,
                    onClick = { onSelectApp(app) },
                    onUninstall = { onUninstallApp(app.packageName) }
                )
            }
        }
    }
}

@Composable
private fun SummaryCard(
    highCount: Int,
    mediumCount: Int,
    safeCount: Int,
    totalCount: Int
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        ),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Device Adware Scan",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
                text = "$totalCount user apps scanned (system & brand services whitelisted)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatPill("High Risk", highCount, RiskHighColor, RiskHighContainer, Modifier.weight(1f))
                StatPill("Suspicious", mediumCount, RiskMediumColor, RiskMediumContainer, Modifier.weight(1f))
                StatPill("Low / Safe", safeCount, RiskSafeColor, RiskSafeContainer, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun StatPill(
    label: String,
    count: Int,
    textColor: Color,
    bgColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = bgColor,
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = textColor
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = textColor,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun UsageAccessPromptCard(onGrantClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = RiskMediumContainer),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = RiskMediumColor
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Enable Pop-up Culprit Detection",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = RiskMediumColor
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Grant Usage Access so AdGuardia can catch hidden apps the moment they pop up full-screen ads — no PC or root needed.",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF4E342E)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = onGrantClick,
                colors = ButtonDefaults.buttonColors(containerColor = RiskMediumColor)
            ) {
                Text("Grant Usage Access")
            }
        }
    }
}

@Composable
private fun ScannedAppCard(
    app: ScannedApp,
    onClick: () -> Unit,
    onUninstall: () -> Unit
) {
    val (badgeColor, badgeBg) = riskColors(app.riskLevel)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                AppIconView(drawable = app.icon)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.appName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = app.packageName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    color = badgeBg,
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Text(
                        text = "${app.riskLevel.label} (${app.riskScore})",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor
                    )
                }
            }

            if (app.riskSignals.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                app.riskSignals.take(2).forEach { signal ->
                    Text(
                        text = "• ${signal.title}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Tap for details & removal guide",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                if (app.riskLevel == RiskLevel.HIGH || app.riskLevel == RiskLevel.MEDIUM) {
                    Button(
                        onClick = onUninstall,
                        colors = ButtonDefaults.buttonColors(containerColor = RiskHighColor),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteForever,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Uninstall", style = MaterialTheme.typography.labelMedium)
                    }
                } else {
                    OutlinedButton(
                        onClick = onClick,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("Inspect", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun PopupCatcherTab(
    state: MainUiState,
    onRequestUsageAccess: () -> Unit,
    onToggleWatcher: (Boolean) -> Unit,
    onSelectPackage: (String) -> Unit,
    onUninstallApp: (String) -> Unit,
    onRefresh: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!state.permissions.hasUsageStatsAccess) {
            item {
                UsageAccessPromptCard(onGrantClick = onRequestUsageAccess)
            }
            item {
                InstructionCard(
                    title = "How to Grant Usage Access (No PC / No Root)",
                    steps = listOf(
                        "1. Tap 'Grant Usage Access' above to open Android Settings.",
                        "2. Find 'AdGuardia Detector' in the list.",
                        "3. Turn ON 'Permit usage access' and press Back.",
                        "4. Whenever a random pop-up ad appears, open this tab to see which app launched it!"
                    )
                )
            }
        } else {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Live Background Pop-up Watcher",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Shows a notification with an instant Uninstall button if a risky app jumps to the screen.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = state.isWatcherRunning,
                            onCheckedChange = onToggleWatcher
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Recent Screen Launches (Last 60m)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedButton(onClick = onRefresh) {
                        Text("Refresh")
                    }
                }
            }

            if (state.recentEvents.isEmpty()) {
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Text(
                                text = "No recent app launches recorded yet.",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Next time a pop-up ad appears on your phone, open this screen immediately to catch the culprit.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            } else {
                items(state.recentEvents) { event ->
                    RecentEventCard(
                        event = event,
                        onInspect = { onSelectPackage(event.packageName) },
                        onUninstall = { onUninstallApp(event.packageName) }
                    )
                }
            }
        }
    }
}

@Composable
private fun RecentEventCard(
    event: RecentPopupEvent,
    onInspect: () -> Unit,
    onUninstall: () -> Unit
) {
    val (badgeColor, badgeBg) = riskColors(event.riskLevel)
    val relativeTime = DateUtils.getRelativeTimeSpanString(
        event.timestampMs,
        System.currentTimeMillis(),
        DateUtils.SECOND_IN_MILLIS
    ).toString()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onInspect),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = event.appName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(color = badgeBg, shape = RoundedCornerShape(12.dp)) {
                        Text(
                            text = event.riskLevel.label,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Text(
                    text = "${event.packageName} • $relativeTime",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (event.isHiddenApp || event.isSideloaded) {
                    Text(
                        text = buildList {
                            if (event.isHiddenApp) add("Hidden Icon")
                            if (event.isSideloaded) add("Sideloaded")
                        }.joinToString(" • "),
                        style = MaterialTheme.typography.labelSmall,
                        color = RiskHighColor
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(onClick = onUninstall) {
                Icon(
                    imageVector = Icons.Default.DeleteForever,
                    contentDescription = "Uninstall ${event.appName}",
                    tint = RiskHighColor
                )
            }
        }
    }
}

@Composable
private fun PermissionsAndGuideTab(
    state: MainUiState,
    onRequestUsageAccess: () -> Unit,
    onRequestNotifications: () -> Unit,
    onOpenDeviceAdminSettings: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Permissions (No Root • No PC)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        item {
            PermissionRowCard(
                title = "Installed Apps Scan",
                description = "Allows scanning all installed apps for hidden icons, overlays, and adware signals.",
                isGranted = true,
                actionLabel = "Granted",
                onAction = {}
            )
        }

        item {
            PermissionRowCard(
                title = "App Uninstall Access",
                description = "Allows launching Android's official uninstall dialog for any detected spam app.",
                isGranted = state.permissions.canRequestDeletePackages,
                actionLabel = "Granted",
                onAction = {}
            )
        }

        item {
            PermissionRowCard(
                title = "Usage Access (Pop-up Catcher)",
                description = "Required to detect which app jumped to the screen when a pop-up ad appeared.",
                isGranted = state.permissions.hasUsageStatsAccess,
                actionLabel = if (state.permissions.hasUsageStatsAccess) "Granted" else "Grant Access",
                onAction = onRequestUsageAccess
            )
        }

        item {
            PermissionRowCard(
                title = "Notifications (Live Watcher)",
                description = "Lets the optional background watcher alert you immediately when a pop-up ad triggers.",
                isGranted = state.permissions.hasNotificationPermission,
                actionLabel = if (state.permissions.hasNotificationPermission) "Granted" else "Allow",
                onAction = onRequestNotifications
            )
        }

        item {
            Spacer(modifier = Modifier.height(4.dp))
            InstructionCard(
                title = "Guide: Removing Stubborn Adware Without PC or Root",
                steps = listOf(
                    "1. Stop Pop-ups Immediately: Open the app's details in AdGuardia and tap 'Block Pop-up Overlay' to turn off 'Display over other apps'.",
                    "2. If Uninstall Button is Greyed Out: The adware enabled Device Administrator. Tap 'Open Device Admin Settings' below, turn OFF the suspicious app, then return and tap Uninstall.",
                    "3. Hidden Apps: Apps without a home screen icon won't appear in your launcher, but AdGuardia lists them all so you can uninstall them in one tap."
                )
            )
        }

        item {
            OutlinedButton(
                onClick = onOpenDeviceAdminSettings,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.AdminPanelSettings, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Open Device Admin Settings")
            }
        }
    }
}

@Composable
private fun PermissionRowCard(
    title: String,
    description: String,
    isGranted: Boolean,
    actionLabel: String,
    onAction: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isGranted) Icons.Default.CheckCircle else Icons.Default.Notifications,
                contentDescription = null,
                tint = if (isGranted) RiskSafeColor else RiskMediumColor
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            if (isGranted) {
                Surface(
                    color = RiskSafeContainer,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = actionLabel,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = RiskSafeColor,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                Button(onClick = onAction) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
private fun InstructionCard(
    title: String,
    steps: List<String>
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            steps.forEach { step ->
                Text(
                    text = step,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(vertical = 3.dp)
                )
            }
        }
    }
}

@Composable
private fun AppRemovalSheet(
    app: ScannedApp,
    onUninstall: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onOpenOverlaySettings: () -> Unit,
    onOpenDeviceAdminSettings: () -> Unit
) {
    val (badgeColor, badgeBg) = riskColors(app.riskLevel)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppIconView(drawable = app.icon, sizeDp = 48)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.appName,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${app.packageName} • v${app.versionName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(color = badgeBg, shape = RoundedCornerShape(16.dp)) {
                Text(
                    text = "${app.riskScore}/100",
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = badgeColor
                )
            }
        }

        HorizontalDivider()

        app.malwareMatch?.let { match ->
            Card(colors = CardDefaults.cardColors(containerColor = RiskHighContainer)) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "Global Malware / Adware Match: ${match.family}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = RiskHighColor
                    )
                    Text(
                        text = "${match.category} — ${match.description} (${match.reference})",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF4A1010)
                    )
                }
            }
        }

        if (app.isDeviceAdmin) {
            Card(colors = CardDefaults.cardColors(containerColor = RiskHighContainer)) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "Device Admin Active — Disable Before Uninstalling",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = RiskHighColor
                    )
                    Text(
                        text = "Android blocks uninstalling Device Admin apps. Tap 'Open Device Admin Settings' below, turn OFF '${app.appName}', then come back and tap Uninstall.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF4A1010)
                    )
                }
            }
        }

        Text(
            text = if (app.riskSignals.isEmpty()) "No suspicious adware signals detected."
            else "Detected Signals (${app.riskSignals.size})",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )

        app.riskSignals.forEach { signal ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = "+${signal.weight}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = RiskHighColor,
                    modifier = Modifier.width(34.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = signal.title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = signal.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Button(
            onClick = onUninstall,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = RiskHighColor)
        ) {
            Icon(Icons.Default.DeleteForever, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Uninstall ${app.appName}")
        }

        if (app.isDeviceAdmin) {
            OutlinedButton(
                onClick = onOpenDeviceAdminSettings,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.AdminPanelSettings, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("1. Open Device Admin Settings")
            }
        }

        if (app.hasOverlayPermissionGranted ||
            app.requestedPermissions.contains("android.permission.SYSTEM_ALERT_WINDOW")
        ) {
            OutlinedButton(
                onClick = onOpenOverlaySettings,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Layers, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Block Pop-up Overlay Permission")
            }
        }

        OutlinedButton(
            onClick = onOpenAppSettings,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Settings, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Open System App Info (Force Stop / Remove)")
        }
    }
}

@Composable
private fun AppIconView(drawable: Drawable?, sizeDp: Int = 42) {
    val imageBitmap = remember(drawable) { drawable?.toImageBitmap() }
    if (imageBitmap != null) {
        Image(
            bitmap = imageBitmap,
            contentDescription = null,
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(RoundedCornerShape(10.dp))
        )
    } else {
        Box(
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Security, contentDescription = null)
        }
    }
}

private fun Drawable.toImageBitmap(): ImageBitmap {
    if (this is BitmapDrawable && bitmap != null) {
        return bitmap.asImageBitmap()
    }
    val width = intrinsicWidth.coerceAtLeast(1)
    val height = intrinsicHeight.coerceAtLeast(1)
    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    setBounds(0, 0, canvas.width, canvas.height)
    draw(canvas)
    return bmp.asImageBitmap()
}

private fun riskColors(level: RiskLevel): Pair<Color, Color> = when (level) {
    RiskLevel.HIGH -> RiskHighColor to RiskHighContainer
    RiskLevel.MEDIUM -> RiskMediumColor to RiskMediumContainer
    RiskLevel.LOW -> RiskLowColor to RiskLowContainer
    RiskLevel.SAFE -> RiskSafeColor to RiskSafeContainer
}
