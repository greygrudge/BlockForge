package io.github.greygrudge.blockforge.net.tunnel

import io.github.greygrudge.blockforge.model.MinecraftServer
import io.github.greygrudge.blockforge.model.ServerType
import java.io.File

object BedrockPortResolver {
    private val GEYSER_CONFIG_PATHS = listOf(
        "plugins/Geyser-Spigot/config.yml",
        "plugins/Geyser-Velocity/config.yml",
        "plugins/Geyser-BungeeCord/config.yml",
        "config/Geyser-Fabric/config.yml",
        "config/Geyser-NeoForge/config.yml"
    )

    fun hasBedrockSupport(server: MinecraftServer, serverDir: File?): Boolean {
        if (server.type == ServerType.BEDROCK_BDS || server.type == ServerType.BEDROCK_GEYSER) {
            return true
        }
        if (serverDir == null || !serverDir.isDirectory) return false
        if (GEYSER_CONFIG_PATHS.any { File(serverDir, it).isFile }) return true

        val addonDirs = listOf(File(serverDir, "plugins"), File(serverDir, "mods"))
        return addonDirs.any { dir ->
            dir.isDirectory && (dir.listFiles()?.any { file ->
                file.isFile &&
                    !file.name.endsWith(".disabled", ignoreCase = true) &&
                    file.name.endsWith(".jar", ignoreCase = true) &&
                    file.name.contains("geyser", ignoreCase = true)
            } == true)
        }
    }

    fun resolveLocalBedrockPort(server: MinecraftServer, serverDir: File?): Int {
        if (server.type == ServerType.BEDROCK_BDS) return server.port
        if (!hasBedrockSupport(server, serverDir)) return 0
        if (serverDir == null) return 19132

        val geyserConfig = GEYSER_CONFIG_PATHS
            .map { File(serverDir, it) }
            .firstOrNull { it.isFile }
            ?: return 19132

        var inBedrockBlock = false
        var cloneRemote = false
        var configuredPort: Int? = null
        runCatching {
            geyserConfig.forEachLine { rawLine ->
                val line = rawLine.substringBefore('#')
                val trimmed = line.trim()
                if (trimmed.isEmpty()) return@forEachLine
                val indent = line.indexOfFirst { !it.isWhitespace() }.coerceAtLeast(0)
                if (indent == 0 && trimmed.endsWith(":")) {
                    inBedrockBlock = trimmed == "bedrock:"
                    return@forEachLine
                }
                if (!inBedrockBlock) return@forEachLine
                if (trimmed.startsWith("clone-remote-port:")) {
                    cloneRemote = trimmed.substringAfter(":").trim().equals("true", ignoreCase = true)
                } else if (trimmed.startsWith("port:")) {
                    configuredPort = trimmed.substringAfter(":").trim().toIntOrNull()?.takeIf { it in 1..65535 }
                }
            }
        }
        return if (cloneRemote) server.port else (configuredPort ?: 19132)
    }
}
