package com.lukman.katakati.ui.internet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.lukman.katakati.i18n.LocalStrings
import com.lukman.katakati.online.AccountError
import com.lukman.katakati.online.Friend
import com.lukman.katakati.online.FriendRequest
import com.lukman.katakati.online.OnlineRepository
import com.lukman.katakati.online.Relation
import com.lukman.katakati.online.UserProfile
import com.lukman.katakati.online.Usernames
import com.lukman.katakati.ui.appViewModel
import com.lukman.katakati.ui.components.ChoicePill
import com.lukman.katakati.ui.components.EmptyState
import com.lukman.katakati.ui.components.Panel
import com.lukman.katakati.ui.components.ScreenFrame
import com.lukman.katakati.ui.components.TableButton
import com.lukman.katakati.ui.theme.TableColors
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class FriendsTab { FRIENDS, REQUESTS, SEARCH }

data class SearchUi(
    val query: String = "",
    val searching: Boolean = false,
    val results: List<UserProfile> = emptyList(),
    val searched: Boolean = false,
    val failed: Boolean = false,
)

class FriendsViewModel(private val online: OnlineRepository, initialTab: FriendsTab) : ViewModel() {
    val friends: StateFlow<List<Friend>> = online.friends
    val incoming: StateFlow<List<FriendRequest>> = online.incomingRequests
    val sent: StateFlow<List<FriendRequest>> = online.sentRequests

    private val _tab = MutableStateFlow(initialTab)
    val tab: StateFlow<FriendsTab> = _tab.asStateFlow()

    private val _search = MutableStateFlow(SearchUi())
    val search: StateFlow<SearchUi> = _search.asStateFlow()

    /** Players with a button press still on its way to the server. */
    private val _busy = MutableStateFlow<Set<String>>(emptySet())
    val busy: StateFlow<Set<String>> = _busy.asStateFlow()

    private val _error = MutableStateFlow<AccountError?>(null)
    val error: StateFlow<AccountError?> = _error.asStateFlow()

    private var searchJob: Job? = null

    val myUid: String? get() = online.me?.uid

    fun setTab(tab: FriendsTab) = _tab.update { tab }

    fun setQuery(text: String) {
        val query = text.replace(" ", "").take(Usernames.MAX_LENGTH + 1)
        _search.update { it.copy(query = query) }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(400)
            runSearch(query)
        }
    }

    fun searchNow() {
        searchJob?.cancel()
        searchJob = viewModelScope.launch { runSearch(_search.value.query) }
    }

    private suspend fun runSearch(query: String) {
        if (Usernames.searchPrefix(query) == null) {
            _search.update { it.copy(results = emptyList(), searching = false, searched = false, failed = false) }
            return
        }
        _search.update { it.copy(searching = true, failed = false) }
        val result = online.search(query)
        _search.update {
            it.copy(
                searching = false,
                searched = true,
                results = result.getOrDefault(emptyList()),
                failed = result.isFailure,
            )
        }
    }

    fun sendRequest(profile: UserProfile) = act(profile.uid) { online.sendFriendRequest(profile) }

    fun accept(request: FriendRequest) = act(request.uid) { online.accept(request) }

    fun decline(request: FriendRequest) = act(request.uid) { online.decline(request) }

    fun cancelRequest(uid: String) = act(uid) { online.cancelRequest(uid) }

    private fun act(uid: String, block: suspend () -> AccountError?) {
        if (uid in _busy.value) return
        _busy.update { it + uid }
        _error.value = null
        viewModelScope.launch {
            val error = block()
            _busy.update { it - uid }
            _error.value = error
        }
    }
}

@Composable
fun FriendsScreen(initialTab: FriendsTab, onBack: () -> Unit, onProfile: (String) -> Unit) {
    val s = LocalStrings.current
    val vm = appViewModel { FriendsViewModel(it.online, initialTab) }
    val tab by vm.tab.collectAsStateWithLifecycle()
    val friends by vm.friends.collectAsStateWithLifecycle()
    val incoming by vm.incoming.collectAsStateWithLifecycle()
    val sent by vm.sent.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()

    ScreenFrame(title = s.friendsTitle, onBack = onBack) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ChoicePill(s.friendsTab(friends.size), tab == FriendsTab.FRIENDS, { vm.setTab(FriendsTab.FRIENDS) }, Modifier.weight(1f))
            ChoicePill(s.requestsTab(incoming.size), tab == FriendsTab.REQUESTS, { vm.setTab(FriendsTab.REQUESTS) }, Modifier.weight(1f))
            ChoicePill(s.searchTab, tab == FriendsTab.SEARCH, { vm.setTab(FriendsTab.SEARCH) }, Modifier.weight(1f))
        }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            val e = error
            if (e != null) {
                ErrorText(s.accountErrorText(e))
                Spacer(Modifier.height(8.dp))
            }
            when (tab) {
                FriendsTab.FRIENDS -> FriendsList(friends, onProfile, onFind = { vm.setTab(FriendsTab.SEARCH) })
                FriendsTab.REQUESTS -> RequestsList(vm, incoming, sent, onProfile)
                FriendsTab.SEARCH -> SearchPanel(vm, onProfile)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun FriendsList(friends: List<Friend>, onProfile: (String) -> Unit, onFind: () -> Unit) {
    val s = LocalStrings.current
    if (friends.isEmpty()) {
        EmptyState(s.noFriendsYet)
        TableButton(s.findFriends, onFind, Modifier.fillMaxWidth(), primary = true)
        return
    }
    Panel(Modifier.fillMaxWidth(), padding = 8.dp) {
        friends.forEach { friend ->
            PlayerRow(
                uid = friend.uid,
                name = friend.displayName,
                username = friend.username,
                status = s.presenceText(friend.presence),
                presence = friend.presence,
                onClick = { onProfile(friend.uid) },
                statusColor = if (friend.presence.online) OnlineGreen else TableColors.Cream.copy(alpha = 0.6f),
            )
        }
    }
}

@Composable
private fun RequestsList(
    vm: FriendsViewModel,
    incoming: List<FriendRequest>,
    sent: List<FriendRequest>,
    onProfile: (String) -> Unit,
) {
    val s = LocalStrings.current
    val busy by vm.busy.collectAsStateWithLifecycle()
    Text(s.incomingRequestsTitle, color = TableColors.GoldLight, style = MaterialTheme.typography.titleSmall)
    Spacer(Modifier.height(6.dp))
    if (incoming.isEmpty()) {
        Text(s.noIncomingRequests, color = TableColors.Cream.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall)
    } else {
        Panel(Modifier.fillMaxWidth(), padding = 8.dp) {
            incoming.forEach { request ->
                PlayerRow(
                    uid = request.uid,
                    name = request.displayName,
                    username = request.username,
                    status = s.wantsToBeFriends,
                    presence = null,
                    onClick = { onProfile(request.uid) },
                ) {
                    if (request.uid in busy) {
                        CircularProgressIndicator(color = TableColors.Gold, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
                    } else {
                        IconButton(onClick = { vm.accept(request) }) {
                            Icon(Icons.Filled.Check, contentDescription = s.accept, tint = OnlineGreen)
                        }
                        IconButton(onClick = { vm.decline(request) }) {
                            Icon(Icons.Filled.Close, contentDescription = s.decline, tint = TableColors.Danger)
                        }
                    }
                }
            }
        }
    }
    Spacer(Modifier.height(16.dp))
    Text(s.sentRequestsTitle, color = TableColors.GoldLight, style = MaterialTheme.typography.titleSmall)
    Spacer(Modifier.height(6.dp))
    if (sent.isEmpty()) {
        Text(s.noSentRequests, color = TableColors.Cream.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall)
    } else {
        Panel(Modifier.fillMaxWidth(), padding = 8.dp) {
            sent.forEach { request ->
                PlayerRow(
                    uid = request.uid,
                    name = request.displayName,
                    username = request.username,
                    status = s.waitingForAnswer,
                    presence = null,
                    onClick = { onProfile(request.uid) },
                ) {
                    TableButton(s.cancel, { vm.cancelRequest(request.uid) }, enabled = request.uid !in busy)
                }
            }
        }
    }
}

@Composable
private fun SearchPanel(vm: FriendsViewModel, onProfile: (String) -> Unit) {
    val s = LocalStrings.current
    val search by vm.search.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val friends by vm.friends.collectAsStateWithLifecycle()
    val incoming by vm.incoming.collectAsStateWithLifecycle()
    val sent by vm.sent.collectAsStateWithLifecycle()

    OnlineTextField(
        value = search.query,
        onValueChange = vm::setQuery,
        label = s.searchByUsername,
        hint = s.searchHint,
        ascii = true,
        imeAction = ImeAction.Search,
    )
    Spacer(Modifier.height(8.dp))
    when {
        search.searching -> Row(verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(color = TableColors.Gold, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(s.searching, color = TableColors.Cream.copy(alpha = 0.75f), style = MaterialTheme.typography.bodySmall)
        }
        search.failed -> {
            ErrorText(s.searchFailed)
            Spacer(Modifier.height(6.dp))
            TableButton(s.tryAgain, vm::searchNow)
        }
        search.searched && search.results.isEmpty() -> Text(
            s.noUserFound(Usernames.normalize(search.query)),
            color = TableColors.Cream.copy(alpha = 0.75f),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
    if (search.results.isNotEmpty()) {
        Panel(Modifier.fillMaxWidth(), padding = 8.dp) {
            search.results.forEach { profile ->
                val relation = when {
                    profile.uid == vm.myUid -> Relation.SELF
                    friends.any { it.uid == profile.uid } -> Relation.FRIEND
                    incoming.any { it.uid == profile.uid } -> Relation.REQUEST_RECEIVED
                    sent.any { it.uid == profile.uid } -> Relation.REQUEST_SENT
                    else -> Relation.NONE
                }
                PlayerRow(
                    uid = profile.uid,
                    name = profile.displayName,
                    username = profile.username,
                    status = when (relation) {
                        Relation.SELF -> s.thisIsYou
                        Relation.FRIEND -> s.alreadyFriends
                        Relation.REQUEST_SENT -> s.requestSent
                        Relation.REQUEST_RECEIVED -> s.wantsToBeFriends
                        Relation.NONE -> null
                    },
                    presence = null,
                    onClick = { onProfile(profile.uid) },
                ) {
                    when {
                        profile.uid in busy -> CircularProgressIndicator(color = TableColors.Gold, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
                        relation == Relation.NONE -> TableButton(s.addFriend, { vm.sendRequest(profile) }, primary = true)
                        relation == Relation.REQUEST_RECEIVED -> TableButton(s.accept, { vm.sendRequest(profile) }, primary = true)
                        relation == Relation.REQUEST_SENT -> TableButton(s.cancel, { vm.cancelRequest(profile.uid) })
                        else -> Unit
                    }
                }
            }
        }
    }
}
