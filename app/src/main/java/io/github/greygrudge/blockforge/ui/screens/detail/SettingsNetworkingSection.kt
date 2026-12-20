package io.github.greygrudge.blockforge.ui.screens.detail

import android.content.ClipData
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ShapeDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.greygrudge.blockforge.BuildConfig
import io.github.greygrudge.blockforge.R
import io.github.greygrudge.blockforge.designsystem.components.BlockForgePreferenceRow
import io.github.greygrudge.blockforge.designsystem.components.BlockForgeSettingsGroup
import io.github.greygrudge.blockforge.designsystem.components.BlockForgeTableMonoText
import io.github.greygrudge.blockforge.designsystem.theme.LocalBlockForgeColors
import io.github.greygrudge.blockforge.designsystem.theme.LocalBlockForgeMonoFontFamily
import io.github.greygrudge.blockforge.engine.PRootEngine
import io.github.greygrudge.blockforge.engine.ProxyNetworkManager
import io.github.greygrudge.blockforge.model.MinecraftServer
import io.github.greygrudge.blockforge.model.ProxyRoute
import io.github.greygrudge.blockforge.model.ServerProperties
import io.github.greygrudge.blockforge.model.ServerType
import io.github.greygrudge.blockforge.model.TunnelProvider
import io.github.greygrudge.blockforge.net.portforward.PortForwardManager
import io.github.greygrudge.blockforge.net.portforward.PortForwardState
import io.github.greygrudge.blockforge.repository.ServerRepository
import kotlinx.coroutines.launch

@Composable
internal fun SettingsPortForwardingSection(
    server: MinecraftServer,
    onSaveServer: (MinecraftServer) -> Unit
) {
    val context = LocalContext.current
    val isInspection = LocalInspectionMode.current
    val scope = rememberCoroutineScope()
    val extColors = LocalBlockForgeColors.current
    val monoFont = LocalBlockForgeMonoFontFamily.current
    val chipColors = FilterChipDefaults.filterChipColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
    )

    // Port forwarding config state
    var portForwardAutoForward by remember(server.portForwardConfig.autoForward) { mutableStateOf(server.portForwardConfig.autoForward) }
    val portForwardManager = remember(isInspection) {
        if (isInspection) null else PortForwardManager.getInstance(context)
    }
    val portForwardStates by (portForwardManager?.states?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(emptyMap()) })
    val currentForwardState = portForwardStates[server.id]
        ?: portForwardManager?.getState(server.id)
        ?: PortForwardState.Idle
    val clipboard = LocalClipboard.current

    // Router Port Forwarding (UPnP & NAT-PMP)
    BlockForgeSettingsGroup(title = "Router Port Forwarding (UPnP / NAT-PMP)") {
        BlockForgePreferenceRow(
            title = "Auto-Forward Port on Server Boot",
            subtitle = "Automatically configure UPnP or NAT-PMP on your local Wi-Fi router for direct WAN play.",
            checked = portForwardAutoForward,
            onCheckedChange = {
                portForwardAutoForward = it
                val updated = server.portForwardConfig.copy(autoForward = it, enabled = it)
                onSaveServer(server.copy(portForwardConfig = updated))
            },
            icon = Icons.Rounded.Router
        )

        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (val fState = currentForwardState) {
                is PortForwardState.Mapped -> {
                    Surface(
                        shape = ShapeDefaults.Medium,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Public Direct Address",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Surface(
                                    shape = ShapeDefaults.Small,
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = "MAPPED",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            BlockForgeTableMonoText(
                                text = fState.directAddress,
                                color = MaterialTheme.colorScheme.primary
                            )
                            BlockForgeTableMonoText(
                                text = "${fState.internalIp}:${fState.internalPort} (${fState.protocol}) - ${fState.gatewayName}",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                FilledTonalButton(
                                    onClick = {
                                        scope.launch {
                                            clipboard.setClipEntry(
                                                ClipEntry(ClipData.newPlainText("Direct Address", fState.directAddress))
                                            )
                                        }
                                        Toast.makeText(context, "Copied ${fState.directAddress} to clipboard!", Toast.LENGTH_SHORT).show()
                                    },
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    ),
                                    shape = ShapeDefaults.Small,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Copy IP", fontWeight = FontWeight.SemiBold)
                                }

                                FilledTonalButton(
                                    onClick = {
                                        portForwardManager?.releasePort(server.id)
                                        Toast.makeText(context, "Released port mapping.", Toast.LENGTH_SHORT).show()
                                    },
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                        contentColor = MaterialTheme.colorScheme.onSurface
                                    ),
                                    shape = ShapeDefaults.Small,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Release")
                                }
                            }
                        }
                    }
                }

                is PortForwardState.Discovering -> {
                    Surface(
                        shape = ShapeDefaults.Medium,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = MaterialTheme.colorScheme.primary,
                                strokeWidth = 2.dp
                            )
                            Text(
                                text = fState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                is PortForwardState.Failed -> {
                    Surface(
                        shape = ShapeDefaults.Medium,
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Port Forwarding Failed",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                text = fState.reason,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            FilledTonalButton(
                                onClick = { portForwardManager?.forwardPortAsync(server) },
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                    contentColor = MaterialTheme.colorScheme.onSurface
                                ),
                                shape = ShapeDefaults.Small,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Retry Router Mapping")
                            }
                        }
                    }
                }

                is PortForwardState.Idle -> {
                    FilledTonalButton(
                        onClick = { portForwardManager?.forwardPortAsync(server) },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        ),
                        shape = ShapeDefaults.Small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Router, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Forward Port ${server.port} Now")
                    }
                }
            }
        }
    }

}

@Composable
internal fun SettingsTunnelingSection(
    server: MinecraftServer,
    onSaveServer: (MinecraftServer) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val extColors = LocalBlockForgeColors.current
    val monoFont = LocalBlockForgeMonoFontFamily.current
    val chipColors = FilterChipDefaults.filterChipColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
    )

    // Tunnel config state
    var tunnelAutoStart by remember(server.tunnelConfig.autoStart) { mutableStateOf(server.tunnelConfig.autoStart) }
    var tunnelProvider by remember(server.tunnelConfig.provider) { mutableStateOf(server.tunnelConfig.provider) }
    var customRelayHost by remember(server.tunnelConfig.customRelayHost) { mutableStateOf(server.tunnelConfig.customRelayHost) }
    var customRelayPort by remember(server.tunnelConfig.customRelayPort) { mutableIntStateOf(server.tunnelConfig.customRelayPort) }
    var playitSecret by remember(server.tunnelConfig.playitSecret) { mutableStateOf(server.tunnelConfig.playitSecret) }

    // Public Multiplayer Tunneling
    BlockForgeSettingsGroup(title = stringResource(R.string.settings_tunnel_section_title)) {
        BlockForgePreferenceRow(
            title = stringResource(R.string.settings_tunnel_autostart),
            subtitle = stringResource(R.string.settings_tunnel_section_desc),
            checked = tunnelAutoStart,
            onCheckedChange = {
                tunnelAutoStart = it
                val updated = server.tunnelConfig.copy(autoStart = it)
                onSaveServer(server.copy(tunnelConfig = updated))
            },
            icon = Icons.Rounded.Language
        )

        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.settings_tunnel_provider_label),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    TunnelProvider.BORE to stringResource(R.string.settings_tunnel_provider_bore),
                    TunnelProvider.PLAYIT to stringResource(R.string.settings_tunnel_provider_playit),
                    TunnelProvider.CUSTOM_BORE to stringResource(R.string.settings_tunnel_provider_custom)
                ).forEach { (provider, label) ->
                    FilterChip(
                        selected = tunnelProvider == provider,
                        onClick = {
                            tunnelProvider = provider
                            val updated = server.tunnelConfig.copy(provider = provider)
                            onSaveServer(server.copy(tunnelConfig = updated))
                        },
                        label = { Text(label) },
                        border = null,
                        colors = chipColors
                    )
                }
            }

            if (tunnelProvider == TunnelProvider.PLAYIT) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = playitSecret,
                        onValueChange = {
                            playitSecret = it
                            val updated = server.tunnelConfig.copy(playitSecret = it.trim())
                            onSaveServer(server.copy(tunnelConfig = updated))
                        },
                        label = { Text(stringResource(R.string.settings_tunnel_playit_key_label)) },
                        placeholder = { Text(stringResource(R.string.settings_tunnel_playit_key_placeholder)) },
                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = monoFont),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = stringResource(R.string.settings_tunnel_playit_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (tunnelProvider == TunnelProvider.CUSTOM_BORE) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = customRelayHost,
                        onValueChange = {
                            customRelayHost = it
                            val updated = server.tunnelConfig.copy(
                                provider = TunnelProvider.CUSTOM_BORE,
                                customRelayHost = it.trim(),
                                customRelayPort = customRelayPort,
                                playitSecret = playitSecret
                            )
                            onSaveServer(server.copy(tunnelConfig = updated))
                        },
                        label = { Text(stringResource(R.string.settings_tunnel_relay_host)) },
                        placeholder = { Text(stringResource(R.string.settings_tunnel_relay_host_placeholder)) },
                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = monoFont),
                        singleLine = true,
                        modifier = Modifier.weight(2f)
                    )

                    OutlinedTextField(
                        value = customRelayPort.toString(),
                        onValueChange = {
                            val port = it.toIntOrNull() ?: customRelayPort
                            customRelayPort = port
                            val updated = server.tunnelConfig.copy(
                                provider = TunnelProvider.CUSTOM_BORE,
                                customRelayHost = customRelayHost.trim(),
                                customRelayPort = port,
                                playitSecret = playitSecret
                            )
                            onSaveServer(server.copy(tunnelConfig = updated))
                        },
                        label = { Text(stringResource(R.string.settings_tunnel_port)) },
                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = monoFont),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

}

@Composable
internal fun SettingsProxyNetworkSection(
    server: MinecraftServer,
    allServers: List<MinecraftServer>,
    props: ServerProperties,
    onPropsChange: (ServerProperties) -> Unit,
    onSaveProperties: (ServerProperties) -> Unit,
    onSaveServer: (MinecraftServer) -> Unit
) {
    val context = LocalContext.current
    val isInspection = LocalInspectionMode.current
    val scope = rememberCoroutineScope()
    val monoFont = LocalBlockForgeMonoFontFamily.current

    // Proxy Network Orchestration / Internal Loopback Binding
    if (server.type.isProxy) {
        val serverRepo = remember(context, isInspection) {
            if (isInspection) null else ServerRepository(context, PRootEngine(context))
        }
        val candidateBackends = remember(allServers, server.id) {
            allServers.filter { it.id != server.id && !it.type.isProxy }
        }
        var routes by remember(server.id, server.proxyConfig) {
            mutableStateOf(server.proxyConfig.routes)
        }
        var proxyOnlineMode by remember(server.id, server.proxyConfig) {
            mutableStateOf(server.proxyConfig.onlineMode)
        }

        BlockForgeSettingsGroup(title = "Proxy Network & Linked Servers") {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Link backend servers on this device to your ${server.type.displayName}. Applying writes ${if (server.type == ServerType.VELOCITY) "velocity.toml" else "config.yml"}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            BlockForgePreferenceRow(
                title = "Proxy Online Mode (Mojang Auth)",
                checked = proxyOnlineMode,
                onCheckedChange = { proxyOnlineMode = it },
                icon = Icons.Rounded.Public
            )

            if (candidateBackends.isEmpty()) {
                Text(
                    text = "No backend servers found. Create a Paper, Purpur, Fabric, or Vanilla server to link it here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            } else {
                candidateBackends.forEachIndexed { index, backend ->
                    val isLinked = routes.any { it.targetServerId == backend.id }
                    val alias = routes.firstOrNull { it.targetServerId == backend.id }?.alias
                        ?: ProxyNetworkManager.sanitizeAlias(backend.name)
                    BlockForgePreferenceRow(
                        title = backend.name,
                        subtitle = "${backend.type.displayName} | 127.0.0.1:${backend.port} | alias: $alias",
                        checked = isLinked,
                        onCheckedChange = { checked ->
                            routes = if (checked) {
                                routes + ProxyRoute(
                                    alias = ProxyNetworkManager.sanitizeAlias(backend.name),
                                    targetServerId = backend.id,
                                    host = "127.0.0.1",
                                    port = backend.port
                                )
                            } else {
                                routes.filterNot { it.targetServerId == backend.id }
                            }
                        }
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        scope.launch {
                            val draft = server.copy(
                                proxyConfig = server.proxyConfig.copy(
                                    routes = routes,
                                    tryOrder = routes.map { it.alias },
                                    onlineMode = proxyOnlineMode
                                )
                            )
                            val appliedCfg = ProxyNetworkManager.applyProxyConfig(
                                proxyServer = draft,
                                proxyDir = serverRepo?.getServerDirectory(server.id) ?: java.io.File("/preview"),
                                allServers = allServers
                            )
                            onSaveServer(draft.copy(proxyConfig = appliedCfg))
                            Toast.makeText(context, "Proxy config applied", Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    shape = ShapeDefaults.Small,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Apply Config", fontWeight = FontWeight.SemiBold)
                }

                FilledTonalButton(
                    enabled = routes.isNotEmpty(),
                    onClick = {
                        scope.launch {
                            routes.forEach { r ->
                                if (serverRepo != null) {
                                    ProxyNetworkManager.setBackendLoopbackMode(serverRepo, r.targetServerId, true)
                                }
                            }
                            Toast.makeText(
                                context,
                                "Bound ${routes.size} backend(s) to 127.0.0.1 (online-mode=false)",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    },
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ),
                    shape = ShapeDefaults.Small,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Bind 127.0.0.1")
                }
            }
        }
    } else if (!server.type.isBedrockNative) {
        val isLoopbackBound = props.serverIp.trim() == "127.0.0.1"
        BlockForgeSettingsGroup(title = "Proxy Backend") {
            BlockForgePreferenceRow(
                title = "Internal Loopback Binding",
                subtitle = "Bind server-ip to 127.0.0.1 and set online-mode=false so this server is only reachable through Velocity or BungeeCord.",
                checked = isLoopbackBound,
                onCheckedChange = { enabled ->
                    val updated = props.copy(
                        serverIp = if (enabled) "127.0.0.1" else "",
                        onlineMode = !enabled
                    )
                    onPropsChange(updated)
                    onSaveProperties(updated)
                    Toast.makeText(
                        context,
                        if (enabled) "Bound to 127.0.0.1 (proxy backend mode)" else "Restored public binding (0.0.0.0)",
                        Toast.LENGTH_SHORT
                    ).show()
                },
                icon = Icons.Rounded.Public
            )
        }
    }

}
