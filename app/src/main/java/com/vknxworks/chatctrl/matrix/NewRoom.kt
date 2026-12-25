package com.vknxworks.chatctrl.matrix

import java.util.UUID
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.delay

/** The room was asked for, no usable answer came, and it isn't among your chats (yet). */
class RoomUnsureException(cause: Throwable) : Exception(cause)

/** The server said no itself: nothing was made. */
class RoomRefusedException(message: String) : Exception(message)

/**
 * One new room, from one page. Asking twice makes two, so it is asked for once, with a random mark of this page's own
 * in the room's creation event, which nobody can change later. When no answer came, the new room is looked for by that
 * mark, now and before the same page asks again. A name or a person proves nothing: another chat is never opened as
 * if it were the new one.
 */
class NewRoom {
    private class Attempt(val what: String, val before: Set<String>) {
        val mark: String = UUID.randomUUID().toString()
        val others = HashSet<String>()
    }

    private var attempt: Attempt? = null

    /**
     * [what]: everything that is asked for; something else is another room. [joined]: your chats now, by the server.
     * [markOf]: the mark in a chat's creation event, or null; throws when it can't be read. [ask]: sends it once, with
     * the mark, and throws [RoomRefusedException] when surely nothing was made.
     */
    suspend fun create(what: String, joined: suspend () -> Set<String>, markOf: suspend (String) -> String?, tries: Int = 8, pause: Long = 1_500, ask: suspend (mark: String) -> String): String {
        attempt?.takeIf { it.what == what }?.let { a -> find(a, joined, markOf)?.let { attempt = null; return it } }
        // Nothing was sent yet when this fails.
        val a = attempt?.takeIf { it.what == what } ?: Attempt(what, joined()).also { attempt = it }
        try {
            return ask(a.mark).also { attempt = null }
        } catch (e: CancellationException) {
            throw e
        } catch (e: RoomRefusedException) {
            // An earlier one without an answer may still turn up, so this attempt is kept.
            throw e
        } catch (e: Throwable) {
            repeat(tries) {
                runCatching { find(a, joined, markOf) }.onFailure { if (it is CancellationException) throw it }.getOrNull()?.let { attempt = null; return it }
                delay(pause)
            }
            throw RoomUnsureException(e)
        }
    }

    private suspend fun find(a: Attempt, joined: suspend () -> Set<String>, markOf: suspend (String) -> String?): String? {
        for (id in joined() - a.before - a.others) if (markOf(id) == a.mark) return id else a.others += id
        return null
    }
}
