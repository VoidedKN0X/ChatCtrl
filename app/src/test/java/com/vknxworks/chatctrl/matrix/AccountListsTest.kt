package com.vknxworks.chatctrl.matrix

import org.json.JSONException
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** A change writes the whole list back, so an answer that isn't the list must never count as an empty one. */
class AccountListsTest {
    @Test fun `the server's list is the one that is changed`() {
        val pack = JSONObject("""{"images":{"a":{"url":"mxc://example.org/a"}},"other":{"x":1}}""")
        assertEquals(pack.toString(), AccountLists.toChange(200, pack).toString())
    }

    @Test fun `no list yet starts an empty one`() =
        assertEquals(0, AccountLists.toChange(404, JSONObject("""{"errcode":"M_NOT_FOUND","error":"Not found"}"""))!!.length())

    @Test fun `any other answer is not an empty list`() {
        for ((code, body) in listOf(404 to "{}", 204 to "{}", 201 to "{}", 404 to """{"errcode":"M_UNRECOGNIZED"}""", 401 to """{"errcode":"M_UNKNOWN_TOKEN"}""", 500 to "{}", 502 to "{}", 302 to "{}"))
            assertNull("$code $body", AccountLists.toChange(code, JSONObject(body)))
    }

    @Test fun `a success with nothing in it is no list`() {
        for ((code, text) in listOf(200 to "", 200 to "  ", 204 to ""))
            assertThrows("$code '$text'", java.io.IOException::class.java) { MatrixHttp.answer(code, text, needsBody = true) }
        assertEquals(0, AccountLists.toChange(200, MatrixHttp.answer(200, "{}", needsBody = true))!!.length())
    }

    @Test fun `this phone's direct chats must have all of the server's`() {
        val server = JSONObject("""{"@ann:x":["!a:x"],"@bob:x":["!b:x","!c:x"],"@old:x":[]}""")
        assertFalse(AccountLists.hasAll(JSONObject(), server))
        assertFalse(AccountLists.hasAll(JSONObject("""{"@ann:x":["!a:x"],"@bob:x":["!b:x"]}"""), server))
        assertFalse(AccountLists.hasAll(JSONObject("""{"@ann:x":["!a:x","!b:x","!c:x"]}"""), server))
        assertTrue(AccountLists.hasAll(JSONObject("""{"@bob:x":["!c:x","!b:x"],"@ann:x":["!a:x"],"@new:x":["!n:x"]}"""), server))
        assertTrue(AccountLists.hasAll(JSONObject(), JSONObject()))
        assertTrue(AccountLists.holds(server, "!c:x"))
        assertFalse(AccountLists.holds(server, "!d:x"))
    }

    @Test fun `ignoring one keeps the others and what else is in the list`() {
        val now = JSONObject("""{"ignored_users":{"@a:example.org":{"since":3}},"other":true}""")
        val next = AccountLists.ignoring(now, "@b:example.org", true)!!
        assertEquals(setOf("@a:example.org", "@b:example.org"), next.getJSONObject("ignored_users").keys().asSequence().toSet())
        assertEquals(3, next.getJSONObject("ignored_users").getJSONObject("@a:example.org").getInt("since"))
        assertTrue(next.getBoolean("other"))
        val back = AccountLists.ignoring(next, "@b:example.org", false)!!
        assertEquals(setOf("@a:example.org"), back.getJSONObject("ignored_users").keys().asSequence().toSet())
    }

    @Test fun `what is so already isn't written`() {
        assertNull(AccountLists.ignoring(JSONObject("""{"ignored_users":{"@a:example.org":{}}}"""), "@a:example.org", true))
        assertNull(AccountLists.ignoring(JSONObject(), "@a:example.org", false))
    }

    @Test fun `a list that can't be understood isn't replaced`() {
        assertThrows(JSONException::class.java) { AccountLists.ignoring(JSONObject("""{"ignored_users":["@a:example.org"]}"""), "@b:example.org", true) }
    }
}
