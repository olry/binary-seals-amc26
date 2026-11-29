package binary.seals.amc26.logic

import binary.seals.amc26.fakes.FakeEventRepository
import binary.seals.amc26.data.InMemoryLocalRepository
import binary.seals.amc26.fakes.FakeRewardRepository
import binary.seals.amc26.fakes.testAchievement
import binary.seals.amc26.fakes.testEvent
import binary.seals.amc26.fakes.testItem
import binary.seals.amc26.fakes.testStamps
import binary.seals.amc26.model.AchievementRule
import binary.seals.amc26.model.Avatar
import binary.seals.amc26.model.Slot
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Spec for AvatarManager. */
class AvatarManagerTest {
    private val beret = testItem("beret", Slot.HAT)
    private val tuque = testItem("tuque", Slot.HAT)
    private val crown = testItem("crown", Slot.HAT)
    private val apron = testItem("apron", Slot.TOP)
    private val unlockBasics = testAchievement("visit-1", AchievementRule.VisitCount(1), "beret", "tuque", "apron")
    private val unlockCrown = testAchievement("visit-99", AchievementRule.VisitCount(99), "crown")

    private fun manager(local: InMemoryLocalRepository) = AvatarManager(
        local,
        RewardManager(
            FakeRewardRepository(items = listOf(beret, tuque, crown, apron), achievements = listOf(unlockBasics, unlockCrown)),
            FakeEventRepository(listOf(testEvent("market"))),
        ),
    )

    private fun visited() = InMemoryLocalRepository(initialStamps = testStamps("market"))

    @Test
    fun `a new player wears the free Montreal hoodie`() = runTest {
        assertEquals(Avatar(mapOf(Slot.TOP to "hoodie-mtl")), manager(InMemoryLocalRepository()).getAvatar())
    }

    @Test
    fun `getAvatar returns the saved avatar`() = runTest {
        val saved = Avatar(mapOf(Slot.HAT to "beret"))

        assertEquals(saved, manager(InMemoryLocalRepository(initialAvatar = saved)).getAvatar())
    }

    @Test
    fun `equipping an unlocked item saves it in its slot`() = runTest {
        val local = visited()

        assertEquals(EquipResult.Equipped, manager(local).equip("beret"))
        assertEquals(mapOf(Slot.TOP to "hoodie-mtl", Slot.HAT to "beret"), local.getAvatar()?.equipped)
    }

    @Test
    fun `equipping replaces the item already in that slot`() = runTest {
        val local = InMemoryLocalRepository(initialStamps = testStamps("market"), initialAvatar = Avatar(mapOf(Slot.HAT to "beret")))

        assertEquals(EquipResult.Equipped, manager(local).equip("tuque"))
        assertEquals(mapOf(Slot.HAT to "tuque"), local.getAvatar()?.equipped)
    }

    @Test
    fun `equipping keeps the other slots`() = runTest {
        val local = InMemoryLocalRepository(initialStamps = testStamps("market"), initialAvatar = Avatar(mapOf(Slot.TOP to "apron")))

        assertEquals(EquipResult.Equipped, manager(local).equip("beret"))
        assertEquals(mapOf(Slot.TOP to "apron", Slot.HAT to "beret"), local.getAvatar()?.equipped)
    }

    @Test
    fun `equipping a locked item is refused`() = runTest {
        val local = visited()

        assertEquals(EquipResult.Locked, manager(local).equip("crown"))
        assertNull(local.getAvatar())
    }

    @Test
    fun `equipping an unknown item is refused`() = runTest {
        assertEquals(EquipResult.UnknownItem, manager(visited()).equip("does-not-exist"))
    }

    @Test
    fun `unequipping empties only that slot`() = runTest {
        val local = InMemoryLocalRepository(initialAvatar = Avatar(mapOf(Slot.HAT to "beret", Slot.TOP to "apron")))

        manager(local).unequip(Slot.HAT)

        assertEquals(Avatar(mapOf(Slot.TOP to "apron")), local.getAvatar())
    }

    @Test
    fun `selecting animal updates saved avatar`() = runTest {
        val local = InMemoryLocalRepository()

        manager(local).selectAnimal("Harfang des neiges")

        assertEquals("Harfang des neiges", local.getAvatar()?.animal)
    }
}
