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

    @After fun tearDown() = UnsentVoice.clear()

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
}
