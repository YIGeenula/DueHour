package com.duehour.app.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import com.duehour.app.util.AppUpdater
import com.duehour.app.util.ReleaseInfo
import com.duehour.app.util.UpdateCheckResult
import kotlinx.coroutines.launch
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.duehour.app.data.model.BnplProvider
import com.duehour.app.data.model.UserSettings
import com.duehour.app.notifications.NotificationHelper
import com.duehour.app.ui.components.SwissCard
import com.duehour.app.ui.components.SwissTextField
import com.duehour.app.ui.theme.CobaltLink
import com.duehour.app.ui.theme.CrimsonDanger
import com.duehour.app.ui.theme.ForestEmerald
import com.duehour.app.ui.theme.AppThemeMode
import com.duehour.app.ui.theme.parseHexColor
import com.duehour.app.util.ReportExporter
import com.duehour.app.viewmodel.DueHourUiState

@Composable
fun SettingsScreen(
    uiState: DueHourUiState,
    contentPadding: PaddingValues,
    onSaveDisplayName: (String) -> Unit,
    onAddProviderClick: () -> Unit,
    onDeleteProvider: (BnplProvider) -> Unit,
    onUpdateSettings: (UserSettings) -> Unit,
    onUpdateTheme: (AppThemeMode) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var nameInput by remember { mutableStateOf(uiState.userSettings.userName) }
    var triggersExpanded by remember { mutableStateOf(true) }

    LaunchedEffect(uiState.userSettings.userName) {
        nameInput = uiState.userSettings.userName
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val sent = NotificationHelper.showTestNotification(context)
            onShowMessage(
                if (sent) "Test notification sent."
                else "Unable to post notification."
            )
        } else {
            onShowMessage("Notification permission is required to display reminders.")
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = contentPadding.calculateTopPadding() + 16.dp,
            bottom = contentPadding.calculateBottomPadding() + 28.dp
        ),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineMedium
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Profile, BNPL providers, and reminder preferences",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        // Profile
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionOverline("PROFILE")
                SwissCard(contentPadding = PaddingValues(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SwissTextField(
                            value = nameInput,
                            onValueChange = { nameInput = it },
                            label = "Display Name",
                            placeholder = "Fintech User",
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = { onSaveDisplayName(nameInput) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ForestEmerald,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .padding(top = 6.dp)
                                .height(52.dp)
                        ) {
                            Text("Save", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        // Theme Selector
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionOverline("APPEARANCE & THEME")
                SwissCard(contentPadding = PaddingValues(16.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Choose App Aesthetic",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Instantly transform DueHour's design and color palette.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))

                        val currentTheme = try {
                            AppThemeMode.valueOf(uiState.userSettings.selectedTheme)
                        } catch (_: Exception) {
                            AppThemeMode.LIGHT
                        }

                        AppThemeMode.entries.forEach { mode ->
                            val isSelected = mode == currentTheme
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onUpdateTheme(mode) },
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = mode.displayName,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = mode.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (isSelected) {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text("✓", color = MaterialTheme.colorScheme.onPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Custom BNPL Providers
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionOverline("PAYMENT PROVIDERS")
                SwissCard(contentPadding = PaddingValues(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Add Custom BNPL Provider",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Add new merchant or BNPL services",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Button(
                            onClick = onAddProviderClick,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ForestEmerald,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add", fontWeight = FontWeight.SemiBold)
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    Spacer(modifier = Modifier.height(12.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        uiState.allProviders.forEach { provider ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(parseHexColor(provider.colorHex))
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = provider.name,
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontWeight = FontWeight.Medium
                                        )
                                    )
                                }
                                if (provider.isBuiltIn) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                    ) {
                                        Text(
                                            text = "Default",
                                            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                } else {
                                    IconButton(
                                        onClick = { onDeleteProvider(provider) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = "Delete ${provider.name}",
                                            tint = CrimsonDanger,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Notification Reminders
        item {
            val settings = uiState.userSettings
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionOverline("NOTIFICATION REMINDERS")
                SwissCard(contentPadding = PaddingValues(16.dp)) {
                    ReminderToggleRow(
                        title = "Enable Notifications",
                        subtitle = "Master switch for due date reminders",
                        checked = settings.notificationsEnabled,
                        onCheckedChange = { enabled ->
                            onUpdateSettings(settings.copy(notificationsEnabled = enabled))
                        }
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { triggersExpanded = !triggersExpanded }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Reminder Days Trigger",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Customize advance and due day alerts",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (triggersExpanded) {
                                    Icons.Outlined.KeyboardArrowUp
                                } else {
                                    Icons.Outlined.KeyboardArrowDown
                                },
                                contentDescription = null,
                                tint = CobaltLink,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = if (triggersExpanded) "Collapse" else "Expand",
                                style = MaterialTheme.typography.labelLarge.copy(color = CobaltLink)
                            )
                        }
                    }

                    AnimatedVisibility(visible = triggersExpanded) {
                        Column(
                            modifier = Modifier.padding(top = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ReminderToggleRow(
                                title = "7 Days Before Due",
                                subtitle = "Advance reminder for upcoming payments",
                                checked = settings.notify7DaysBefore,
                                enabled = settings.notificationsEnabled,
                                onCheckedChange = {
                                    onUpdateSettings(settings.copy(notify7DaysBefore = it))
                                }
                            )
                            ReminderToggleRow(
                                title = "3 Days Before Due",
                                subtitle = "Second heads-up reminder",
                                checked = settings.notify3DaysBefore,
                                enabled = settings.notificationsEnabled,
                                onCheckedChange = {
                                    onUpdateSettings(settings.copy(notify3DaysBefore = it))
                                }
                            )
                            ReminderToggleRow(
                                title = "1 Day Before Due",
                                subtitle = "Urgent reminder for tomorrow's due date",
                                checked = settings.notify1DayBefore,
                                enabled = settings.notificationsEnabled,
                                onCheckedChange = {
                                    onUpdateSettings(settings.copy(notify1DayBefore = it))
                                }
                            )
                            ReminderToggleRow(
                                title = "On Due Date",
                                subtitle = "Reminder when installment is due today",
                                checked = settings.notifyOnDueDate,
                                enabled = settings.notificationsEnabled,
                                onCheckedChange = {
                                    onUpdateSettings(settings.copy(notifyOnDueDate = it))
                                }
                            )
                            ReminderToggleRow(
                                title = "Overdue Alert",
                                subtitle = "Critical warnings when a payment is past due",
                                checked = settings.notifyOverdue,
                                enabled = settings.notificationsEnabled,
                                onCheckedChange = {
                                    onUpdateSettings(settings.copy(notifyOverdue = it))
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                OutlinedButton(
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            !NotificationHelper.hasNotificationPermission(context)
                        ) {
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            val sent = NotificationHelper.showTestNotification(context)
                            onShowMessage(
                                if (sent) "Test notification triggered."
                                else "Unable to display notification."
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = CobaltLink
                    )
                ) {
                    Icon(
                        imageVector = Icons.Outlined.NotificationsActive,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Trigger Test Notification",
                        style = MaterialTheme.typography.labelLarge.copy(color = CobaltLink)
                    )
                }
            }
        }

        // Export Reports (PDF / CSV)
        item {
            SwissCard(contentPadding = PaddingValues(18.dp)) {
                SectionOverline(text = "REPORTS & EXPORT")
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Download your financial statement as a styled PDF or raw CSV.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            ReportExporter.exportPdfToDownloads(context, uiState.plans)
                                .onSuccess { name -> onShowMessage("Saved PDF to Downloads: $name") }
                                .onFailure { err -> onShowMessage("PDF export failed: ${err.message}") }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Text(
                            text = "Export PDF",
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            ReportExporter.exportCsvToDownloads(context, uiState.plans)
                                .onSuccess { name -> onShowMessage("Saved CSV to Downloads: $name") }
                                .onFailure { err -> onShowMessage("CSV export failed: ${err.message}") }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Text(
                            text = "Export CSV",
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }
                }
            }
        }

        // App Updates (GitHub Releases)
        item {
            val coroutineScope = rememberCoroutineScope()
            var isChecking by remember { mutableStateOf(false) }
            var isDownloading by remember { mutableStateOf(false) }
            var downloadProgress by remember { mutableStateOf(0) }
            var availableRelease by remember { mutableStateOf<ReleaseInfo?>(null) }
            val currentVersion = remember { AppUpdater.getCurrentVersionName(context) }

            SwissCard(contentPadding = PaddingValues(18.dp)) {
                SectionOverline(text = "APP UPDATES")
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Current Version: v$currentVersion",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
                Spacer(modifier = Modifier.height(12.dp))

                if (isDownloading) {
                    Text(
                        text = "Downloading update... $downloadProgress%",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = CobaltLink,
                            fontWeight = FontWeight.Medium
                        )
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { downloadProgress / 100f },
                        modifier = Modifier.fillMaxWidth(),
                        color = CobaltLink
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }

                OutlinedButton(
                    onClick = {
                        if (isChecking || isDownloading) return@OutlinedButton
                        isChecking = true
                        coroutineScope.launch {
                            when (val result = AppUpdater.checkForUpdate(context)) {
                                is UpdateCheckResult.UpdateAvailable -> {
                                    availableRelease = result.release
                                }
                                is UpdateCheckResult.UpToDate -> {
                                    onShowMessage("You're already on the latest version (v$currentVersion).")
                                }
                                is UpdateCheckResult.Error -> {
                                    onShowMessage(result.message)
                                }
                            }
                            isChecking = false
                        }
                    },
                    enabled = !isChecking && !isDownloading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = CobaltLink
                    )
                ) {
                    Icon(
                        imageVector = Icons.Outlined.SystemUpdate,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isChecking) "Checking for Updates..." else "Check for Updates",
                        style = MaterialTheme.typography.labelLarge.copy(color = CobaltLink)
                    )
                }
            }

            availableRelease?.let { release ->
                AlertDialog(
                    onDismissRequest = { if (!isDownloading) availableRelease = null },
                    title = {
                        Text(
                            text = "Update Available (v${release.versionName})",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    },
                    text = {
                        Text(
                            text = release.releaseNotes.ifBlank {
                                "A new version of DueHour is ready to install over your current version."
                            },
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                if (!AppUpdater.canRequestPackageInstalls(context)) {
                                    onShowMessage("Please allow 'Install unknown apps' for DueHour, then tap Update again.")
                                    AppUpdater.openInstallPermissionSettings(context)
                                    return@Button
                                }
                                availableRelease = null
                                isDownloading = true
                                downloadProgress = 0
                                coroutineScope.launch {
                                    val apkFile = AppUpdater.downloadApk(
                                        context = context,
                                        downloadUrl = release.apkDownloadUrl,
                                        onProgress = { progress -> downloadProgress = progress }
                                    )
                                    isDownloading = false
                                    if (apkFile != null) {
                                        AppUpdater.installApk(context, apkFile)
                                    } else {
                                        onShowMessage("Failed to download update APK.")
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CobaltLink)
                        ) {
                            Text("Update Now")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { availableRelease = null }) {
                            Text("Later")
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun SectionOverline(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium.copy(
            letterSpacing = 1.2.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    )
}

@Composable
private fun ReminderToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium
            )
        }
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = ForestEmerald,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = MaterialTheme.colorScheme.outline,
                uncheckedBorderColor = MaterialTheme.colorScheme.outline
            )
        )
    }
}
