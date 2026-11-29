package binary.seals.amc26.logic

import binary.seals.amc26.fakes.FakeEventRepository
import binary.seals.amc26.fakes.FakeLocalRepository
import binary.seals.amc26.fakes.testEvent
import binary.seals.amc26.model.Swipe
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Ignore
import org.junit.Test

/** Spec for SwipeManager. Remove @Ignore as each function gets implemented. */
class SwipeManagerTest {

    @Test
    fun `deck excludes events already swiped`() = runTest {
        val local = FakeLocalRepository(listOf(Swipe(1, "a", liked = true), Swipe(1, "b", liked = false)))
        val manager = SwipeManager(FakeEventRepository(listOf(testEvent("a"), testEvent("b"), testEvent("c"))), local)

        assertEquals(listOf("c"), manager.getDeck().map { it.id })
    }

    @Ignore("Enable once getDeck() is implemented")
    @Test
    fun `deck is capped at DECK_SIZE`() = runTest {
        val events = (1..20).map { testEvent("e$it") }
        val manager = SwipeManager(FakeEventRepository(events), FakeLocalRepository())

        assertEquals(SwipeManager.DECK_SIZE, manager.getDeck().size)
    }

    @Test
    fun `deck is empty when there are no events`() = runTest {
        val manager = SwipeManager(FakeEventRepository(), FakeLocalRepository())

        assertTrue(manager.getDeck().isEmpty())
    }

    @Ignore("Enable once getDeck() is implemented")
    @Test
    fun `deck keeps today's and always-open events, drops other days`() = runTest {
        val now = 1_800_000_000_000L
        val twoDays = 2 * 24 * 60 * 60 * 1000L
        val events = listOf(
            testEvent("today", startsAt = now),
            testEvent("always-open", startsAt = null),
            testEvent("in-two-days", startsAt = now + twoDays),
            testEvent("two-days-ago", startsAt = now - twoDays),
        )
        val manager = SwipeManager(FakeEventRepository(events), FakeLocalRepository(), now = { now })

        assertEquals(setOf("today", "always-open"), manager.getDeck().map { it.id }.toSet())
    }

    @Test
    fun `deck drops events that are over, keeps ongoing and always-open ones`() = runTest {
        val now = 1_800_000_000_000L
        val hour = 60 * 60 * 1000L
        val events = listOf(
            testEvent("ended", startsAt = now - 3 * hour).copy(endsAt = now - hour),
            testEvent("ongoing", startsAt = now - hour).copy(endsAt = now + hour),
            testEvent("started-no-end", startsAt = now - hour),
            testEvent("later", startsAt = now + hour),
            testEvent("always-open", startsAt = null),
        )
        val manager = SwipeManager(FakeEventRepository(events), FakeLocalRepository(), now = { now })

        assertEquals(listOf("ongoing", "later", "always-open"), manager.getDeck().map { it.id })
    }

    @Test
    fun `undoing a like takes it out of the favourites and back in the deck`() = runTest {
        val manager = SwipeManager(FakeEventRepository(listOf(testEvent("a"))), FakeLocalRepository())
        manager.swipe("a", liked = true)

        manager.undoSwipe("a")

        assertTrue(manager.getSavedEvents().isEmpty())
        assertEquals(listOf("a"), manager.getDeck().map { it.id })
    }

    @Test
    fun `swipe saves the choice`() = runTest {
        val local = FakeLocalRepository()
        val manager = SwipeManager(FakeEventRepository(listOf(testEvent("a"))), local)

        manager.swipe("a", liked = true)

        assertEquals(listOf(Swipe(1, "a", liked = true)), local.swipes)
    }

    @Test
    fun `deck ignores other users' swipes`() = runTest {
        val local = FakeLocalRepository(listOf(Swipe(2, "a", liked = true)))
        val manager = SwipeManager(FakeEventRepository(listOf(testEvent("a"))), local)

        assertEquals(listOf("a"), manager.getDeck().map { it.id })
    }

    @Test
    fun `saved events are the ones swiped right`() = runTest {
        val manager = SwipeManager(FakeEventRepository(listOf(testEvent("a"), testEvent("b"))), FakeLocalRepository())

        manager.swipe("a", liked = true)
        manager.swipe("b", liked = false)

        assertEquals(listOf("a"), manager.getSavedEvents().map { it.id })
    }

    @Test
    fun `passed events are the ones swiped left`() = runTest {
        val manager = SwipeManager(FakeEventRepository(listOf(testEvent("a"), testEvent("b"))), FakeLocalRepository())

        manager.swipe("a", liked = true)
        manager.swipe("b", liked = false)

        assertEquals(listOf("b"), manager.getPassedEvents().map { it.id })
    }
}
