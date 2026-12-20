package io.github.greygrudge.blockforge.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Single source of truth for all BlockForge "Slate & Molten Amber" Material Design 3 color tokens.
 * Raw hex literals are isolated to this file per DESIGN_SYSTEM.md.
 */
object MineServePalette {
    // Dark Surface Ladder (zero 1px card borders; separated via tonal stepping)
    val DarkSurfaceContainerLowest = Color(0xFF07090C) // Console terminal viewport only
    val DarkSurface = Color(0xFF0C0F14)                // Deep Charcoal/Slate main canvas
    val DarkSurfaceContainerLow = Color(0xFF13171F)    // Drawers, rails, sidebars, scrolled top bars
    val DarkSurfaceContainer = Color(0xFF1A202B)       // Primary borderless server cards, metric tiles
    val DarkSurfaceContainerHigh = Color(0xFF232B38)   // Card hover states, elevated toolbars
    val DarkSurfaceContainerHighest = Color(0xFF2D3646) // Dialogs, menus, filled inputs, offline badges
    val DarkOnSurface = Color(0xFFE6EAF2)
    val DarkOnSurfaceVariant = Color(0xFF9AA5B8)
    val DarkOutline = Color(0xFF667387)
    val DarkOutlineVariant = Color(0xFF343E4F)         // Outlined inputs, segmented groups, table dividers only

    // Molten Amber Primary (Dark)
    val GoldSeed = Color(0xFFF59E0B)
    val DarkPrimary = Color(0xFFFBBF24)
    val DarkOnPrimary = Color(0xFF2B1700)
    val DarkPrimaryContainer = Color(0xFF4A2A06)
    val DarkOnPrimaryContainer = Color(0xFFFDE68A)

    // Cool Slate Secondary (Dark)
    val DarkSecondary = Color(0xFF9AA5B8)
    val DarkOnSecondary = Color(0xFF11161F)
    val DarkSecondaryContainer = Color(0xFF202736)
    val DarkOnSecondaryContainer = Color(0xFFE6EAF2)

    // Emerald Tertiary & Online Status (Dark)
    val EmeraldSeed = Color(0xFF10B981)
    val DarkTertiary = Color(0xFF34D399)
    val DarkOnTertiary = Color(0xFF003824)
    val DarkTertiaryContainer = Color(0xFF064E3B)
    val DarkOnTertiaryContainer = Color(0xFFA7F3D0)

    // Ember Warning Extended (Dark)
    val DarkWarning = Color(0xFFFB923C)
    val DarkOnWarning = Color(0xFF3B1700)
    val DarkWarningContainer = Color(0xFF4D2006)
    val DarkOnWarningContainer = Color(0xFFFED7AA)

    // Redstone Error (Dark)
    val DarkError = Color(0xFFF87171)
    val DarkOnError = Color(0xFF450A0A)
    val DarkErrorContainer = Color(0xFF5C1111)
    val DarkOnErrorContainer = Color(0xFFFECACA)

    // Slate-Tinted Light Mode Surface Ladder
    val LightSurfaceContainerLowest = Color(0xFFFFFFFF)
    val LightSurface = Color(0xFFF6F7F9)
    val LightSurfaceContainerLow = Color(0xFFEEF1F5)
    val LightSurfaceContainer = Color(0xFFE2E6ED)
    val LightSurfaceContainerHigh = Color(0xFFD7DCE5)
    val LightSurfaceContainerHighest = Color(0xFFC9D0DC)
    val LightOnSurface = Color(0xFF10141C)
    val LightOnSurfaceVariant = Color(0xFF475266)
    val LightOutline = Color(0xFF647084)
    val LightOutlineVariant = Color(0xFFCBD2DE)

    // Molten Amber-Bronze Primary (Light, AA contrast)
    val LightPrimary = Color(0xFFB45309)
    val LightOnPrimary = Color(0xFFFFFFFF)
    val LightPrimaryContainer = Color(0xFFFEF3C7)
    val LightOnPrimaryContainer = Color(0xFF78350F)

    // Slate Secondary (Light)
    val LightSecondary = Color(0xFF475266)
    val LightOnSecondary = Color(0xFFFFFFFF)
    val LightSecondaryContainer = Color(0xFFE2E6ED)
    val LightOnSecondaryContainer = Color(0xFF10141C)

    // Emerald Tertiary & Online Status (Light)
    val LightTertiary = Color(0xFF047857)
    val LightOnTertiary = Color(0xFFFFFFFF)
    val LightTertiaryContainer = Color(0xFFD1FAE5)
    val LightOnTertiaryContainer = Color(0xFF064E3B)

    // Ember Warning Extended (Light)
    val LightWarning = Color(0xFFC2410C)
    val LightOnWarning = Color(0xFFFFFFFF)
    val LightWarningContainer = Color(0xFFFFEDD5)
    val LightOnWarningContainer = Color(0xFF7C2D12)

    // Redstone Error (Light)
    val LightError = Color(0xFFDC2626)
    val LightOnError = Color(0xFFFFFFFF)
    val LightErrorContainer = Color(0xFFFEE2E2)
    val LightOnErrorContainer = Color(0xFF5C1111)

    // Minecraft Console 16-Color ANSI / Section Code Palette (rendered on #07090C terminalSurface)
    val McBlack = Color(0xFF000000)
    val McDarkBlue = Color(0xFF0000AA)
    val McDarkGreen = Color(0xFF00AA00)
    val McDarkAqua = Color(0xFF00AAAA)
    val McDarkRed = Color(0xFFAA0000)
    val McDarkPurple = Color(0xFFAA00AA)
    val McGold = Color(0xFFFFAA00)
    val McGray = Color(0xFFAAAAAA)
    val McDarkGray = Color(0xFF555555)
    val McBlue = Color(0xFF5555FF)
    val McGreen = Color(0xFF55FF55)
    val McAqua = Color(0xFF55FFFF)
    val McRed = Color(0xFFFF5555)
    val McLightPurple = Color(0xFFFF55FF)
    val McYellow = Color(0xFFFFFF55)
    val McWhite = Color(0xFFE6EAF2)

    // Code Editor Syntax Tokens (rendered on #07090C terminalSurface)
    val SyntaxKey = Color(0xFF67E8F9)
    val SyntaxString = Color(0xFF86EFAC)
    val SyntaxNumberBool = Color(0xFFFDE047)
    val SyntaxComment = Color(0xFF667387)
    val SyntaxHeader = Color(0xFFC084FC)
    val SyntaxDelimiter = Color(0xFF9AA5B8)
    val SyntaxDefault = Color(0xFFE6EAF2)
    val SyntaxMatchBg = Color(0x66F59E0B)
    val SyntaxMatchActiveBg = Color(0xFFF59E0B)
    val SyntaxMatchFg = Color(0xFF07090C)
}

val ObsidianDarkColorScheme: ColorScheme = darkColorScheme(
    primary = MineServePalette.DarkPrimary,
    onPrimary = MineServePalette.DarkOnPrimary,
    primaryContainer = MineServePalette.DarkPrimaryContainer,
    onPrimaryContainer = MineServePalette.DarkOnPrimaryContainer,
    secondary = MineServePalette.DarkSecondary,
    onSecondary = MineServePalette.DarkOnSecondary,
    secondaryContainer = MineServePalette.DarkSecondaryContainer,
    onSecondaryContainer = MineServePalette.DarkOnSecondaryContainer,
    tertiary = MineServePalette.DarkTertiary,
    onTertiary = MineServePalette.DarkOnTertiary,
    tertiaryContainer = MineServePalette.DarkTertiaryContainer,
    onTertiaryContainer = MineServePalette.DarkOnTertiaryContainer,
    background = MineServePalette.DarkSurface,
    onBackground = MineServePalette.DarkOnSurface,
    surface = MineServePalette.DarkSurface,
    onSurface = MineServePalette.DarkOnSurface,
    surfaceVariant = MineServePalette.DarkSurfaceContainer,
    onSurfaceVariant = MineServePalette.DarkOnSurfaceVariant,
    surfaceContainerLowest = MineServePalette.DarkSurfaceContainerLowest,
    surfaceContainerLow = MineServePalette.DarkSurfaceContainerLow,
    surfaceContainer = MineServePalette.DarkSurfaceContainer,
    surfaceContainerHigh = MineServePalette.DarkSurfaceContainerHigh,
    surfaceContainerHighest = MineServePalette.DarkSurfaceContainerHighest,
    outline = MineServePalette.DarkOutline,
    outlineVariant = MineServePalette.DarkOutlineVariant,
    error = MineServePalette.DarkError,
    onError = MineServePalette.DarkOnError,
    errorContainer = MineServePalette.DarkErrorContainer,
    onErrorContainer = MineServePalette.DarkOnErrorContainer
)

val SlateLightColorScheme: ColorScheme = lightColorScheme(
    primary = MineServePalette.LightPrimary,
    onPrimary = MineServePalette.LightOnPrimary,
    primaryContainer = MineServePalette.LightPrimaryContainer,
    onPrimaryContainer = MineServePalette.LightOnPrimaryContainer,
    secondary = MineServePalette.LightSecondary,
    onSecondary = MineServePalette.LightOnSecondary,
    secondaryContainer = MineServePalette.LightSecondaryContainer,
    onSecondaryContainer = MineServePalette.LightOnSecondaryContainer,
    tertiary = MineServePalette.LightTertiary,
    onTertiary = MineServePalette.LightOnTertiary,
    tertiaryContainer = MineServePalette.LightTertiaryContainer,
    onTertiaryContainer = MineServePalette.LightOnTertiaryContainer,
    background = MineServePalette.LightSurface,
    onBackground = MineServePalette.LightOnSurface,
    surface = MineServePalette.LightSurface,
    onSurface = MineServePalette.LightOnSurface,
    surfaceVariant = MineServePalette.LightSurfaceContainer,
    onSurfaceVariant = MineServePalette.LightOnSurfaceVariant,
    surfaceContainerLowest = MineServePalette.LightSurfaceContainerLowest,
    surfaceContainerLow = MineServePalette.LightSurfaceContainerLow,
    surfaceContainer = MineServePalette.LightSurfaceContainer,
    surfaceContainerHigh = MineServePalette.LightSurfaceContainerHigh,
    surfaceContainerHighest = MineServePalette.LightSurfaceContainerHighest,
    outline = MineServePalette.LightOutline,
    outlineVariant = MineServePalette.LightOutlineVariant,
    error = MineServePalette.LightError,
    onError = MineServePalette.LightOnError,
    errorContainer = MineServePalette.LightErrorContainer,
    onErrorContainer = MineServePalette.LightOnErrorContainer
)

/**
 * Extended Material 3 semantic color tokens for BlockForge's Ember warning states,
 * Online Emerald indicators, and Console terminal surface.
 */
@Immutable
data class MineServeExtendedColors(
    val warning: Color,
    val onWarning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val warningSeed: Color,
    val onlineEmerald: Color,
    val onlineEmeraldHighlight: Color,
    val onlineContainer: Color,
    val onOnlineContainer: Color,
    val terminalSurface: Color,
    val terminalOnSurface: Color
)

val DarkMineServeExtendedColors = MineServeExtendedColors(
    warning = MineServePalette.DarkWarning,
    onWarning = MineServePalette.DarkOnWarning,
    warningContainer = MineServePalette.DarkWarningContainer,
    onWarningContainer = MineServePalette.DarkOnWarningContainer,
    warningSeed = MineServePalette.GoldSeed,
    onlineEmerald = MineServePalette.EmeraldSeed,
    onlineEmeraldHighlight = MineServePalette.DarkTertiary,
    onlineContainer = MineServePalette.DarkTertiaryContainer,
    onOnlineContainer = MineServePalette.DarkOnTertiaryContainer,
    terminalSurface = MineServePalette.DarkSurfaceContainerLowest,
    terminalOnSurface = MineServePalette.DarkOnSurface
)

val LightMineServeExtendedColors = MineServeExtendedColors(
    warning = MineServePalette.LightWarning,
    onWarning = MineServePalette.LightOnWarning,
    warningContainer = MineServePalette.LightWarningContainer,
    onWarningContainer = MineServePalette.LightOnWarningContainer,
    warningSeed = MineServePalette.GoldSeed,
    onlineEmerald = MineServePalette.EmeraldSeed,
    onlineEmeraldHighlight = MineServePalette.LightTertiary,
    onlineContainer = MineServePalette.LightTertiaryContainer,
    onOnlineContainer = MineServePalette.LightOnTertiaryContainer,
    terminalSurface = MineServePalette.DarkSurfaceContainerLowest,
    terminalOnSurface = MineServePalette.DarkOnSurface
)

val LocalMineServeColors = staticCompositionLocalOf { DarkMineServeExtendedColors }
