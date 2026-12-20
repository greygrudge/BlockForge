package io.github.greygrudge.blockforge.admin.web

import android.content.Context
import io.github.greygrudge.blockforge.engine.ServerProcessManager
import io.github.greygrudge.blockforge.net.discord.DiscordWebhookClient
import io.github.greygrudge.blockforge.repository.BackupRepository
import io.github.greygrudge.blockforge.repository.ServerRepository
import org.json.JSONArray
import org.json.JSONObject
import java.io.File


internal class WebAdminBackupHandlers(
    private val context: Context,
    private val serverRepository: ServerRepository,
    private val processManager: ServerProcessManager,
    private val backupRepository: BackupRepository
) {
    suspend fun handleListBackups(serverId: String): WebApiResult {
        serverRepository.getServer(serverId) ?: return webApiNotFound("Server not found")
        val serverDir = serverRepository.getServerDirectory(serverId)
        val list = backupRepository.listBackups(serverDir)
        val arr = JSONArray()
        for (b in list) {
            arr.put(
                JSONObject()
                    .put("id", b.id)
                    .put("name", b.name)
                    .put("fileName", b.fileName)
                    .put("sizeBytes", b.sizeBytes)
                    .put("timestamp", b.timestamp)
                    .put("isWorldOnly", b.isWorldOnly)
            )
        }
        return webApiOk(JSONObject().put("backups", arr))
    }

    suspend fun handleCreateBackup(serverId: String, body: String): WebApiResult {
        val server = serverRepository.getServer(serverId) ?: return webApiNotFound("Server not found")
        val json = parseWebJsonObject(body)
        val isWorldOnly = json.optBoolean("isWorldOnly", true)
        val serverDir = serverRepository.getServerDirectory(serverId)
        val entry = backupRepository.createBackup(serverDir, isWorldOnly = isWorldOnly)
            ?: return webApiBadRequest("Failed to create backup (ensure world directory exists).")
        DiscordWebhookClient.notifyBackupCompleted(
            server,
            if (isWorldOnly) "World Backup" else "Full Server Backup",
            entry.fileName
        )
        return webApiOk(JSONObject().put("success", true).put("fileName", entry.fileName))
    }

    // --- Discord Webhook Bridge ---


    suspend fun handleRestoreBackup(serverId: String, body: String): WebApiResult {
        serverRepository.getServer(serverId) ?: return webApiNotFound("Server not found")
        if (processManager.isServerRunning(serverId)) {
            return webApiBadRequest("Stop the server before restoring a backup.")
        }
        val fileName = parseWebJsonObject(body).optString("fileName", "").trim()
        val backupFile = resolveSafeWebChild(File(serverRepository.getServerDirectory(serverId), "backups"), fileName)
            ?: return webApiBadRequest("Invalid backup file name.")
        val success = backupRepository.restoreBackup(serverRepository.getServerDirectory(serverId), backupFile)
        return webApiOk(JSONObject().put("success", success))
    }

    suspend fun handleDeleteBackup(serverId: String, body: String): WebApiResult {
        serverRepository.getServer(serverId) ?: return webApiNotFound("Server not found")
        val fileName = parseWebJsonObject(body).optString("fileName", "").trim()
        val backupFile = resolveSafeWebChild(File(serverRepository.getServerDirectory(serverId), "backups"), fileName)
            ?: return webApiBadRequest("Invalid backup file name.")
        val success = backupRepository.deleteBackup(backupFile)
        return webApiOk(JSONObject().put("success", success))
    }

    fun getBackupFile(serverId: String, fileName: String): File? {
        serverRepository.getServer(serverId) ?: return null
        val backupsDir = File(serverRepository.getServerDirectory(serverId), "backups")
        return resolveSafeWebChild(backupsDir, fileName)?.takeIf { it.exists() && it.isFile }
    }

    // --- World Pre-Generation & Region Inspector ---


}
