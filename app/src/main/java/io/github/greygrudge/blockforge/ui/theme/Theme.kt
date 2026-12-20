package io.github.greygrudge.blockforge.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import io.github.greygrudge.blockforge.designsystem.theme.BlockForgeTheme as SharedBlockForgeTheme
import io.github.greygrudge.blockforge.designsystem.theme.ThemeMode

@Composable
fun BlockForgeTheme(
    darkTheme: Boolean = true, // Default to BlockForge Forge dark theme
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val themeMode = if (darkTheme) ThemeMode.ForgeDark else ThemeMode.SlateLight
    CompositionLocalProvider(LocalLayoutManager provides LayoutManager) {
        SharedBlockForgeTheme(
            themeMode = themeMode,
            useDynamicColor = dynamicColor,
            content = content
        )
    }
}

@Composable
fun BlockForgeTheme(
    themeMode: ThemeMode,
    useDynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalLayoutManager provides LayoutManager) {
        SharedBlockForgeTheme(
            themeMode = themeMode,
            useDynamicColor = useDynamicColor,
            content = content
        )
    }
}
