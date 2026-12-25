package com.vknxworks.chatctrl.matrix

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject
import org.matrix.rustcomponents.sdk.AuthData
import org.matrix.rustcomponents.sdk.AuthDataPasswordDetails
import org.matrix.rustcomponents.sdk.CrossSigningResetAuthType
import org.matrix.rustcomponents.sdk.EnableRecoveryProgress
import org.matrix.rustcomponents.sdk.EnableRecoveryProgressListener
import org.matrix.rustcomponents.sdk.IdentityResetHandle
import org.matrix.rustcomponents.sdk.RoomDescription
import org.matrix.rustcomponents.sdk.RoomDirectorySearch
import org.matrix.rustcomponents.sdk.RoomDirectorySearchEntriesListener
import org.matrix.rustcomponents.sdk.RoomDirectorySearchEntryUpdate
import org.matrix.rustcomponents.sdk.RoomNotificationMode
import org.matrix.rustcomponents.sdk.TaskHandle
import org.matrix.rustcomponents.sdk.UserProfile
import com.vknxworks.chatctrl.Strings
import com.vknxworks.chatctrl.R

/** A room from a matrix.to or matrix: link, as far as the homeserver can show it before joining. */
data class RoomLinkPreview(val roomId: String, val alias: String?, val name: String?, val topic: String?, val members: Long)

/** Where [NewRoom]'s mark stands in a room's creation event. */
private const val MARK = "com.vknxworks.chatctrl.attempt"

/** One person's direct chat being made, while ChatCtrl runs; [made] until your list of direct chats has it. */
private class NewDm {
    val room = NewRoom()
    val turn = Mutex()
    @Volatile var made: String? = null
}

private val newDms = java.util.concurrent.ConcurrentHashMap<String, NewDm>()

/** The account's list of direct chats [json] with [roomId] added for [userId]; null when it's there or the list can't be read. */
internal fun withDirect(json: String, userId: String, roomId: String): String? {
    val all = runCatching { JSONObject(json) }.getOrNull() ?: return null
    val rooms = all.optJSONArray(userId) ?: JSONArray()
    if ((0 until rooms.length()).any { rooms.optString(it) == roomId }) return null
    return all.put(userId, rooms.put(roomId)).toString()
}

/** Account-level actions: profile, people search, creating and joining rooms, and encryption recovery. */
class AccountService(private val session: MatrixSession) {
    private val client get() = session.client

    suspend fun setDisplayName(name: String) = io { client.setDisplayName(name) }

    suspend fun setAvatar(context: Context, uri: Uri) = io {
        val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: error(Strings.str(R.string.couldn_t_read_the_picture))
        client.uploadAvatar(mime, bytes)
    }

    suspend fun removeAvatar() = io { client.removeAvatar() }

    /** The web page for managing devices, password and sessions on OAuth servers (null on password-only servers). */
    suspend fun accountManagementUrl(): String? = io { runCatching { client.accountUrl(null) }.getOrNull() }

    suspend fun ignoredUsers(): List<String> = io { client.ignoredUsers() }
    suspend fun unignore(userId: String) = io { client.unignoreUser(userId) }
    suspend fun ignore(userId: String) = io { client.ignoreUser(userId) }

    /** Directory search, plus an exact lookup when a full Matrix ID was typed. */
    suspend fun searchUsers(term: String): List<UserProfile> = io {
        val results = runCatching { client.searchUsers(term, 30u).results }.getOrDefault(emptyList()).toMutableList()
        if (term.startsWith("@") && term.contains(":") && results.none { it.userId == term }) {
            val profile = runCatching { client.getProfile(term) }.getOrNull() ?: UserProfile(term, null, null, null, null)
            results.add(0, profile)
        }
        results.filter { it.userId != session.userId }
    }

    suspend fun profile(userId: String): UserProfile? = io { runCatching { client.getProfile(userId) }.getOrNull() }

    /** Opens the existing direct chat with someone, or creates an encrypted one and invites them. */
    suspend fun startDm(userId: String): String = io {
        client.getDmRoom(userId)?.use { return@io it.id() }
        val dm = newDms.getOrPut("${session.userId} $userId") { NewDm() }
        dm.turn.withLock {
            // Made a moment ago; the list of direct chats just doesn't say so yet.
            val id = dm.made?.takeIf { it in joinedIds() } ?: create(
                dm.room,
                JSONObject().put("is_direct", true).put("visibility", "private").put("preset", "trusted_private_chat")
                    .put("invite", JSONArray(listOf(userId))).put("initial_state", encryption()),
            ).also { dm.made = it }
            if (runCatching { again { markDirect(userId, id) } }.isSuccess) dm.made = null
            awaitRoom(id)
            id
        }
    }

    /** From the server and not from what this phone knows: writing back half a list would lose the other half. */
    private suspend fun markDirect(userId: String, roomId: String) {
        val path = "/_matrix/client/v3/user/${MatrixHttp.enc(session.userId)}/account_data/m.direct"
        val (code, now) = MatrixHttp.request(session, "GET", path, returnErrors = true)
        val list = if (code == 404 && now.optString("errcode") == "M_NOT_FOUND") "{}" else if (code == 200) now.toString() else error("HTTP $code")
        withDirect(list, userId, roomId)?.let { client.setAccountData("m.direct", it) }
    }

    /** Asking for something, or for what is so already, changes nothing: tried again on a bad connection. */
    private suspend fun <T> again(block: suspend () -> T): T {
        repeat(2) { n ->
            try {
                return block()
            } catch (e: kotlin.coroutines.cancellation.CancellationException) {
                throw e
            } catch (_: Exception) {
                delay(700L * (n + 1))
            }
        }
        return block()
    }

    private suspend fun joinedIds(): Set<String> = again {
        val (code, json) = MatrixHttp.request(session, "GET", "/_matrix/client/v3/joined_rooms", returnErrors = true)
        // The sign-in is renewed by the SDK, as part of any request of its own.
        if (code == 401) runCatching { client.searchUsers(session.userId, 1u) }
        val ids = json.optJSONArray("joined_rooms")
        if (code != 200 || ids == null) error(json.optString("error").ifBlank { Strings.str(R.string.http, code) })
        (0 until ids.length()).mapTo(HashSet()) { ids.getString(it) }
    }

    private suspend fun markOf(roomId: String): String? = again {
        MatrixHttp.request(session, "GET", "/_matrix/client/v3/rooms/${MatrixHttp.enc(roomId)}/state/m.room.create").second.optString(MARK).ifEmpty { null }
    }

    /**
     * Not with the SDK's createRoom: that asks up to three times when an answer is lost, and it can't leave a mark.
     * [body] is what the SDK would send.
     */
    private suspend fun create(room: NewRoom, body: JSONObject): String = room.create(body.toString(), ::joinedIds, ::markOf) { mark ->
        val sent = JSONObject(body.toString()).put("creation_content", JSONObject().put(MARK, mark))
        val (code, json) = MatrixHttp.request(session, "POST", "/_matrix/client/v3/createRoom", sent, returnErrors = true, once = true)
        val id = json.optString("room_id")
        if (code in 200..299 && id.startsWith("!")) return@create id
        // Only the server's own answer counts; a proxy's page doesn't say whether the room was made.
        if (code == 401 || code in 400..499 && json.optString("errcode").startsWith("M_")) {
            throw RoomRefusedException(json.optString("error").ifBlank { Strings.str(R.string.http, code) })
        }
        error("HTTP $code")
    }

    private fun encryption() = JSONArray().put(
        JSONObject().put("type", "m.room.encryption").put("state_key", "").put("content", JSONObject().put("algorithm", "m.megolm.v1.aes-sha2")),
    )

    /** Waits (briefly) for a room we just created to come back through sync, so its screen can open it. */
    private suspend fun awaitRoom(roomId: String) {
        withTimeoutOrNull(15_000) { runCatching { client.awaitRoomRemoteEcho(roomId).close() } }
    }

    /** [attempt] belongs to the page: asking again from there first looks for the room it may have made already. */
    suspend fun createRoom(name: String, topic: String?, isPublic: Boolean, encrypted: Boolean, alias: String?, invite: List<String>, attempt: NewRoom): String = io {
        val body = JSONObject().put("name", name).put("is_direct", false)
            .put("visibility", if (isPublic) "public" else "private").put("preset", if (isPublic) "public_chat" else "private_chat")
        topic?.takeIf { it.isNotBlank() }?.let { body.put("topic", it) }
        if (invite.isNotEmpty()) body.put("invite", JSONArray(invite))
        if (encrypted && !isPublic) body.put("initial_state", encryption())
        alias?.takeIf { isPublic && it.isNotBlank() }?.let { body.put("room_alias_name", it) }
        create(attempt, body).also { awaitRoom(it) }
    }

    /** Joins by room ID (!abc:server) or address (#room:server). Returns the room ID. */
    /**
     * What a room from a link is (name, topic, members), asked from the homeserver before joining, or null
     * when the server can't tell (a private room, an unreachable server).
     */
    suspend fun preview(idOrAlias: String, via: List<String> = emptyList()): RoomLinkPreview? = io {
        runCatching {
            val target = idOrAlias.trim()
            val preview = withTimeoutOrNull(15_000) {
                if (target.startsWith("#")) client.getRoomPreviewFromRoomAlias(target)
                else client.getRoomPreviewFromRoomId(target, via)
            } ?: return@runCatching null
            preview.use {
                val info = it.info()
                RoomLinkPreview(
                    roomId = info.roomId,
                    alias = info.canonicalAlias,
                    name = info.name?.takeIf { n -> n.isNotBlank() },
                    topic = info.topic?.takeIf { t -> t.isNotBlank() },
                    members = info.numJoinedMembers.toLong(),
                )
            }
        }.getOrNull()
    }

    suspend fun join(idOrAlias: String, via: List<String> = emptyList()): String = io {
        client.joinRoomByIdOrAlias(idOrAlias.trim(), via).use { it.id() }
    }

    // region encryption recovery

    /** Turns on key storage and returns the new recovery key to show once. */
    suspend fun enableRecovery(passphrase: String?, onProgress: (String) -> Unit): String = io {
        client.encryption().enableRecovery(
            waitForBackupsToUpload = false,
            passphrase = passphrase?.takeIf { it.isNotBlank() },
            progressListener = object : EnableRecoveryProgressListener {
                override fun onUpdate(status: EnableRecoveryProgress) {
                    onProgress(
                        when (status) {
                            is EnableRecoveryProgress.Starting -> Strings.str(R.string.starting)
                            is EnableRecoveryProgress.CreatingBackup -> Strings.str(R.string.creating_key_backup)
                            is EnableRecoveryProgress.CreatingRecoveryKey -> Strings.str(R.string.creating_recovery_key)
                            is EnableRecoveryProgress.BackingUp -> Strings.str(R.string.backing_up_keys, status.backedUpCount, status.totalCount)
                            is EnableRecoveryProgress.RoomKeyUploadError -> Strings.str(R.string.some_keys_couldn_t_be_uploaded_yet)
                            is EnableRecoveryProgress.Done -> Strings.str(R.string.lock_done)
                        }
                    )
                }
            },
        )
    }

    suspend fun recover(key: String) = io { client.encryption().recover(key.trim()) }
    suspend fun resetRecoveryKey(): String = io { client.encryption().resetRecoveryKey() }
    suspend fun disableRecovery() = io { client.encryption().disableRecovery() }

    /**
     * Starts resetting the cryptographic identity (when no other device or recovery key is available).
     * Password servers need the password; OAuth servers need approval in the browser first.
     */
    suspend fun beginIdentityReset(): IdentityReset? = io {
        client.encryption().resetIdentity()?.let { IdentityReset(it, session.userId) }
    }

    // endregion

    // region notification defaults

    suspend fun defaultMode(oneToOne: Boolean): RoomNotificationMode = io {
        session.notificationSettings().getDefaultRoomNotificationMode(isEncrypted = true, isOneToOne = oneToOne)
    }

    suspend fun setDefaultMode(oneToOne: Boolean, mode: RoomNotificationMode) = io {
        val s = session.notificationSettings()
        s.setDefaultRoomNotificationMode(true, oneToOne, mode)
        s.setDefaultRoomNotificationMode(false, oneToOne, mode)
    }

    suspend fun mentionsEnabled(): Boolean = io { session.notificationSettings().isUserMentionEnabled() }
    suspend fun setMentionsEnabled(on: Boolean) = io {
        val s = session.notificationSettings()
        s.setUserMentionEnabled(on)
        s.setRoomMentionEnabled(on)
    }

    suspend fun invitesEnabled(): Boolean = io { session.notificationSettings().isInviteForMeEnabled() }
    suspend fun setInvitesEnabled(on: Boolean) = io { session.notificationSettings().setInviteForMeEnabled(on) }

    // endregion

    private suspend fun <T> io(block: suspend () -> T): T = withContext(Dispatchers.IO) { block() }
}

class IdentityReset(private val handle: IdentityResetHandle, private val userId: String) {
    /** For OAuth servers: the page where the reset must be approved before calling [confirm]. */
    val approvalUrl: String? = (handle.authType() as? CrossSigningResetAuthType.OAuth)?.info?.approvalUrl
    val needsPassword: Boolean = handle.authType() is CrossSigningResetAuthType.Uiaa

    suspend fun confirm(password: String?) = withContext(Dispatchers.IO) {
        when (val type = handle.authType()) {
            is CrossSigningResetAuthType.Uiaa -> handle.reset(
                AuthData.Password(AuthDataPasswordDetails(identifier = userId, password = password.orEmpty(), session = type.info.session))
            )
            is CrossSigningResetAuthType.OAuth -> handle.reset(AuthData.OAuth(type.info.session))
        }
    }

    suspend fun cancel() = withContext(Dispatchers.IO) { runCatching { handle.cancel() } }
}

/** Public room directory search on the home server (or another server). */
class DirectorySearch(session: MatrixSession) {
    private val search: RoomDirectorySearch = session.client.roomDirectorySearch()
    private var handle: TaskHandle? = null
    private val items = ArrayList<RoomDescription>()
    private val _results = MutableStateFlow<List<RoomDescription>>(emptyList())
    val results: StateFlow<List<RoomDescription>> = _results.asStateFlow()

    suspend fun query(text: String?, server: String?) = withContext(Dispatchers.IO) {
        if (handle == null) {
            handle = search.results(object : RoomDirectorySearchEntriesListener {
                override fun onUpdate(roomEntriesUpdate: List<RoomDirectorySearchEntryUpdate>) {
                    synchronized(items) {
                        for (u in roomEntriesUpdate) when (u) {
                            is RoomDirectorySearchEntryUpdate.Append -> items.addAll(u.values)
                            is RoomDirectorySearchEntryUpdate.PushBack -> items.add(u.value)
                            is RoomDirectorySearchEntryUpdate.PushFront -> items.add(0, u.value)
                            is RoomDirectorySearchEntryUpdate.Insert -> items.add(u.index.toInt().coerceAtMost(items.size), u.value)
                            is RoomDirectorySearchEntryUpdate.Set -> if (u.index.toInt() < items.size) items[u.index.toInt()] = u.value
                            is RoomDirectorySearchEntryUpdate.Remove -> if (u.index.toInt() < items.size) items.removeAt(u.index.toInt())
                            is RoomDirectorySearchEntryUpdate.Truncate -> while (items.size > u.length.toInt()) items.removeAt(items.lastIndex)
                            is RoomDirectorySearchEntryUpdate.Reset -> { items.clear(); items.addAll(u.values) }
                            RoomDirectorySearchEntryUpdate.Clear -> items.clear()
                            RoomDirectorySearchEntryUpdate.PopBack -> items.removeLastOrNull()
                            RoomDirectorySearchEntryUpdate.PopFront -> items.removeFirstOrNull()
                        }
                        _results.value = ArrayList(items)
                    }
                }
            })
        }
        search.search(text?.takeIf { it.isNotBlank() }, 30u, server?.takeIf { it.isNotBlank() })
    }

    suspend fun more() = withContext(Dispatchers.IO) { runCatching { if (!search.isAtLastPage()) search.nextPage() } }

    fun close() { runCatching { handle?.cancel() } }
}
