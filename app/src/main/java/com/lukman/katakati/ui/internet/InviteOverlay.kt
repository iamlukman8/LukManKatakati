package com.lukman.katakati.ui.internet

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lukman.katakati.i18n.LocalStrings
import com.lukman.katakati.online.GameInvite
import com.lukman.katakati.ui.appContainer
import com.lukman.katakati.ui.components.ConfirmDialog

/**
 * Pops up anywhere in the app when a friend invites this player to a game
 * (but not in the middle of a game or lobby). Invites also stay listed on the online screen.
 */
@Composable
fun InviteOverlay(suppressed: Boolean, onJoin: (GameInvite) -> Unit) {
    val s = LocalStrings.current
    val online = appContainer().online
    val invites by online.invites.collectAsStateWithLifecycle()
    var handled by remember { mutableStateOf(setOf<String>()) }

    val invite = invites.firstOrNull { it.roomId !in handled }
    if (suppressed || invite == null) return
    ConfirmDialog(
        title = s.inviteDialogTitle,
        message = s.inviteDialogText(invite.fromName, invite.fromUsername),
        confirmText = s.join,
        dismissText = s.notNow,
        onConfirm = {
            handled = handled + invite.roomId
            onJoin(invite)
        },
        onDismiss = { handled = handled + invite.roomId },
    )
}
