package com.vknxworks.chatctrl.data

import com.vknxworks.chatctrl.FakePrefs
import org.junit.Assert.assertEquals
import org.junit.Test

/** The saved index of unsent texts: what can't be opened now is still there later. */
class DraftIndexTest {
    private class Box : TextBox {
        var dead = emptySet<String>()
        var made = 0
        override fun encrypt(plain: String) = "new${++made}:$plain"
        override fun open(encoded: String): Secret = if (encoded in dead) Secret.Unreadable(busy = true) else Secret.Text(encoded.substringAfter(':'))
        override fun isOld(encoded: String) = false
    }

    private val box = Box()
    private val map = mutableMapOf<String, Any?>()
    private fun index() = DraftIndex(
        FakePrefs(map), box,
        { m -> m.entries.joinToString(",") { "${it.key}=${it.value}" } },
        { t -> t.split(',').filter { it.isNotEmpty() }.associate { it.substringBefore('=') to it.substringAfter('=') } },
    )

    @Test
    fun aFailedStartChangesNothing() {
        map["index_enc"] = "a:room1=one"
        box.dead = setOf("a:room1=one")
        assertEquals(emptyMap<String, String>(), index().load())
        assertEquals(mapOf<String, Any?>("index_enc" to "a:room1=one"), map)
    }

    @Test
    fun textsTypedMeanwhileComeTogetherAgain() {
        map["index_enc"] = "a:room1=one"
        box.dead = setOf("a:room1=one")
        index().apply { load(); save(mapOf("room2" to "two")) }
        assertEquals("a:room1=one", map["index_enc_aside"])
        box.dead = emptySet()
        assertEquals(mapOf("room1" to "one", "room2" to "two"), index().load())
        assertEquals(setOf("index_enc"), map.keys)
    }

    /** The other way round: the one set aside opens, the present one doesn't. */
    @Test
    fun thePresentOneIsSetAsideWhenOnlyTheOlderOneOpens() {
        map["index_enc_aside"] = "a:room1=one"
        map["index_enc"] = "b:room2=two"
        box.dead = setOf("b:room2=two")
        assertEquals(mapOf("room1" to "one"), index().load())
        assertEquals(true, "b:room2=two" in map.values)
        box.dead = emptySet()
        assertEquals(mapOf("room1" to "one", "room2" to "two"), index().load())
        assertEquals(setOf("index_enc"), map.keys)
    }

    @Test
    fun noneIsWrittenOverWhenNoneOpens() {
        map["index_enc_aside"] = "a:room1=one"
        map["index_enc"] = "b:room2=two"
        box.dead = setOf("a:room1=one", "b:room2=two")
        index().apply { load(); save(mapOf("room3" to "three")); save(mapOf("room3" to "three!")) }
        box.dead = emptySet()
        assertEquals(mapOf("room1" to "one", "room2" to "two", "room3" to "three!"), index().load())
    }

    @Test
    fun whatWasTypedLastCounts() {
        map["index_enc_aside"] = "a:room1=old"
        map["index_enc"] = "b:room1=new"
        assertEquals(mapOf("room1" to "new"), index().load())
    }

    @Test
    fun aPlainIndexIsEncryptedOnce() {
        map["index"] = "room1=one"
        assertEquals(mapOf("room1" to "one"), index().load())
        assertEquals(mapOf<String, Any?>("index_enc" to "new1:room1=one"), map)
    }
}
