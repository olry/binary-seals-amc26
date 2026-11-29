package binary.seals.amc26.perf

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import binary.seals.amc26.data.InMemoryLocalRepository
import binary.seals.amc26.data.JsonEventRepository
import binary.seals.amc26.data.JsonRewardRepository
import binary.seals.amc26.logic.AvatarManager
import binary.seals.amc26.logic.RewardManager
import binary.seals.amc26.logic.StampManager
import binary.seals.amc26.ui.avatar.AvatarViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Measures the avatar/passport state on a real device: real JSON repositories, real ViewModel, real main thread.
 * Data comes from androidTest/assets (200 places, 40 items, 30 achievements, 15 passports).
 * Results are logged with tag PassportPerf. Run: ./gradlew connectedDebugAndroidTest
 */
@RunWith(AndroidJUnit4::class)
class PassportPerfTest {
    private val testAssets = InstrumentationRegistry.getInstrumentation().context

    private class Setup(val events: JsonEventRepository, val rewards: JsonRewardRepository) {
        fun viewModel(): AvatarViewModel {
            val local = InMemoryLocalRepository()
            val rewardManager = RewardManager(rewards, events)
            return AvatarViewModel(StampManager(events, local), rewardManager, AvatarManager(local, rewardManager))
        }
    }

    private fun freshSetup() = Setup(JsonEventRepository(testAssets), JsonRewardRepository(testAssets))

    /** Creates the ViewModel on the main thread (like a real screen) and waits for its first state. Returns ms. */
    private fun timeFirstLoad(setup: Setup): Pair<Double, AvatarViewModel> = runBlocking {
        lateinit var vm: AvatarViewModel
        val start = SystemClock.elapsedRealtimeNanos()
        InstrumentationRegistry.getInstrumentation().runOnMainSync { vm = setup.viewModel() }
        withTimeout(10_000) { vm.state.first { !it.isLoading } }
        (SystemClock.elapsedRealtimeNanos() - start) / 1e6 to vm
    }

    /** Stamps [count] places one by one from the main thread; returns the ms until each shows in the state. */
    private fun timeUpdates(vm: AvatarViewModel, count: Int): List<Double> = runBlocking {
        (1..count).map {
            val expected = vm.state.value.visits.size + 1
            val start = SystemClock.elapsedRealtimeNanos()
            InstrumentationRegistry.getInstrumentation().runOnMainSync { vm.onSimulateVisit() }
            withTimeout(10_000) { vm.state.first { s -> s.visits.size == expected } }
            (SystemClock.elapsedRealtimeNanos() - start) / 1e6
        }
    }

    /** Keeps the main thread busy 8 ms out of every 16 ms, like a screen drawing heavy frames. */
    private fun <T> withBusyMainThread(block: () -> T): T {
        val handler = Handler(Looper.getMainLooper())
        var running = true
        val frame = object : Runnable {
            override fun run() {
                if (!running) return
                val end = SystemClock.elapsedRealtime() + 8
                while (SystemClock.elapsedRealtime() < end) { /* busy, like drawing */ }
                handler.postDelayed(this, 8)
            }
        }
        handler.post(frame)
        try {
            return block()
        } finally {
            running = false
        }
    }

    private fun List<Double>.median() = sorted()[size / 2]
    private fun List<Double>.p95() = sorted()[(size * 95 / 100).coerceAtMost(size - 1)]
    private fun Double.ms() = "%.2f ms".format(this)

    @Test
    fun measure() {
        // Warm up the code paths (JIT, class loading) on a throwaway setup so we measure steady state.
        timeFirstLoad(freshSetup()).second.also { timeUpdates(it, 10) }

        val cold = (1..5).map { timeFirstLoad(freshSetup()).first }

        val warmSetup = freshSetup()
        timeFirstLoad(warmSetup)
        val warm = (1..5).map { timeFirstLoad(warmSetup).first }

        val idle = timeUpdates(timeFirstLoad(freshSetup()).second, 60)
        val busy = withBusyMainThread { timeUpdates(timeFirstLoad(freshSetup()).second, 60) }

        val report = """
            first open, files not loaded yet : median ${cold.median().ms()}
            first open, files already loaded : median ${warm.median().ms()}
            stamp -> state, idle main thread : median ${idle.median().ms()}, p95 ${idle.p95().ms()}
            stamp -> state, busy main thread : median ${busy.median().ms()}, p95 ${busy.p95().ms()}
        """.trimIndent()
        report.lines().forEach { Log.i(TAG, it) }
        InstrumentationRegistry.getInstrumentation().sendStatus(0, android.os.Bundle().apply { putString("stream", report + "\n") })
    }

    private companion object {
        const val TAG = "PassportPerf"
    }
}
