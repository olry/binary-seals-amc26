package binary.seals.amc26.model

sealed interface AchievementRule {
    /** Visit [count] places of any type. */
    data class VisitCount(val count: Int) : AchievementRule

    /** Visit [count] places of [type], e.g. 5 restaurants. */
    data class VisitTypeCount(val type: EventType, val count: Int) : AchievementRule

    /** Visit every place of passport [passportId]. An unknown passport can never be completed. */
    data class CompletePassport(val passportId: String) : AchievementRule

    /** Visit the event [eventId], e.g. a face won at one event. An unknown event can never be visited. */
    data class VisitEvent(val eventId: String) : AchievementRule
}

data class Achievement(
    val id: String,
    val title: String,
    val rule: AchievementRule,
    val rewardItemIds: List<String>,
)

/**
 * How far the user is on one [achievement].
 * [current] is not capped: use [fraction] for progress bars.
 */
data class AchievementProgress(
    val achievement: Achievement,
    val current: Int,
    val rewards: List<Item> = emptyList(),
    /** Count rules carry their target; for CompletePassport it is the passport's size (set by RewardManager). */
    val target: Int = defaultTarget(achievement.rule),
) {

    val isUnlocked: Boolean get() = current >= target

    /** 0.0..1.0, capped at 1.0. */
    val fraction: Float get() = if (target <= 0) 1f else (current.toFloat() / target).coerceIn(0f, 1f)
}

private fun defaultTarget(rule: AchievementRule): Int = when (rule) {
    is AchievementRule.VisitCount -> rule.count
    is AchievementRule.VisitTypeCount -> rule.count
    is AchievementRule.CompletePassport -> 1
    is AchievementRule.VisitEvent -> 1
}
