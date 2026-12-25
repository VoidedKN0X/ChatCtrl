package com.vknxworks.chatctrl.matrix

import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Voice messages that were recorded and that the Matrix SDK didn't take, per chat ([key]). A recording exists nowhere else, so its
 * file only goes once it was sent or you deleted it. Kept while ChatCtrl runs, also when you leave the chat.
 */
object UnsentVoice {
    data class Clip(val file: File, val durationMs: Long, val waveform: List<Float>, val replyTo: String?)

    /** A thread has its own. */
    fun key(roomId: String, threadRootId: String?) = "$roomId:${threadRootId.orEmpty()}"

    private val _clips = MutableStateFlow<Map<String, List<Clip>>>(emptyMap())
    val clips: StateFlow<Map<String, List<Clip>>> = _clips.asStateFlow()

    fun keep(room: String, clip: Clip) = _clips.update { it + (room to (it[room].orEmpty() - clip + clip)) }

    /** Out of the list, before it is sent again: what fails again comes back through [keep]. */
    fun take(room: String, clip: Clip) = _clips.update { all -> (all + (room to (all[room].orEmpty() - clip))).filterValues { it.isNotEmpty() } }

    fun delete(room: String, clip: Clip) {
        take(room, clip)
        clip.file.delete()
    }

    /** [file] waits here: no clean-up may take it. */
    fun holds(file: File): Boolean = _clips.value.values.any { l -> l.any { it.file == file } }

    /** Signed out: the files are deleted with everything else. */
    fun clear() { _clips.value = emptyMap() }

    /** Sends [clip] with [send] and deletes the recording only when that didn't throw. */
    suspend fun send(room: String, clip: Clip, send: suspend (Clip) -> Unit) {
        try {
            send(clip)
        } catch (e: Throwable) {
            keep(room, clip)
            throw e
        }
        clip.file.delete()
    }
}
