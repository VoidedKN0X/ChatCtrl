package com.vknxworks.chatctrl.matrix

import java.io.File
import java.util.Collections
import java.util.UUID

/**
 * The copies of picked and shared files on their way out. The others in the chat see the name of the copy, so it keeps
 * the file's own name; a folder of its own for each keeps two files with the same name apart.
 */
object OutgoingFiles {
    private const val PREFIX = "file-"

    /** What a file system takes for one name, in bytes, with some room left. */
    private const val MAX_BYTES = 200
    private const val MAX_ENDING_BYTES = 32

    /** The folders in use by this process. */
    private val inUse: MutableSet<String> = Collections.synchronizedSet(HashSet())

    /** Calls [send] with an empty place for [name] in a new folder under [dir]; the folder is gone afterwards, sent or not. */
    suspend fun <T> use(dir: File, name: String, send: suspend (File) -> T): T {
        val folder = File(dir, PREFIX + UUID.randomUUID())
        inUse += folder.name
        try {
            folder.mkdirs() // Not possible, on a full phone for example: writing the file says why.
            return send(File(folder, safeName(name)))
        } finally {
            folder.deleteRecursively()
            inUse -= folder.name
        }
    }

    /** A folder made here that nothing is being sent from any more: left over when ChatCtrl was ended. */
    fun leftOver(file: File): Boolean = file.name.startsWith(PREFIX) && file.name !in inUse

    fun busy(file: File): Boolean = file.name in inUse

    /**
     * [name] comes from another app: only its last part, without anything that isn't shown (control characters, marks
     * that turn the direction of the text), never empty or a folder, and short enough, with its ending kept.
     */
    fun safeName(name: String): String {
        val plain = buildString {
            name.substringAfterLast('/').substringAfterLast('\\').codePoints().forEach { c ->
                when (Character.getType(c).toByte()) {
                    Character.CONTROL, Character.SURROGATE, Character.LINE_SEPARATOR, Character.PARAGRAPH_SEPARATOR -> {}
                    // Joins the parts of one emoji.
                    Character.FORMAT -> if (c == 0x200D) appendCodePoint(c)
                    else -> appendCodePoint(c)
                }
            }
        }.trim()
        if (plain.isEmpty() || plain.all { it == '.' }) return "upload"
        if (bytes(plain) <= MAX_BYTES) return plain
        val dot = plain.lastIndexOf('.')
        val ending = if (dot > 0) plain.substring(dot).takeIf { bytes(it) <= MAX_ENDING_BYTES }.orEmpty() else ""
        return cut(plain.removeSuffix(ending), MAX_BYTES - bytes(ending)).trimEnd() + ending
    }

    private fun bytes(s: String) = s.toByteArray(Charsets.UTF_8).size

    /** The start of [s] that fits in [max] bytes, never half a character. */
    private fun cut(s: String, max: Int): String {
        var end = 0
        var used = 0
        while (end < s.length) {
            val c = s.codePointAt(end)
            used += bytes(String(Character.toChars(c)))
            if (used > max) break
            end += Character.charCount(c)
        }
        return s.substring(0, end)
    }
}
