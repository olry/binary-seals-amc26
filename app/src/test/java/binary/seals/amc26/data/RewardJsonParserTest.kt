package binary.seals.amc26.data

import binary.seals.amc26.model.AchievementRule
import binary.seals.amc26.model.EventType
import binary.seals.amc26.model.Item
import binary.seals.amc26.model.Slot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RewardJsonParserTest {
    @Test
    fun `empty lists`() {
        assertTrue(RewardJsonParser.parseItems("""{"items": []}""").isEmpty())
        assertTrue(RewardJsonParser.parseAchievements("""{"achievements": []}""").isEmpty())
    }

    @Test
    fun `parses items`() {
        val json = """{"items": [{"id": "beret", "name": "Béret", "slot": "HAT", "imageUrl": "beret.png"}]}"""

        assertEquals(listOf(Item("beret", "Béret", Slot.HAT, "beret.png")), RewardJsonParser.parseItems(json))
    }

    @Test
    fun `parses both rule types`() {
        val json = """
            {"achievements": [
              {"id": "explorer", "title": "Explorateur", "rule": {"type": "VISIT_COUNT", "count": 3}, "rewardItemIds": ["beret"]},
              {"id": "foodie", "title": "Gourmand", "rule": {"type": "VISIT_TYPE_COUNT", "eventType": "RESTAURANT", "count": 2},
               "rewardItemIds": ["apron", "spoon"]}
            ]}
        """
        val (explorer, foodie) = RewardJsonParser.parseAchievements(json)

        assertEquals(AchievementRule.VisitCount(3), explorer.rule)
        assertEquals(listOf("beret"), explorer.rewardItemIds)
        assertEquals(AchievementRule.VisitTypeCount(EventType.RESTAURANT, 2), foodie.rule)
        assertEquals(listOf("apron", "spoon"), foodie.rewardItemIds)
    }

    @Test
    fun `parses passports and the passport rule`() {
        val passports = RewardJsonParser.parsePassports(
            """{"passports": [{"id": "mile-end", "title": "Mile End", "theme": "Bagels", "imageUrl": "", "eventIds": ["bagel", "cafe"]}]}""",
        )
        val achievements = RewardJsonParser.parseAchievements(
            """{"achievements": [{"id": "mile-end-done", "title": "Mile End", "rule": {"type": "COMPLETE_PASSPORT", "passportId": "mile-end"}, "rewardItemIds": []}]}""",
        )

        assertEquals(listOf("bagel", "cafe"), passports.single().eventIds)
        assertEquals(AchievementRule.CompletePassport("mile-end"), achievements.single().rule)
    }

    @Test
    fun `parses the visit-event rule`() {
        val achievements = RewardJsonParser.parseAchievements(
            """{"achievements": [{"id": "wow", "title": "Wow", "rule": {"type": "VISIT_EVENT", "eventId": "biodome"}, "rewardItemIds": ["face"]}]}""",
        )

        assertEquals(AchievementRule.VisitEvent("biodome"), achievements.single().rule)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `unknown rule type fails loudly`() {
        RewardJsonParser.parseAchievements(
            """{"achievements": [{"id": "x", "title": "X", "rule": {"type": "NOPE"}, "rewardItemIds": []}]}""",
        )
    }
}
