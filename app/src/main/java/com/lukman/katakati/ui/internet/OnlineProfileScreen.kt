package com.lukman.katakati.ui.internet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.lukman.katakati.i18n.LocalStrings
import com.lukman.katakati.online.AccountError
import com.lukman.katakati.online.OnlineRepository
import com.lukman.katakati.online.Presence
import com.lukman.katakati.online.Relation
import com.lukman.katakati.online.UserProfile
import com.lukman.katakati.online.Usernames
import com.lukman.katakati.ui.appViewModel
import com.lukman.katakati.ui.components.ConfirmDialog
import com.lukman.katakati.ui.components.Panel
import com.lukman.katakati.ui.components.ScreenFrame
import com.lukman.katakati.ui.components.TableButton
import com.lukman.katakati.ui.theme.TableColors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProfileUi(
    val loaded: Boolean = false,
    val profile: UserProfile? = null,
    val presence: Presence = Presence(),
)

class OnlineProfileViewModel(private val online: OnlineRepository, val uid: String) : ViewModel() {
    val isMe: Boolean get() = online.me?.uid == uid

    val ui: StateFlow<ProfileUi> = combine(online.profileFlow(uid), online.presenceFlow(uid)) { profile, presence ->
        ProfileUi(loaded = true, profile = profile, presence = presence)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfileUi())

    /** Changes whenever friends or requests change, so the action button stays right. */
    val relation: StateFlow<Relation> =
        combine(online.friends, online.incomingRequests, online.sentRequests) { _, _, _ -> online.relationTo(uid) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), online.relationTo(uid))

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _error = MutableStateFlow<AccountError?>(null)
    val error: StateFlow<AccountError?> = _error.asStateFlow()

    private val _saved = MutableStateFlow(false)
    val saved: StateFlow<Boolean> = _saved.asStateFlow()

    fun saveName(name: String) = act { online.updateDisplayName(name).also { if (it == null) _saved.value = true } }

    fun addFriend(profile: UserProfile) = act { online.sendFriendRequest(profile) }

    fun cancelRequest() = act { online.cancelRequest(uid) }

    fun removeFriend() = act { online.removeFriend(uid) }

    fun signOut() = online.signOut()

    fun clearSaved() = _saved.update { false }

    private fun act(block: suspend () -> AccountError?) {
        if (_busy.value) return
        _busy.value = true
        _error.value = null
        viewModelScope.launch {
            _error.value = block()
            _busy.value = false
        }
    }
}

@Composable
fun OnlineProfileScreen(uid: String, onBack: () -> Unit, onSignedOut: () -> Unit) {
    val s = LocalStrings.current
    val vm = appViewModel { OnlineProfileViewModel(it.online, uid) }
    val ui by vm.ui.collectAsStateWithLifecycle()
    val relation by vm.relation.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val saved by vm.saved.collectAsStateWithLifecycle()
    var confirmRemove by remember { mutableStateOf(false) }
    var confirmSignOut by remember { mutableStateOf(false) }

    ScreenFrame(title = s.profileTitle, onBack = onBack) {
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val profile = ui.profile
            if (!ui.loaded) {
                CircularProgressIndicator(color = TableColors.Gold, modifier = Modifier.padding(24.dp))
            } else if (profile == null) {
                Text(s.profileNotFound, color = TableColors.Cream, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(24.dp))
            } else {
                val me = vm.isMe
                OnlineAvatar(profile.displayName, profile.uid, if (me) null else ui.presence, 84.dp)
                Spacer(Modifier.height(10.dp))
                Text(profile.displayName, color = TableColors.Cream, fontSize = 24.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                Text("@${profile.username}", color = TableColors.GoldLight, style = MaterialTheme.typography.titleSmall)
                if (!me) {
                    Text(
                        s.presenceText(ui.presence),
                        color = if (ui.presence.online) OnlineGreen else TableColors.Cream.copy(alpha = 0.65f),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Spacer(Modifier.height(14.dp))
                StatsRow(profile)
                if (profile.createdAt > 0) {
                    Spacer(Modifier.height(8.dp))
                    Text(s.memberSince(s.formatDate(profile.createdAt)), color = TableColors.Cream.copy(alpha = 0.6f), style = MaterialTheme.typography.bodySmall)
                }
                Spacer(Modifier.height(16.dp))
                val e = error
                if (e != null) {
                    ErrorText(s.accountErrorText(e))
                    Spacer(Modifier.height(8.dp))
                }
                if (me) {
                    EditName(profile, busy, saved, vm)
                    Spacer(Modifier.height(16.dp))
                    TableButton(s.signOut, { confirmSignOut = true }, Modifier.fillMaxWidth(), icon = Icons.AutoMirrored.Filled.Logout)
                } else {
                    when (relation) {
                        Relation.FRIEND -> TableButton(
                            s.removeFriend, { confirmRemove = true }, Modifier.fillMaxWidth(),
                            icon = Icons.Filled.PersonRemove, enabled = !busy,
                        )
                        Relation.REQUEST_SENT -> {
                            Text(s.requestSent, color = TableColors.Cream.copy(alpha = 0.75f), style = MaterialTheme.typography.bodyMedium)
                            Spacer(Modifier.height(8.dp))
                            TableButton(s.cancelRequest, vm::cancelRequest, Modifier.fillMaxWidth(), enabled = !busy)
                        }
                        Relation.REQUEST_RECEIVED -> TableButton(
                            s.acceptRequest, { vm.addFriend(profile) }, Modifier.fillMaxWidth(),
                            icon = Icons.Filled.Check, primary = true, enabled = !busy,
                        )
                        Relation.NONE -> TableButton(
                            s.addFriend, { vm.addFriend(profile) }, Modifier.fillMaxWidth(),
                            icon = Icons.Filled.PersonAdd, primary = true, enabled = !busy,
                        )
                        Relation.SELF -> Unit
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (confirmRemove) {
        val name = ui.profile?.displayName.orEmpty()
        ConfirmDialog(
            title = s.removeFriend,
            message = s.removeFriendConfirm(name),
            confirmText = s.removeFriend,
            onConfirm = {
                confirmRemove = false
                vm.removeFriend()
            },
            onDismiss = { confirmRemove = false },
        )
    }
    if (confirmSignOut) {
        ConfirmDialog(
            title = s.signOut,
            message = s.signOutConfirm,
            confirmText = s.signOut,
            onConfirm = {
                confirmSignOut = false
                vm.signOut()
                onSignedOut()
            },
            onDismiss = { confirmSignOut = false },
        )
    }
}

@Composable
private fun StatsRow(profile: UserProfile) {
    val s = LocalStrings.current
    val rate = if (profile.played > 0) profile.won * 100 / profile.played else 0
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StatBox(s.num(profile.played), s.statPlayed, Modifier.weight(1f))
        StatBox(s.num(profile.won), s.statWon, Modifier.weight(1f))
        StatBox("${s.num(rate)}%", s.statWinRate, Modifier.weight(1f))
    }
}

@Composable
private fun StatBox(value: String, label: String, modifier: Modifier) {
    Panel(modifier, padding = 10.dp) {
        Text(value, color = TableColors.GoldLight, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.CenterHorizontally))
        Text(label, color = TableColors.Cream.copy(alpha = 0.75f), style = MaterialTheme.typography.bodySmall, modifier = Modifier.align(Alignment.CenterHorizontally))
    }
}

@Composable
private fun EditName(profile: UserProfile, busy: Boolean, saved: Boolean, vm: OnlineProfileViewModel) {
    val s = LocalStrings.current
    var draft by remember(profile.displayName) { mutableStateOf(profile.displayName) }
    Panel(Modifier.fillMaxWidth()) {
        OnlineTextField(
            value = draft,
            onValueChange = {
                draft = it.take(Usernames.MAX_DISPLAY_NAME)
                vm.clearSaved()
            },
            label = s.displayName,
            hint = if (saved) s.savedLabel else s.displayNameHint,
            imeAction = ImeAction.Done,
            enabled = !busy,
        )
        Spacer(Modifier.height(8.dp))
        TableButton(
            s.save,
            { vm.saveName(draft) },
            Modifier.fillMaxWidth(),
            enabled = !busy && draft.isNotBlank() && Usernames.cleanDisplayName(draft) != profile.displayName,
        )
        Spacer(Modifier.height(8.dp))
        Text(s.usernameCannotChange, color = TableColors.Cream.copy(alpha = 0.6f), style = MaterialTheme.typography.bodySmall)
    }
}
