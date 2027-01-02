package com.example.parkwiseai.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.parkwiseai.BuildConfig
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.motion.AnimationPreference
import com.example.parkwiseai.ui.motion.ParkWiseMotion
import com.example.parkwiseai.ui.motion.SmartScrollingHeader
import com.example.parkwiseai.ui.motion.SquashToggleSwitch
import com.example.parkwiseai.ui.motion.rememberIsScrolled
import com.example.parkwiseai.ui.motion.rememberReducedMotion
import com.example.parkwiseai.ui.theme.ParkWiseDimens
import com.example.parkwiseai.ui.theme.ParkWiseTheme
import com.example.parkwiseai.ui.theme.ThemeMode
import com.example.parkwiseai.viewmodel.AppSettingsViewModel
import com.example.parkwiseai.viewmodel.AuthViewModel

/**
 * Screen 45: App Settings — Dark/Light/System theme, English & Tamil language, Demo Mode toggle,
 * Server URL, notification/location/privacy toggles (SquashToggleSwitch), Map & Fuel shortcuts,
 * change password, About & Delete Account confirmation.
 */
@Composable
fun AppSettingsScreen(
    settingsViewModel: AppSettingsViewModel,
    authViewModel: AuthViewModel,
    onOpenMapPreferences: () -> Unit = {},
    onOpenVehicleFuelPreferences: () -> Unit = {},
    onAccountDeleted: () -> Unit,
    onBack: () -> Unit
) {
    val colors = ParkWiseTheme.colors
    val strings = ParkWiseTheme.strings
    val reducedMotion = rememberReducedMotion()
    val settings by settingsViewModel.uiState.collectAsStateWithLifecycle()
    val authState by authViewModel.uiState.collectAsStateWithLifecycle()
    val scrollState = rememberScrollState()
    val isHeaderCollapsed = rememberIsScrolled(scrollState)

    var showChangePassword by remember { mutableStateOf(false) }
    var showServerDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding()
    ) {
        SmartScrollingHeader(
            title = strings.settings,
            subtitle = "Appearance, language, motion and privacy",
            isCollapsed = isHeaderCollapsed,
            onBackClick = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = ParkWiseDimens.ScreenHorizontalPadding, vertical = 12.dp)
        ) {

        // Theme Selector (Dark / Light / System) + Quick Dark Mode Squash Toggle
        ParkWiseCard {
            SettingsSwitchRow(
                title = "Dark Mode",
                subtitle = "Dark navy interface (#0B1120)",
                checked = settings.themeMode == ThemeMode.DARK || (settings.themeMode == ThemeMode.SYSTEM && colors.isDark),
                onCheckedChange = { enabled ->
                    settingsViewModel.setThemeMode(if (enabled) ThemeMode.DARK else ThemeMode.LIGHT)
                }
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(strings.themeTitle, style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
            Spacer(modifier = Modifier.height(10.dp))
            ThemeSelector(
                selectedMode = settings.themeMode,
                onSelect = { settingsViewModel.setThemeMode(it) }
            )

            Spacer(modifier = Modifier.height(18.dp))
            Text(strings.languageTitle, style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                listOf("en" to "English", "ta" to "தமிழ் (Tamil)").forEach { (code, label) ->
                    val active = settings.languageCode.equals(code, ignoreCase = true)
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        color = if (active) colors.primaryBlue.copy(alpha = 0.18f) else colors.secondaryBackground,
                        border = BorderStroke(if (active) 1.5.dp else 1.dp, if (active) colors.primaryBlue else colors.border),
                        onClick = { settingsViewModel.setLanguage(code) }
                    ) {
                        Box(modifier = Modifier.padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                            Text(label, style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Phase 12: Motion Accessibility / Animation Preferences
        ParkWiseCard(
            modifier = Modifier.animateContentSize(ParkWiseMotion.cardSelectTween(reducedMotion))
        ) {
            Text("Animation Preferences", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Control transitions, scrolling headers and interactive motion across the app.",
                style = MaterialTheme.typography.labelSmall,
                color = colors.secondaryText
            )
            Spacer(modifier = Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AnimationPreference.entries.forEach { option ->
                    val selected = settings.animationPreference == option
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) colors.elevatedCard else colors.secondaryBackground,
                        border = BorderStroke(
                            width = if (selected) 1.4.dp else 1.dp,
                            color = if (selected) colors.accentLime.copy(alpha = 0.72f) else colors.border
                        ),
                        onClick = { settingsViewModel.setAnimationPreference(option) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = option.label,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = colors.primaryText
                                )
                                Text(
                                    text = option.description,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.secondaryText
                                )
                            }
                            RadioButton(
                                selected = selected,
                                onClick = { settingsViewModel.setAnimationPreference(option) },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = colors.accentLimeOnSurface,
                                    unselectedColor = colors.mutedText
                                )
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Presentation Demo Mode & Server URL
        ParkWiseCard {
            Text("Connectivity & Presentation", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
            Spacer(modifier = Modifier.height(8.dp))
            SettingsSwitchRow(
                title = strings.demoModeLabel,
                subtitle = "Use clearly labelled Chennai landmark demo data offline",
                checked = settings.demoModeEnabled,
                onCheckedChange = { settingsViewModel.setDemoMode(it) }
            )
            HorizontalDivider(color = colors.border, modifier = Modifier.padding(vertical = 8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Flask API Base URL", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                    Text(authState.serverUrl, style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
                }
                TextButton(onClick = {
                    authViewModel.clearServerTestStatus()
                    showServerDialog = true
                }) {
                    Text("Configure", color = colors.primaryBlue, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Notification, Location & Privacy Preferences
        ParkWiseCard {
            Text("Preferences & Privacy", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
            Spacer(modifier = Modifier.height(8.dp))
            SettingsSwitchRow(
                title = "Push Notifications",
                subtitle = "Bookings, permits, waiting list & gate alerts",
                checked = settings.notificationsEnabled,
                onCheckedChange = { settingsViewModel.setNotificationsEnabled(it) }
            )
            SettingsSwitchRow(
                title = "Parking Expiry Reminders",
                subtitle = "15-minute pre-expiry countdown alerts",
                checked = settings.expiryRemindersEnabled,
                onCheckedChange = { settingsViewModel.setExpiryRemindersEnabled(it) }
            )
            SettingsSwitchRow(
                title = "GPS Location Access",
                subtitle = "Auto-sort nearby hubs & driving ETA",
                checked = settings.locationEnabled,
                onCheckedChange = { settingsViewModel.setLocationEnabled(it) }
            )
            SettingsSwitchRow(
                title = "Auto-Refresh Live Map",
                subtitle = "Automatically refresh parking availability every 30 seconds",
                checked = settings.autoRefreshMapEnabled,
                onCheckedChange = { settingsViewModel.setAutoRefreshMapEnabled(it) }
            )
            SettingsSwitchRow(
                title = "Anonymous Demand Analytics",
                subtitle = "Improve occupancy forecasting accuracy",
                checked = settings.analyticsPrivacyEnabled,
                onCheckedChange = { settingsViewModel.setAnalyticsPrivacyEnabled(it) }
            )
            HorizontalDivider(color = colors.border, modifier = Modifier.padding(vertical = 8.dp))
            SecondaryButton(
                text = "Advanced Map Preferences",
                leadingIcon = Icons.Rounded.Tune,
                onClick = onOpenMapPreferences
            )
            Spacer(modifier = Modifier.height(8.dp))
            SecondaryButton(
                text = "Vehicle Fuel & EV Connector (${settings.vehicleFuelType.label})",
                leadingIcon = Icons.Rounded.EvStation,
                onClick = onOpenVehicleFuelPreferences
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Security & About
        ParkWiseCard {
            Text("Security & About", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
            Spacer(modifier = Modifier.height(10.dp))
            SecondaryButton(
                text = "Change Password",
                leadingIcon = Icons.Rounded.Key,
                onClick = { showChangePassword = true }
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("About ParkWise AI", style = MaterialTheme.typography.bodyMedium, color = colors.secondaryText)
                Text("v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})", style = MaterialTheme.typography.bodyMedium, color = colors.primaryText, fontWeight = FontWeight.SemiBold)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Smart Parking, Digital QR Permits, Demand Forecasting & ANPR Verification.",
                style = MaterialTheme.typography.labelSmall,
                color = colors.secondaryText
            )
            Spacer(modifier = Modifier.height(14.dp))
            OutlinedButton(
                onClick = { showDeleteConfirm = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = ParkWiseDimens.ButtonShape,
                border = BorderStroke(1.dp, colors.error.copy(alpha = 0.6f))
            ) {
                Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = colors.error)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Delete Account", color = colors.error, fontWeight = FontWeight.SemiBold)
            }
        }
        }
    }

    if (showChangePassword) {
        var currentPwd by remember { mutableStateOf("") }
        var newPwd by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showChangePassword = false },
            containerColor = colors.cardBackground,
            shape = ParkWiseDimens.CardShape,
            title = { Text("Change Password", color = colors.primaryText, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    PasswordTextField(value = currentPwd, onValueChange = { currentPwd = it }, label = "Current Password")
                    PasswordTextField(value = newPwd, onValueChange = { newPwd = it }, label = "New Password")
                    if (authState.error != null) ErrorMessage(message = authState.error!!)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    authViewModel.changePassword(currentPwd, newPwd)
                    showChangePassword = false
                }) {
                    Text("Update", color = colors.primaryBlue, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showChangePassword = false }) {
                    Text("Cancel", color = colors.secondaryText)
                }
            }
        )
    }

    if (showServerDialog) {
        ServerConfigDialog(
            currentUrl = authState.serverUrl,
            isTesting = authState.isTestingServer,
            testMessage = authState.serverTestMessage,
            testSuccess = authState.serverTestSuccess,
            onSaveAndTest = { authViewModel.updateServerUrl(it, testConnection = true) },
            onResetDefault = { authViewModel.resetServerUrl() },
            onDismiss = { showServerDialog = false }
        )
    }

    if (showDeleteConfirm) {
        ConfirmationDialog(
            title = "Delete Your Account?",
            message = "This permanently deactivates your ParkWise AI account and clears local cached permits. Active bookings will be cancelled.",
            confirmText = "Delete Account",
            isDestructive = true,
            onConfirm = {
                showDeleteConfirm = false
                authViewModel.deleteAccount(onAccountDeleted)
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = ParkWiseTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
        }
        SquashToggleSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
