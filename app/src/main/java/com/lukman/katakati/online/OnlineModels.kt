package com.lukman.katakati.online

/** Rules for usernames: what friends type to find each other. */
object Usernames {
    const val MIN_LENGTH = 3
    const val MAX_LENGTH = 20
    const val MIN_PASSWORD = 6
    const val MAX_DISPLAY_NAME = 16

    /**
     * Accounts use Firebase e-mail sign-in behind the scenes with this made-up address, so
     * players only ever see and type a username. Firebase also keeps usernames unique this way.
     */
    private const val EMAIL_DOMAIN = "players.futafuti-tash.app"

    private val pattern = Regex("^[a-z][a-z0-9_]{${MIN_LENGTH - 1},${MAX_LENGTH - 1}}$")

    /** Lower case, no spaces, no leading @. */
    fun normalize(input: String): String = input.trim().removePrefix("@").lowercase()

    fun isValid(username: String): Boolean = pattern.matches(username)

    /** Problem with a (normalized) username, or null if it is fine. */
    fun problem(username: String): AccountError? = when {
        username.length < MIN_LENGTH -> AccountError.USERNAME_SHORT
        username.length > MAX_LENGTH -> AccountError.USERNAME_LONG
        !username.first().isLetter() || username.first() !in 'a'..'z' -> AccountError.USERNAME_START
        !isValid(username) -> AccountError.USERNAME_CHARS
        else -> null
    }

    fun emailFor(username: String): String = "$username@$EMAIL_DOMAIN"

    fun usernameFromEmail(email: String?): String? =
        email?.takeIf { it.endsWith("@$EMAIL_DOMAIN") }?.substringBefore("@")?.takeIf { isValid(it) }

    /** Search text → the prefix to look up, or null when nothing useful was typed. */
    fun searchPrefix(input: String): String? {
        val text = normalize(input).filter { it in 'a'..'z' || it in '0'..'9' || it == '_' }
        return text.takeIf { it.isNotEmpty() }
    }

    fun cleanDisplayName(input: String): String = input.trim().replace(Regex("\\s+"), " ").take(MAX_DISPLAY_NAME)
}

enum class AccountError {
    USERNAME_SHORT,
    USERNAME_LONG,
    USERNAME_START,
    USERNAME_CHARS,
    USERNAME_TAKEN,
    NAME_EMPTY,
    PASSWORD_SHORT,
    WRONG_LOGIN,
    NETWORK,
    TOO_MANY_TRIES,
    SERVER_RULES,
    UNKNOWN,
}

/** A player's public profile (stored at users/{uid}). */
data class UserProfile(
    val uid: String,
    val username: String,
    val displayName: String,
    val played: Int = 0,
    val won: Int = 0,
    val createdAt: Long = 0L,
)

data class Presence(
    val online: Boolean = false,
    val playing: Boolean = false,
    val lastSeen: Long = 0L,
)

data class Friend(
    val uid: String,
    val profile: UserProfile?,
    val presence: Presence,
    val since: Long,
) {
    val displayName: String get() = profile?.displayName ?: profile?.username ?: "…"
    val username: String get() = profile?.username.orEmpty()
}

/** Someone who asked to be friends with me, or someone I asked. */
data class FriendRequest(
    val uid: String,
    val username: String,
    val displayName: String,
    val sentAt: Long,
)

data class GameInvite(
    val roomId: String,
    val fromUid: String,
    val fromName: String,
    val fromUsername: String,
    val sentAt: Long,
)

enum class Relation { SELF, FRIEND, REQUEST_SENT, REQUEST_RECEIVED, NONE }

sealed interface AccountState {
    /** This build has no Firebase project (google-services.json was missing when it was built). */
    data object NotConfigured : AccountState

    data object Loading : AccountState

    data object SignedOut : AccountState

    data class SignedIn(val profile: UserProfile) : AccountState

    /** Signed in, but the online database refused access (its rules were not set up). */
    data class Failed(val error: AccountError) : AccountState
}

/** Database paths, in one place so they match firebase/database.rules.json. */
internal object DbPaths {
    const val USERS = "users"
    const val USERNAMES = "usernames"
    const val PRESENCE = "presence"
    const val FRIENDS = "friends"
    const val FRIEND_REQUESTS = "friendRequests"
    const val SENT_REQUESTS = "sentRequests"
    const val INVITES = "invites"
    const val ROOMS = "rooms"
}
