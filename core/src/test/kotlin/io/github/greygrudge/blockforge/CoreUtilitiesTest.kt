package io.github.greygrudge.blockforge

import io.github.greygrudge.blockforge.engine.ProxyConfigWriter
import io.github.greygrudge.blockforge.engine.TaskScheduleEvaluator
import io.github.greygrudge.blockforge.model.MinecraftServer
import io.github.greygrudge.blockforge.model.ProxyRoute
import io.github.greygrudge.blockforge.model.ProxyServerConfig
import io.github.greygrudge.blockforge.model.ScheduleFrequency
import io.github.greygrudge.blockforge.model.ScheduledTask
import io.github.greygrudge.blockforge.model.ScheduledTaskType
import io.github.greygrudge.blockforge.model.ServerType
import io.github.greygrudge.blockforge.net.http.WebHttpUtils
import io.github.greygrudge.blockforge.util.FileStorageUtils
import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CoreUtilitiesTest {

    @Test
    fun proxyConfigWriterGeneratesVelocityFiles() {
        val tempDir = Files.createTempDirectory("proxy_writer_test").toFile()
        try {
            val lobby = MinecraftServer(id = "srv-1", name = "Lobby", type = ServerType.PAPER, version = "1.21.4", port = 25566)
            val proxy = MinecraftServer(
                id = "proxy-1",
                name = "Velocity",
                type = ServerType.VELOCITY,
                version = "3.4.0",
                port = 25565,
                proxyConfig = ProxyServerConfig(
                    routes = listOf(ProxyRoute(alias = "Lobby 1", targetServerId = "srv-1", port = 25566))
                )
            )

            val result = ProxyConfigWriter.generateProxyConfigs(proxy, proxy.proxyConfig, tempDir, listOf(lobby, proxy))
            assertTrue(File(tempDir, "velocity.toml").exists())
            assertTrue(File(tempDir, "forwarding.secret").exists())
            assertEquals("lobby-1", result.routes.first().alias)
            assertTrue(File(tempDir, "velocity.toml").readText().contains("lobby-1 = \"127.0.0.1:25566\""))
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun taskScheduleEvaluatorHandlesIntervalAndCommands() {
        val now = 1_700_000_000_000L
        val task = ScheduledTask(
            id = "t1",
            serverId = "srv-1",
            name = "Backup",
            taskType = ScheduledTaskType.WORLD_BACKUP,
            frequency = ScheduleFrequency.INTERVAL,
            intervalMinutes = 15,
            lastRunTimestamp = now - 20 * 60_000L,
            nextRunTimestamp = now - 1000L
        )
        assertTrue(TaskScheduleEvaluator.isTaskDue(task, now))
        assertEquals(now + 15 * 60_000L, TaskScheduleEvaluator.calculateNextRun(task, now))
        assertEquals("say Restarting", TaskScheduleEvaluator.formatBroadcastCommand("Restarting"))
        assertEquals("say Restarting", TaskScheduleEvaluator.formatBroadcastCommand("/say Restarting"))
        assertEquals("save-all", TaskScheduleEvaluator.formatCustomCommand("/save-all"))
    }

    @Test
    fun fileStorageUtilsEnforcesSiblingSafeContainment() {
        val root = Files.createTempDirectory("path_safe_root").toFile()
        val sibling = File(root.parentFile, "${root.name}_sibling")
        try {
            assertTrue(FileStorageUtils.isValidServerId("server-1"))
            assertFalse(FileStorageUtils.isValidServerId("../etc"))
            assertTrue(FileStorageUtils.isPathInside(File(root, "plugins/test.jar"), root))
            assertFalse(FileStorageUtils.isPathInside(sibling, root))
            assertNotNull(FileStorageUtils.resolveSafeChild(root, "world.zip"))
            assertNull(FileStorageUtils.resolveSafeChild(root, "../secret.txt"))
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun webHttpUtilsResolvesModularStaticAssetsSafely() {
        assertEquals("index.html", WebHttpUtils.resolveStaticAssetName("/"))
        assertEquals("js/core.js", WebHttpUtils.resolveStaticAssetName("/js/core.js"))
        assertEquals("css/base.css", WebHttpUtils.resolveStaticAssetName("/css/base.css"))
        assertEquals("application/javascript; charset=utf-8", WebHttpUtils.contentTypeForAsset("js/core.js"))
        assertEquals("text/css; charset=utf-8", WebHttpUtils.contentTypeForAsset("css/base.css"))
        assertNull(WebHttpUtils.resolveStaticAssetName("/js/../secret.js"))
        assertNull(WebHttpUtils.resolveStaticAssetName("/css/Sub/bad.css"))
    }

    @Test
    fun webHttpUtilsLoadsCoreWebAdminAssets() {
        assertNotNull(WebHttpUtils.loadWebAdminAsset("index.html"))
        assertNotNull(WebHttpUtils.loadWebAdminAsset("blockforge-m3-tokens.css"))
        assertNotNull(WebHttpUtils.loadWebAdminAsset("css/base.css"))
        assertNotNull(WebHttpUtils.loadWebAdminAsset("js/core.js"))
        assertNull(WebHttpUtils.loadWebAdminAsset("does-not-exist.txt"))
    }

    @Test
    fun duplicateFileSafeCreatesNumberedCopiesInsideRootOnly() {
        val root = Files.createTempDirectory("blockforge_dup_test").toFile()
        val outside = Files.createTempFile("blockforge_outside", ".txt").toFile()
        try {
            val original = File(root, "config.yml").apply { writeText("port: 25565\n") }
            val copy1 = FileStorageUtils.duplicateFileSafe(root, original)
            val copy2 = FileStorageUtils.duplicateFileSafe(root, original)
            assertNotNull(copy1)
            assertNotNull(copy2)
            assertEquals("config_copy.yml", copy1!!.name)
            assertEquals("config_copy2.yml", copy2!!.name)
            assertEquals("port: 25565\n", copy1.readText())
            assertEquals("port: 25565\n", copy2.readText())

            val extensionless = File(root, "README").apply { writeText("hi") }
            val copyExtless = FileStorageUtils.duplicateFileSafe(root, extensionless)
            assertEquals("README_copy", copyExtless?.name)

            val folder = File(root, "plugins").apply { mkdirs() }
            assertNull(FileStorageUtils.duplicateFileSafe(root, folder))
            assertNull(FileStorageUtils.duplicateFileSafe(root, outside))
        } finally {
            outside.delete()
            root.deleteRecursively()
        }
    }

    @Test
    fun fileStorageUtilsValidatesWorldNamesAndRejectsDotOrCrlf() {
        val root = Files.createTempDirectory("blockforge_world_safe").toFile()
        try {
            assertNull(FileStorageUtils.resolveSafeChild(root, "."))
            assertNull(FileStorageUtils.resolveSafeChild(root, ".."))
            assertNull(FileStorageUtils.resolveSafeChild(root, "bad\r\nname.txt"))
            assertTrue(FileStorageUtils.isValidWorldName("world"))
            assertTrue(FileStorageUtils.isValidWorldName("my_smp-2026"))
            assertFalse(FileStorageUtils.isValidWorldName(""))
            assertFalse(FileStorageUtils.isValidWorldName("."))
            assertFalse(FileStorageUtils.isValidWorldName(".."))
            assertFalse(FileStorageUtils.isValidWorldName("../evil"))
            assertFalse(FileStorageUtils.isValidWorldName("world/sub"))
            assertFalse(FileStorageUtils.isValidWorldName("world\\sub"))
            assertFalse(FileStorageUtils.isValidWorldName("world\nname"))
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun extractZipSafeBlocksZipSlipAndEnforcesEntryAndByteLimits() {
        val root = Files.createTempDirectory("blockforge_zip_cap").toFile()
        val zipFile = File(root, "test.zip")
        val outDir = File(root, "out").apply { mkdirs() }
        try {
            java.util.zip.ZipOutputStream(zipFile.outputStream()).use { zos ->
                zos.putNextEntry(java.util.zip.ZipEntry("safe.txt"))
                zos.write("hello world".toByteArray())
                zos.closeEntry()
                zos.putNextEntry(java.util.zip.ZipEntry("../../escape.txt"))
                zos.write("evil".toByteArray())
                zos.closeEntry()
            }
            val slipResult = FileStorageUtils.extractZipSafe(zipFile, outDir)
            assertTrue("Expected Zip-Slip entry to be rejected", slipResult.isFailure)

            val manyZip = File(root, "many.zip")
            java.util.zip.ZipOutputStream(manyZip.outputStream()).use { zos ->
                for (i in 1..5) {
                    zos.putNextEntry(java.util.zip.ZipEntry("f$i.txt"))
                    zos.write("12345".toByteArray())
                    zos.closeEntry()
                }
            }
            assertTrue(FileStorageUtils.extractZipSafe(manyZip, File(root, "out2"), maxEntries = 3).isFailure)
            assertTrue(FileStorageUtils.extractZipSafe(manyZip, File(root, "out3"), maxTotalBytes = 10).isFailure)
            val okCount = FileStorageUtils.extractZipSafe(manyZip, File(root, "out4"), maxEntries = 10, maxTotalBytes = 1024).getOrThrow()
            assertEquals(5, okCount)
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun webHttpUtilsEnforcesLineCapHeaderSanitizationCsrfAndProxyTrust() {
        val longBytes = ("A".repeat(100) + "\r\n").toByteArray(Charsets.ISO_8859_1)
        val failed = runCatching { WebHttpUtils.readAsciiLine(longBytes.inputStream(), maxLength = 32) }
        assertTrue("Expected oversized HTTP line to throw", failed.isFailure)
        assertEquals("hello", WebHttpUtils.readAsciiLine("hello\r\n".byteInputStream(Charsets.ISO_8859_1)))

        val cleanName = WebHttpUtils.sanitizeContentDispositionFilename("evil\r\n\";/\\name.zip")
        assertFalse(cleanName.contains('\r') || cleanName.contains('\n') || cleanName.contains('"') || cleanName.contains(';'))

        assertEquals("10.0.0.5", WebHttpUtils.resolveEffectiveIp("10.0.0.5", "1.2.3.4", trustProxy = true))
        assertEquals("127.0.0.1", WebHttpUtils.resolveEffectiveIp("127.0.0.1", "1.2.3.4", trustProxy = false))
        assertEquals("1.2.3.4", WebHttpUtils.resolveEffectiveIp("127.0.0.1", "9.9.9.9, 1.2.3.4", trustProxy = true))

        assertTrue(WebHttpUtils.isCsrfOriginAllowed("POST", mapOf("origin" to "https://evil.example", "host" to "127.0.0.1:8080"), usedCookieAuth = false))
        assertTrue(WebHttpUtils.isCsrfOriginAllowed("GET", mapOf("sec-fetch-site" to "cross-site"), usedCookieAuth = true))
        assertFalse(WebHttpUtils.isCsrfOriginAllowed("POST", mapOf("sec-fetch-site" to "cross-site"), usedCookieAuth = true))
        assertFalse(WebHttpUtils.isCsrfOriginAllowed("POST", mapOf("origin" to "https://evil.example", "host" to "127.0.0.1:8080"), usedCookieAuth = true))
        assertTrue(WebHttpUtils.isCsrfOriginAllowed("POST", mapOf("origin" to "http://127.0.0.1:8080", "host" to "127.0.0.1:8080", "sec-fetch-site" to "same-origin"), usedCookieAuth = true))
    }

    @Test
    fun auditLogCsvExporterNeutralizesFormulaInjection() {
        val entries = listOf(
            io.github.greygrudge.blockforge.auth.AuditLogEntry(
                id = "a1",
                timestamp = 1_700_000_000_000L,
                username = "=cmd|'/C calc'!A0",
                role = "+OWNER",
                action = "-DELETE",
                target = "@sheet",
                details = "\t=SUM(A1:A2)",
                clientIp = "\r127.0.0.1"
            )
        )
        val csv = io.github.greygrudge.blockforge.auth.AuditLogCsvExporter.toCsv(entries)
        assertTrue(csv.contains("\"'=cmd|'/C calc'!A0\""))
        assertTrue(csv.contains("\"'+OWNER\""))
        assertTrue(csv.contains("\"'-DELETE\""))
        assertTrue(csv.contains("\"'@sheet\""))
        assertTrue(csv.contains("\"'\t=SUM(A1:A2)\""))
        assertTrue(csv.contains("\"'\r127.0.0.1\""))
    }
}
