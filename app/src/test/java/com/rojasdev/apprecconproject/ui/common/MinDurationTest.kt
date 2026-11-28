package com.rojasdev.apprecconproject.ui.common

import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MinDurationTest {
    private fun millisOf(block: suspend () -> Unit): Long = runBlocking {
        val start = System.nanoTime()
        block()
        (System.nanoTime() - start) / 1_000_000
    }

    @Test
    fun `fast work still lasts the minimum and returns its result`() {
        var result = ""
        val took = millisOf { result = atLeast(300) { "pdf" } }
        assertEquals("pdf", result)
        assertTrue("took $took ms", took >= 300)
    }

    @Test
    fun `slow work is not made longer`() {
        val took = millisOf { atLeast(100) { delay(400) } }
        assertTrue("took $took ms", took in 400..700)
    }

    @Test
    fun `a failure surfaces at once`() {
        val took = millisOf { runCatching { atLeast(2_000) { error("no space") } } }
        assertTrue("took $took ms", took < 1_000)
    }
}
