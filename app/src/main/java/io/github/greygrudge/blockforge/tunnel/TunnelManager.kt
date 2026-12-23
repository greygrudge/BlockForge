package io.github.greygrudge.blockforge.tunnel

import android.content.Context
import android.util.Log
import io.github.greygrudge.blockforge.engine.PRootEngine
import io.github.greygrudge.blockforge.model.MinecraftServer
import io.github.greygrudge.blockforge.model.ServerType
import io.github.greygrudge.blockforge.model.TunnelProvider
import io.github.greygrudge.blockforge.net.tunnel.BedrockPortResolver
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class TunnelManager private constructor(
    private val context: Context
) {
    companion object {
        private const val TAG = "TunnelManager"

        @android.annotation.SuppressLint("StaticFieldLeak")
        @Volatile
        private var INSTANCE: TunnelManager? = null

        fun getInstance(context: Context): TunnelManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: TunnelManager(context.applicationContext).also { INSTANCE = it }
            }
        }
    }

    private data class TunnelSpec(
        val localPort: Int,
        val provider: TunnelProvider,
        val customRelayHost: String,
        val customRelayPort: Int,
        val playitSecret: String
    )

    private val exceptionHandler = kotlinx.coroutines.CoroutineExceptionHandler { _, throwable ->
        Log.e(TAG, "Unhandled coroutine error in TunnelManager", throwable)
    }
    private val scope = CoroutineScope(Dispatchers.IO + kotlinx.coroutines.SupervisorJob() + exceptionHandler)
    private val activeBoreClients = ConcurrentHashMap<String, BoreTunnelClient>()
    private val activePlayitClients = ConcurrentHashMap<String, PlayitTunnelClient>()
    private val activeTunnelSpecs = ConcurrentHashMap<String, TunnelSpec>()

    private val _tunnelStates = MutableStateFlow<Map<String, TunnelState>>(emptyMap())
    val tunnelStates: StateFlow<Map<String, TunnelState>> = _tunnelStates.asStateFlow()

    fun getTunnelState(serverId: String): TunnelState {
        return _tunnelStates.value[serverId] ?: TunnelState.Disconnected
    }

    fun isTunnelActive(serverId: String): Boolean {
        return getTunnelState(serverId) is TunnelState.Connected
    }

    fun isTunnelActiveOrConnecting(serverId: String): Boolean {
        val state = getTunnelState(serverId)
        return state is TunnelState.Connected || state is TunnelState.Connecting
    }

    fun startTunnel(server: MinecraftServer, forceRestart: Boolean = false) {
        val serverDir = File(PRootEngine(context).serversDir, server.id)
        val bedrockPort = BedrockPortResolver.resolveLocalBedrockPort(server, serverDir)
        startCustomTunnel(
            tunnelId = server.id,
            localPort = server.port,
            config = server.tunnelConfig,
            label = server.name,
            forceRestart = forceRestart,
            serverType = server.type,
            localBedrockPort = bedrockPort
        )
    }

    fun startCustomTunnel(
        tunnelId: String,
        localPort: Int,
        config: io.github.greygrudge.blockforge.model.TunnelConfig,
        label: String = tunnelId,
        forceRestart: Boolean = false,
        serverType: ServerType = ServerType.PAPER,
        localBedrockPort: Int = localPort
    ) {
        val spec = TunnelSpec(
            localPort = localPort,
            provider = config.provider,
            customRelayHost = config.customRelayHost.trim(),
            customRelayPort = config.customRelayPort,
            playitSecret = config.playitSecret
        )
        val currentState = getTunnelState(tunnelId)
        if (!forceRestart &&
            (currentState is TunnelState.Connected || currentState is TunnelState.Connecting) &&
            activeTunnelSpecs[tunnelId] == spec
        ) {
            Log.i(TAG, "Tunnel for $label ($tunnelId) is already ${currentState::class.simpleName} with identical config; skipping reconnect.")
            return
        }

        stopTunnel(tunnelId)
        activeTunnelSpecs[tunnelId] = spec
        Log.i(TAG, "Starting public tunnel for $label ($tunnelId) on port $localPort using ${config.provider}")

        when (config.provider) {
            TunnelProvider.PLAYIT -> {
                lateinit var client: PlayitTunnelClient
                client = PlayitTunnelClient(
                    context = context,
                    localPort = localPort,
                    secret = config.playitSecret,
                    onStateChanged = { newState ->
                        if (activePlayitClients[tunnelId] === client || newState is TunnelState.Disconnected) {
                            updateTunnelState(tunnelId, newState)
                        }
                    }
                )
                activePlayitClients[tunnelId] = client
                client.start(scope)
            }
            TunnelProvider.BORE, TunnelProvider.CUSTOM_BORE -> {
                val relayHost = if (config.provider == TunnelProvider.CUSTOM_BORE && config.customRelayHost.isNotBlank()) {
                    config.customRelayHost.trim()
                } else {
                    "bore.pub"
                }
                val relayPort = if (config.provider == TunnelProvider.CUSTOM_BORE && config.customRelayPort > 0) {
                    config.customRelayPort
                } else {
                    7835
                }

                lateinit var client: BoreTunnelClient
                client = BoreTunnelClient(
                    context = context,
                    relayHost = relayHost,
                    relayPort = relayPort,
                    localPort = localPort,
                    provider = config.provider,
                    onStateChanged = { newState ->
                        if (activeBoreClients[tunnelId] === client || newState is TunnelState.Disconnected) {
                            updateTunnelState(tunnelId, newState)
                        }
                    }
                )
                activeBoreClients[tunnelId] = client
                client.start(scope)
            }
        }
    }

    fun stopTunnel(serverId: String) {
        activeTunnelSpecs.remove(serverId)

        val boreClient = activeBoreClients.remove(serverId)
        boreClient?.stop()

        val playitClient = activePlayitClients.remove(serverId)
        playitClient?.stop()

        updateTunnelState(serverId, TunnelState.Disconnected)
    }

    fun toggleTunnel(server: MinecraftServer) {
        val currentState = getTunnelState(server.id)
        if (currentState is TunnelState.Connected || currentState is TunnelState.Connecting) {
            stopTunnel(server.id)
        } else {
            startTunnel(server)
        }
    }

    fun stopAllTunnels() {
        activeTunnelSpecs.clear()

        for ((_, client) in activeBoreClients) {
            client.stop()
        }
        activeBoreClients.clear()

        for ((_, client) in activePlayitClients) {
            client.stop()
        }
        activePlayitClients.clear()

        _tunnelStates.value = emptyMap()
    }

    private fun updateTunnelState(serverId: String, state: TunnelState) {
        _tunnelStates.value = _tunnelStates.value.toMutableMap().apply {
            this[serverId] = state
        }
    }
}
