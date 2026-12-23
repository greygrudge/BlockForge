package io.github.greygrudge.blockforge.net.portforward

import android.content.Context
import android.net.ConnectivityManager
import android.util.Log
import io.github.greygrudge.blockforge.model.MinecraftServer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface
import java.util.concurrent.ConcurrentHashMap

class PortForwardManager private constructor(
    private val context: Context
) {
    companion object {
        private const val TAG = "PortForwardManager"

        @android.annotation.SuppressLint("StaticFieldLeak")
        @Volatile
        private var INSTANCE: PortForwardManager? = null

        fun getInstance(context: Context): PortForwardManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: PortForwardManager(context.applicationContext).also { INSTANCE = it }
            }
        }
    }

    private data class NatPmpMapping(
        val gatewayIp: InetAddress,
        val port: Int,
        val protocol: PortForwardProtocol
    )

    private val exceptionHandler = kotlinx.coroutines.CoroutineExceptionHandler { _, throwable ->
        Log.e(TAG, "Unhandled coroutine error in PortForwardManager", throwable)
    }
    private val scope = CoroutineScope(Dispatchers.IO + kotlinx.coroutines.SupervisorJob() + exceptionHandler)
    private val upnpClient = UpnpClient()
    private val natPmpClient = NatPmpClient()

    private val activeUpnpGateways = ConcurrentHashMap<String, UpnpGateway>()
    private val activeNatPmpMappings = ConcurrentHashMap<String, NatPmpMapping>()
    private val activeMappedServers = ConcurrentHashMap<String, MinecraftServer>()
    private val activeCustomMappings = ConcurrentHashMap<String, Pair<Int, PortForwardProtocol>>()

    private val _states = MutableStateFlow<Map<String, PortForwardState>>(emptyMap())
    val states: StateFlow<Map<String, PortForwardState>> = _states.asStateFlow()

    fun getState(serverId: String): PortForwardState {
        return _states.value[serverId] ?: PortForwardState.Idle
    }

    fun forwardPortAsync(server: MinecraftServer, onComplete: ((PortForwardState) -> Unit)? = null) {
        val serverId = server.id
        updateState(serverId, PortForwardState.Discovering("Discovering router gateway..."))
        scope.launch {
            val state = forwardPortInternal(server)
            updateState(serverId, state)
            onComplete?.invoke(state)
        }
    }

    suspend fun forwardPort(server: MinecraftServer): PortForwardState {
        val serverId = server.id
        updateState(serverId, PortForwardState.Discovering("Discovering router gateway..."))
        val state = forwardPortInternal(server)
        updateState(serverId, state)
        return state
    }

    suspend fun forwardCustomPort(
        mappingId: String,
        port: Int,
        description: String,
        protocolConfig: PortForwardProtocol = PortForwardProtocol.TCP,
        leaseDurationSeconds: Int = 0
    ): PortForwardState {
        updateState(mappingId, PortForwardState.Discovering("Discovering router gateway..."))
        val state = forwardCustomPortInternal(mappingId, port, description, protocolConfig, leaseDurationSeconds)
        updateState(mappingId, state)
        return state
    }

    private suspend fun forwardPortInternal(server: MinecraftServer): PortForwardState {
        val state = forwardCustomPortInternal(
            mappingId = server.id,
            port = server.port,
            description = "BlockForge-${server.name}",
            protocolConfig = server.portForwardConfig.protocol,
            leaseDurationSeconds = server.portForwardConfig.leaseDurationSeconds
        )
        if (state is PortForwardState.Mapped) {
            activeMappedServers[server.id] = server
        }
        return state
    }

    private suspend fun forwardCustomPortInternal(
        mappingId: String,
        port: Int,
        description: String,
        protocolConfig: PortForwardProtocol,
        leaseDurationSeconds: Int
    ): PortForwardState {
        val localIp = getLocalWifiIpAddress()
        if (localIp == null) {
            val err = "Device is not connected to a local Wi-Fi network."
            Log.w(TAG, err)
            return PortForwardState.Failed(err)
        }

        val protocols = when (protocolConfig) {
            PortForwardProtocol.TCP -> listOf("TCP")
            PortForwardProtocol.UDP -> listOf("UDP")
            PortForwardProtocol.BOTH -> listOf("TCP", "UDP")
        }

        // Try UPnP Discovery
        Log.i(TAG, "Attempting UPnP discovery for $description ($localIp:$port)...")
        val gateway = upnpClient.discoverGateway()
        if (gateway != null) {
            activeUpnpGateways[mappingId] = gateway
            val externalIp = upnpClient.getExternalIp(gateway)
            if (externalIp != null) {
                var allSucceeded = true
                for (proto in protocols) {
                    val ok = upnpClient.addPortMapping(
                        gateway = gateway,
                        externalPort = port,
                        internalPort = port,
                        internalIp = localIp,
                        protocol = proto,
                        description = description,
                        leaseDurationSeconds = leaseDurationSeconds
                    )
                    if (!ok) allSucceeded = false
                }

                if (allSucceeded) {
                    activeCustomMappings[mappingId] = Pair(port, protocolConfig)
                    Log.i(TAG, "UPnP port forward success: $externalIp:$port -> $localIp:$port")
                    return PortForwardState.Mapped(
                        externalIp = externalIp,
                        externalPort = port,
                        internalIp = localIp,
                        internalPort = port,
                        protocol = protocolConfig,
                        gatewayName = gateway.friendlyName
                    )
                }
            }
        }

        // Try NAT-PMP Fallback
        val gatewayIp = getDefaultGatewayIp()
        if (gatewayIp != null) {
            Log.i(TAG, "Attempting NAT-PMP discovery on gateway $gatewayIp...")
            val externalIp = natPmpClient.getExternalIp(gatewayIp)
            if (externalIp != null) {
                var mappedExternalPort: Int? = null
                for (proto in protocols) {
                    val isUdp = proto == "UDP"
                    val resPort = natPmpClient.mapPort(
                        gatewayIp = gatewayIp,
                        internalPort = port,
                        externalPort = port,
                        isUdp = isUdp,
                        lifetimeSeconds = 7200
                    )
                    if (resPort != null) mappedExternalPort = resPort
                }

                if (mappedExternalPort != null) {
                    activeCustomMappings[mappingId] = Pair(port, protocolConfig)
                    activeNatPmpMappings[mappingId] = NatPmpMapping(gatewayIp, mappedExternalPort, protocolConfig)
                    return PortForwardState.Mapped(
                        externalIp = externalIp,
                        externalPort = mappedExternalPort,
                        internalIp = localIp,
                        internalPort = port,
                        protocol = protocolConfig,
                        gatewayName = "NAT-PMP Gateway"
                    )
                }
            }
        }

        return PortForwardState.Failed("No UPnP or NAT-PMP response from home router. Please verify UPnP is enabled in your router settings.")
    }

    fun releasePort(serverId: String) {
        val server = activeMappedServers.remove(serverId)
        val custom = activeCustomMappings.remove(serverId)
        val gateway = activeUpnpGateways.remove(serverId)
        val natPmp = activeNatPmpMappings.remove(serverId)

        if (gateway != null || natPmp != null) {
            scope.launch {
                val (port, protocol) = when {
                    server != null -> Pair(server.port, server.portForwardConfig.protocol)
                    custom != null -> custom
                    natPmp != null -> Pair(natPmp.port, natPmp.protocol)
                    else -> Pair(-1, PortForwardProtocol.TCP)
                }
                if (port > 0) {
                    val protocols = when (protocol) {
                        PortForwardProtocol.TCP -> listOf("TCP")
                        PortForwardProtocol.UDP -> listOf("UDP")
                        PortForwardProtocol.BOTH -> listOf("TCP", "UDP")
                    }
                    if (gateway != null) {
                        for (proto in protocols) {
                            upnpClient.deletePortMapping(gateway, port, proto)
                        }
                    }
                    if (natPmp != null) {
                        for (proto in protocols) {
                            natPmpClient.mapPort(
                                gatewayIp = natPmp.gatewayIp,
                                internalPort = natPmp.port,
                                externalPort = natPmp.port,
                                isUdp = proto == "UDP",
                                lifetimeSeconds = 0
                            )
                        }
                    }
                }
            }
        }

        updateState(serverId, PortForwardState.Idle)
    }

    private fun updateState(serverId: String, state: PortForwardState) {
        val map = _states.value.toMutableMap()
        map[serverId] = state
        _states.value = map
    }

    fun getLocalWifiIpAddress(): String? {
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return null
            for (intf in interfaces) {
                if (intf.isLoopback || !intf.isUp) continue
                // Prefer wlan0 or Wi-Fi interfaces
                val isWifi = intf.name.startsWith("wlan", ignoreCase = true) || intf.name.startsWith("eth", ignoreCase = true)
                for (addr in intf.inetAddresses) {
                    if (!addr.isLoopbackAddress && addr is Inet4Address) {
                        if (isWifi) return addr.hostAddress
                    }
                }
            }

            // Fallback: any non-loopback IPv4
            for (intf in NetworkInterface.getNetworkInterfaces()) {
                if (intf.isLoopback || !intf.isUp) continue
                for (addr in intf.inetAddresses) {
                    if (!addr.isLoopbackAddress && addr is Inet4Address) {
                        return addr.hostAddress
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error resolving local IP: ${e.message}")
        }
        return null
    }

    private fun getDefaultGatewayIp(): InetAddress? {
        try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return null
            val activeNetwork = cm.activeNetwork ?: return null
            val linkProps = cm.getLinkProperties(activeNetwork) ?: return null

            for (route in linkProps.routes) {
                if (route.isDefaultRoute && route.gateway is Inet4Address) {
                    return route.gateway
                }
            }
        } catch (e: Exception) {
            Log.d(TAG, "Could not determine default gateway: ${e.message}")
        }
        return null
    }
}

