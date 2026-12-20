package io.github.greygrudge.blockforge.ui.screens.settings

import android.content.Context
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ScreenLockPortrait
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Update
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.ShapeDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.greygrudge.blockforge.BuildConfig
import io.github.greygrudge.blockforge.R
import io.github.greygrudge.blockforge.designsystem.components.BlockForgePreferenceRow
import io.github.greygrudge.blockforge.designsystem.components.BlockForgeSettingsGroup
import io.github.greygrudge.blockforge.designsystem.components.BlockForgeTableMonoText
import io.github.greygrudge.blockforge.designsystem.theme.LocalBlockForgeMonoFontFamily
import io.github.greygrudge.blockforge.designsystem.theme.ThemeMode
import io.github.greygrudge.blockforge.model.BlockForgeWhatsNewCatalog
import io.github.greygrudge.blockforge.system.SafeguardPreferences
import io.github.greygrudge.blockforge.ui.components.NotificationPermissionCard
import io.github.greygrudge.blockforge.ui.theme.LayoutManager
import kotlinx.coroutines.delay
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AppSettingsScreen(
    storageUsedMb: Long,
    isJavaVersionInstalled: (Int) -> Boolean,
    onInstallJava: (Int) -> Unit,
    onReinstallRuntime: () -> Unit,
    onBack: () -> Unit,
    installingJavaVer: Int? = null,
    javaInstallError: String? = null,
    isCheckGitHubUpdatesEnabled: Boolean = false,
    onToggleCheckGitHubUpdates: (Boolean) -> Unit = {},
    isCheckingUpdate: Boolean = false,
    updateCheckStatusMessage: String? = null,
    onCheckForUpdatesNow: () -> Unit = {},
    onOpenGitHubReleases: () -> Unit = {},
    webAdminEnabled: Boolean = false,
    webAdminLocalUrl: String? = null,
    onRemoteAdminClick: (() -> Unit)? = null,
    onOpenDiagnostics: (() -> Unit)? = null,
    isShowWhatsNewOnUpdateEnabled: Boolean = true,
    onToggleShowWhatsNewOnUpdate: (Boolean) -> Unit = {},
    onOpenWhatsNew: (() -> Unit)? = null,
    themeMode: ThemeMode = ThemeMode.ForgeDark,
    onThemeModeChange: (ThemeMode) -> Unit = {},
    useDynamicColor: Boolean = false,
    onDynamicColorChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
    onAboutClick: (() -> Unit)? = null,
    onCreditsClick: (() -> Unit)? = null
) {
    val colorScheme = MaterialTheme.colorScheme
    val monoFont = LocalBlockForgeMonoFontFamily.current
    val settingsContext = LocalContext.current
    val uiPrefs = remember(settingsContext) {
        settingsContext.getSharedPreferences("blockforge_ui_prefs", Context.MODE_PRIVATE)
    }
    var keepScreenAwake by remember { mutableStateOf(uiPrefs.getBoolean("keep_screen_awake", true)) }

    BackHandler(onBack = onBack)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.settings_screen_title),
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colorScheme.surface,
                    titleContentColor = colorScheme.onSurface,
                    navigationIconContentColor = colorScheme.onSurface
                )
            )
        },
        containerColor = colorScheme.surface,
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = LayoutManager.screenHorizontalPadding, vertical = LayoutManager.screenVerticalPadding)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Appearance & Theme
            BlockForgeSettingsGroup(title = "Appearance & Theme") {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = null,
                            tint = colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Color Scheme",
                            style = MaterialTheme.typography.bodyLarge,
                            color = colorScheme.onSurface
                        )
                    }

                    val themeOptions = listOf(
                        ThemeMode.ForgeDark to "Dark",
                        ThemeMode.SlateLight to "Light",
                        ThemeMode.System to "System"
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        themeOptions.forEachIndexed { index, (mode, label) ->
                            SegmentedButton(
                                selected = themeMode == mode,
                                onClick = { onThemeModeChange(mode) },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = index,
                                    count = themeOptions.size
                                )
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.4f))
                    BlockForgePreferenceRow(
                        title = "Use Wallpaper Dynamic Colors",
                        subtitle = "Adapt theme accents to your wallpaper on Android 12+ (BlockForge Forge is default).",
                        checked = useDynamicColor,
                        onCheckedChange = onDynamicColorChange
                    )
                }
            }

            // Notifications
            NotificationPermissionCard()

            // Container Runtime
            ContainerRuntimeCard(
                storageUsedMb = storageUsedMb,
                onReinstallRuntime = onReinstallRuntime
            )

            // Java Environments
            JavaEnvironmentCard(
                isJavaVersionInstalled = isJavaVersionInstalled,
                installingJavaVer = installingJavaVer,
                javaInstallError = javaInstallError,
                onInstallJava = onInstallJava
            )

            // Remote Admin & Diagnostics
            BlockForgeSettingsGroup(title = "Remote Access & Diagnostics") {
                BlockForgePreferenceRow(
                    title = "Web Remote Admin",
                    subtitle = if (webAdminEnabled && webAdminLocalUrl != null) {
                        "Active at $webAdminLocalUrl"
                    } else {
                        "Access console terminals, files, and telemetry from a browser"
                    },
                    icon = Icons.Rounded.Dns,
                    onClick = { onRemoteAdminClick?.invoke() },
                    trailingContent = {
                        Surface(
                            shape = ShapeDefaults.Small,
                            color = if (webAdminEnabled) colorScheme.primaryContainer else colorScheme.surfaceContainerHighest
                        ) {
                            Text(
                                text = if (webAdminEnabled) "Running" else "Stopped",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (webAdminEnabled) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                )

                if (onOpenDiagnostics != null) {
                    HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.4f))
                    BlockForgePreferenceRow(
                        title = "Diagnostics & Logcat",
                        subtitle = "Capture redacted logs, run tunnel & DNS tests, and export a bundle",
                        icon = Icons.Rounded.BugReport,
                        onClick = onOpenDiagnostics
                    )
                }
            }

            // Behavior & Safeguards
            val safeguardPrefs = remember { SafeguardPreferences(settingsContext) }
            var safeguardConfig by remember { mutableStateOf(safeguardPrefs.load()) }
            val chipColors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = colorScheme.secondaryContainer,
                selectedLabelColor = colorScheme.onSecondaryContainer,
                containerColor = colorScheme.surfaceContainerHighest,
                labelColor = colorScheme.onSurface
            )

            BlockForgeSettingsGroup(title = stringResource(R.string.settings_behavior_section)) {
                BlockForgePreferenceRow(
                    title = stringResource(R.string.settings_keep_awake_title),
                    subtitle = stringResource(R.string.settings_keep_awake_desc),
                    checked = keepScreenAwake,
                    onCheckedChange = { enabled ->
                        keepScreenAwake = enabled
                        uiPrefs.edit().putBoolean("keep_screen_awake", enabled).apply()
                    },
                    icon = Icons.Rounded.ScreenLockPortrait
                )

                HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.4f))

                BlockForgePreferenceRow(
                    title = "Low Battery Auto-Stop",
                    subtitle = "Stop servers when unplugged at or below ${safeguardConfig.minBatteryPercent}%",
                    checked = safeguardConfig.batteryAutoStopEnabled,
                    onCheckedChange = { enabled ->
                        safeguardConfig = safeguardConfig.copy(batteryAutoStopEnabled = enabled)
                        safeguardPrefs.save(safeguardConfig)
                    },
                    icon = Icons.Rounded.BatteryAlert
                )

                if (safeguardConfig.batteryAutoStopEnabled) {
                    FlowRow(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(10, 15, 20).forEach { pct ->
                            FilterChip(
                                selected = safeguardConfig.minBatteryPercent == pct,
                                onClick = {
                                    safeguardConfig = safeguardConfig.copy(minBatteryPercent = pct)
                                    safeguardPrefs.save(safeguardConfig)
                                },
                                label = { Text("$pct%", fontFamily = monoFont) },
                                border = null,
                                colors = chipColors
                            )
                        }
                    }
                }

                HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.4f))

                BlockForgePreferenceRow(
                    title = "Thermal Auto-Stop",
                    subtitle = "Stop servers when battery reaches ${safeguardConfig.maxBatteryTempC}°C",
                    checked = safeguardConfig.thermalAutoStopEnabled,
                    onCheckedChange = { enabled ->
                        safeguardConfig = safeguardConfig.copy(thermalAutoStopEnabled = enabled)
                        safeguardPrefs.save(safeguardConfig)
                    },
                    icon = Icons.Rounded.Thermostat
                )

                if (safeguardConfig.thermalAutoStopEnabled) {
                    FlowRow(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(42, 45, 48).forEach { tempC ->
                            FilterChip(
                                selected = safeguardConfig.maxBatteryTempC == tempC,
                                onClick = {
                                    safeguardConfig = safeguardConfig.copy(maxBatteryTempC = tempC)
                                    safeguardPrefs.save(safeguardConfig)
                                },
                                label = { Text("${tempC}°C", fontFamily = monoFont) },
                                border = null,
                                colors = chipColors
                            )
                        }
                    }
                }
            }

            // App Updates & Releases
            BlockForgeSettingsGroup(title = "App Updates & Releases") {
                BlockForgePreferenceRow(
                    title = "Show What's New After Updates",
                    subtitle = "Open the What's New feature guide when launching a new major or feature update.",
                    checked = isShowWhatsNewOnUpdateEnabled,
                    onCheckedChange = onToggleShowWhatsNewOnUpdate,
                    icon = Icons.Rounded.AutoAwesome
                )

                if (onOpenWhatsNew != null) {
                    HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.4f))
                    BlockForgePreferenceRow(
                        title = "Review What's New in ${BlockForgeWhatsNewCatalog.CURRENT_DISPLAY_VERSION}",
                        icon = Icons.Rounded.AutoAwesome,
                        onClick = onOpenWhatsNew
                    )
                }

                HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.4f))
                BlockForgePreferenceRow(
                    title = "Check for GitHub Releases",
                    subtitle = "Notify when new updates are published to GitHub Releases.",
                    checked = isCheckGitHubUpdatesEnabled,
                    onCheckedChange = onToggleCheckGitHubUpdates,
                    icon = Icons.Rounded.Update
                )

                HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.4f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Release Channel",
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = updateCheckStatusMessage ?: "Installed: v${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontFamily = monoFont,
                            fontWeight = FontWeight.SemiBold,
                            color = if (updateCheckStatusMessage != null) colorScheme.primary else colorScheme.onSurface
                        )
                    }

                    FilledTonalButton(
                        onClick = onCheckForUpdatesNow,
                        enabled = !isCheckingUpdate,
                        shape = ShapeDefaults.Small,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = colorScheme.primaryContainer,
                            contentColor = colorScheme.onPrimaryContainer
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        if (isCheckingUpdate) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Checking...", style = MaterialTheme.typography.labelMedium)
                        } else {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Check Now", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // About BlockForge
            BlockForgeSettingsGroup(title = stringResource(R.string.settings_about_section)) {
                if (onAboutClick != null) {
                    BlockForgePreferenceRow(
                        title = stringResource(R.string.app_name),
                        subtitle = "Version ${BuildConfig.VERSION_NAME} - About & Changelog",
                        icon = Icons.Rounded.Info,
                        onClick = onAboutClick
                    )
                }
                if (onCreditsClick != null) {
                    if (onAboutClick != null) {
                        HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.4f))
                    }
                    BlockForgePreferenceRow(
                        title = "Credits & Open-Source Licenses",
                        subtitle = "Third-party libraries, contributors, and GPL-3.0",
                        icon = Icons.Rounded.Favorite,
                        onClick = onCreditsClick
                    )
                }
            }
        }
    }
}

@io.github.greygrudge.blockforge.ui.preview.BlockForgeScreenPreviews
@Composable
private fun AppSettingsScreenPreview() {
    io.github.greygrudge.blockforge.ui.preview.BlockForgePreviewContainer {
        AppSettingsScreen(
            storageUsedMb = 2450L,
            isJavaVersionInstalled = { ver -> ver == 17 || ver == 21 },
            onInstallJava = {},
            onReinstallRuntime = {},
            onBack = {},
            webAdminEnabled = true,
            webAdminLocalUrl = "http://192.168.1.42:8080",
            onRemoteAdminClick = {},
            onOpenDiagnostics = {},
            onOpenWhatsNew = {},
            onAboutClick = {},
            onCreditsClick = {}
        )
    }
}
