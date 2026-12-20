package io.github.greygrudge.blockforge.desktop.ui.tabs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Lan
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ShapeDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.greygrudge.blockforge.designsystem.components.BlockForgeCard
import io.github.greygrudge.blockforge.designsystem.components.BlockForgeCompactTextField
import io.github.greygrudge.blockforge.designsystem.components.BlockForgeDialog
import io.github.greygrudge.blockforge.designsystem.components.BlockForgePreferenceRow
import io.github.greygrudge.blockforge.model.ServerBuildInfo
import io.github.greygrudge.blockforge.designsystem.components.BlockForgeSettingsGroup
import io.github.greygrudge.blockforge.designsystem.components.BlockForgeTableMonoText
import io.github.greygrudge.blockforge.designsystem.theme.LocalBlockForgeColors
import io.github.greygrudge.blockforge.designsystem.theme.LocalBlockForgeMonoFontFamily
import io.github.greygrudge.blockforge.desktop.DesktopHostTelemetry
import io.github.greygrudge.blockforge.desktop.DesktopPortForwardState
import io.github.greygrudge.blockforge.desktop.DesktopTunnelState
import io.github.greygrudge.blockforge.desktop.ui.DesktopModal
import io.github.greygrudge.blockforge.desktop.ui.DesktopViewModel
import io.github.greygrudge.blockforge.model.MinecraftServer
import io.github.greygrudge.blockforge.model.ProxyRoute
import io.github.greygrudge.blockforge.model.ServerType
import io.github.greygrudge.blockforge.model.TunnelProvider
import io.github.greygrudge.blockforge.model.determineJavaVersion
import io.github.greygrudge.blockforge.net.portforward.PortForwardProtocol
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DesktopSettingsTab(
    viewModel: DesktopViewModel,
    server: MinecraftServer
) {
    val colorScheme = MaterialTheme.colorScheme
    val extended = LocalBlockForgeColors.current
    val monoFont = LocalBlockForgeMonoFontFamily.current

    val props = remember(server.id) { viewModel.serverRepository.loadServerProperties(server.id) }
    val hostMem = remember { DesktopHostTelemetry.getMemoryInfo() }
    val maxRamMb = (hostMem.totalMb.toInt() - 1024).coerceAtLeast(2048)

    var name by remember(server.id) { mutableStateOf(server.name) }
    var ramMb by remember(server.id) { mutableStateOf(server.allocatedRamMb) }
    var javaVer by remember(server.id) { mutableStateOf(server.javaVersion) }
    var autoStart by remember(server.id) { mutableStateOf(server.autoStart) }
    var jvmArgs by remember(server.id) { mutableStateOf(server.jvmArgs) }

    var motd by remember(server.id) { mutableStateOf(props.motd) }
    var portText by remember(server.id) { mutableStateOf(props.serverPort.toString()) }
    var maxPlayersText by remember(server.id) { mutableStateOf(props.maxPlayers.toString()) }
    var viewDistText by remember(server.id) { mutableStateOf(props.viewDistance.toString()) }
    var simDistText by remember(server.id) { mutableStateOf(props.simulationDistance.toString()) }
    var gamemode by remember(server.id) { mutableStateOf(props.gamemode) }
    var difficulty by remember(server.id) { mutableStateOf(props.difficulty) }
    var seed by remember(server.id) { mutableStateOf(props.levelSeed) }
    var onlineMode by remember(server.id) { mutableStateOf(props.onlineMode) }
    var whitelist by remember(server.id) { mutableStateOf(props.whiteList) }
    var pvp by remember(server.id) { mutableStateOf(props.pvp) }
    var allowFlight by remember(server.id) { mutableStateOf(props.allowFlight) }
    var commandBlocks by remember(server.id) { mutableStateOf(props.enableCommandBlock) }

    val tunnelState by viewModel.tunnelState.collectAsState()
    val pfState by viewModel.portForwardState.collectAsState()
    var provider by remember(server.id) { mutableStateOf(server.tunnelConfig.provider) }
    var tunnelAutoStart by remember(server.id) { mutableStateOf(server.tunnelConfig.autoStart) }
    var customRelayHost by remember(server.id) { mutableStateOf(server.tunnelConfig.customRelayHost) }
    var customRelayPort by remember(server.id) { mutableStateOf(server.tunnelConfig.customRelayPort.toString()) }
    var playitSecret by remember(server.id) { mutableStateOf(server.tunnelConfig.playitSecret) }
    var pfAutoForward by remember(server.id) { mutableStateOf(server.portForwardConfig.autoForward) }
    var pfProtocol by remember(server.id, server.portForwardConfig.protocol) { mutableStateOf(server.portForwardConfig.protocol) }

    var availableVersions by remember(server.type) { mutableStateOf<List<String>>(emptyList()) }
    var targetVersion by remember(server.id) { mutableStateOf(server.version) }
    var upgrading by remember { mutableStateOf(false) }

    var showDeleteDialog by remember(server.id) { mutableStateOf(false) }

    LaunchedEffect(server.type) {
        availableVersions = viewModel.softwareManager.fetchAvailableVersions(server.type)
    }
    LaunchedEffect(server.javaVersion) {
        javaVer = server.javaVersion
    }
    LaunchedEffect(server.version) {
        targetVersion = server.version
    }

    if (showDeleteDialog) {
        BlockForgeDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = "Delete ${server.name}?",
            confirmLabel = "Delete Server",
            isDestructive = true,
            icon = Icons.Rounded.DeleteForever,
            onConfirm = {
                showDeleteDialog = false
                viewModel.scope.launch {
                    viewModel.networkManager.stopTunnel(server.id)
                    viewModel.networkManager.releasePortForward(server.id)
                    if (viewModel.processManager.isServerRunning(server.id)) {
                        viewModel.processManager.stopServerAndWait(server.id)
                    }
                    viewModel.serverRepository.deleteServer(server.id)
                    viewModel.showToast("Deleted server ${server.name}")
                }
            }
        ) {
            Text(
                text = "This permanently deletes ${server.name} and all world files on disk.",
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant
            )
        }
    }

    val chipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = colorScheme.secondaryContainer,
        selectedLabelColor = colorScheme.onSecondaryContainer,
        containerColor = colorScheme.surfaceContainerHigh,
        labelColor = colorScheme.onSurfaceVariant
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // JVM & Runtime Allocation
        BlockForgeSettingsGroup(title = "JVM & Runtime Allocation") {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Allocated Memory", style = MaterialTheme.typography.bodyLarge, color = colorScheme.onSurface)
                            BlockForgeTableMonoText(
                                text = "$ramMb MB / $maxRamMb MB max",
                                color = colorScheme.primary
                            )
                        }
                        Slider(
                            value = ramMb.toFloat(),
                            onValueChange = { ramMb = ((it.toInt() / 256) * 256).coerceIn(512, maxRamMb) },
                            valueRange = 512f..maxRamMb.toFloat()
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Java Runtime", style = MaterialTheme.typography.labelLarge, color = colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(8, 17, 21, 25).forEach { v ->
                                FilterChip(
                                    selected = javaVer == v,
                                    onClick = { javaVer = v },
                                    label = { Text("Java $v") },
                                    colors = chipColors,
                                    border = null
                                )
                            }
                        }
                    }
                }

                BlockForgeCompactTextField(
                    value = jvmArgs,
                    onValueChange = { jvmArgs = it },
                    label = "Custom JVM Flags",
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = monoFont),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.4f))
            BlockForgePreferenceRow(
                title = "Auto-Start on Host Boot",
                subtitle = "Automatically launch this server when BlockForge starts",
                checked = autoStart,
                onCheckedChange = { autoStart = it },
                icon = Icons.Rounded.PowerSettingsNew
            )
        }

        // Public Tunneling & UPnP Port Forwarding (Diamond tertiary accents)
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxWidth()) {
            BlockForgeSettingsGroup(
                title = "Public Multiplayer Tunneling",
                modifier = Modifier.weight(1.25f)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (val ts = tunnelState) {
                        is DesktopTunnelState.Error -> {
                            Surface(
                                shape = ShapeDefaults.Small,
                                color = colorScheme.errorContainer,
                                contentColor = colorScheme.onErrorContainer,
                                border = null,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Warning,
                                        contentDescription = null,
                                        tint = colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Tunnel failed: ${ts.errorMessage}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colorScheme.onErrorContainer,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(
                                        onClick = { viewModel.copyToClipboard(ts.errorMessage, "Copied tunnel error") },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                        modifier = Modifier.height(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ContentCopy,
                                            contentDescription = null,
                                            tint = colorScheme.onErrorContainer,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Copy", style = MaterialTheme.typography.labelSmall, color = colorScheme.onErrorContainer)
                                    }
                                }
                            }
                        }
                        is DesktopTunnelState.Connected -> {
                            val endpointLabel = ts.bedrockPort?.takeIf { it > 0 && server.type == ServerType.BEDROCK_GEYSER }
                                ?.let { "${ts.fullAddress} (Bedrock UDP: $it)" } ?: ts.fullAddress
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Public,
                                    contentDescription = null,
                                    tint = colorScheme.tertiary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Connected: $endpointLabel",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = monoFont),
                                    color = colorScheme.tertiary
                                )
                            }
                        }
                        is DesktopTunnelState.Connecting -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Public,
                                    contentDescription = null,
                                    tint = extended.warning,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = ts.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = extended.warning
                                )
                            }
                        }
                        DesktopTunnelState.Disconnected -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Public,
                                    contentDescription = null,
                                    tint = colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Disconnected",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TunnelProvider.entries.forEach { p ->
                            FilterChip(
                                selected = provider == p,
                                onClick = { provider = p },
                                label = { Text(p.displayName) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colorScheme.tertiaryContainer,
                                    selectedLabelColor = colorScheme.onTertiaryContainer,
                                    containerColor = colorScheme.surfaceContainerHigh,
                                    labelColor = colorScheme.onSurfaceVariant
                                ),
                                border = null
                            )
                        }
                    }

                    if (provider == TunnelProvider.CUSTOM_BORE) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            BlockForgeCompactTextField(
                                value = customRelayHost,
                                onValueChange = { customRelayHost = it },
                                label = "Custom Bore Host",
                                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = monoFont),
                                modifier = Modifier.weight(1f)
                            )
                            BlockForgeCompactTextField(
                                value = customRelayPort,
                                onValueChange = { customRelayPort = it },
                                label = "Control Port",
                                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = monoFont),
                                modifier = Modifier.width(130.dp)
                            )
                        }
                    } else if (provider == TunnelProvider.PLAYIT) {
                        BlockForgeCompactTextField(
                            value = playitSecret,
                            onValueChange = { playitSecret = it },
                            label = "Playit Secret (optional)",
                            placeholder = "Leave blank to claim interactively",
                            visualTransformation = PasswordVisualTransformation(),
                            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = monoFont),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.4f))
                BlockForgePreferenceRow(
                    title = "Auto-Start Tunnel with Server",
                    checked = tunnelAutoStart,
                    onCheckedChange = { tunnelAutoStart = it },
                    icon = Icons.Rounded.Public
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                ) {
                    if (tunnelState is DesktopTunnelState.Connected ||
                        tunnelState is DesktopTunnelState.Connecting ||
                        tunnelState is DesktopTunnelState.Error
                    ) {
                        FilledTonalButton(
                            onClick = { viewModel.networkManager.stopTunnel(server.id) },
                            shape = ShapeDefaults.Medium,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = colorScheme.errorContainer,
                                contentColor = colorScheme.onErrorContainer
                            )
                        ) {
                            Text(if (tunnelState is DesktopTunnelState.Error) "Dismiss" else "Stop Tunnel")
                        }
                    }
                    Button(
                        onClick = {
                            val updatedCfg = server.tunnelConfig.copy(
                                provider = provider,
                                autoStart = tunnelAutoStart,
                                customRelayHost = customRelayHost.trim().ifBlank { "bore.pub" },
                                customRelayPort = customRelayPort.toIntOrNull() ?: 7835,
                                playitSecret = playitSecret.trim()
                            )
                            val updated = server.copy(tunnelConfig = updatedCfg)
                            viewModel.serverRepository.updateServer(updated)
                            viewModel.networkManager.startTunnel(updated)
                            viewModel.showToast("Starting ${provider.displayName} tunnel...")
                        },
                        shape = ShapeDefaults.Medium,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colorScheme.tertiary,
                            contentColor = colorScheme.onTertiary
                        )
                    ) {
                        Text("Save & Start Tunnel")
                    }
                }
            }

            BlockForgeSettingsGroup(
                title = "Router Port Forwarding (UPnP)",
                modifier = Modifier.weight(0.85f)
            ) {
                val pfStatusText = when (val s = pfState) {
                    is DesktopPortForwardState.Mapped -> "Mapped: ${s.directAddress} (${s.gatewayName})"
                    is DesktopPortForwardState.Discovering -> s.message
                    is DesktopPortForwardState.Failed -> "Failed: ${s.reason}"
                    is DesktopPortForwardState.Idle -> "Idle (not mapped)"
                }
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Router,
                            contentDescription = null,
                            tint = colorScheme.tertiary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = pfStatusText,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = monoFont),
                            color = colorScheme.tertiary
                        )
                    }
                }
                HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.4f))
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Forwarding Protocol",
                        style = MaterialTheme.typography.labelLarge,
                        color = colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PortForwardProtocol.entries.forEach { proto ->
                            FilterChip(
                                selected = pfProtocol == proto,
                                onClick = { pfProtocol = proto },
                                label = { Text(proto.name) },
                                colors = chipColors,
                                border = null
                            )
                        }
                    }
                }
                HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.4f))
                BlockForgePreferenceRow(
                    title = "Auto-Forward Port on Start",
                    checked = pfAutoForward,
                    onCheckedChange = { pfAutoForward = it }
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                ) {
                    FilledTonalButton(
                        onClick = { viewModel.networkManager.releasePortForward(server.id) },
                        shape = ShapeDefaults.Medium
                    ) {
                        Text("Release")
                    }
                    Button(
                        onClick = {
                            val updated = server.copy(
                                portForwardConfig = server.portForwardConfig.copy(
                                    autoForward = pfAutoForward,
                                    protocol = pfProtocol
                                )
                            )
                            viewModel.serverRepository.updateServer(updated)
                            viewModel.networkManager.startPortForward(updated)
                        },
                        shape = ShapeDefaults.Medium
                    ) {
                        Text("Map Port")
                    }
                }
            }
        }

        // Visual server.properties
        BlockForgeSettingsGroup(title = "server.properties & Gameplay") {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    BlockForgeCompactTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = "Server Display Name",
                        modifier = Modifier.weight(1f)
                    )
                    BlockForgeCompactTextField(
                        value = motd,
                        onValueChange = { motd = it },
                        label = "MOTD",
                        modifier = Modifier.weight(1.4f)
                    )
                    BlockForgeCompactTextField(
                        value = portText,
                        onValueChange = { portText = it },
                        label = "Port",
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = monoFont),
                        modifier = Modifier.width(120.dp)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    BlockForgeCompactTextField(
                        value = maxPlayersText,
                        onValueChange = { maxPlayersText = it },
                        label = "Max Players",
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = monoFont),
                        modifier = Modifier.weight(1f)
                    )
                    BlockForgeCompactTextField(
                        value = viewDistText,
                        onValueChange = { viewDistText = it },
                        label = "View Distance",
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = monoFont),
                        modifier = Modifier.weight(1f)
                    )
                    BlockForgeCompactTextField(
                        value = simDistText,
                        onValueChange = { simDistText = it },
                        label = "Sim Distance",
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = monoFont),
                        modifier = Modifier.weight(1f)
                    )
                    BlockForgeCompactTextField(
                        value = gamemode,
                        onValueChange = { gamemode = it },
                        label = "Gamemode",
                        modifier = Modifier.weight(1.1f)
                    )
                    BlockForgeCompactTextField(
                        value = difficulty,
                        onValueChange = { difficulty = it },
                        label = "Difficulty",
                        modifier = Modifier.weight(1.1f)
                    )
                }

                BlockForgeCompactTextField(
                    value = seed,
                    onValueChange = { seed = it },
                    label = "Level Seed (optional)",
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = monoFont),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.4f))
            BlockForgePreferenceRow(title = "Online Mode (Mojang Auth)", checked = onlineMode, onCheckedChange = { onlineMode = it })
            HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.4f))
            BlockForgePreferenceRow(title = "Enforce Whitelist", checked = whitelist, onCheckedChange = { whitelist = it })
            HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.4f))
            BlockForgePreferenceRow(title = "PvP Enabled", checked = pvp, onCheckedChange = { pvp = it })
            HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.4f))
            BlockForgePreferenceRow(title = "Allow Flight", checked = allowFlight, onCheckedChange = { allowFlight = it })
            HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.4f))
            BlockForgePreferenceRow(title = "Enable Command Blocks", checked = commandBlocks, onCheckedChange = { commandBlocks = it })

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.End
            ) {
                Button(
                    onClick = {
                        val freshProps = viewModel.serverRepository.loadServerProperties(server.id)
                        val newPort = portText.toIntOrNull()?.coerceIn(1024, 65535) ?: server.port
                        val updatedSrv = server.copy(
                            name = name.trim().ifBlank { server.name },
                            port = newPort,
                            allocatedRamMb = ramMb,
                            javaVersion = javaVer,
                            autoStart = autoStart,
                            jvmArgs = jvmArgs.trim()
                        )
                        viewModel.serverRepository.updateServer(updatedSrv)
                        val updatedProps = freshProps.copy(
                            motd = motd,
                            serverPort = newPort,
                            maxPlayers = maxPlayersText.toIntOrNull() ?: freshProps.maxPlayers,
                            viewDistance = viewDistText.toIntOrNull() ?: freshProps.viewDistance,
                            simulationDistance = simDistText.toIntOrNull() ?: freshProps.simulationDistance,
                            gamemode = gamemode,
                            difficulty = difficulty,
                            levelSeed = seed,
                            onlineMode = onlineMode,
                            whiteList = whitelist,
                            pvp = pvp,
                            allowFlight = allowFlight,
                            enableCommandBlock = commandBlocks
                        )
                        viewModel.serverRepository.saveServerProperties(server.id, updatedProps)
                        viewModel.showToast("Saved settings and server.properties")
                    },
                    shape = ShapeDefaults.Medium
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save Configuration")
                }
            }
        }

        // Version Upgrader & Proxy Loopback Binding
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxWidth()) {
            BlockForgeSettingsGroup(
                title = "In-Place Version & Build Upgrader",
                modifier = Modifier.weight(1f)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    var checkingBuild by remember(server.id, server.version, server.serverBuild) { mutableStateOf(false) }
                    var updatingBuild by remember(server.id, server.version, server.serverBuild) { mutableStateOf(false) }
                    var latestBuildInfo by remember(server.id, server.version, server.serverBuild) { mutableStateOf<ServerBuildInfo?>(null) }
                    var backupBeforeBuildUpdate by remember(server.id) { mutableStateOf(true) }

                    Text(
                        text = "Current: ${server.type.displayName} ${server.version} (Build: ${server.serverBuild ?: "standard"}). Automatically creates a backup before upgrading.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant
                    )

                    if (viewModel.softwareManager.supportsBuildUpdates(server.type)) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            itemVerticalAlignment = Alignment.CenterVertically
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    checkingBuild = true
                                    viewModel.scope.launch {
                                        try {
                                            val info = viewModel.softwareManager.checkForBuildUpdate(server)
                                            latestBuildInfo = info
                                            if (info == null) {
                                                viewModel.showToast("Could not resolve latest build for ${server.type.displayName} ${server.version}")
                                            } else if (info.isUpdateAvailable) {
                                                viewModel.showToast("New build available: ${info.latestBuild}")
                                            } else {
                                                viewModel.showToast("Already on latest build (${info.latestBuild})")
                                            }
                                        } finally {
                                            checkingBuild = false
                                        }
                                    }
                                },
                                enabled = !checkingBuild && !updatingBuild && !upgrading,
                                shape = ShapeDefaults.Small
                            ) {
                                Text(if (checkingBuild) "Checking..." else "Check Latest Build")
                            }

                            latestBuildInfo?.let { info ->
                                if (info.isUpdateAvailable) {
                                    Text(
                                        text = "Build ${info.latestBuild} available (current: ${info.currentBuild ?: "unknown"})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colorScheme.primary
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Checkbox(
                                            checked = backupBeforeBuildUpdate,
                                            onCheckedChange = { backupBeforeBuildUpdate = it }
                                        )
                                        Text("Create backup first", style = MaterialTheme.typography.bodySmall)
                                    }
                                    FilledTonalButton(
                                        onClick = {
                                            if (viewModel.processManager.isServerRunning(server.id)) {
                                                viewModel.showToast("Stop the server before updating builds.")
                                                return@FilledTonalButton
                                            }
                                            updatingBuild = true
                                            viewModel.scope.launch {
                                                try {
                                                    val ok = viewModel.softwareManager.updateServerBuild(
                                                        server = server,
                                                        buildInfo = info,
                                                        createBackup = backupBeforeBuildUpdate,
                                                        processManager = viewModel.processManager
                                                    ) { msg, _ ->
                                                        viewModel.showToast(msg)
                                                    }
                                                    if (ok) {
                                                        latestBuildInfo = info.copy(
                                                            currentBuild = info.latestBuild,
                                                            isUpdateAvailable = false
                                                        )
                                                        viewModel.showToast("Updated to build ${info.latestBuild}")
                                                    } else {
                                                        viewModel.showToast("Build update failed")
                                                    }
                                                } finally {
                                                    updatingBuild = false
                                                }
                                            }
                                        },
                                        enabled = !updatingBuild && !checkingBuild && !upgrading,
                                        shape = ShapeDefaults.Small
                                    ) {
                                        Text(if (updatingBuild) "Updating..." else "Update Build")
                                    }
                                } else {
                                    Text(
                                        text = "Up to date on build ${info.latestBuild}.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
                        BlockForgeCompactTextField(
                            value = targetVersion,
                            onValueChange = { targetVersion = it },
                            label = "Target Version (e.g. ${availableVersions.firstOrNull() ?: server.version})",
                            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = monoFont),
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                if (viewModel.processManager.isServerRunning(server.id)) {
                                    viewModel.showToast("Stop the server before upgrading.")
                                    return@Button
                                }
                                upgrading = true
                                viewModel.scope.launch {
                                    try {
                                        val ok = viewModel.softwareManager.upgradeServerVersion(
                                            server = server,
                                            newVersion = targetVersion.trim(),
                                            createBackup = true,
                                            processManager = viewModel.processManager
                                        ) { msg, _ ->
                                            viewModel.showToast(msg)
                                        }
                                        if (ok) {
                                            val newJava = determineJavaVersion(targetVersion.trim(), server.type)
                                            viewModel.showToast("Upgraded to ${server.type.displayName} $targetVersion (Java $newJava)")
                                        } else {
                                            viewModel.showToast("Upgrade failed for ${server.type.displayName} $targetVersion")
                                        }
                                    } finally {
                                        upgrading = false
                                    }
                                }
                            },
                            enabled = !upgrading,
                            shape = ShapeDefaults.Medium,
                            modifier = Modifier.height(40.dp)
                        ) {
                            Icon(Icons.Rounded.SystemUpdateAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (upgrading) "Upgrading..." else "Backup & Upgrade")
                        }
                    }
                }
            }

            BlockForgeSettingsGroup(
                title = if (server.type.isProxy) "Proxy Routing" else "Proxy Backend Loopback",
                modifier = Modifier.weight(1f)
            ) {
                var loopbackOnly by remember(server.id) {
                    mutableStateOf(viewModel.serverRepository.loadServerProperties(server.id).serverIp.trim() == "127.0.0.1")
                }
                if (server.type.isProxy) {
                    val allServers by viewModel.serverRepository.servers.collectAsState()
                    val candidates = remember(allServers, server.id) {
                        allServers.filter { it.id != server.id && !it.type.isProxy }
                    }
                    var proxyOnlineMode by remember(server.id, server.proxyConfig) { mutableStateOf(server.proxyConfig.onlineMode) }
                    var routes by remember(server.id, server.proxyConfig) { mutableStateOf(server.proxyConfig.routes) }
                    var selectedBackendId by remember(candidates) { mutableStateOf(candidates.firstOrNull()?.id.orEmpty()) }
                    var aliasInput by remember(server.id) { mutableStateOf("") }
                    var backendMenuOpen by remember { mutableStateOf(false) }

                    BlockForgePreferenceRow(
                        title = "Proxy Online Mode",
                        subtitle = "Authenticate connecting players with Mojang on the proxy",
                        checked = proxyOnlineMode,
                        onCheckedChange = { proxyOnlineMode = it }
                    )
                    HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.4f))
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (routes.isEmpty()) {
                            Text(
                                text = "No backend servers linked yet. Add a backend server below.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onSurfaceVariant
                            )
                        } else {
                            routes.forEachIndexed { idx, r ->
                                val target = candidates.firstOrNull { it.id == r.targetServerId }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = r.alias,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = monoFont),
                                            fontWeight = FontWeight.SemiBold,
                                            color = colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${target?.name ?: r.targetServerId} -> ${r.host}:${target?.port ?: r.port}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = monoFont),
                                            color = colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { routes = routes.toMutableList().also { it.removeAt(idx) } }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Remove route", tint = colorScheme.error)
                                    }
                                }
                            }
                        }

                        if (candidates.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Box(modifier = Modifier.weight(1f)) {
                                    val chosen = candidates.firstOrNull { it.id == selectedBackendId } ?: candidates.first()
                                    OutlinedButton(
                                        onClick = { backendMenuOpen = true },
                                        shape = ShapeDefaults.Small,
                                        modifier = Modifier.fillMaxWidth().height(40.dp)
                                    ) {
                                        Text("${chosen.name} (:${chosen.port})", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    DropdownMenu(expanded = backendMenuOpen, onDismissRequest = { backendMenuOpen = false }) {
                                        candidates.forEach { b ->
                                            DropdownMenuItem(
                                                text = { Text("${b.name} (${b.type.displayName} :${b.port})") },
                                                onClick = {
                                                    selectedBackendId = b.id
                                                    if (aliasInput.isBlank()) {
                                                        aliasInput = io.github.greygrudge.blockforge.desktop.DesktopProxyConfigWriter.sanitizeProxyAlias(b.name)
                                                    }
                                                    backendMenuOpen = false
                                                }
                                            )
                                        }
                                    }
                                }
                                BlockForgeCompactTextField(
                                    value = aliasInput,
                                    onValueChange = { aliasInput = it },
                                    label = "Alias",
                                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = monoFont),
                                    modifier = Modifier.width(120.dp)
                                )
                                FilledTonalButton(
                                    onClick = {
                                        val chosen = candidates.firstOrNull { it.id == selectedBackendId } ?: return@FilledTonalButton
                                        val cleanAlias = io.github.greygrudge.blockforge.desktop.DesktopProxyConfigWriter.sanitizeProxyAlias(
                                            aliasInput.ifBlank { chosen.name }
                                        )
                                        routes = routes.filterNot { it.targetServerId == chosen.id || it.alias == cleanAlias } +
                                            ProxyRoute(
                                                alias = cleanAlias,
                                                targetServerId = chosen.id,
                                                host = "127.0.0.1",
                                                port = chosen.port
                                            )
                                        aliasInput = ""
                                    },
                                    shape = ShapeDefaults.Small,
                                    modifier = Modifier.height(40.dp)
                                ) {
                                    Text("+ Add")
                                }
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            Button(
                                onClick = {
                                    val nextCfg = server.proxyConfig.copy(
                                        onlineMode = proxyOnlineMode,
                                        routes = routes,
                                        tryOrder = routes.map { it.alias }
                                    )
                                    io.github.greygrudge.blockforge.desktop.DesktopProxyConfigWriter.saveAndApplyProxyConfig(
                                        proxyServer = server,
                                        cfg = nextCfg,
                                        serverRepository = viewModel.serverRepository
                                    )
                                    viewModel.showToast("Generated ${if (server.type == ServerType.VELOCITY) "velocity.toml" else "config.yml"} & bound backends to 127.0.0.1")
                                },
                                shape = ShapeDefaults.Medium
                            ) {
                                Text("Save & Generate Config")
                            }
                        }
                    }
                } else {
                    BlockForgePreferenceRow(
                        title = "Bind strictly to 127.0.0.1",
                        subtitle = "Allows only local Velocity/BungeeCord proxies on this host to connect (sets online-mode=false)",
                        checked = loopbackOnly,
                        onCheckedChange = { checked ->
                            loopbackOnly = checked
                            if (checked) onlineMode = false
                            val currentProps = viewModel.serverRepository.loadServerProperties(server.id)
                            viewModel.serverRepository.saveServerProperties(
                                server.id,
                                currentProps.copy(
                                    serverIp = if (checked) "127.0.0.1" else "",
                                    onlineMode = if (checked) false else currentProps.onlineMode
                                )
                            )
                            viewModel.showToast(
                                if (checked) "Bound backend to 127.0.0.1 (online-mode=false)" else "Cleared 127.0.0.1 loopback binding"
                            )
                        },
                        icon = Icons.Rounded.Lan
                    )
                }
            }
        }

        // Danger Zone
        BlockForgeCard(
            containerColor = colorScheme.errorContainer.copy(alpha = 0.35f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Warning,
                        contentDescription = null,
                        tint = colorScheme.error,
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Text(
                            text = "Danger Zone: Delete Server",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colorScheme.error
                        )
                        Text(
                            text = "Permanently deletes ${server.name} and all world files on disk.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                }
                Button(
                    onClick = { showDeleteDialog = true },
                    shape = ShapeDefaults.Medium,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colorScheme.error,
                        contentColor = colorScheme.onError
                    )
                ) {
                    Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Delete Server")
                }
            }
        }
    }
}

