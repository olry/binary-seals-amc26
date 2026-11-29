package binary.seals.amc26.ui.passport

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import binary.seals.amc26.ui.avatar.SeasonParticles
import binary.seals.amc26.model.Avatar
import binary.seals.amc26.model.Event
import binary.seals.amc26.model.Slot
import binary.seals.amc26.ui.avatar.AvatarMascot
import binary.seals.amc26.ui.avatar.ThemeBackground
import binary.seals.amc26.ui.avatar.sharedAvatarMascot
import binary.seals.amc26.ui.avatar.sharedAvatarScene
import binary.seals.amc26.ui.avatar.swapSlideUp
import binary.seals.amc26.ui.components.ScreenHeader
import androidx.compose.ui.graphics.lerp
import binary.seals.amc26.ui.theme.LocalSeasonColors
import binary.seals.amc26.ui.liked.EventDetailScreen
import binary.seals.amc26.ui.theme.Outline
import binary.seals.amc26.ui.theme.SurfaceMuted
import binary.seals.amc26.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

private val Pill = RoundedCornerShape(999.dp)

@Composable
fun PassportScreen(
    state: PassportUiState,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    onEditAvatar: () -> Unit = {},
) {
    // The badge whose card is open, and the event that card's button opened
    var openBadgeId by rememberSaveable { mutableStateOf<String?>(null) }
    var openEvent by remember { mutableStateOf<Event?>(null) }
    BackHandler(enabled = openEvent != null) { openEvent = null }
    val visitedIds = state.visitedAt.values.mapTo(HashSet()) { it.id }

    Box(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Header(onClose)
            AvatarZone(state, onEditAvatar)
            BadgePanel(state, onBadgeClick = { openBadgeId = it.badge.id }, modifier = Modifier.weight(1f).swapSlideUp())
        }
        openEvent?.let { event ->
            EventDetailScreen(event, onBack = { openEvent = null }, isCompleted = event.id in visitedIds)
        }
    }

    state.badges.find { it.badge.id == openBadgeId }?.let { progress ->
        // The badge's own place; for the any-visit badge, where its first stamp was
        val event = progress.badge.eventId?.let { state.events[it] } ?: progress.earnedAt?.let { state.visitedAt[it] }
        BadgeDetailCard(
            progress = progress,
            event = event,
            prizes = progress.badge.eventId?.let { state.prizes[it] }.orEmpty(),
            onOpenEvent = {
                openBadgeId = null
                openEvent = it
            },
            onDismiss = { openBadgeId = null },
        )
    }
}

@Composable
private fun Header(onClose: () -> Unit) {
    // A subtitle like the other tabs, so the title sits at the same place on each of them
    ScreenHeader(title = "Passeport", subtitle = "Tes badges et ton avatar")
}

@Composable
private fun AvatarZone(
    state: PassportUiState,
    onEditAvatar: () -> Unit,
) {
    Column(
        Modifier.fillMaxWidth().padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AvatarCard(state.avatar, state.earned.take(4).map { it.badge }, onEditAvatar)
        Row(Modifier.fillMaxWidth().swapSlideUp(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(state.avatar.animal, fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold)
                Text("Explorateur de Montréal", fontSize = 12.sp, lineHeight = 15.sp, color = TextSecondary)
            }
            // Counts up to the earned total each time the passport opens
            val counted = remember { Animatable(0f) }
            LaunchedEffect(state.earned.size) {
                counted.animateTo(state.earned.size.toFloat(), tween(durationMillis = 300 + 90 * state.earned.size, delayMillis = 250))
            }
            Text(
                "${counted.value.roundToInt()} / ${state.badges.size} badges",
                modifier = Modifier.background(SurfaceMuted, Pill).padding(horizontal = 12.dp, vertical = 6.dp),
                fontSize = 14.sp,
                lineHeight = 17.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

/** The avatar on its theme's scene, as dressed in Personnalisation, wearing a sash with the latest earned badges. */
@Composable
private fun AvatarCard(
    avatar: Avatar,
    scarfBadges: List<PassportBadge>,
    onEditAvatar: () -> Unit,
) {
    // Once the passport is in place, the mascot hops to say hi
    val hop = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(450)
        hop.animateTo(-16f, tween(150, easing = FastOutSlowInEasing))
        hop.animateTo(0f, spring(dampingRatio = 0.3f, stiffness = Spring.StiffnessMedium))
    }
    Box(
        Modifier.fillMaxWidth().height(236.dp).sharedAvatarScene(corner = 12.dp).clip(RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.TopCenter,
    ) {
        ThemeBackground(avatar.equipped[Slot.BACKGROUND], Modifier.matchParentSize())
        Box(Modifier.padding(top = 12.dp).size(212.dp).graphicsLayer { translationY = hop.value.dp.toPx() }) {
            AvatarMascot(avatar.animal, avatar, Modifier.fillMaxSize().sharedAvatarMascot())
            BadgeSash(scarfBadges, Modifier.fillMaxSize())
        }
        // The season's weather over the scene and the mascot
        SeasonParticles(avatar.equipped[Slot.BACKGROUND], Modifier.matchParentSize())
        IconButton(
            onClick = onEditAvatar,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 16.dp, end = 16.dp)
                .size(40.dp)
                .background(Color.White, CircleShape),
        ) {
            Icon(Icons.Outlined.Edit, contentDescription = "Modifier l'avatar", tint = Color.Black, modifier = Modifier.size(20.dp))
        }
    }
}


/** The sash's slope across the shirt, as in the Figma "echarpe". */
private const val SASH_ANGLE = 23.5f

/**
 * The Figma "echarpe": a sash across the mascot's shirt, clipped to its torso, with up to four of [badges] on it.
 * Drawn in the mascot's own box from the Figma's 200px "corps" frame, so it fits the animal at any size.
 */
@Composable
private fun BadgeSash(badges: List<PassportBadge>, modifier: Modifier) {
    // The Figma's orange sash, in the equipped theme's brand colour
    val sash = LocalSeasonColors.current.secondary
    val shade = lerp(sash, Color.Black, 0.3f)
    val stitch = lerp(sash, Color.White, 0.75f)
    BoxWithConstraints(modifier) {
        val unit = maxWidth / 200 // one Figma px
        Canvas(Modifier.fillMaxSize()) {
            val u = size.width / 200
            val torso = Path().apply { addRoundRect(RoundRect(49.6f * u, 136f * u, 150.4f * u, 175f * u, CornerRadius(4.7f * u))) }
            clipPath(torso) {
                // A 131 x 20 band, darker at both ends where it wraps around the body
                rotate(SASH_ANGLE, pivot = Offset(100f * u, 158f * u)) {
                    val left = (100f - 65.5f) * u
                    drawRect(
                        Brush.horizontalGradient(
                            0.11f to shade, 0.26f to sash, 0.73f to sash, 0.89f to shade,
                            startX = left, endX = left + 131f * u,
                        ),
                        topLeft = Offset(left, 148f * u),
                        size = Size(131f * u, 20f * u),
                    )
                }
                val stitchDash = PathEffect.dashPathEffect(floatArrayOf(3f * u, 2f * u))
                drawLine(stitch, Offset(42.8f * u, 125.1f * u), Offset(163.1f * u, 177.2f * u), u, pathEffect = stitchDash)
                drawLine(stitch, Offset(37.2f * u, 138.9f * u), Offset(156.9f * u, 190.8f * u), u, pathEffect = stitchDash)
            }
        }
        // 15px badges along the sash, centered on it however many there are
        val shown = badges.take(4)
        shown.forEachIndexed { i, badge ->
            val k = i - (shown.size - 1) / 2f
            val x = 103.4f + k * 17f - 7.5f
            val y = 157.5f + k * 7.4f - 7.5f
            StampBadge(
                badge,
                unit * 15,
                Modifier.offset(x = unit * x, y = unit * y).rotate(SASH_ANGLE),
                perforation = sash,
            )
        }
    }
}

@Composable
private fun BadgePanel(state: PassportUiState, onBadgeClick: (BadgeProgress) -> Unit, modifier: Modifier) {
    Column(modifier.fillMaxWidth().background(SurfaceMuted, RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))) {
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, top = 20.dp, end = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Mes badges", fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold)
            Text("Plus récents", fontSize = 12.sp, lineHeight = 15.sp, color = TextSecondary)
        }
        if (state.isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else {
            // Each badge drops in once, one after the other; scrolling back doesn't replay it
            val introduced = remember { HashSet<String>() }
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 160.dp),
                contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalArrangement = Arrangement.spacedBy(36.dp),
            ) {
                itemsIndexed(state.badges, key = { _, it -> it.badge.id }) { index, progress ->
                    val first = introduced.add(progress.badge.id)
                    BadgeTile(
                        progress,
                        Modifier.dropIn(enabled = first, delayMillis = 200 + 70 * index.coerceAtMost(8)).pressBounce { onBadgeClick(progress) },
                    )
                }
            }
        }
    }
}

@Composable
private fun BadgeTile(progress: BadgeProgress, modifier: Modifier = Modifier) {
    Column(
        modifier.then(if (progress.isEarned) Modifier else Modifier.grayscale().alpha(0.5f)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            StampBadge(progress.badge, 160.dp.coerceAtMost(maxWidth))
        }
        Spacer(Modifier.height(6.dp))
        Text(
            progress.badge.title,
            modifier = Modifier.fillMaxWidth(),
            fontSize = 14.sp,
            lineHeight = 17.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        )
        Text(
            progress.earnedAt?.let { "Obtenu le ${formatDay(it)}" } ?: "À débloquer",
            modifier = Modifier.fillMaxWidth(),
            fontSize = 12.sp,
            lineHeight = 15.sp,
            color = TextSecondary,
            textAlign = TextAlign.Center,
        )
    }
}

/** Sinks a little while pressed and springs back, then calls [onClick]. */
@Composable
private fun Modifier.pressBounce(onClick: () -> Unit): Modifier {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.92f else 1f, spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMedium), label = "press")
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }.clickable(interaction, indication = null, onClick = onClick)
}

/** Falls in from slightly above, small and transparent, settling with a bounce. */
@Composable
private fun Modifier.dropIn(enabled: Boolean, delayMillis: Int): Modifier {
    val progress = remember { Animatable(if (enabled) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (progress.value < 1f) {
            delay(delayMillis.toLong())
            progress.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessLow))
        }
    }
    return graphicsLayer {
        val p = progress.value
        alpha = p.coerceIn(0f, 1f)
        translationY = (1f - p) * -24.dp.toPx()
        scaleX = 0.7f + 0.3f * p
        scaleY = 0.7f + 0.3f * p
    }
}

// java.time needs API 26, minSdk is 25
private fun formatDay(millis: Long): String = SimpleDateFormat("d MMM", Locale.CANADA_FRENCH).format(Date(millis))
