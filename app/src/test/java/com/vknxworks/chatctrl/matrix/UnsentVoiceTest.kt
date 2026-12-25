package com.vknxworks.chatctrl.matrix

import java.io.File
import java.io.IOException
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** A recording exists nowhere else: it only goes once it was sent, or deleted by you. */
class UnsentVoiceTest {
    private val room = UnsentVoice.key("!a:example.test", null)
    private fun clip() = UnsentVoice.Clip(File.createTempFile("voice", ".ogg").apply { writeText("sound") }, 2_000, listOf(0f), null)

    @After fun tearDown() = UnsentVoice.signedOut()

    @Test fun aRefusedSendKeepsTheRecording() = runBlocking {
        val c = clip()
        assertTrue(runCatching { UnsentVoice.send(room, c) { throw IOException("full") } }.isFailure)
        assertEquals("sound", c.file.readText())
        assertEquals(listOf(c), UnsentVoice.clips.value[room])
        assertTrue(UnsentVoice.holds(c.file))
        assertNull("not in the thread's own list", UnsentVoice.clips.value[UnsentVoice.key("!a:example.test", "\$t")])
        // "Try again", refused once more: still one.
        UnsentVoice.take(room, c)
        runCatching { UnsentVoice.send(room, c) { throw IOException("full") } }
        assertEquals(listOf(c), UnsentVoice.clips.value[room])
        UnsentVoice.take(room, c)
        UnsentVoice.send(room, c) { assertTrue(it.file.exists()) }
        assertTrue("taken over is not sent", c.file.exists())
        UnsentVoice.sent(c.file.name)
        assertFalse(c.file.exists())
        assertTrue(UnsentVoice.clips.value.isEmpty())
    }

    @Test fun deletingIsYourOwnChoice() {
        val one = clip(); val two = clip()
        UnsentVoice.keep(room, one); UnsentVoice.keep(room, two)
        UnsentVoice.delete(room, one)
        assertFalse(one.file.exists())
        assertTrue(two.file.exists())
        assertEquals(listOf(two), UnsentVoice.clips.value[room])
    }

    // ---- with a store: what survives closing ChatCtrl

    private class Box : com.vknxworks.chatctrl.data.TextBox {
        var broken = false
        override fun encrypt(plain: String): String { check(!broken) { "no storage" }; return "sealed:" + plain.reversed() }
        override fun open(encoded: String) = if (broken) com.vknxworks.chatctrl.data.Secret.Unreadable(true) else com.vknxworks.chatctrl.data.Secret.Text(encoded.removePrefix("sealed:").reversed())
        override fun isOld(encoded: String) = false
    }

    private val top = java.nio.file.Files.createTempDirectory("voice").toFile()
    private val box = Box()
    private val store = com.vknxworks.chatctrl.data.VoiceStore(File(top, "kept"), box)
    private val upload = File(top, "upload").apply { mkdirs() }
    private fun recording(name: String) = UnsentVoice.Clip(File(upload, name).apply { writeText("sound of $name") }, 2_000, listOf(0.5f), "\$r")

    /** ChatCtrl ends and starts again; Android emptied the cache meanwhile. */
    private fun restart(later: Long = 0) {
        upload.listFiles()?.forEach { it.delete() }
        UnsentVoice.open(store, "@me:x", upload, System.currentTimeMillis() + later)
    }

    @Test fun aRefusedRecordingIsThereAfterARestart() = runBlocking {
        UnsentVoice.open(store, "@me:x", upload)
        runCatching { UnsentVoice.send(room, recording("a.ogg")) { throw IOException("full") } }
        assertTrue("readable by nobody", File(top, "kept").listFiles()!!.none { it.readText().contains("sound") })
        restart()
        val c = UnsentVoice.clips.value[room]!!.single()
        assertEquals("\$r", c.replyTo)
        UnsentVoice.take(room, c)
        UnsentVoice.send(room, c) { assertEquals("sound of a.ogg", it.file.readText()) }
        assertTrue(UnsentVoice.clips.value.isEmpty())
        assertTrue("its copy waits for the server", store.all("@me:x").single().queued)
        UnsentVoice.sent("a.ogg")
        assertTrue(File(top, "kept").listFiles()!!.isEmpty())
    }

    @Test fun takenByTheLibraryIsNotYetSent() = runBlocking {
        UnsentVoice.open(store, "@me:x", upload)
        UnsentVoice.send(room, recording("a.ogg")) { }
        UnsentVoice.sent("another.ogg")
        assertTrue(UnsentVoice.waitsIn("!a:example.test"))
        assertFalse(UnsentVoice.waitsIn("!b:example.test"))
        restart()
        assertTrue("not offered twice while the library still has it", UnsentVoice.clips.value.isEmpty())
        restart(later = 25 * 3_600_000L)
        assertTrue(UnsentVoice.clips.value[room]!!.single().unsure)
        // It is in the chat with a "Try again" of its own.
        UnsentVoice.shown("a.ogg")
        assertTrue(UnsentVoice.clips.value.isEmpty())
        // The library lost the sound: ours is offered again, whole.
        UnsentVoice.lost("a.ogg")
        val c = UnsentVoice.clips.value[room]!!.single()
        assertFalse(c.unsure)
        UnsentVoice.take(room, c)
        UnsentVoice.send(room, c) { assertEquals("sound of a.ogg", it.file.readText()) }
    }

    @Test fun withoutACopyTheRecordingItselfStays() = runBlocking {
        UnsentVoice.open(store, "@me:x", upload)
        box.broken = true
        val c = recording("a.ogg")
        UnsentVoice.send(room, c) { }
        assertTrue(c.file.exists() && UnsentVoice.holds(c.file))
        UnsentVoice.sent("a.ogg")
        assertFalse(c.file.exists())
    }

    @Test fun whatCantBeOpenedNowIsNotDeleted() = runBlocking {
        UnsentVoice.open(store, "@me:x", upload)
        runCatching { UnsentVoice.send(room, recording("a.ogg")) { throw IOException("full") } }
        box.broken = true
        restart()
        assertTrue(UnsentVoice.clips.value.isEmpty())
        box.broken = false
        restart()
        assertEquals(1, UnsentVoice.clips.value[room]!!.size)
        // Someone else's stays theirs.
        UnsentVoice.open(store, "@other:x", upload)
        assertEquals(1, store.all("@me:x").size)
        assertTrue(store.all("@other:x").isEmpty())
    }

    @Test fun deletingTakesTheCopyToo() = runBlocking {
        UnsentVoice.open(store, "@me:x", upload)
        val c = recording("a.ogg")
        runCatching { UnsentVoice.send(room, c) { throw IOException("full") } }
        UnsentVoice.delete(room, c)
        assertTrue(store.all("@me:x").isEmpty())
        assertFalse(c.file.exists())
    }

    @Test fun signingOutYourselfDeletesOnlyYours() = runBlocking {
        UnsentVoice.open(store, "@other:x", upload)
        runCatching { UnsentVoice.send(room, recording("b.ogg")) { throw IOException("full") } }
        UnsentVoice.open(store, "@me:x", upload)
        assertFalse(UnsentVoice.any())
        runCatching { UnsentVoice.send(room, recording("a.ogg")) { throw IOException("full") } }
        assertTrue(UnsentVoice.any())
        UnsentVoice.signedOut()
        assertTrue(store.all("@me:x").isEmpty())
        assertEquals(1, store.all("@other:x").size)
    }

    @Test fun aSessionTheServerEndedKeepsThem() = runBlocking {
        UnsentVoice.open(store, "@me:x", upload)
        UnsentVoice.send(room, recording("a.ogg")) { }
        UnsentVoice.sessionEnded()
        restart()
        assertTrue("the library forgot it, so nobody knows", UnsentVoice.clips.value[room]!!.single().unsure)
    }
}
