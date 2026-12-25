package com.vknxworks.chatctrl.matrix

import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.delay

/** The room was asked for and no answer came, and it isn't among your chats (yet). */
class RoomUnsureException(cause: Throwable) : Exception(cause)

/**
 * One new room, from one page: a room has no key of its own in the request, so asking twice makes two. When no answer
 * came, the new room is looked for among your chats, now and before the same page asks again.
 */
class NewRoom {
    private var before: Set<String>? = null

    /**
     * [ids]: your chats now; [isIt]: whether a chat that wasn't there before is the one asked for; [refused]: whether
     * the server itself said no, so nothing was made.
     */
    suspend fun create(
        ids: suspend () -> Set<String>,
        isIt: suspend (String) -> Boolean,
        refused: (Throwable) -> Boolean,
        tries: Int = 10,
        pause: Long = 1_000,
        ask: suspend () -> String,
    ): String {
        suspend fun found(known: Set<String>) = (ids() - known).firstOrNull { isIt(it) }
        before?.let { known -> found(known)?.let { before = null; return it } }
        val known = before ?: ids().also { before = it }
        try {
            return ask().also { before = null }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            if (refused(e)) {
                before = null
                throw e
            }
            repeat(tries) {
                found(known)?.let { before = null; return it }
                delay(pause)
            }
            throw RoomUnsureException(e)
        }
    }
}
