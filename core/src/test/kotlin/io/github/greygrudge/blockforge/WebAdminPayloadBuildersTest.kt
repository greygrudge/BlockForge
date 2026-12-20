package io.github.greygrudge.blockforge

import io.github.greygrudge.blockforge.api.GitHubRelease
import io.github.greygrudge.blockforge.api.UpdateCheckResult
import io.github.greygrudge.blockforge.model.ChangelogPlatform
import io.github.greygrudge.blockforge.model.ConsoleMacro
import io.github.greygrudge.blockforge.model.MinecraftServer
import io.github.greygrudge.blockforge.model.ServerType
import io.github.greygrudge.blockforge.net.http.WebAdminPayloadBuilders
import io.github.greygrudge.blockforge.net.http.WebSharePublicInfo
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WebAdminPayloadBuildersTest {

    @Test
    fun `buildAboutJson includes open-source GitHub links and empty supporters`() {
        val obj = Json.parseToJsonElement(
            WebAdminPayloadBuilders.buildAboutJson(
                platform = ChangelogPlatform.ANDROID,
                versionName = "1.0.0",
                versionCode = 1
            )
        ).jsonObject

        assertFalse(obj.containsKey("isPlayStore"))
        assertTrue(obj["links"]!!.jsonObject.containsKey("githubRepo"))
        assertTrue(obj["links"]!!.jsonObject.containsKey("githubIssues"))
        assertTrue(obj["links"]!!.jsonObject.containsKey("githubReleases"))
        assertFalse(obj["links"]!!.jsonObject.containsKey("patreon"))
        assertFalse(obj["links"]!!.jsonObject.containsKey("buyMeACoffee"))
        assertTrue(obj["supporters"]!!.jsonArray.isEmpty())
    }

    @Test
    fun `buildWhatsNewJson serializes features and flags`() {
        val obj = Json.parseToJsonElement(
            WebAdminPayloadBuilders.buildWhatsNewJson(
                platform = ChangelogPlatform.LINUX,
                showOnUpdateEnabled = false,
                lastSeenVersion = "1.0",
                shouldAutoShow = true
            )
        ).jsonObject

        assertFalse(obj["showOnUpdateEnabled"]!!.jsonPrimitive.boolean)
        assertEquals("1.0", obj["lastSeenVersion"]!!.jsonPrimitive.content)
        assertTrue(obj["shouldAutoShow"]!!.jsonPrimitive.boolean)
        assertTrue(obj["features"]!!.jsonArray.isNotEmpty())
    }

    @Test
    fun `buildUpdateCheckJson handles update states`() {
        val available = WebAdminPayloadBuilders.buildUpdateCheckJson(
            result = UpdateCheckResult.UpdateAvailable(
                GitHubRelease(
                    tagName = "v1.1.0",
                    name = "BlockForge 1.1.0",
                    body = "Release notes",
                    htmlUrl = "https://github.com/greygrudge/BlockForge/releases/tag/v1.1.0",
                    publishedAt = "2026-12-20T00:00:00Z",
                    apkDownloadUrl = null
                )
            ),
            currentVersion = "1.0.0"
        )
        val availableObj = Json.parseToJsonElement(available).jsonObject
        assertEquals("UPDATE_AVAILABLE", availableObj["status"]!!.jsonPrimitive.content)
        assertEquals("v1.1.0", availableObj["latestTag"]!!.jsonPrimitive.content)

        val upToDateObj = Json.parseToJsonElement(
            WebAdminPayloadBuilders.buildUpdateCheckJson(
                result = UpdateCheckResult.UpToDate(currentVersion = "1.0.0", latestTag = "v1.0.0"),
                currentVersion = "1.0.0"
            )
        ).jsonObject
        assertEquals("UP_TO_DATE", upToDateObj["status"]!!.jsonPrimitive.content)
    }

    @Test
    fun `parseConsoleMacrosJson and buildConsoleMacrosJson round trip cleanly`() {
        val raw = """
            {
              "macros": [
                {"id": "", "label": " Day ", "command": "/time set day", "autoExecute": true},
                {"id": "bad", "label": "   ", "command": "/say hi"},
                {"id": "custom1", "label": "Save", "command": "/save-all", "autoExecute": false}
              ]
            }
        """.trimIndent()

        val parsed = WebAdminPayloadBuilders.parseConsoleMacrosJson(raw)
        assertEquals(2, parsed.size)
        assertEquals("Day", parsed[0].label)
        assertTrue(parsed[0].id.length == 8)
        assertEquals("custom1", parsed[1].id)
        assertFalse(parsed[1].autoExecute)

        val serialized = WebAdminPayloadBuilders.buildConsoleMacrosJson(parsed)
        val reparsed = WebAdminPayloadBuilders.parseConsoleMacrosJson(serialized)
        assertEquals(parsed, reparsed)
        assertTrue(WebAdminPayloadBuilders.parseConsoleMacrosJson("not-json").isEmpty())
    }

    @Test
    fun `buildServerShareJson builds LAN and connected public payloads with QR SVG`() {
        val server = MinecraftServer(
            id = "srv-1",
            name = "Survival SMP",
            type = ServerType.PAPER,
            version = "1.21.4",
            port = 25565
        )
        val json = WebAdminPayloadBuilders.buildServerShareJson(
            server = server,
            localIp = "192.168.1.50",
            publicInfo = WebSharePublicInfo(
                available = true,
                status = "connected",
                method = "Bore",
                host = "bore.pub",
                port = 31234,
                address = "bore.pub:31234",
                panelUrl = ""
            )
        )
        val obj = Json.parseToJsonElement(json).jsonObject
        assertEquals("Survival SMP", obj["serverName"]!!.jsonPrimitive.content)
        assertFalse(obj["supportsBedrock"]!!.jsonPrimitive.boolean)
        val lan = obj["lan"]!!.jsonObject
        assertTrue(lan["available"]!!.jsonPrimitive.boolean)
        assertEquals("192.168.1.50:25565", lan["address"]!!.jsonPrimitive.content)
        assertFalse(lan["bedrockAvailable"]!!.jsonPrimitive.boolean)
        assertEquals(0, lan["bedrockPort"]!!.jsonPrimitive.int)
        assertEquals("", lan["qrSvg"]!!.jsonPrimitive.content)
        assertFalse(lan["inviteText"]!!.jsonPrimitive.content.contains("Bedrock Address"))

        val pub = obj["public"]!!.jsonObject
        assertTrue(pub["available"]!!.jsonPrimitive.boolean)
        assertEquals("bore.pub:31234", pub["address"]!!.jsonPrimitive.content)
        assertEquals(31234, pub["port"]!!.jsonPrimitive.int)
        assertFalse(pub["bedrockAvailable"]!!.jsonPrimitive.boolean)
        assertEquals("", pub["qrSvg"]!!.jsonPrimitive.content)
    }
}
