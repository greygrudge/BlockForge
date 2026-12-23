package io.github.greygrudge.blockforge.desktop.ui.modals

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.greygrudge.blockforge.designsystem.components.BlockForgeUpdateDialog
import io.github.greygrudge.blockforge.desktop.ui.DesktopModal
import io.github.greygrudge.blockforge.desktop.ui.DesktopViewModel
import io.github.greygrudge.blockforge.model.BlockForgeAboutData

@Composable
fun DesktopModalOverlay(
    viewModel: DesktopViewModel,
    modal: DesktopModal
) {
    val availableUpdate by viewModel.availableUpdate.collectAsState()
    if (modal == DesktopModal.NONE) {
        availableUpdate?.let { release ->
            BlockForgeUpdateDialog(
                latestTag = release.tagName,
                currentVersion = BlockForgeAboutData.APP_VERSION,
                releaseName = release.name,
                releaseNotes = release.body,
                downloadLabel = "Open Release",
                onDownload = {
                    viewModel.openUrlInBrowser(release.htmlUrl)
                    viewModel.dismissUpdateDialog()
                },
                onSkipVersion = { viewModel.skipUpdateVersion(release.tagName) },
                onDisableFuturePrompts = { viewModel.disableUpdatePrompts() },
                disablePromptsLabel = "Disable Auto-Check",
                onDismiss = { viewModel.dismissUpdateDialog() }
            )
        }
        return
    }

    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(modal) {
        runCatching { focusRequester.requestFocus() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.65f))
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown && event.key == Key.Escape) {
                    viewModel.openModal(DesktopModal.NONE)
                    true
                } else {
                    false
                }
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            ),
        contentAlignment = Alignment.Center
    ) {
        when (modal) {
            DesktopModal.CREATE_SERVER -> CreateServerModal(viewModel)
            DesktopModal.IMPORT_SERVER -> ImportServerZipModal(viewModel)
            DesktopModal.HOST_TOOLS -> DesktopAppSettingsModal(viewModel)
            DesktopModal.USERS_AUDIT -> UsersAndAuditModal(viewModel)
            DesktopModal.ABOUT_CREDITS -> DesktopAboutAndCreditsModal(viewModel)
            DesktopModal.WHATS_NEW -> DesktopWhatsNewModal(viewModel)
            DesktopModal.NONE -> {}
        }
    }
}

@Composable
internal fun DesktopM3ModalSurface(
    width: Dp,
    height: Dp? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val sizeMod = if (height != null) {
        Modifier.padding(24.dp).widthIn(max = width).fillMaxWidth().heightIn(max = height)
    } else {
        Modifier.padding(24.dp).widthIn(max = width).fillMaxWidth()
    }
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = colorScheme.surfaceContainerHigh,
        contentColor = colorScheme.onSurface,
        border = null,
        modifier = sizeMod
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            content = content
        )
    }
}

