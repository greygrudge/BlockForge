package io.github.greygrudge.blockforge.engine

import io.github.greygrudge.blockforge.model.MinecraftServer
import io.github.greygrudge.blockforge.model.ProxyServerConfig
import io.github.greygrudge.blockforge.repository.ServerRepository
import java.io.File

/**
 * Android wrapper around shared [ProxyConfigWriter] with backend loopback toggling.
 */
object ProxyNetworkManager {

    fun sanitizeAlias(raw: String): String = ProxyConfigWriter.sanitizeAlias(raw)

    fun applyProxyConfig(
        proxyServer: MinecraftServer,
        proxyDir: File,
        allServers: List<MinecraftServer>
    ): ProxyServerConfig = ProxyConfigWriter.generateProxyConfigs(
        proxyServer = proxyServer,
        config = proxyServer.proxyConfig,
        proxyDir = proxyDir,
        allServers = allServers
    )

    suspend fun setBackendLoopbackMode(
        serverRepository: ServerRepository,
        serverId: String,
        loopbackOnly: Boolean
    ) {
        val props = serverRepository.loadServerProperties(serverId)
        val updated = props.copy(
            serverIp = if (loopbackOnly) "127.0.0.1" else "",
            onlineMode = !loopbackOnly
        )
        serverRepository.saveServerProperties(serverId, updated)
    }
}
