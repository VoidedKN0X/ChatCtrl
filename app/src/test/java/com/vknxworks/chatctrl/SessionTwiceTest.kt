package com.vknxworks.chatctrl

import com.vknxworks.chatctrl.data.Saved
import com.vknxworks.chatctrl.data.Sealer
import com.vknxworks.chatctrl.data.Secret
import com.vknxworks.chatctrl.data.SessionStore
import com.vknxworks.chatctrl.data.StoredSession
import com.vknxworks.chatctrl.data.TextBox
import com.vknxworks.chatctrl.data.lock.TwicePrefs
import java.io.File
import java.nio.file.Files
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The key to the message database stands in one small file. When that is damaged, it isn't "signed out". */
class SessionTwiceTest {
    private val dir = Files.createTempDirectory("session").toFile()
    private val xml = File(dir, "shared_prefs/session.xml").apply { parentFile!!.mkdirs() }
    private val copy = File(dir, "no_backup/session.copy")
    private val map = mutableMapOf<String, Any?>()

    @After fun tearDown() { dir.deleteRecursively() }

    private object Box : TextBox {
        override fun encrypt(plain: String) = "box:" + plain.reversed()
        override fun open(encoded: String) = Secret.Text(encoded.removePrefix("box:").reversed())
        override fun isOld(encoded: String) = false
    }

    private object Off : Sealer {
        override val isOpen = true
        override fun isSealed(plain: String) = false
        override fun seal(plain: String) = plain
        override fun open(sealed: String) = sealed
    }

    /** ChatCtrl starts. */
    private fun start(twice: Boolean = true): SessionStore {
        val prefs = FakePrefs(map)
        return SessionStore(
            if (twice) TwicePrefs(prefs, xml, copy, null) { it.run() } else prefs, Box, Off, { false },
            { s -> listOf(s.userId, s.deviceId, s.homeserverUrl, s.accessToken, s.refreshToken, s.databaseKey, s.directory).joinToString("|") },
            { t -> t.split('|').takeIf { it.size == 7 }?.let { StoredSession(it[0], it[1], it[2], it[3], it[4], null, it[5], it[6]) } },
        )
    }

    private fun session(device: String) = StoredSession("@tester:example.org", device, "https://example.org", "t", "r", null, "key-$device", "dir-$device")

    /** Android reads a broken file as an empty one, without a word. */
    private fun damage() { map.clear(); xml.writeText("\u0000\u0000") }

    @Test
    fun theKeyComesBackFromTheCopy() {
        start().run { starting("dir-A"); signedIn(session("A")) }
        assertFalse("nothing readable in the copy", copy.readText().contains("key-A"))
        damage()
        assertEquals(Saved.Open(session("A")), start().read())
        assertEquals("back in both", Saved.Open(session("A")), start().read())
        assertFalse(start().mayMissSome)
    }

    /** From the version before this one: the first start makes the copy. */
    @Test
    fun anUpdateMakesTheCopy() {
        start(twice = false).run { starting("dir-A"); signedIn(session("A")) }
        assertEquals(Saved.Open(session("A")), start().read())
        damage()
        assertEquals(Saved.Open(session("A")), start().read())
    }

    @Test
    fun withBothDamagedNothingIsSignedOut() {
        start().run { starting("dir-A"); signedIn(session("A")) }
        damage()
        copy.writeText("x")
        val s = start()
        assertEquals(Saved.Unreadable(busy = false), s.read())
        assertTrue(s.hasSaved() && s.mayMissSome)
        assertEquals("nothing may go", emptySet<String>(), s.discarded())
        runCatching { s.reseal() }
        assertEquals("not written over", "x", copy.readText())
        // Signing in again is your choice; the database without a key stays all the same.
        s.starting("dir-B")
        s.signedIn(session("B"))
        assertEquals(Saved.Open(session("B")), start().read())
        assertTrue(start().mayMissSome)
        s.deleteEarlier("x", listOf("dir-A", "dir-B"))
        assertEquals(emptySet<String>(), s.discarded())
        // "Forgot PIN?" takes everything.
        s.clearAll()
        assertEquals(Saved.None, start().read())
        assertFalse(start().mayMissSome)
    }

    @Test
    fun aSignOutStaysASignOut() {
        val s = start()
        s.starting("dir-A")
        s.signedIn(session("A"))
        s.signedOut("dir-A")
        damage()
        assertEquals(Saved.None, start().read())
        assertEquals(setOf("dir-A"), start().discarded())
    }

    @Test
    fun aFirstStartIsJustThat() {
        assertEquals(Saved.None, start().read())
        assertFalse(start().hasSaved())
    }
}
