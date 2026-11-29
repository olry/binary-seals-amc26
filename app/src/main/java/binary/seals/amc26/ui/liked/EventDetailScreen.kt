package binary.seals.amc26.ui.liked

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import binary.seals.amc26.ui.components.stickers
import binary.seals.amc26.ui.components.CategoryTag
import binary.seals.amc26.R
import binary.seals.amc26.model.Event
import binary.seals.amc26.model.EventType
import binary.seals.amc26.ui.components.EventPhoto
import binary.seals.amc26.ui.components.InterestedPeople
import binary.seals.amc26.ui.components.interestedIn
import binary.seals.amc26.ui.passport.PassportBadge
import binary.seals.amc26.ui.passport.StampBadge
import binary.seals.amc26.ui.passport.badgeFor
import binary.seals.amc26.ui.theme.InstrumentSans
import binary.seals.amc26.ui.theme.LocalSeasonColors
import binary.seals.amc26.ui.theme.Orange
import binary.seals.amc26.ui.theme.Outline
import binary.seals.amc26.ui.theme.SurfaceMuted
import binary.seals.amc26.ui.theme.TagBlue
import binary.seals.amc26.ui.theme.TagGreen
import binary.seals.amc26.ui.theme.TagPink
import binary.seals.amc26.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import java.text.DateFormat
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Full details of one event: hero photo with parallax, a white sheet springing up over it, the details,
 * and the passport stamp. [celebrate]: the place was just stamped, so the seal slams down with confetti,
 * then [onCelebrationShown] is called.
 */
@Composable
fun EventDetailScreen(
    event: Event,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    isCompleted: Boolean = false,
    onStartScan: (() -> Unit)? = null,
    celebrate: Boolean = false,
    onCelebrationShown: () -> Unit = {},
) {
    val scroll = rememberScrollState()
    val sheet = remember { Animatable(0f) }
    LaunchedEffect(Unit) { sheet.animateTo(1f, spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessLow)) }

    Box(modifier.fillMaxSize().background(Color.White)) {
        // hero photo: drifts at half speed when scrolling, zooms a touch while the sheet arrives
        EventPhoto(
            imageUrl = event.imageUrl,
            modifier = Modifier
                .fillMaxWidth()
                .height(HERO_HEIGHT)
                .graphicsLayer {
                    translationY = -scroll.value * 0.5f
                    val zoom = 1.08f - 0.08f * sheet.value
                    scaleX = zoom
                    scaleY = zoom
                }
                .background(SurfaceMuted),
        )
        // shade at the top so the back button stays visible on bright photos
        Box(
            Modifier
                .fillMaxWidth()
                .height(120.dp)
                .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.35f), Color.Transparent)))
        )

        Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
            Spacer(Modifier.height(HERO_HEIGHT - 28.dp))
            Column(
                Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        translationY = (1f - sheet.value) * 120.dp.toPx()
                        alpha = sheet.value.coerceIn(0f, 1f)
                    }
                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    .background(Color.White)
                    .padding(horizontal = 20.dp, vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    event.stickers().forEach { CategoryTag(it) }
                }
                Text(event.title, style = Headline)
                InfoRow(R.drawable.ic_lucide_calendar, frWhen(event.startsAt, event.endsAt))
                InfoRow(R.drawable.ic_lucide_map_pin, event.address)
                InfoRow(R.drawable.ic_lucide_dollar_sign, frPrice(event.price))
                InterestedPeople(interestedIn(event.id, event.hotmeter), Modifier.padding(top = 4.dp), secondaryColor = TextSecondary)
                if (event.description.isNotEmpty()) {
                    Box(Modifier.fillMaxWidth().height(1.dp).background(Outline.copy(alpha = 0.6f)))
                    Text("À propos", style = Section)
                    Text(event.description, style = Body)
                }
                Text("Passeport", style = Section, modifier = Modifier.padding(top = 8.dp))
                StampCard(badge = badgeFor(event), isCompleted = isCompleted, celebrate = celebrate, onCelebrationShown = onCelebrationShown)
                Spacer(Modifier.height(if (!isCompleted && onStartScan != null) 96.dp else 24.dp))
            }
        }

        // floating back button
        Surface(
            shape = CircleShape,
            color = Color.White,
            modifier = Modifier
                .statusBarsPadding()
                .padding(16.dp)
                .size(44.dp)
                .shadow(6.dp, CircleShape)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onBack)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(painterResource(R.drawable.ic_lucide_arrow_left), contentDescription = "Retour", tint = Color.Black, modifier = Modifier.size(22.dp))
            }
        }

        // pinned scan button, rising in after the sheet
        if (onStartScan != null) {
            AnimatedVisibility(
                visible = !isCompleted,
                enter = slideInVertically(spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessLow)) { it } + fadeIn(),
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color.White, Color.White)))
                        .navigationBarsPadding()
                        .padding(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 16.dp)
                ) {
                    val scanButtonColor = LocalSeasonColors.current.accent
                    Surface(
                        shape = CircleShape,
                        color = scanButtonColor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(8.dp, CircleShape, ambientColor = scanButtonColor, spotColor = scanButtonColor)
                            .clip(CircleShape)
                            .clickable(role = Role.Button, onClick = onStartScan)
                    ) {
                        Row(
                            Modifier.padding(vertical = 16.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(painterResource(R.drawable.ic_lucide_scan_line), contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.size(10.dp))
                            Text("Scanner le QR code", style = ButtonText)
                        }
                    }
                }
            }
        }

        if (celebrate) Confetti(Modifier.fillMaxSize())
    }
}

/**
 * The passport stamp: the event's [badge], grey until the place is stamped, in colour once it is.
 * On [celebrate], the earned badge slams down like a stamp. Without a badge, a dashed circle or the orange seal.
 */
@Composable
private fun StampCard(badge: PassportBadge?, isCompleted: Boolean, celebrate: Boolean, onCelebrationShown: () -> Unit) {
    val haptics = LocalHapticFeedback.current
    val drop = remember { Animatable(if (celebrate) 0f else 1f) }
    LaunchedEffect(celebrate) {
        if (!celebrate) return@LaunchedEffect
        drop.snapTo(0f)
        delay(250)
        drop.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow))
        onCelebrationShown()
    }
    // haptic thump when the seal hits the card
    var thumped by remember { mutableStateOf(false) }
    LaunchedEffect(drop.value >= 0.95f) {
        if (celebrate && drop.value >= 0.95f && !thumped) {
            thumped = true
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    Row(
        Modifier
            .fillMaxWidth()
            .border(1.dp, Outline, RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(Modifier.size(if (badge != null) 96.dp else 76.dp), contentAlignment = Alignment.Center) {
            if (badge != null && isCompleted) {
                StampBadge(
                    badge,
                    96.dp,
                    modifier = Modifier.graphicsLayer {
                        val t = drop.value
                        val scale = 2.2f - 1.2f * t
                        scaleX = scale
                        scaleY = scale
                        rotationZ = -36f + 28f * t // lands at -8°, a little crooked like a real stamp
                        alpha = (t * 2.5f).coerceIn(0f, 1f)
                    },
                    perforation = Color.White,
                )
            } else if (badge != null) {
                // The badge to earn, waiting in grey
                StampBadge(badge, 96.dp, modifier = Modifier.saturation { 0f }.alpha(0.55f), perforation = Color.White)
            } else if (isCompleted) {
                Seal(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val t = drop.value
                            val scale = 2.6f - 1.6f * t
                            scaleX = scale
                            scaleY = scale
                            rotationZ = -40f + 28f * t
                            alpha = (t * 2.5f).coerceIn(0f, 1f)
                        }
                )
            } else {
                Box(
                    Modifier
                        .fillMaxSize()
                        .drawBehind {
                            drawCircle(
                                color = Outline,
                                style = Stroke(width = 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f)))
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(painterResource(R.drawable.ic_lucide_stamp), contentDescription = null, tint = Outline, modifier = Modifier.size(30.dp))
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(if (isCompleted) "Tamponné !" else "Pas encore tamponné", style = Section)
            Text(
                when {
                    isCompleted && badge != null -> "Badge obtenu : ce lieu est dans ton passeport."
                    isCompleted -> "Ce lieu est dans ton passeport."
                    badge != null -> "Scanne le QR code sur place pour gagner ce badge."
                    else -> "Scanne le QR code sur place pour l'ajouter à ton passeport."
                },
                style = Body
            )
        }
    }
}

/** Draws the content with its colour saturation at [saturation] (1 = normal, 0 = grayscale), re-read on every draw. */
private fun Modifier.saturation(saturation: () -> Float): Modifier = drawWithCache {
    val paint = Paint()
    onDrawWithContent {
        val s = saturation()
        if (s >= 0.999f) {
            drawContent()
        } else {
            paint.colorFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(s) })
            drawIntoCanvas { canvas ->
                canvas.saveLayer(Rect(Offset.Zero, size), paint)
                drawContent()
                canvas.restore()
            }
        }
    }
}

/** Round orange seal: double ring, check mark and "TAMPONNÉ" around it, slightly tilted. */
@Composable
private fun Seal(modifier: Modifier = Modifier) {
    val accent = LocalSeasonColors.current.accent
    Box(modifier.graphicsLayer { rotationZ = -12f }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(accent.copy(alpha = 0.12f))
            drawCircle(accent, style = Stroke(width = 3.dp.toPx()))
            drawCircle(accent, radius = size.minDimension / 2f - 7.dp.toPx(), style = Stroke(width = 1.5.dp.toPx()))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(painterResource(R.drawable.ic_lucide_check), contentDescription = null, tint = accent, modifier = Modifier.size(26.dp))
            Text("TAMPONNÉ", style = SealText)
        }
    }
}

/** A one-shot confetti burst from the middle of the screen, falling with gravity and fading out. */
@Composable
private fun Confetti(modifier: Modifier = Modifier) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(320) // as the seal lands
        progress.animateTo(1f, tween(1600, easing = LinearEasing))
    }
    val accent = LocalSeasonColors.current.accent
    val pieces = remember {
        val colors = listOf(accent, TagBlue, TagGreen, TagPink, Color(0xFFF5C542))
        List(70) {
            val angle = Math.toRadians(Random.nextDouble(200.0, 340.0)) // mostly upward
            Piece(
                dx = cos(angle).toFloat(), dy = sin(angle).toFloat(),
                speed = Random.nextFloat() * 900f + 600f,
                spin = Random.nextFloat() * 720f - 360f,
                w = Random.nextFloat() * 8f + 6f, h = Random.nextFloat() * 6f + 4f,
                color = colors[it % colors.size],
            )
        }
    }
    Canvas(modifier) {
        val t = progress.value
        if (t <= 0f || t >= 1f) return@Canvas
        val time = t * 1.6f
        val origin = Offset(size.width / 2f, size.height * 0.62f)
        val gravity = 1400f
        pieces.forEach { p ->
            val x = origin.x + p.dx * p.speed * time
            val y = origin.y + p.dy * p.speed * time + 0.5f * gravity * time * time
            val alpha = if (t < 0.7f) 1f else (1f - t) / 0.3f
            rotate(p.spin * time, pivot = Offset(x, y)) {
                drawRect(p.color.copy(alpha = alpha), topLeft = Offset(x - p.w / 2f, y - p.h / 2f), size = androidx.compose.ui.geometry.Size(p.w.dp.toPx() / 2f, p.h.dp.toPx() / 2f))
            }
        }
    }
}

private class Piece(val dx: Float, val dy: Float, val speed: Float, val spin: Float, val w: Float, val h: Float, val color: Color)

@Composable
private fun InfoRow(icon: Int, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(painterResource(icon), contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp))
        Text(text, style = Body)
    }
}

private val HERO_HEIGHT = 340.dp


/** "Toujours ouvert", or "samedi 22 novembre · 11h00 – 14h00". Uses java.text (java.time needs API 26). */
private fun frWhen(startsAt: Long?, endsAt: Long?): String {
    if (startsAt == null) return "Toujours ouvert"
    val start = SimpleDateFormat("EEEE d MMMM · HH'h'mm", Locale.CANADA_FRENCH).format(Date(startsAt))
    if (endsAt == null) return start
    return start + " – " + SimpleDateFormat("HH'h'mm", Locale.CANADA_FRENCH).format(Date(endsAt))
}

/** "Gratuit", or "5,50 $". */
private fun frPrice(price: Double): String =
    if (price == 0.0) "Gratuit" else NumberFormat.getCurrencyInstance(Locale.CANADA_FRENCH).format(price)

private val Headline = TextStyle(fontFamily = InstrumentSans, fontWeight = FontWeight.SemiBold, fontSize = 26.sp, lineHeight = 31.sp, color = Color.Black)
private val Section = TextStyle(fontFamily = InstrumentSans, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 20.sp, color = Color.Black)
private val Body = TextStyle(fontFamily = InstrumentSans, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 21.sp, color = TextSecondary)
private val ButtonText = TextStyle(fontFamily = InstrumentSans, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 20.sp, color = Color.White)
private val SealText = TextStyle(fontFamily = InstrumentSans, fontWeight = FontWeight.SemiBold, fontSize = 8.sp, lineHeight = 10.sp, letterSpacing = 1.sp, color = Orange)

// --- Kept for LikedScreen and EventFormatTest ---

/** "Always open" for places/restaurants, otherwise "Nov 21, 2026, 7:00 PM – 10:00 PM". */
internal fun formatWhen(startsAt: Long?, endsAt: Long?, locale: Locale = Locale.getDefault()): String {
    if (startsAt == null) return "Always open"
    val start = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, locale).format(Date(startsAt))
    if (endsAt == null) return start
    val end = DateFormat.getTimeInstance(DateFormat.SHORT, locale).format(Date(endsAt))
    return "$start – $end"
}

internal fun formatPrice(price: Double): String =
    if (price == 0.0) "Free" else String.format(Locale.CANADA, "$%.2f", price)
