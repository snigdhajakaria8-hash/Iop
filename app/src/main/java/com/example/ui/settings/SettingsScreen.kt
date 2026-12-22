package com.example.ui.settings

import android.Manifest
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Exposure
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.cloud.CloudSyncUiState
import com.example.data.local.RegisteredDeviceEntity
import com.example.data.settings.AppLanguage
import com.example.data.settings.UserPreferences
import com.example.ui.theme.AppearanceMode
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LiquidGlassTopBar
import com.example.ui.theme.LocalLiquidGlassPalette
import com.example.util.CurrentDeviceInfo
import com.example.util.DeviceHuntManager
import com.example.util.LocalAppStrings
import com.example.util.LocalGlassSoundPlayer
import com.example.util.NotificationHelper

@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    currentDevice: CurrentDeviceInfo,
    registeredDevices: List<RegisteredDeviceEntity>,
    accountName: String?,
    accountEmail: String?,
    syncState: CloudSyncUiState,
    onBack: () -> Unit,
    onAppearanceChanged: (AppearanceMode) -> Unit,
    onLanguageChanged: (AppLanguage) -> Unit,
    onPrecisionChanged: (Int) -> Unit,
    onNotificationsChanged: (Boolean) -> Unit,
    onSoundEffectsChanged: (Boolean) -> Unit,
    onHapticsChanged: (Boolean) -> Unit,
    onPerformanceModeChanged: (Boolean) -> Unit,
    onUnregisterDevice: () -> Unit,
    onRemoveCloudDevice: (String) -> Unit,
    onSyncNow: () -> Unit,
    onSignOut: () -> Unit
) {
    val palette = LocalLiquidGlassPalette.current
    val strings = LocalAppStrings.current
    val soundPlayer = LocalGlassSoundPlayer.current
    val context = LocalContext.current

    var showAppearanceDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showPrecisionDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showCreatorDialog by remember { mutableStateOf(false) }
    var showUnregisterDialog by remember { mutableStateOf(false) }
    var deviceToRemove by remember { mutableStateOf<RegisteredDeviceEntity?>(null) }
    val clipboard = LocalClipboardManager.current

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onNotificationsChanged(true)
            NotificationHelper.sendNotification(
                context,
                strings.appName,
                "Rate & calculation notifications enabled."
            )
        } else {
            onNotificationsChanged(false)
            Toast.makeText(context, "Notification permission denied", Toast.LENGTH_SHORT).show()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .widthIn(max = 600.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        LiquidGlassTopBar(
            title = strings.settings,
            onLeadingClick = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            CloudSyncAccountCard(
                accountName = accountName,
                accountEmail = accountEmail,
                syncState = syncState,
                onSyncNow = onSyncNow,
                onSignOut = onSignOut,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_cloud_sync_card")
            )

            Spacer(modifier = Modifier.height(14.dp))

            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                elevated = true,
                contentPadding = 4.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    val appearanceLabel = when (preferences.appearanceMode) {
                        AppearanceMode.DARK -> strings.dark
                        AppearanceMode.LIGHT -> strings.light
                        AppearanceMode.SYSTEM -> strings.system
                    }
                    SettingsNavRow(
                        icon = Icons.Outlined.Palette,
                        title = strings.appearance,
                        valueText = appearanceLabel,
                        onClick = { showAppearanceDialog = true },
                        modifier = Modifier.testTag("settings_appearance")
                    )
                    GlassDivider()

                    SettingsNavRow(
                        icon = Icons.Outlined.Language,
                        title = strings.language,
                        valueText = preferences.language.displayName,
                        onClick = { showLanguageDialog = true },
                        modifier = Modifier.testTag("settings_language")
                    )
                    GlassDivider()

                    SettingsNavRow(
                        icon = Icons.Outlined.Exposure,
                        title = strings.decimalPrecision,
                        valueText = "${preferences.decimalPrecision}",
                        onClick = { showPrecisionDialog = true },
                        modifier = Modifier.testTag("settings_precision")
                    )
                    GlassDivider()

                    SettingsToggleRow(
                        icon = Icons.Outlined.Notifications,
                        title = strings.notifications,
                        checked = preferences.notificationsEnabled,
                        onCheckedChange = { enable ->
                            if (enable) {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    !NotificationHelper.hasNotificationPermission(context)
                                ) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onNotificationsChanged(true)
                                    NotificationHelper.sendNotification(
                                        context,
                                        strings.appName,
                                        "Rate & calculation notifications enabled."
                                    )
                                }
                            } else {
                                onNotificationsChanged(false)
                            }
                        },
                        modifier = Modifier.testTag("settings_notifications")
                    )
                    GlassDivider()

                    SettingsToggleRow(
                        icon = Icons.Outlined.VolumeUp,
                        title = strings.soundEffects,
                        checked = preferences.soundEffectsEnabled,
                        onCheckedChange = { enable ->
                            onSoundEffectsChanged(enable)
                            if (enable) soundPlayer?.playTap(isActionKey = true)
                        },
                        modifier = Modifier.testTag("settings_sound_effects")
                    )
                    GlassDivider()

                    SettingsToggleRow(
                        icon = Icons.Outlined.Vibration,
                        title = strings.hapticFeedback,
                        checked = preferences.hapticsEnabled,
                        onCheckedChange = onHapticsChanged,
                        modifier = Modifier.testTag("settings_haptics")
                    )
                    GlassDivider()

                    SettingsToggleRow(
                        icon = Icons.Outlined.Speed,
                        title = strings.performanceMode,
                        checked = preferences.performanceModeEnabled,
                        onCheckedChange = onPerformanceModeChanged,
                        modifier = Modifier.testTag("settings_performance_mode")
                    )
                    GlassDivider()

                    SettingsNavRow(
                        icon = Icons.Outlined.PrivacyTip,
                        title = strings.privacySecurity,
                        valueText = null,
                        onClick = { showPrivacyDialog = true },
                        modifier = Modifier.testTag("settings_privacy")
                    )
                    GlassDivider()

                    SettingsNavRow(
                        icon = Icons.Outlined.Info,
                        title = strings.aboutApp,
                        valueText = null,
                        onClick = { showAboutDialog = true },
                        modifier = Modifier.testTag("settings_about")
                    )
                    GlassDivider()

                    SettingsNavRow(
                        icon = Icons.Outlined.Person,
                        title = strings.aboutCreator,
                        valueText = "ventar apps",
                        onClick = { showCreatorDialog = true },
                        modifier = Modifier.testTag("settings_about_creator")
                    )
                    GlassDivider()

                    SettingsNavRow(
                        icon = Icons.Outlined.Share,
                        title = strings.shareApp,
                        valueText = null,
                        onClick = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "${strings.appName} — ${strings.tagline}"
                                )
                            }
                            context.startActivity(Intent.createChooser(shareIntent, strings.shareApp))
                        },
                        modifier = Modifier.testTag("settings_share")
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            HuntingSystemCard(
                title = strings.huntingSystem,
                unregisterLabel = strings.unregister,
                currentDevice = currentDevice,
                registeredDevices = registeredDevices,
                isCloudSynced = syncState is CloudSyncUiState.Synced,
                isOffline = syncState is CloudSyncUiState.Offline,
                onCopyReport = {
                    val isReg = registeredDevices.any { it.modelKey == currentDevice.modelKey }
                    clipboard.setText(
                        AnnotatedString(DeviceHuntManager.formatDeviceReport(currentDevice, isReg))
                    )
                    Toast.makeText(context, strings.copiedToast, Toast.LENGTH_SHORT).show()
                },
                onUnregisterClick = { showUnregisterDialog = true },
                onRemoveDeviceClick = { device -> deviceToRemove = device },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_hunting_system")
            )

            Spacer(modifier = Modifier.height(20.dp))
        }
    }

    if (showAppearanceDialog) {
        AlertDialog(
            onDismissRequest = { showAppearanceDialog = false },
            title = { Text(strings.appearance) },
            text = {
                Column {
                    AppearanceMode.entries.forEach { mode ->
                        val label = when (mode) {
                            AppearanceMode.DARK -> "${strings.dark} (Liquid Sapphire)"
                            AppearanceMode.LIGHT -> "${strings.light} (Frosted Sky)"
                            AppearanceMode.SYSTEM -> strings.system
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onAppearanceChanged(mode)
                                    showAppearanceDialog = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = preferences.appearanceMode == mode,
                                onClick = {
                                    onAppearanceChanged(mode)
                                    showAppearanceDialog = false
                                }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(label)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAppearanceDialog = false }) { Text(strings.close) }
            }
        )
    }

    if (showLanguageDialog) {
        AlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            title = { Text(strings.language) },
            text = {
                Column {
                    AppLanguage.entries.forEach { lang ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onLanguageChanged(lang)
                                    showLanguageDialog = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = preferences.language == lang,
                                onClick = {
                                    onLanguageChanged(lang)
                                    showLanguageDialog = false
                                }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(lang.displayName)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLanguageDialog = false }) { Text(strings.close) }
            }
        )
    }

    if (showPrecisionDialog) {
        AlertDialog(
            onDismissRequest = { showPrecisionDialog = false },
            title = { Text(strings.decimalPrecision) },
            text = {
                Column {
                    listOf(2, 4, 6, 8, 10).forEach { digits ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onPrecisionChanged(digits)
                                    showPrecisionDialog = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = preferences.decimalPrecision == digits,
                                onClick = {
                                    onPrecisionChanged(digits)
                                    showPrecisionDialog = false
                                }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("$digits digits")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPrecisionDialog = false }) { Text(strings.close) }
            }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text(strings.privacySecurity) },
            text = {
                Text(
                    "Your calculation history and registered Hunting System devices are stored locally and synced privately to your Google account in Cloud Firestore. Only your signed-in account can access your records. Live exchange rates are fetched from public APIs."
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) { Text(strings.close) }
            }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text(strings.appName) },
            text = {
                Text(
                    "Version ${BuildConfig.VERSION_NAME}\n\n${strings.tagline}\n\nIncludes Standard & Scientific Calculator (INV, DEG/RAD, ANS), Persistent History, Live 160+ Currency Checker with Trend Charts, 8-Category Unit Converter, Percentage & BMI Tools."
                )
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) { Text(strings.close) }
            }
        )
    }

    if (showCreatorDialog) {
        AlertDialog(
            onDismissRequest = { showCreatorDialog = false },
            title = { Text(strings.aboutCreator) },
            text = {
                Column {
                    CreatorDetailRow(
                        icon = Icons.Outlined.Person,
                        label = "Name",
                        value = "ventar apps"
                    )
                    Spacer(modifier = Modifier.padding(top = 12.dp))
                    CreatorDetailRow(
                        icon = Icons.Outlined.Email,
                        label = "Email",
                        value = "sni***@gmail.com"
                    )
                    Spacer(modifier = Modifier.padding(top = 12.dp))
                    CreatorDetailRow(
                        icon = Icons.Outlined.Phone,
                        label = "Phone",
                        value = "013******17"
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showCreatorDialog = false }) { Text(strings.close) }
            }
        )
    }

    if (showUnregisterDialog) {
        AlertDialog(
            onDismissRequest = { showUnregisterDialog = false },
            title = { Text("${strings.unregister} Device?") },
            text = {
                Text(
                    "Unregistering ${currentDevice.company} ${currentDevice.modelNumber} will lock the app immediately. Next time you open it, you will need to tap ${strings.register} to use the app again."
                )
            },
            dismissButton = {
                TextButton(onClick = { showUnregisterDialog = false }) {
                    Text("Cancel")
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showUnregisterDialog = false
                        onUnregisterDevice()
                    },
                    modifier = Modifier.testTag("confirm_unregister_button")
                ) {
                    Text(strings.unregister, color = CoralAlert)
                }
            }
        )
    }

    val pendingRemove = deviceToRemove
    if (pendingRemove != null) {
        AlertDialog(
            onDismissRequest = { deviceToRemove = null },
            title = { Text("Remove Cloud Device?") },
            text = {
                Text(
                    "Remove ${pendingRemove.company} ${pendingRemove.modelNumber} from your cloud-synced Hunting System list?"
                )
            },
            dismissButton = {
                TextButton(onClick = { deviceToRemove = null }) {
                    Text("Cancel")
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val key = pendingRemove.modelKey
                        deviceToRemove = null
                        onRemoveCloudDevice(key)
                    },
                    modifier = Modifier.testTag("confirm_remove_cloud_device_button")
                ) {
                    Text("Remove", color = CoralAlert)
                }
            }
        )
    }
}

@Composable
private fun CreatorDetailRow(
    icon: ImageVector,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    title: String,
    valueText: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalLiquidGlassPalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = palette.textPrimary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = palette.textPrimary,
            modifier = Modifier.weight(1f)
        )
        if (valueText != null) {
            Text(
                text = valueText,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )
            Spacer(modifier = Modifier.width(4.dp))
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = palette.textSecondary,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalLiquidGlassPalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = palette.textPrimary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = palette.textPrimary,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = EmeraldGlow,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = palette.glassFillBottom
            )
        )
    }
}

@Composable
private fun GlassDivider() {
    val palette = LocalLiquidGlassPalette.current
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        thickness = 0.8.dp,
        color = palette.dividerColor
    )
}

@Composable
private fun HuntingSystemCard(
    title: String,
    unregisterLabel: String,
    currentDevice: CurrentDeviceInfo,
    registeredDevices: List<RegisteredDeviceEntity>,
    isCloudSynced: Boolean,
    isOffline: Boolean,
    onCopyReport: () -> Unit,
    onUnregisterClick: () -> Unit,
    onRemoveDeviceClick: (RegisteredDeviceEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalLiquidGlassPalette.current
    val isCurrentRegistered = registeredDevices.any { it.modelKey == currentDevice.modelKey }

    LiquidGlassCard(
        modifier = modifier,
        shape = RoundedCornerShape(26.dp),
        elevated = true,
        contentPadding = 16.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhoneAndroid,
                        contentDescription = title,
                        tint = palette.textPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                }

                IconButton(
                    onClick = onCopyReport,
                    modifier = Modifier.testTag("hunting_copy_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = "Copy device info",
                        tint = palette.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(EmeraldGlow.copy(alpha = 0.20f))
                        .border(1.dp, EmeraldGlow.copy(alpha = 0.65f), RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = EmeraldGlow,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (isCurrentRegistered) "Registered" else "Registering…",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = EmeraldGlow
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            HuntingInfoLine(label = "Company", value = currentDevice.company)
            Spacer(modifier = Modifier.height(8.dp))
            HuntingInfoLine(label = "Device Name", value = currentDevice.deviceName)
            Spacer(modifier = Modifier.height(8.dp))
            HuntingInfoLine(label = "Model Number", value = currentDevice.modelNumber)
            Spacer(modifier = Modifier.height(8.dp))
            HuntingInfoLine(label = "System", value = "${currentDevice.androidVersion} • ${currentDevice.codeName}")

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(50))
                    .background(CoralAlert.copy(alpha = 0.16f))
                    .border(1.dp, CoralAlert.copy(alpha = 0.60f), RoundedCornerShape(50))
                    .clickable(onClick = onUnregisterClick)
                    .testTag("hunting_unregister_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.LinkOff,
                    contentDescription = null,
                    tint = CoralAlert,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "$unregisterLabel This Device",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = CoralAlert
                )
            }

            if (registeredDevices.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(thickness = 0.8.dp, color = palette.dividerColor)
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isOffline) {
                            "Registered Models • Offline (${registeredDevices.size})"
                        } else {
                            "Cloud Registered Models (${registeredDevices.size})"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.textSecondary
                    )
                    if (isOffline) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(CoralAlert.copy(alpha = 0.14f))
                                .border(0.8.dp, CoralAlert.copy(alpha = 0.45f), RoundedCornerShape(50))
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudOff,
                                contentDescription = "Offline",
                                tint = CoralAlert,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "Offline",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = CoralAlert
                            )
                        }
                    } else if (isCloudSynced) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(EmeraldGlow.copy(alpha = 0.16f))
                                .border(0.8.dp, EmeraldGlow.copy(alpha = 0.50f), RoundedCornerShape(50))
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudDone,
                                contentDescription = "Cloud online",
                                tint = EmeraldGlow,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "Online",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = EmeraldGlow
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    registeredDevices.forEach { device ->
                        val isThisPhone = device.modelKey == currentDevice.modelKey
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(palette.glassFillBottom)
                                .border(
                                    width = 0.8.dp,
                                    color = if (isThisPhone) {
                                        EmeraldGlow.copy(alpha = 0.55f)
                                    } else {
                                        palette.glassBorderTop.copy(alpha = 0.30f)
                                    },
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .padding(start = 12.dp, end = if (isThisPhone) 12.dp else 4.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "${device.company} • ${device.modelNumber}",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.textPrimary
                                    )
                                    if (isThisPhone) {
                                        Text(
                                            text = "This Phone",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = EmeraldGlow
                                        )
                                    }
                                }
                                Text(
                                    text = "${device.deviceName} • ${DeviceHuntManager.formatTimestamp(device.registeredAtMillis)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textMuted
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(palette.glassFillTop)
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "${device.sessionCount}×",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.textPrimary
                                )
                            }
                            if (!isThisPhone) {
                                IconButton(
                                    onClick = { onRemoveDeviceClick(device) },
                                    modifier = Modifier.testTag("remove_cloud_device_${device.modelKey}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Remove ${device.modelNumber}",
                                        tint = CoralAlert.copy(alpha = 0.85f),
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
}

@Composable
private fun CloudSyncAccountCard(
    accountName: String?,
    accountEmail: String?,
    syncState: CloudSyncUiState,
    onSyncNow: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalLiquidGlassPalette.current
    val strings = LocalAppStrings.current

    val isSyncing = syncState is CloudSyncUiState.Syncing
    val isOffline = syncState is CloudSyncUiState.Offline
    val isError = syncState is CloudSyncUiState.Error
    val statusColor = when {
        isError || isOffline -> CoralAlert
        syncState is CloudSyncUiState.Synced -> EmeraldGlow
        else -> palette.textSecondary
    }
    val statusText = when (syncState) {
        CloudSyncUiState.Idle -> strings.cloudSync
        CloudSyncUiState.Offline -> "Offline"
        CloudSyncUiState.Syncing -> strings.syncing
        is CloudSyncUiState.Synced -> strings.synced
        is CloudSyncUiState.Error -> "Sync Error"
    }

    LiquidGlassCard(
        modifier = modifier,
        shape = RoundedCornerShape(26.dp),
        elevated = true,
        contentPadding = 16.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.glassFillTop)
                            .border(1.dp, palette.glassBorderTop.copy(alpha = 0.45f), RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountCircle,
                            contentDescription = "Google account",
                            tint = palette.textPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = accountName?.takeIf { it.isNotBlank() } ?: "Google Account",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary,
                            maxLines = 1
                        )
                        if (!accountEmail.isNullOrBlank()) {
                            Text(
                                text = accountEmail,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(statusColor.copy(alpha = 0.18f))
                        .border(1.dp, statusColor.copy(alpha = 0.55f), RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    when {
                        isSyncing -> CircularProgressIndicator(
                            color = statusColor,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(12.dp)
                        )
                        isError || isOffline -> Icon(
                            imageVector = Icons.Rounded.CloudOff,
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(14.dp)
                        )
                        else -> Icon(
                            imageVector = Icons.Rounded.CloudDone,
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = statusColor
                    )
                }
            }

            if (isOffline) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "No internet connection • Showing cached data",
                    style = MaterialTheme.typography.labelSmall,
                    color = CoralAlert.copy(alpha = 0.90f)
                )
            } else if (syncState is CloudSyncUiState.Synced) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "${syncState.syncedDevices} devices • ${syncState.syncedCalculations} calculations • ${DeviceHuntManager.formatTimestamp(syncState.lastSyncedMillis)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textMuted
                )
            } else if (syncState is CloudSyncUiState.Error) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = syncState.message,
                    style = MaterialTheme.typography.labelSmall,
                    color = CoralAlert
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(50))
                        .background(EmeraldGlow.copy(alpha = 0.18f))
                        .border(1.dp, EmeraldGlow.copy(alpha = 0.60f), RoundedCornerShape(50))
                        .clickable(enabled = !isSyncing, onClick = onSyncNow)
                        .testTag("cloud_sync_now_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Sync,
                        contentDescription = null,
                        tint = EmeraldGlow,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.syncNow,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = EmeraldGlow
                    )
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(50))
                        .background(palette.glassFillBottom)
                        .border(1.dp, palette.glassBorderTop.copy(alpha = 0.45f), RoundedCornerShape(50))
                        .clickable(onClick = onSignOut)
                        .testTag("google_sign_out_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = null,
                        tint = palette.textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.signOut,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.textPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun HuntingInfoLine(
    label: String,
    value: String
) {
    val palette = LocalLiquidGlassPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textSecondary
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = palette.textPrimary,
            textAlign = TextAlign.End
        )
    }
}
