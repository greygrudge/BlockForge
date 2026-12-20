package io.github.greygrudge.blockforge.admin.web

import android.content.Context
import io.github.greygrudge.blockforge.engine.ProxyNetworkManager
import io.github.greygrudge.blockforge.engine.ServerProcessManager
import io.github.greygrudge.blockforge.model.DiscordWebhookConfig
import io.github.greygrudge.blockforge.net.discord.DiscordWebhookClient
import io.github.greygrudge.blockforge.model.ProxyRoute
import io.github.greygrudge.blockforge.model.ServerType
import io.github.greygrudge.blockforge.model.TunnelProvider
import io.github.greygrudge.blockforge.net.http.WebAdminPayloadBuilders
import io.github.greygrudge.blockforge.net.http.WebSharePublicInfo
import io.github.greygrudge.blockforge.net.portforward.PortForwardManager
import io.github.greygrudge.blockforge.net.portforward.PortForwardProtocol
import io.github.greygrudge.blockforge.net.portforward.PortForwardState
import io.github.greygrudge.blockforge.net.tunnel.BedrockPortResolver
import io.github.greygrudge.blockforge.repository.ServerRepository
import io.github.greygrudge.blockforge.tunnel.TunnelManager
import io.github.greygrudge.blockforge.tunnel.TunnelState
import org.json.JSONArray
import org.json.JSONObject


internal class WebAdminNetworkHandlers(
    private val context: Context,
    private val webAdminPort: Int,
    private val serverRepository: ServerRepository,
    private val processManager: ServerProcessManager,
    private val tunnelManager: TunnelManager,
    private val portForwardManager: PortForwardManager
) {
    fun handleGetNetwork(serverId: String): WebApiResult {
        val server = serverRepository.getServer(serverId) ?: return webApiNotFound("Server not found")
        val tCfg = server.tunnelConfig
        val tState = tunnelManager.getTunnelState(serverId)
        val pfCfg = server.portForwardConfig
        val pfState = portForwardManager.getState(serverId)

        val tStateObj = when (tState) {
            is TunnelState.Disconnected -> JSONObject().put("status", "disconnected")
            is TunnelState.Connecting -> JSONObject()
                .put("status", "connecting")
                .put("message", tState.message)
                .put("claimUrl", tState.claimUrl ?: "")
            is TunnelState.Connected -> JSONObject()
                .put("status", "connected")
                .put("fullAddress", tState.fullAddress)
                .put("publicHost", tState.publicHost)
                .put("publicPort", tState.publicPort)
            is TunnelState.Error -> JSONObject()
                .put("status", "error")
                .put("errorMessage", tState.errorMessage)
        }

        val pfStateObj = when (pfState) {
            is PortForwardState.Idle -> JSONObject().put("status", "idle")
            is PortForwardState.Discovering -> JSONObject().put("status", "discovering").put("message", pfState.message)
            is PortForwardState.Mapped -> JSONObject()
                .put("status", "mapped")
                .put("directAddress", pfState.directAddress)
                .put("externalIp", pfState.externalIp)
                .put("externalPort", pfState.externalPort)
                .put("gatewayName", pfState.gatewayName)
            is PortForwardState.Failed -> JSONObject().put("status", "failed").put("reason", pfState.reason)
        }

        return webApiOk(
            JSONObject()
                .put("localIp", portForwardManager.getLocalWifiIpAddress() ?: "")
                .put("tunnelConfig", JSONObject()
                    .put("provider", tCfg.provider.name)
                    .put("autoStart", tCfg.autoStart)
                    .put("customRelayHost", tCfg.customRelayHost)
                    .put("customRelayPort", tCfg.customRelayPort)
                    .put("playitSecretSet", tCfg.playitSecret.isNotBlank()))
                .put("tunnelState", tStateObj)
                .put("portForwardConfig", JSONObject()
                    .put("autoForward", pfCfg.autoForward)
                    .put("protocol", pfCfg.protocol.name)
                    .put("leaseDurationSeconds", pfCfg.leaseDurationSeconds))
                .put("portForwardState", pfStateObj)
        )
    }

    fun handleGetShareInfo(serverId: String): WebApiResult {
        val server = serverRepository.getServer(serverId) ?: return webApiNotFound("Server not found")
        val localIp = portForwardManager.getLocalWifiIpAddress().orEmpty()
        val providerLabel = server.tunnelConfig.provider.shortLabel
        val tState = tunnelManager.getTunnelState(serverId)
        val pfState = portForwardManager.getState(serverId)
        val isCrossPlay = server.type == ServerType.BEDROCK_GEYSER
        val localBedrockPort = BedrockPortResolver.resolveLocalBedrockPort(
            server,
            serverRepository.getServerDirectory(server.id)
        )
        val supportsBedrock = server.type == ServerType.BEDROCK_BDS || isCrossPlay || localBedrockPort > 0
        val publicInfo = when {
            tState is TunnelState.Connected -> {
                WebSharePublicInfo(
                    available = true,
                    status = "connected",
                    method = providerLabel,
                    host = tState.publicHost,
                    port = tState.publicPort,
                    address = tState.fullAddress,
                    bedrockPort = when {
                        !supportsBedrock -> 0
                        tState.bedrockPort != null -> tState.bedrockPort
                        else -> tState.publicPort
                    },
                    bedrockAvailable = supportsBedrock
                )
            }
            pfState is PortForwardState.Mapped -> WebSharePublicInfo(
                available = true,
                status = "mapped",
                method = "UPnP / NAT-PMP",
                host = pfState.externalIp,
                port = pfState.externalPort,
                address = pfState.directAddress,
                bedrockPort = if (supportsBedrock) pfState.externalPort else 0,
                bedrockAvailable = supportsBedrock
            )
            else -> WebSharePublicInfo(
                available = false,
                status = when (tState) {
                    is TunnelState.Connecting -> "connecting"
                    is TunnelState.Error -> "error"
                    else -> "disconnected"
                },
                method = providerLabel,
                claimUrl = (tState as? TunnelState.Connecting)?.claimUrl.orEmpty(),
                message = when (tState) {
                    is TunnelState.Connecting -> tState.message
                    is TunnelState.Error -> tState.errorMessage
                    else -> "Public Online Link is currently offline. Start a tunnel in Network & Public Access."
                }
            )
        }
        val payload = WebAdminPayloadBuilders.buildServerShareJson(server, localIp, publicInfo, localBedrockPort)
        return webApiOk(JSONObject(payload))
    }

    suspend fun handleTunnelAction(serverId: String, body: String): WebApiResult {
        val server = serverRepository.getServer(serverId) ?: return webApiNotFound("Server not found")
        val json = parseWebJsonObject(body)
        val action = json.optString("action", "save").lowercase()

        val provider = runCatching { TunnelProvider.valueOf(json.optString("provider", server.tunnelConfig.provider.name)) }
            .getOrDefault(server.tunnelConfig.provider)
        val updatedTunnelCfg = server.tunnelConfig.copy(
            provider = provider,
            autoStart = json.optBoolean("autoStart", server.tunnelConfig.autoStart),
            customRelayHost = json.optString("customRelayHost", server.tunnelConfig.customRelayHost).trim().ifBlank { "bore.pub" },
            customRelayPort = json.optInt("customRelayPort", server.tunnelConfig.customRelayPort).coerceIn(1, 65535),
            playitSecret = json.optString("playitSecret", "").takeIf { it.isNotBlank() } ?: server.tunnelConfig.playitSecret
        )
        val updatedServer = server.copy(tunnelConfig = updatedTunnelCfg)
        serverRepository.updateServer(updatedServer)

        when (action) {
            "start" -> tunnelManager.startTunnel(updatedServer)
            "stop" -> tunnelManager.stopTunnel(serverId)
        }
        return webApiOk(JSONObject().put("success", true))
    }

    suspend fun handlePortForwardAction(serverId: String, body: String): WebApiResult {
        val server = serverRepository.getServer(serverId) ?: return webApiNotFound("Server not found")
        val json = parseWebJsonObject(body)
        val action = json.optString("action", "save").lowercase()

        val protocol = runCatching { PortForwardProtocol.valueOf(json.optString("protocol", server.portForwardConfig.protocol.name)) }
            .getOrDefault(server.portForwardConfig.protocol)
        val updatedPfCfg = server.portForwardConfig.copy(
            autoForward = json.optBoolean("autoForward", server.portForwardConfig.autoForward),
            protocol = protocol,
            leaseDurationSeconds = json.optInt("leaseDurationSeconds", server.portForwardConfig.leaseDurationSeconds).coerceAtLeast(0)
        )
        val updatedServer = server.copy(portForwardConfig = updatedPfCfg)
        serverRepository.updateServer(updatedServer)

        when (action) {
            "start" -> portForwardManager.forwardPortAsync(updatedServer)
            "stop" -> portForwardManager.releasePort(serverId)
        }
        return webApiOk(JSONObject().put("success", true))
    }

    // --- Backups ---


    fun handleGetDiscord(serverId: String): WebApiResult {
        val server = serverRepository.getServer(serverId) ?: return webApiNotFound("Server not found")
        val cfg = server.discordWebhookConfig
        return webApiOk(
            JSONObject()
                .put("enabled", cfg.enabled)
                .put("webhookUrl", cfg.webhookUrl)
                .put("notifyServerStart", cfg.notifyServerStart)
                .put("notifyServerStop", cfg.notifyServerStop)
                .put("notifyServerCrash", cfg.notifyServerCrash)
                .put("notifyPlayerJoin", cfg.notifyPlayerJoin)
                .put("notifyPlayerLeave", cfg.notifyPlayerLeave)
                .put("notifyBackupComplete", cfg.notifyBackupComplete)
                .put("includePlayerSkins", cfg.includePlayerSkins)
        )
    }

    suspend fun handleSaveDiscord(serverId: String, body: String): WebApiResult {
        val server = serverRepository.getServer(serverId) ?: return webApiNotFound("Server not found")
        val json = parseWebJsonObject(body)
        val updatedCfg = DiscordWebhookConfig(
            enabled = json.optBoolean("enabled", server.discordWebhookConfig.enabled),
            webhookUrl = json.optString("webhookUrl", server.discordWebhookConfig.webhookUrl).trim(),
            notifyServerStart = json.optBoolean("notifyServerStart", server.discordWebhookConfig.notifyServerStart),
            notifyServerStop = json.optBoolean("notifyServerStop", server.discordWebhookConfig.notifyServerStop),
            notifyServerCrash = json.optBoolean("notifyServerCrash", server.discordWebhookConfig.notifyServerCrash),
            notifyPlayerJoin = json.optBoolean("notifyPlayerJoin", server.discordWebhookConfig.notifyPlayerJoin),
            notifyPlayerLeave = json.optBoolean("notifyPlayerLeave", server.discordWebhookConfig.notifyPlayerLeave),
            notifyBackupComplete = json.optBoolean("notifyBackupComplete", server.discordWebhookConfig.notifyBackupComplete),
            includePlayerSkins = json.optBoolean("includePlayerSkins", server.discordWebhookConfig.includePlayerSkins)
        )
        val updatedServer = server.copy(discordWebhookConfig = updatedCfg)
        serverRepository.updateServer(updatedServer)
        processManager.updateSessionServerConfig(updatedServer)
        return webApiOk(JSONObject().put("success", true))
    }

    suspend fun handleTestDiscord(serverId: String, body: String): WebApiResult {
        val server = serverRepository.getServer(serverId) ?: return webApiNotFound("Server not found")
        val url = parseWebJsonObject(body).optString("webhookUrl", server.discordWebhookConfig.webhookUrl).trim()
        val result = DiscordWebhookClient.sendTestMessage(url, server.name)
        return result.fold(
            onSuccess = { webApiOk(JSONObject().put("success", true)) },
            onFailure = { err -> webApiBadRequest(err.message ?: "Failed to send Discord test webhook.") }
        )
    }

    // --- Proxy Network & Loopback ---

    suspend fun handleGetProxy(serverId: String, accessibleServerIds: Set<String>? = null): WebApiResult {
        val server = serverRepository.getServer(serverId) ?: return webApiNotFound("Server not found")
        if (server.type.isProxy) {
            val allServers = serverRepository.servers.value
            val candidates = JSONArray()
            for (b in allServers) {
                if (b.id == server.id || b.type.isProxy) continue
                if (accessibleServerIds != null && !accessibleServerIds.contains(b.id)) continue
                val existing = server.proxyConfig.routes.firstOrNull { it.targetServerId == b.id }
                candidates.put(
                    JSONObject()
                        .put("id", b.id)
                        .put("name", b.name)
                        .put("type", b.type.displayName)
                        .put("port", b.port)
                        .put("linked", existing != null)
                        .put("alias", existing?.alias ?: ProxyNetworkManager.sanitizeAlias(b.name))
                )
            }
            return webApiOk(
                JSONObject()
                    .put("isProxy", true)
                    .put("proxyType", server.type.displayName)
                    .put("onlineMode", server.proxyConfig.onlineMode)
                    .put("candidates", candidates)
            )
        } else {
            val props = serverRepository.loadServerProperties(serverId)
            return webApiOk(
                JSONObject()
                    .put("isProxy", false)
                    .put("loopbackOnly", props.serverIp.trim() == "127.0.0.1")
            )
        }
    }

    suspend fun handleSaveProxy(serverId: String, body: String, accessibleServerIds: Set<String>? = null): WebApiResult {
        val server = serverRepository.getServer(serverId) ?: return webApiNotFound("Server not found")
        val json = parseWebJsonObject(body)
        if (server.type.isProxy) {
            val allServers = serverRepository.servers.value
            val targetIds = json.optJSONArray("linkedServerIds") ?: JSONArray()
            val routes = mutableListOf<ProxyRoute>()
            for (i in 0 until targetIds.length()) {
                val tid = targetIds.optString(i, "")
                if (accessibleServerIds != null && !accessibleServerIds.contains(tid)) {
                    return WebApiResult(403, "Forbidden", JSONObject().put("error", "Access denied to backend server $tid"))
                }
                val backend = allServers.firstOrNull { it.id == tid && !it.type.isProxy } ?: continue
                routes.add(
                    ProxyRoute(
                        alias = ProxyNetworkManager.sanitizeAlias(backend.name),
                        targetServerId = backend.id,
                        host = "127.0.0.1",
                        port = backend.port
                    )
                )
            }
            val onlineMode = json.optBoolean("onlineMode", server.proxyConfig.onlineMode)
            val draft = server.copy(
                proxyConfig = server.proxyConfig.copy(
                    routes = routes,
                    tryOrder = routes.map { it.alias },
                    onlineMode = onlineMode
                )
            )
            val appliedCfg = ProxyNetworkManager.applyProxyConfig(
                proxyServer = draft,
                proxyDir = serverRepository.getServerDirectory(serverId),
                allServers = allServers
            )
            serverRepository.updateServer(draft.copy(proxyConfig = appliedCfg))

            if (json.optBoolean("bindBackendsLoopback", false)) {
                routes.forEach { r ->
                    ProxyNetworkManager.setBackendLoopbackMode(serverRepository, r.targetServerId, true)
                }
            }
            return webApiOk(JSONObject().put("success", true).put("linkedCount", routes.size))
        } else {
            val loopbackOnly = json.optBoolean("loopbackOnly", false)
            ProxyNetworkManager.setBackendLoopbackMode(serverRepository, serverId, loopbackOnly)
            return webApiOk(JSONObject().put("success", true).put("loopbackOnly", loopbackOnly))
        }
    }


}
