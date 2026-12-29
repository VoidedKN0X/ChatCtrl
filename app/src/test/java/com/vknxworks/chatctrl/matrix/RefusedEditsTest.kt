package com.vknxworks.chatctrl.matrix

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RefusedEditsTest {
    private fun message(key: String, text: String) = TimelineEntry.Message(
        key = key, eventId = "\$$key", transactionId = null, sender = "@alex:example.org", senderName = "Alex", senderAvatar = null, isOwn = true,
        timestamp = 0L, content = UiContent.Text(text, null), reactions = emptyList(), reply = null, edited = true, status = SendStatus.SENT,
        canReply = true, isEditable = true, threadReplies = 0, threadLatest = null, readBy = emptyList(), shield = null,
    )
    private val edits = RefusedEdits()
    private val first get() = edits.waiting.value.first()

    @Test fun theTypedTextComesBackOnceItIsOutOfTheQueue() = runBlocking {
        edits.sending("a", "**new**", listOf("@bob:example.org"))
        assertTrue(edits.refused(message("a", "new"), queued = true))
        assertTrue(first.queued)
        edits.takeBack(first) { edits.goesOn("a"); true } // The library's own update comes while it is taken back.
        assertFalse(first.queued)
        assertEquals("**new**", first.text)
        assertEquals(listOf("@bob:example.org"), first.mentions)
        edits.goesOn("a") // And once more afterwards.
        assertEquals("**new**", first.text)
        edits.done("a")
        assertTrue(edits.waiting.value.isEmpty())
    }

    @Test fun oneRefusalIsReportedOnce() {
        assertTrue(edits.refused(message("a", "new"), queued = true))
        assertFalse(edits.refused(message("a", "new"), queued = true))
        assertEquals("new", first.text)
    }

    @Test fun whatStaysInTheQueueDoesNotComeBack() = runBlocking {
        edits.refused(message("a", "new"), queued = true)
        edits.takeBack(first) { false }
        assertTrue(edits.waiting.value.isEmpty())
        assertFalse(edits.refused(message("a", "new"), queued = true))
        edits.sending("a", "newer", emptyList())
        assertTrue(edits.refused(message("a", "newer"), queued = true))
    }

    @Test fun aSecondTryTakesTheFirstRefusalAway() {
        edits.refused(message("a", "new"), queued = true)
        edits.refused(message("b", "other"), queued = true)
        edits.sending("a", "newer", emptyList())
        assertEquals(listOf("b"), edits.waiting.value.map { it.item.key })
        edits.goesOn("b")
        assertTrue(edits.waiting.value.isEmpty())
    }
}
