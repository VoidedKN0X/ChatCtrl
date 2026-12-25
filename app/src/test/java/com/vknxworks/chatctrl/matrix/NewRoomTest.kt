package com.vknxworks.chatctrl.matrix

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** A new room whose answer is lost is found by its own mark, and no other room is ever taken for it. */
class NewRoomTest {
    /** Your chats, with the mark in their creation event. */
    private val chats = linkedMapOf<String, String?>("!old:x" to null)
    private val asked = mutableListOf<String>()
    private var broken = false

    private fun NewRoom.go(what: String = "Garden", ask: (String) -> String) = runBlocking {
        create(what, { check(!broken); chats.keys.toSet() }, { chats[it] }, tries = 3, pause = 1) { asked += it; ask(it) }
    }

    private fun lost(): Nothing = error("connection closed")

    @Test
    fun foundByItsMarkOnly() {
        // Another phone made one with the same name and people at the same moment, with a mark of its own or none.
        val id = NewRoom().go { chats["!twin:x"] = null; chats["!twin2:x"] = "another mark"; chats["!mine:x"] = it; lost() }
        assertEquals("!mine:x", id)
        assertEquals(1, asked.size)
    }

    @Test
    fun aTwinIsNeverOpened() {
        val e = runCatching { NewRoom().go { chats["!twin:x"] = "another mark"; lost() } }.exceptionOrNull()
        assertTrue(e is RoomUnsureException)
        assertEquals(1, asked.size)
    }

    @Test
    fun theSamePageLooksFirst() {
        val page = NewRoom()
        assertTrue(runCatching { page.go { lost() } }.exceptionOrNull() is RoomUnsureException)
        chats["!mine:x"] = asked.single()
        assertEquals("!mine:x", page.go { "!mine2:x" })
        assertEquals(1, asked.size)
        // Found and done: the next one from this page is new.
        assertEquals("!mine2:x", page.go { "!mine2:x" })
        assertNotEquals(asked[0], asked[1])
    }

    /** With other people or another name it's another room: the first is never opened in its place. */
    @Test
    fun somethingElseIsAnotherRoom() {
        val page = NewRoom()
        runCatching { page.go("Garden with Ann") { chats["!ann:x"] = it; broken = true; lost() } }
        broken = false
        assertEquals("!ben:x", page.go("Garden with Ben") { "!ben:x" })
    }

    @Test
    fun aRefusalIsSaidAtOnce() {
        val e = runCatching { NewRoom().go { throw RoomRefusedException("Not allowed") } }.exceptionOrNull()
        assertTrue(e is RoomRefusedException)
    }

    /** When it can't look for the first one, it doesn't ask for a second. */
    @Test
    fun withoutLookingNothingIsSent() {
        val page = NewRoom()
        runCatching { page.go { broken = true; lost() } }
        assertTrue(runCatching { page.go { "!mine2:x" } }.isFailure)
        assertEquals(1, asked.size)
    }
}
