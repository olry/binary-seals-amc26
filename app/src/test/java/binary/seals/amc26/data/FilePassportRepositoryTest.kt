package binary.seals.amc26.data

import binary.seals.amc26.model.Avatar
import binary.seals.amc26.model.Slot
import binary.seals.amc26.model.Stamp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class FilePassportRepositoryTest {
    @get:Rule
    val folder = TemporaryFolder()

    /** A fresh instance on the same folder = the app restarting. */
    private fun repo() = FilePassportRepository(folder.root, ioContext = Dispatchers.Unconfined)

    @Test
    fun `starts empty when no file exists`() = runTest {
        assertEquals(emptyList<Stamp>(), repo().getStamps())
        assertNull(repo().getAvatar())
    }

    @Test
    fun `stamps survive a restart`() = runTest {
        repo().apply {
            saveStamp(Stamp("market", 1L))
            saveStamp(Stamp("bagel", 2L))
        }

        assertEquals(listOf(Stamp("market", 1L), Stamp("bagel", 2L)), repo().getStamps())
    }

    @Test
    fun `clearing stamps survives a restart`() = runTest {
        repo().apply {
            saveStamp(Stamp("market", 1L))
            clearStamps()
        }

        assertEquals(emptyList<Stamp>(), repo().getStamps())
    }

    @Test
    fun `avatar survives a restart`() = runTest {
        repo().saveAvatar(Avatar(mapOf(Slot.HAT to "beret")))

        assertEquals(Avatar(mapOf(Slot.HAT to "beret")), repo().getAvatar())
    }

    @Test
    fun `saving the avatar keeps the stamps, and the other way round`() = runTest {
        val repo = repo()
        repo.saveStamp(Stamp("market", 1L))
        repo.saveAvatar(Avatar(mapOf(Slot.TOP to "apron")))
        repo.saveStamp(Stamp("bagel", 2L))

        val restarted = repo()
        assertEquals(2, restarted.getStamps().size)
        assertEquals(Avatar(mapOf(Slot.TOP to "apron")), restarted.getAvatar())
    }

    @Test
    fun `observers get saved data and every change`() = runTest {
        repo().saveStamp(Stamp("market", 1L))
        val repo = repo()

        assertEquals(listOf(Stamp("market", 1L)), repo.observeStamps().first())
        repo.saveStamp(Stamp("bagel", 2L))
        assertEquals(2, repo.observeStamps().first().size)
    }

    @Test
    fun `a corrupt file is treated as empty and replaced on the next save`() = runTest {
        File(folder.root, "passport.json").writeText("{ not json")

        val repo = repo()
        assertEquals(emptyList<Stamp>(), repo.getStamps())

        repo.saveStamp(Stamp("market", 1L))
        assertEquals(listOf(Stamp("market", 1L)), repo().getStamps())
    }

    @Test
    fun `no temp file is left behind`() = runTest {
        repo().saveStamp(Stamp("market", 1L))

        assertTrue(File(folder.root, "passport.json").exists())
        assertFalse(File(folder.root, "passport.json.tmp").exists())
    }
}
