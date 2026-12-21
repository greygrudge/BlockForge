package io.github.greygrudge.blockforge.desktop

import io.github.greygrudge.blockforge.backup.cloud.CloudProviderType
import io.github.greygrudge.blockforge.backup.cloud.WebDavClient
import io.github.greygrudge.blockforge.core.CoreLog
import io.github.greygrudge.blockforge.engine.TaskScheduleEvaluator
import io.github.greygrudge.blockforge.model.MinecraftServer
import io.github.greygrudge.blockforge.model.ScheduledTask
import io.github.greygrudge.blockforge.model.ScheduledTaskType
import io.github.greygrudge.blockforge.net.discord.DiscordWebhookClient
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class DesktopSchedulerManager(
    private val serverRepository: DesktopServerRepository,
    private val processManager: DesktopProcessManager
) {
    companion object {
        private const val TAG = "DesktopSchedulerManager"
    }

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var schedulerJob: Job? = null

    fun start() {
        if (schedulerJob?.isActive == true) return
        schedulerJob = scope.launch {
            CoreLog.i(TAG, "DesktopSchedulerManager started")
            while (isActive) {
                try {
                    evaluateTasksOnce()
                } catch (e: Exception) {
                    CoreLog.e(TAG, "Error evaluating scheduled tasks", e)
                }
                delay(30_000L)
            }
        }
    }

    fun stop() {
        schedulerJob?.cancel()
        schedulerJob = null
    }

    suspend fun evaluateTasksOnce(now: Long = System.currentTimeMillis()) {
        val servers = serverRepository.servers.value
        for (server in servers) {
            val tasks = server.automationConfig.scheduledTasks
            if (tasks.isEmpty()) continue

            var serverUpdated = false
            val updatedTasks = tasks.map { task ->
                if (!task.enabled) return@map task

                if (task.nextRunTimestamp == 0L) {
                    serverUpdated = true
                    return@map task.copy(nextRunTimestamp = calculateNextRun(task, now))
                }

                if (isTaskDue(task, now)) {
                    executeTask(server, task)
                    serverUpdated = true
                    task.copy(
                        lastRunTimestamp = now,
                        nextRunTimestamp = calculateNextRun(task, now)
                    )
                } else {
                    task
                }
            }

            if (serverUpdated) {
                val latest = serverRepository.getServer(server.id) ?: server
                val updatedConfig = latest.automationConfig.copy(scheduledTasks = updatedTasks)
                serverRepository.updateServer(latest.copy(automationConfig = updatedConfig))
            }
        }
    }

    private fun isTaskDue(task: ScheduledTask, now: Long): Boolean =
        TaskScheduleEvaluator.isTaskDue(task, now)

    fun calculateNextRun(task: ScheduledTask, referenceTime: Long = System.currentTimeMillis()): Long =
        TaskScheduleEvaluator.calculateNextRun(task, referenceTime)

    private suspend fun executeTask(server: MinecraftServer, task: ScheduledTask) {
        val isRunning = processManager.isServerRunning(server.id)
        CoreLog.i(TAG, "Executing scheduled task '${task.name}' (${task.taskType}) on server ${server.name}")

        when (task.taskType) {
            ScheduledTaskType.WORLD_BACKUP -> runBackupTask(server, task, isRunning, worldOnly = true)
            ScheduledTaskType.FULL_BACKUP -> runBackupTask(server, task, isRunning, worldOnly = false)
            ScheduledTaskType.RESTART_SERVER -> {
                if (isRunning) {
                    processManager.sendCommand(server.id, "say [BlockForge] Automated scheduled server restart in 10 seconds...")
                    delay(10_000)
                    processManager.stopServerAndWait(server.id)
                    val latest = serverRepository.getServer(server.id) ?: server
                    processManager.startServer(latest)
                }
            }
            ScheduledTaskType.BROADCAST_MESSAGE -> {
                if (isRunning) {
                    processManager.sendCommand(server.id, TaskScheduleEvaluator.formatBroadcastCommand(task.command))
                }
            }
            ScheduledTaskType.CUSTOM_COMMAND -> {
                if (isRunning && task.command.isNotBlank()) {
                    processManager.sendCommand(server.id, TaskScheduleEvaluator.formatCustomCommand(task.command))
                }
            }
        }
    }

    private suspend fun runBackupTask(
        server: MinecraftServer,
        task: ScheduledTask,
        isRunning: Boolean,
        worldOnly: Boolean
    ) {
        if (isRunning) {
            processManager.sendCommand(server.id, "save-off")
            processManager.sendCommand(server.id, "save-all flush")
            delay(2000)
        }
        val label = if (worldOnly) "World Backup" else "Full Server Backup"
        val kind = if (worldOnly) "world" else "full"
        var backupEntry: io.github.greygrudge.blockforge.model.BackupEntry? = null
        try {
            val res = serverRepository.createBackup(
                serverId = server.id,
                worldOnly = worldOnly,
                retentionLimit = task.backupRetentionCount
            )
            backupEntry = res.getOrNull()
            if (backupEntry != null) {
                DiscordWebhookClient.notifyBackupCompleted(server, label, backupEntry.fileName)
                val backupFile = File(serverRepository.getBackupsDirectory(server.id), backupEntry.fileName)
                maybeAutoSyncBackup(server, backupFile)
            }
        } finally {
            if (isRunning) {
                processManager.sendCommand(server.id, "save-on")
                processManager.appendSystemMessage(
                    server.id,
                    "[BlockForge Scheduler] Automated $kind backup completed: ${backupEntry?.fileName ?: "failed"}"
                )
            }
        }
    }

    private suspend fun maybeAutoSyncBackup(server: MinecraftServer, backupFile: File) {
        val cfg = server.cloudBackupConfig
        if (!cfg.enabled || !cfg.autoSyncOnBackup || !backupFile.exists()) return
        when (cfg.provider) {
            CloudProviderType.WEBDAV -> {
                if (cfg.webDavUrl.isNotBlank()) {
                    WebDavClient().uploadBackup(backupFile, cfg)
                }
            }
            CloudProviderType.SAF_FOLDER -> Unit
        }
    }
}
