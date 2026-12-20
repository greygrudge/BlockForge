package io.github.greygrudge.blockforge.desktop.ui.tabs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ShapeDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.greygrudge.blockforge.backup.cloud.CloudProviderType
import io.github.greygrudge.blockforge.designsystem.components.BlockForgeCard
import io.github.greygrudge.blockforge.designsystem.components.BlockForgeCompactTextField
import io.github.greygrudge.blockforge.designsystem.components.BlockForgeDialog
import io.github.greygrudge.blockforge.designsystem.components.BlockForgeEmptyState
import io.github.greygrudge.blockforge.designsystem.components.BlockForgePreferenceRow
import io.github.greygrudge.blockforge.designsystem.components.BlockForgeSettingsGroup
import io.github.greygrudge.blockforge.designsystem.components.BlockForgeTableContainer
import io.github.greygrudge.blockforge.designsystem.components.BlockForgeTableMonoText
import io.github.greygrudge.blockforge.designsystem.components.BlockForgeTableRow
import io.github.greygrudge.blockforge.designsystem.theme.LocalBlockForgeMonoFontFamily
import io.github.greygrudge.blockforge.desktop.ui.DesktopModal
import io.github.greygrudge.blockforge.desktop.ui.DesktopViewModel
import io.github.greygrudge.blockforge.model.MinecraftServer
import io.github.greygrudge.blockforge.util.FileStorageUtils
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DesktopBackupsTab(
    viewModel: DesktopViewModel,
    server: MinecraftServer
) {
    val colorScheme = MaterialTheme.colorScheme
    val monoFont = LocalBlockForgeMonoFontFamily.current
    val localBackups by viewModel.localBackups.collectAsState()
    val dateFormat = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US) }
    val backupsDir = remember(server.id) { viewModel.serverRepository.getBackupsDirectory(server.id) }
    val scope = rememberCoroutineScope()

    var pendingRestore by remember { mutableStateOf<String?>(null) }
    var pendingDelete by remember { mutableStateOf<String?>(null) }

    var cloudSyncEnabled by remember(server.id) { mutableStateOf(server.cloudBackupConfig.enabled) }
    var cloudProvider by remember(server.id) { mutableStateOf(server.cloudBackupConfig.provider) }
    var webDavUrl by remember(server.id) { mutableStateOf(server.cloudBackupConfig.webDavUrl) }
    var webDavUser by remember(server.id) { mutableStateOf(server.cloudBackupConfig.webDavUsername) }
    var webDavPass by remember(server.id) { mutableStateOf(server.cloudBackupConfig.webDavPassword) }
    var webDavRemotePath by remember(server.id) { mutableStateOf(server.cloudBackupConfig.webDavRemotePath) }

    pendingRestore?.let { fileName ->
        BlockForgeDialog(
            onDismissRequest = { pendingRestore = null },
            title = "Restore Backup?",
            confirmLabel = "Restore",
            icon = Icons.Rounded.Restore,
            onConfirm = {
                viewModel.restoreBackup(fileName)
                pendingRestore = null
            }
        ) {
            Text(
                text = "Restoring $fileName overwrites matching world and server files. Make sure the server is stopped first.",
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant
            )
        }
    }

    pendingDelete?.let { fileName ->
        BlockForgeDialog(
            onDismissRequest = { pendingDelete = null },
            title = "Delete Backup?",
            confirmLabel = "Delete",
            isDestructive = true,
            icon = Icons.Rounded.Delete,
            onConfirm = {
                viewModel.deleteBackup(fileName)
                pendingDelete = null
            }
        ) {
            Text(
                text = "Permanently delete local snapshot $fileName?",
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant
            )
        }
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Left: Local Snapshots
        BlockForgeCard(
            modifier = Modifier
                .weight(1.25f)
                .fillMaxHeight()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Local Snapshots (${localBackups.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colorScheme.onSurface
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Button(
                        onClick = { viewModel.createBackup(worldOnly = true) },
                        shape = ShapeDefaults.Medium
                    ) {
                        Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("World Backup")
                    }
                    FilledTonalButton(
                        onClick = { viewModel.createBackup(worldOnly = false) },
                        shape = ShapeDefaults.Medium
                    ) {
                        Text("Full Backup")
                    }
                    IconButton(onClick = {
                        backupsDir.mkdirs()
                        viewModel.openInFileManager(backupsDir)
                    }) {
                        Icon(
                            imageVector = Icons.Rounded.FolderOpen,
                            contentDescription = "Open Backups Folder",
                            tint = colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (localBackups.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    BlockForgeEmptyState(
                        icon = Icons.Rounded.Archive,
                        title = "No Local Backups",
                        supportingText = "Create a World Backup or Full Server snapshot above."
                    )
                }
            } else {
                BlockForgeTableContainer(modifier = Modifier.fillMaxSize()) {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(localBackups, key = { it.fileName }) { b ->
                            BlockForgeTableRow(
                                showDivider = b != localBackups.last(),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Archive,
                                    contentDescription = null,
                                    tint = colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = b.fileName,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = monoFont),
                                        fontWeight = FontWeight.Medium,
                                        color = colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    BlockForgeTableMonoText(
                                        text = "${if (b.isWorldOnly) "World" else "Full"} - ${FileStorageUtils.formatBytes(b.sizeBytes)} - ${dateFormat.format(Date(b.timestamp))}",
                                        color = colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    FilledTonalButton(
                                        onClick = { pendingRestore = b.fileName },
                                        shape = ShapeDefaults.Small,
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                        modifier = Modifier.height(30.dp)
                                    ) {
                                        Text("Restore", style = MaterialTheme.typography.labelSmall)
                                    }
                                    IconButton(
                                        onClick = {
                                            scope.launch {
                                                val dest = pickDesktopSaveFileAsync("Export Backup .zip", b.fileName, ".zip")
                                                if (dest != null) {
                                                    viewModel.exportBackup(b.fileName, dest)
                                                }
                                            }
                                        },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Download,
                                            contentDescription = "Export backup .zip",
                                            tint = colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { pendingDelete = b.fileName },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Delete,
                                            contentDescription = "Delete backup",
                                            tint = colorScheme.error,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Right: Off-Device WebDAV Backup Sync Config
        Column(
            modifier = Modifier
                .weight(0.95f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            BlockForgeSettingsGroup(title = "Off-Device Backup Sync") {
                BlockForgePreferenceRow(
                    title = "Auto-Sync Backups",
                    subtitle = "Upload new local backups automatically using ${cloudProvider.displayName}",
                    checked = cloudSyncEnabled,
                    onCheckedChange = { cloudSyncEnabled = it },
                    icon = Icons.Rounded.CloudUpload
                )
                HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.4f))
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CloudProviderType.entries.filter { it != CloudProviderType.SAF_FOLDER }.forEach { provider ->
                            val selected = cloudProvider == provider
                            FilledTonalButton(
                                onClick = { cloudProvider = provider },
                                shape = ShapeDefaults.Small,
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = if (selected) colorScheme.secondaryContainer else colorScheme.surfaceContainerHigh,
                                    contentColor = if (selected) colorScheme.onSecondaryContainer else colorScheme.onSurfaceVariant
                                )
                            ) {
                                Text(
                                    text = provider.displayName,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                    if (cloudProvider == CloudProviderType.WEBDAV) {
                        BlockForgeCompactTextField(
                            value = webDavUrl,
                            onValueChange = { webDavUrl = it },
                            label = "WebDAV Endpoint URL",
                            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = monoFont),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            BlockForgeCompactTextField(
                                value = webDavUser,
                                onValueChange = { webDavUser = it },
                                label = "Username",
                                modifier = Modifier.weight(1f)
                            )
                            BlockForgeCompactTextField(
                                value = webDavPass,
                                onValueChange = { webDavPass = it },
                                label = "Password",
                                visualTransformation = PasswordVisualTransformation(),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        BlockForgeCompactTextField(
                            value = webDavRemotePath,
                            onValueChange = { webDavRemotePath = it },
                            label = "Remote Folder Path",
                            placeholder = "/BlockForge/Backups",
                            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = monoFont),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (cloudProvider == CloudProviderType.WEBDAV) {
                            FilledTonalButton(
                                onClick = {
                                    viewModel.testWebDavConnection(
                                        server.cloudBackupConfig.copy(
                                            enabled = cloudSyncEnabled,
                                            provider = cloudProvider,
                                            webDavUrl = webDavUrl.trim(),
                                            webDavUsername = webDavUser.trim(),
                                            webDavPassword = webDavPass,
                                            webDavRemotePath = webDavRemotePath.trim().ifBlank { "/BlockForge/Backups" }
                                        )
                                    )
                                },
                                shape = ShapeDefaults.Medium
                            ) {
                                Text("Test Connection", maxLines = 1, softWrap = false)
                            }
                            FilledTonalButton(
                                onClick = {
                                    val updated = server.cloudBackupConfig.copy(
                                        enabled = cloudSyncEnabled,
                                        provider = cloudProvider,
                                        webDavUrl = webDavUrl.trim(),
                                        webDavUsername = webDavUser.trim(),
                                        webDavPassword = webDavPass,
                                        webDavRemotePath = webDavRemotePath.trim().ifBlank { "/BlockForge/Backups" }
                                    )
                                    val nextSrv = server.copy(cloudBackupConfig = updated)
                                    viewModel.serverRepository.updateServer(nextSrv)
                                    viewModel.uploadLatestBackupToWebDav(nextSrv)
                                },
                                shape = ShapeDefaults.Medium
                            ) {
                                Text("Sync Latest", maxLines = 1, softWrap = false)
                            }
                        }
                        Button(
                            onClick = {
                                val next = server.cloudBackupConfig.copy(
                                    enabled = cloudSyncEnabled,
                                    provider = cloudProvider,
                                    webDavUrl = webDavUrl.trim(),
                                    webDavUsername = webDavUser.trim(),
                                    webDavPassword = webDavPass,
                                    webDavRemotePath = webDavRemotePath.trim().ifBlank { "/BlockForge/Backups" }
                                )
                                viewModel.serverRepository.updateServer(server.copy(cloudBackupConfig = next))
                                viewModel.showToast("Saved cloud backup sync settings")
                            },
                            shape = ShapeDefaults.Medium
                        ) {
                            Text("Save Sync Settings", maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }
    }
}
