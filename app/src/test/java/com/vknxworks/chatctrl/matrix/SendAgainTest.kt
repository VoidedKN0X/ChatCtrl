package com.vknxworks.chatctrl.matrix

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CopyOnWriteArrayList

class SendAgainTest {
    private val running = MutableStateFlow(true)
    private val opened = CopyOnWriteArrayList<Pair<String, Long>>()
    private val start = System.nanoTime()
    private fun now() = (System.nanoTime() - start) / 1_000_000

    private fun test(block: suspend (SendAgain) -> Unit) = runBlocking {
        val again = SendAgain(running, ::now, firstPause = 100, lastPause = 300) { opened += it to now() }
        val scope = CoroutineScope(Dispatchers.Default)
        scope.launch { again.run() }
        try { block(again) } finally { scope.cancel() }
    }

    private suspend fun until(n: Int) { for (i in 0 until 200) { if (opened.size >= n) return; delay(10) } }

    @Test fun goesOnAfterAPauseThatGrows() = test { again ->
        val at = mutableListOf(now())
        repeat(4) { n -> again.failed("a", passing = true); until(n + 1); at += opened[n].second }
        val pauses = at.zipWithNext { a, b -> b - a }
        listOf(100L, 200L, 300L, 300L).zip(pauses).forEach { (want, got) -> assertTrue("$pauses", got in want - 5..want + 90) }
    }

    @Test fun oneThatTheServerRefusedWaitsForYou() = test { again ->
        again.failed("a", passing = false)
        delay(250)
        assertEquals(0, opened.size)
        again.written("a")
        assertEquals(0, opened.size)
    }

    @Test fun aRefusalOpensTheChatForTheRestAtOnceAndOnce() = test { again ->
        again.refused("a")
        assertEquals(listOf("a"), opened.map { it.first })
        delay(250)
        assertEquals(1, opened.size)
    }

    @Test fun afterARefusalNothingIsTriedWithoutAConnection() = test { again ->
        running.value = false
        again.refused("a")
        delay(250)
        assertEquals(0, opened.size)
        running.value = true
        until(1)
        assertEquals(listOf("a"), opened.map { it.first })
    }

    @Test fun somethingNewOpensTheChatAtOnceAndOnlyThatOne() = test { again ->
        again.failed("a", passing = true)
        again.failed("b", passing = true)
        again.written("a")
        assertEquals(listOf("a"), opened.map { it.first })
        until(2)
        assertEquals(listOf("a", "b"), opened.map { it.first })
    }

    @Test fun nothingWithoutAConnectionAndAtOnceWhenItIsBack() = test { again ->
        running.value = false
        again.failed("a", passing = true)
        delay(350)
        assertEquals(0, opened.size)
        running.value = true
        delay(60)
        assertEquals(1, opened.size)
    }

    @Test fun theServersRestIsKeptWhenItIsLonger() = test { again ->
        again.failed("a", passing = true)
        again.askedToWait(400)
        again.written("a")
        delay(250)
        assertEquals(0, opened.size)
        until(1)
        assertTrue(opened[0].second >= 395)
    }

    @Test fun aMessageThatArrivedMakesThePauseShortAgain() = test { again ->
        repeat(2) { n -> again.failed("a", passing = true); until(n + 1) }
        again.sent()
        val t = now()
        again.failed("a", passing = true)
        until(3)
        assertTrue(opened[2].second - t < 190)
    }
}
