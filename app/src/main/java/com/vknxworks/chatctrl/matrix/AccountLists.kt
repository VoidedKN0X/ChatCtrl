package com.vknxworks.chatctrl.matrix

import com.vknxworks.chatctrl.R
import com.vknxworks.chatctrl.Strings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject

/**
 * Lists the server keeps for the account as one piece: your sticker pack, who you ignore, your direct chats. A change writes
 * the whole list back, so it starts from the one the server has now. One this phone couldn't read, or hasn't heard of yet,
 * taken for an empty one would delete everything in it. One change at a time: the next one starts from what this one wrote.
 */
object AccountLists {
    private val turn = Mutex()

    /** Writes what [next] makes of the list [type]; nothing when that is null. */
    suspend fun change(session: MatrixSession, type: String, next: (JSONObject) -> JSONObject?): Unit = turn.withLock {
        next(read(session, type))?.let { session.client.setAccountData(type, it.toString()) }
    }

    /** The list [type] as the server has it now. Throws when that isn't known. */
    suspend fun read(session: MatrixSession, type: String): JSONObject {
        val path = "/_matrix/client/v3/user/${MatrixHttp.enc(session.userId)}/account_data/${MatrixHttp.enc(type)}"
        suspend fun ask() = try {
            MatrixHttp.request(session, "GET", path, returnErrors = true, needsBody = true)
        } catch (e: MatrixHttp.NoAnswer) {
            error(Strings.str(R.string.list_unread, e.code.toString()))
        } catch (_: java.io.IOException) {
            error(Strings.str(R.string.chats_unreachable))
        }
        var answer = ask()
        if (answer.first == 401) {
            // The sign-in is renewed by the SDK, as part of any request of its own.
            try {
                session.client.searchUsers(session.userId, 1u)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            }
            answer = ask()
        }
        val (code, json) = answer
        return toChange(code, json) ?: error(json.optString("error").ifBlank { Strings.str(R.string.list_unread, code.toString()) })
    }

    /**
     * Runs [block], in which the Matrix library writes your direct chats back by itself: it starts from the list this phone has.
     * So that one must have everything the server's has first; after signing in it comes with the first sync. Otherwise nothing is done.
     */
    suspend fun <T> withDirect(session: MatrixSession, block: suspend () -> T): T = turn.withLock {
        val server = read(session, DIRECT)
        withTimeoutOrNull(DIRECT_WAIT_MS) {
            while (!hasAll(ownDirect(session), server)) delay(500)
            true
        } ?: error(Strings.str(R.string.direct_waiting))
        block()
    }

    /** Your direct chats as this phone has them. */
    suspend fun ownDirect(session: MatrixSession): JSONObject =
        session.client.accountData(DIRECT)?.let { own -> runCatching { JSONObject(own) }.getOrNull() } ?: JSONObject()

    /** Whether [own] has every room that [server] has, with the same person. */
    internal fun hasAll(own: JSONObject, server: JSONObject): Boolean = server.keys().asSequence().all { user ->
        val rooms = server.optJSONArray(user).rooms()
        rooms.isEmpty() || own.optJSONArray(user).rooms().containsAll(rooms)
    }

    internal fun holds(list: JSONObject, roomId: String): Boolean = list.keys().asSequence().any { roomId in list.optJSONArray(it).rooms() }

    private fun JSONArray?.rooms(): Set<Any> = if (this == null) emptySet() else (0 until length()).mapTo(HashSet()) { get(it) }

    /** The list to change, from the server's answer [code] and [json]: an empty one only when the server says there is none. Null: not known. */
    internal fun toChange(code: Int, json: JSONObject): JSONObject? = when {
        code == 200 -> json
        code == 404 && json.optString("errcode") == "M_NOT_FOUND" -> JSONObject()
        else -> null
    }

    /** [list] with or without [userId] in it, everything else as it was; null when that is so already. Throws when it can't be understood. */
    internal fun ignoring(list: JSONObject, userId: String, on: Boolean): JSONObject? {
        val users = if (list.has(IGNORED_USERS)) list.getJSONObject(IGNORED_USERS) else JSONObject()
        if (users.has(userId) == on) return null
        if (on) users.put(userId, JSONObject()) else users.remove(userId)
        return list.put(IGNORED_USERS, users)
    }

    const val DIRECT = "m.direct"
    private const val DIRECT_WAIT_MS = 10_000L
    private const val IGNORED_USERS = "ignored_users"
}
