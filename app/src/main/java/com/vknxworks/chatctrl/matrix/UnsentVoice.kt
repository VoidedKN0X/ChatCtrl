package com.vknxworks.chatctrl.matrix

import com.vknxworks.chatctrl.data.VoiceStore
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Voice messages that were recorded and aren't known to be sent, per chat ([key]). A recording exists nowhere else, so
 * its own copy ([store]) only goes once the server has the message or you deleted it. [clips] are the ones to show with
 * "Try again": refused right away, given back by the Matrix library, or still without a word a day later.
 */
object UnsentVoice {
    /** [unsure]: the library had taken it and never said whether it was sent. */
    data class Clip(val file: File, val durationMs: Long, val waveform: List<Float>, val replyTo: String?, val unsure: Boolean = false)

    private const val DAY = 24 * 3_600_000L

    /** A thread has its own. */
    fun key(roomId: String, threadRootId: String?) = "$roomId:${threadRootId.orEmpty()}"

    private val _clips = MutableStateFlow<Map<String, List<Clip>>>(emptyMap())
    val clips: StateFlow<Map<String, List<Clip>>> = _clips.asStateFlow()

    @Volatile private var store: VoiceStore? = null
    @Volatile private var user = ""

    /** Taken by the library, not known to be sent: by file name, with the chat and the clip. */
    private val waiting = ConcurrentHashMap<String, Pair<String, Clip>>()

    /** The account is open: what it left unsent comes back. [dir]: where a recording goes to be sent. */
    fun open(store: VoiceStore, user: String, dir: File, now: Long = System.currentTimeMillis()) {
        _clips.value = emptyMap()
        waiting.clear()
        this.store = store
        this.user = user
        for (n in store.all(user)) {
            val clip = Clip(File(dir, n.name), n.durationMs, n.waveform, n.replyTo)
            if (n.queued) waiting[n.name] = n.room to clip
            if (!n.queued) keep(n.room, clip) else if (now - n.at > DAY) keep(n.room, clip.copy(unsure = true))
        }
    }

    fun keep(room: String, clip: Clip) = _clips.update { it + (room to (it[room].orEmpty().filter { c -> c.file != clip.file } + clip)) }

    /** Out of the list, before it is sent again: what fails again comes back through [keep]. */
    fun take(room: String, clip: Clip) = drop { r, c -> r == room && c.file == clip.file }

    private fun drop(which: (String, Clip) -> Boolean) =
        _clips.update { all -> all.mapValues { (r, l) -> l.filterNot { which(r, it) } }.filterValues { it.isNotEmpty() } }

    fun delete(room: String, clip: Clip) {
        take(room, clip)
        forget(clip.file.name)
        clip.file.delete()
    }

    /** [file] waits here: no clean-up may take it. */
    fun holds(file: File): Boolean = waiting.containsKey(file.name) || _clips.value.values.any { l -> l.any { it.file == file } }

    /** Whether something sent from this chat may be a recording that waits for that. */
    fun waitsIn(roomId: String): Boolean = waiting.values.any { it.first.startsWith("$roomId:") }

    /** The server has the message with this file name, or you took it back: its copy isn't needed any more. */
    fun sent(name: String) {
        val had = waiting[name] ?: return
        drop { _, c -> c.file.name == name }
        forget(name)
        had.second.file.delete()
    }

    /** The message is in the chat with its own "Try again": not offered here as well. */
    fun shown(name: String) {
        if (waiting.containsKey(name)) drop { _, c -> c.file.name == name && c.unsure }
    }

    /** The library lost the sound itself: back to "not sent". */
    fun lost(name: String) {
        val (room, clip) = waiting.remove(name) ?: return
        runCatching { store?.queued(name, false) }
        keep(room, clip.copy(unsure = false))
    }

    private fun forget(name: String) {
        waiting.remove(name)
        runCatching { store?.delete(name) }
    }

    /** Whether signing out would delete something that isn't known to be sent. */
    fun any(): Boolean = waiting.isNotEmpty() || _clips.value.isNotEmpty()

    /** You signed out: your recordings go with everything else. */
    fun signedOut() {
        val s = store
        forgetAll()
        runCatching { s?.clear(user) }
    }

    /** The server ended the session, which nobody here asked for: they come back when you sign in again. */
    fun sessionEnded() {
        val s = store
        forgetAll()
        runCatching { s?.unsure(user) }
    }

    private fun forgetAll() {
        _clips.value = emptyMap()
        waiting.clear()
        store = null
    }

    /**
     * Gives [clip] to the library with [send]. It keeps its own copy until [sent]; without one (a full phone, say) the
     * recording itself stays. What [send] refuses comes back in [clips], also after ChatCtrl was closed.
     */
    suspend fun send(room: String, clip: Clip, send: suspend (Clip) -> Unit) {
        val name = clip.file.name
        val s = store
        var copied = false
        // Sent before this returns: the word for it must find it.
        waiting[name] = room to clip.copy(unsure = false)
        try {
            if (!clip.file.exists()) checkNotNull(s).restore(name, clip.file)
            copied = s != null && runCatching { s.save(clip.file, user, room, clip.durationMs, clip.waveform, clip.replyTo); s.queued(name, true) }.isSuccess
            send(clip)
        } catch (e: Throwable) {
            waiting.remove(name)
            runCatching { s?.queued(name, false) }
            keep(room, clip.copy(unsure = false))
            throw e
        }
        if (copied) clip.file.delete()
    }
}
