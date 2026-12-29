package com.vknxworks.chatctrl.ui.room

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OpenComposersTest {
    private var time = 0L
    private val open = OpenComposers<String> { time }
    private val upright = Any()
    private val wide = Any()

    @Test
    fun theNextPageGoesOnWhereTheLastOneWas() {
        open.shows("room", upright, "hal")
        open.shows("room", upright, "half a text")
        assertTrue(open.left("room", upright))
        time += 200
        assertEquals("half a text", open.take("room", wide))
    }

    /** The old page can still be sliding out: it no longer has a say, and doesn't save its older text over the new one. */
    @Test
    fun theOldPageNoLongerCounts() {
        open.shows("room", upright, "half")
        assertEquals("half", open.take("room", wide))
        open.shows("room", wide, "half and more")
        open.shows("room", upright, "half")
        assertFalse(open.left("room", upright))
        assertTrue(open.left("room", wide))
        assertEquals("half and more", open.take("room", upright))
    }

    @Test
    fun aChatThatWasLeftBeforeUsesItsDraft() {
        open.shows("room", upright, "half")
        open.left("room", upright)
        time += 60_000
        assertNull(open.take("room", wide))
        assertNull(open.take("other", wide))
    }

    /** The app lock can stay up for hours: what was typed waits, for the page that opens after it. */
    @Test
    fun underTheAppLockItWaits() {
        open.shows("room", upright, "half a poll")
        assertTrue(open.left("room", upright, locked = true))
        open.shows("other", wide, "x")
        open.left("other", wide)
        time += 3_600_000
        open.shows("third", wide, "y")
        open.left("third", wide)
        assertEquals("half a poll", open.take("room", wide))
        open.left("room", wide)
        time += 60_000
        assertNull(open.take("room", upright))
    }

    @Test
    fun signedOutNothingStays() {
        open.shows("room", upright, "half a poll")
        open.left("room", upright, locked = true)
        open.clear()
        assertNull(open.take("room", wide))
    }
}
