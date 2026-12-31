package com.vknxworks.chatctrl

import com.vknxworks.chatctrl.data.KeptSignIns
import com.vknxworks.chatctrl.data.Saved
import com.vknxworks.chatctrl.data.Sealer
import com.vknxworks.chatctrl.data.Secret
import com.vknxworks.chatctrl.data.SessionStore
import com.vknxworks.chatctrl.data.SignInBackException
import com.vknxworks.chatctrl.data.SignInNotKeptException
import com.vknxworks.chatctrl.data.SignInNotSavedException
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
        override val isOn = false
        override val isOpen = true
        override fun isSealed(plain: String) = false
        override fun seal(plain: String) = plain
        override fun open(sealed: String) = sealed
    }

    /** ChatCtrl starts. */
    private fun start(twice: Boolean = true, prefs: FakePrefs = FakePrefs(map)): SessionStore {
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

    /** Both kinds are listed in the run they were set aside in, not only at the next start. */
    @Test
    fun whatANewSignInSetsAsideIsListedAtOnce() {
        start().run { starting("dir-A"); signedIn(session("A")) }
        damage()
        copy.writeText("x")
        val s = start()
        val kept = KeptSignIns(s).apply { look() }
        assertFalse(kept.unread.value)
        s.starting("dir-B")
        s.signedIn(session("B"))
        kept.look()
        assertTrue(kept.unread.value)
        s.starting("dir-C")
        s.signedIn(session("C"))
        kept.look()
        assertEquals(listOf("dir-B"), kept.earlier.value.map { it.session?.directory })
        assertTrue(kept.unread.value)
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

    private fun aside() = copy.parentFile!!.list()!!.filter { it.startsWith("session.copy.") }

    /** The damaged file was replaced from the copy and may still hold the sign-in. */
    @Test
    fun aSignOutTakesTheReplacedFileAlong() {
        start().run { starting("dir-A"); signedIn(session("A")) }
        damage()
        val s = start()
        assertEquals(1, aside().size)
        s.signedOut("dir-A")
        assertEquals(emptyList<String>(), aside())
        assertEquals(Saved.None, start().read())
    }

    /** What nobody could read may be the only key to earlier messages. */
    @Test
    fun aSignOutLeavesWhatMayBeTheOnlyKey() {
        start().run { starting("dir-A"); signedIn(session("A")) }
        damage()
        copy.writeText("x")
        start().run { starting("dir-B"); signedIn(session("B")) }
        val kept = aside()
        assertTrue(kept.isNotEmpty())
        assertTrue(start().keepsUnread)
        assertTrue(start().signedOut("dir-B"))
        assertEquals(kept, aside())
        assertTrue(start().mayMissSome)
    }

    /** An earlier sign-in nobody can read is kept aside, and account B is signed in. */
    private fun unreadBesideB(): SessionStore {
        start().run { starting("dir-A"); signedIn(session("A")) }
        damage()
        copy.writeText("x")
        start().run { starting("dir-B"); signedIn(session("B")) }
        return start().also { assertTrue(it.keepsUnread) }
    }

    @Test
    fun aSignOutTakesItAlongWhenYouChoseThat() {
        assertTrue(unreadBesideB().signedOut("dir-B", withUnread = true))
        assertEquals(emptyList<String>(), aside())
        start().run {
            assertEquals(Saved.None, read())
            assertFalse(keepsUnread || mayMissSome)
        }
    }

    @Test
    fun deletingItAloneLeavesThePresentSignIn() {
        val s = unreadBesideB()
        assertTrue(s.deleteUnread(listOf("dir-A", "dir-B")))
        assertEquals(emptyList<String>(), aside())
        assertEquals("its folder may go, not the present one", setOf("dir-A"), s.discarded())
        assertEquals(Saved.Open(session("B")), start().read())
        assertFalse(start().keepsUnread)
    }

    /** A file that can't be deleted is not reported as deleted, and no folder goes for it. */
    @Test
    fun whatCannotBeDeletedIsSaid() {
        val s = unreadBesideB()
        val stuck = File(copy.parentFile, aside().first())
        stuck.delete()
        File(stuck, "x").apply { parentFile!!.mkdirs() }.writeText("x")
        assertFalse(s.deleteUnread(listOf("dir-A", "dir-B")))
        assertTrue(s.keepsUnread)
        assertEquals(emptySet<String>(), s.discarded())
        assertFalse(s.signedOut("dir-B", withUnread = true))
        assertEquals("signed out all the same", Saved.None, start().read())
    }

    @Test
    fun aFirstStartIsJustThat() {
        assertEquals(Saved.None, start().read())
        assertFalse(start().hasSaved())
    }

    /** Neither file can be read at the start; [block] runs in that start and can bring the copy back. */
    private fun unreadForAMoment(block: SessionStore.(comesBack: () -> Unit) -> Unit) {
        start().run { starting("dir-A"); signedIn(session("A")) }
        val whole = copy.readText()
        damage()
        copy.writeText("x")
        start().run {
            assertEquals(Saved.Unreadable(busy = false), read())
            block { copy.writeText(whole) }
        }
    }

    @Test
    fun whatCanBeReadAgainIsReadWithoutARestart() = unreadForAMoment { comesBack ->
        comesBack()
        assertEquals(Saved.Open(session("A")), read())
        assertEquals("nothing was set aside for it", false, keepsUnread)
        assertEquals(Saved.Open(session("A")), start().read())
    }

    @Test
    fun aNewSignInStopsWhenTheSavedOneIsBack() = unreadForAMoment { comesBack ->
        comesBack()
        assertTrue(runCatching { starting("dir-B") }.exceptionOrNull() is SignInBackException)
        assertEquals(Saved.Open(session("A")), read())
        assertEquals(emptySet<String>(), discarded())
    }

    /** Only choosing a server changes nothing yet: the next start can still find the old one. */
    @Test
    fun aSignInThatIsNotFinishedSetsNothingAside() = unreadForAMoment { comesBack ->
        starting("dir-B")
        assertEquals(emptyList<String>(), aside())
        assertEquals(Saved.Unreadable(busy = false), read())
        comesBack()
        assertEquals(Saved.Open(session("A")), start().read())
    }

    @Test
    fun oneThatIsBackWhenTheNewSignInEndsStaysBesideIt() = unreadForAMoment { comesBack ->
        starting("dir-B")
        comesBack()
        signedIn(session("B"))
        assertEquals(Saved.Open(session("B")), start().read())
        assertEquals(listOf(session("A")), start().earlier().map { it.session })
        assertFalse(start().keepsUnread)
    }

    @Test
    fun aNewSignInIsNotSavedWhenTheOldOneCannotBeKept() = unreadForAMoment { _ ->
        starting("dir-B")
        // The damaged copy can't be moved away: its folder is gone from under it.
        copy.delete()
        File(copy, "x").apply { parentFile!!.mkdirs() }.writeText("x")
        val dir = copy.parentFile!!
        dir.setWritable(false)
        try {
            assertTrue(runCatching { signedIn(session("B")) }.exceptionOrNull() is SignInNotKeptException)
        } finally {
            dir.setWritable(true)
        }
        assertEquals(Saved.Unreadable(busy = false), read())
    }

    /** [block] runs while neither of the two files can be written. */
    private fun fullPhone(prefs: FakePrefs, block: () -> Unit) {
        val inTheWay = File(copy.path + ".tmp/x").apply { parentFile!!.mkdirs(); writeText("x") }
        prefs.full = true
        block()
        prefs.full = false
        inTheWay.parentFile!!.deleteRecursively()
    }

    /** Its device is signed out at the server again and its folder deleted, so nothing may open it later. */
    @Test
    fun aSignInThatCouldNotBeSavedIsNotSavedLater() = listOf(true, false).forEach { twice ->
        map.clear()
        dir.walkBottomUp().filter { it.isFile }.forEach { it.delete() }
        start(twice).run { starting("dir-A"); signedIn(session("A")) }
        val prefs = FakePrefs(map)
        val s = start(twice, prefs)
        s.starting("dir-B")
        fullPhone(prefs) {
            assertTrue(runCatching { s.signedIn(session("B")) }.isFailure)
            assertEquals(Saved.Open(session("A")), s.read())
            assertEquals(emptyList<Any>(), s.earlier())
        }
        // Later saves that work: another try, and a renewed token.
        s.starting("dir-C")
        s.renewed(session("A").copy(accessToken = "t2"))
        start(twice).run {
            assertEquals(Saved.Open(session("A").copy(accessToken = "t2")), read())
            assertEquals(emptyList<Any>(), earlier())
            assertEquals("its folder may go", setOf("dir-B", "dir-C"), discarded())
        }
    }

    @Test
    fun aFirstSignInThatCouldNotBeSavedLeavesNothing() {
        val prefs = FakePrefs(map)
        val s = start(prefs = prefs)
        s.starting("dir-B")
        fullPhone(prefs) { assertTrue(runCatching { s.signedIn(session("B")) }.isFailure) }
        assertEquals(Saved.None, s.read())
        s.starting("dir-C")
        assertEquals(Saved.None, start().read())
        assertEquals(setOf("dir-B", "dir-C"), start().discarded())
    }

    @Test
    fun goingBackThatCouldNotBeSavedLeavesThePresentOne() {
        start().run { starting("dir-A"); signedIn(session("A")); starting("dir-B"); signedIn(session("B")) }
        val prefs = FakePrefs(map)
        val s = start(prefs = prefs)
        fullPhone(prefs) { assertTrue(runCatching { s.goBackTo(s.earlier().single().id) }.isFailure) }
        s.starting("dir-C")
        start().run {
            assertEquals(Saved.Open(session("B")), read())
            assertEquals(listOf(session("A")), earlier().map { it.session })
        }
    }

    /** The server is only told once the sign-in is gone here. */
    @Test
    fun aSignOutThatCouldNotBeSavedLeavesYouSignedIn() {
        start().run { starting("dir-A"); signedIn(session("A")) }
        val prefs = FakePrefs(map)
        val s = start(prefs = prefs)
        fullPhone(prefs) { assertTrue(runCatching { s.signedOut("dir-A") }.exceptionOrNull() is SignInNotSavedException) }
        assertEquals(Saved.Open(session("A")), s.read())
        s.starting("dir-C")
        assertEquals("a later save doesn't sign out", Saved.Open(session("A")), start().read())
        s.signedOut("dir-A")
        // What the server renews in its answer to the sign-out.
        s.renewed(session("A").copy(accessToken = "t2"))
        assertEquals(Saved.None, start().read())
    }

    /** Going on without the unreadable one worked, saving the new one didn't: what was set aside stays kept. */
    @Test
    fun setAsideAndThenNotSavedStillKeepsTheOldOne() = unreadForAMoment { _ ->
        starting("dir-B")
        val prefs = FakePrefs(map)
        val s = start(prefs = prefs)
        assertEquals(Saved.Unreadable(busy = false), s.read())
        fullPhone(prefs) { assertTrue(runCatching { s.signedIn(session("B")) }.isFailure) }
        s.runCatching { starting("dir-C") }
        assertTrue(start().read() !is Saved.Open)
        assertTrue("its folder isn't cleaned up", start().mayMissSome)
    }
}
