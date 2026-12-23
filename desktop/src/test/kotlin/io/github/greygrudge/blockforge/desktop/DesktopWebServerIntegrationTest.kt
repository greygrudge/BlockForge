package io.github.greygrudge.blockforge.desktop

import io.github.greygrudge.blockforge.auth.UserRepository
import io.github.greygrudge.blockforge.auth.UserRole
import io.github.greygrudge.blockforge.model.ServerType
import java.io.File
import java.net.HttpURLConnection
import java.nio.file.Files
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DesktopWebServerIntegrationTest {

    private data class HttpResponse(
        val code: Int,
        val body: String,
        val bytes: ByteArray,
        val headers: Map<String, List<String>> = emptyMap()
    )

    private fun request(
        baseUrl: String,
        method: String,
        path: String,
        token: String? = null,
        jsonBody: String? = null,
        extraHeaders: Map<String, String> = emptyMap()
    ): HttpResponse {
        val conn = (java.net.URI("$baseUrl$path").toURL().openConnection() as HttpURLConnection).apply {
            requestMethod = method
            if (token != null) setRequestProperty("Authorization", "Bearer $token")
            extraHeaders.forEach { (k, v) -> setRequestProperty(k, v) }
            if (jsonBody != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                outputStream.write(jsonBody.toByteArray(Charsets.UTF_8))
            }
        }
        val code = conn.responseCode
        val stream = if (code in 200..399) conn.inputStream else (conn.errorStream ?: conn.inputStream)
        val bytes = stream?.readBytes() ?: ByteArray(0)
        val hdrs = conn.headerFields.filterKeys { it != null }.mapKeys { it.key.lowercase() }
        return HttpResponse(code, bytes.toString(Charsets.UTF_8), bytes, hdrs)
    }

    private fun login(baseUrl: String, username: String, password: String): String {
        val res = request(baseUrl, "POST", "/api/login", jsonBody = """{"username":"$username","password":"$password"}""")
        assertEquals("Login failed for $username: ${res.body}", 200, res.code)
        return JSONObject(res.body).getString("token")
    }

    @Test
    fun `end-to-end webadmin routes, rbac, files, players, backups, share, crash, macros, and updates`() {
        val tempRoot = Files.createTempDirectory("blockforge_web_e2e_").toFile()
        val paths = DesktopDataPaths(tempRoot)
        val userRepo = UserRepository(paths.rootDir)
        userRepo.ensureDefaultOwner("admin", "OwnerPass123!")
        assertTrue(userRepo.createUser("srvadmin", "AdminPass123!", UserRole.ADMIN).isSuccess)
        assertTrue(userRepo.createUser("operator", "OpPass123!", UserRole.MODERATOR).isSuccess)
        assertTrue(userRepo.createUser("viewer", "ViewPass123!", UserRole.VIEWER).isSuccess)

        val serverRepo = DesktopServerRepository(paths)
        val server = serverRepo.createServer(
            name = "Integration SMP",
            type = ServerType.PAPER,
            version = "1.21.4",
            port = 25575,
            ramMb = 2048,
            motd = "Integration Test"
        )
        val javaMgr = PortableJavaManager(paths)
        val softwareMgr = DesktopServerSoftwareManager(serverRepo, javaMgr)
        val procMgr = DesktopProcessManager(serverRepo, javaMgr)
        val netMgr = DesktopNetworkManager(paths)

        val web = DesktopWebServer(
            bindHost = "127.0.0.1",
            port = 0,
            paths = paths,
            serverRepository = serverRepo,
            processManager = procMgr,
            softwareManager = softwareMgr,
            javaManager = javaMgr,
            networkManager = netMgr,
            userRepository = userRepo
        )

        try {
            assertTrue(web.start())
            val baseUrl = "http://127.0.0.1:${web.actualPort}"

            val ownerToken = login(baseUrl, "admin", "OwnerPass123!")
            val adminToken = login(baseUrl, "srvadmin", "AdminPass123!")
            val opToken = login(baseUrl, "operator", "OpPass123!")
            val viewerToken = login(baseUrl, "viewer", "ViewPass123!")

            // 1. RBAC Matrix
            assertEquals(401, request(baseUrl, "GET", "/api/servers").code)
            assertEquals(200, request(baseUrl, "GET", "/api/servers", viewerToken).code)
            assertEquals(200, request(baseUrl, "GET", "/api/servers/${server.id}/players", viewerToken).code)
            assertEquals(200, request(baseUrl, "GET", "/api/servers/${server.id}/share", viewerToken).code)
            assertEquals(200, request(baseUrl, "GET", "/api/servers/${server.id}/crash", viewerToken).code)
            assertEquals(200, request(baseUrl, "GET", "/api/macros", viewerToken).code)
            assertEquals(200, request(baseUrl, "GET", "/api/updates/prefs", viewerToken).code)

            assertEquals(403, request(baseUrl, "POST", "/api/servers/${server.id}/console/clear", viewerToken).code)
            assertEquals(403, request(baseUrl, "POST", "/api/servers/${server.id}/players/ops", viewerToken, """{"name":"Steve"}""").code)
            assertEquals(403, request(baseUrl, "POST", "/api/servers/${server.id}/files/create", viewerToken, """{"path":"","name":"x.txt"}""").code)
            assertEquals(403, request(baseUrl, "POST", "/api/macros", viewerToken, """{"macros":[]}""").code)
            assertEquals(403, request(baseUrl, "POST", "/api/updates/prefs", viewerToken, """{"autoCheckEnabled":true}""").code)

            assertEquals(200, request(baseUrl, "POST", "/api/servers/${server.id}/console/clear", opToken).code)
            assertEquals(403, request(baseUrl, "POST", "/api/servers/${server.id}/files/create", opToken, """{"path":"","name":"x.txt"}""").code)
            assertEquals(403, request(baseUrl, "POST", "/api/updates/prefs", opToken, """{"autoCheckEnabled":true}""").code)

            // 2. Console Read & Clear
            procMgr.appendSystemMessage(server.id, "[Server] Hello integration")
            val conBefore = JSONObject(request(baseUrl, "GET", "/api/servers/${server.id}/console", ownerToken).body)
            assertEquals(1, conBefore.getJSONArray("lines").length())
            assertEquals(200, request(baseUrl, "POST", "/api/servers/${server.id}/console/clear", ownerToken).code)
            val conAfter = JSONObject(request(baseUrl, "GET", "/api/servers/${server.id}/console", ownerToken).body)
            assertEquals(0, conAfter.getJSONArray("lines").length())

            // 3. Offline Player Lists & Action Validation
            assertEquals(200, request(baseUrl, "POST", "/api/servers/${server.id}/players/whitelist", opToken, """{"action":"add","name":"Alex"}""").code)
            assertEquals(200, request(baseUrl, "POST", "/api/servers/${server.id}/players/ops", ownerToken, """{"action":"add","name":"Alex","level":4}""").code)
            assertEquals(200, request(baseUrl, "POST", "/api/servers/${server.id}/players/ban", ownerToken, """{"action":"add","name":"Griefer","reason":"Test"}""").code)
            assertEquals(200, request(baseUrl, "POST", "/api/servers/${server.id}/players/ban-ip", ownerToken, """{"action":"add","ip":"10.0.0.99","reason":"Test"}""").code)

            val playersJson = JSONObject(request(baseUrl, "GET", "/api/servers/${server.id}/players", viewerToken).body)
            assertEquals(1, playersJson.getJSONArray("whitelist").length())
            assertEquals(1, playersJson.getJSONArray("ops").length())
            assertEquals(1, playersJson.getJSONArray("bannedPlayers").length())
            assertEquals(1, playersJson.getJSONArray("bannedIps").length())

            assertEquals(200, request(baseUrl, "POST", "/api/servers/${server.id}/players/ban-ip", ownerToken, """{"action":"remove","ip":"10.0.0.99"}""").code)
            assertEquals(200, request(baseUrl, "POST", "/api/servers/${server.id}/players/ban", ownerToken, """{"action":"remove","name":"Griefer"}""").code)
            assertEquals(400, request(baseUrl, "POST", "/api/servers/${server.id}/players/gamemode", ownerToken, """{"name":"Alex","mode":"creative"}""").code)

            // 4. File Manager Lifecycle & Path Traversal Security
            assertEquals(200, request(baseUrl, "POST", "/api/servers/${server.id}/files/mkdir", ownerToken, """{"path":"","name":"configs"}""").code)
            assertEquals(200, request(baseUrl, "POST", "/api/servers/${server.id}/files/create", ownerToken, """{"path":"configs","name":"config.yml","content":"port: 25575\n"}""").code)
            assertEquals(200, request(baseUrl, "POST", "/api/servers/${server.id}/files/write", ownerToken, """{"path":"configs/config.yml","content":"port: 25580\n"}""").code)

            val readFile = JSONObject(request(baseUrl, "GET", "/api/servers/${server.id}/files/read?path=configs/config.yml", ownerToken).body)
            assertEquals("port: 25580\n", readFile.getString("content"))

            val dupRes = request(baseUrl, "POST", "/api/servers/${server.id}/files/duplicate", ownerToken, """{"path":"configs/config.yml"}""")
            assertEquals(200, dupRes.code)
            assertEquals("config_copy.yml", JSONObject(dupRes.body).getString("fileName"))

            assertEquals(200, request(baseUrl, "POST", "/api/servers/${server.id}/files/rename", ownerToken, """{"path":"configs/config_copy.yml","newName":"config_bak.yml"}""").code)
            assertEquals(200, request(baseUrl, "POST", "/api/servers/${server.id}/files/delete", ownerToken, """{"path":"configs/config_bak.yml"}""").code)
            assertEquals(400, request(baseUrl, "POST", "/api/servers/${server.id}/files/write", ownerToken, """{"path":"../escape.txt","content":"bad"}""").code)

            // 5. Backups Lifecycle
            val createBackup = request(baseUrl, "POST", "/api/servers/${server.id}/backups/create", ownerToken, """{"isWorldOnly":true}""")
            assertEquals(200, createBackup.code)
            val backupsList = JSONObject(request(baseUrl, "GET", "/api/servers/${server.id}/backups", ownerToken).body).getJSONArray("backups")
            assertEquals(1, backupsList.length())
            val backupName = backupsList.getJSONObject(0).getString("fileName")
            val dlBackup = request(baseUrl, "GET", "/api/servers/${server.id}/backups/download?file=$backupName", ownerToken)
            assertEquals(200, dlBackup.code)
            assertTrue(dlBackup.bytes.size >= 2 && dlBackup.bytes[0] == 'P'.code.toByte() && dlBackup.bytes[1] == 'K'.code.toByte())
            assertEquals(200, request(baseUrl, "POST", "/api/servers/${server.id}/backups/delete", ownerToken, """{"fileName":"$backupName"}""").code)

            // 6. Share Endpoint
            val shareJson = JSONObject(request(baseUrl, "GET", "/api/servers/${server.id}/share", viewerToken).body)
            assertEquals("Integration SMP", shareJson.getString("serverName"))
            assertFalse(shareJson.getBoolean("supportsBedrock"))
            val lan = shareJson.getJSONObject("lan")
            assertTrue(lan.getBoolean("available"))
            assertFalse(lan.getBoolean("bedrockAvailable"))
            assertEquals("", lan.getString("bedrockLink"))
            assertEquals("", lan.getString("qrSvg"))

            val crossPlay = serverRepo.createServer("CrossPlay SMP", ServerType.BEDROCK_GEYSER, "1.21.4", 25566, 2048, "MOTD")
            val crossShareJson = JSONObject(request(baseUrl, "GET", "/api/servers/${crossPlay.id}/share", viewerToken).body)
            assertTrue(crossShareJson.getBoolean("supportsBedrock"))
            val crossLan = crossShareJson.getJSONObject("lan")
            assertTrue(crossLan.getBoolean("bedrockAvailable"))
            assertTrue(crossLan.getString("bedrockLink").startsWith("minecraft://?addExternalServer=CrossPlay%20SMP|"))
            assertTrue(crossLan.getString("qrSvg").startsWith("<svg "))
            assertTrue(crossLan.getString("qrSvg").contains("fill=\"currentColor\""))

            // 7. Crash Analyzer & 1-Click Fix
            val serverDir = serverRepo.getServerDirectory(server.id)
            File(serverDir, "logs").apply { mkdirs() }.let { logs ->
                File(logs, "latest.log").writeText("[12:00:00 ERROR]: You need to agree to the EULA in order to run the server.")
            }
            val crashJson = JSONObject(request(baseUrl, "GET", "/api/servers/${server.id}/crash", viewerToken).body)
            assertTrue(crashJson.getBoolean("hasCrash"))
            assertEquals("EULA_NOT_ACCEPTED", crashJson.getJSONObject("report").getString("issueType"))
            assertEquals(200, request(baseUrl, "POST", "/api/servers/${server.id}/crash/fix", ownerToken, """{"actionType":"ACCEPT_EULA","payload":"eula.txt"}""").code)
            assertTrue(File(serverDir, "eula.txt").readText().contains("eula=true"))

            // 8. Live Map Render Guard
            assertEquals(400, request(baseUrl, "POST", "/api/servers/${server.id}/livemap/render", ownerToken, """{"action":"invalid"}""").code)
            assertEquals(400, request(baseUrl, "POST", "/api/servers/${server.id}/livemap/render", ownerToken, """{"action":"start","dimension":"OVERWORLD"}""").code)

            // 9. Console Macros CRUD & Reset (global host config requires MANAGE_HOST)
            val defaultMacros = JSONObject(request(baseUrl, "GET", "/api/macros", viewerToken).body).getJSONArray("macros")
            assertEquals(10, defaultMacros.length())
            val customPayload = JSONObject().put(
                "macros",
                JSONArray().put(JSONObject().put("id", "m1").put("label", "Ping").put("command", "/list").put("autoExecute", true))
            ).toString()
            assertEquals(403, request(baseUrl, "POST", "/api/macros", opToken, customPayload).code)
            assertEquals(403, request(baseUrl, "POST", "/api/macros/reset", opToken).code)
            val savedMacros = JSONObject(request(baseUrl, "POST", "/api/macros", ownerToken, customPayload).body).getJSONArray("macros")
            assertEquals(1, savedMacros.length())
            assertEquals("Ping", savedMacros.getJSONObject(0).getString("label"))
            val resetMacros = JSONObject(request(baseUrl, "POST", "/api/macros/reset", ownerToken).body).getJSONArray("macros")
            assertEquals(10, resetMacros.length())

            // 10. Update Preferences CRUD
            val initialPrefs = JSONObject(request(baseUrl, "GET", "/api/updates/prefs", viewerToken).body)
            assertFalse(initialPrefs.getBoolean("autoCheckEnabled"))
            val updatedPrefs = JSONObject(
                request(baseUrl, "POST", "/api/updates/prefs", ownerToken, """{"autoCheckEnabled":true,"ignoredVersion":"v9.9.9"}""").body
            )
            assertTrue(updatedPrefs.getBoolean("autoCheckEnabled"))
            assertEquals("v9.9.9", updatedPrefs.getString("ignoredVersion"))

            // 11. Security Regression Checks
            // 11a. CSRF cross-origin cookie request blocked (use raw Socket since HttpURLConnection strips Origin)
            val csrfStatusLine = java.net.Socket("127.0.0.1", web.actualPort).use { sock ->
                val rawBody = "{}"
                val rawReq = buildString {
                    append("POST /api/servers/${server.id}/console/clear HTTP/1.1\r\n")
                    append("Host: 127.0.0.1:${web.actualPort}\r\n")
                    append("Cookie: session=$ownerToken\r\n")
                    append("Origin: https://evil.example\r\n")
                    append("Content-Type: application/json\r\n")
                    append("Content-Length: ${rawBody.toByteArray(Charsets.UTF_8).size}\r\n")
                    append("Connection: close\r\n\r\n")
                    append(rawBody)
                }
                sock.getOutputStream().write(rawReq.toByteArray(Charsets.UTF_8))
                sock.getOutputStream().flush()
                sock.getInputStream().bufferedReader(Charsets.ISO_8859_1).readLine() ?: ""
            }
            assertTrue("Expected 403 for cross-origin cookie POST, got: $csrfStatusLine", csrfStatusLine.contains("403"))

            // 11b. levelName traversal rejected
            val badLevelRes = request(
                baseUrl,
                "POST",
                "/api/servers/${server.id}/settings",
                ownerToken,
                """{"properties":{"levelName":"../evil"}}"""
            )
            assertEquals(400, badLevelRes.code)

            // 11c. Protected server_config.json blocked via File Manager
            val cfgRead = JSONObject(request(baseUrl, "GET", "/api/servers/${server.id}/files/read?path=server_config.json", ownerToken).body)
            assertEquals("", cfgRead.getString("content"))
            assertEquals(404, request(baseUrl, "GET", "/api/servers/${server.id}/files/download?path=server_config.json", ownerToken).code)
            assertEquals(400, request(baseUrl, "POST", "/api/servers/${server.id}/files/delete", ownerToken, """{"path":"server_config.json"}""").code)
            assertEquals(400, request(baseUrl, "POST", "/api/servers/${server.id}/files/rename", ownerToken, """{"path":"server_config.json","newName":"stolen.json"}""").code)
            assertEquals(400, request(baseUrl, "POST", "/api/servers/${server.id}/files/write", ownerToken, """{"path":"server_config.json","content":"{}"}""").code)

            // 11d. Crash quick-fix DELETE_FILE with "." rejected
            assertEquals(400, request(baseUrl, "POST", "/api/servers/${server.id}/crash/fix", ownerToken, """{"actionType":"DELETE_FILE","payload":"."}""").code)

            // 11e. Scoped server upgrade job polling: ADMIN allowed, MODERATOR forbidden
            val upgRes = request(baseUrl, "POST", "/api/servers/${server.id}/upgrade", adminToken, """{"newVersion":"invalid-ver","createBackup":false}""")
            assertEquals(202, upgRes.code)
            val jobId = JSONObject(upgRes.body).getString("jobId")
            assertEquals(200, request(baseUrl, "GET", "/api/servers/jobs/$jobId", adminToken).code)
            assertEquals(403, request(baseUrl, "GET", "/api/servers/jobs/$jobId", opToken).code)

            // 11f. Logout clears cookie with Max-Age=0
            val tempUserToken = login(baseUrl, "viewer", "ViewPass123!")
            val logoutRes = request(baseUrl, "POST", "/api/logout", tempUserToken)
            assertEquals(200, logoutRes.code)
            val setCookie = logoutRes.headers["set-cookie"]?.joinToString(";") ?: ""
            assertTrue("Expected Max-Age=0 in logout Set-Cookie header, got: $setCookie", setCookie.contains("Max-Age=0"))
            assertEquals(401, request(baseUrl, "GET", "/api/me", tempUserToken).code)

            // 11g. Password change invalidates prior session token
            val pwRes = request(baseUrl, "POST", "/api/me/password", opToken, """{"currentPassword":"OpPass123!","newPassword":"OpNewPass456!"}""")
            assertEquals(200, pwRes.code)
            val rotatedToken = JSONObject(pwRes.body).getString("token")
            assertEquals(401, request(baseUrl, "GET", "/api/me", opToken).code)
            assertEquals(200, request(baseUrl, "GET", "/api/me", rotatedToken).code)

            // 12. Static WebUI Assets
            listOf(
                "/",
                "/blockforge-m3-tokens.css",
                "/css/base.css",
                "/css/views.css",
                "/js/core.js",
                "/js/code-editor.js",
                "/js/files-backups.js",
                "/js/events-core.js",
                "/logo.png"
            ).forEach { assetPath ->
                assertEquals("Expected 200 for $assetPath", 200, request(baseUrl, "GET", assetPath).code)
            }
            assertEquals(404, request(baseUrl, "GET", "/../secret").code)
        } finally {
            web.stop()
            tempRoot.deleteRecursively()
        }
    }
}
