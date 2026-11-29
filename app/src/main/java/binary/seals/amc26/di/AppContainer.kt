package binary.seals.amc26.di

import android.content.Context
import android.content.pm.ApplicationInfo
import binary.seals.amc26.data.EventRepository
import binary.seals.amc26.data.FileLocalRepository
import binary.seals.amc26.data.FilePassportRepository
import binary.seals.amc26.data.JsonEventRepository
import binary.seals.amc26.data.JsonRewardRepository
import binary.seals.amc26.data.LocalRepository
import binary.seals.amc26.data.RewardRepository
import binary.seals.amc26.logic.AvatarManager
import binary.seals.amc26.logic.DemoTools
import binary.seals.amc26.logic.RewardManager
import binary.seals.amc26.logic.StampManager
import binary.seals.amc26.logic.SwipeManager

/**
 * Builds the app's objects once. Swap an implementation here (e.g. JSON -> backend) without touching the UI.
 *
 * Threading rule: repositories switch to Dispatchers.IO themselves; managers and ViewModels never switch dispatchers.
 */
class AppContainer(context: Context) {
    private val eventRepository: EventRepository = JsonEventRepository(context)
    private val rewardRepository: RewardRepository = JsonRewardRepository(context)
    // Swipes in swipes.json (FileLocalRepository), stamps + avatar in passport.json (FilePassportRepository)
    private val localRepository: LocalRepository =
        FileLocalRepository(context, inMemory = FilePassportRepository(context.filesDir))

    val swipeManager = SwipeManager(eventRepository, localRepository)
    val stampManager = StampManager(eventRepository, localRepository)
    val rewardManager = RewardManager(rewardRepository, eventRepository)
    val avatarManager = AvatarManager(localRepository, rewardManager)

    /** Demo helpers, only in debuggable builds; null in release. */
    val demoTools: DemoTools? =
        if ((context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0) {
            DemoTools(stampManager, rewardManager, localRepository)
        } else {
            null
        }

    /** Loads every data file in the background so the first screen opens with data ready. */
    suspend fun warmUp() {
        eventRepository.getEvents()
        rewardRepository.getItems()
        rewardRepository.getAchievements()
        rewardRepository.getPassports()
        localRepository.getStamps()
        localRepository.getSwipes()
    }
}
