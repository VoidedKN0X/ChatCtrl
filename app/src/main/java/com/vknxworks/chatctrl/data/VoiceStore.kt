package com.vknxworks.chatctrl.data

import com.vknxworks.chatctrl.data.lock.PinSeal
import java.io.File
import java.io.FileOutputStream
import java.security.SecureRandom
import java.util.Base64

/**
 * Recordings that aren't known to be sent yet, in [dir], encrypted: a voice message exists nowhere else, and what the
 * Matrix library keeps of it lies in the cache, which Android may empty. Each has a sound file with a key of its own and
 * a note (which chat, how long) with that key, sealed by [box]. What can't be opened now stays for later.
 */
class VoiceStore(private val dir: File, private val box: TextBox, private val now: () -> Long = System::currentTimeMillis) {
    /** [queued]: the library took it, and it hasn't said yet that it was sent. */
    data class Note(val name: String, val user: String, val room: String, val durationMs: Long, val waveform: List<Float>, val replyTo: String?, val queued: Boolean, val at: Long, internal val key: String)

    private fun sound(name: String) = File(dir, "$name.sound")
    private fun note(name: String) = File(dir, "$name.note")

    /** Throws when it couldn't be written whole; one that is there already stays. */
    @Synchronized
    fun save(file: File, user: String, room: String, durationMs: Long, waveform: List<Float>, replyTo: String?) {
        if (read(file.name) != null) return
        dir.mkdirs()
        val key = ByteArray(32).also(SecureRandom()::nextBytes)
        // The sound first: a note without its sound would promise something that isn't there.
        val plain = file.readBytes()
        write(sound(file.name), PinSeal.aesEncrypt(key, plain))
        check(PinSeal.aesDecrypt(key, sound(file.name).readBytes()).contentEquals(plain)) { "read back something else" }
        write(Note(file.name, user, room, durationMs, waveform, replyTo, false, now(), Base64.getEncoder().encodeToString(key)))
    }

    @Synchronized
    fun queued(name: String, on: Boolean) {
        read(name)?.let { if (it.queued != on) write(it.copy(queued = on)) }
    }

    @Synchronized
    fun all(user: String): List<Note> = dir.listFiles { f -> f.name.endsWith(".note") }.orEmpty()
        .mapNotNull { read(it.name.removeSuffix(".note")) }.filter { it.user == user }.sortedBy { it.at }

    /** The recording itself, readable, in [to]; throws when it can't be opened. */
    @Synchronized
    fun restore(name: String, to: File) {
        val n = checkNotNull(read(name)) { "can't be opened now" }
        to.parentFile?.mkdirs()
        to.writeBytes(PinSeal.aesDecrypt(Base64.getDecoder().decode(n.key), sound(name).readBytes()))
    }

    @Synchronized
    fun delete(name: String) {
        // The note first: without it the sound is never offered again.
        note(name).delete()
        sound(name).delete()
    }

    /** The library forgot everything about [user]: whether what it had was sent can't be known any more. */
    @Synchronized
    fun unsure(user: String) = all(user).forEach { if (it.queued) write(it.copy(at = 0)) }

    @Synchronized
    fun clear(user: String) = all(user).forEach { delete(it.name) }

    @Synchronized
    fun clear() {
        dir.listFiles()?.forEach { it.delete() }
    }

    // One value per line: user, chat, length, taken by the library, since when, key, answered message, loudness bars.
    private fun read(name: String): Note? = runCatching {
        val l = (box.open(note(name).readText()) as Secret.Text).value.split('\n')
        Note(name, l[0], l[1], l[2].toLong(), l[7].split(',').filter { it.isNotEmpty() }.map { it.toFloat() }, l[6].ifEmpty { null }, l[3].toBooleanStrict(), l[4].toLong(), l[5])
    }.getOrNull()

    private fun write(n: Note) {
        val text = listOf(n.user, n.room, n.durationMs, n.queued, n.at, n.key, n.replyTo.orEmpty(), n.waveform.joinToString(",")).joinToString("\n")
        write(note(n.name), box.encrypt(text).toByteArray())
    }

    private fun write(f: File, data: ByteArray) {
        val tmp = File(dir, f.name + ".tmp")
        try {
            FileOutputStream(tmp).use { it.write(data); it.fd.sync() }
            check(tmp.renameTo(f)) { "couldn't be put in place" }
        } finally {
            tmp.delete()
        }
    }
}
