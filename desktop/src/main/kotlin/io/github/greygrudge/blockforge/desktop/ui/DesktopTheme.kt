package io.github.greygrudge.blockforge.desktop.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import io.github.greygrudge.blockforge.designsystem.components.ServerBadgeState
import io.github.greygrudge.blockforge.designsystem.components.ServerStatusBadge
import io.github.greygrudge.blockforge.designsystem.theme.BlockForgeTheme
import io.github.greygrudge.blockforge.designsystem.theme.ThemeMode
import io.github.greygrudge.blockforge.model.ServerStatus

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
fun DesktopStatusBadge(status: ServerStatus) {
    val badgeState = when (status) {
        ServerStatus.RUNNING -> ServerBadgeState.Online
        ServerStatus.STARTING -> ServerBadgeState.Starting
        ServerStatus.STOPPING -> ServerBadgeState.Stopping
        ServerStatus.STANDBY -> ServerBadgeState.Standby
        ServerStatus.ERROR -> ServerBadgeState.Error
        ServerStatus.STOPPED -> ServerBadgeState.Offline
    }
    ServerStatusBadge(state = badgeState)
}
