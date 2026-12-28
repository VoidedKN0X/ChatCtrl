package com.vknxworks.chatctrl.matrix

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.matrix.rustcomponents.sdk.NoHandle
import org.matrix.rustcomponents.sdk.Room
import org.matrix.rustcomponents.sdk.Timeline
import uniffi.matrix_sdk_base.EncryptionState

class SendHoldTest {
    @Test fun unreadableSettingsHoldEveryChatNotKnownToBeUnencrypted() {
        val hold = SendHold(true)
        assertTrue(hold.holds(EncryptionState.ENCRYPTED))
        assertTrue(hold.holds(EncryptionState.UNKNOWN))
        assertFalse(hold.holds(EncryptionState.NOT_ENCRYPTED))
    }

    @Test fun readableSettingsHoldNothing() {
        for (s in EncryptionState.entries) assertFalse(SendHold(false).holds(s))
    }

    @Test fun onlyStartingACallIsRefused() {
        val hold = SendHold(true)
        val refused = buildList {
            for (goingOn in listOf(false, true)) for (answering in listOf(false, true))
                if (hold.refusesCall(EncryptionState.ENCRYPTED, goingOn, answering)) add(goingOn to answering)
        }
        assertEquals(listOf(false to false), refused)
        assertFalse(hold.refusesCall(EncryptionState.NOT_ENCRYPTED, goingOn = false, answering = false))
        assertFalse(SendHold(false).refusesCall(EncryptionState.ENCRYPTED, goingOn = false, answering = false))
    }

    /** A chat of the library that notes what is asked of it, and has no queue until its timeline was made. */
    private class Chat(private val state: EncryptionState) : Room(NoHandle) {
        val asked = mutableListOf<String>()
        override fun id() = "!chat:example.org"
        override fun encryptionState() = state
        override suspend fun timeline(): Timeline {
            asked += "timeline"
            return object : Timeline(NoHandle) { override fun destroy() { asked += "destroyed" } }
        }
        override fun enableSendQueue(enable: Boolean) {
            check("timeline" in asked) { "there is no reactor running" }
            asked += "queue $enable"
        }
    }

    @Test fun aChatHasItsQueueBeforeItIsOpened() = runBlocking {
        for (on in listOf(true, false)) {
            val hold = SendHold(on)
            val chat = Chat(EncryptionState.NOT_ENCRYPTED)
            assertFalse(hold.open(chat))
            assertFalse(hold.open(chat))
            hold.shut(chat)
            assertEquals(listOf("timeline", "destroyed", "queue true", "queue true", "queue false"), chat.asked)
        }
    }

    @Test fun aHeldChatStaysShut() = runBlocking {
        val hold = SendHold(true)
        val chat = Chat(EncryptionState.ENCRYPTED)
        assertTrue(hold.open(chat))
        hold.shut(chat)
        assertEquals(emptyList<String>(), chat.asked)
    }
}
