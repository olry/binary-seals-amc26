package binary.seals.amc26.data

import binary.seals.amc26.model.Avatar
import binary.seals.amc26.model.Slot
import binary.seals.amc26.model.Stamp
import binary.seals.amc26.model.Swipe
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class InMemoryLocalRepositoryTest {
    private val repo = InMemoryLocalRepository()

    @Test
    fun `starts empty`() = runTest {
        assertEquals(emptyList<Swipe>(), repo.getSwipes())
        assertEquals(emptyList<Stamp>(), repo.getStamps())
        assertNull(repo.getAvatar())
    }

    @Test
    fun `keeps swipes and stamps in order`() = runTest {
        repo.saveSwipe(Swipe(1, "a", liked = true))
        repo.saveSwipe(Swipe(1, "b", liked = false))
        repo.saveStamp(Stamp("a", 1L))
        repo.saveStamp(Stamp("b", 2L))

        assertEquals(listOf(Swipe(1, "a", true), Swipe(1, "b", false)), repo.getSwipes())
        assertEquals(listOf(Stamp("a", 1L), Stamp("b", 2L)), repo.getStamps())
    }

    @Test
    fun `clearing stamps empties them and tells observers`() = runTest {
        repo.saveStamp(Stamp("a", 1L))

        repo.clearStamps()

        assertEquals(emptyList<Stamp>(), repo.getStamps())
        assertEquals(emptyList<Stamp>(), repo.observeStamps().first())
    }

    @Test
    fun `saving an avatar replaces the previous one`() = runTest {
        repo.saveAvatar(Avatar(mapOf(Slot.HAT to "beret")))
        repo.saveAvatar(Avatar(mapOf(Slot.TOP to "apron")))

        assertEquals(Avatar(mapOf(Slot.TOP to "apron")), repo.getAvatar())
    }

    @Test
    fun `observers see the latest stamps and avatar`() = runTest {
        repo.saveStamp(Stamp("a", 1L))
        repo.saveAvatar(Avatar(mapOf(Slot.HAT to "beret")))

        assertEquals(listOf(Stamp("a", 1L)), repo.observeStamps().first())
        assertEquals(Avatar(mapOf(Slot.HAT to "beret")), repo.observeAvatar().first())
    }
}
