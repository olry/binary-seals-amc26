package binary.seals.amc26.data

import binary.seals.amc26.model.Avatar
import binary.seals.amc26.model.Stamp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONException
import java.io.File
import java.io.IOException
import kotlin.coroutines.CoroutineContext

/**
 * Stamps and avatar saved in `passport.json` in [dir], so the passport survives app restarts.
 *
 * - The file is read once, off the main thread; after that reads come from memory.
 * - Saves update memory first (observers see the change at once), then write the file:
 *   to a temp file, then renamed over the old one, so a crash mid-write never leaves a half-written file.
 * - A corrupt file is treated as empty; it is replaced on the next save.
 * - Swipes are not handled here (see [FileLocalRepository]); they stay in memory if this is used alone.
 */
class FilePassportRepository(
    private val dir: File,
    private val ioContext: CoroutineContext = Dispatchers.IO,
) : LocalRepository by InMemoryLocalRepository() {
    private val file = File(dir, FILE_NAME)
    private val stamps = MutableStateFlow<List<Stamp>>(emptyList())
    private val avatar = MutableStateFlow<Avatar?>(null)
    private val writeLock = Mutex()

    private val loaded = LoadOnce(ioContext) {
        val saved = read()
        stamps.value = saved.stamps
        avatar.value = saved.avatar
    }

    override suspend fun getStamps(): List<Stamp> = loaded.get().let { stamps.value }
    override fun observeStamps(): Flow<List<Stamp>> = flow {
        loaded.get()
        emitAll(stamps)
    }

    override suspend fun saveStamp(stamp: Stamp) = save { stamps.update { it + stamp } }
    override suspend fun clearStamps() = save { stamps.value = emptyList() }

    override suspend fun getAvatar(): Avatar? = loaded.get().let { avatar.value }
    override fun observeAvatar(): Flow<Avatar?> = flow {
        loaded.get()
        emitAll(avatar)
    }

    override suspend fun saveAvatar(avatar: Avatar) = save { this.avatar.value = avatar }

    private suspend fun save(change: () -> Unit) {
        loaded.get()
        writeLock.withLock {
            change()
            val json = PassportJson.serialize(PassportFile(stamps.value, avatar.value))
            withContext(ioContext) { write(json) }
        }
    }

    private fun read(): PassportFile {
        if (!file.exists()) return PassportFile()
        return try {
            PassportJson.parse(file.readText())
        } catch (e: JSONException) {
            PassportFile()
        }
    }

    private fun write(json: String) {
        dir.mkdirs()
        val temp = File(dir, "$FILE_NAME.tmp")
        temp.writeText(json)
        if (!temp.renameTo(file)) throw IOException("Could not save $file")
    }

    private companion object {
        const val FILE_NAME = "passport.json"
    }
}
