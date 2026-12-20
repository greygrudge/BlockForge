package io.github.greygrudge.blockforge.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import io.github.greygrudge.blockforge.designsystem.theme.MineServeTheme as SharedMineServeTheme
import io.github.greygrudge.blockforge.designsystem.theme.ThemeMode

@Composable
fun MineServeTheme(
    darkTheme: Boolean = true, // Default to BlockForge Forge dark theme
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val themeMode = if (darkTheme) ThemeMode.ObsidianDark else ThemeMode.SlateLight
    CompositionLocalProvider(LocalLayoutManager provides LayoutManager) {
        SharedMineServeTheme(
            themeMode = themeMode,
            useDynamicColor = dynamicColor,
            content = content
        )
    }
}

@Composable
fun MineServeTheme(
    themeMode: ThemeMode,
    useDynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalLayoutManager provides LayoutManager) {
        SharedMineServeTheme(
            themeMode = themeMode,
            useDynamicColor = useDynamicColor,
            content = content
        )
    }
}
