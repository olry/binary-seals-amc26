package binary.seals.amc26.ui.passport

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * Beethoven's Fifth, as a buzz: three quick notes and a long one, then the same answered a little softer.
 * Timings alternate pause / vibration, in milliseconds; amplitudes are 0-255 (0 = still).
 */
private val TIMINGS = longArrayOf(0, 90, 70, 90, 70, 90, 70, 520, 280, 90, 70, 90, 70, 90, 70, 640)
private val AMPLITUDES = intArrayOf(0, 200, 0, 200, 0, 200, 0, 255, 0, 150, 0, 150, 0, 150, 0, 210)

/** The "symphony" vibration for a new badge. Does nothing on a device without a vibrator. */
fun Context.vibrateSymphony() {
    val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        getSystemService(Vibrator::class.java)
    }
    if (vibrator == null || !vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        // Phones that can't vary the strength still get the rhythm
        val effect = if (vibrator.hasAmplitudeControl()) {
            VibrationEffect.createWaveform(TIMINGS, AMPLITUDES, -1)
        } else {
            VibrationEffect.createWaveform(TIMINGS, -1)
        }
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION")
        vibrator.vibrate(TIMINGS, -1)
    }
}
