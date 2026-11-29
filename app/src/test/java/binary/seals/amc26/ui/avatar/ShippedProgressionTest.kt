package binary.seals.amc26.ui.avatar

import binary.seals.amc26.data.EventJsonParser
import binary.seals.amc26.data.RewardJsonParser
import binary.seals.amc26.fakes.FakeEventRepository
import binary.seals.amc26.fakes.FakeRewardRepository
import binary.seals.amc26.logic.RewardManager
import binary.seals.amc26.model.Slot
import binary.seals.amc26.model.Stamp
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Plays the shipped assets like a player would: what the wardrobe holds at the start, after one scan,
 * after a full passport, and at the end. Guards the game loop, not just the JSON's shape.
 */
class ShippedProgressionTest {
    private fun asset(name: String) = File("src/main/assets/$name").readText()

    private val events = EventJsonParser.parse(asset("events.json"))
    private val passports = RewardJsonParser.parsePassports(asset("passports.json"))
    private val rewards = RewardManager(
        FakeRewardRepository(
            items = RewardJsonParser.parseItems(asset("items.json")),
            achievements = RewardJsonParser.parseAchievements(asset("achievements.json")),
            passports = passports,
        ),
        FakeEventRepository(events),
    )

    private suspend fun visibleUnlocked(vararg eventIds: String) =
        rewards.evaluate(eventIds.mapIndexed { i, id -> Stamp(id, i.toLong()) }).unlockedItems.filter { itemArt(it.id) != null }

    @Test
    fun `a new player can already dress up in every wardrobe tab including Objets thanks to the Montreal tuque`() = runTest {
        val slots = visibleUnlocked().map { it.slot }.toSet()
        assertEquals(setOf(Slot.TOP, Slot.FACE, Slot.BACKGROUND, Slot.HAT), slots)
    }

    @Test
    fun `the first scan anywhere wins something new to wear, including the beret`() = runTest {
        val start = visibleUnlocked().map { it.id }.toSet()
        events.forEach { event ->
            val won = visibleUnlocked(event.id).map { it.id } - start
            assertTrue("first scan at ${event.id} won nothing visible", won.isNotEmpty())
            assertTrue("first scan at ${event.id} didn't give the beret", "beret" in won)
        }
    }

    @Test
    fun `completing a passport wins its own prize`() = runTest {
        val prizes = mapOf("tour-montreal" to "chandail-hockey", "culture-patrimoine" to "manteau-hiver")
        prizes.forEach { (passportId, itemId) ->
            val places = passports.single { it.id == passportId }.eventIds
            assertTrue("$passportId didn't give $itemId", visibleUnlocked(*places.toTypedArray()).any { it.id == itemId })
        }
    }

    @Test
    fun `the Montreal hoodie is free, and the hackathon gives the AMC and sponsor hoodies`() = runTest {
        assertTrue(visibleUnlocked().any { it.id == "hoodie-mtl" })
        val won = visibleUnlocked("hackathon-amc").map { it.id }
        assertTrue("hackathon prizes: $won", won.containsAll(listOf("hoodie-amc", "hoodie-intact", "hoodie-ets", "hoodie-redbull")))
    }

    @Test
    fun `visiting every place unlocks the whole wardrobe`() = runTest {
        val everything = rewards.evaluate(events.mapIndexed { i, e -> Stamp(e.id, i.toLong()) })
        val locked = everything.allItems.map { it.id } - everything.unlockedItems.map { it.id }.toSet()
        assertEquals("items no amount of playing unlocks", emptyList<String>(), locked)
    }
}
