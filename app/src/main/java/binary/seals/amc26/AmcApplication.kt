package binary.seals.amc26

import android.app.Application
import android.util.Log
import binary.seals.amc26.di.AppContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AmcApplication : Application() {
    lateinit var container: AppContainer
        private set

    /** Lives as long as the app; for background work that isn't tied to a screen. */
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        appScope.launch {
            // A failure here isn't fatal: the screens load again and report it themselves.
            try {
                container.warmUp()
            } catch (e: Exception) {
                Log.w("AmcApplication", "Warm-up failed", e)
            }
        }
    }
}
