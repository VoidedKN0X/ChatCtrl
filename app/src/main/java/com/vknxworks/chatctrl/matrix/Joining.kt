package com.vknxworks.chatctrl.matrix

import org.matrix.rustcomponents.sdk.Membership
import org.matrix.rustcomponents.sdk.Room

/**
 * Coming into a room and going out of it. For a direct chat you were invited to, the Matrix library also changes your list of
 * direct chats, see [AccountLists.withDirect].
 */
object Joining {
    suspend fun join(session: MatrixSession, room: Room) {
        if (!room.directInvitation()) return room.join()
        AccountLists.withDirect(session) {
            // A second tap waited here behind the first one.
            if (room.membership() != Membership.JOINED) joined(room) { room.join() }
        }
    }

    /** Joins by address or ID; that can be one you have an invitation to. Returns its room ID. */
    suspend fun join(session: MatrixSession, idOrAlias: String, via: List<String>): String {
        val client = session.client
        suspend fun plain() = client.joinRoomByIdOrAlias(idOrAlias, via).use { it.id() }
        val invited = client.rooms().any { room -> room.use { it.membership() == Membership.INVITED } }
        val id = if (idOrAlias.startsWith("#") && invited) client.resolveRoomAlias(idOrAlias)?.roomId else idOrAlias
        val room = id?.takeIf { it.startsWith("!") }?.let { client.getRoom(it) } ?: return plain()
        return room.use {
            if (!it.directInvitation()) return@use plain()
            AccountLists.withDirect(session) { joined(it) { plain() } }
            it.id()
        }
    }

    /** Leaves, or declines an invitation. The library forgets a declined one, and takes it off your list if it's there. */
    suspend fun leave(session: MatrixSession, room: Room) {
        if (room.membership() == Membership.INVITED && room.listed(session)) AccountLists.withDirect(session) { room.leave() } else room.leave()
    }

    suspend fun forget(session: MatrixSession, room: Room) {
        if (room.listed(session)) AccountLists.withDirect(session) { room.forget() } else room.forget()
    }

    private suspend fun Room.directInvitation() = membership() == Membership.INVITED && runCatching { isDirect() }.getOrDefault(true)

    private suspend fun Room.listed(session: MatrixSession) = AccountLists.holds(AccountLists.ownDirect(session), id())

    /** You are in the room, also when the list of direct chats couldn't be written after that. */
    private suspend fun joined(room: Room, join: suspend () -> Unit) {
        try {
            join()
        } catch (e: Exception) {
            if (room.membership() != Membership.JOINED) throw e
        }
    }
}
