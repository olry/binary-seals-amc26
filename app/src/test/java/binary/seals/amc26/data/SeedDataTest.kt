package binary.seals.amc26.data

import binary.seals.amc26.logic.StampQr
import binary.seals.amc26.model.AchievementRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Guards the JSON files shipped in assets/: they parse, and every reference points to something that exists. */
class SeedDataTest {
    private fun asset(name: String) = File("src/main/assets/$name").readText()

    private val events = EventJsonParser.parse(asset("events.json"))
    private val items = RewardJsonParser.parseItems(asset("items.json"))
    private val achievements = RewardJsonParser.parseAchievements(asset("achievements.json"))
    private val passports = RewardJsonParser.parsePassports(asset("passports.json"))

    @Test
    fun `ids are unique`() {
        assertEquals(events.size, events.map { it.id }.toSet().size)
        assertEquals(items.size, items.map { it.id }.toSet().size)
        assertEquals(achievements.size, achievements.map { it.id }.toSet().size)
        assertEquals(passports.size, passports.map { it.id }.toSet().size)
    }

    @Test
    fun `every reward points to an existing item`() {
        val itemIds = items.map { it.id }.toSet()
        val missing = achievements.flatMap { it.rewardItemIds }.filter { it !in itemIds }

        assertTrue("Unknown reward ids: $missing", missing.isEmpty())
    }

    @Test
    fun `every achievement can be completed with the shipped events`() {
        val impossible = achievements.filter { a ->
            when (val rule = a.rule) {
                is AchievementRule.VisitCount -> rule.count > events.size
                is AchievementRule.VisitTypeCount -> rule.count > events.count { it.type == rule.type }
                is AchievementRule.CompletePassport -> passports.none { it.id == rule.passportId }
                is AchievementRule.VisitEvent -> events.none { it.id == rule.eventId }
            }
        }

        assertTrue("Impossible achievements: ${impossible.map { it.id }}", impossible.isEmpty())
    }

    @Test
    fun `every passport place is a shipped event`() {
        val eventIds = events.map { it.id }.toSet()
        val missing = passports.flatMap { p -> p.eventIds.filter { it !in eventIds }.map { "${p.id}:$it" } }

        assertTrue("Unknown passport places: $missing", missing.isEmpty())
    }

    @Test
    fun `every event id fits in a stamp QR code`() {
        val bad = events.map { it.id }.filter { runCatching { StampQr.encode(it) }.isFailure }

        assertTrue("Event ids that can't be put in a QR code: $bad", bad.isEmpty())
    }

    @Test
    fun `every item is a reward somewhere`() {
        val rewarded = achievements.flatMap { it.rewardItemIds }.toSet()
        val orphans = items.map { it.id }.filter { it !in rewarded }

        assertTrue("Items no achievement gives: $orphans", orphans.isEmpty())
    }
}
