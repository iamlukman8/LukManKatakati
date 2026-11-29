package com.lukman.katakati.online

import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ServerValue
import com.lukman.katakati.game.model.GameState
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

/**
 * The player's online account and everything social: profile, friends, friend requests,
 * who is online, and game invites. Backed by Firebase Authentication + Realtime Database.
 *
 * Lives for the whole app (in the AppContainer); screens just observe its flows.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class OnlineRepository(context: Context) {
    private val scope = CoroutineScope(
        SupervisorJob() + Dispatchers.Main.immediate + CoroutineExceptionHandler { _, e -> Log.w("FutafutiOnline", "online task failed", e) },
    )

    val isConfigured: Boolean = FirebaseBackend.initialize(context)

    private val auth: FirebaseAuth? = if (isConfigured) FirebaseAuth.getInstance() else null
    private val db: FirebaseDatabase? = if (isConfigured) runCatching { FirebaseBackend.database() }.getOrNull() else null
    private val root: DatabaseReference? = db?.reference

    private val _account = MutableStateFlow<AccountState>(if (root != null) AccountState.Loading else AccountState.NotConfigured)
    val account: StateFlow<AccountState> = _account.asStateFlow()

    private val _friends = MutableStateFlow<List<Friend>>(emptyList())
    /** Friends, online ones first. */
    val friends: StateFlow<List<Friend>> = _friends.asStateFlow()

    private val _incoming = MutableStateFlow<List<FriendRequest>>(emptyList())
    val incomingRequests: StateFlow<List<FriendRequest>> = _incoming.asStateFlow()

    private val _sent = MutableStateFlow<List<FriendRequest>>(emptyList())
    val sentRequests: StateFlow<List<FriendRequest>> = _sent.asStateFlow()

    private val _invites = MutableStateFlow<List<GameInvite>>(emptyList())
    /** Recent invites to games, newest first. */
    val invites: StateFlow<List<GameInvite>> = _invites.asStateFlow()

    private var currentUid: String? = null
    private var accountJob: Job? = null
    @Volatile private var registering = false

    /** Username + name typed when the account was created, in case saving the profile has to be retried. */
    private var pendingProfile: Pair<String, String>? = null

    /** Server clock minus phone clock, so old invites are recognised even if the phone's clock is off. */
    @Volatile private var serverTimeOffset = 0L

    private var foreground = true
    private var playing = false

    /** The signed-in player's profile, if any. */
    val me: UserProfile? get() = (account.value as? AccountState.SignedIn)?.profile

    init {
        val a = auth
        if (a != null && root != null) {
            a.addAuthStateListener { onUserChanged(it.currentUser?.uid, it.currentUser?.email) }
        }
    }

    // ------------------------------------------------------------------------------------
    // Account
    // ------------------------------------------------------------------------------------

    /** Creates an account. Returns null on success, or what went wrong. */
    suspend fun register(usernameInput: String, displayNameInput: String, password: String): AccountError? {
        val a = auth ?: return AccountError.UNKNOWN
        val username = Usernames.normalize(usernameInput)
        Usernames.problem(username)?.let { return it }
        val displayName = Usernames.cleanDisplayName(displayNameInput)
        if (displayName.isEmpty()) return AccountError.NAME_EMPTY
        if (password.length < Usernames.MIN_PASSWORD) return AccountError.PASSWORD_SHORT
        registering = true
        pendingProfile = username to displayName
        return try {
            val user = a.createUserWithEmailAndPassword(Usernames.emailFor(username), password).await().user
                ?: return AccountError.UNKNOWN
            writeNewProfile(user.uid, username, displayName)
            null
        } catch (e: Exception) {
            errorFor(e)
        } finally {
            registering = false
        }
    }

    suspend fun signIn(usernameInput: String, password: String): AccountError? {
        val a = auth ?: return AccountError.UNKNOWN
        val username = Usernames.normalize(usernameInput)
        if (!Usernames.isValid(username) || password.isEmpty()) return AccountError.WRONG_LOGIN
        return try {
            a.signInWithEmailAndPassword(Usernames.emailFor(username), password).await()
            null
        } catch (e: Exception) {
            errorFor(e)
        }
    }

    fun signOut() {
        val uid = currentUid
        val r = root
        scope.launch {
            // Show friends "offline" first, while still allowed to write.
            if (uid != null && r != null) {
                withTimeoutOrNull(3_000) { runCatching { r.path(DbPaths.PRESENCE, uid).setValue(presenceValue(online = false)).await() } }
            }
            auth?.signOut()
        }
    }

    /** Tries again after the account could not be loaded. */
    fun retry() {
        val uid = currentUid ?: return
        accountJob?.cancel()
        _account.value = AccountState.Loading
        accountJob = scope.launch { watchAccount(uid, auth?.currentUser?.email) }
    }

    suspend fun updateDisplayName(input: String): AccountError? {
        val uid = currentUid ?: return AccountError.UNKNOWN
        val r = root ?: return AccountError.UNKNOWN
        val name = Usernames.cleanDisplayName(input)
        if (name.isEmpty()) return AccountError.NAME_EMPTY
        return try {
            r.path(DbPaths.USERS, uid, "displayName").setValue(name).await()
            null
        } catch (e: Exception) {
            errorFor(e)
        }
    }

    private suspend fun writeNewProfile(uid: String, username: String, displayName: String) {
        val r = root ?: return
        r.updateChildren(
            mapOf(
                "${DbPaths.USERNAMES}/$username" to uid,
                "${DbPaths.USERS}/$uid" to mapOf(
                    "username" to username,
                    "displayName" to displayName,
                    "played" to 0,
                    "won" to 0,
                    "createdAt" to ServerValue.TIMESTAMP,
                ),
            ),
        ).await()
    }

    private fun errorFor(e: Throwable): AccountError = when (e) {
        is FirebaseAuthUserCollisionException -> AccountError.USERNAME_TAKEN
        is FirebaseAuthWeakPasswordException -> AccountError.PASSWORD_SHORT
        is FirebaseAuthInvalidCredentialsException, is FirebaseAuthInvalidUserException -> AccountError.WRONG_LOGIN
        is FirebaseNetworkException -> AccountError.NETWORK
        is FirebaseTooManyRequestsException -> AccountError.TOO_MANY_TRIES
        is DatabaseFailure -> if (e.permissionDenied) AccountError.SERVER_RULES else AccountError.NETWORK
        else -> if (e.message.orEmpty().contains("permission", ignoreCase = true)) AccountError.SERVER_RULES else AccountError.UNKNOWN
    }

    private fun onUserChanged(uid: String?, email: String?) {
        val alreadyShown = if (uid == null) _account.value == AccountState.SignedOut else accountJob?.isActive == true
        if (uid == currentUid && alreadyShown) return
        accountJob?.cancel()
        currentUid = uid
        clearSocial()
        if (uid == null) {
            _account.value = AccountState.SignedOut
            return
        }
        _account.value = AccountState.Loading
        accountJob = scope.launch { watchAccount(uid, email) }
    }

    private fun clearSocial() {
        _friends.value = emptyList()
        _incoming.value = emptyList()
        _sent.value = emptyList()
        _invites.value = emptyList()
    }

    private suspend fun watchAccount(uid: String, email: String?) {
        val r = root ?: return
        coroutineScope {
            launch {
                r.path(DbPaths.USERS, uid).valueFlow()
                    .catch { e -> _account.value = AccountState.Failed(errorFor(e)) }
                    .collect { snapshot ->
                        val profile = snapshot.toProfile(uid)
                        if (profile != null) {
                            pendingProfile = null
                            _account.value = AccountState.SignedIn(profile)
                        } else {
                            launch { repairProfile(uid, email) }
                        }
                    }
            }
            launch {
                r.child(".info/serverTimeOffset").valueFlow().catch { }.collect { snapshot ->
                    serverTimeOffset = (snapshot.value as? Number)?.toLong() ?: 0L
                }
            }
            launch { keepPresence(uid) }
            launch { watchFriends(uid) }
            launch {
                r.path(DbPaths.FRIEND_REQUESTS, uid).valueFlow().catch { }.collect { snapshot ->
                    _incoming.value = snapshot.children.mapNotNull { it.toRequest() }.sortedByDescending { it.sentAt }
                }
            }
            launch {
                r.path(DbPaths.SENT_REQUESTS, uid).valueFlow().catch { }.collect { snapshot ->
                    _sent.value = snapshot.children.mapNotNull { it.toRequest() }.sortedByDescending { it.sentAt }
                }
            }
            launch {
                r.path(DbPaths.INVITES, uid).valueFlow().catch { }.collect { snapshot ->
                    val now = System.currentTimeMillis() + serverTimeOffset
                    val fresh = mutableListOf<GameInvite>()
                    for (child in snapshot.children) {
                        val invite = child.toInvite() ?: continue
                        if (now - invite.sentAt > INVITE_LIFETIME_MS) child.ref.removeValue() else fresh += invite
                    }
                    _invites.value = fresh.sortedByDescending { it.sentAt }
                }
            }
        }
    }

    /** The profile was not saved when the account was made (e.g. the connection dropped): save it now. */
    private suspend fun repairProfile(uid: String, email: String?) {
        while (registering) delay(200)
        val r = root ?: return
        val existing = runCatching { r.path(DbPaths.USERS, uid).get().await() }.getOrNull()
        if (existing?.toProfile(uid) != null) return
        val pending = pendingProfile
        val username = pending?.first ?: Usernames.usernameFromEmail(email)
        if (username == null) {
            _account.value = AccountState.Failed(AccountError.UNKNOWN)
            return
        }
        runCatching { writeNewProfile(uid, username, pending?.second ?: username) }
            .onFailure { _account.value = AccountState.Failed(errorFor(it)) }
    }

    private fun DataSnapshot.toRequest(): FriendRequest? {
        val uid = key ?: return null
        val username = string("username") ?: return null
        return FriendRequest(uid, username, string("displayName") ?: username, long("sentAt"))
    }

    private fun DataSnapshot.toInvite(): GameInvite? {
        val roomId = key ?: return null
        val from = string("fromUid") ?: return null
        return GameInvite(
            roomId = roomId,
            fromUid = from,
            fromName = string("fromName").orEmpty(),
            fromUsername = string("fromUsername").orEmpty(),
            sentAt = long("sentAt"),
        )
    }

    // ------------------------------------------------------------------------------------
    // Presence: friends see "online" while this app is open on the screen
    // ------------------------------------------------------------------------------------

    private suspend fun keepPresence(uid: String) {
        val r = root ?: return
        val mine = r.path(DbPaths.PRESENCE, uid)
        r.child(".info/connected").valueFlow().catch { }.collect { snapshot ->
            if (snapshot.value as? Boolean == true) {
                // When this phone loses the connection, the server marks the player offline.
                runCatching { mine.onDisconnect().setValue(presenceValue(online = false)).await() }
                mine.setValue(presenceValue(online = foreground))
            }
        }
    }

    private fun presenceValue(online: Boolean): Map<String, Any> = mapOf(
        "online" to online,
        "playing" to (online && playing),
        "lastSeen" to ServerValue.TIMESTAMP,
    )

    private fun pushPresence() {
        val uid = currentUid ?: return
        root?.path(DbPaths.PRESENCE, uid)?.setValue(presenceValue(online = foreground))
    }

    /** The app came to the screen (true) or went to the background (false). */
    fun setForeground(visible: Boolean) {
        if (foreground == visible) return
        foreground = visible
        pushPresence()
    }

    /** In an internet game room (shown to friends as "playing"). */
    fun setPlaying(inGame: Boolean) {
        if (playing == inGame) return
        playing = inGame
        pushPresence()
    }

    // ------------------------------------------------------------------------------------
    // Friends
    // ------------------------------------------------------------------------------------

    private suspend fun watchFriends(uid: String) {
        val r = root ?: return
        r.path(DbPaths.FRIENDS, uid).valueFlow()
            .catch { }
            .map { snapshot -> snapshot.children.mapNotNull { c -> c.key?.let { it to ((c.value as? Number)?.toLong() ?: 0L) } } }
            .flatMapLatest { entries ->
                if (entries.isEmpty()) {
                    flowOf(emptyList())
                } else {
                    combine(entries.map { (friendUid, since) -> friendFlow(friendUid, since) }) { it.toList() }
                }
            }
            .collect { list ->
                _friends.value = list.sortedWith(
                    compareByDescending<Friend> { it.presence.online }
                        .thenByDescending { it.presence.lastSeen }
                        .thenBy { it.displayName.lowercase() },
                )
            }
    }

    private fun friendFlow(uid: String, since: Long): Flow<Friend> {
        val r = root ?: return emptyFlow()
        val profile = r.path(DbPaths.USERS, uid).valueFlow().map { it.toProfile(uid) }.catch { emit(null) }
            .onStart { emit(null) }
        val presence = r.path(DbPaths.PRESENCE, uid).valueFlow().map { it.toPresence() }.catch { emit(Presence()) }
            .onStart { emit(Presence()) }
        return combine(profile, presence) { p, s -> Friend(uid, p, s, since) }
    }

    /** Live profile of any player (for the profile screen). */
    fun profileFlow(uid: String): Flow<UserProfile?> {
        val r = root ?: return flowOf(null)
        return r.path(DbPaths.USERS, uid).valueFlow().map { it.toProfile(uid) }.catch { emit(null) }
    }

    fun presenceFlow(uid: String): Flow<Presence> {
        val r = root ?: return flowOf(Presence())
        return r.path(DbPaths.PRESENCE, uid).valueFlow().map { it.toPresence() }.catch { emit(Presence()) }
    }

    fun relationTo(uid: String): Relation = when {
        uid == currentUid -> Relation.SELF
        _friends.value.any { it.uid == uid } -> Relation.FRIEND
        _incoming.value.any { it.uid == uid } -> Relation.REQUEST_RECEIVED
        _sent.value.any { it.uid == uid } -> Relation.REQUEST_SENT
        else -> Relation.NONE
    }

    /** Players whose username starts with what was typed. */
    suspend fun search(input: String): Result<List<UserProfile>> {
        val r = root ?: return Result.failure(IllegalStateException("offline"))
        val prefix = Usernames.searchPrefix(input) ?: return Result.success(emptyList())
        return runCatching {
            val names = r.child(DbPaths.USERNAMES).orderByKey().startAt(prefix).endAt(prefix + "")
                .limitToFirst(SEARCH_LIMIT).get().await()
            val uids = names.children.mapNotNull { it.value as? String }
            coroutineScope {
                uids.map { uid -> async { r.path(DbPaths.USERS, uid).get().await().toProfile(uid) } }.awaitAll()
            }.filterNotNull().sortedBy { it.username }
        }
    }

    suspend fun sendFriendRequest(target: UserProfile): AccountError? {
        val me = me ?: return AccountError.UNKNOWN
        val r = root ?: return AccountError.UNKNOWN
        if (target.uid == me.uid) return null
        when (relationTo(target.uid)) {
            Relation.FRIEND, Relation.REQUEST_SENT, Relation.SELF -> return null
            Relation.REQUEST_RECEIVED -> {
                val request = _incoming.value.first { it.uid == target.uid }
                return accept(request)
            }
            Relation.NONE -> Unit
        }
        return write(
            r,
            mapOf(
                "${DbPaths.FRIEND_REQUESTS}/${target.uid}/${me.uid}" to mapOf(
                    "username" to me.username,
                    "displayName" to me.displayName,
                    "sentAt" to ServerValue.TIMESTAMP,
                ),
                "${DbPaths.SENT_REQUESTS}/${me.uid}/${target.uid}" to mapOf(
                    "username" to target.username,
                    "displayName" to target.displayName,
                    "sentAt" to ServerValue.TIMESTAMP,
                ),
            ),
        )
    }

    suspend fun accept(request: FriendRequest): AccountError? {
        val uid = currentUid ?: return AccountError.UNKNOWN
        val r = root ?: return AccountError.UNKNOWN
        return write(
            r,
            mapOf(
                "${DbPaths.FRIENDS}/$uid/${request.uid}" to ServerValue.TIMESTAMP,
                "${DbPaths.FRIENDS}/${request.uid}/$uid" to ServerValue.TIMESTAMP,
                "${DbPaths.FRIEND_REQUESTS}/$uid/${request.uid}" to null,
                "${DbPaths.SENT_REQUESTS}/${request.uid}/$uid" to null,
            ),
        )
    }

    suspend fun decline(request: FriendRequest): AccountError? {
        val uid = currentUid ?: return AccountError.UNKNOWN
        val r = root ?: return AccountError.UNKNOWN
        return write(
            r,
            mapOf(
                "${DbPaths.FRIEND_REQUESTS}/$uid/${request.uid}" to null,
                "${DbPaths.SENT_REQUESTS}/${request.uid}/$uid" to null,
            ),
        )
    }

    suspend fun cancelRequest(toUid: String): AccountError? {
        val uid = currentUid ?: return AccountError.UNKNOWN
        val r = root ?: return AccountError.UNKNOWN
        return write(
            r,
            mapOf(
                "${DbPaths.FRIEND_REQUESTS}/$toUid/$uid" to null,
                "${DbPaths.SENT_REQUESTS}/$uid/$toUid" to null,
            ),
        )
    }

    suspend fun removeFriend(friendUid: String): AccountError? {
        val uid = currentUid ?: return AccountError.UNKNOWN
        val r = root ?: return AccountError.UNKNOWN
        return write(
            r,
            mapOf(
                "${DbPaths.FRIENDS}/$uid/$friendUid" to null,
                "${DbPaths.FRIENDS}/$friendUid/$uid" to null,
            ),
        )
    }

    private suspend fun write(r: DatabaseReference, changes: Map<String, Any?>): AccountError? = try {
        val done = withTimeoutOrNull(WRITE_TIMEOUT_MS) {
            r.updateChildren(changes).await()
            true
        }
        if (done == null) AccountError.NETWORK else null
    } catch (e: Exception) {
        errorFor(e)
    }

    // ------------------------------------------------------------------------------------
    // Game rooms and invites
    // ------------------------------------------------------------------------------------

    /** A new, unused room id (rooms/{id}). Null when online play is not available. */
    fun newRoomId(): String? = root?.child(DbPaths.ROOMS)?.push()?.key

    fun hostTransportFactory(roomId: String, hostName: String): ((CoroutineScope) -> FirebaseHostTransport)? {
        val r = root ?: return null
        val uid = currentUid ?: return null
        return { scope -> FirebaseHostTransport(scope, r, roomId, uid, hostName) }
    }

    fun clientTransportFactory(roomId: String, myName: String): ((CoroutineScope) -> FirebaseClientTransport)? {
        val r = root ?: return null
        val uid = currentUid ?: return null
        return { scope -> FirebaseClientTransport(scope, r, roomId, uid, myName) }
    }

    suspend fun sendInvite(roomId: String, friendUid: String): AccountError? {
        val me = me ?: return AccountError.UNKNOWN
        val r = root ?: return AccountError.UNKNOWN
        return write(
            r,
            mapOf(
                "${DbPaths.INVITES}/$friendUid/$roomId" to mapOf(
                    "fromUid" to me.uid,
                    "fromName" to me.displayName,
                    "fromUsername" to me.username,
                    "sentAt" to ServerValue.TIMESTAMP,
                ),
            ),
        )
    }

    /** Takes back invites to a room that is closing or has started. */
    fun withdrawInvites(roomId: String, friendUids: Collection<String>) {
        val r = root ?: return
        if (friendUids.isEmpty()) return
        r.updateChildren(friendUids.associate { "${DbPaths.INVITES}/$it/$roomId" to null })
    }

    fun dismissInvite(invite: GameInvite) = dismissInvite(invite.roomId)

    fun dismissInvite(roomId: String) {
        val uid = currentUid ?: return
        _invites.value = _invites.value.filter { it.roomId != roomId }
        root?.path(DbPaths.INVITES, uid, roomId)?.removeValue()
    }

    /** Adds a finished internet game to the player's online profile. */
    fun recordGameResult(game: GameState, mySeat: Int) {
        val uid = currentUid ?: return
        val r = root ?: return
        if (game.winnerIndex == null) return
        val changes = mutableMapOf<String, Any?>("${DbPaths.USERS}/$uid/played" to ServerValue.increment(1))
        if (game.winnerIndex == mySeat) changes["${DbPaths.USERS}/$uid/won"] = ServerValue.increment(1)
        r.updateChildren(changes)
    }

    companion object {
        const val SEARCH_LIMIT = 20
        const val INVITE_LIFETIME_MS = 30 * 60 * 1000L
        const val WRITE_TIMEOUT_MS = 15_000L
    }
}
