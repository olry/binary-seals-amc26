package binary.seals.amc26.data

import binary.seals.amc26.model.Avatar
import binary.seals.amc26.model.Stamp
import binary.seals.amc26.model.Swipe
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Iteration 1: everything lives in memory, lost on app restart. Initial values are for tests. */
class InMemoryLocalRepository(
    initialSwipes: List<Swipe> = emptyList(),
    initialStamps: List<Stamp> = emptyList(),
    initialAvatar: Avatar? = null,
) : LocalRepository {
    private val swipes = MutableStateFlow(initialSwipes)
    private val stamps = MutableStateFlow(initialStamps)
    private val avatar = MutableStateFlow(initialAvatar)

    // Re-swiping the same event replaces the old choice, like FileLocalRepository
    override suspend fun saveSwipe(swipe: Swipe) = swipes.update { list ->
        list.filterNot { it.userId == swipe.userId && it.eventId == swipe.eventId } + swipe
    }
    override suspend fun removeSwipe(userId: Int, eventId: String) = swipes.update { list ->
        list.filterNot { it.userId == userId && it.eventId == eventId }
    }

    override suspend fun getSwipes(): List<Swipe> = swipes.value

    override suspend fun saveStamp(stamp: Stamp) = stamps.update { it + stamp }
    override suspend fun clearStamps() {
        stamps.value = emptyList()
    }
    override suspend fun getStamps(): List<Stamp> = stamps.value
    override fun observeStamps(): Flow<List<Stamp>> = stamps.asStateFlow()

    override suspend fun saveAvatar(avatar: Avatar) {
        this.avatar.value = avatar
    }
    override suspend fun getAvatar(): Avatar? = avatar.value
    override fun observeAvatar(): Flow<Avatar?> = avatar.asStateFlow()
}
