package io.github.greygrudge.blockforge.model

data class SharedWhatsNewFeature(
    val badge: String,
    val title: String,
    val summary: String,
    val stepsToFind: List<String>,
    val iconKey: String,
    val platform: ChangelogPlatform = ChangelogPlatform.ALL
)

data class SharedWhatsNewRelease(
    val majorVersion: String,
    val displayVersion: String,
    val headline: String,
    val subtitle: String,
    val features: List<SharedWhatsNewFeature>
)

/**
 * Single source of truth for the "What's New" major release feature guide across
 * Android, Linux Desktop, and the Web Remote Admin UI.
 */
object BlockForgeWhatsNewCatalog {
    const val CURRENT_MAJOR_VERSION = "1.0"
    const val CURRENT_DISPLAY_VERSION = "v1.0"

    private val ALL_FEATURES_1_0 = listOf(
        SharedWhatsNewFeature(
            badge = "Open Source",
            title = "Welcome to BlockForge v1.0.0",
            summary = "BlockForge is a fully open-source, GPL-3.0 Minecraft server manager for Android, Linux, macOS, Windows, and Docker. Proprietary cloud services and billing have been removed so every feature is free and self-hostable.",
            stepsToFind = listOf(
                "Explore About & Credits in App Settings for full GPL-3.0 upstream attribution to MineServe and all third-party projects.",
                "Use Bore, Custom Bore, Playit.gg, or UPnP/NAT-PMP for zero-cost public multiplayer access."
            ),
            iconKey = "security",
            platform = ChangelogPlatform.ALL
        ),
        SharedWhatsNewFeature(
            badge = "Forge Refresh",
            title = "Updated Brand & Forge Palette",
            summary = "A new forged slate-and-amber visual identity spans the Android app, desktop client, installers, and Web Admin panel using Material Design 3 tokens with dark and light themes.",
            stepsToFind = listOf(
                "Open App Settings -> Appearance to switch between Dark, Light, and System themes."
            ),
            iconKey = "desktop",
            platform = ChangelogPlatform.ALL
        ),
        SharedWhatsNewFeature(
            badge = "Self-Hosted Sync",
            title = "Local, WebDAV & SAF Backups",
            summary = "Create full or world-only .zip snapshots, configure automated schedules and retention limits, and sync off-device to your own Nextcloud/WebDAV server or Android storage folder.",
            stepsToFind = listOf(
                "Open Management -> Backups to create snapshots or configure WebDAV sync.",
                "Open Management -> Automation for interval, daily, weekly, or cron schedules."
            ),
            iconKey = "web",
            platform = ChangelogPlatform.ALL
        ),
        SharedWhatsNewFeature(
            badge = "Startup Safety",
            title = "Port Checks & Content Validation",
            summary = "BlockForge checks for port conflicts before launching servers and warns when uploaded mods, plugins, or modpacks contain mismatched loaders, client-only mods, or resource packs.",
            stepsToFind = listOf(
                "Click Start on a server sharing a port with another process to switch cleanly to a free port.",
                "Upload a .jar, .zip, or .mrpack file in the Content tab to review validation checks."
            ),
            iconKey = "mods",
            platform = ChangelogPlatform.ALL
        )
    )

    fun getForPlatform(platform: ChangelogPlatform): SharedWhatsNewRelease {
        return SharedWhatsNewRelease(
            majorVersion = CURRENT_MAJOR_VERSION,
            displayVersion = CURRENT_DISPLAY_VERSION,
            headline = "What's New in BlockForge 1.0",
            subtitle = "Pure open-source Minecraft server hosting across Android, desktop, and web.",
            features = ALL_FEATURES_1_0.filter { it.platform.matches(platform) }
        )
    }
}
