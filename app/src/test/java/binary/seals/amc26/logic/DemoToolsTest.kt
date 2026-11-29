package binary.seals.amc26.logic

import binary.seals.amc26.data.InMemoryLocalRepository
import binary.seals.amc26.fakes.FakeEventRepository
import binary.seals.amc26.fakes.FakeRewardRepository
import binary.seals.amc26.fakes.testEvent
import binary.seals.amc26.fakes.testPassport
import binary.seals.amc26.model.Avatar
import binary.seals.amc26.model.Slot
import binary.seals.amc26.model.Stamp
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DemoToolsTest {
    private val events = FakeEventRepository(listOf(testEvent("a"), testEvent("b"), testEvent("c"), testEvent("d")))
    private val tour = testPassport("tour", "a", "b", "c")

    private fun tools(local: InMemoryLocalRepository): Pair<DemoTools, StampManager> {
        val stamps = StampManager(events, local)
        val rewards = RewardManager(FakeRewardRepository(passports = listOf(tour)), events)
        return DemoTools(stamps, rewards, local) to stamps
    }

    @Test
    fun `reset empties the passport and the avatar`() = runTest {
        val local = InMemoryLocalRepository(initialStamps = listOf(Stamp("a", 1L)), initialAvatar = Avatar(mapOf(Slot.HAT to "beret")))

        tools(local).first.reset()

        assertEquals(emptyList<Stamp>(), local.getStamps())
        assertEquals(NEW_PLAYER, local.getAvatar())
    }

    @Test
    fun `almostComplete leaves exactly one place and returns it`() = runTest {
        val local = InMemoryLocalRepository()
        val (demo, _) = tools(local)

        val left = demo.almostComplete("tour")

        assertEquals("c", left?.id)
        assertEquals(setOf("a", "b"), local.getStamps().map { it.eventId }.toSet())
    }

    @Test
    fun `almostComplete keeps stamps already there`() = runTest {
        val local = InMemoryLocalRepository(initialStamps = listOf(Stamp("b", 1L)))

        val left = tools(local).first.almostComplete("tour")

        assertEquals("c", left?.id)
        assertEquals(setOf("a", "b"), local.getStamps().map { it.eventId }.toSet())
    }

    @Test
    fun `almostComplete does nothing for an unknown or finished passport`() = runTest {
        val local = InMemoryLocalRepository(initialStamps = listOf(Stamp("a", 1L), Stamp("b", 2L), Stamp("c", 3L)))
        val (demo, _) = tools(local)

        assertNull(demo.almostComplete("does-not-exist"))
        assertNull(demo.almostComplete("tour"))
        assertEquals(3, local.getStamps().size)
    }
}
