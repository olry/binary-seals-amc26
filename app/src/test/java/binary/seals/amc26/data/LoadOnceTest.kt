package binary.seals.amc26.data

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.coroutines.CoroutineContext

class LoadOnceTest {
    /** Runs work in place but counts every switch onto it, like a thread hop to Dispatchers.IO. */
    private class CountingDispatcher : CoroutineDispatcher() {
        var dispatches = 0
        override fun isDispatchNeeded(context: CoroutineContext) = true
        override fun dispatch(context: CoroutineContext, block: Runnable) {
            dispatches++
            block.run()
        }
    }

    @Test
    fun `loads once, then serves from memory`() = runTest {
        var loads = 0
        val value = LoadOnce(Dispatchers.Unconfined) { loads++; "data" }

        repeat(5) { assertEquals("data", value.get()) }

        assertEquals(1, loads)
    }

    @Test
    fun `no thread switch once loaded`() = runTest {
        val io = CountingDispatcher()
        val value = LoadOnce(io) { "data" }
        value.get()
        val afterFirstLoad = io.dispatches

        repeat(10) { value.get() }

        assertEquals(afterFirstLoad, io.dispatches)
    }

    @Test
    fun `concurrent first callers share one load`() = runTest {
        var loads = 0
        val value = LoadOnce(Dispatchers.Unconfined) { loads++; "data" }

        (1..20).map { async { value.get() } }.awaitAll()

        assertEquals(1, loads)
    }

    @Test
    fun `a failed load is retried on the next call`() = runTest {
        var attempts = 0
        val value = LoadOnce(Dispatchers.Unconfined) {
            attempts++
            if (attempts == 1) error("disk hiccup") else "data"
        }

        runCatching { value.get() }

        assertEquals("data", value.get())
        assertEquals(2, attempts)
    }
}
