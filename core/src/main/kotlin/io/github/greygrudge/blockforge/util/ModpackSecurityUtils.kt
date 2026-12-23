package io.github.greygrudge.blockforge.util

import java.io.File
import java.io.FileInputStream
import java.net.InetAddress
import java.net.URI
import java.security.MessageDigest

/**
 * Shared SSRF and cryptographic hash verification helpers for `.mrpack` modpack downloads.
 */
object ModpackSecurityUtils {
    private val ALLOWED_HOSTS = setOf(
        "cdn.modrinth.com",
        "github.com",
        "raw.githubusercontent.com",
        "objects.githubusercontent.com",
        "gitlab.com"
    )

    fun validateDownloadUrl(rawUrl: String): Result<URI> {
        val uri = try {
            URI(rawUrl.trim())
        } catch (e: Exception) {
            return Result.failure(IllegalArgumentException("Invalid download URL: $rawUrl", e))
        }
        if (!uri.scheme.equals("https", ignoreCase = true)) {
            return Result.failure(IllegalArgumentException("Only HTTPS modpack download URLs are permitted."))
        }
        val host = uri.host?.lowercase()?.trimEnd('.')
            ?: return Result.failure(IllegalArgumentException("Download URL is missing a host."))
        val hostAllowed = ALLOWED_HOSTS.any { allowed -> host == allowed || host.endsWith(".$allowed") }
        if (!hostAllowed) {
            return Result.failure(IllegalArgumentException("Download host '$host' is not in the permitted Modrinth allowlist."))
        }
        val addresses = try {
            InetAddress.getAllByName(host)
        } catch (e: Exception) {
            return Result.failure(IllegalArgumentException("Could not resolve host '$host'.", e))
        }
        if (addresses.isEmpty()) {
            return Result.failure(IllegalArgumentException("Host '$host' did not resolve to any address."))
        }
        for (addr in addresses) {
            if (isBlockedAddress(addr)) {
                return Result.failure(IllegalArgumentException("Host '$host' resolved to a restricted network address."))
            }
        }
        return Result.success(uri)
    }

    fun isBlockedAddress(addr: InetAddress): Boolean {
        return addr.isLoopbackAddress ||
            addr.isSiteLocalAddress ||
            addr.isLinkLocalAddress ||
            addr.isAnyLocalAddress ||
            addr.isMulticastAddress
    }

    fun verifyFileHash(file: File, sha512: String?, sha1: String?): Boolean {
        val expectedAlgo: String
        val expectedHex: String
        when {
            !sha512.isNullOrBlank() -> {
                expectedAlgo = "SHA-512"
                expectedHex = sha512.trim().lowercase()
            }
            !sha1.isNullOrBlank() -> {
                expectedAlgo = "SHA-1"
                expectedHex = sha1.trim().lowercase()
            }
            else -> return false
        }
        return try {
            val digest = MessageDigest.getInstance(expectedAlgo)
            FileInputStream(file).use { input ->
                val buf = ByteArray(65536)
                while (true) {
                    val r = input.read(buf)
                    if (r == -1) break
                    digest.update(buf, 0, r)
                }
            }
            val actualHex = digest.digest().joinToString("") { "%02x".format(it) }
            MessageDigest.isEqual(
                actualHex.toByteArray(Charsets.US_ASCII),
                expectedHex.toByteArray(Charsets.US_ASCII)
            )
        } catch (_: Exception) {
            false
        }
    }
}
