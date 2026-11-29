package binary.seals.amc26.ui.passport

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import binary.seals.amc26.R
import kotlinx.coroutines.delay

/** One animal's drawings for the dance; every animal's frames share the same poses. */
internal class DanceArt(
    @param:DrawableRes val body: Int,
    @param:DrawableRes val armsUp: Int,
    @param:DrawableRes val blink: Int,
    @param:DrawableRes val touched: Int,
    @param:DrawableRes val joy: Int,
)

private val TamiaArt = DanceArt(
    R.drawable.dance_tamia, R.drawable.dance_tamia_bras_leves,
    R.drawable.dance_tamia_cligne, R.drawable.dance_tamia_touche, R.drawable.dance_tamia_joie,
)
private val CastorArt = DanceArt(
    R.drawable.dance_castor, R.drawable.dance_castor_bras_leves,
    R.drawable.dance_castor_cligne, R.drawable.dance_castor_touche, R.drawable.dance_castor_joie,
)
private val OrignalArt = DanceArt(
    R.drawable.dance_orignal, R.drawable.dance_orignal_bras_leves,
    R.drawable.dance_orignal_cligne, R.drawable.dance_orignal_touche, R.drawable.dance_orignal_joie,
)
private val HarfangArt = DanceArt(
    R.drawable.dance_harfang, R.drawable.dance_harfang_bras_leves,
    R.drawable.dance_harfang_cligne, R.drawable.dance_harfang_touche, R.drawable.dance_harfang_joie,
)

/** The selected animal's dance. */
internal fun danceArt(animal: String): DanceArt = when (animal) {
    "Castor" -> CastorArt
    "Orignal" -> OrignalArt
    "Harfang des neiges" -> HarfangArt
    else -> TamiaArt
}

/** Which face goes over the body ("paupieres" / "expression" in the Figma), if any. */
internal enum class Face { BLINK, TOUCHED, JOY }

/**
 * One frame of the Figma "Animal=…, État=…" set, in its 200x240 frame: the body box ("corps") is [size] square at
 * [top], centered, with its arms up or down and an optional [face] over it.
 */
internal class Pose(
    val name: String,
    val size: Float,
    val top: Float,
    val armsUp: Boolean = false,
    val face: Face? = null,
) {
    /** Off the ground: the Figma halves the shadow. */
    val airborne get() = top + size < FRAME_HEIGHT
}

private const val FRAME_WIDTH = 200f
private const val FRAME_HEIGHT = 240f

private val Repos = Pose("Repos", 200f, 40f)
private val Inspire = Pose("Inspire", 204f, 36f)
private val Expire = Pose("Expire", 200f, 40f)
private val Cligne = Pose("Cligne", 200f, 40f, face = Face.BLINK)
private val Touche = Pose("Touché", 212f, 28f, face = Face.TOUCHED)
private val SautPrepa = Pose("Saut-prépa", 192f, 48f, face = Face.JOY)
private val SautHaut = Pose("Saut-haut", 200f, 2f, armsUp = true, face = Face.JOY)
private val Atterrit = Pose("Atterrit", 196f, 44f, armsUp = true, face = Face.JOY)

/**
 * The dance, played once through every frame: a breath and a blink, two hops with arms up, then a happy "oh!".
 * Milliseconds per pose.
 */
internal val MascotDance = listOf(
    Repos to 250L, Inspire to 320L, Expire to 320L, Cligne to 140L, Repos to 200L,
    SautPrepa to 160L, SautHaut to 260L, Atterrit to 160L,
    SautPrepa to 150L, SautHaut to 260L, Atterrit to 180L,
    Touche to 450L,
)

/** Just one hop with arms up, for the launch screen. */
private val MascotHop = listOf(Repos to 250L, SautPrepa to 160L, SautHaut to 300L, Atterrit to 220L)

/** How long the body takes to grow, shrink or jump between two poses. */
private const val MOVE_MILLIS = 140

/**
 * [animal] dancing once through the Figma frames (or a single hop if [hopOnly]), then [onFinished] (it stays on the
 * last pose). Sized by its width; the frame is 200x240 like the Figma.
 */
@Composable
fun DancingMascot(animal: String, onFinished: () -> Unit, modifier: Modifier = Modifier, hopOnly: Boolean = false) {
    val art = danceArt(animal)
    val dance = if (hopOnly) MascotHop else MascotDance
    var pose by remember { mutableStateOf(dance.first().first) }
    val finished by rememberUpdatedState(onFinished)
    LaunchedEffect(Unit) {
        for ((next, millis) in dance) {
            pose = next
            delay(millis)
        }
        finished()
    }
    val move = tween<Float>(MOVE_MILLIS, easing = FastOutSlowInEasing)
    val bodySize by animateFloatAsState(pose.size, move, label = "bodySize")
    val bodyTop by animateFloatAsState(pose.top, move, label = "bodyTop")
    val shadowScale by animateFloatAsState(if (pose.airborne) 0.5f else 1f, move, label = "shadowScale")

    BoxWithConstraints(modifier.aspectRatio(FRAME_WIDTH / FRAME_HEIGHT)) {
        val unit = maxWidth / FRAME_WIDTH
        // ombre: 92x12 at (54, 226), half as big (from its top center) while in the air
        Canvas(Modifier.fillMaxSize()) {
            val u = size.width / FRAME_WIDTH
            val w = 92f * u * shadowScale
            val h = 12f * u * shadowScale
            drawOval(Color.Black.copy(alpha = 0.08f), Offset((size.width - w) / 2, 226f * u), Size(w, h))
        }
        // corps: drawn at the resting 200 box, then scaled from its bottom center and lifted for the jump
        Box(
            Modifier
                .offset(y = unit * 40f)
                .size(unit * FRAME_WIDTH)
                .graphicsLayer {
                    scaleX = bodySize / FRAME_WIDTH
                    scaleY = bodySize / FRAME_WIDTH
                    transformOrigin = TransformOrigin(0.5f, 1f)
                    translationY = (bodyTop + bodySize - FRAME_HEIGHT) * unit.toPx()
                },
        ) {
            Image(painterResource(if (pose.armsUp) art.armsUp else art.body), contentDescription = null, modifier = Modifier.fillMaxSize())
            val face = when (pose.face) {
                Face.BLINK -> art.blink
                Face.TOUCHED -> art.touched
                Face.JOY -> art.joy
                null -> null
            }
            face?.let { Image(painterResource(it), contentDescription = null, modifier = Modifier.fillMaxSize()) }
        }
    }
}
