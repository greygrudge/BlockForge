package io.github.greygrudge.blockforge.desktop

import io.github.greygrudge.blockforge.engine.ProxyConfigWriter
import io.github.greygrudge.blockforge.model.MinecraftServer
import io.github.greygrudge.blockforge.model.ProxyServerConfig
import java.io.File

/**
 * Desktop wrapper around shared [ProxyConfigWriter] that also updates backend loopback properties.
 */
object DesktopProxyConfigWriter {
    fun sanitizeProxyAlias(raw: String): String = ProxyConfigWriter.sanitizeAlias(raw)

    fun generateProxyConfigs(
        proxyServer: MinecraftServer,
        cfg: ProxyServerConfig,
        proxyDir: File,
        allServers: List<MinecraftServer>
    ): ProxyServerConfig = ProxyConfigWriter.generateProxyConfigs(proxyServer, cfg, proxyDir, allServers)

    fun saveAndApplyProxyConfig(
        proxyServer: MinecraftServer,
        cfg: ProxyServerConfig,
        serverRepository: DesktopServerRepository
    ): ProxyServerConfig {
        val proxyDir = serverRepository.getServerDirectory(proxyServer.id)
        val allServers = serverRepository.servers.value
        val updatedCfg = generateProxyConfigs(proxyServer, cfg, proxyDir, allServers)
        serverRepository.updateServer(proxyServer.copy(proxyConfig = updatedCfg))
        updatedCfg.routes.forEach { route ->
            val backend = serverRepository.getServer(route.targetServerId)
            if (backend != null && !backend.type.isProxy) {
                val props = serverRepository.loadServerProperties(backend.id)
                if (props.serverIp != "127.0.0.1" || props.onlineMode) {
                    serverRepository.saveServerProperties(
                        backend.id,
                        props.copy(serverIp = "127.0.0.1", onlineMode = false)
                    )
                }
            }
        }
        return updatedCfg
    }
}
