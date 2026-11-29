package binary.seals.amc26.fakes

import binary.seals.amc26.model.Achievement
import binary.seals.amc26.model.AchievementRule
import binary.seals.amc26.model.Category
import binary.seals.amc26.model.Event
import binary.seals.amc26.model.EventType
import binary.seals.amc26.model.Item
import binary.seals.amc26.model.Passport
import binary.seals.amc26.model.Slot
import binary.seals.amc26.model.Stamp

fun testEvent(
    id: String,
    type: EventType = EventType.EVENT,
    startsAt: Long? = null,
    hotmeter: Double? = null,
    categories: List<Category> = emptyList(),
) = Event(
    id = id,
    title = "Event $id",
    description = "",
    type = type,
    imageUrl = "",
    price = 0.0,
    startsAt = startsAt,
    endsAt = null,
    address = "",
    hotmeter = hotmeter,
    categories = categories,
)

fun testItem(id: String, slot: Slot = Slot.HAT) = Item(id = id, name = "Item $id", slot = slot, imageUrl = "")

fun testAchievement(id: String, rule: AchievementRule, vararg rewardItemIds: String) =
    Achievement(id = id, title = "Achievement $id", rule = rule, rewardItemIds = rewardItemIds.toList())

fun testPassport(id: String, vararg eventIds: String) =
    Passport(id = id, title = "Passport $id", theme = "", imageUrl = "", eventIds = eventIds.toList())

fun testStamps(vararg eventIds: String) = eventIds.mapIndexed { i, id -> Stamp(id, earnedAt = i.toLong()) }
