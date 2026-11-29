package binary.seals.amc26.ui.discover

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import binary.seals.amc26.ui.components.sticker
import binary.seals.amc26.ui.components.StickerSpec
import binary.seals.amc26.ui.components.CategoryTag
import binary.seals.amc26.R
import binary.seals.amc26.model.Avatar
import binary.seals.amc26.model.Category
import binary.seals.amc26.ui.components.AnimatedEmptyState
import binary.seals.amc26.ui.components.CardDragHeartIndicator
import binary.seals.amc26.ui.components.EventPhoto
import binary.seals.amc26.ui.components.HeartLikeBurstAnimation
import binary.seals.amc26.ui.components.Interested
import binary.seals.amc26.ui.components.InterestedPeople
import binary.seals.amc26.ui.components.ScreenHeader
import binary.seals.amc26.ui.theme.InstrumentSans
import binary.seals.amc26.ui.theme.LocalSeasonColors
import kotlin.math.abs
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch

// --- Design System Tokens ---
private object DiscoverColors {
    val Background = Color(0xFFFFFFFF)
    val SurfaceGray = Color(0xFFF2F2F2)
    val Border = Color(0xFFC4C4C4)
    val PrimaryAccent = Color(0xFFFC5F21)
    val TextPrimary = Color(0xFF000000)
    val TextSecondary = Color(0xFF4D4D4D)
    val TextMuted = Color(0xFF767676)
    val TagBackground = Color(0xFFA8D7F7)
    val TagPink = Color(0xFFF5CADC)
    val TagGreen = Color(0xFF75EEA5)
    val TagYellow = Color(0xFFE6E5AC)
}


private object DiscoverTypography {
    val Titre1 = TextStyle(
        fontFamily = InstrumentSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 24.sp,
        color = DiscoverColors.TextPrimary
    )
    val Titre2 = TextStyle(
        fontFamily = InstrumentSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 22.sp,
        color = DiscoverColors.TextPrimary
    )
    val Titre4 = TextStyle(
        fontFamily = InstrumentSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 17.sp
    )
    val Corps3 = TextStyle(
        fontFamily = InstrumentSans,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 17.sp,
        color = DiscoverColors.TextSecondary
    )
    val Corps4 = TextStyle(
        fontFamily = InstrumentSans,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 15.sp
    )
}

// --- View State Contract ---
/** Filter chips. [category] is the model category it matches, null = all. [tagColor] colors its tag on cards. */
enum class EventCategory(val label: String, @param:DrawableRes val iconRes: Int, val category: Category?, val tagColor: Color) {
    TOUS("Tous", R.drawable.ic_lucide_layout_grid, null, DiscoverColors.SurfaceGray),
    MUSIQUE("Musique", R.drawable.ic_lucide_music, Category.MUSIQUE, DiscoverColors.TagBackground),
    SPORT("Sport", R.drawable.ic_lucide_bike, Category.SPORT, DiscoverColors.TagGreen),
    CULTURE("Culture", R.drawable.ic_lucide_landmark, Category.CULTURE, DiscoverColors.TagPink),
    GASTRONOMIE("Gastronomie", R.drawable.ic_lucide_utensils, Category.GASTRONOMIE, DiscoverColors.TagYellow)
}

/** A tag on a card. [category] picks its color; null = fallback tag from the event type (grey). */
data class EventTag(val label: String, val category: EventCategory? = null)

enum class MainTab(val label: String) {
    DECOUVRIR("Découvrir"),
    FAVORIS("Favoris"),
    PASSEPORT("Passeport")
}

data class EventCardUi(
    val id: String,
    val title: String,
    val tags: List<EventTag>,
    val dayNumber: String,
    val monthShort: String,
    val dateLabel: String,
    val locationLabel: String,
    val imageUrl: String? = null,
    val description: String = "",
    val priceLabel: String? = null,
    val interested: Interested? = null,
)

data class DiscoverUiState(
    val title: String = "Découvrir",
    val subtitle: String = "Événements à proximité",
    val selectedCategory: EventCategory = EventCategory.TOUS,
    val events: List<EventCardUi> = emptyList(),
    val canGoBack: Boolean = false,
    val activeTab: MainTab = MainTab.DECOUVRIR,
    val playDealIn: Boolean = true  // cards slide in from the left once per app launch
)

// --- View ---
@Composable
fun DiscoverScreen(
    uiState: DiscoverUiState,
    onSelectCategory: (EventCategory) -> Unit,
    onSwipeLeft: (EventCardUi) -> Unit,
    onSwipeRight: (EventCardUi) -> Unit,
    onPreviousCard: () -> Unit,
    onSelectTab: (MainTab) -> Unit,
    onDealInPlayed: () -> Unit = {},
    modifier: Modifier = Modifier,
    showBottomBar: Boolean = true,
    /** Shown in the empty deck. */
    avatar: Avatar = Avatar(),
) {
    if (showBottomBar) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            bottomBar = {
                DiscoverBottomBar(
                    activeTab = uiState.activeTab,
                    onSelectTab = onSelectTab
                )
            }
        ) { innerPadding ->
            DiscoverContent(
                uiState = uiState,
                onSelectCategory = onSelectCategory,
                onSwipeLeft = onSwipeLeft,
                onSwipeRight = onSwipeRight,
                onPreviousCard = onPreviousCard,
                onDealInPlayed = onDealInPlayed,
                onSelectTab = onSelectTab,
                avatar = avatar,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            )
        }
    } else {
        DiscoverContent(
            uiState = uiState,
            onSelectCategory = onSelectCategory,
            onSwipeLeft = onSwipeLeft,
            onSwipeRight = onSwipeRight,
            onPreviousCard = onPreviousCard,
            onDealInPlayed = onDealInPlayed,
            onSelectTab = onSelectTab,
            avatar = avatar,
            modifier = modifier.fillMaxSize()
        )
    }
}

@Composable
private fun DiscoverContent(
    uiState: DiscoverUiState,
    onSelectCategory: (EventCategory) -> Unit,
    onSwipeLeft: (EventCardUi) -> Unit,
    onSwipeRight: (EventCardUi) -> Unit,
    onPreviousCard: () -> Unit,
    onDealInPlayed: () -> Unit,
    onSelectTab: (MainTab) -> Unit,
    avatar: Avatar,
    modifier: Modifier = Modifier
) {
    val undo = remember { CardStackUndo() }
    Column(modifier = modifier) {
        // en-tete
        ScreenHeader(title = uiState.title, subtitle = uiState.subtitle)

        // filtres-categories
        CategoryFilterRow(
            selectedCategory = uiState.selectedCategory,
            onSelectCategory = onSelectCategory
        )

        // pile-cartes
        EventCardStack(
            events = uiState.events,
            undo = undo,
            playDealIn = uiState.playDealIn,
            onDealInPlayed = onDealInPlayed,
            onSwipeLeft = onSwipeLeft,
            onSwipeRight = onSwipeRight,
            emptyContent = {
                val filtered = uiState.selectedCategory != EventCategory.TOUS
                EmptyDeck(
                    filtered = filtered,
                    avatar = avatar,
                    onAction = {
                        if (filtered) onSelectCategory(EventCategory.TOUS) else onSelectTab(MainTab.FAVORIS)
                    },
                )
            },
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        )

        // bouton-carte-precedente, under the stack
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, top = 8.dp, bottom = 12.dp)
        ) {
            UndoButton(
                enabled = uiState.canGoBack,
                onClick = {
                    undo.prepareUndo()
                    onPreviousCard()
                }
            )
        }
    }
}

/** bouton-carte-precedente: pops in when there's a card to bring back; the arrow spins back on tap. */
@Composable
private fun UndoButton(enabled: Boolean, onClick: () -> Unit) {
    val presence by animateFloatAsState(
        targetValue = if (enabled) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "undoPresence",
    )
    val spin = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    Surface(
        shape = CircleShape,
        color = DiscoverColors.Background,
        border = BorderStroke(1.dp, DiscoverColors.Border),
        modifier = Modifier
            .size(48.dp)
            .graphicsLayer {
                val scale = 0.85f + 0.15f * presence
                scaleX = scale
                scaleY = scale
                alpha = 0.35f + 0.65f * presence
            }
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button) {
                scope.launch {
                    spin.snapTo(0f)
                    spin.animateTo(-360f, tween(durationMillis = 450, easing = FastOutSlowInEasing))
                }
                onClick()
            }
            .semantics { contentDescription = "Carte précédente" }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(R.drawable.ic_lucide_undo_2),
                contentDescription = "Carte précédente",
                tint = DiscoverColors.TextPrimary,
                modifier = Modifier
                    .size(22.dp)
                    .graphicsLayer { rotationZ = spin.value }
            )
        }
    }
}

@Composable
private fun CategoryFilterRow(
    selectedCategory: EventCategory,
    onSelectCategory: (EventCategory) -> Unit
) {
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .height(51.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top
    ) {
        items(EventCategory.entries) { category ->
            val isSelected = category == selectedCategory
            val bgColor = if (isSelected) LocalSeasonColors.current.secondary else LocalSeasonColors.current.surface
            val contentColor = if (isSelected) Color.White else DiscoverColors.TextSecondary
            val border = if (isSelected) null else BorderStroke(1.dp, DiscoverColors.Border)

            Surface(
                shape = CircleShape,
                color = bgColor,
                border = border,
                modifier = Modifier
                    .height(if (isSelected) 33.dp else 35.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Tab) { onSelectCategory(category) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(category.iconRes),
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = category.label,
                        style = DiscoverTypography.Titre4.copy(color = contentColor)
                    )
                }
            }
        }
    }
}

/**
 * Shared by the stack and the undo button in the header:
 * remembers which side each swiped card left by, so undo brings it back from that side.
 */
private class CardStackUndo {
    val exitDirections = mutableStateListOf<Int>()
    var returningFrom by mutableIntStateOf(0)

    fun prepareUndo() {
        returningFrom = exitDirections.removeLastOrNull() ?: 0
    }
}

/** How many cards the stack shows at most (front + cards behind). */
private const val MAX_VISIBLE_CARDS = 4

/** Each level back is this much smaller... */
private const val CARD_SHRINK_PER_LEVEL = 0.04f

/** ...and peeks this much above the card in front of it (all levels fit in the stack's top margin). */
private val CARD_PEEK = 8.dp

/** Opacity of the backmost visible card; cards in between fade linearly from the front's 1. */
private const val BACK_CARD_ALPHA = 0.5f

/**
 * Opacity for a (possibly animating, fractional) depth: 1 at the front, [BACK_CARD_ALPHA] at the
 * last visible level, then 0 one level further, where new cards fade in from.
 */
private fun depthAlpha(depth: Float): Float {
    val last = (MAX_VISIBLE_CARDS - 1).toFloat()
    val d = depth.coerceIn(0f, MAX_VISIBLE_CARDS.toFloat())
    return if (d <= last) 1f - (1f - BACK_CARD_ALPHA) * (d / last)
    else BACK_CARD_ALPHA * (MAX_VISIBLE_CARDS - d)
}

@Composable
private fun EventCardStack(
    events: List<EventCardUi>,
    undo: CardStackUndo,
    playDealIn: Boolean,
    onDealInPlayed: () -> Unit,
    onSwipeLeft: (EventCardUi) -> Unit,
    onSwipeRight: (EventCardUi) -> Unit,
    /** Shown when there are no cards left. */
    emptyContent: @Composable () -> Unit = {},
    modifier: Modifier = Modifier
) {
    // Deal-in: 1 = off-screen to the left, 0 = in place. Index 0 = backmost, last = front.
    val deal = remember { List(MAX_VISIBLE_CARDS) { Animatable(if (playDealIn) 1f else 0f) } }
    val hasCards = events.isNotEmpty()
    var heartTrigger by remember { mutableLongStateOf(0L) }
    // False only during the first composition: cards shown at start don't animate in from the back
    var stackShown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { stackShown = true }

    // How far the front card is dragged toward a swipe (0..1); cards behind move forward with it
    val dragProgress = remember { mutableFloatStateOf(0f) }
    // Cards already swiped (and handed to the ViewModel) that are still flying off screen
    val flyingCards = remember { mutableStateListOf<FlyingCard>() }
    // Each card's animated depth, kept here so a swipe can hand the stack over without a jump
    val depthAnims = remember { HashMap<String, Animatable<Float, AnimationVector1D>>() }
    val scope = rememberCoroutineScope()

    // Not keyed on playDealIn: flipping it when done must not cancel the animation
    LaunchedEffect(hasCards) {
        if (!playDealIn || !hasCards) return@LaunchedEffect
        deal.mapIndexed { i, layer ->
            launch {
                delay(i * 90L)
                layer.animateTo(0f, spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessLow))
            }
        }.joinAll()
        onDealInPlayed()
    }

    Column(modifier = modifier) {
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            val widthPx = constraints.maxWidth.toFloat()
            fun Modifier.dealt(layer: Int) = graphicsLayer {
                val t = deal[layer].value
                translationX = -t * widthPx * 1.2f
                rotationZ = -t * 15f
            }

            // pile: up to MAX_VISIBLE_CARDS real cards, drawn back to front.
            // Each card animates to its depth, so after a swipe the others move forward
            // and a new card fades in at the back. Fewer events = fewer cards.
            val visible = events.take(MAX_VISIBLE_CARDS)
            val peekPx = with(LocalDensity.current) { CARD_PEEK.toPx() }
            for (depth in visible.indices.reversed()) {
                val event = visible[depth]
                key(event.id) {
                    // Undo: the card comes back at the front, flying in from the side it left
                    val enterFrom = if (stackShown && depth == 0) undo.returningFrom else 0
                    // Cards present at first display start in place; later ones come from behind the stack
                    val animatedDepth = depthAnims.getOrPut(event.id) {
                        Animatable(if (stackShown && enterFrom == 0) MAX_VISIBLE_CARDS.toFloat() else depth.toFloat())
                    }
                    if (enterFrom != 0) LaunchedEffect(Unit) { undo.returningFrom = 0 }
                    LaunchedEffect(depth) {
                        animatedDepth.animateTo(depth.toFloat(), spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow))
                    }
                    SwipeableEventCard(
                        event = event,
                        interactive = depth == 0,
                        exitDistancePx = widthPx * 1.5f,
                        enterFrom = enterFrom,
                        onDragProgress = { dragProgress.floatValue = it },
                        onSwipeCommitted = { direction, releaseX ->
                            undo.exitDirections.add(direction)
                            if (direction > 0) heartTrigger = System.currentTimeMillis()
                            // The swiped card keeps flying as a ghost on top; the stack moves on right away,
                            // so the next card can be swiped while this one is still in the air.
                            flyingCards.add(FlyingCard(event, direction, releaseX))
                            val progress = dragProgress.floatValue
                            dragProgress.floatValue = 0f
                            depthAnims.remove(event.id)
                            scope.launch {
                                // Keep the cards behind where the drag already moved them, then let them settle
                                visible.drop(1).forEachIndexed { i, other ->
                                    depthAnims[other.id]?.let { it.snapTo((it.value - progress).coerceAtLeast(i.toFloat())) }
                                }
                            }
                            if (direction > 0) onSwipeRight(event) else onSwipeLeft(event)
                        },
                        modifier = Modifier
                            .dealt(MAX_VISIBLE_CARDS - 1 - depth)
                            .graphicsLayer {
                                // Cards behind move forward (at most one level) as the front card is dragged
                                val d = if (depth == 0) animatedDepth.value
                                else (animatedDepth.value - dragProgress.floatValue).coerceAtLeast(depth - 1f)
                                val scale = 1f - CARD_SHRINK_PER_LEVEL * d
                                transformOrigin = TransformOrigin(0.5f, 0f)
                                scaleX = scale
                                scaleY = scale
                                translationY = -d * peekPx
                                alpha = depthAlpha(d)
                            }
                            .padding(horizontal = 16.dp)
                            .padding(top = 24.dp, bottom = 0.dp)
                            .fillMaxSize()
                    )
                }
            }

            // Nothing left: show the empty state once the deck has stayed empty for a moment,
            // so it appears after the last card's flight and never flashes while events are loading
            if (events.isEmpty()) {
                var showEmpty by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) {
                    delay(EMPTY_STATE_DELAY_MS)
                    showEmpty = true
                }
                if (showEmpty) emptyContent()
            }

            // Swiped cards finishing their flight, above the stack
            flyingCards.forEach { flying ->
                key("flying-" + flying.event.id + "-" + flying.id) {
                    FlyingCardOverlay(
                        flying = flying,
                        exitDistancePx = widthPx * 1.5f,
                        onFinished = { flyingCards.remove(flying) },
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .padding(top = 24.dp, bottom = 0.dp)
                            .fillMaxSize()
                    )
                }
            }

            // Heart animation overlay when liking an event
            HeartLikeBurstAnimation(triggerKey = heartTrigger)
        }
    }
}

@Composable
private fun SwipeableEventCard(
    event: EventCardUi,
    /** Width of travel for the undo fly-in. */
    exitDistancePx: Float,
    modifier: Modifier = Modifier,
    /** False for cards behind the front one: no drag, no tap, hidden from accessibility. */
    interactive: Boolean = true,
    /** Non-zero to fly in from that side when first shown (undo). */
    enterFrom: Int = 0,
    /** 0..1: how far the drag is toward a swipe. */
    onDragProgress: (Float) -> Unit = {},
    /**
     * Called once, on release, when the drag is a swipe: -1 left, +1 right, with where the card was,
     * so the caller can finish the flight and move on to the next card immediately.
     */
    onSwipeCommitted: (direction: Int, releaseX: Float) -> Unit = { _, _ -> },
) {
    val density = LocalDensity.current
    val swipeThresholdPx = with(density) { SWIPE_THRESHOLD.toPx() }
    val flingVelocityPx = with(density) { FLING_VELOCITY.toPx() }
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    // Horizontal position of the card. Drag deltas write it directly (synchronously), so a late
    // drag update can never cancel the release animation; release animations write it frame by frame.
    var offsetX by remember { mutableFloatStateOf(enterFrom * exitDistancePx) }
    var isExpanded by remember { mutableStateOf(false) }
    // True from the moment a swipe is decided: no more dragging, never reported twice
    var flying by remember { mutableStateOf(false) }
    var pastThreshold by remember { mutableStateOf(false) }
    // Finger on the card: the like/pass indicators only show then, so the bounce-back overshoot doesn't flash them
    var dragging by remember { mutableStateOf(false) }
    // The running bounce-back, cancelled if the user grabs the card again
    var settleJob by remember { mutableStateOf<Job?>(null) }

    LaunchedEffect(Unit) {
        if (enterFrom != 0) {
            animate(offsetX, 0f, animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessLow)) { v, _ -> offsetX = v }
        }
    }
    if (interactive) {
        LaunchedEffect(Unit) {
            snapshotFlow { (abs(offsetX) / swipeThresholdPx).coerceIn(0f, 1f) }.collect(onDragProgress)
        }
    }

    val dragState = rememberDraggableState { delta ->
        if (flying) return@rememberDraggableState
        offsetX += delta
        val past = abs(offsetX) > swipeThresholdPx
        if (past && !pastThreshold) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        pastThreshold = past
    }

    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = offsetX
                    rotationZ = (offsetX / 40f).coerceIn(-20f, 20f)
                }
                .then(if (interactive) Modifier else Modifier.clearAndSetSemantics {})
                .then(
                    if (!interactive) Modifier
                    else Modifier
                        .draggable(
                            state = dragState,
                            orientation = Orientation.Horizontal,
                            enabled = !flying,
                            onDragStarted = {
                                settleJob?.cancel()
                                dragging = true
                            },
                            onDragStopped = { velocity ->
                                dragging = false
                                if (flying) return@draggable
                                val x = offsetX
                                val direction = when {
                                    x > swipeThresholdPx || (velocity > flingVelocityPx && x > 0f) -> 1
                                    x < -swipeThresholdPx || (velocity < -flingVelocityPx && x < 0f) -> -1
                                    else -> 0
                                }
                                pastThreshold = false
                                if (direction == 0) {
                                    // Not far enough: bounce back to the centre
                                    settleJob = scope.launch {
                                        animate(offsetX, 0f, velocity, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium)) { v, _ -> offsetX = v }
                                    }
                                } else {
                                    flying = true
                                    onSwipeCommitted(direction, offsetX)
                                }
                            },
                        )
                        .clickable { isExpanded = !isExpanded }
                ),
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = DiscoverColors.Background,
                border = BorderStroke(1.dp, DiscoverColors.Border),
                modifier = Modifier.fillMaxSize()
            ) {
                // Tap: the info panel springs up over the photo, which darkens and slowly zooms (Tinder-style).
                // The card keeps its shape; collapsed it looks exactly like the Figma card.
                val expand by animateFloatAsState(
                    targetValue = if (isExpanded) 1f else 0f,
                    animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
                    label = "cardExpand",
                )
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    // The panel is as tall as its content (at most EXPANDED_PANEL_FRACTION of the card);
                    // closed, it's pushed down so only the top COLLAPSED_PANEL_HEIGHT shows.
                    var panelHeightPx by remember { mutableIntStateOf(0) }
                    val collapsedPx = with(LocalDensity.current) { COLLAPSED_PANEL_HEIGHT.toPx() }

                    // image-evenement: fills the whole card; closed, the white info strip covers its bottom
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clipToBounds()
                            .background(LocalSeasonColors.current.surface)
                    ) {
                        EventImage(
                            imageUrl = event.imageUrl,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    val zoom = 1f + 0.08f * expand
                                    scaleX = zoom
                                    scaleY = zoom
                                }
                        )
                        // open: the photo dims a little and a dark gradient rises from the bottom for the white text
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .graphicsLayer { alpha = (expand / 0.6f).coerceIn(0f, 1f) }
                                .background(
                                    Brush.verticalGradient(
                                        0f to Color.Black.copy(alpha = 0.15f),
                                        0.35f to Color.Black.copy(alpha = 0.25f),
                                        1f to Color.Black.copy(alpha = 0.88f),
                                    )
                                )
                        )

                        // tag-evenement, one per category; wraps before the date badge
                        FlowRow(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(start = 16.dp, top = 16.dp, end = 96.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            event.tags.forEach { tag ->
                                val spec = tag.category?.category?.sticker()
                                    ?: StickerSpec(tag.label, R.drawable.ic_lucide_map_pin, DiscoverColors.SurfaceGray)
                                CategoryTag(spec, onPhoto = true)
                            }
                        }

                        // badge-date (none for always-open places)
                        if (event.dayNumber.isNotEmpty()) Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = DiscoverColors.Background,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(end = 16.dp, top = 16.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(text = event.dayNumber, style = DiscoverTypography.Titre2)
                                Text(
                                    text = event.monthShort,
                                    style = DiscoverTypography.Corps4.copy(color = DiscoverColors.TextSecondary)
                                )
                            }
                        }
                    }

                    // infos-evenement: full height, slid down so only the collapsed strip shows; rises on tap
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .heightIn(min = COLLAPSED_PANEL_HEIGHT, max = maxHeight * EXPANDED_PANEL_FRACTION)
                            .onSizeChanged { panelHeightPx = it.height }
                            .graphicsLayer {
                                translationY = (panelHeightPx - collapsedPx).coerceAtLeast(0f) * (1f - expand)
                            }
                            // closed: the white Figma strip; open: it dissolves into the photo
                            // (dissolves in the first 40% of the opening so it never mixes with the white text)
                            .drawBehind { drawRect(Color.White.copy(alpha = (1f - expand / 0.4f).coerceIn(0f, 1f))) }
                            .padding(horizontal = 16.dp)
                    ) {
                        // keeps the space the old grab handle used, so the text stays where it was
                        Spacer(Modifier.height(14.dp))
                        // text goes from the Figma colours (on white) to white (on the dark photo)
                        // turns white while the strip dissolves and the gradient arrives, so it's always readable
                        val toWhite = ((expand - 0.1f) / 0.35f).coerceIn(0f, 1f)
                        val titleColor = lerp(DiscoverColors.TextPrimary, Color.White, toWhite)
                        val bodyColor = lerp(DiscoverColors.TextSecondary, Color.White.copy(alpha = 0.9f), toWhite)
                        Column(
                            modifier = Modifier.padding(bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = event.title,
                                style = DiscoverTypography.Titre1.copy(color = titleColor),
                                maxLines = if (isExpanded) 2 else 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            CardInfoRow(R.drawable.ic_lucide_calendar, event.dateLabel, bodyColor)
                            CardInfoRow(R.drawable.ic_lucide_map_pin, event.locationLabel, bodyColor)
                            // Below the closed strip: price and description fade and rise in as the panel opens
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.graphicsLayer {
                                    alpha = ((expand - 0.3f) / 0.7f).coerceIn(0f, 1f)
                                    translationY = 24.dp.toPx() * (1f - expand)
                                }
                            ) {
                                if (event.priceLabel != null) CardInfoRow(R.drawable.ic_lucide_dollar_sign, event.priceLabel, bodyColor, iconSize = 14.dp)
                                // On the darkened photo: white text, and dark rings to separate the circles
                                event.interested?.let {
                                    InterestedPeople(it, Modifier.padding(top = 4.dp), nameColor = titleColor, secondaryColor = bodyColor, ring = Color.Black.copy(alpha = 0.6f))
                                }
                                if (event.description.isNotEmpty()) {
                                    Text(
                                        text = event.description,
                                        style = DiscoverTypography.Corps3.copy(color = bodyColor),
                                        modifier = Modifier.padding(top = 8.dp),
                                        maxLines = 10,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Like (right) / pass (left) indicators grow while the finger drags the card;
            // hidden during the bounce-back and once the card flies off.
            // The drag position is read inside DragIndicators, so a drag only redraws them, not the whole card.
            DragIndicators(progress = { if (dragging && !flying) offsetX / swipeThresholdPx else 0f })
        }
    }
}

/** The like heart (drag right) or pass cross (drag left); [progress] is read here so only this redraws during a drag. */
@Composable
private fun BoxScope.DragIndicators(progress: () -> Float) {
    val p = progress()
    if (p > 0f) {
        CardDragHeartIndicator(
            progress = p,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(20.dp)
        )
    } else if (p < 0f) {
        CardDragPassIndicator(
            progress = -p,
            modifier = Modifier.padding(20.dp)
        )
    }
}

/** How long the deck must stay empty before the empty state shows. */
private const val EMPTY_STATE_DELAY_MS = 350L

/** End of the deck. [filtered]: a category filter emptied it, so the action shows all events instead of the favourites. */
@Composable
private fun EmptyDeck(filtered: Boolean, avatar: Avatar, onAction: () -> Unit) {
    AnimatedEmptyState(
        avatar = avatar,
        title = if (filtered) "Rien de plus ici" else "Tu as tout vu !",
        message = if (filtered) "Plus d'événements dans cette catégorie pour l'instant. Jette un œil aux autres !"
        else "Tu as parcouru tous les événements du moment. Tes coups de cœur t'attendent dans Favoris.",
        actionLabel = if (filtered) "Voir tous les événements" else "Voir mes favoris",
        onAction = onAction,
    )
}

/** A card that was swiped and is finishing its flight off screen. [id] tells apart repeated swipes of the same event (undo). */
private class FlyingCard(val event: EventCardUi, val direction: Int, val fromX: Float) {
    val id = nextId++

    private companion object {
        var nextId = 0L
    }
}

/** Draws [flying] as a non-interactive card flying from where it was released to off screen, then calls [onFinished]. */
@Composable
private fun FlyingCardOverlay(
    flying: FlyingCard,
    exitDistancePx: Float,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var x by remember { mutableFloatStateOf(flying.fromX) }
    LaunchedEffect(Unit) {
        try {
            animate(x, flying.direction * exitDistancePx, animationSpec = tween(durationMillis = 220, easing = FastOutLinearInEasing)) { v, _ -> x = v }
        } finally {
            onFinished()
        }
    }
    Box(
        modifier = modifier
            .graphicsLayer {
                translationX = x
                rotationZ = (x / 40f).coerceIn(-20f, 20f)
            }
    ) {
        SwipeableEventCard(
            event = flying.event,
            interactive = false,
            exitDistancePx = exitDistancePx,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

/** One icon + text line of the info panel (date, address, price). */
@Composable
private fun CardInfoRow(
    @DrawableRes iconRes: Int,
    text: String,
    color: Color = DiscoverColors.TextSecondary,
    iconSize: Dp = 16.dp,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(iconSize)
        )
        Text(
            text = text,
            style = DiscoverTypography.Corps3.copy(color = color),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** The event photo (shared [EventPhoto]) with the Figma card placeholder: icon + "Image de l'événement". */
@Composable
private fun EventImage(imageUrl: String?, modifier: Modifier = Modifier) {
    EventPhoto(
        imageUrl = imageUrl,
        modifier = modifier,
        placeholder = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_lucide_image),
                    contentDescription = null,
                    tint = DiscoverColors.TextMuted,
                    modifier = Modifier.size(40.dp)
                )
                Text(
                    text = "Image de l'événement",
                    style = DiscoverTypography.Corps4.copy(color = DiscoverColors.TextMuted)
                )
            }
        },
    )
}

/** Height of the info strip when the card is closed (title, date, address). */
private val COLLAPSED_PANEL_HEIGHT = 106.dp

/** Share of the card the info panel covers when opened. */
private const val EXPANDED_PANEL_FRACTION = 0.62f

/** Figma "main-bye": the yellow waving hand, growing while dragging left; the like heart's size, mirroring it. */
@Composable
private fun CardDragPassIndicator(progress: Float, modifier: Modifier = Modifier) {
    val p = progress.coerceIn(0f, 1f)
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Image(
            painter = painterResource(R.drawable.ic_hand_bye),
            contentDescription = "Passer",
            modifier = Modifier
                .size(220.dp)
                .scale(0.4f + 0.6f * p)
                .alpha(p)
        )
    }
}

/** Drag this far (or fling faster than [FLING_VELOCITY]) to swipe. */
private val SWIPE_THRESHOLD = 120.dp

/** Release speed (per second) that swipes even before [SWIPE_THRESHOLD]. */
private val FLING_VELOCITY = 1000.dp

@Composable
private fun DiscoverBottomBar(
    activeTab: MainTab,
    onSelectTab: (MainTab) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        HorizontalDivider(thickness = 1.dp, color = DiscoverColors.Border)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(70.dp)
                .background(DiscoverColors.Background)
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MainTab.entries.forEach { tab ->
                val isSelected = tab == activeTab
                val tint = if (isSelected) DiscoverColors.PrimaryAccent else DiscoverColors.TextSecondary
                val icon = when (tab) {
                    MainTab.DECOUVRIR -> R.drawable.ic_lucide_search
                    MainTab.FAVORIS -> if (isSelected) R.drawable.ic_lucide_heart_filled else R.drawable.ic_lucide_heart
                    MainTab.PASSEPORT -> R.drawable.ic_passport
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(role = Role.Tab) { onSelectTab(tab) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
                ) {
                    Icon(
                        painter = painterResource(icon),
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = tab.label,
                        style = (if (isSelected) DiscoverTypography.Titre4 else DiscoverTypography.Corps4)
                            .copy(color = tint),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun DiscoverScreenPreview() {
    DiscoverScreen(
        uiState = DiscoverUiState(
            events = listOf(
                EventCardUi(
                    id = "1",
                    title = "Concert Jazz en Plein Air",
                    tags = listOf(EventTag("Musique", EventCategory.MUSIQUE), EventTag("Gastronomie", EventCategory.GASTRONOMIE)),
                    dayNumber = "12",
                    monthShort = "Juin",
                    dateLabel = "Samedi 12 Juin à 20:00",
                    locationLabel = "Parc de la Tête d'Or, Lyon",
                    description = "Venez profiter d'une soirée exceptionnelle sous les étoiles avec les meilleurs artistes de jazz locaux.",
                    priceLabel = "Gratuit"
                )
            )
        ),
        onSelectCategory = {},
        onSwipeLeft = {},
        onSwipeRight = {},
        onPreviousCard = {},
        onSelectTab = {}
    )
}
