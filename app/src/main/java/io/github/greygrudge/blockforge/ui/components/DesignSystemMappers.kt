package io.github.greygrudge.blockforge.ui.components

import io.github.greygrudge.blockforge.designsystem.components.ServerBadgeState
import io.github.greygrudge.blockforge.model.ServerStatus

fun ServerStatus.toBadgeState(): ServerBadgeState = when (this) {
    ServerStatus.RUNNING -> ServerBadgeState.Online
    ServerStatus.STARTING -> ServerBadgeState.Starting
    ServerStatus.STOPPING -> ServerBadgeState.Stopping
    ServerStatus.ERROR -> ServerBadgeState.Error
    ServerStatus.STOPPED,
    ServerStatus.STANDBY -> ServerBadgeState.Offline
}
