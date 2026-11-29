package binary.seals.amc26.ui.components

import androidx.compose.foundation.Image
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import kotlin.math.PI
import kotlin.math.sin
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import binary.seals.amc26.ui.avatar.avatarArt
import binary.seals.amc26.ui.theme.InstrumentSans
import kotlin.math.roundToInt
import kotlin.random.Random

/** Someone who wants to go, drawn as their avatar's face. */
data class InterestedPerson(val name: String, val animal: String, val expression: String?, val background: Color)

/** Who wants to go to an event: the first few, by name, and how many in all. */
data class Interested(val shown: List<InterestedPerson>, val total: Int) {
    val others: Int get() = total - shown.size

    /** A crowd: the faces sit in rising embers with a flickering flame, so popular events stand out. */
    val isHot: Boolean get() = total >= HOT_TOTAL
}

/** From this many people an event is "hot" (about the busiest third of them). */
const val HOT_TOTAL = 50

/** How many people get a circle and their name; the rest are "(+ X autres)". */
private const val SHOWN = 3

/**
 * There's no backend for this yet, so the people are made up, the same each time for a given event: busier events
 * (a higher [hotmeter]) have more people interested.
 */
fun interestedIn(eventId: String, hotmeter: Double?): Interested {
    val random = Random(eventId.hashCode())
    val total = if (hotmeter == null) random.nextInt(2, 10) else (hotmeter * 60).roundToInt() + random.nextInt(0, 11)
    val shown = NAMES.shuffled(random).take(minOf(total, SHOWN)).map { name ->
        InterestedPerson(name, ANIMALS.random(random), EXPRESSIONS.random(random), BACKGROUNDS.random(random))
    }
    return Interested(shown, total)
}

/** "Léa, Samuel, Chloé (+ 12 autres)", or "Léa et Samuel" when everyone fits. */
internal fun interestedNames(interested: Interested): String {
    val names = interested.shown.map { it.name }
    val listed = if (interested.others > 0 || names.size < 2) names.joinToString(", ") else names.dropLast(1).joinToString(", ") + " et " + names.last()
    return when (interested.others) {
        0 -> listed
        1 -> "$listed (+ 1 autre)"
        else -> "$listed (+ ${interested.others} autres)"
    }
}

/**
 * Overlapping avatar circles of the first people interested, with their names and "(+ X autres)" beside them.
 * [ring] separates the circles, so it should match what's behind them.
 */
@Composable
fun InterestedPeople(
    interested: Interested,
    modifier: Modifier = Modifier,
    nameColor: Color = Color.Black,
    secondaryColor: Color = Color(0xFF6B6B6B),
    ring: Color = Color.White,
) {
    if (interested.total == 0) return
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        if (interested.isHot) {
            val heat = rememberInfiniteTransition(label = "heat")
            // one slow loop drives everything; the embers and the shake each run at their own multiple of it
            val t by heat.animateFloat(0f, 1f, infiniteRepeatable(tween(2400, easing = LinearEasing)), label = "t")
            Row(
                Modifier.embers { t },
                horizontalArrangement = Arrangement.spacedBy((-10).dp),
            ) {
                interested.shown.forEachIndexed { i, person ->
                    FaceCircle(
                        person, 34.dp, ring,
                        Modifier.graphicsLayer {
                            // a little jiggle, as if in the heat: each face at its own beat
                            val beat = (t * 6f + i * 0.37f) * 2f * PI.toFloat()
                            translationY = sin(beat) * 1.2.dp.toPx()
                            rotationZ = sin(beat * 1.3f) * 3f
                        },
                    )
                }
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy((-10).dp)) {
                interested.shown.forEach { FaceCircle(it, 34.dp, ring) }
            }
        }
        Column {
            Text(
                interestedNames(interested),
                style = NameStyle.copy(color = nameColor),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (interested.isHot) Flame()
                Text(if (interested.total == 1) "est intéressé.e" else "sont intéressés", style = SecondaryStyle.copy(color = secondaryColor))
            }
        }
    }
}

/** The avatar, zoomed so its face fills the circle. */
@Composable
private fun FaceCircle(person: InterestedPerson, size: Dp, ring: Color, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(size)
            .border(2.dp, ring, CircleShape)
            // inside the ring
            .padding(2.dp)
            .clip(CircleShape)
            .background(person.background),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(avatarArt(person.animal, person.expression)),
            contentDescription = null,
            // The head (118 of the drawing's 160 units, centred a little above the middle) just fills the circle
            modifier = Modifier.requiredSize(size * 1.2f).offset(y = size * 0.05f),
        )
    }
}

private val NAMES = listOf(
    "Léa", "Samuel", "Chloé", "William", "Florence", "Félix", "Rosalie", "Thomas", "Zoé", "Nathan", "Juliette", "Olivier",
    "Émilie", "Gabriel", "Camille", "Mathis", "Alice", "Louis", "Maëlle", "Antoine", "Laurence", "Jacob", "Charlotte", "Xavier",
)
private val ANIMALS = listOf("Harfang des neiges", "Orignal", "Castor", "Tamia rayé")
private val EXPRESSIONS = listOf(null, "content", "clin_doeil", "amoureux", "etoiles", "surpris")
private val BACKGROUNDS = listOf(Color(0xFFDCEBFA), Color(0xFFE3F3E1), Color(0xFFFFE7DE), Color(0xFFEDE6FA), Color(0xFFFFF3CC))

private val NameStyle = TextStyle(fontFamily = InstrumentSans, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 18.sp)
private val SecondaryStyle = TextStyle(fontFamily = InstrumentSans, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 16.sp)

/** A 🔥 that flickers: it breathes and leans a little, never quite in rhythm. */
@Composable
private fun Flame() {
    val flicker = rememberInfiniteTransition(label = "flame")
    val f by flicker.animateFloat(0f, 1f, infiniteRepeatable(tween(900, easing = LinearEasing)), label = "f")
    Text(
        "🔥",
        fontSize = 13.sp,
        modifier = Modifier
            .padding(end = 3.dp)
            .graphicsLayer {
                val a = f * 2f * PI.toFloat()
                val s = 1f + 0.12f * sin(a) + 0.05f * sin(a * 3.1f)
                scaleX = s
                scaleY = s
                rotationZ = 6f * sin(a * 2f)
                transformOrigin = TransformOrigin(0.5f, 1f)
            },
    )
}

private class Ember(val x: Float, val phase: Float, val drift: Float, val size: Float, val speed: Int)

/** Embers for a row of faces: a warm pulsing glow and sparks rising behind it, drawn past its bounds. */
private val EMBERS = Random(26).let { r ->
    List(16) { Ember(x = r.nextFloat(), phase = r.nextFloat(), drift = r.nextFloat() * 2f - 1f, size = 1.4f + r.nextFloat() * 1.8f, speed = 1 + r.nextInt(2)) }
}
private val EmberYellow = Color(0xFFFFD25A)
private val EmberOrange = Color(0xFFFF8A1F)
private val EmberRed = Color(0xFFE5391C)

private fun Modifier.embers(time: () -> Float): Modifier = drawBehind {
    val t = time()
    // the glow breathes
    val pulse = 0.5f + 0.5f * sin(t * 4f * PI.toFloat())
    drawCircle(
        Brush.radialGradient(
            listOf(EmberOrange.copy(alpha = 0.30f + 0.15f * pulse), Color.Transparent),
            center = Offset(size.width / 2f, size.height * 0.55f),
            radius = size.width * 0.75f,
        ),
        radius = size.width * 0.75f,
        center = Offset(size.width / 2f, size.height * 0.55f),
    )
    val rise = size.height + 34.dp.toPx()
    EMBERS.forEach { e ->
        val p = (t * e.speed + e.phase) % 1f
        val x = e.x * size.width + sin((p * 2f + e.phase) * 2f * PI.toFloat()) * 6.dp.toPx() * e.drift
        val y = size.height * 0.9f - p * rise
        val color = when {
            p < 0.35f -> lerp(EmberYellow, EmberOrange, p / 0.35f)
            else -> lerp(EmberOrange, EmberRed, (p - 0.35f) / 0.65f)
        }
        val fadeIn = (p / 0.12f).coerceAtMost(1f)
        drawCircle(color.copy(alpha = (1f - p) * fadeIn), radius = e.size.dp.toPx() * (1f - 0.5f * p), center = Offset(x, y))
    }
}
