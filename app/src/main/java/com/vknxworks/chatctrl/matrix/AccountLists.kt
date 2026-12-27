package com.vknxworks.chatctrl.matrix

import com.vknxworks.chatctrl.R
import com.vknxworks.chatctrl.Strings
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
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
        val path = "/_matrix/client/v3/user/${MatrixHttp.enc(session.userId)}/account_data/${MatrixHttp.enc(type)}"
        val (code, json) = MatrixHttp.request(session, "GET", path, returnErrors = true, needsBody = true)
        val now = toChange(code, json) ?: error(json.optString("error").ifBlank { Strings.str(R.string.http, code) })
        next(now)?.let { session.client.setAccountData(type, it.toString()) }
    }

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

    private const val IGNORED_USERS = "ignored_users"
}
