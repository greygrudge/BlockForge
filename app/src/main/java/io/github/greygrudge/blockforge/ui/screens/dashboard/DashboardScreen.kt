package io.github.greygrudge.blockforge.ui.screens.dashboard

import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ShapeDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.greygrudge.blockforge.BuildConfig
import io.github.greygrudge.blockforge.R
import io.github.greygrudge.blockforge.designsystem.assets.BlockForgeBrandAssets
import io.github.greygrudge.blockforge.designsystem.components.BlockForgeCard
import io.github.greygrudge.blockforge.model.MinecraftServer
import io.github.greygrudge.blockforge.model.ServerMetrics
import io.github.greygrudge.blockforge.model.ServerStatus
import io.github.greygrudge.blockforge.tunnel.TunnelState
import io.github.greygrudge.blockforge.ui.components.NotificationPermissionCard
import io.github.greygrudge.blockforge.ui.components.ServerCard
import io.github.greygrudge.blockforge.ui.theme.LayoutManager

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    servers: List<MinecraftServer>,
    serverStatuses: Map<String, ServerStatus>,
    serverMetrics: Map<String, ServerMetrics>,
    serverStorageMap: Map<String, Long> = emptyMap(),
    tunnelStates: Map<String, TunnelState> = emptyMap(),
    onServerClick: (MinecraftServer) -> Unit,
    onStartServer: (MinecraftServer) -> Unit,
    onStopServer: (String) -> Unit,
    onConsoleClick: (MinecraftServer) -> Unit,
    onCreateServerClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onAboutClick: () -> Unit,
    onCreditsClick: () -> Unit,
    webAdminEnabled: Boolean = false,
    onRemoteAdminClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    var overflowExpanded by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val fabExpanded by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset < 40
        }
    }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    val runningCount = serverStatuses.count {
        it.value == ServerStatus.RUNNING || it.value == ServerStatus.STARTING
    }
    val totalRamUsedMb = serverMetrics.values.filter { it.isRunning }.sumOf { it.ramUsedMb }.toInt()
    val totalRamAllocatedMb = servers.filter {
        serverStatuses[it.id] == ServerStatus.RUNNING || serverStatuses[it.id] == ServerStatus.STARTING
    }.sumOf { it.allocatedRamMb }
    val displayActiveRamMb = if (totalRamUsedMb > 0) totalRamUsedMb else totalRamAllocatedMb

    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = colorScheme.surface,
        topBar = {
            LargeTopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Image(
                            painter = BlockForgeBrandAssets.brandIconPainter(),
                            contentDescription = null,
                            modifier = Modifier
                                .size(32.dp)
                                .clip(ShapeDefaults.Small)
                        )
                        Text(
                            text = stringResource(R.string.app_name),
                            maxLines = 1
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onSettingsClick) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = stringResource(R.string.settings_screen_title)
                        )
                    }

                    Box {
                        IconButton(onClick = { overflowExpanded = true }) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "More options"
                            )
                        }
                        DropdownMenu(
                            expanded = overflowExpanded,
                            onDismissRequest = { overflowExpanded = false },
                            containerColor = colorScheme.surfaceContainerHighest
                        ) {
                            if (onRemoteAdminClick != null) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = if (webAdminEnabled) "Web Remote Admin (On)" else "Web Remote Admin",
                                            color = colorScheme.onSurface
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Dns,
                                            contentDescription = null,
                                            tint = if (webAdminEnabled) colorScheme.primary else colorScheme.onSurfaceVariant
                                        )
                                    },
                                    onClick = {
                                        overflowExpanded = false
                                        onRemoteAdminClick()
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = stringResource(R.string.credits_page_title),
                                        color = colorScheme.onSurface
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Code,
                                        contentDescription = null,
                                        tint = colorScheme.onSurfaceVariant
                                    )
                                },
                                onClick = {
                                    overflowExpanded = false
                                    onCreditsClick()
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "About",
                                        color = colorScheme.onSurface
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Info,
                                        contentDescription = null,
                                        tint = colorScheme.onSurfaceVariant
                                    )
                                },
                                onClick = {
                                    overflowExpanded = false
                                    onAboutClick()
                                }
                            )
                        }
                    }
                },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colorScheme.surface,
                    scrolledContainerColor = colorScheme.surfaceContainerLow,
                    titleContentColor = colorScheme.onSurface,
                    actionIconContentColor = colorScheme.onSurfaceVariant
                )
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onCreateServerClick,
                expanded = fabExpanded,
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null
                    )
                },
                text = {
                    Text(text = stringResource(R.string.dash_create_server))
                },
                containerColor = colorScheme.primaryContainer,
                contentColor = colorScheme.onPrimaryContainer,
                shape = ShapeDefaults.Large
            )
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val isMediumWidth = maxWidth >= 600.dp

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = LayoutManager.screenHorizontalPadding),
                contentPadding = PaddingValues(top = 4.dp, bottom = LayoutManager.fabBottomClearance),
                verticalArrangement = Arrangement.spacedBy(LayoutManager.cardSpacing)
            ) {
                item {
                    NotificationPermissionCard(showOnlyWhenNeeded = true)
                }

                if (servers.isNotEmpty()) {
                    item {
                        DashboardMetricsHeader(
                            totalServersCount = servers.size,
                            runningCount = runningCount,
                            totalRamAllocatedMb = displayActiveRamMb
                        )
                    }
                }

                if (servers.isEmpty()) {
                    item {
                        DashboardEmptyState(onCreateServerClick = onCreateServerClick)
                    }
                } else if (isMediumWidth) {
                    val rows = servers.chunked(2)
                    items(rows) { rowServers ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(LayoutManager.cardSpacing)
                        ) {
                            for (server in rowServers) {
                                val status = serverStatuses[server.id] ?: ServerStatus.STOPPED
                                val metrics = serverMetrics[server.id]
                                val storageBytes = serverStorageMap[server.id] ?: 0L
                                val tunnelState = tunnelStates[server.id] ?: TunnelState.Disconnected

                                ServerCard(
                                    server = server,
                                    status = status,
                                    metrics = metrics,
                                    storageBytes = storageBytes,
                                    tunnelState = tunnelState,
                                    onCardClick = { onServerClick(server) },
                                    onStartClick = { onStartServer(server) },
                                    onStopClick = { onStopServer(server.id) },
                                    onConsoleClick = { onConsoleClick(server) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (rowServers.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                } else {
                    items(servers, key = { it.id }) { server ->
                        val status = serverStatuses[server.id] ?: ServerStatus.STOPPED
                        val metrics = serverMetrics[server.id]
                        val storageBytes = serverStorageMap[server.id] ?: 0L
                        val tunnelState = tunnelStates[server.id] ?: TunnelState.Disconnected

                        ServerCard(
                            server = server,
                            status = status,
                            metrics = metrics,
                            storageBytes = storageBytes,
                            tunnelState = tunnelState,
                            onCardClick = { onServerClick(server) },
                            onStartClick = { onStartServer(server) },
                            onStopClick = { onStopServer(server.id) },
                            onConsoleClick = { onConsoleClick(server) }
                        )
                    }
                }
            }
        }
    }
}

@io.github.greygrudge.blockforge.ui.preview.BlockForgeScreenPreviews
@Composable
private fun DashboardScreenPreview() {
    io.github.greygrudge.blockforge.ui.preview.BlockForgePreviewContainer {
        DashboardScreen(
            servers = io.github.greygrudge.blockforge.ui.preview.BlockForgePreviewFixtures.sampleServers,
            serverStatuses = io.github.greygrudge.blockforge.ui.preview.BlockForgePreviewFixtures.sampleStatuses,
            serverMetrics = io.github.greygrudge.blockforge.ui.preview.BlockForgePreviewFixtures.sampleMetricsMap,
            serverStorageMap = io.github.greygrudge.blockforge.ui.preview.BlockForgePreviewFixtures.sampleStorageBytesMap,
            tunnelStates = io.github.greygrudge.blockforge.ui.preview.BlockForgePreviewFixtures.sampleTunnelStates,
            onServerClick = {},
            onStartServer = {},
            onStopServer = {},
            onConsoleClick = {},
            onCreateServerClick = {},
            onSettingsClick = {},
            onAboutClick = {},
            onCreditsClick = {},
            webAdminEnabled = true,
            onRemoteAdminClick = {}
        )
    }
}

@io.github.greygrudge.blockforge.ui.preview.BlockForgeScreenPreviews
@Composable
private fun DashboardScreenEmptyPreview() {
    io.github.greygrudge.blockforge.ui.preview.BlockForgePreviewContainer {
        DashboardScreen(
            servers = emptyList(),
            serverStatuses = emptyMap(),
            serverMetrics = emptyMap(),
            onServerClick = {},
            onStartServer = {},
            onStopServer = {},
            onConsoleClick = {},
            onCreateServerClick = {},
            onSettingsClick = {},
            onAboutClick = {},
            onCreditsClick = {}
        )
    }
}
