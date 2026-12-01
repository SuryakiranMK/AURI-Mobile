package com.metrolist.shared.ui.mobile

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import com.metrolist.shared.listentogether.ListenTogetherManager
import com.metrolist.shared.ui.listentogether.ListenTogetherScreen

@Composable
internal fun MobileListenTogetherScreen(
    manager: ListenTogetherManager,
    onBack: () -> Unit,
    onCopyText: (String, String) -> Unit,
    onShareText: ((String) -> Unit)?,
    onMessage: (String) -> Unit,
    bottomInset: Dp,
    initialRoomCode: String? = null,
    initialSettings: Boolean = false,
    initialBlockedUsers: Boolean = false,
) {
    ListenTogetherScreen(
        manager = manager,
        onNavigateBack = onBack,
        onNavigateToSettings = {},
        onCopyText = onCopyText,
        onEventMessage = { message, _ -> onMessage(message) },
        bottomInset = bottomInset,
        initialRoomCode = initialRoomCode,
    )
}
