package io.github.greygrudge.blockforge.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

enum class ThemeMode {
    ForgeDark,
    SlateLight,
    System
}

@Composable
expect fun resolvePlatformColorScheme(
    darkTheme: Boolean,
    useDynamicColor: Boolean
): ColorScheme

@Composable
expect fun PlatformThemeDecorator(
    darkTheme: Boolean,
    colorScheme: ColorScheme,
    content: @Composable () -> Unit
)

/**
 * Unified Material Design 3 theme for BlockForge across Android and Desktop.
 * Defaults to ForgeDark with dynamic colors disabled so the Slate & Molten Amber
 * Forge palette is preserved out of the box.
 */
@Composable
fun BlockForgeTheme(
    themeMode: ThemeMode = ThemeMode.ForgeDark,
    useDynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.ForgeDark -> true
        ThemeMode.SlateLight -> false
        ThemeMode.System -> isSystemInDarkTheme()
    }

    val colorScheme = resolvePlatformColorScheme(
        darkTheme = darkTheme,
        useDynamicColor = useDynamicColor
    )
    val extendedColors = if (darkTheme) DarkBlockForgeExtendedColors else LightBlockForgeExtendedColors
    val typography = rememberBlockForgeTypography()
    val monoFontFamily = rememberJetBrainsMonoFontFamily()

    CompositionLocalProvider(
        LocalBlockForgeColors provides extendedColors,
        LocalBlockForgeMonoFontFamily provides monoFontFamily
    ) {
        PlatformThemeDecorator(
            darkTheme = darkTheme,
            colorScheme = colorScheme
        ) {
            MaterialTheme(
                colorScheme = colorScheme,
                typography = typography,
                shapes = BlockForgeShapes,
                content = content
            )
        }
    }
}
