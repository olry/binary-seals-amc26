package binary.seals.amc26.logic

import binary.seals.amc26.fakes.FakeEventRepository
import binary.seals.amc26.data.InMemoryLocalRepository
import binary.seals.amc26.fakes.testEvent
import binary.seals.amc26.model.Stamp
import binary.seals.amc26.model.Visit
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Spec for StampManager. */
class StampManagerTest {
    private val now = 1_800_000_000_000L
    private val market = testEvent("market")
    private val bagel = testEvent("bagel")

    private fun manager(local: InMemoryLocalRepository) = StampManager(FakeEventRepository(listOf(market, bagel)), local, now = { now })

    @Test
    fun `addStamp saves a stamp with the current time`() = runTest {
        val local = InMemoryLocalRepository()

        val stamp = manager(local).addStamp("market")

        assertEquals(Stamp("market", now), stamp)
        assertEquals(listOf(Stamp("market", now)), local.getStamps())
    }

    @Test
    fun `stamping the same event twice keeps one stamp`() = runTest {
        val local = InMemoryLocalRepository()
        val manager = manager(local)

        manager.addStamp("market")
        val second = manager.addStamp("market")

        assertNull(second)
        assertEquals(listOf(Stamp("market", now)), local.getStamps())
    }

    @Test
    fun `a stamp saved before a restart still blocks duplicates`() = runTest {
        val local = InMemoryLocalRepository(initialStamps = listOf(Stamp("market", 1L)))

        assertNull(manager(local).addStamp("market"))
        assertEquals(listOf(Stamp("market", 1L)), local.getStamps())
        assertEquals(Stamp("bagel", now), manager(local).addStamp("bagel"))
    }

    @Test
    fun `stamp says why nothing was stamped`() = runTest {
        val manager = manager(InMemoryLocalRepository(initialStamps = listOf(Stamp("market", 1L))))

        assertEquals(StampResult.Stamped(Stamp("bagel", now)), manager.stamp("bagel"))
        assertEquals(StampResult.AlreadyStamped, manager.stamp("market"))
        assertEquals(StampResult.UnknownPlace, manager.stamp("does-not-exist"))
    }

    @Test
    fun `addStamp refuses an unknown event`() = runTest {
        val local = InMemoryLocalRepository()

        assertNull(manager(local).addStamp("does-not-exist"))
        assertEquals(emptyList<Stamp>(), local.getStamps())
    }

    @Test
    fun `stamps come back oldest first, also when observed`() = runTest {
        val manager = manager(InMemoryLocalRepository(initialStamps = listOf(Stamp("bagel", 2L), Stamp("market", 1L))))
        val expected = listOf(Stamp("market", 1L), Stamp("bagel", 2L))

        assertEquals(expected, manager.getStamps())
        assertEquals(expected, manager.observeStamps().first())
    }

    @Test
    fun `getStamps returns saved stamps`() = runTest {
        val stamps = listOf(Stamp("market", 1L), Stamp("bagel", 2L))

        assertEquals(stamps, manager(InMemoryLocalRepository(initialStamps = stamps)).getStamps())
    }

    @Test
    fun `toVisits pairs stamps with their event and skips deleted events`() = runTest {
        val stamps = listOf(Stamp("market", 1L), Stamp("deleted", 2L), Stamp("bagel", 3L))

        val visits = manager(InMemoryLocalRepository()).toVisits(stamps)

        assertEquals(listOf(Visit(stamps[0], market), Visit(stamps[2], bagel)), visits)
    }

    @Test
    fun `getUnvisitedEvents leaves out stamped events`() = runTest {
        val local = InMemoryLocalRepository(initialStamps = listOf(Stamp("market", 1L)))

        assertEquals(listOf(bagel), manager(local).getUnvisitedEvents())
    }
}
