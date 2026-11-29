package binary.seals.amc26.ui.avatar

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import binary.seals.amc26.model.AchievementProgress
import binary.seals.amc26.model.AchievementRule
import binary.seals.amc26.model.Event
import binary.seals.amc26.model.EventType
import binary.seals.amc26.model.Item
import binary.seals.amc26.ui.passport.PassportBadge
import binary.seals.amc26.ui.passport.StampBadge
import binary.seals.amc26.ui.passport.badgeFor
import binary.seals.amc26.ui.theme.LocalSeasonColors
import binary.seals.amc26.ui.theme.Orange
import binary.seals.amc26.ui.theme.Outline
import binary.seals.amc26.ui.theme.SurfaceMuted
import binary.seals.amc26.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val CARD_WIDTH = 300.dp
private val CARD_HEIGHT = 420.dp
private val CARD_SHAPE = RoundedCornerShape(24.dp)
private val PREVIEW_CORNER = 16.8.dp
private val StepPink = Color(0xFFFFE5E7)
private val CLOSE_SIZE = 40.dp
private val CLOSE_GAP = 12.dp
private val Ink = Color(0xFF1A1A1A)

/**
 * A locked item as a card over the editor: the item and its name, then, once tapped, the card flips over to the
 * [guide] to win it, whose button calls [onOpenEvent]. Tapping again flips it back; tapping outside or going back closes it.
 */
@Composable
internal fun LockedItemCard(item: Item, guide: UnlockGuide?, onOpenEvent: (Event) -> Unit, onDismiss: () -> Unit) {
    var flipped by remember { mutableStateOf(false) }
    val rotation by animateFloatAsState(
        targetValue = if (flipped) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
        label = "cardFlip",
    )
    val appear = remember { Animatable(0.85f) }
    LaunchedEffect(Unit) { appear.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium)) }

    // Not the platform's dialog width, which would squeeze the 300dp card
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        // fermer sits centered on the card's right edge, CLOSE_GAP above it; it doesn't flip with the card
        Box(
            Modifier
                // Room around the card, so the dialog's window doesn't cut off its shadow
                .padding(vertical = 48.dp)
                .size(CARD_WIDTH + CLOSE_SIZE, CARD_HEIGHT + CLOSE_SIZE + CLOSE_GAP)
                .graphicsLayer {
                    scaleX = appear.value
                    scaleY = appear.value
                },
        ) {
            CloseButton(onDismiss, Modifier.align(Alignment.TopEnd))
            CardFaces(item, guide, rotation, onFlip = { flipped = !flipped }, onOpenEvent = onOpenEvent, modifier = Modifier.align(Alignment.BottomCenter))
        }
    }
}

/** The flipping card: [rotation] 0 shows the front, 180 the back. */
@Composable
private fun CardFaces(
    item: Item,
    guide: UnlockGuide?,
    rotation: Float,
    onFlip: () -> Unit,
    onOpenEvent: (Event) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .size(CARD_WIDTH, CARD_HEIGHT)
            .graphicsLayer {
                rotationY = rotation
                cameraDistance = 12f * density
            }
            .dropShadow(CARD_SHAPE, Shadow(radius = 32.dp, color = Color.Black, offset = DpOffset(0.dp, 12.dp), alpha = 0.25f))
            .clip(CARD_SHAPE)
            .background(Color.White)
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onFlip),
    ) {
        // Past halfway the back shows, turned once more so its text doesn't read mirrored
        if (rotation <= 90f) {
            CardFront(item)
        } else {
            Box(Modifier.fillMaxSize().graphicsLayer { rotationY = 180f }) { CardBack(item, guide, onOpenEvent) }
        }
    }
}

/** Figma "fermer": a black cross on a white disc. */
@Composable
private fun CloseButton(onClick: () -> Unit, modifier: Modifier) {
    Canvas(
        modifier
            .size(CLOSE_SIZE)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "Fermer" },
    ) {
        drawCircle(Color.White)
        // The cross spans the middle 30%
        val a = size.width * 0.35f
        val b = size.width * 0.65f
        val stroke = 2.4.dp.toPx()
        drawLine(Ink, Offset(a, a), Offset(b, b), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(Ink, Offset(b, a), Offset(a, b), strokeWidth = stroke, cap = StrokeCap.Round)
    }
}

/** Figma "recto": the item's grey silhouette in an enlarged tile under a padlock, its name, and how to flip the card. */
@Composable
private fun CardFront(item: Item) {
    Box(Modifier.fillMaxSize()) {
        // pastille
        Text(
            "À débloquer",
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 20.dp)
                .background(SurfaceMuted, CircleShape)
                .padding(horizontal = 10.dp, vertical = 4.dp),
            fontSize = 12.sp, lineHeight = 15.sp, color = TextSecondary, textAlign = TextAlign.Center,
        )
        // apercu-vetement: the editor's tile at 1.4x
        Box(
            Modifier
                .padding(start = 21.2.dp, top = 56.dp)
                .size(257.6.dp, 168.dp)
                .clip(RoundedCornerShape(PREVIEW_CORNER))
                .background(Color.White)
                .border(1.4.dp, Outline, RoundedCornerShape(PREVIEW_CORNER)),
            contentAlignment = Alignment.TopCenter,
        ) {
            itemArt(item.id)?.let { art ->
                ItemPicture(art, locked = true, if (art.fillsTile) Modifier else Modifier.padding(top = 22.4.dp), scale = 1.4f)
            }
        }
        // cadenas, over the middle of the preview
        Padlock(Modifier.align(Alignment.TopCenter).padding(top = 112.dp).size(56.dp))
        Text(
            item.name,
            modifier = Modifier.align(Alignment.TopCenter).padding(start = 20.dp, top = 290.dp, end = 20.dp).fillMaxWidth(),
            fontSize = 18.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
        )
        Text(
            "Touche la carte pour savoir comment l'obtenir",
            modifier = Modifier.align(Alignment.TopCenter).padding(start = 30.dp, top = 330.dp, end = 30.dp).fillMaxWidth(),
            fontSize = 14.sp, lineHeight = 17.sp, color = TextSecondary, textAlign = TextAlign.Center,
        )
    }
}

/** A white padlock on a dark disc, drawn on the Figma's 56-unit grid. */
@Composable
private fun Padlock(modifier: Modifier) {
    Canvas(modifier.semantics { contentDescription = "Verrouillé" }) {
        val u = size.width / 56f
        drawCircle(Color(0xD91A1A1A))
        // anse: legs on x 22 and 34, rounded over the top at y 15
        val shackle = Path().apply {
            moveTo(22f * u, 26f * u)
            lineTo(22f * u, 21f * u)
            arcTo(Rect(22f * u, 15f * u, 34f * u, 27f * u), 180f, 180f, false)
            lineTo(34f * u, 26f * u)
        }
        drawPath(shackle, Color.White, style = Stroke(width = 3f * u))
        // corps
        drawRoundRect(Color.White, topLeft = Offset(18f * u, 26f * u), size = Size(20f * u, 16f * u), cornerRadius = CornerRadius(2f * u))
        // serrure
        drawCircle(Ink, radius = 2.2f * u, center = Offset(28f * u, 33f * u))
    }
}

/** Figma "verso": the badge won on the way, the numbered steps, an event to go to and a button to see it. */
@Composable
private fun CardBack(item: Item, guide: UnlockGuide?, onOpenEvent: (Event) -> Unit) {
    val accent = LocalSeasonColors.current.secondary
    // The Figma's pink circle for the default orange; a light tint of the theme's color otherwise
    val stepTint = if (accent == Orange) StepPink else lerp(Color.White, accent, 0.15f)
    Column(
        Modifier
            .fillMaxSize()
            // Long event names can make it taller than the card
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, top = 24.dp, end = 20.dp, bottom = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            "Comment débloquer : ${item.name}",
            fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
        )
        if (guide == null) {
            Text("Explore la ville et scanne les codes QR pour le débloquer.", fontSize = 14.sp, lineHeight = 17.sp, textAlign = TextAlign.Center)
            return@Column
        }
        guide.badge?.let { badge ->
            StampBadge(badge, 88.dp, perforation = SurfaceMuted)
            Text("Badge « ${badge.title} »", fontSize = 14.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        }
        // etapes
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            guide.steps.forEachIndexed { index, step ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.size(22.dp).background(stepTint, CircleShape), contentAlignment = Alignment.Center) {
                        Text("${index + 1}", fontSize = 12.sp, lineHeight = 15.sp, color = accent, textAlign = TextAlign.Center)
                    }
                    Text(step, fontSize = 14.sp, lineHeight = 17.sp)
                }
            }
        }
        guide.exampleLine?.let {
            Text(it, fontSize = 12.sp, lineHeight = 15.sp, color = TextSecondary, textAlign = TextAlign.Center)
        }
        guide.example?.let { event ->
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent)
                    .clickable(role = Role.Button) { onOpenEvent(event) }
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("Voir l'événement", fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
            }
        }
    }
}

/** How to win a locked item, for the back of its card. */
internal data class UnlockGuide(
    val steps: List<String>,
    /** A place to win it: the item's only event, or the soonest one it can be won at. */
    val example: Event?,
    /** When and where [example] is, under the steps. */
    val exampleLine: String?,
    /** The badge [example] earns. */
    val badge: PassportBadge?,
)

/**
 * How to win [itemId], from the achievements that give it: at one of their events, or after a number of visits
 * (counting the ones already made, at places not in [visitedIds]). Null when nothing gives it.
 */
internal fun unlockGuide(
    itemId: String,
    achievements: List<AchievementProgress>,
    events: List<Event>,
    visitedIds: Set<String>,
    now: Long = System.currentTimeMillis(),
): UnlockGuide? {
    val giving = achievements.filter { itemId in it.achievement.rewardItemIds }
    val eventsById = events.associateBy { it.id }
    val atEvents = giving.mapNotNull { (it.achievement.rule as? AchievementRule.VisitEvent)?.let { rule -> eventsById[rule.eventId] } }
    if (atEvents.isNotEmpty()) {
        val single = atEvents.singleOrNull()
        val example = single ?: soonest(atEvents, now)
        val badges = atEvents.map { badgeFor(it) }.distinct()
        val names = orList(atEvents.map { it.title })
        return UnlockGuide(
            steps = listOf(
                if (atEvents.all { it.type != EventType.EVENT }) "Visite $names" else "Participe à $names",
                "Scanne le code QR sur place",
                badges.singleOrNull()?.let { "Gagne le badge ${it.title}" } ?: "Gagne le badge de l'événement",
            ),
            example = example,
            // The only event is already named in the steps: just when and where
            exampleLine = if (single != null) "${shortWhen(single)} · ${single.address}" else "Ex. : ${example.title} · ${shortWhen(example)}",
            badge = badgeFor(example),
        )
    }
    val visits = giving.filter { it.achievement.rule is AchievementRule.VisitCount }.minByOrNull { it.target - it.current } ?: return null
    val left = visits.target - visits.current
    val more = visits.current > 0
    val example = events.filter { it.id !in visitedIds }.takeIf { it.isNotEmpty() }?.let { soonest(it, now) }
    return UnlockGuide(
        steps = if (left <= 1) {
            listOf(
                if (more) "Participe à un autre événement" else "Participe à un événement",
                "Scanne le code QR sur place",
                "Gagne le badge",
            )
        } else {
            listOf(
                if (more) "Participe à $left autres événements" else "Participe à $left événements",
                "Scanne le code QR sur place à chaque fois",
                "Gagne les badges",
            )
        },
        example = example,
        exampleLine = example?.let { "Ex. : ${it.title} · ${shortWhen(it)}" },
        badge = example?.let { badgeFor(it) },
    )
}

/** The next dated event still to come, or else the first one (places are always open). */
private fun soonest(events: List<Event>, now: Long): Event =
    events.filter { (it.endsAt ?: it.startsAt ?: Long.MIN_VALUE) >= now }.minByOrNull { it.startsAt ?: Long.MAX_VALUE } ?: events.first()

/** "sam. 29 nov.", or "toujours ouvert". */
private fun shortWhen(event: Event): String =
    event.startsAt?.let { SimpleDateFormat("EEE d MMM", Locale.CANADA_FRENCH).format(Date(it)) } ?: "toujours ouvert"

/** "A", "A ou B", "A, B ou C". */
private fun orList(names: List<String>): String =
    if (names.size < 2) names.joinToString() else names.dropLast(1).joinToString(", ") + " ou " + names.last()
