package com.vknxworks.chatctrl.data.lock

import android.content.Context
import android.content.SharedPreferences
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.security.MessageDigest
import java.util.Base64
import java.util.concurrent.Executor
import java.util.concurrent.Executors

/**
 * Preferences that are kept twice: as always, and in a copy beside them that Android never backs up. The same values in
 * both, so a wrapped PIN is wrapped in the copy exactly as it is in the preferences. Made for [LockVault] ([lock]), and
 * for the few others where nothing found may not mean that there was nothing ([of]).
 *
 * Why: Android reads preferences that are damaged as empty ones, without a word. For the lock that would mean "no PIN
 * was ever set", and the app would open.
 *
 * Rules (the same file in every Ctrl app: only the package name differs):
 * - each save that waits for the disk (`commit`) gets a number that goes up, and is written to the copy first and to the
 *   preferences after that. The newer of the two holds; with the same number the preferences do, because what doesn't
 *   wait for the disk (`apply`) only goes there;
 * - both carry a checksum. One that doesn't fit counts as damaged;
 * - preferences without a number, with something in them (for the lock: a PIN), are from a version before this one and
 *   hold, whatever a copy says;
 * - no copy, and preferences that are not there or are really empty: nothing was ever saved. That is written down too, in
 *   both, because from then on nothing at all is no proof of it;
 * - nothing else writes to these preferences: the checksum would no longer fit, and the older copy would hold.
 *
 * The lock:
 * - preferences that are damaged, empty or gone while the copy says "on": the lock is on at once, and the PIN and the
 *   fingerprint are checked against the copy. The wrong tries go on counting there. The preferences are only written
 *   again once the lock was [opened], got a new PIN or was turned off;
 * - both damaged: the lock is on and no PIN opens it. For [LockVault] that is a lock whose key is lost, so the lock screen
 *   offers the reset with the phone's own screen lock. Never open.
 *
 * The others:
 * - the copy puts damaged preferences right at the start. It gets what didn't wait for the disk a moment later;
 * - both damaged: [unreadable]. Everything reads as if it wasn't there and nothing is written, until [startNew]. What
 *   can't be read is kept aside then ([hasAside]), until [forget].
 */
class TwicePrefs internal constructor(
    private val prefs: SharedPreferences,
    /** The preferences' own file: tells damaged ones from empty ones. */
    private val prefsFile: File,
    private val copyFile: File,
    /** For the lock: what is there only while it is on. */
    private val pinKey: String?,
    /** Where what an `apply` changed goes to the copy; not for the lock. */
    private val later: Executor,
) : SharedPreferences {
    private class Saved(val values: Map<String, Any>, val number: Long)

    private var values: Map<String, Any> = emptyMap()
    private var number = 0L

    /** The lock's preferences aren't good, and aren't written before it was opened. */
    private var onlyCopy = false

    /** The preferences are from a version before this one, and would hold over any copy. */
    private var oldPrefs = false

    /** Something was saved, and neither the preferences nor the copy can be read. Never for the lock: that is locked then. */
    @Volatile
    var unreadable = false
        private set

    init {
        start()
    }

    // ---------------------------------------------------------------- reading

    private fun start() {
        val all = prefs.all.orEmpty().mapNotNull { (k, v) -> v?.let { k to it } }.toMap()
        val inPrefs = numbered(all)
        val copy = runCatching { decode(copyFile.readText()) }.getOrNull()
        val old = NUMBER !in all && if (pinKey != null) all[pinKey] != null else all.isNotEmpty()
        when {
            inPrefs != null && (copy == null || copy.number <= inPrefs.number) -> {
                take(inPrefs)
                // What didn't wait for the disk may be missing in the copy. For the lock that is only when the PIN was used
                // last and how much of a wait is over: the older one is the stricter one.
                val behind = copy == null || copy.number < inPrefs.number || (pinKey == null && copy.values != inPrefs.values)
                if (behind) runCatching { writeCopy(inPrefs.values, inPrefs.number) }
            }
            old -> {
                take(Saved(all - SUM, copy?.number ?: 0L))
                oldPrefs = true
                save()
            }
            copy != null -> {
                take(copy)
                // With good preferences it is only the newer one: the app ended between the two.
                if (inPrefs == null) {
                    if (pinKey != null && pinKey in copy.values) onlyCopy = true else writePrefs(wait = true)
                }
            }
            // A copy that is there and can't be read says that something was saved.
            copyFile.exists() || NUMBER in all || (all.isEmpty() && prefsDamaged()) ->
                if (pinKey != null) {
                    // Nothing that could open: LockVault can't try a PIN with it, and finds its key gone.
                    take(Saved(mapOf(pinKey to ""), 0L))
                    onlyCopy = true
                } else {
                    unreadable = true
                }
            else -> {
                // A first start without a PIN; what an earlier version left there (the note of a reset) stays.
                values = all - SUM
                save()
            }
        }
    }

    private fun take(saved: Saved) {
        values = saved.values
        number = saved.number
    }

    /** What this class wrote there, or null when it isn't (all of) that. */
    private fun numbered(all: Map<String, Any>): Saved? {
        val number = all[NUMBER] as? Long ?: return null
        val values = all - NUMBER - SUM
        return Saved(values, number).takeIf { all[SUM] == runCatching { sum(encode(values, number)) }.getOrNull() }
    }

    /** Android gave no preferences though there is a file, and it isn't the one that it writes for "nothing in it". */
    private fun prefsDamaged(): Boolean {
        if (!prefsFile.exists()) return false
        val text = runCatching { prefsFile.readText().trimEnd() }.getOrNull() ?: return true
        return !EMPTY_MAP.containsMatchIn(text)
    }

    // ---------------------------------------------------------------- writing

    /** The right PIN or the fingerprint just opened the lock: what is known of it is good, and goes back to both places. */
    @Synchronized
    fun opened() {
        if (onlyCopy) save()
    }

    /** Your choice after [unreadable]: keeps what can't be read aside and goes on with nothing. False: nothing changed. */
    @Synchronized
    fun startNew(): Boolean {
        if (!unreadable) return true
        var time = System.currentTimeMillis()
        fun aside(from: String) = File(copyFile.parentFile, "${copyFile.name}$ASIDE$time$from")
        while (aside("").exists() || aside(".xml").exists()) time++
        runCatching {
            if (prefsFile.exists()) prefsFile.copyTo(aside(".xml"))
            if (copyFile.exists() && !copyFile.renameTo(aside(""))) throw IOException("can't keep ${copyFile.name}")
        }.onFailure { return false }
        unreadable = false
        return save().also { unreadable = !it }
    }

    private fun asides(): List<File> =
        copyFile.parentFile?.listFiles { f -> f.name.startsWith(copyFile.name + ASIDE) }.orEmpty().toList()

    /** Something that couldn't be read was kept aside: what is missing here may be in it, so nothing is cleaned up for that. */
    val hasAside: Boolean get() = asides().isNotEmpty()

    /** "Forgot PIN?" and the like: everything goes, also what was kept aside. False: something is left. */
    @Synchronized
    fun forget(): Boolean {
        asides().forEach { it.delete() }
        unreadable = false
        values = emptyMap()
        return save() && !hasAside
    }

    /** To the copy, then to the preferences. True: on the disk, in at least one place that holds at the next start. */
    private fun save(): Boolean {
        val next = number + 1
        if (runCatching { writeCopy(values, next) }.isFailure) {
            // An older copy must not stay: it could hold later on.
            copyFile.delete()
            if (copyFile.exists()) return false
            number = next
            return writePrefs(wait = true)
        }
        number = next
        if (writePrefs(wait = true)) return true
        // The copy is the newer one now, and holds. Not over preferences from a version before this one.
        if (oldPrefs) copyFile.delete()
        return !oldPrefs
    }

    private fun writePrefs(wait: Boolean): Boolean {
        val edit = prefs.edit().clear()
        for ((k, v) in values) when (v) {
            is String -> edit.putString(k, v)
            is Int -> edit.putInt(k, v)
            is Long -> edit.putLong(k, v)
            is Boolean -> edit.putBoolean(k, v)
            is Float -> edit.putFloat(k, v)
            is Set<*> -> edit.putStringSet(k, v.mapTo(HashSet()) { it as String })
        }
        edit.putLong(NUMBER, number).putString(SUM, sum(encode(values, number)))
        if (!wait) {
            edit.apply()
            return true
        }
        if (!edit.commit()) return false
        onlyCopy = false
        oldPrefs = false
        return true
    }

    private fun writeCopy(values: Map<String, Any>, number: Long) {
        val text = encode(values, number)
        val tmp = File(copyFile.path + ".tmp")
        copyFile.parentFile?.mkdirs()
        try {
            FileOutputStream(tmp).use {
                it.write((text + sum(text)).toByteArray())
                it.fd.sync()
            }
            if (!tmp.renameTo(copyFile)) throw IOException("can't replace ${copyFile.name}")
        } finally {
            tmp.delete()
        }
    }

    private var copying = false

    private fun copySoon() {
        if (copying) return
        copying = true
        later.execute {
            synchronized(this) {
                copying = false
                if (!unreadable) save()
            }
        }
    }

    @Synchronized
    private fun change(clear: Boolean, puts: Map<String, Any?>, wait: Boolean): Boolean {
        if (unreadable) return false
        val before = values
        val now = (if (clear) emptyMap() else before).toMutableMap()
        for ((k, v) in puts) if (v == null) now.remove(k) else now[k] = v
        values = now
        return when {
            !onlyCopy && wait -> save()
            !onlyCopy -> writePrefs(wait = false).also { if (pinKey == null) copySoon() }
            // Turned off, or a new PIN: this lock takes the place of whatever was there.
            now[pinKey] != before[pinKey] -> save()
            // Remembered until the next save: what doesn't wait for the disk may be lost.
            !wait -> true
            else -> runCatching { writeCopy(values, number + 1) }.onSuccess { number++ }.isSuccess
        }
    }

    // ---------------------------------------------------------------- as preferences

    @Synchronized override fun getAll(): Map<String, *> = values
    @Synchronized override fun contains(key: String): Boolean = key in values
    @Synchronized override fun getString(key: String, defValue: String?): String? = values[key] as? String ?: defValue
    @Synchronized override fun getInt(key: String, defValue: Int): Int = values[key] as? Int ?: defValue
    @Synchronized override fun getLong(key: String, defValue: Long): Long = values[key] as? Long ?: defValue
    @Synchronized override fun getBoolean(key: String, defValue: Boolean): Boolean = values[key] as? Boolean ?: defValue
    @Synchronized override fun getFloat(key: String, defValue: Float): Float = values[key] as? Float ?: defValue

    @Suppress("UNCHECKED_CAST")
    @Synchronized override fun getStringSet(key: String, defValues: Set<String>?): Set<String>? = values[key] as? Set<String> ?: defValues

    // Not told to anybody: an app that listens to its preferences can't use this.
    override fun registerOnSharedPreferenceChangeListener(l: SharedPreferences.OnSharedPreferenceChangeListener?) = throw UnsupportedOperationException()
    override fun unregisterOnSharedPreferenceChangeListener(l: SharedPreferences.OnSharedPreferenceChangeListener?) = throw UnsupportedOperationException()

    override fun edit(): SharedPreferences.Editor = Edit()

    private inner class Edit : SharedPreferences.Editor {
        private val puts = LinkedHashMap<String, Any?>()
        private var clear = false

        private fun put(key: String, value: Any?): Edit {
            puts[key] = value
            return this
        }

        override fun putString(key: String, value: String?) = put(key, value)
        override fun putInt(key: String, value: Int) = put(key, value)
        override fun putLong(key: String, value: Long) = put(key, value)
        override fun putBoolean(key: String, value: Boolean) = put(key, value)
        override fun putFloat(key: String, value: Float) = put(key, value)
        override fun putStringSet(key: String, values: Set<String>?) = put(key, values?.toSet())
        override fun remove(key: String) = put(key, null)
        override fun clear(): Edit {
            clear = true
            return this
        }

        override fun commit(): Boolean = change(clear, puts, wait = true)
        override fun apply() {
            change(clear, puts, wait = false)
        }
    }

    companion object {
        private const val NUMBER = "record_number"
        private const val SUM = "record_sum"
        private const val ASIDE = ".unreadable-"
        private const val FIRST_LINE = "Ctrl twice 1"
        private val EMPTY_MAP = Regex("<map\\s*/>$|<map>\\s*</map>$")

        private val open = HashMap<String, TwicePrefs>()
        private val writer by lazy { Executors.newSingleThreadExecutor { Thread(it, "twice-prefs").apply { isDaemon = true } } }

        /** The preferences [name] of a [LockVault], with its key that is there only while the lock is on. */
        fun lock(context: Context, name: String, pinKey: String): TwicePrefs = get(context, name, pinKey)

        /** The preferences [name] of anything else. Look at [unreadable] before nothing found counts as nothing there. */
        fun of(context: Context, name: String): TwicePrefs = get(context, name, null)

        /** One for the whole app, whoever asks: two would each hold what they read. */
        private fun get(context: Context, name: String, pinKey: String?): TwicePrefs = synchronized(open) {
            open.getOrPut(name) {
                TwicePrefs(
                    context.getSharedPreferences(name, Context.MODE_PRIVATE),
                    File(context.dataDir, "shared_prefs/$name.xml"),
                    File(context.noBackupFilesDir, "$name.copy"),
                    pinKey,
                    { writer.execute(it) },
                )
            }
        }

        /** Where [name] is kept, as paths inside the app's folder: for a reset, which erases everything else first. */
        fun places(name: String): Set<String> = setOf("shared_prefs/$name.xml", "no_backup/$name.copy")

        private fun text64(v: String) = Base64.getEncoder().encodeToString(v.toByteArray())

        private fun encode(values: Map<String, Any>, number: Long): String = buildString {
            append(FIRST_LINE).append('\n').append(number).append('\n')
            for ((k, v) in values.toSortedMap()) {
                val (type, text) = when (v) {
                    is String -> 's' to text64(v)
                    is Int -> 'i' to "$v"
                    is Long -> 'l' to "$v"
                    is Boolean -> 'b' to "$v"
                    is Float -> 'f' to "$v"
                    is Set<*> -> 'S' to v.map { text64(it as String) }.sorted().joinToString("") { "$it," }
                    else -> throw IllegalArgumentException("can't keep $k")
                }
                append(type).append(' ').append(text64(k)).append(' ').append(text).append('\n')
            }
        }

        private fun sum(text: String): String =
            Base64.getEncoder().encodeToString(MessageDigest.getInstance("SHA-256").digest(text.toByteArray()))

        /** Throws when [saved] isn't a whole one. */
        private fun decode(saved: String): Saved {
            val text = saved.substring(0, saved.lastIndexOf('\n') + 1)
            require(saved.substring(text.length) == sum(text))
            fun back(s: String) = String(Base64.getDecoder().decode(s))
            val lines = text.trimEnd('\n').split('\n')
            require(lines[0] == FIRST_LINE)
            return Saved(
                lines.drop(2).associate { line ->
                    val (type, key, v) = line.split(' ')
                    back(key) to when (type) {
                        "s" -> back(v)
                        "i" -> v.toInt()
                        "l" -> v.toLong()
                        "b" -> v.toBooleanStrict()
                        "f" -> v.toFloat()
                        "S" -> v.split(',').dropLast(1).mapTo(HashSet(), ::back)
                        else -> throw IllegalArgumentException(type)
                    }
                },
                lines[1].toLong(),
            )
        }
    }
}
