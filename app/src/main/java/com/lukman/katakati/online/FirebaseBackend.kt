package com.lukman.katakati.online

import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.database.ChildEventListener
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.Query
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.callbackFlow

/** Firebase start-up. Online play is simply switched off when the app was built without a Firebase project. */
object FirebaseBackend {
    private const val TAG = "FutafutiOnline"

    /** Region chosen when creating the Realtime Database (Singapore, closest to Bangladesh). */
    private const val DEFAULT_REGION_HOST = "asia-southeast1.firebasedatabase.app"

    fun initialize(context: Context): Boolean = try {
        val app = FirebaseApp.getApps(context).firstOrNull() ?: FirebaseApp.initializeApp(context)
        app != null
    } catch (e: Exception) {
        Log.w(TAG, "Firebase is not configured", e)
        false
    }

    fun database(): FirebaseDatabase {
        val options = FirebaseApp.getInstance().options
        val url = options.databaseUrl
        if (!url.isNullOrBlank()) return FirebaseDatabase.getInstance()
        // google-services.json downloaded before the database was created has no URL in it.
        return FirebaseDatabase.getInstance("https://${options.projectId}-default-rtdb.$DEFAULT_REGION_HOST")
    }
}

/** Every change of the data at this place, as a flow. Fails with the database error (e.g. permission denied). */
internal fun Query.valueFlow(): Flow<DataSnapshot> = callbackFlow {
    val listener = object : ValueEventListener {
        override fun onDataChange(snapshot: DataSnapshot) {
            trySend(snapshot)
        }

        override fun onCancelled(error: DatabaseError) {
            close(DatabaseFailure(error.code, error.message))
        }
    }
    addValueEventListener(listener)
    awaitClose { removeEventListener(listener) }
}.buffer(Channel.CONFLATED)

/** Children added here (existing ones first, in key order, then new ones as they arrive). */
internal fun Query.childAddedFlow(): Flow<DataSnapshot> = callbackFlow {
    val listener = object : ChildEventListener {
        override fun onChildAdded(snapshot: DataSnapshot, previousChildName: String?) {
            trySend(snapshot)
        }

        override fun onChildChanged(snapshot: DataSnapshot, previousChildName: String?) = Unit
        override fun onChildRemoved(snapshot: DataSnapshot) = Unit
        override fun onChildMoved(snapshot: DataSnapshot, previousChildName: String?) = Unit

        override fun onCancelled(error: DatabaseError) {
            close(DatabaseFailure(error.code, error.message))
        }
    }
    addChildEventListener(listener)
    awaitClose { removeEventListener(listener) }
}.buffer(Channel.UNLIMITED)

class DatabaseFailure(val code: Int, message: String) : Exception(message) {
    val permissionDenied: Boolean get() = code == DatabaseError.PERMISSION_DENIED
}

internal fun DatabaseReference.path(vararg parts: String): DatabaseReference =
    parts.fold(this) { ref, part -> ref.child(part) }

internal fun DataSnapshot.string(name: String): String? = child(name).value as? String

internal fun DataSnapshot.long(name: String): Long = (child(name).value as? Number)?.toLong() ?: 0L

internal fun DataSnapshot.bool(name: String): Boolean = child(name).value as? Boolean ?: false

internal fun DataSnapshot.toProfile(uid: String): UserProfile? {
    if (!exists()) return null
    val username = string("username") ?: return null
    return UserProfile(
        uid = uid,
        username = username,
        displayName = string("displayName")?.takeIf { it.isNotBlank() } ?: username,
        played = long("played").toInt(),
        won = long("won").toInt(),
        createdAt = long("createdAt"),
    )
}

internal fun DataSnapshot.toPresence(): Presence =
    Presence(online = bool("online"), playing = bool("playing"), lastSeen = long("lastSeen"))
