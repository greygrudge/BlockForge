package io.github.greygrudge.blockforge.repository

import android.content.Context
import io.github.greygrudge.blockforge.designsystem.theme.ThemeMode

class ThemePreferences(context: Context) {
    private val prefs = context.getSharedPreferences("blockforge_ui_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_USE_DYNAMIC_COLOR = "use_dynamic_color"
    }

    var themeMode: ThemeMode
        get() = when (prefs.getString(KEY_THEME_MODE, "FORGE_DARK")) {
            "SLATE_LIGHT" -> ThemeMode.SlateLight
            "SYSTEM" -> ThemeMode.System
            "FORGE_DARK", "OBSIDIAN_DARK" -> ThemeMode.ForgeDark
            else -> ThemeMode.ForgeDark
        }
        set(value) {
            val raw = when (value) {
                ThemeMode.ForgeDark -> "FORGE_DARK"
                ThemeMode.SlateLight -> "SLATE_LIGHT"
                ThemeMode.System -> "SYSTEM"
            }
            prefs.edit().putString(KEY_THEME_MODE, raw).apply()
        }

    var useDynamicColor: Boolean
        get() = prefs.getBoolean(KEY_USE_DYNAMIC_COLOR, false)
        set(value) {
            prefs.edit().putBoolean(KEY_USE_DYNAMIC_COLOR, value).apply()
        }
}
