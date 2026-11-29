package binary.seals.amc26.data

import binary.seals.amc26.model.Avatar
import binary.seals.amc26.model.Stamp
import binary.seals.amc26.model.Swipe
import kotlinx.coroutines.flow.Flow

/** What the user did on this phone. The observe functions emit the current value, then every change. */
interface LocalRepository {
    suspend fun saveSwipe(swipe: Swipe)
    /** Forgets [userId]'s choice on [eventId], as if never swiped (undo). */
    suspend fun removeSwipe(userId: Int, eventId: String)
    suspend fun getSwipes(): List<Swipe>

    suspend fun saveStamp(stamp: Stamp)
    suspend fun clearStamps()
    suspend fun getStamps(): List<Stamp>
    fun observeStamps(): Flow<List<Stamp>>

    suspend fun saveAvatar(avatar: Avatar)
    suspend fun getAvatar(): Avatar?
    fun observeAvatar(): Flow<Avatar?>
}
