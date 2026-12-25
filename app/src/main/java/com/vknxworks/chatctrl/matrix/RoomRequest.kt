package com.vknxworks.chatctrl.matrix

import org.json.JSONArray
import org.json.JSONObject

/** What ChatCtrl asks the server for when it makes a room: the same as the Matrix SDK's createRoom, field by field. */
internal object RoomRequest {
    /** Where [NewRoom]'s mark stands in a room's creation event. */
    const val MARK = "com.vknxworks.chatctrl.attempt"

    /** A direct chat: private, encrypted, and with the other person as much in charge as you. */
    fun direct(userId: String): JSONObject = privately(encrypted = true)
        .put("preset", "trusted_private_chat").put("is_direct", true).put("invite", JSONArray(listOf(userId)))

    fun room(name: String, topic: String?, isPublic: Boolean, encrypted: Boolean, alias: String?, invite: List<String>): JSONObject {
        val body = if (!isPublic) privately(encrypted).put("preset", "private_chat")
        else JSONObject().put("visibility", "public").put("preset", "public_chat").apply { alias?.takeIf { it.isNotBlank() }?.let { put("room_alias_name", it) } }
        body.put("name", name).put("is_direct", false)
        topic?.takeIf { it.isNotBlank() }?.let { body.put("topic", it) }
        if (invite.isNotEmpty()) body.put("invite", JSONArray(invite))
        return body
    }

    /** Encryption is part of the request, so there's no moment without it. The presets make both kinds invite-only. */
    private fun privately(encrypted: Boolean) = JSONObject().put("visibility", "private").apply {
        if (encrypted) put(
            "initial_state",
            JSONArray().put(
                JSONObject().put("type", "m.room.encryption").put("state_key", "").put("content", JSONObject().put("algorithm", "m.megolm.v1.aes-sha2")),
            ),
        )
    }

    fun marked(body: JSONObject, mark: String): JSONObject = JSONObject(body.toString()).put("creation_content", JSONObject().put(MARK, mark))

    /** The account's list of direct chats [json] with [roomId] in it for [userId]; null when the list can't be understood. */
    fun withDirect(json: String, userId: String, roomId: String): String? {
        val all = runCatching { JSONObject(json) }.getOrNull() ?: return null
        val rooms = if (all.has(userId)) all.optJSONArray(userId) ?: return null else JSONArray()
        if ((0 until rooms.length()).any { rooms.optString(it) == roomId }) return json
        return all.put(userId, rooms.put(roomId)).toString()
    }
}
