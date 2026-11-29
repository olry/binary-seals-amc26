package binary.seals.amc26.data

import android.content.Context
import android.util.AtomicFile
import binary.seals.amc26.model.Swipe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Iteration 2: swipes are kept in a JSON file in internal storage, so they survive app restarts.
 * Stamps and avatar go to [inMemory] (in the app: [FilePassportRepository], saved in passport.json).
 */
class FileLocalRepository(
    context: Context,
    inMemory: LocalRepository = InMemoryLocalRepository(),
) : LocalRepository by inMemory {
    private val file = AtomicFile(File(context.filesDir, FILE_NAME))
    private val mutex = Mutex()
    private var cache: List<Swipe>? = null

    override suspend fun saveSwipe(swipe: Swipe) = mutex.withLock {
        // Re-swiping the same event replaces the old choice
        write(load().filterNot { it.userId == swipe.userId && it.eventId == swipe.eventId } + swipe)
    }

    override suspend fun removeSwipe(userId: Int, eventId: String) = mutex.withLock {
        write(load().filterNot { it.userId == userId && it.eventId == eventId })
    }

    /** Call with [mutex] held. */
    private suspend fun write(updated: List<Swipe>) {
        withContext(Dispatchers.IO) {
            val out = file.startWrite()
            try {
                out.write(SwipeJson.serialize(updated).toByteArray())
                file.finishWrite(out)
            } catch (e: Exception) {
                file.failWrite(out)
                throw e
            }
        }
        cache = updated
    }

    override suspend fun getSwipes(): List<Swipe> = mutex.withLock { load() }

    /** Call with [mutex] held. */
    private suspend fun load(): List<Swipe> = cache ?: withContext(Dispatchers.IO) {
        if (file.baseFile.exists()) SwipeJson.parse(String(file.readFully())) else emptyList()
    }.also { cache = it }

    private companion object {
        const val FILE_NAME = "swipes.json"
    }
}
