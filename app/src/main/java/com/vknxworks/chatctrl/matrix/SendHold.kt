package com.vknxworks.chatctrl.matrix

import org.matrix.rustcomponents.sdk.Room
import uniffi.matrix_sdk_base.EncryptionState
import java.util.concurrent.ConcurrentHashMap

/**
 * While the settings can't be read it isn't known whether "Verified devices only" was on, so which devices may get the keys
 * of a message. Then nothing you write goes out to an encrypted chat ([on], for as long as the session is open): the
 * library's send queues are stopped before the session is restored, and what you send waits in its store, also after
 * ChatCtrl was closed. A chat that is known not to be encrypted has no keys to give and goes on.
 *
 * One of these per session: it knows which chats have a queue in it ([queued]).
 */
class SendHold(val on: Boolean) {
    /** The chats that surely have a queue. */
    private val queued = ConcurrentHashMap.newKeySet<String>()

    fun holds(state: EncryptionState): Boolean = on && state != EncryptionState.NOT_ENCRYPTED

    suspend fun holds(room: Room): Boolean {
        if (!on) return false
        val known = room.encryptionState()
        return holds(if (known == EncryptionState.UNKNOWN) runCatching { room.latestEncryptionState() }.getOrDefault(known) else known)
    }

    /**
     * Lets what waits in [room] go out, unless it is held: then it stays shut. The only place that opens a chat's queue.
     * True when it is held.
     */
    suspend fun open(room: Room): Boolean {
        if (!holds(room)) {
            // The library makes a chat's queue the first time it needs one, and that only works inside a call of its own, such as
            // making the timeline. enableSendQueue() isn't one: without a queue it fails, and after that no chat can send any more.
            if (room.id() !in queued) {
                room.timeline().destroy()
                queued += room.id()
            }
            room.enableSendQueue(true)
            // Looked at again: it can have become encrypted just now.
            if (!holds(room)) return false
        }
        shut(room)
        return true
    }

    /** A chat that became encrypted. One that was never opened here is shut already, like all of them. */
    fun shut(room: Room) {
        if (room.id() in queued) room.enableSendQueue(false)
    }

    /** Starting a call is refused in a held chat; joining one that goes on, or answering, isn't. */
    fun refusesCall(state: EncryptionState, goingOn: Boolean, answering: Boolean): Boolean = holds(state) && !goingOn && !answering

    suspend fun refusesCall(room: Room, answering: Boolean): Boolean =
        holds(room) && refusesCall(EncryptionState.ENCRYPTED, runCatching { room.roomInfo().hasRoomCall }.getOrDefault(false), answering)
}
