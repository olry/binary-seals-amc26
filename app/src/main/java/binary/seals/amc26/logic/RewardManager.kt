package binary.seals.amc26.logic

import binary.seals.amc26.data.EventRepository
import binary.seals.amc26.data.RewardRepository
import binary.seals.amc26.model.AchievementProgress
import binary.seals.amc26.model.AchievementRule
import binary.seals.amc26.model.Item
import binary.seals.amc26.model.PassportProgress
import binary.seals.amc26.model.Stamp

/** Everything rewards-related for one set of stamps, computed in one pass. */
data class RewardSnapshot(
    val passports: List<PassportProgress>,
    val achievements: List<AchievementProgress>,
    val allItems: List<Item>,
    /** Reward items of unlocked achievements, without duplicates, in item-list order. */
    val unlockedItems: List<Item>,
)

/**
 * Turns stamps into passport progress, achievement progress and unlocked items. Stores nothing.
 *
 * Rules:
 * - Only stamps of events that still exist count, for every rule type and every passport.
 * - One stamp counts for every passport that contains its place.
 * - Reward ids not found in the item list, and passport event ids not found in the events, are skipped.
 */
class RewardManager(
    private val rewardRepository: RewardRepository,
    private val eventRepository: EventRepository,
) {
    /** Reads each repository once and computes passports, achievements and unlocked items together. */
    suspend fun evaluate(stamps: List<Stamp>): RewardSnapshot {
        val eventsById = eventRepository.getEvents().associateBy { it.id }
        val items = rewardRepository.getItems()
        val itemsById = items.associateBy { it.id }

        val visited = stamps.mapNotNull { eventsById[it.eventId] }.distinctBy { it.id }
        val visitedIds = visited.mapTo(HashSet()) { it.id }

        val passports = rewardRepository.getPassports().map { passport ->
            val passportEventIds = passport.eventIds.toSet()
            PassportProgress(
                passport = passport,
                events = passport.eventIds.mapNotNull { eventsById[it] },
                visitedEventIds = visitedIds.filterTo(HashSet()) { it in passportEventIds },
            )
        }
        val passportsById = passports.associateBy { it.passport.id }

        val achievements = rewardRepository.getAchievements().map { achievement ->
            val rewards = achievement.rewardItemIds.mapNotNull { itemsById[it] }
            when (val rule = achievement.rule) {
                is AchievementRule.VisitCount ->
                    AchievementProgress(achievement, current = visited.size, rewards = rewards)
                is AchievementRule.VisitTypeCount ->
                    AchievementProgress(achievement, current = visited.count { it.type == rule.type }, rewards = rewards)
                is AchievementRule.CompletePassport -> {
                    val passport = passportsById[rule.passportId]
                    if (passport == null || passport.total == 0) {
                        // Unknown or empty passport: shown as 0 / 1, never unlocks
                        AchievementProgress(achievement, current = 0, rewards = rewards, target = 1)
                    } else {
                        AchievementProgress(achievement, current = passport.visitedCount, rewards = rewards, target = passport.total)
                    }
                }
                is AchievementRule.VisitEvent ->
                    AchievementProgress(achievement, current = if (rule.eventId in visitedIds) 1 else 0, rewards = rewards)
            }
        }

        val unlockedIds = achievements.filter { it.isUnlocked }.flatMapTo(HashSet()) { it.achievement.rewardItemIds }
        return RewardSnapshot(
            passports = passports,
            achievements = achievements,
            allItems = items,
            unlockedItems = items.filter { it.id in unlockedIds },
        )
    }

    suspend fun getAllItems(): List<Item> = rewardRepository.getItems()

    /** One entry per passport, in repository order. */
    suspend fun getPassportProgress(stamps: List<Stamp>): List<PassportProgress> = evaluate(stamps).passports

    /** One entry per achievement, in repository order, with its reward items filled in. */
    suspend fun getProgress(stamps: List<Stamp>): List<AchievementProgress> = evaluate(stamps).achievements

    /** Reward items of unlocked achievements, without duplicates, in item-list order. */
    suspend fun getUnlockedItems(stamps: List<Stamp>): List<Item> = evaluate(stamps).unlockedItems
}
