package com.vknxworks.chatctrl.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject

/**
 * Which chats have an unsent draft and its first line, so the chat list can show "Draft: …". The draft
 * itself is stored by the SDK in the account's encrypted database; this is only a local index.
 */
class Drafts(private val context: Context) {
    // Opened on first use, so building this at app start reads nothing from disk.
    private val sp by lazy { context.getSharedPreferences("drafts", Context.MODE_PRIVATE) }

    /**
     * Empty until the saved index is read: [warm] does that in the background right after the app starts, so the
     * Keystore decrypt isn't done on the main thread before the first frame. The chat list just shows its
     * "Draft: …" lines once it's in.
     */
    private val _all = MutableStateFlow<Map<String, String>>(emptyMap())
    val all: StateFlow<Map<String, String>> = _all.asStateFlow()

    private val lock = Any()
    /** The saved index is in [_all] (or was cleared): nothing saved can be overwritten or brought back any more. */
    private var loaded = false

    /** Reads the saved index, once. Slow the first time (a Keystore decrypt): meant for a background thread. */
    fun warm() {
        synchronized(lock) {
            if (loaded) return
            _all.value = load()
            loaded = true
        }
    }

    // The index holds the start of unsent messages, so it is encrypted with the Keystore key (SecureBox).
    private val index by lazy {
        DraftIndex(
            sp, SecureBox,
            { map -> JSONObject(map as Map<*, *>).toString() },
            { text -> JSONObject(text).let { o -> o.keys().asSequence().associateWith { o.getString(it) } } },
        )
    }

    private fun load(): Map<String, String> = runCatching { index.load() }.getOrDefault(emptyMap())

    fun set(roomId: String, text: String?) {
        // Never before the saved index is in: saving a map without it would drop the other chats' draft lines.
        warm()
        val next = _all.value.toMutableMap()
        if (text.isNullOrBlank()) next.remove(roomId) else next[roomId] = text.lineSequence().first().take(120)
        if (next == _all.value) return
        _all.value = next
        runCatching { index.save(next) }
    }

    fun clearAll() {
        // After this a late [warm] must not bring the old index back.
        synchronized(lock) { loaded = true }
        _all.value = emptyMap()
        // Written straight away: this runs during sign-out, and the app may be closed right after.
        sp.edit().clear().commit()
    }
}

/** The saved index. A text that can't be opened now is never written over: it is put aside, and joins in again once it opens. */
internal class DraftIndex(
    private val sp: SharedPreferences,
    private val box: TextBox,
    private val write: (Map<String, String>) -> String,
    private val read: (String) -> Map<String, String>,
) {
    /** The saved index can't be opened now: the next save puts it aside. */
    private var closed = false

    fun load(): Map<String, String> {
        val saved = sp.getString(KEY_ENC, null)
        val now = saved?.let(::open)
        closed = saved != null && now == null
        // Oldest first, so that what was typed last counts.
        val aside = asideKeys().mapNotNull { key -> sp.getString(key, null)?.let(::open)?.let { key to it } }
        val plain = sp.getString(KEY_PLAIN, null)?.let { text -> runCatching { read(text) }.getOrNull() }
        val map = aside.fold(emptyMap<String, String>()) { all, (_, one) -> all + one } + (now ?: plain).orEmpty()
        // Older versions stored the index in plain text: encrypt it once and drop the plain copy.
        if (aside.isNotEmpty() || sp.contains(KEY_PLAIN)) runCatching { save(map, joined = aside.map { it.first }) }
        return map
    }

    fun save(map: Map<String, String>, joined: List<String> = emptyList()) {
        // First the new text: if that fails, nothing changes.
        val text = box.encrypt(write(map))
        val edit = sp.edit().putString(KEY_ENC, text).remove(KEY_PLAIN)
        joined.forEach { edit.remove(it) }
        if (closed) {
            val last = asideKeys().lastOrNull()?.removePrefix(KEY_ASIDE)
            edit.putString(if (last == null) KEY_ASIDE else KEY_ASIDE + ((last.toIntOrNull() ?: 1) + 1), sp.getString(KEY_ENC, null))
        }
        edit.apply()
        closed = false
    }

    private fun open(encoded: String): Map<String, String>? =
        runCatching { (box.open(encoded) as? Secret.Text)?.let { read(it.value) } }.getOrNull()

    /** "index_enc_aside", then "index_enc_aside2", "index_enc_aside3" ... */
    private fun asideKeys(): List<String> = sp.all.keys.filter { it.startsWith(KEY_ASIDE) }.sortedBy { it.removePrefix(KEY_ASIDE).toIntOrNull() ?: 1 }

    private companion object {
        const val KEY_PLAIN = "index"
        const val KEY_ENC = "index_enc"
        const val KEY_ASIDE = "index_enc_aside"
    }
}
