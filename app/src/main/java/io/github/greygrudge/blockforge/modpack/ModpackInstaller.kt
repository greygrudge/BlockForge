package io.github.greygrudge.blockforge.modpack

import android.content.Context
import android.net.Uri
import android.util.Log
import io.github.greygrudge.blockforge.api.BlockForgeHttpClient
import io.github.greygrudge.blockforge.util.ModpackSecurityUtils
import io.github.greygrudge.blockforge.util.ServerModFilter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.util.zip.ZipInputStream

class ModpackInstaller {
    companion object {
        private const val TAG = "ModpackInstaller"
        private const val MAX_INDEX_BYTES = 4 * 1024 * 1024
        private val json = Json { ignoreUnknownKeys = true }
    }

    suspend fun readMetadata(context: Context, uri: Uri): Result<ModpackIndex> = withContext(Dispatchers.IO) {
        try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val indexJson = extractIndexJsonFromStream(stream)
                    ?: return@withContext Result.failure(IllegalArgumentException("modrinth.index.json not found in archive."))
                val index = json.decodeFromString<ModpackIndex>(indexJson)
                Result.success(index)
            } ?: Result.failure(IllegalArgumentException("Cannot open file stream."))
        } catch (e: Exception) {
            Log.e(TAG, "Failed reading modpack metadata: ${e.message}")
            Result.failure(e)
        }
    }

    suspend fun installModpack(
        context: Context,
        uri: Uri,
        serverDir: File,
        onProgress: (ModpackInstallProgress) -> Unit
    ): Result<ModpackIndex> = installModpackFromStream(
        streamProvider = { context.contentResolver.openInputStream(uri) },
        serverDir = serverDir,
        onProgress = onProgress
    )

    suspend fun installModpackFromFile(
        mrpackFile: File,
        serverDir: File,
        onProgress: (ModpackInstallProgress) -> Unit
    ): Result<ModpackIndex> = installModpackFromStream(
        streamProvider = { mrpackFile.inputStream() },
        serverDir = serverDir,
        onProgress = onProgress
    )

    private suspend fun installModpackFromStream(
        streamProvider: () -> InputStream?,
        serverDir: File,
        onProgress: (ModpackInstallProgress) -> Unit
    ): Result<ModpackIndex> = withContext(Dispatchers.IO) {
        try {
            onProgress(ModpackInstallProgress("Reading Modpack Metadata", "modrinth.index.json", 0, 1, 0f))

            val serverCanonPrefix = serverDir.canonicalPath + File.separator
            fun safeTarget(relativePath: String): File {
                val target = File(serverDir, relativePath)
                if (!target.canonicalPath.startsWith(serverCanonPrefix)) {
                    throw SecurityException("Modpack entry escapes server directory: $relativePath")
                }
                val relName = target.canonicalPath.removePrefix(serverCanonPrefix).replace('\\', '/')
                if (relName == "server_config.json" || relName == "server_config.json.tmp") {
                    throw SecurityException("Modpack entry cannot overwrite protected file: $relativePath")
                }
                return target
            }

            // First pass: extract modrinth.index.json and apply overrides
            var modpackIndex: ModpackIndex? = null
            streamProvider()?.use { stream ->
                ZipInputStream(stream).use { zipIn ->
                    var entry = zipIn.nextEntry
                    while (entry != null) {
                        val name = entry.name.replace('\\', '/')
                        if (name == "modrinth.index.json") {
                            val jsonStr = readBoundedUtf8(zipIn, MAX_INDEX_BYTES)
                            modpackIndex = json.decodeFromString<ModpackIndex>(jsonStr)
                        } else if (name.startsWith("overrides/") && !entry.isDirectory) {
                            val relativePath = name.removePrefix("overrides/")
                            val targetFile = safeTarget(relativePath)
                            targetFile.parentFile?.mkdirs()
                            FileOutputStream(targetFile).use { out ->
                                zipIn.copyTo(out)
                            }
                        } else if (name.startsWith("server-overrides/") && !entry.isDirectory) {
                            val relativePath = name.removePrefix("server-overrides/")
                            val targetFile = safeTarget(relativePath)
                            targetFile.parentFile?.mkdirs()
                            FileOutputStream(targetFile).use { out ->
                                zipIn.copyTo(out)
                            }
                        }
                        zipIn.closeEntry()
                        entry = zipIn.nextEntry
                    }
                }
            }

            val index = modpackIndex ?: return@withContext Result.failure(
                IllegalArgumentException("Invalid .mrpack archive: modrinth.index.json is missing.")
            )

            // Filter server-compatible files to download
            val filesToDownload = index.files.filter { it.isServerCompatible && it.downloads.isNotEmpty() }
            val totalCount = filesToDownload.size

            Log.i(TAG, "Installing Modpack '${index.name}' with ${filesToDownload.size} server mods")

            File(serverDir, "mods").apply { if (!exists()) mkdirs() }

            // Download mod files
            for ((idx, fileEntry) in filesToDownload.withIndex()) {
                val fileName = File(fileEntry.path).name
                val targetFile = safeTarget(fileEntry.path)
                targetFile.parentFile?.mkdirs()

                val currentIdx = idx + 1
                val progressRatio = currentIdx.toFloat() / totalCount.toFloat()
                onProgress(
                    ModpackInstallProgress(
                        stage = "Downloading Mods",
                        currentItem = fileName,
                        currentCount = currentIdx,
                        totalCount = totalCount,
                        progress = progressRatio
                    )
                )

                val sha512 = fileEntry.hashes["sha512"]
                val sha1 = fileEntry.hashes["sha1"]
                if (sha512.isNullOrBlank() && sha1.isNullOrBlank()) {
                    Log.w(TAG, "Skipping $fileName: missing SHA-512/SHA-1 hash in modpack index")
                    continue
                }

                var downloaded = false
                for (downloadUrl in fileEntry.downloads) {
                    val urlCheck = ModpackSecurityUtils.validateDownloadUrl(downloadUrl)
                    if (urlCheck.isFailure) {
                        Log.w(TAG, "Rejected modpack download URL '$downloadUrl': ${urlCheck.exceptionOrNull()?.message}")
                        continue
                    }
                    try {
                        val req = BlockForgeHttpClient.newGetRequest(downloadUrl)
                        BlockForgeHttpClient.client.newCall(req).execute().use { resp ->
                            if (resp.isSuccessful) {
                                val body = resp.body
                                body.byteStream().use { input ->
                                    FileOutputStream(targetFile).use { output ->
                                        input.copyTo(output)
                                    }
                                }

                                if (!ModpackSecurityUtils.verifyFileHash(targetFile, sha512, sha1)) {
                                    Log.w(TAG, "Hash mismatch for $fileName, removing file and attempting fallback")
                                    targetFile.delete()
                                    return@use
                                }

                                downloaded = true
                            }
                        }
                        if (downloaded) break
                    } catch (e: Exception) {
                        targetFile.delete()
                        Log.w(TAG, "Download attempt failed for $downloadUrl: ${e.message}")
                    }
                }

                if (!downloaded && !targetFile.exists()) {
                    Log.w(TAG, "Could not download mod $fileName from any permitted mirror")
                }
            }

            onProgress(ModpackInstallProgress("Filtering Client-Only Mods", index.name, totalCount, totalCount, 0.98f))
            ServerModFilter.disableClientOnlyMods(serverDir)

            onProgress(ModpackInstallProgress("Complete", index.name, totalCount, totalCount, 1f))
            Result.success(index)
        } catch (e: Exception) {
            Log.e(TAG, "Modpack installation failed: ${e.message}", e)
            Result.failure(e)
        }
    }

    private fun extractIndexJsonFromStream(stream: InputStream): String? {
        ZipInputStream(stream).use { zipIn ->
            var entry = zipIn.nextEntry
            while (entry != null) {
                if (entry.name.replace('\\', '/') == "modrinth.index.json") {
                    return readBoundedUtf8(zipIn, MAX_INDEX_BYTES)
                }
                zipIn.closeEntry()
                entry = zipIn.nextEntry
            }
        }
        return null
    }

    private fun readBoundedUtf8(input: InputStream, maxBytes: Int): String {
        val baos = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0
        while (true) {
            val read = input.read(buf)
            if (read == -1) break
            total += read
            if (total > maxBytes) {
                throw SecurityException("modrinth.index.json exceeds maximum allowed size ($maxBytes bytes)")
            }
            baos.write(buf, 0, read)
        }
        return baos.toString(Charsets.UTF_8.name())
    }
}

