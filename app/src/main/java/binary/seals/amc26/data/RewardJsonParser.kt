package binary.seals.amc26.data

import binary.seals.amc26.model.Achievement
import binary.seals.amc26.model.AchievementRule
import binary.seals.amc26.model.EventType
import binary.seals.amc26.model.Item
import binary.seals.amc26.model.Passport
import binary.seals.amc26.model.Slot
import org.json.JSONObject

/**
 * Parses assets/items.json, achievements.json and passports.json. Pure functions, no Android Context.
 *
 * Rule formats:
 * - `{"type": "VISIT_COUNT", "count": 3}`
 * - `{"type": "VISIT_TYPE_COUNT", "eventType": "RESTAURANT", "count": 2}`
 * - `{"type": "COMPLETE_PASSPORT", "passportId": "mile-end"}`
 * - `{"type": "VISIT_EVENT", "eventId": "biodome"}`
 */
object RewardJsonParser {
    fun parseItems(json: String): List<Item> {
        val array = JSONObject(json).getJSONArray("items")
        return (0 until array.length()).map { i ->
            val o = array.getJSONObject(i)
            Item(
                id = o.getString("id"),
                name = o.getString("name"),
                slot = Slot.valueOf(o.getString("slot")),
                imageUrl = o.optString("imageUrl"),
            )
        }
    }

    fun parseAchievements(json: String): List<Achievement> {
        val array = JSONObject(json).getJSONArray("achievements")
        return (0 until array.length()).map { i ->
            val o = array.getJSONObject(i)
            val rewards = o.getJSONArray("rewardItemIds")
            Achievement(
                id = o.getString("id"),
                title = o.getString("title"),
                rule = parseRule(o.getJSONObject("rule")),
                rewardItemIds = (0 until rewards.length()).map { rewards.getString(it) },
            )
        }
    }

    fun parsePassports(json: String): List<Passport> {
        val array = JSONObject(json).getJSONArray("passports")
        return (0 until array.length()).map { i ->
            val o = array.getJSONObject(i)
            val ids = o.getJSONArray("eventIds")
            Passport(
                id = o.getString("id"),
                title = o.getString("title"),
                theme = o.optString("theme"),
                imageUrl = o.optString("imageUrl"),
                eventIds = (0 until ids.length()).map { ids.getString(it) },
            )
        }
    }

    private fun parseRule(o: JSONObject): AchievementRule = when (val type = o.getString("type")) {
        "VISIT_COUNT" -> AchievementRule.VisitCount(o.getInt("count"))
        "VISIT_TYPE_COUNT" -> AchievementRule.VisitTypeCount(EventType.valueOf(o.getString("eventType")), o.getInt("count"))
        "COMPLETE_PASSPORT" -> AchievementRule.CompletePassport(o.getString("passportId"))
        "VISIT_EVENT" -> AchievementRule.VisitEvent(o.getString("eventId"))
        else -> throw IllegalArgumentException("Unknown rule type: $type")
    }
}
