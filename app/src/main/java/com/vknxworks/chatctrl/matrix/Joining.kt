package com.vknxworks.chatctrl.matrix

import android.os.Handler
import android.os.Looper
import android.widget.Toast
import com.vknxworks.chatctrl.ChatCtrlApp
import com.vknxworks.chatctrl.R
import com.vknxworks.chatctrl.Strings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.matrix.rustcomponents.sdk.Membership
import org.matrix.rustcomponents.sdk.Room

/**
 * Coming into a room and going out of it. For a direct chat you were invited to, the Matrix library also changes your list of
 * direct chats, see [AccountLists.withDirect].
 */
object Joining {
    private val _busy = MutableStateFlow<Set<String>>(emptySet())

    /** The rooms you are coming into or going out of right now. */
    val busy: StateFlow<Set<String>> = _busy.asStateFlow()

    /** Goes on when you leave the page: it can wait for your list of direct chats. One thing at a time per room. */
    fun start(session: MatrixSession, roomId: String, onError: (Throwable) -> Unit = ::say, act: suspend (Room) -> Unit) {
        if (roomId in _busy.getAndUpdate { it + roomId }) return
        session.scope.launch {
            try {
                val room = session.getRoom(roomId) ?: error(Strings.str(R.string.this_room_isn_t_available_yet_it_may))
                room.use { act(it) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onError(e)
            }
        }.invokeOnCompletion { _busy.update { it - roomId } }
    }

    /** For when there is no page of the room to show it on. */
    fun say(e: Throwable) {
        Handler(Looper.getMainLooper()).post { Toast.makeText(ChatCtrlApp.instance, e.userMessage(), Toast.LENGTH_LONG).show() }
    }

    suspend fun join(session: MatrixSession, room: Room) {
        if (room.directInvitation()) AccountLists.withDirect(session) { joined(room) { room.join() } } else room.join()
        session.refreshRoom(room.id())
    }

    /** Joins by address or ID; that can be one you have an invitation to. Returns its room ID. Goes on when you leave the page too. */
    suspend fun join(session: MatrixSession, idOrAlias: String, via: List<String>): String =
        session.scope.async { byAddress(session, idOrAlias, via) }.await()

    private suspend fun byAddress(session: MatrixSession, idOrAlias: String, via: List<String>): String {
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
