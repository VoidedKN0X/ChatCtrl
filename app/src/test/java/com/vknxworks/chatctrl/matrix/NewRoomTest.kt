package com.vknxworks.chatctrl.matrix

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** A new room whose answer is lost is looked for, and never asked for twice while it's there. */
class NewRoomTest {
    private val chats = linkedSetOf("!old:x")
    private var asked = 0
    private class Refused : Exception()

    private fun NewRoom.go(ask: suspend () -> String) = runBlocking {
        create({ chats.toSet() }, { it.startsWith("!mine") }, { it is Refused }, tries = 3, pause = 1) { asked++; ask() }
    }

    @Test
    fun foundAfterALostAnswer() {
        val id = NewRoom().go { chats += "!other:x"; chats += "!mine:x"; error("connection closed") }
        assertEquals("!mine:x", id)
        assertEquals(1, asked)
    }

    @Test
    fun theSamePageLooksFirst() {
        val page = NewRoom()
        assertTrue(runCatching { page.go { error("connection closed") } }.exceptionOrNull() is RoomUnsureException)
        chats += "!mine:x"
        assertEquals("!mine:x", page.go { "!mine2:x" })
        assertEquals(1, asked)
        // Found and done: the next one from this page is new.
        assertEquals("!mine2:x", page.go { "!mine2:x" })
        assertEquals(2, asked)
    }

    /** Another page is another room, also with the same name. */
    @Test
    fun anotherPageMakesItsOwn() {
        runCatching { NewRoom().go { chats += "!mine:x"; error("connection closed") } }
        assertEquals("!mine2:x", NewRoom().go { "!mine2:x" })
        assertEquals(2, asked)
    }

    @Test
    fun aRefusalIsNotUnsure() {
        val page = NewRoom()
        assertTrue(runCatching { page.go { throw Refused() } }.exceptionOrNull() is Refused)
        chats += "!mine:x"
        assertEquals("!mine2:x", page.go { "!mine2:x" })
    }
}
