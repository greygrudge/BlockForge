package io.github.greygrudge.blockforge.ui.screens.detail.map

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ShapeDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.greygrudge.blockforge.R
import io.github.greygrudge.blockforge.designsystem.components.BlockForgeCard
import io.github.greygrudge.blockforge.designsystem.components.BlockForgeEmptyState
import io.github.greygrudge.blockforge.designsystem.components.BlockForgeTableMonoText
import io.github.greygrudge.blockforge.model.DimensionType
import io.github.greygrudge.blockforge.ui.theme.LayoutManager

@Composable
fun SquaremapInstallView(
    isInstalling: Boolean,
    onInstall: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(LayoutManager.cardSpacing),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        BlockForgeEmptyState(
            icon = Icons.Rounded.Map,
            title = stringResource(R.string.map_no_plugin_title),
            supportingText = stringResource(R.string.map_no_plugin_desc)
        )

        BlockForgeCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Map,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Squaremap",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Surface(
                        shape = ShapeDefaults.Small,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "Recommended",
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                Text(
                    text = "Lightweight 2D web map built for low RAM and CPU usage, with live player tracking, multi-world support, and Leaflet rendering.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Surface(
                    shape = ShapeDefaults.Small,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.padding(10.dp)) {
                        BlockForgeTableMonoText(
                            text = "Default HTTP Port: 8081 - 2D Interactive Leaflet",
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }

                Button(
                    onClick = onInstall,
                    enabled = !isInstalling,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    shape = ShapeDefaults.Medium,
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    if (isInstalling) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.map_btn_install_squaremap),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ServerStoppedMapView(
    port: Int,
    pluginName: String,
    onStartServer: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        BlockForgeEmptyState(
            icon = Icons.Rounded.Map,
            title = "$pluginName is Installed",
            supportingText = stringResource(R.string.map_offline_notice),
            actionLabel = stringResource(R.string.map_btn_start_server),
            onActionClick = onStartServer
        )
    }
}

fun getRenderWorldIdentifier(dimension: DimensionType): String {
    return when (dimension) {
        DimensionType.OVERWORLD -> "overworld"
        DimensionType.NETHER -> "the_nether"
        DimensionType.THE_END -> "the_end"
    }
}

fun normalizeWorldIdentifier(input: String, dimension: DimensionType): String {
    val trimmed = input.trim()
    if (trimmed.isBlank()) {
        return getRenderWorldIdentifier(dimension)
    }
    return when (trimmed.lowercase()) {
        "world" -> "overworld"
        "world_nether", "nether" -> "the_nether"
        "world_the_end", "end" -> "the_end"
        else -> trimmed
    }
}
