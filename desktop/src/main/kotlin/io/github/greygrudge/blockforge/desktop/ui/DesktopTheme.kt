package io.github.greygrudge.blockforge.desktop.ui

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.greygrudge.blockforge.designsystem.components.BlockForgeCard
import io.github.greygrudge.blockforge.designsystem.components.ServerBadgeState
import io.github.greygrudge.blockforge.designsystem.components.ServerStatusBadge
import io.github.greygrudge.blockforge.designsystem.theme.BlockForgePalette
import io.github.greygrudge.blockforge.designsystem.theme.BlockForgeTheme
import io.github.greygrudge.blockforge.designsystem.theme.ThemeMode
import io.github.greygrudge.blockforge.model.ServerStatus

/**
 * Compatibility facade aliasing the centralized BlockForgePalette tokens
 * so existing desktop screens transition cleanly without raw hex literals.
 */
object DesktopColors {
    val Slate950 = BlockForgePalette.DarkSurface
    val Slate900 = BlockForgePalette.DarkSurfaceContainerLow
    val Slate800 = BlockForgePalette.DarkSecondaryContainer
    val Slate700 = BlockForgePalette.DarkOutlineVariant
    val Slate400 = BlockForgePalette.DarkOnSurfaceVariant
    val Slate300 = BlockForgePalette.DarkOnSurface
    val ObsidianCard = BlockForgePalette.DarkSurfaceContainer
    val ObsidianCardBorder = BlockForgePalette.DarkOutlineVariant
    val EmeraldPrimary = BlockForgePalette.EmeraldSeed
    val EmeraldDark = BlockForgePalette.DarkPrimaryContainer
    val EmeraldLight = BlockForgePalette.DarkPrimary
    val RedstonePrimary = BlockForgePalette.DarkError
    val RedstoneLight = BlockForgePalette.DarkOnErrorContainer
    val AmberWarning = BlockForgePalette.DarkWarning
    val AmberLight = BlockForgePalette.DarkOnWarningContainer
}

@Composable
fun BlockForgeDesktopTheme(
    uiScale: Float = 1.0f,
    themeMode: ThemeMode = ThemeMode.ForgeDark,
    content: @Composable () -> Unit
) {
    val baseDensity = LocalDensity.current
    val scaledDensity = Density(
        density = (baseDensity.density * uiScale).coerceIn(0.8f, 3.0f),
        fontScale = baseDensity.fontScale
    )
    CompositionLocalProvider(LocalDensity provides scaledDensity) {
        BlockForgeTheme(
            themeMode = themeMode,
            useDynamicColor = false,
            content = content
        )
    }
}

@Composable
fun DesktopPanelCard(
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") borderColor: Color = DesktopColors.ObsidianCardBorder,
    content: @Composable ColumnScope.() -> Unit
) {
    BlockForgeCard(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        content = content
    )
}

@Composable
fun DesktopStatusBadge(status: ServerStatus) {
    val badgeState = when (status) {
        ServerStatus.RUNNING -> ServerBadgeState.Online
        ServerStatus.STARTING -> ServerBadgeState.Starting
        ServerStatus.STOPPING -> ServerBadgeState.Stopping
        ServerStatus.ERROR -> ServerBadgeState.Error
        ServerStatus.STOPPED,
        ServerStatus.STANDBY -> ServerBadgeState.Offline
    }
    ServerStatusBadge(state = badgeState)
}
