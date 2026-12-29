package com.vknxworks.chatctrl.matrix

import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class OutgoingFilesTest {
    @get:Rule val tmp = TemporaryFolder()

    private fun name(s: String) = OutgoingFiles.safeName(s)

    @Test fun `an ordinary name stays as it is`() {
        for (n in listOf("notes.txt", "My notes, part 2 (final).pdf", "Café élève.odt", "\uD83D\uDC68\u200D\uD83D\uDCBB plan \uD83C\uDF89.png", "a:b?.txt", ".profile", "archive.tar.gz")) assertEquals(n, name(n))
    }

    @Test fun `only the last part, nothing hidden`() {
        assertEquals("b.txt", name("/data/a/../b.txt"))
        assertEquals("b.txt", name("..\\..\\b.txt"))
        assertEquals("ab.txt", name("a\u0000\n\u007Fb\u2028.txt"))
        assertEquals("photognp.exe", name("photo\u202Egnp.exe"))
    }

    @Test fun `never empty or a folder`() {
        for (n in listOf("", "  ", ".", "..", "...", "a/", "a/..", "\\", "\u0000", "\u202E", "x/ . ".trimEnd())) assertEquals("upload", name(n))
    }

    @Test fun `a long name keeps its ending and whole characters`() {
        val a = name("a".repeat(300) + ".jpeg")
        assertEquals(200, a.length)
        assertTrue(a.endsWith("a.jpeg"))
        val e = name("\uD83C\uDF89".repeat(100) + ".png")
        assertTrue(e.toByteArray().size <= 200)
        assertEquals("\uD83C\uDF89".repeat(49) + ".png", e)
        assertEquals(200, name("b." + "c".repeat(300)).length)
        assertEquals(200, name("." + "c".repeat(300)).length)
    }

    @Test fun `same name twice at once, and nothing stays`() = runBlocking {
        val dir = File(tmp.root, "upload")
        OutgoingFiles.use(dir, "a.txt") { one ->
            one.writeText("1")
            OutgoingFiles.use(dir, "a.txt") { two ->
                two.writeText("2")
                assertEquals("a.txt", one.name)
                assertEquals("a.txt", two.name)
                assertNotEquals(one, two)
                assertEquals("1", one.readText())
                assertFalse(OutgoingFiles.leftOver(one.parentFile!!))
                assertTrue(OutgoingFiles.busy(one.parentFile!!))
            }
            assertTrue(one.exists())
        }
        assertEquals(0, dir.list()!!.size)
    }

    @Test fun `gone after a failure and after a cancel`() = runBlocking {
        val dir = File(tmp.root, "upload")
        for (e in listOf(IllegalStateException("no"), CancellationException("stopped"))) {
            assertTrue(runCatching { OutgoingFiles.use<Unit>(dir, "a.txt") { it.writeText("1"); throw e } }.isFailure)
            assertEquals(0, dir.list()!!.size)
        }
    }

    @Test fun `what an ended process left is a left-over, a recording isn't`() {
        assertTrue(OutgoingFiles.leftOver(File(tmp.root, "file-1234")))
        assertFalse(OutgoingFiles.leftOver(File(tmp.root, "voice-1234.ogg")))
    }
}
