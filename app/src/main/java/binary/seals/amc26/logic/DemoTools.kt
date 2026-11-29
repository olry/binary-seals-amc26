package binary.seals.amc26.logic

import binary.seals.amc26.data.LocalRepository
import binary.seals.amc26.model.Event

/**
 * Debug-only helpers so a live demo never depends on luck. Not created in release builds (see AppContainer).
 */
class DemoTools(
    private val stampManager: StampManager,
    private val rewardManager: RewardManager,
    private val localRepository: LocalRepository,
) {
    /** Empties the passport and dresses the avatar back as a new player. */
    suspend fun reset() {
        localRepository.clearStamps()
        localRepository.saveAvatar(NEW_PLAYER)
    }

    /**
     * Stamps every place of [passportId] except one, so a single scan completes it.
     * Returns the place left to scan, or null if the passport is unknown, empty or already complete.
     */
    suspend fun almostComplete(passportId: String): Event? {
        val passport = rewardManager.evaluate(stampManager.getStamps()).passports
            .find { it.passport.id == passportId } ?: return null
        val missing = passport.events.filter { it.id !in passport.visitedEventIds }
        if (missing.isEmpty()) return null
        missing.dropLast(1).forEach { stampManager.stamp(it.id) }
        return missing.last()
    }
}
