package io.github.greygrudge.blockforge.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Download
import androidx.compose.runtime.Composable
import io.github.greygrudge.blockforge.api.GitHubRelease
import io.github.greygrudge.blockforge.designsystem.components.BlockForgeUpdateDialog

@Composable
fun GitHubUpdateDialog(
    release: GitHubRelease,
    currentVersion: String,
    onDismiss: () -> Unit,
    onDownload: (String) -> Unit,
    onDisableFuturePrompts: () -> Unit
) {
    val hasApk = release.apkDownloadUrl != null

    BlockForgeUpdateDialog(
        latestTag = release.tagName,
        currentVersion = currentVersion,
        releaseName = release.name,
        releaseNotes = release.body,
        downloadLabel = if (hasApk) "Download APK from GitHub" else "Open Release on GitHub",
        downloadIcon = if (hasApk) Icons.Rounded.Download else Icons.AutoMirrored.Rounded.OpenInNew,
        onDownload = { onDownload(release.apkDownloadUrl ?: release.htmlUrl) },
        onDisableFuturePrompts = onDisableFuturePrompts,
        onDismiss = onDismiss
    )
}
