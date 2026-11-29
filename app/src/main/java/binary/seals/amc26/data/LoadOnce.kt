package binary.seals.amc26.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.coroutines.CoroutineContext

/**
 * Loads a value once on [ioContext], then serves it from memory with no thread switch.
 * Concurrent first callers wait for the same load. If loading throws, the next call tries again.
 */
class LoadOnce<T : Any>(
    private val ioContext: CoroutineContext = Dispatchers.IO,
    private val load: () -> T,
) {
    @Volatile
    private var value: T? = null
    private val mutex = Mutex()

    suspend fun get(): T = value ?: mutex.withLock {
        value ?: withContext(ioContext) { load() }.also { value = it }
    }
}
