package io.github.greygrudge.blockforge.system

import android.content.Context
import io.github.greygrudge.blockforge.engine.JavaRuntimeManager
import io.github.greygrudge.blockforge.engine.PRootEngine
import io.github.greygrudge.blockforge.engine.ServerProcessManager
import io.github.greygrudge.blockforge.model.MinecraftServer
import io.github.greygrudge.blockforge.model.ServerStatus
import io.github.greygrudge.blockforge.repository.ServerRepository
import io.github.greygrudge.blockforge.service.BlockForgeForegroundService
import kotlinx.coroutines.runBlocking

data class PrimaryServerSnapshot(
    val server: MinecraftServer?,
    val status: ServerStatus,
    val onlinePlayers: Int,
    val maxPlayers: Int,
    val ramMb: Int
)

object SystemIntegrationHelper {

    fun getPrimaryServerSnapshot(context: Context): PrimaryServerSnapshot {
        val appCtx = context.applicationContext
        val pRoot = PRootEngine(appCtx)
        val javaMgr = JavaRuntimeManager(appCtx, pRoot)
        val processManager = ServerProcessManager.getInstance(appCtx, pRoot, javaMgr)
        val repo = ServerRepository(appCtx, pRoot)
        val servers = runBlocking { repo.loadServers() }

        val statuses = processManager.serverStatuses.value
        val metricsMap = processManager.serverMetrics.value

        val primary = servers.firstOrNull { s ->
            val st = statuses[s.id] ?: ServerStatus.STOPPED
            st == ServerStatus.RUNNING || st == ServerStatus.STARTING
        } ?: servers.firstOrNull()

        if (primary == null) {
            return PrimaryServerSnapshot(null, ServerStatus.STOPPED, 0, 20, 0)
        }
        val status = statuses[primary.id] ?: ServerStatus.STOPPED
        val metrics = metricsMap[primary.id]
        return PrimaryServerSnapshot(
            server = primary,
            status = status,
            onlinePlayers = metrics?.onlinePlayerCount ?: 0,
            maxPlayers = 20,
            ramMb = metrics?.ramUsedMb?.toInt() ?: 0
        )
    }

    fun togglePrimaryServer(context: Context) {
        val appCtx = context.applicationContext
        val pRoot = PRootEngine(appCtx)
        val javaMgr = JavaRuntimeManager(appCtx, pRoot)
        val processManager = ServerProcessManager.getInstance(appCtx, pRoot, javaMgr)
        val repo = ServerRepository(appCtx, pRoot)
        val snapshot = getPrimaryServerSnapshot(appCtx)
        val server = snapshot.server ?: return

        if (snapshot.status == ServerStatus.RUNNING || snapshot.status == ServerStatus.STARTING) {
            processManager.stopServer(server.id)
        } else {
            BlockForgeForegroundService.start(appCtx)
            processManager.startServer(server, repo.getServerDirectory(server.id))
        }
        BlockForgeWidgetProvider.updateAllWidgets(appCtx)
    }
}
