package io.github.greygrudge.blockforge.model

/**
 * Target platform filter for changelog highlights and software credits.
 */
enum class ChangelogPlatform {
    ALL,
    ANDROID,
    LINUX,
    MACOS,
    WINDOWS;

    val isDesktop: Boolean
        get() = this == LINUX || this == MACOS || this == WINDOWS

    fun matches(target: ChangelogPlatform): Boolean {
        return this == ALL || target == ALL || this == target
    }
}

data class PlatformChangelogHighlight(
    val text: String,
    val platform: ChangelogPlatform = ChangelogPlatform.ALL
)

data class PlatformReleaseChangelog(
    val version: String,
    val date: String,
    val initialExpanded: Boolean = false,
    val highlights: List<PlatformChangelogHighlight>
)

data class FilteredReleaseChangelog(
    val version: String,
    val date: String,
    val initialExpanded: Boolean = false,
    val highlights: List<String>
)

enum class SharedCreditCategory(val label: String) {
    ALL("All"),
    SERVERS("Server Software"),
    SYSTEM("Runtime & System"),
    TUNNELING("Tunneling"),
    LIBRARIES("APIs & Libraries")
}

data class SharedSoftwareCredit(
    val name: String,
    val category: SharedCreditCategory,
    val description: String,
    val url: String,
    val license: String,
    val tag: String,
    val platform: ChangelogPlatform = ChangelogPlatform.ALL
)

data class SharedSupporter(
    val name: String,
    val tier: String
)

/**
 * Single source of truth for BlockForge version numbers, platform-filtered changelogs,
 * open-source software credits, and project supporters across Android, Desktop, and Web UI.
 */
object BlockForgeAboutData {
    /**
     * Unified release version shared across Android, Desktop, and Web Remote Admin.
     * Always kept in lockstep with `versionName` in `app/build.gradle.kts`.
     */
    const val APP_VERSION = "1.0.0"
    const val VERSION_CODE = 1

    const val WEBSITE_URL = "https://github.com/greygrudge/BlockForge"
    const val GITHUB_REPO_URL = "https://github.com/greygrudge/BlockForge"
    const val GITHUB_ISSUES_URL = "https://github.com/greygrudge/BlockForge/issues"
    const val GITHUB_RELEASES_URL = "https://github.com/greygrudge/BlockForge/releases"
    const val DISCORD_URL = "https://github.com/greygrudge/BlockForge"
    const val PATREON_URL = ""
    const val BUYMEACOFFEE_URL = ""
    const val PRIVACY_URL = "https://github.com/greygrudge/BlockForge#privacy"
    const val LICENSE_NAME = "GNU General Public License v3.0 (GPL-3.0)"

    val SUPPORTERS: List<SharedSupporter> = emptyList()

    val SOFTWARE_CREDITS: List<SharedSoftwareCredit> = listOf(
        SharedSoftwareCredit(
            name = "MineServe (Upstream)",
            category = SharedCreditCategory.SYSTEM,
            description = "Original GPL-3.0 cross-platform Minecraft server manager created by Zachary Powell (devwithzachary) on which BlockForge is based.",
            url = "https://github.com/devwithzachary/MineServe",
            license = "GPL-3.0",
            tag = "Upstream Project"
        ),
        SharedSoftwareCredit(
            name = "PaperMC",
            category = SharedCreditCategory.SERVERS,
            description = "High-performance, secure Minecraft server engine designed for speed and extensive plugin API support.",
            url = "https://papermc.io",
            license = "GPL-3.0",
            tag = "Core Engine"
        ),
        SharedSoftwareCredit(
            name = "PurpurMC",
            category = SharedCreditCategory.SERVERS,
            description = "Drop-in replacement for Paper with extensive gameplay customization and performance optimizations.",
            url = "https://purpurmc.org",
            license = "MIT",
            tag = "Configurable"
        ),
        SharedSoftwareCredit(
            name = "Folia",
            category = SharedCreditCategory.SERVERS,
            description = "Regionized multithreading Minecraft server software by the PaperMC team for high player counts.",
            url = "https://papermc.io/software/folia",
            license = "GPL-3.0",
            tag = "Multithreaded"
        ),
        SharedSoftwareCredit(
            name = "Mojang Vanilla Server",
            category = SharedCreditCategory.SERVERS,
            description = "Official standalone Minecraft server software developed by Mojang Studios / Microsoft.",
            url = "https://www.minecraft.net",
            license = "Proprietary",
            tag = "Official"
        ),
        SharedSoftwareCredit(
            name = "FabricMC",
            category = SharedCreditCategory.SERVERS,
            description = "Lightweight, modular modding toolchain and server environment for fast snapshots and releases.",
            url = "https://fabricmc.net",
            license = "Apache-2.0",
            tag = "Modular Modding"
        ),
        SharedSoftwareCredit(
            name = "NeoForged",
            category = SharedCreditCategory.SERVERS,
            description = "Community-driven, modern modding API and server platform for modern Minecraft editions.",
            url = "https://neoforged.net",
            license = "LGPL-2.1",
            tag = "Modding Platform"
        ),
        SharedSoftwareCredit(
            name = "Minecraft Forge",
            category = SharedCreditCategory.SERVERS,
            description = "Classic modding API and server loader supporting historical and modern Minecraft mod ecosystems.",
            url = "https://files.minecraftforge.net",
            license = "LGPL-2.1",
            tag = "Legacy & Modern Mods"
        ),
        SharedSoftwareCredit(
            name = "Velocity & BungeeCord",
            category = SharedCreditCategory.SERVERS,
            description = "High-performance Minecraft proxy servers for linking multiple servers into a single network.",
            url = "https://papermc.io/software/velocity",
            license = "GPL-3.0 / BSD-3-Clause",
            tag = "Proxy Network"
        ),
        SharedSoftwareCredit(
            name = "GeyserMC & Floodgate",
            category = SharedCreditCategory.SERVERS,
            description = "Protocol translation proxy that lets Bedrock Edition players join Java Edition servers.",
            url = "https://geysermc.org",
            license = "MIT",
            tag = "Cross-Play"
        ),
        SharedSoftwareCredit(
            name = "Squaremap",
            category = SharedCreditCategory.SERVERS,
            description = "Lightweight 2D live web map for Minecraft servers with live player tracking and low resource usage.",
            url = "https://github.com/jpenilla/squaremap",
            license = "MIT",
            tag = "Live Web Map"
        ),
        SharedSoftwareCredit(
            name = "Adoptium Temurin OpenJDK",
            category = SharedCreditCategory.SYSTEM,
            description = "Open-source, TCK-certified OpenJDK 8, 17, 21, and 25 runtime binaries built by the Eclipse Adoptium Working Group.",
            url = "https://adoptium.net",
            license = "GPL-2.0-with-classpath-exception",
            tag = "Java Runtime"
        ),
        SharedSoftwareCredit(
            name = "Ubuntu Rootfs",
            category = SharedCreditCategory.SYSTEM,
            description = "Official Ubuntu base root filesystem providing the isolated Linux user-space container and APT package ecosystem.",
            url = "https://ubuntu.com",
            license = "Canonical",
            tag = "Linux Environment",
            platform = ChangelogPlatform.ANDROID
        ),
        SharedSoftwareCredit(
            name = "LinuxOnAndroid Project",
            category = SharedCreditCategory.SYSTEM,
            description = "PRoot virtualization engine, terminal emulator architecture, and Android compatibility foundation.",
            url = "https://github.com/devwithzachary/LinuxOnAndroid",
            license = "GPL-3.0",
            tag = "Virtualization Runtime",
            platform = ChangelogPlatform.ANDROID
        ),
        SharedSoftwareCredit(
            name = "PRoot",
            category = SharedCreditCategory.SYSTEM,
            description = "User-space implementation of chroot, mount --bind, and binfmt_misc without requiring root privileges.",
            url = "https://proot-me.github.io",
            license = "GPL-2.0",
            tag = "Rootless Sandbox",
            platform = ChangelogPlatform.ANDROID
        ),
        SharedSoftwareCredit(
            name = "bore (bore.pub)",
            category = SharedCreditCategory.TUNNELING,
            description = "Modern, simple TCP tunnel that exposes local Minecraft server ports to the Internet with zero configuration.",
            url = "https://github.com/ekzhang/bore",
            license = "MIT",
            tag = "TCP Tunnel"
        ),
        SharedSoftwareCredit(
            name = "Playit.gg",
            category = SharedCreditCategory.TUNNELING,
            description = "Global tunneling proxy network enabling persistent subdomains and zero-port-forwarding multiplayer.",
            url = "https://playit.gg",
            license = "MIT / AGPL-3.0",
            tag = "Global Proxy"
        ),
        SharedSoftwareCredit(
            name = "Modrinth",
            category = SharedCreditCategory.LIBRARIES,
            description = "Open-source community platform and public REST API for discovering and downloading Minecraft plugins and mods.",
            url = "https://modrinth.com",
            license = "AGPL-3.0",
            tag = "Plugin Directory"
        ),
        SharedSoftwareCredit(
            name = "Jetpack Compose & Compose Multiplatform",
            category = SharedCreditCategory.LIBRARIES,
            description = "Declarative UI framework by Google and JetBrains powering BlockForge on Android and Desktop.",
            url = "https://www.jetbrains.com/compose-multiplatform/",
            license = "Apache-2.0",
            tag = "UI Framework"
        ),
        SharedSoftwareCredit(
            name = "OkHttp",
            category = SharedCreditCategory.LIBRARIES,
            description = "HTTP and HTTP/2 client for Android and Java applications by Square.",
            url = "https://square.github.io/okhttp",
            license = "Apache-2.0",
            tag = "Networking"
        ),
        SharedSoftwareCredit(
            name = "Coil Compose",
            category = SharedCreditCategory.LIBRARIES,
            description = "Fast, lightweight image loading library for Android and Jetpack Compose.",
            url = "https://coil-kt.github.io/coil",
            license = "Apache-2.0",
            tag = "Image Loading",
            platform = ChangelogPlatform.ANDROID
        ),
        SharedSoftwareCredit(
            name = "KotlinX Coroutines & Serialization",
            category = SharedCreditCategory.LIBRARIES,
            description = "Asynchronous concurrency libraries and multiplatform JSON serialization for Kotlin by JetBrains.",
            url = "https://github.com/Kotlin",
            license = "Apache-2.0",
            tag = "Kotlin Ecosystem"
        )
    )

    val FULL_CHANGELOG_HISTORY: List<PlatformReleaseChangelog> = listOf(
        PlatformReleaseChangelog(
            version = "v1.0.0",
            date = "December 20, 2026",
            initialExpanded = true,
            highlights = listOf(
                PlatformChangelogHighlight(
                    text = "Rebranded from upstream MineServe (GPL-3.0) to BlockForge under io.github.greygrudge.blockforge with full upstream attribution in Credits and NOTICE.",
                    platform = ChangelogPlatform.ALL
                ),
                PlatformChangelogHighlight(
                    text = "Removed proprietary cloud services, closed-source billing, and store-specific publisher pipelines. Bore, Custom Bore, Playit.gg, UPnP/NAT-PMP, WebDAV, and Android SAF remain free and open-source.",
                    platform = ChangelogPlatform.ALL
                ),
                PlatformChangelogHighlight(
                    text = "Refreshed brand identity with a new forged slate-and-amber anvil icon set and Material Design 3 palette across Android, desktop, installers, and Web Admin.",
                    platform = ChangelogPlatform.ALL
                ),
                PlatformChangelogHighlight(
                    text = "Added one-time automatic desktop data directory migration from existing MineServe installations to BlockForge while safely ignoring legacy cloud credentials.",
                    platform = ChangelogPlatform.ALL
                ),
                PlatformChangelogHighlight(
                    text = "Audited codebase and tests, resolved compiler deprecations, tightened JSON deserialization compatibility, and added a complete open-source documentation kit.",
                    platform = ChangelogPlatform.ALL
                )
            )
        ),
        PlatformReleaseChangelog(
            version = "Upstream Lineage (MineServe v2.0.2)",
            date = "December 15, 2026",
            initialExpanded = false,
            highlights = listOf(
                PlatformChangelogHighlight(
                    text = "BlockForge v1.0.0 is forked from upstream MineServe v2.0.2 (GPL-3.0) by Zachary Powell (devwithzachary).",
                    platform = ChangelogPlatform.ALL
                ),
                PlatformChangelogHighlight(
                    text = "Core capabilities inherited from upstream include rootless Android PRoot hosting, desktop GUI and Web-Only modes, Web Admin, Bore/Playit.gg/UPnP tunneling, Modrinth browser, live console, backups, and automated task scheduling.",
                    platform = ChangelogPlatform.ALL
                )
            )
        )
    )

    fun getChangelogForPlatform(platform: ChangelogPlatform): List<FilteredReleaseChangelog> {
        return FULL_CHANGELOG_HISTORY.mapNotNull { release ->
            val matching = release.highlights
                .filter { it.platform.matches(platform) }
                .map { it.text }
            if (matching.isEmpty()) {
                null
            } else {
                FilteredReleaseChangelog(
                    version = release.version,
                    date = release.date,
                    initialExpanded = release.initialExpanded,
                    highlights = matching
                )
            }
        }
    }

    fun getCreditsForPlatform(
        platform: ChangelogPlatform,
        category: SharedCreditCategory = SharedCreditCategory.ALL
    ): List<SharedSoftwareCredit> {
        return SOFTWARE_CREDITS.filter { credit ->
            credit.platform.matches(platform) &&
                (category == SharedCreditCategory.ALL || credit.category == category)
        }
    }
}
