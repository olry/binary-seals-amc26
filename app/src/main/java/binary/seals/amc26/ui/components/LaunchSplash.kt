package binary.seals.amc26.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import binary.seals.amc26.R
import binary.seals.amc26.ui.passport.DancingMascot
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlin.math.sqrt

/** A beat after the hop, before the app opens up. */
private const val HOLD_MILLIS = 200L
private const val REVEAL_MILLIS = 550

/**
 * The launch screen: the season theme's [color] with the app name in cursive, tilted a little to the left, and the
 * selected [animal] hopping once below it. It waits for the saved avatar ([ready]) so the color and animal don't flash
 * from the defaults, lets the hop finish, then opens onto the app in a circle growing from the center: [onLeaving] as
 * the circle starts, [onFinished] once the screen is gone.
 */
@Composable
fun LaunchSplash(
    color: Color,
    animal: String,
    ready: Boolean,
    onLeaving: () -> Unit,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val background by animateColorAsState(if (ready) color else Color.White, tween(250), label = "splashBackground")
    val title = remember { Animatable(0f) }
    // 0 = covering the app, 1 = the circle has opened past the corners
    val reveal = remember { Animatable(0f) }
    var danced by remember { mutableStateOf(false) }
    val leaving by rememberUpdatedState(onLeaving)
    val finished by rememberUpdatedState(onFinished)
    LaunchedEffect(ready) {
        if (!ready) return@LaunchedEffect
        title.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessLow))
        snapshotFlow { danced }.first { it }
        delay(HOLD_MILLIS)
        leaving()
        reveal.animateTo(1f, tween(REVEAL_MILLIS, easing = FastOutSlowInEasing))
        finished()
    }

    Box(
        modifier
            .fillMaxSize()
            // Offscreen, so the circle cut out of the screen shows the app underneath
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                if (reveal.value > 0f) {
                    val corner = sqrt(size.width * size.width + size.height * size.height) / 2
                    drawCircle(Color.Black, radius = corner * reveal.value, blendMode = BlendMode.Clear)
                }
            }
            .background(background)
            // Keeps taps from reaching the app underneath
            .clickable(remember { MutableInteractionSource() }, indication = null) {},
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = stringResource(R.string.app_name),
                style = TitleStyle,
                modifier = Modifier.graphicsLayer {
                    rotationZ = -6f
                    alpha = title.value.coerceIn(0f, 1f)
                    scaleX = 0.8f + 0.2f * title.value
                    scaleY = 0.8f + 0.2f * title.value
                },
            )
            // Starts once the saved avatar is in, so it's the user's animal that dances
            if (ready) DancingMascot(animal, onFinished = { danced = true }, modifier = Modifier.padding(top = 24.dp).width(160.dp), hopOnly = true)
        }
    }
}

/** The system's cursive face (Dancing Script on Android), so no font file is bundled. */
private val TitleStyle = TextStyle(fontFamily = FontFamily.Cursive, fontWeight = FontWeight.Bold, fontSize = 56.sp, lineHeight = 64.sp, color = Color.White)
