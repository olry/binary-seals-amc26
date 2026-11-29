package binary.seals.amc26.ui.passport

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import dev.piotrprus.particleemitter.CanvasEmitterConfig
import dev.piotrprus.particleemitter.ParticleShape

/** How long a burst emits; particles then finish their arcs for up to 2.6 s. */
const val EMIT_MILLIS = 500L

/** Confetti emitter config bursting from [center] (in the emitter's own coordinates). */
@Composable
fun rememberConfettiConfig(center: DpOffset): CanvasEmitterConfig {
    val density = LocalDensity.current.density
    return remember(center, density) {
        // Path particles are drawn in raw pixels, so build them from dp by hand
        val strip = ParticleShape.PathShape(rectPath(widthPx = 6 * density, heightPx = 12 * density))
        CanvasEmitterConfig(
            particlePerSecond = 400,
            emitterCenter = center,
            startRegionShape = CanvasEmitterConfig.Shape.POINT,
            startRegionSize = DpSize.Zero,
            particleShapes = listOf(strip, ParticleShape.Circle),
            lifespanRange = 1800..2600,
            fadeOutTime = 400..800,
            scaleTime = 200..300,
            colors = listOf(Color(0xFFE91E63), Color(0xFFFFC107), Color(0xFF03A9F4), Color(0xFF8BC34A), Color(0xFF9C27B0)),
            particleSizes = listOf(DpSize(6.dp, 6.dp), DpSize(8.dp, 8.dp)),
            spread = -50..50,
            initialForce = 350..650,
            rotationRange = -720..720,
            startScaleRange = 1..1,
            targetScaleRange = 1..1,
            gravityStrength = 700f,
        )
    }
}

private fun rectPath(widthPx: Float, heightPx: Float) = Path().apply {
    moveTo(0f, 0f)
    lineTo(widthPx, 0f)
    lineTo(widthPx, heightPx)
    lineTo(0f, heightPx)
    close()
}
