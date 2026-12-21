package io.github.greygrudge.blockforge.desktop

import io.github.greygrudge.blockforge.api.ModrinthApiClient
import io.github.greygrudge.blockforge.auth.PanelUser
import io.github.greygrudge.blockforge.auth.UserRepository
import io.github.greygrudge.blockforge.model.MinecraftServer
import io.github.greygrudge.blockforge.net.http.WebAdminPayloadBuilders
import io.github.greygrudge.blockforge.net.http.WebHttpUtils
import io.github.greygrudge.blockforge.util.ContentUploadValidator
import io.github.greygrudge.blockforge.util.FileStorageUtils
import java.io.File
import java.io.OutputStream
import org.json.JSONArray
import org.json.JSONObject


internal class DesktopWebPluginHandlers(
    private val serverRepository: DesktopServerRepository,
    private val processManager: DesktopProcessManager,
    private val softwareManager: DesktopServerSoftwareManager,
    private val userRepository: UserRepository
) {
    private val modrinthApi = ModrinthApiClient()

    suspend fun handlePluginsRoutes(
        out: OutputStream,
        method: String,
        server: MinecraftServer,
        sub: String?,
        queryParams: Map<String, String>,
        body: String,
        currentUser: PanelUser,
        effectiveIp: String
    ) {
        val isMod = server.type.supportsMods && !server.type.supportsPlugins
        val folderName = if (isMod) "mods" else "plugins"
        val dir = File(serverRepository.getServerDirectory(server.id), folderName).apply { mkdirs() }

        when {
            sub == null && method == "GET" -> {
                val arr = JSONArray()
                (dir.listFiles() ?: emptyArray())
                    .filter { it.isFile && (it.name.endsWith(".jar", true) || it.name.endsWith(".jar.disabled", true)) }
                    .sortedBy { it.name.lowercase() }
                    .forEach { f ->
                        val enabled = f.name.endsWith(".jar", true)
                        val cleanName = f.name.removeSuffix(".disabled").removeSuffix(".jar")
                        arr.put(
                            JSONObject()
                                .put("id", f.name)
                                .put("fileName", f.name)
                                .put("name", cleanName)
                                .put("displayName", cleanName)
                                .put("enabled", enabled)
                                .put("isMod", isMod)
                                .put("sizeBytes", f.length())
                        )
                    }
                DesktopWebJsonUtils.sendJson(
                    out, 200, "OK",
                    JSONObject()
                        .put("folder", folderName)
                        .put("supportsPlugins", server.type.supportsPlugins)
                        .put("supportsMods", server.type.supportsMods)
                        .put("items", arr)
                )
            }
            sub == "toggle" && method == "POST" -> {
                val fname = DesktopWebJsonUtils.parseJson(body).optString("fileName", "").trim()
                val src = FileStorageUtils.resolveSafeChild(dir, fname)
                if (src == null || !src.exists() || !src.isFile ||
                    (!fname.endsWith(".jar", ignoreCase = true) && !fname.endsWith(".jar.disabled", ignoreCase = true))
                ) {
                    DesktopWebJsonUtils.sendJson(out, 400, "Bad Request", JSONObject().put("error", "Invalid plugin/mod file name"))
                    return
                }
                val targetName = if (fname.endsWith(".disabled")) fname.removeSuffix(".disabled") else "$fname.disabled"
                val dst = FileStorageUtils.resolveSafeChild(dir, targetName)
                if (dst == null) {
                    DesktopWebJsonUtils.sendJson(out, 400, "Bad Request", JSONObject().put("error", "Invalid target file name"))
                    return
                }
                val ok = src.renameTo(dst)
                if (ok) userRepository.recordAudit(currentUser, "PLUGIN_TOGGLE", server.name, dst.name, effectiveIp)
                DesktopWebJsonUtils.sendJson(out, 200, "OK", JSONObject().put("success", ok))
            }
            sub == "delete" && method == "POST" -> {
                val fname = DesktopWebJsonUtils.parseJson(body).optString("fileName", "").trim()
                val target = FileStorageUtils.resolveSafeChild(dir, fname)
                if (target == null || !target.exists() || !target.isFile ||
                    (!fname.endsWith(".jar", ignoreCase = true) && !fname.endsWith(".jar.disabled", ignoreCase = true))
                ) {
                    DesktopWebJsonUtils.sendJson(out, 400, "Bad Request", JSONObject().put("error", "Invalid plugin/mod file name"))
                    return
                }
                val ok = target.delete()
                if (ok) userRepository.recordAudit(currentUser, "PLUGIN_DELETE", server.name, fname, effectiveIp)
                DesktopWebJsonUtils.sendJson(out, 200, "OK", JSONObject().put("success", ok))
            }
            sub == "search" && method == "GET" -> {
                val query = queryParams["q"] ?: ""
                val loaderFilter = server.type.modrinthLoader
                val results = runCatching {
                    modrinthApi.search(query = query, isMod = isMod, loaderFilter = loaderFilter, gameVersion = server.version)
                }.getOrDefault(emptyList())
                val arr = JSONArray()
                results.forEach { p ->
                    arr.put(
                        JSONObject()
                            .put("id", p.id)
                            .put("projectId", p.id)
                            .put("slug", p.slug)
                            .put("name", p.name)
                            .put("title", p.name)
                            .put("description", p.description)
                            .put("downloads", p.downloads)
                            .put("author", p.author)
                            .put("iconUrl", p.iconUrl ?: "")
                    )
                }
                DesktopWebJsonUtils.sendJson(out, 200, "OK", JSONObject().put("results", arr))
            }
            sub == "details" && method == "GET" -> {
                val cleanId = (queryParams["projectId"] ?: "").trim()
                if (!cleanId.matches(Regex("^[A-Za-z0-9_-]{1,128}$"))) {
                    DesktopWebJsonUtils.sendJson(out, 400, "Bad Request", JSONObject().put("error", "Invalid projectId"))
                    return
                }
                val details = runCatching { modrinthApi.getProjectDetails(cleanId) }.getOrNull()
                if (details == null) {
                    DesktopWebJsonUtils.sendJson(out, 404, "Not Found", JSONObject().put("error", "Project details not found on Modrinth."))
                    return
                }
                DesktopWebJsonUtils.sendJson(
                    out, 200, "OK",
                    JSONObject()
                        .put("id", details.id)
                        .put("slug", details.slug)
                        .put("title", details.title)
                        .put("description", details.description)
                        .put("body", details.body)
                        .put("iconUrl", details.iconUrl ?: "")
                        .put("downloads", details.downloads)
                        .put("followers", details.followers)
                        .put("categories", JSONArray(details.categories))
                        .put("loaders", JSONArray(details.loaders))
                        .put("gameVersions", JSONArray(details.gameVersions))
                        .put("sourceUrl", details.sourceUrl ?: "")
                        .put("wikiUrl", details.wikiUrl ?: "")
                        .put("issuesUrl", details.issuesUrl ?: "")
                        .put("projectUrl", "https://modrinth.com/project/${details.slug}")
                )
            }
            sub == "install" && method == "POST" -> {
                val j = DesktopWebJsonUtils.parseJson(body)
                val projectId = j.optString("projectId", "").ifBlank { j.optString("id", "") }.trim()
                if (!projectId.matches(Regex("^[A-Za-z0-9_-]{1,128}$"))) {
                    DesktopWebJsonUtils.sendJson(out, 400, "Bad Request", JSONObject().put("error", "Invalid projectId"))
                    return
                }
                val loaderFilter = server.type.modrinthLoader
                val fileInfo = runCatching {
                    modrinthApi.resolveDownloadUrl(projectId, isMod, loaderFilter, server.version)
                }.getOrNull()
                if (fileInfo == null) {
                    DesktopWebJsonUtils.sendJson(out, 404, "Not Found", JSONObject().put("error", "No compatible version found on Modrinth."))
                    return
                }
                val (fileName, downloadUrl) = fileInfo
                val dest = FileStorageUtils.resolveSafeChild(dir, fileName)
                if (dest == null) {
                    DesktopWebJsonUtils.sendJson(out, 400, "Bad Request", JSONObject().put("error", "Invalid file name returned by Modrinth."))
                    return
                }
                val ok = softwareManager.downloadFile(downloadUrl, dest)
                if (ok) userRepository.recordAudit(currentUser, "PLUGIN_INSTALL", server.name, fileName, effectiveIp)
                DesktopWebJsonUtils.sendJson(out, if (ok) 200 else 500, if (ok) "OK" else "Internal Server Error", JSONObject().put("success", ok).put("fileName", fileName))
            }
            else -> DesktopWebJsonUtils.sendJson(out, 404, "Not Found", JSONObject().put("error", "Unknown plugins route"))
        }
    }

    fun handlePluginUpload(
        out: OutputStream,
        serverId: String,
        queryParams: Map<String, String>,
        tmpFile: File,
        user: PanelUser,
        effectiveIp: String
    ) {
        val srv = serverRepository.getServer(serverId)
        if (srv == null) {
            DesktopWebJsonUtils.sendJson(out, 404, "Not Found", JSONObject().put("error", "Server not found"))
            return
        }
        val safeName = File(queryParams["name"] ?: "").name.trim()
        val force = queryParams["force"]?.equals("true", ignoreCase = true) == true
        if (safeName.isBlank() || !safeName.endsWith(".jar", ignoreCase = true)) {
            DesktopWebJsonUtils.sendJson(out, 400, "Bad Request", JSONObject().put("error", "Only .jar files are supported."))
            return
        }
        val validation = ContentUploadValidator.validatePluginOrModUpload(
            file = tmpFile,
            originalFileName = safeName,
            serverType = srv.type,
            serverVersion = srv.version
        )
        if (validation.hasIssues) {
            if (!force) {
                val payload = WebAdminPayloadBuilders.buildContentValidationJson(validation)
                WebHttpUtils.sendResponse(out, 409, "Conflict", "application/json; charset=utf-8", payload.toByteArray(Charsets.UTF_8))
                return
            }
            if (!validation.allowOverride) {
                DesktopWebJsonUtils.sendJson(out, 400, "Bad Request", JSONObject().put("error", validation.summaryMessage))
                return
            }
        }
        val folder = if (srv.type.supportsMods && !srv.type.supportsPlugins) "mods" else "plugins"
        val dest = File(File(serverRepository.getServerDirectory(srv.id), folder).apply { mkdirs() }, safeName)
        tmpFile.copyTo(dest, overwrite = true)
        userRepository.recordAudit(user, "PLUGIN_UPLOAD", srv.name, safeName, effectiveIp)
        DesktopWebJsonUtils.sendJson(out, 200, "OK", JSONObject().put("success", true).put("fileName", safeName).put("folder", folder))
    }


}
