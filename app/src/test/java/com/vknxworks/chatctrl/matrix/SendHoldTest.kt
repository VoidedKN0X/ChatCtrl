package com.vknxworks.chatctrl.matrix

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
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
}
