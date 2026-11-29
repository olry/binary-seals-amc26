package binary.seals.amc26.fakes

import binary.seals.amc26.data.InMemoryLocalRepository
import binary.seals.amc26.data.LocalRepository
import binary.seals.amc26.model.Avatar
import binary.seals.amc26.model.Stamp
import binary.seals.amc26.model.Swipe
import kotlinx.coroutines.runBlocking

/**
 * Test helper: the real [InMemoryLocalRepository] (no duplicated logic), plus plain properties for tests:
 * - read what was saved: `local.swipes`, `local.stamps`, `local.avatar`
 * - add data mid-test: `local.swipes += swipe`, `local.stamps += stamp`, `local.avatar = avatar`
 *   (these go through the real save functions, so observers are notified)
 */
class FakeLocalRepository private constructor(
    private val real: InMemoryLocalRepository,
) : LocalRepository by real {
    constructor(
        initialSwipes: List<Swipe> = emptyList(),
        initialStamps: List<Stamp> = emptyList(),
        avatar: Avatar? = null,
    ) : this(InMemoryLocalRepository(initialSwipes, initialStamps, avatar))

    val swipes: MutableList<Swipe> = RepositoryList({ real.getSwipes() }, { real.saveSwipe(it) })
    val stamps: MutableList<Stamp> = RepositoryList({ real.getStamps() }, { real.saveStamp(it) })

    var avatar: Avatar?
        get() = runBlocking { real.getAvatar() }
        set(value) = runBlocking { real.saveAvatar(value ?: Avatar()) }

    /** A list view of the repository: reads are live, appends call save. Removing or replacing isn't supported. */
    private class RepositoryList<T>(
        private val read: suspend () -> List<T>,
        private val append: suspend (T) -> Unit,
    ) : AbstractMutableList<T>() {
        override val size: Int get() = runBlocking { read().size }
        override fun get(index: Int): T = runBlocking { read()[index] }

        override fun add(index: Int, element: T) {
            require(index == size) { "Only appending is supported" }
            runBlocking { append(element) }
        }

        override fun removeAt(index: Int): T = throw UnsupportedOperationException("Repositories can't remove")
        override fun set(index: Int, element: T): T = throw UnsupportedOperationException("Repositories can't replace")
    }
}
