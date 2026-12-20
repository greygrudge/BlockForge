package io.github.greygrudge.blockforge.api

import io.github.greygrudge.blockforge.core.CoreLog as Log
import io.github.greygrudge.blockforge.model.DEFAULT_MINECRAFT_FALLBACK_VERSIONS
import io.github.greygrudge.blockforge.model.sortedMinecraftVersionsDescending
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient

class FabricApiClient(
    private val client: OkHttpClient = BlockForgeHttpClient.client,
    private val json: Json = Json { ignoreUnknownKeys = true }
) {
    companion object {
        private const val TAG = "FabricApiClient"
        private const val BASE_URL = "https://meta.fabricmc.net/v2"
    }

    suspend fun getGameVersions(): List<String> = withContext(Dispatchers.IO) {
        try {
            val req = BlockForgeHttpClient.newGetRequest("$BASE_URL/versions/game")
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext DEFAULT_MINECRAFT_FALLBACK_VERSIONS
                val body = resp.body.string()
                val array = json.parseToJsonElement(body).jsonArray
                val stableList = array.mapNotNull {
                    val obj = it.jsonObject
                    if (obj["stable"]?.jsonPrimitive?.content == "true") {
                        obj["version"]?.jsonPrimitive?.content
                    } else null
                }
                if (stableList.isNotEmpty()) return@withContext stableList.sortedMinecraftVersionsDescending()
                DEFAULT_MINECRAFT_FALLBACK_VERSIONS
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to fetch Fabric game versions", e)
            DEFAULT_MINECRAFT_FALLBACK_VERSIONS
        }
    }

    suspend fun getLatestLoaderVersion(): String = withContext(Dispatchers.IO) {
        try {
            val req = BlockForgeHttpClient.newGetRequest("$BASE_URL/versions/loader")
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext "0.16.10"
                val body = resp.body.string()
                val array = json.parseToJsonElement(body).jsonArray
                return@withContext array.firstOrNull()?.jsonObject?.get("version")?.jsonPrimitive?.content ?: "0.16.10"
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to fetch Fabric loader version", e)
            return@withContext "0.16.10"
        }
    }

    suspend fun getLatestInstallerVersion(): String = withContext(Dispatchers.IO) {
        try {
            val req = BlockForgeHttpClient.newGetRequest("$BASE_URL/versions/installer")
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext "1.0.1"
                val body = resp.body.string()
                val array = json.parseToJsonElement(body).jsonArray
                return@withContext array.firstOrNull()?.jsonObject?.get("version")?.jsonPrimitive?.content ?: "1.0.1"
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to fetch Fabric installer version", e)
            return@withContext "1.0.1"
        }
    }

    suspend fun getFabricServerJarUrl(gameVersion: String): String = withContext(Dispatchers.IO) {
        val loader = getLatestLoaderVersion()
        val installer = getLatestInstallerVersion()
        return@withContext "$BASE_URL/versions/loader/$gameVersion/$loader/$installer/server/jar"
    }
}
