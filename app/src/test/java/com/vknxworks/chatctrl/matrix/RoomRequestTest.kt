package com.vknxworks.chatctrl.matrix

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** An unencrypted or public room by mistake would be far worse than two. */
class RoomRequestTest {
    private val bob = "@bob:x"

    private fun org.json.JSONArray.texts() = (0 until length()).map { getString(it) }

    private fun JSONObject.algorithm(): String? {
        val state = optJSONArray("initial_state") ?: return null
        val e = (0 until state.length()).map { state.getJSONObject(it) }.single()
        assertEquals("m.room.encryption", e.getString("type"))
        assertEquals("", e.getString("state_key"))
        return e.getJSONObject("content").getString("algorithm")
    }

    private fun JSONObject.isPrivate(preset: String) {
        assertEquals("private", getString("visibility"))
        assertEquals(preset, getString("preset"))
        assertFalse(has("room_alias_name"))
    }

    @Test
    fun aDirectChatIsPrivateAndEncrypted() {
        val r = RoomRequest.marked(RoomRequest.direct(bob), "m")
        r.isPrivate("trusted_private_chat")
        assertEquals("m.megolm.v1.aes-sha2", r.algorithm())
        assertTrue(r.getBoolean("is_direct"))
        assertEquals(listOf(bob), r.getJSONArray("invite").texts())
        assertEquals(setOf("visibility", "preset", "initial_state", "is_direct", "invite", "creation_content"), r.keys().asSequence().toSet())
        assertEquals("""{"${RoomRequest.MARK}":"m"}""", r.getJSONObject("creation_content").toString())
    }

    @Test
    fun aPrivateRoomStaysPrivate() {
        // An address left over from "public" isn't sent.
        val r = RoomRequest.marked(RoomRequest.room("Garden", "Plants", isPublic = false, encrypted = true, alias = "garden", invite = listOf(bob)), "m")
        r.isPrivate("private_chat")
        assertEquals("m.megolm.v1.aes-sha2", r.algorithm())
        assertFalse(r.getBoolean("is_direct"))
        assertEquals("Garden", r.getString("name"))
        assertEquals("Plants", r.getString("topic"))
        assertEquals(listOf(bob), r.getJSONArray("invite").texts())
        assertEquals(setOf("visibility", "preset", "initial_state", "name", "topic", "is_direct", "invite", "creation_content"), r.keys().asSequence().toSet())
    }

    @Test
    fun onlyWhatYouTurnedOffIsOff() {
        val open = RoomRequest.room("Garden", " ", isPublic = false, encrypted = false, alias = null, invite = emptyList())
        open.isPrivate("private_chat")
        assertNull(open.algorithm())
        assertFalse(open.has("topic") || open.has("invite"))
        val public = RoomRequest.room("Garden", null, isPublic = true, encrypted = true, alias = "garden", invite = emptyList())
        assertEquals("public", public.getString("visibility"))
        assertEquals("public_chat", public.getString("preset"))
        assertEquals("garden", public.getString("room_alias_name"))
        assertNull("as before: a public room isn't encrypted", public.algorithm())
    }

    /** As an empty answer it would replace your whole list of direct chats with one entry. */
    @Test
    fun aWebPageIsNoAnswer() {
        assertTrue(runCatching { MatrixHttp.answer(200, "<html>Sign in</html>") }.isFailure)
        assertEquals(0, MatrixHttp.answer(200, "").length())
        assertEquals(0, MatrixHttp.answer(502, "<html>Bad gateway</html>").length())
    }

    @Test
    fun theListOfDirectChatsKeepsTheOthers() {
        val now = """{"@ann:x":["!a:x"],"@bob:x":["!old:x"]}"""
        val next = JSONObject(RoomRequest.withDirect(now, bob, "!new:x")!!)
        assertEquals(setOf("@ann:x", bob), next.keys().asSequence().toSet())
        assertEquals(listOf("!a:x"), next.getJSONArray("@ann:x").texts())
        assertEquals(listOf("!old:x", "!new:x"), next.getJSONArray(bob).texts())
        assertEquals("there already", now, RoomRequest.withDirect(now, bob, "!old:x"))
        assertNull("not understood: left as it is", RoomRequest.withDirect("<html>", bob, "!new:x"))
        assertNull(RoomRequest.withDirect("""{"@bob:x":"odd"}""", bob, "!new:x"))
        assertEquals("""{"@bob:x":["!new:x"]}""", RoomRequest.withDirect("{}", bob, "!new:x"))
    }
}
