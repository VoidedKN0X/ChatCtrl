package com.vknxworks.chatctrl.matrix

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.ConcurrentHashMap

/**
 * A message that fails for a passing reason (no connection, a server that is down or busy) makes the library stop the
 * sending in its chat, and what is written after it would wait for ever. This opens the chats again by itself: after a
 * growing pause, at once when the connection comes back, and when something new is written there. The library keeps the
 * order, and each message its number, so one that did arrive isn't there twice.
 *
 * [open] opens one chat; it has to go through [SendHold]. [running] tells whether syncing works: nothing is tried without it.
 */
class SendAgain(
    private val running: StateFlow<Boolean>,
    private val now: () -> Long,
    private val firstPause: Long = 5_000L,
    private val lastPause: Long = 300_000L,
    private val open: suspend (roomId: String) -> Unit,
) {
    /** The chats whose sending stopped. */
    private val stopped = ConcurrentHashMap.newKeySet<String>()
    private val wake = Channel<Unit>(Channel.CONFLATED)
    @Volatile private var pause = firstPause
    @Volatile private var lastTry = 0L
    /** The server asked not to be bothered before this moment. */
    @Volatile private var notBefore = 0L

    /** A message in [roomId] failed; [passing]: trying again can help. One that the server refused waits for you. */
    fun failed(roomId: String, passing: Boolean) {
        if (!passing) return
        // Long after the last try: a new outage, not the same one.
        if (now() - lastTry > 2 * pause + SLOW_ANSWER) pause = firstPause
        stopped += roomId
        wake.trySend(Unit)
    }

    /**
     * The library stops the sending in a chat also after something the server refused, and that can be a reaction or an edit,
     * where nothing shows it. It keeps what was refused aside, so the rest can go on: at once, or when the connection is back.
     */
    suspend fun refused(roomId: String) {
        if (running.value && now() >= notBefore) runCatching { open(roomId) }
        else {
            stopped += roomId
            wake.trySend(Unit)
        }
    }

    /** The server has too much to do and asks for [ms] of rest. */
    fun askedToWait(ms: Long) {
        notBefore = maxOf(notBefore, now() + ms.coerceIn(0, MOST_ASKED))
        wake.trySend(Unit)
    }

    /** A message arrived. */
    fun sent() { pause = firstPause }

    /** Something new was written in [roomId]: what waits there goes out now, unless the server asked for rest. */
    suspend fun written(roomId: String) {
        if (now() >= notBefore && stopped.remove(roomId)) tryRoom(roomId)
    }

    /** Runs as long as the session; without a stopped chat it only waits to be told. */
    suspend fun run() {
        while (true) {
            wake.receive()
            val since = now()
            while (stopped.isNotEmpty()) {
                if (!running.value) {
                    running.first { it }
                    if (now() < notBefore) continue
                } else {
                    val left = maxOf(since.coerceAtLeast(lastTry) + pause, notBefore) - now()
                    if (left > 0) {
                        // Until then, or until something changes: the server asks for rest, or the connection goes.
                        withTimeoutOrNull(left) { running.first { !it } }
                        continue
                    }
                }
                val rooms = stopped.toList()
                stopped.removeAll(rooms.toSet())
                pause = (pause * 2).coerceAtMost(lastPause)
                rooms.forEach { tryRoom(it) }
            }
        }
    }

    private suspend fun tryRoom(roomId: String) {
        lastTry = now()
        runCatching { open(roomId) }
    }

    companion object {
        /** The longest rest a server gets. */
        const val MOST_ASKED = 3_600_000L
        /** A try can take this long to fail. */
        private const val SLOW_ANSWER = 60_000L
    }
}
