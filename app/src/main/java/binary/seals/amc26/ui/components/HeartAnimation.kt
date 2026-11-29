package binary.seals.amc26.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import binary.seals.amc26.R
import binary.seals.amc26.ui.theme.HeartRed
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Big red heart overlay shown on the card while dragging right (J'aime / Like).
 * Matches the Figma design spec: big #E00000 heart overlay scaled with swipe progress.
 */
@Composable
fun CardDragHeartIndicator(
    progress: Float,
    modifier: Modifier = Modifier
) {
    if (progress <= 0f) return
    val alphaVal = progress.coerceIn(0f, 1f)
    val scaleVal = 0.4f + 0.6f * progress.coerceIn(0f, 1f)

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = ImageVector.vectorResource(R.drawable.ic_heart),
            contentDescription = "J'aime",
            tint = HeartRed,
            modifier = Modifier
                .size(220.dp)
                .scale(scaleVal)
                .alpha(alphaVal * 0.9f)
        )
    }
}

private data class ParticleData(
    val angleRad: Float,
    val distance: Float,
    val sizeDp: Float
)

/**
 * Burst heart animation overlay triggered every time an item is liked.
 * Displays a large #E00000 heart (as specified in Figma: 260px x 232px)
 * popping with spring dynamics, upward movement, particle hearts, and smooth fade.
 */
@Composable
fun HeartLikeBurstAnimation(
    triggerKey: Long,
    modifier: Modifier = Modifier,
    onAnimationEnd: () -> Unit = {}
) {
    if (triggerKey <= 0L) return

    val scale = remember(triggerKey) { Animatable(0.2f) }
    val alpha = remember(triggerKey) { Animatable(1f) }
    val translateY = remember(triggerKey) { Animatable(0f) }
    val particlesProgress = remember(triggerKey) { Animatable(0f) }

    val particles = remember(triggerKey) {
        listOf(
            ParticleData(0f, 140f, 28f),
            ParticleData(0.78f, 160f, 22f),
            ParticleData(1.57f, 170f, 32f),
            ParticleData(2.35f, 150f, 26f),
            ParticleData(3.14f, 160f, 30f),
            ParticleData(3.92f, 130f, 24f),
            ParticleData(4.71f, 180f, 28f),
            ParticleData(5.49f, 140f, 26f)
        )
    }

    LaunchedEffect(triggerKey) {
        coroutineScope {
            launch {
                scale.animateTo(
                    targetValue = 1.25f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
                scale.animateTo(
                    targetValue = 1.0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessLow
                    )
                )
            }
            launch {
                translateY.animateTo(
                    targetValue = -70f,
                    animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing)
                )
            }
            launch {
                particlesProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing)
                )
            }
            launch {
                alpha.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 400, delayMillis = 300, easing = LinearEasing)
                )
            }
        }
        onAnimationEnd()
    }

    if (alpha.value > 0f) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            // Burst particle mini hearts
            particles.forEach { particle ->
                val dist = particle.distance * particlesProgress.value
                val pX = (cos(particle.angleRad) * dist).roundToInt()
                val pY = (sin(particle.angleRad) * dist).roundToInt()
                val pAlpha = (1f - particlesProgress.value) * alpha.value

                Icon(
                    imageVector = Icons.Filled.Favorite,
                    contentDescription = null,
                    tint = HeartRed.copy(alpha = 0.85f),
                    modifier = Modifier
                        .offset { IntOffset(pX, pY) }
                        .size(particle.sizeDp.dp)
                        .scale(particlesProgress.value)
                        .alpha(pAlpha)
                )
            }

            // Main Large Heart Icon (#E00000, ~240dp - 260dp matching Figma spec)
            Icon(
                imageVector = ImageVector.vectorResource(R.drawable.ic_heart),
                contentDescription = "Heart Like Animation",
                tint = HeartRed,
                modifier = Modifier
                    .offset { IntOffset(0, translateY.value.roundToInt()) }
                    .size(240.dp)
                    .scale(scale.value)
                    .alpha(alpha.value)
            )
        }
    }
}
