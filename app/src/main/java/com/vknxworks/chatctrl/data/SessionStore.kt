package com.vknxworks.chatctrl.data

import android.content.Context
import android.content.SharedPreferences
import com.vknxworks.chatctrl.data.lock.LockVault
import java.util.UUID
import org.json.JSONObject

/** Everything needed to restore a signed-in account after the app restarts. */
data class StoredSession(
    val userId: String,
    val deviceId: String,
    val homeserverUrl: String,
    val accessToken: String,
    val refreshToken: String?,
    val oauthData: String?,
    /** Base64 key that encrypts the SDK's local databases (messages, keys, cache). */
    val databaseKey: String,
    /** Folder name under files/ and cache/ that holds this account's databases. */
    val directory: String,
) {
    fun toJson(): String = JSONObject().apply {
        put("userId", userId)
        put("deviceId", deviceId)
        put("homeserverUrl", homeserverUrl)
        put("accessToken", accessToken)
        put("refreshToken", refreshToken ?: JSONObject.NULL)
        put("oauthData", oauthData ?: JSONObject.NULL)
        put("databaseKey", databaseKey)
        put("directory", directory)
    }.toString()

    companion object {
        fun fromJson(s: String): StoredSession? = runCatching {
            val o = JSONObject(s)
            StoredSession(
                userId = o.getString("userId"),
                deviceId = o.getString("deviceId"),
                homeserverUrl = o.getString("homeserverUrl"),
                accessToken = o.getString("accessToken"),
                refreshToken = o.optString("refreshToken").takeUnless { o.isNull("refreshToken") || it.isEmpty() },
                oauthData = o.optString("oauthData").takeUnless { o.isNull("oauthData") || it.isEmpty() },
                databaseKey = o.getString("databaseKey"),
                directory = o.getString("directory"),
            )
        }.getOrNull()
    }
}

/** The app lock's vault key. [seal] and [open] give null while locked. */
interface Sealer {
    /** There is a lock. Without one, nothing opens later what is sealed. */
    val isOn: Boolean
    val isOpen: Boolean
    fun isSealed(plain: String): Boolean
    fun seal(plain: String): String?
    fun open(sealed: String): String?
}

/** What is saved about the signed-in account. */
sealed interface Saved {
    data object None : Saved
    data class Open(val session: StoredSession) : Saved

    /** Sealed by the app lock, which is locked: it opens after unlocking. */
    data object Locked : Saved

    /** Saved, but it can't be opened now. [busy]: the phone's secure storage didn't answer, so it may soon. */
    data class Unreadable(val busy: Boolean) : Saved
}

/** An account from before the one that is signed in now, kept with its databases. [session] is null while it can't be opened. */
data class Earlier(val id: String, val session: StoredSession?)

/** The saved sign-in couldn't be read at the start of the app, and now it can: it is opened instead of a new one. */
class SignInBackException : Exception()

/** The earlier sign-in couldn't be set aside, so the new one wasn't saved. */
class SignInNotKeptException : Exception()

/** The phone couldn't save it (its storage is full, for example); what was saved before is still there. */
class SignInNotSavedException : Exception()

/** The [SessionStore] on the phone. */
fun SessionStore(context: Context, vault: LockVault, sealing: () -> Boolean) = SessionStore(
    // One process only: two would each write what they had read.
    check(!com.vknxworks.chatctrl.AppRestart.isRestartProcess()).let { com.vknxworks.chatctrl.data.lock.TwicePrefs.of(context, "session") },
    SecureBox,
    object : Sealer {
        override val isOn get() = vault.enabled
        override val isOpen get() = vault.isOpen
        override fun isSealed(plain: String) = LockVault.isSealed(plain)
        override fun seal(plain: String) = vault.seal(plain)
        override fun open(sealed: String) = vault.open(sealed)
    },
    sealing,
    StoredSession::toJson,
    StoredSession::fromJson,
)

/**
 * Keeps the signed-in account (access and refresh token, and the key to the SDK's encrypted databases),
 * encrypted with Keystore keys. With the app lock on and notifications off, it's also sealed with the app lock's
 * key ([sealing]), so it can only be opened while ChatCtrl is unlocked.
 *
 * The saved text is the only way into the databases, and those can hold message keys that are nowhere else. So a text
 * that can't be opened is never written over or thrown away: a new sign-in puts it beside itself ([earlier]) until
 * the user goes back to it or deletes it.
 *
 * On the phone it is kept twice ([TwicePrefs]). When neither can be read, that isn't "signed out": [read] says
 * [Saved.Unreadable], and once a new sign-in has set it aside, [mayMissSome] keeps the databases it belongs to.
 */
class SessionStore(
    private val sp: SharedPreferences,
    private val box: TextBox,
    private val lock: Sealer,
    private val sealing: () -> Boolean,
    private val write: (StoredSession) -> String,
    private val parse: (String) -> StoredSession?,
) {
    private val twice = sp as? com.vknxworks.chatctrl.data.lock.TwicePrefs

    /** Something saved can't be read any more, so a folder that belongs to nothing known may still belong to that. */
    val mayMissSome: Boolean get() = twice != null && (twice.unreadable || twice.hasAside)

    /** A sign-in that neither file could give is still kept aside, encrypted. Reads the disk. */
    val keepsUnread: Boolean get() = twice != null && twice.hasAside

    /** One reading of a saved text: a second one may fail, and then the two wouldn't fit together. [json]: null when it didn't open. */
    private class Reading(val saved: Saved, val sealed: Boolean = false, val json: String? = null)

    private fun reading(text: String?): Reading {
        val plain = when (val s = box.open(text ?: return Reading(Saved.None))) {
            is Secret.Text -> s.value
            is Secret.Unreadable -> return Reading(Saved.Unreadable(s.busy))
        }
        val sealed = lock.isSealed(plain)
        // Once more: locked and unlocked again in between, it opens after all.
        val json = if (!sealed) plain else lock.open(plain) ?: (if (lock.isOpen) lock.open(plain) else null)
            ?: return Reading(if (lock.isOpen || !lock.isOn) Saved.Unreadable(busy = false) else Saved.Locked, sealed = true)
        return Reading(parse(json)?.let { Saved.Open(it) } ?: Saved.Unreadable(busy = false), sealed, json)
    }

    /**
     * What stands under [key], with the tokens renewed since. When those can't be opened just now, neither can the whole:
     * the old tokens alone may be worthless, and would be saved in place of the new ones.
     */
    private fun withRenewed(key: String, renewedKey: String): Reading {
        val now = reading(sp.getString(key, null))
        val s = (now.saved as? Saved.Open)?.session ?: return now
        return when (val renewed = reading(sp.getString(renewedKey, null)).saved) {
            is Saved.Open -> Reading(Saved.Open(renewedOver(s, renewed.session)), now.sealed, now.json)
            is Saved.Unreadable -> if (renewed.busy) Reading(renewed, now.sealed) else now
            Saved.Locked -> Reading(Saved.Locked, now.sealed)
            Saved.None -> now
        }
    }

    /** Throws rather than saving it with less protection than asked for. */
    private fun text(session: StoredSession, seal: Boolean = sealing()): String {
        val json = write(session)
        return box.encrypt(if (seal) checkNotNull(lock.seal(json)) { "locked" } else json)
    }

    private fun commit(edit: SharedPreferences.Editor) = check(edit.commit()) { "not saved" }

    /**
     * For another account taking the place of the present one, and for signing out. Preferences keep a save that failed in memory, and the next
     * one that works would write it after all: the sign-in that was given up here would be opened at the next start. So
     * everything goes back to what it was. Renewed tokens aren't taken back: at the server they are done.
     */
    private fun commitOrTakeBack(edit: SharedPreferences.Editor) {
        val before = sp.all.toMap()
        if (edit.commit()) return
        val back = sp.edit().clear()
        for ((k, v) in before) @Suppress("UNCHECKED_CAST") when (v) {
            is String -> back.putString(k, v)
            is Set<*> -> back.putStringSet(k, v as Set<String>)
            is Boolean -> back.putBoolean(k, v)
            is Int -> back.putInt(k, v)
            is Long -> back.putLong(k, v)
            is Float -> back.putFloat(k, v)
        }
        // In memory from here on, whether the disk takes it or not.
        back.commit()
        throw SignInNotSavedException()
    }

    /** Tokens renewed while the session itself couldn't be opened belong to it as long as it is the same device. */
    private fun renewedOver(s: StoredSession, r: StoredSession): StoredSession {
        if (r.userId != s.userId || r.deviceId != s.deviceId) return s
        return s.copy(accessToken = r.accessToken, refreshToken = r.refreshToken, oauthData = r.oauthData ?: s.oauthData, homeserverUrl = r.homeserverUrl)
    }

    /** Neither file can be read, also not when they are looked at again. */
    private fun stillUnread() = twice?.unreadable == true && !twice.reload()

    /** What is saved, and whether it can be opened now. */
    @Synchronized
    fun read(): Saved = if (stillUnread()) Saved.Unreadable(busy = false) else withRenewed(CURRENT, RENEWED).saved

    /** The saved session, or null when there's none or it can't be opened now. */
    fun load(): StoredSession? = (read() as? Saved.Open)?.session

    /** Whether a session is saved at all, even one that can't be decrypted right now. */
    @Synchronized
    fun hasSaved(): Boolean = twice?.unreadable == true || sp.contains(CURRENT)

    /**
     * A sign-in has started and gets the folder [directory]: it may go when nothing comes of it. Throws
     * [SignInBackException] when the saved one couldn't be read before and is there again.
     */
    @Synchronized
    fun starting(directory: String) {
        if (twice?.unreadable == true) {
            // Nothing is set aside for a sign-in that may never be finished: see [signedIn].
            if (stillUnread()) return
            if (read().let { it is Saved.Open || it == Saved.Locked }) throw SignInBackException()
        }
        commit(sp.edit().putStringSet(DISCARD, discarded() + directory))
    }

    /** Folders that belong to nothing: a sign-in that never finished, or an account that was signed out. */
    @Synchronized
    fun discarded(): Set<String> = sp.getStringSet(DISCARD, null).orEmpty().toSet()

    @Synchronized
    fun discardedGone(directories: Set<String>) = commit(sp.edit().putStringSet(DISCARD, discarded() - directories))

    /** Saves a new sign-in. A session that was still saved stays beside it, whether it can be opened or not. */
    @Synchronized
    fun signedIn(session: StoredSession) {
        // Your choice to go on without what can't be read: it is set aside, not deleted. When it can be read by now, it
        // stays beside the new one like any other.
        if (stillUnread() && twice?.startNew() == false) throw SignInNotKeptException()
        val edit = sp.edit().putString(CURRENT, text(session)).putStringSet(DISCARD, discarded() - session.directory).remove(RENEWED)
        keepCurrent(edit)
        commitOrTakeBack(edit)
    }

    private fun keepCurrent(edit: SharedPreferences.Editor) {
        val before = sp.getString(CURRENT, null) ?: return
        val id = UUID.randomUUID().toString()
        edit.putString(EARLIER + id, before)
        sp.getString(RENEWED, null)?.let { edit.putString(EARLIER_RENEWED + id, it) }
    }

    /** The server renewed the tokens of the session that is running. */
    @Synchronized
    fun renewed(session: StoredSession) {
        when (val now = read()) {
            Saved.None -> Unit
            is Saved.Open -> {
                val s = now.session
                if (s.userId != session.userId || s.deviceId != session.deviceId) return
                val next = s.copy(accessToken = session.accessToken, refreshToken = session.refreshToken, oauthData = session.oauthData ?: s.oauthData, homeserverUrl = session.homeserverUrl)
                // Locked with the session still open for reading: kept with the Keystore only rather than lost, and
                // sealed again at the next unlock (see reseal).
                val saved = runCatching { text(next) }.getOrElse { text(next, seal = false) }
                commit(sp.edit().putString(CURRENT, saved).remove(RENEWED))
            }
            // It can't be opened now, and the old tokens may be worthless from here on: only the new ones are saved,
            // beside it and without the key to the databases.
            Saved.Locked, is Saved.Unreadable -> commit(sp.edit().putString(RENEWED, text(session.copy(databaseKey = ""), seal = false)))
        }
    }

    /**
     * Seals or unseals what is saved to match [sealed], or [sealing] when that isn't given, and gives it the newest
     * Keystore keys. Only while unlocked.
     * What can't be opened stays as it is.
     */
    @Synchronized
    fun reseal(sealed: Boolean? = null) {
        // Asked here, while nobody else writes.
        val seal = sealed ?: sealing()
        val edit = sp.edit()
        var changed = false
        fun one(key: String, renewedKey: String) {
            val text = sp.getString(key, null) ?: return
            val now = reading(text)
            val s = (now.saved as? Saved.Open)?.session ?: return
            // Renewed tokens that nothing opens any more stay as they are, and don't keep the sign-in from being sealed.
            val renewed = when (val r = reading(sp.getString(renewedKey, null)).saved) {
                is Saved.Open -> r.session
                is Saved.Unreadable -> if (r.busy) return else null
                Saved.Locked -> return
                Saved.None -> null
            }
            if (renewed == null && now.sealed == seal && !box.isOld(text)) return
            edit.putString(key, text(if (renewed == null) s else renewedOver(s, renewed), seal))
            if (renewed != null) edit.remove(renewedKey)
            changed = true
        }
        one(CURRENT, RENEWED)
        earlierIds().forEach { one(EARLIER + it, EARLIER_RENEWED + it) }
        if (changed) commit(edit)
    }

    /**
     * Before the app lock goes off for good, and its key with it: takes its seal off everything saved here, or changes
     * nothing. Each text is read once, and all of them before anything is written. Throws when one can't be opened just now
     * or when it couldn't be saved. What nothing opens any more, such as a sign-in from a lock whose key was lost, stays as it is.
     */
    @Synchronized
    fun unseal() {
        check(!stillUnread()) { "saved sign-in can't be read" }
        val open = mutableMapOf<String, String>()
        for (key in sp.all.keys.filter { it == CURRENT || it == RENEWED || it.startsWith(EARLIER) || it.startsWith(EARLIER_RENEWED) }) {
            val now = reading(sp.getString(key, null))
            check(now.saved != Saved.Locked) { "locked" }
            check((now.saved as? Saved.Unreadable)?.busy != true) { "secure storage busy" }
            if (now.sealed && now.json != null) open[key] = now.json
        }
        if (open.isEmpty()) return
        val edit = sp.edit()
        for ((key, json) in open) edit.putString(key, box.encrypt(json))
        commitOrTakeBack(edit)
    }

    private fun earlierIds() = sp.all.keys.filter { it.startsWith(EARLIER) }.map { it.removePrefix(EARLIER) }.sorted()

    /** Sessions from before the present one. Tries to open each one again. */
    @Synchronized
    fun earlier(): List<Earlier> = earlierIds().map { id ->
        Earlier(id, (withRenewed(EARLIER + id, EARLIER_RENEWED + id).saved as? Saved.Open)?.session)
    }

    /** Makes an earlier session the present one; the present one is kept in its place. False when it can't be opened. */
    @Synchronized
    fun goBackTo(id: String): Boolean {
        val s = earlier().firstOrNull { it.id == id }?.session ?: return false
        val edit = sp.edit().putString(CURRENT, text(s)).remove(RENEWED).remove(EARLIER + id).remove(EARLIER_RENEWED + id)
        keepCurrent(edit)
        commitOrTakeBack(edit)
        return true
    }

    /**
     * The user deletes earlier session [id]. Its folder can only be named when it opens; otherwise every folder but the
     * present one goes, and only when nothing else is kept.
     */
    @Synchronized
    fun deleteEarlier(id: String, folders: List<String>) {
        val directory = earlier().firstOrNull { it.id == id }?.session?.directory
        val present = load()?.directory
        val go = when {
            directory != null -> setOf(directory) - setOfNotNull(present)
            present != null && earlierIds() == listOf(id) && !mayMissSome -> folders.toSet() - present
            else -> emptySet()
        }
        commit(sp.edit().remove(EARLIER + id).remove(EARLIER_RENEWED + id).putStringSet(DISCARD, discarded() + go))
    }

    /**
     * Signed out: the present session goes, and its folder may. So does a damaged file that was replaced, which may hold it
     * too. One that nobody could read ([keepsUnread]) may hold the only key to earlier messages: it only goes [withUnread].
     * False when a file that had to go is still there; signed out all the same. Throws [SignInNotSavedException] when the
     * sign-in itself couldn't be deleted: it is still there then, and nothing changed.
     */
    @Synchronized
    fun signedOut(directory: String?, withUnread: Boolean = false): Boolean {
        commitOrTakeBack(sp.edit().remove(CURRENT).remove(RENEWED).putStringSet(DISCARD, discarded() + setOfNotNull(directory)))
        return twice == null || (twice.hasAside && !withUnread) || twice.dropAsides()
    }

    /**
     * The user deletes what couldn't be read ([keepsUnread]). Nobody knows which folder belonged to it, so every one of
     * [folders] that isn't known goes, and only when all that is known can be opened. False: something of it is left.
     */
    @Synchronized
    fun deleteUnread(folders: List<String>): Boolean {
        if (twice == null || !twice.dropAsides()) return twice == null
        val known = earlier().map { it.session?.directory } + load()?.directory
        if (null !in known && !mayMissSome) commit(sp.edit().putStringSet(DISCARD, discarded() + (folders - known.filterNotNull().toSet())))
        return true
    }

    /** "Forgot PIN?": everything goes. */
    @Synchronized
    fun clearAll() = if (twice != null) check(twice.forget()) { "not everything could be deleted" } else commit(sp.edit().clear())

    private companion object {
        const val CURRENT = "current"
        const val RENEWED = "renewed"
        const val EARLIER = "earlier:"
        const val EARLIER_RENEWED = "renewed:"
        const val DISCARD = "discard"
    }
}
