package io.github.greygrudge.blockforge.util

/**
 * Canonical Aikar's G1GC JVM flags and strict allowlist validator for custom server JVM arguments.
 */
object JvmArgsValidator {
    const val AIKAR_FLAGS =
        "-XX:+UseG1GC -XX:+ParallelRefProcEnabled -XX:MaxGCPauseMillis=200 " +
            "-XX:+UnlockExperimentalVMOptions -XX:+DisableExplicitGC -XX:+AlwaysPreTouch " +
            "-XX:G1NewSizePercent=30 -XX:G1MaxNewSizePercent=40 -XX:G1HeapRegionSize=8M " +
            "-XX:G1ReservePercent=20 -XX:G1HeapWastePercent=5 -XX:G1MixedGCCountTarget=4 " +
            "-XX:InitiatingHeapOccupancyPercent=15 -XX:G1MixedGCLiveThresholdPercent=90 " +
            "-XX:G1RSetUpdatingPauseTimePercent=5 -XX:SurvivorRatio=32 -XX:+PerfDisableSharedMem " +
            "-XX:MaxTenuringThreshold=1 -Dusing.aikars.flags=https://mcflags.emc.gs -Daikars.new.flags=true"

    private val SAFE_TOKEN_REGEX = Regex("^-[A-Za-z0-9._:=+/-]+$")
    private val SHELL_META_TOKENS = listOf("`", "\$(", ";", "|", "&", ">", "<", "\r", "\n", "'", "\"", "\\")
    private val BLOCKED_PREFIXES = listOf(
        "-javaagent",
        "-agentlib",
        "-agentpath",
        "-xx:onoutofmemoryerror",
        "-xx:onerror",
        "-xx:errorfile",
        "-xx:heapdumppath",
        "-xx:startflightrecording",
        "-cp",
        "-classpath",
        "--class-path",
        "-xbootclasspath",
        "-jar",
        "--module-path",
        "-p"
    )

    fun validate(rawArgs: String): Result<List<String>> {
        if (rawArgs.isBlank()) return Result.success(emptyList())
        if (SHELL_META_TOKENS.any { rawArgs.contains(it) }) {
            return Result.failure(IllegalArgumentException("JVM arguments contain disallowed shell characters."))
        }
        val tokens = rawArgs.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        for (token in tokens) {
            if (token.startsWith("@")) {
                return Result.failure(IllegalArgumentException("Argfile references (@file) are not allowed in JVM arguments."))
            }
            if (!SAFE_TOKEN_REGEX.matches(token)) {
                return Result.failure(IllegalArgumentException("Disallowed JVM argument token: $token"))
            }
            val lower = token.lowercase()
            if (BLOCKED_PREFIXES.any { prefix ->
                    lower == prefix || lower.startsWith("$prefix:") || lower.startsWith("$prefix=") || lower.startsWith("$prefix/")
                }
            ) {
                return Result.failure(IllegalArgumentException("Disallowed JVM flag for security reasons: $token"))
            }
        }
        return Result.success(tokens)
    }
}
