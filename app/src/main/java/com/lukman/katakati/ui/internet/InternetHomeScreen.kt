package com.lukman.katakati.ui.internet

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.lukman.katakati.i18n.LocalStrings
import com.lukman.katakati.online.AccountError
import com.lukman.katakati.online.AccountState
import com.lukman.katakati.online.Friend
import com.lukman.katakati.online.GameInvite
import com.lukman.katakati.online.OnlineRepository
import com.lukman.katakati.online.UserProfile
import com.lukman.katakati.online.Usernames
import com.lukman.katakati.ui.appViewModel
import com.lukman.katakati.ui.components.ChoicePill
import com.lukman.katakati.ui.components.Panel
import com.lukman.katakati.ui.components.ScreenFrame
import com.lukman.katakati.ui.components.StatPill
import com.lukman.katakati.ui.components.TableButton
import com.lukman.katakati.ui.theme.TableColors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AuthMode { LOGIN, REGISTER }

data class AuthUi(
    val mode: AuthMode = AuthMode.LOGIN,
    val username: String = "",
    val displayName: String = "",
    val password: String = "",
    val busy: Boolean = false,
    val error: AccountError? = null,
)

class InternetHomeViewModel(private val online: OnlineRepository) : ViewModel() {
    val account: StateFlow<AccountState> = online.account
    val friends: StateFlow<List<Friend>> = online.friends
    val requestCount = online.incomingRequests
    val invites: StateFlow<List<GameInvite>> = online.invites

    private val _auth = MutableStateFlow(AuthUi())
    val auth: StateFlow<AuthUi> = _auth.asStateFlow()

    fun setMode(mode: AuthMode) = _auth.update { it.copy(mode = mode, error = null) }

    fun setUsername(value: String) =
        _auth.update { it.copy(username = value.replace(" ", "").take(Usernames.MAX_LENGTH + 1), error = null) }

    fun setDisplayName(value: String) = _auth.update { it.copy(displayName = value.take(Usernames.MAX_DISPLAY_NAME), error = null) }

    fun setPassword(value: String) = _auth.update { it.copy(password = value.take(64), error = null) }

    fun submit() {
        val form = _auth.value
        if (form.busy) return
        _auth.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            val error = when (form.mode) {
                AuthMode.REGISTER -> online.register(form.username, form.displayName, form.password)
                AuthMode.LOGIN -> online.signIn(form.username, form.password)
            }
            _auth.update { it.copy(busy = false, error = error, password = if (error == null) "" else it.password) }
        }
    }

    fun signOut() = online.signOut()

    fun retry() = online.retry()

    fun dismissInvite(invite: GameInvite) = online.dismissInvite(invite)
}

@Composable
fun InternetHomeScreen(
    onBack: () -> Unit,
    onFriends: () -> Unit,
    onRequests: () -> Unit,
    onProfile: (String) -> Unit,
    onHost: () -> Unit,
    onJoin: (String) -> Unit,
    onHotspot: () -> Unit,
) {
    val s = LocalStrings.current
    val vm = appViewModel { InternetHomeViewModel(it.online) }
    val account by vm.account.collectAsStateWithLifecycle()

    ScreenFrame(title = s.internetPlayTitle, onBack = onBack) {
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            when (val state = account) {
                AccountState.NotConfigured -> NotConfiguredPanel(onHotspot)
                AccountState.Loading -> Row(Modifier.fillMaxWidth().padding(24.dp), horizontalArrangement = Arrangement.Center) {
                    CircularProgressIndicator(color = TableColors.Gold)
                }
                AccountState.SignedOut -> AuthPanel(vm)
                is AccountState.Failed -> Panel(Modifier.fillMaxWidth(), borderColor = TableColors.Danger) {
                    ErrorText(s.accountErrorText(state.error))
                    Spacer(Modifier.height(12.dp))
                    TableButton(s.tryAgain, vm::retry, Modifier.fillMaxWidth(), primary = true)
                    Spacer(Modifier.height(10.dp))
                    TableButton(s.signOut, vm::signOut, Modifier.fillMaxWidth())
                }
                is AccountState.SignedIn -> Hub(vm, state.profile, onFriends, onRequests, onProfile, onHost, onJoin)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun NotConfiguredPanel(onHotspot: () -> Unit) {
    val s = LocalStrings.current
    Panel(Modifier.fillMaxWidth(), borderColor = TableColors.Gold) {
        Text(s.onlineNotReadyTitle, color = TableColors.GoldLight, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(6.dp))
        Text(s.onlineNotReadyText, color = TableColors.Cream, style = MaterialTheme.typography.bodyMedium)
    }
    Spacer(Modifier.height(16.dp))
    TableButton(s.playOnHotspotInstead, onHotspot, Modifier.fillMaxWidth(), icon = Icons.Filled.WifiTethering)
}

@Composable
private fun AuthPanel(vm: InternetHomeViewModel) {
    val s = LocalStrings.current
    val form by vm.auth.collectAsStateWithLifecycle()
    val register = form.mode == AuthMode.REGISTER

    Text(s.accountIntro, color = TableColors.Cream.copy(alpha = 0.85f), style = MaterialTheme.typography.bodyMedium)
    Spacer(Modifier.height(12.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ChoicePill(s.login, !register, { vm.setMode(AuthMode.LOGIN) }, Modifier.weight(1f))
        ChoicePill(s.createAccount, register, { vm.setMode(AuthMode.REGISTER) }, Modifier.weight(1f))
    }
    Spacer(Modifier.height(12.dp))
    Panel(Modifier.fillMaxWidth()) {
        OnlineTextField(
            value = form.username,
            onValueChange = vm::setUsername,
            label = s.username,
            hint = if (register) s.usernameRules(Usernames.MIN_LENGTH, Usernames.MAX_LENGTH) else null,
            ascii = true,
            enabled = !form.busy,
        )
        if (register) {
            Spacer(Modifier.height(4.dp))
            OnlineTextField(
                value = form.displayName,
                onValueChange = vm::setDisplayName,
                label = s.displayName,
                hint = s.displayNameHint,
                enabled = !form.busy,
            )
        }
        Spacer(Modifier.height(4.dp))
        OnlineTextField(
            value = form.password,
            onValueChange = vm::setPassword,
            label = s.password,
            hint = if (register) s.passwordRules(Usernames.MIN_PASSWORD) else null,
            password = true,
            imeAction = ImeAction.Done,
            enabled = !form.busy,
        )
        val error = form.error
        if (error != null) {
            Spacer(Modifier.height(6.dp))
            ErrorText(s.accountErrorText(error))
        }
        Spacer(Modifier.height(12.dp))
        if (form.busy) {
            CircularProgressIndicator(color = TableColors.Gold, modifier = Modifier.align(Alignment.CenterHorizontally))
        } else {
            TableButton(
                text = if (register) s.createAccount else s.login,
                onClick = vm::submit,
                modifier = Modifier.fillMaxWidth(),
                icon = if (register) Icons.Filled.PersonAdd else Icons.AutoMirrored.Filled.Login,
                primary = true,
                enabled = form.username.isNotBlank() && form.password.isNotEmpty() && (!register || form.displayName.isNotBlank()),
            )
        }
        if (register) {
            Spacer(Modifier.height(8.dp))
            Text(s.rememberPasswordNote, color = TableColors.Cream.copy(alpha = 0.65f), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun Hub(
    vm: InternetHomeViewModel,
    me: UserProfile,
    onFriends: () -> Unit,
    onRequests: () -> Unit,
    onProfile: (String) -> Unit,
    onHost: () -> Unit,
    onJoin: (String) -> Unit,
) {
    val s = LocalStrings.current
    val friends by vm.friends.collectAsStateWithLifecycle()
    val requests by vm.requestCount.collectAsStateWithLifecycle()
    val invites by vm.invites.collectAsStateWithLifecycle()
    val onlineFriends = friends.filter { it.presence.online }

    Panel(Modifier.fillMaxWidth().clickable { onProfile(me.uid) }, borderColor = TableColors.Gold) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OnlineAvatar(me.displayName, me.uid, null, 52.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(me.displayName, color = TableColors.Cream, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text("@${me.username}", color = TableColors.GoldLight, style = MaterialTheme.typography.bodyMedium)
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatPill(s.gamesPlayedShort(me.played))
            StatPill(s.gamesWonShort(me.won))
            StatPill(s.friendCount(friends.size))
        }
        Spacer(Modifier.height(8.dp))
        Text(s.shareUsernameHint(me.username), color = TableColors.Cream.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall)
    }

    if (invites.isNotEmpty()) {
        Spacer(Modifier.height(12.dp))
        Panel(Modifier.fillMaxWidth(), borderColor = OnlineGreen) {
            Text(s.invitesTitle, color = TableColors.GoldLight, style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(6.dp))
            invites.forEach { invite ->
                PlayerRow(
                    uid = invite.fromUid,
                    name = invite.fromName,
                    username = invite.fromUsername,
                    status = s.invitedYouAt(s.formatDateTime(invite.sentAt)),
                    presence = null,
                    onClick = null,
                ) {
                    TableButton(s.join, { onJoin(invite.roomId) }, primary = true)
                    IconButton(onClick = { vm.dismissInvite(invite) }) {
                        Icon(Icons.Filled.Close, contentDescription = s.close, tint = TableColors.Cream)
                    }
                }
            }
        }
    }

    Spacer(Modifier.height(14.dp))
    TableButton(
        text = s.createOnlineGame,
        onClick = onHost,
        modifier = Modifier.fillMaxWidth(),
        icon = Icons.Filled.AddCircle,
        primary = true,
        subtitle = s.createOnlineGameDesc,
    )
    Spacer(Modifier.height(10.dp))
    TableButton(
        text = s.friendsTitle,
        onClick = onFriends,
        modifier = Modifier.fillMaxWidth(),
        icon = Icons.Filled.People,
        subtitle = s.friendsSummary(onlineFriends.size, friends.size),
    )
    if (requests.isNotEmpty()) {
        Spacer(Modifier.height(10.dp))
        TableButton(
            text = s.newRequests(requests.size),
            onClick = onRequests,
            modifier = Modifier.fillMaxWidth(),
            icon = Icons.Filled.PersonAdd,
            subtitle = requests.take(3).joinToString { it.displayName },
        )
    }

    Spacer(Modifier.height(14.dp))
    Panel(Modifier.fillMaxWidth()) {
        Text(s.onlineFriendsTitle, color = TableColors.GoldLight, style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(6.dp))
        if (onlineFriends.isEmpty()) {
            Text(
                if (friends.isEmpty()) s.noFriendsYet else s.noFriendsOnline,
                color = TableColors.Cream.copy(alpha = 0.7f),
                style = MaterialTheme.typography.bodySmall,
            )
        }
        onlineFriends.take(8).forEach { friend ->
            PlayerRow(
                uid = friend.uid,
                name = friend.displayName,
                username = friend.username,
                status = s.presenceText(friend.presence),
                presence = friend.presence,
                onClick = { onProfile(friend.uid) },
                statusColor = OnlineGreen,
            )
        }
    }
    Spacer(Modifier.height(10.dp))
    Text(s.howInternetWorks, color = TableColors.Cream.copy(alpha = 0.6f), style = MaterialTheme.typography.bodySmall)
}
