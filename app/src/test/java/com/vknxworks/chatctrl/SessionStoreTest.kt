package com.vknxworks.chatctrl

import android.content.SharedPreferences
import com.vknxworks.chatctrl.data.Saved
import com.vknxworks.chatctrl.data.Sealer
import com.vknxworks.chatctrl.data.Secret
import com.vknxworks.chatctrl.data.SessionStore
import com.vknxworks.chatctrl.data.StoredSession
import com.vknxworks.chatctrl.data.TextBox
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The saved session is the only way into the message keys: whatever happens, it is never written over or lost. */
class SessionStoreTest {
    /** Every text is different, so one that was written again shows. */
    private class Box : TextBox {
        var made = 0
        var failures = 0

        /** The number of the reading that fails, counted from [readings]. */
        var failsAt = 0
        var readings = 0
        var broken = false
        var dead = emptySet<String>()

        /** How many more texts it encrypts before it breaks. */
        var left = Int.MAX_VALUE
        override fun encrypt(plain: String): String { check(!broken && left-- > 0); return "new${++made}:$plain" }
        override fun open(encoded: String): Secret = when {
            failures > 0 -> { failures--; Secret.Unreadable(busy = true) }
            ++readings == failsAt -> Secret.Unreadable(busy = true)
            encoded in dead -> Secret.Unreadable(busy = false)
            else -> Secret.Text(encoded.substringAfter(':'))
        }
        override fun isOld(encoded: String) = encoded.startsWith("old")
    }

    private class Lock(override var isOpen: Boolean = true) : Sealer {
        override var isOn = true
        override fun isSealed(plain: String) = plain.startsWith("sealed:")
        override fun seal(plain: String) = if (isOpen) "sealed:$plain" else null
        /** It locks after this many texts. */
        var locksAfter = Int.MAX_VALUE
        override fun open(sealed: String): String? {
            if (locksAfter-- <= 0) isOpen = false
            return if (isOpen && !sealed.startsWith("sealed:lost:")) sealed.removePrefix("sealed:") else null
        }
    }

    private val box = Box()
    private val lock = Lock()
    private var sealing = false
    private val map = mutableMapOf<String, Any?>()
    private var prefs = FakePrefs(map)
    private var store = open()

    private fun open() = SessionStore(
        prefs, box, lock, { sealing }, ::write, ::parse,
    )

    private fun write(s: StoredSession) = listOf(s.userId, s.deviceId, s.homeserverUrl, s.accessToken, s.refreshToken, s.oauthData, s.databaseKey, s.directory).joinToString("|")
    private fun parse(t: String) = t.split('|').takeIf { it.size == 8 }?.let { StoredSession(it[0], it[1], it[2], it[3], it[4], it[5].takeIf { o -> o != "null" }, it[6], it[7]) }

    private fun session(device: String, token: String = "t1") = StoredSession("@tester:example.org", device, "https://example.org", token, "r-$token", null, "key-$device", "dir-$device")
    private fun text(key: String = "current") = map[key] as String

    /** Sealed by a lock that is gone (ChatCtrl up to 2.12.9 could leave that behind): nothing unlocks any more, so it's said, and a new sign-in goes beside it. */
    @Test
    fun aSignInOfALockThatIsGoneIsSaid() {
        sealing = true
        store.signedIn(session("ONE"))
        lock.isOpen = false
        assertEquals(Saved.Locked, store.read())
        lock.isOn = false
        sealing = false
        assertEquals(Saved.Unreadable(busy = false), store.read())
        val before = text()
        store.reseal()
        store.starting("dir-TWO")
        assertEquals(before, text())
        store.signedIn(session("TWO"))
        assertEquals("TWO", store.load()?.deviceId)
        assertEquals(listOf(null), store.earlier().map { it.session })
        // Only the renewed tokens are sealed: what stands beside them still opens.
        map["renewed"] = "new0:sealed:x"
        assertEquals("TWO", store.load()?.deviceId)
    }

    /** The server renews the sign-in after it was unsealed and before the lock is off: sealed again, it would go with the lock's key. */
    @Test
    fun aSignInRenewedWhileTheLockGoesOffStaysReadable() {
        val now = com.vknxworks.chatctrl.data.lock.SealNow { sealing }
        val asked = mutableListOf<Boolean>()
        store = SessionStore(prefs, box, lock, { asked += Thread.holdsLock(store); now() }, ::write, ::parse)
        sealing = true
        store.signedIn(session("A"))
        assertTrue(lock.isSealed(text().substringAfter(':')))
        now.leaving = true
        store.unseal()
        store.renewed(session("A", "t2"))
        assertFalse(lock.isSealed(text().substringAfter(':')))
        store.reseal()
        assertFalse(lock.isSealed(text().substringAfter(':')))
        lock.isOpen = false
        val s = (store.read() as Saved.Open).session
        assertEquals("t2", s.accessToken)
        assertEquals("key-A", s.databaseKey)
        // The lock stayed on after all.
        lock.isOpen = true
        now.leaving = false
        store.reseal()
        assertTrue(lock.isSealed(text().substringAfter(':')))
        assertTrue(asked.size >= 4 && asked.all { it })
    }

    @Test
    fun storageThatFailsOnceAtTheStartChangesNothing() {
        for (seal in listOf(false, true)) {
            map.clear()
            sealing = seal
            store.starting("dir-A")
            store.signedIn(session("A"))
            val before = map.toMap()
            for (failures in 1..3) {
                box.failures = failures
                assertTrue(store.read() is Saved.Unreadable)
                runCatching { store.reseal() }
                box.failures = 0
                assertEquals(before, map)
                assertEquals(Saved.Open(session("A")), store.read())
            }
            assertEquals(emptySet<String>(), store.discarded())
        }
    }

    @Test
    fun aNewSignInKeepsTheOneThatCanNotBeOpened() {
        store.signedIn(session("A"))
        val a = text()
        box.dead = setOf(a)
        store.starting("dir-B")
        store.signedIn(session("B"))
        assertEquals(session("B"), store.load())
        assertEquals(listOf(null), store.earlier().map { it.session })
        // Moved to newer keys, tokens renewed, started again: the old text is still byte for byte the same.
        store.reseal(true)
        store.renewed(session("B", "t2"))
        store = open()
        assertTrue(a in map.values)
        assertEquals(emptySet<String>(), store.discarded())
        // Its key works again: back to it, and the other one is kept in turn.
        box.dead = emptySet()
        val id = store.earlier().single().id
        assertTrue(store.goBackTo(id))
        assertEquals(session("A"), store.load())
        assertEquals(listOf(session("B", "t2")), store.earlier().map { it.session })
    }

    @Test
    fun tokensRenewedWhileLockedAreKept() {
        sealing = true
        store.signedIn(session("A"))
        lock.isOpen = false
        assertEquals(Saved.Locked, store.read())
        val sealed = text()
        store.renewed(session("A", "t2"))
        store.renewed(session("A", "t3"))
        assertEquals(sealed, text())
        assertFalse(text("renewed").contains("key-A"))
        lock.isOpen = true
        store = open()
        assertEquals(session("A", "t3"), store.load())
        store.reseal()
        assertFalse("renewed" in map)
        assertEquals(session("A", "t3"), store.load())
        // From a device that isn't the saved one: nothing.
        store.renewed(session("Z", "t9"))
        assertEquals(session("A", "t3"), store.load())
    }

    @Test
    fun renewedTokensGoAlongWithAnEarlierSession() {
        store.signedIn(session("A"))
        box.dead = setOf(text())
        store.renewed(session("A", "t2"))
        store.signedIn(session("B"))
        assertEquals(session("B"), store.load())
        box.dead = emptySet()
        assertEquals(session("A", "t2"), store.earlier().single().session)
        store.reseal()
        assertEquals(session("A", "t2"), store.earlier().single().session)
        assertFalse(map.keys.any { it.startsWith("renewed") })
    }

    @Test
    fun savingThatFailsLosesNothing() {
        store.signedIn(session("A"))
        val before = map.toMap()
        box.broken = true
        assertTrue(runCatching { store.renewed(session("A", "t2")) }.isFailure)
        assertTrue(runCatching { store.signedIn(session("B")) }.isFailure)
        assertTrue(runCatching { store.reseal(true) }.isFailure)
        assertEquals(before, map)
    }

    /** A present sign-in, tokens renewed while it was locked, and an earlier one: three texts, two of them sealed. */
    private fun threeSaved(): Map<String, Any?> {
        sealing = true
        store.signedIn(session("A"))
        store.signedIn(session("B"))
        lock.isOpen = false
        store.renewed(session("B", "t2"))
        lock.isOpen = true
        box.readings = 0
        return map.toMap()
    }

    private fun stillThere(before: Map<String, Any?>) {
        box.failsAt = 0
        box.left = Int.MAX_VALUE
        lock.locksAfter = Int.MAX_VALUE
        lock.isOpen = true
        prefs.full = false
        assertEquals(before, map)
        assertEquals(session("B", "t2"), store.load())
        assertEquals(listOf(session("A")), store.earlier().map { it.session })
    }

    @Test
    fun theLockGoingOffTakesTheSealOffEverythingWithOneReadingEach() {
        threeSaved()
        store.unseal()
        assertEquals(3, box.readings)
        assertFalse(map.values.any { "sealed:" in it.toString() })
        lock.isOpen = false
        assertEquals(session("B", "t2"), store.load())
        assertEquals(listOf(session("A")), store.earlier().map { it.session })
    }

    /** Whichever reading fails, the first, the second or the last: nothing is written, and the lock has to stay on. */
    @Test
    fun aReadingThatFailsKeepsEverythingSealed() {
        val before = threeSaved()
        for (n in 1..3) {
            box.readings = 0
            box.failsAt = n
            assertTrue("reading $n", runCatching { store.unseal() }.isFailure)
            stillThere(before)
        }
    }

    @Test
    fun lockedMeanwhileKeepsEverythingSealed() {
        val before = threeSaved()
        for (n in 0..1) {
            lock.locksAfter = n
            assertTrue("locked after $n", runCatching { store.unseal() }.isFailure)
            stillThere(before)
        }
    }

    /** Halfway through encrypting, or at the disk: also what is in memory is the old text, so that no later save writes it. */
    @Test
    fun writingThatFailsHalfwayKeepsTheOldTexts() {
        val before = threeSaved()
        box.left = 1
        assertTrue(runCatching { store.unseal() }.isFailure)
        stillThere(before)
        prefs.full = true
        assertTrue(runCatching { store.unseal() }.isFailure)
        assertEquals(before, prefs.all)
        stillThere(before)
        store.starting("dir-C")
        assertEquals(before["current"], text())
    }

    /** Its lock's key was lost: this lock doesn't open it either, so nothing is lost with it, and it must not keep the lock on for good. */
    @Test
    fun aSignInFromALostLockStaysAsItIs() {
        threeSaved()
        val key = map.keys.single { it.startsWith("earlier:") }
        map[key] = "new0:sealed:lost:x"
        store.unseal()
        assertEquals("new0:sealed:lost:x", map[key])
        lock.isOpen = false
        assertEquals(session("B", "t2"), store.load())
    }

    /** The new tokens didn't open just then: the old ones must not be saved, or used, in their place. */
    @Test
    fun renewedTokensAreNotLostToAReadingThatFails() {
        val before = threeSaved()
        box.readings = 0
        box.failsAt = 2
        assertEquals(Saved.Unreadable(busy = true), store.read())
        for (n in 1..4) for (what in listOf({ store.reseal(true) }, { store.read(); Unit }, { store.earlier(); Unit })) {
            box.readings = 0
            box.failsAt = n
            what()
            box.failsAt = 0
            assertEquals(session("B", "t2"), store.load())
        }
        assertEquals(before.keys - "renewed", map.keys - "renewed")
    }

    /** Renewed tokens that nothing opens any more: the sign-in is sealed and unsealed all the same, and they stay as they are. */
    @Test
    fun deadRenewedTokensDoNotKeepTheSignInFromBeingSealed() {
        store.signedIn(session("A"))
        map["renewed"] = "new0:dead"
        box.dead = setOf("new0:dead")
        sealing = true
        store.reseal()
        assertTrue("sealed:" in text())
        assertEquals("new0:dead", map["renewed"])
        assertEquals(session("A"), store.load())
        val sealed = text()
        store.reseal()
        assertEquals("written once", sealed, text())
        store.unseal()
        assertFalse("sealed:" in text())
        assertEquals("new0:dead", map["renewed"])
        // Only busy: not now.
        box.dead = emptySet()
        map["renewed"] = "new0:sealed:" + "x"
        box.readings = 0
        box.failsAt = 2
        val before = map.toMap()
        store.reseal()
        assertEquals(before, map)
    }

    @Test
    fun lockedRenewedTokensMeanLocked() {
        store.signedIn(session("A"))
        map["renewed"] = "new0:sealed:x"
        lock.isOpen = false
        assertEquals(Saved.Locked, store.read())
        val before = map.toMap()
        store.reseal(true)
        assertEquals(before, map)
    }

    @Test
    fun onlyFoldersOfNothingMayGo() {
        store.starting("dir-half")
        store.starting("dir-A")
        store.signedIn(session("A"))
        assertEquals(setOf("dir-half"), store.discarded())
        box.dead = setOf(text())
        store.signedIn(session("B"))
        store.signedIn(session("C"))
        assertEquals(setOf("dir-half"), store.discarded())
        val (closed, openable) = store.earlier().partition { it.session == null }
        val folders = listOf("dir-A", "dir-B", "dir-C", "dir-half", "dir-unknown")
        // The one that can't be opened can't say which folder is its own: none goes while another one is kept.
        store.deleteEarlier(closed.single().id, folders)
        assertEquals(setOf("dir-half"), store.discarded())
        store.deleteEarlier(openable.single().id, folders)
        assertEquals(setOf("dir-half", "dir-B"), store.discarded())
        store.signedOut("dir-C")
        assertEquals(Saved.None, store.read())
        assertEquals(setOf("dir-half", "dir-B", "dir-C"), store.discarded())
    }

    @Test
    fun anOldTextMovesOnlyWhenItOpens() {
        store.signedIn(session("A"))
        map["current"] = "old:" + text().substringAfter(':')
        box.failures = 1
        store.reseal()
        assertTrue(text().startsWith("old:"))
        store.reseal()
        assertTrue(text().startsWith("new"))
        val moved = text()
        store.reseal()
        assertEquals(moved, text())
        assertNotEquals(null, store.load())
    }
}

/** SharedPreferences; [map] is the disk. As Android's, they keep in memory what a [full] disk didn't take. */
internal class FakePrefs(private val map: MutableMap<String, Any?>) : SharedPreferences {
    var full = false
    private var unsaved: MutableMap<String, Any?>? = null
    private val now get() = unsaved ?: map

    override fun getAll() = now.toMap()
    override fun getString(k: String, d: String?) = now[k] as String? ?: d
    @Suppress("UNCHECKED_CAST")
    override fun getStringSet(k: String, d: Set<String>?) = now[k] as Set<String>? ?: d
    override fun getInt(k: String, d: Int) = d
    override fun getLong(k: String, d: Long) = d
    override fun getFloat(k: String, d: Float) = d
    override fun getBoolean(k: String, d: Boolean) = d
    override fun contains(k: String) = k in now
    override fun registerOnSharedPreferenceChangeListener(l: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
    override fun unregisterOnSharedPreferenceChangeListener(l: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
    override fun edit() = object : SharedPreferences.Editor {
        val next = now.toMutableMap()
        private fun put(k: String, v: Any?) = apply { next[k] = v }
        override fun putString(k: String, v: String?) = put(k, v)
        override fun putStringSet(k: String, v: Set<String>?) = put(k, v)
        override fun putInt(k: String, v: Int) = put(k, v)
        override fun putLong(k: String, v: Long) = put(k, v)
        override fun putFloat(k: String, v: Float) = put(k, v)
        override fun putBoolean(k: String, v: Boolean) = put(k, v)
        override fun remove(k: String) = apply { next.remove(k) }
        override fun clear() = apply { next.clear() }
        override fun commit(): Boolean {
            unsaved = next.toMutableMap().takeIf { full }
            if (!full) { map.clear(); map.putAll(next) }
            return !full
        }
        override fun apply() { commit() }
    }
}
