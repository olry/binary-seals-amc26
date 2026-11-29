package binary.seals.amc26.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import binary.seals.amc26.R
import binary.seals.amc26.model.Avatar
import binary.seals.amc26.ui.avatar.AvatarMascot
import binary.seals.amc26.ui.theme.InstrumentSans
import binary.seals.amc26.ui.theme.LocalSeasonColors
import binary.seals.amc26.ui.theme.Orange
import binary.seals.amc26.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Friendly, animated empty state shared by the screens: the user's [avatar] floating in an orange halo with twinkling
 * sparkles, a title, a message and one action in the season theme's color. Elements spring in, staggered.
 */
@Composable
fun AnimatedEmptyState(
    avatar: Avatar,
    title: String,
    message: String,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Entrance: each element springs in, staggered
    val appear = remember { List(4) { Animatable(0f) } }
    LaunchedEffect(Unit) {
        appear.forEachIndexed { i, a ->
            launch {
                delay(i * 90L)
                a.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessLow))
            }
        }
    }
    fun Modifier.entrance(i: Int) = graphicsLayer {
        val t = appear[i].value
        alpha = t.coerceIn(0f, 1f)
        translationY = (1f - t) * 40.dp.toPx()
        val scale = 0.9f + 0.1f * t
        scaleX = scale
        scaleY = scale
    }

    // Idle life: the avatar floats and sways, the halo breathes, the sparkles twinkle
    val idle = rememberInfiniteTransition(label = "emptyState")
    val float by idle.animateFloat(0f, 1f, infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "float")
    val halo by idle.animateFloat(0f, 1f, infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Restart), label = "halo")
    val twinkle by idle.animateFloat(0f, 1f, infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart), label = "twinkle")

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        val accent = LocalSeasonColors.current.secondary
        Box(modifier = Modifier.size(160.dp).entrance(0), contentAlignment = Alignment.Center) {
            // breathing ring
            Box(
                modifier = Modifier
                    .size(112.dp)
                    .graphicsLayer {
                        val s = 1f + 0.35f * halo
                        scaleX = s
                        scaleY = s
                        alpha = 0.5f * (1f - halo)
                    }
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.25f))
            )
            // halo
            Box(
                modifier = Modifier
                    .size(112.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.12f))
            )
            AvatarMascot(
                animal = avatar.animal,
                avatar = avatar,
                modifier = Modifier
                    .size(120.dp)
                    .graphicsLayer {
                        translationY = -6.dp.toPx() * float
                        rotationZ = -6f + 12f * float
                    }
            )
            // three sparkles around the halo, twinkling one after the other
            listOf(Triple(-58, -44, 0f), Triple(60, -30, 0.33f), Triple(-44, 54, 0.66f)).forEach { (dx, dy, phase) ->
                Icon(
                    painter = painterResource(R.drawable.ic_lucide_sparkles),
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier
                        .offset(dx.dp, dy.dp)
                        .size(18.dp)
                        .graphicsLayer {
                            val t = (twinkle + phase) % 1f
                            val v = if (t < 0.5f) t * 2f else (1f - t) * 2f
                            alpha = 0.25f + 0.75f * v
                            scaleX = 0.7f + 0.4f * v
                            scaleY = 0.7f + 0.4f * v
                        }
                )
            }
        }

        Text(
            text = title,
            style = TitleStyle,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp).entrance(1)
        )
        Text(
            text = message,
            style = BodyStyle,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp).entrance(2)
        )
        Surface(
            shape = CircleShape,
            color = LocalSeasonColors.current.secondary,
            modifier = Modifier
                .padding(top = 24.dp)
                .entrance(3)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onAction)
        ) {
            Text(
                text = actionLabel,
                style = ActionStyle,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
            )
        }
    }
}

/** Figma Titre 1. */
private val TitleStyle = TextStyle(fontFamily = InstrumentSans, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 24.sp, color = Color.Black)

/** Figma Corps 3. */
private val BodyStyle = TextStyle(fontFamily = InstrumentSans, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 17.sp, color = TextSecondary)

/** Figma Titre 4, white on the action's color. */
private val ActionStyle = TextStyle(fontFamily = InstrumentSans, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 17.sp, color = Color.White)
