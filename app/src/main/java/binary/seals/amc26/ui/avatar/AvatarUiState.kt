package binary.seals.amc26.ui.avatar

import binary.seals.amc26.model.AchievementProgress
import binary.seals.amc26.model.Avatar
import binary.seals.amc26.model.Event
import binary.seals.amc26.model.Item
import binary.seals.amc26.model.PassportProgress
import binary.seals.amc26.model.Visit

data class AvatarUiState(
    val isLoading: Boolean = true,
    val avatar: Avatar = Avatar(),
    val items: List<ItemState> = emptyList(),
    val achievements: List<AchievementProgress> = emptyList(),
    val visits: List<Visit> = emptyList(),
    /** Every event, to say where locked items are won. */
    val events: List<Event> = emptyList(),
    /** Every passport with its places and which ones are stamped. */
    val passports: List<PassportProgress> = emptyList(),
    /**
     * Achievements completed since the celebration was last shown. Show it, then call onCelebrationShown.
     * Each entry is a snapshot from the moment it completed: read live progress from [achievements].
     */
    val newlyCompleted: List<AchievementProgress> = emptyList(),
    /** Items unlocked since the celebration was last shown. Cleared with newlyCompleted. */
    val newlyUnlocked: List<Item> = emptyList(),
    /** Passports completed since the celebration was last shown. Cleared with newlyCompleted. */
    val newlyCompletedPassports: List<PassportProgress> = emptyList(),
    /** One-off feedback. Show it, then call onMessageShown. */
    val message: AvatarMessage? = null,
) {
    val hasCelebration: Boolean
        get() = newlyCompleted.isNotEmpty() || newlyUnlocked.isNotEmpty() || newlyCompletedPassports.isNotEmpty()
}
