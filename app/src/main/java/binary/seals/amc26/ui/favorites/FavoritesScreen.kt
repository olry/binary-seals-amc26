package binary.seals.amc26.ui.favorites

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import binary.seals.amc26.ui.components.stickers
import binary.seals.amc26.ui.components.CategoryTag
import binary.seals.amc26.R
import binary.seals.amc26.model.Avatar
import binary.seals.amc26.model.Event
import binary.seals.amc26.model.EventType
import binary.seals.amc26.ui.components.AnimatedEmptyState
import binary.seals.amc26.ui.components.EventPhoto
import binary.seals.amc26.ui.components.ScreenHeader
import binary.seals.amc26.ui.discover.EventCategory
import binary.seals.amc26.ui.liked.EventDetailScreen
import binary.seals.amc26.ui.passport.PassportBadge
import binary.seals.amc26.ui.passport.StampBadge
import binary.seals.amc26.ui.passport.badgeFor
import binary.seals.amc26.ui.theme.HeartRed
import binary.seals.amc26.ui.theme.LocalSeasonColors
import binary.seals.amc26.ui.theme.Outline
import binary.seals.amc26.ui.theme.SurfaceMuted
import binary.seals.amc26.ui.theme.TagBlue
import binary.seals.amc26.ui.theme.TagGreen
import binary.seals.amc26.ui.theme.TagPink
import binary.seals.amc26.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private val Pill = RoundedCornerShape(999.dp)

/** How long the scanner stays up to show a successful scan. */
private const val SCAN_SUCCESS_MOMENT_MS = 650L

/** Section keys, kept apart from event ids. */
private const val KEY_THIS_WEEK = "section:this-week"
private const val KEY_LATER = "section:later"
private const val KEY_DONE = "section:done"

/** Slow, soft glide so a stamped card visibly travels down to Complétés instead of jumping. */
private val GlideSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessVeryLow, visibilityThreshold = IntOffset(1, 1))


@Composable
fun FavoritesScreen(
    state: FavoritesUiState,
    onFilter: (EventCategory) -> Unit,
    onRemove: (String) -> Unit,
    onOpen: (eventId: String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    onStartScan: () -> Unit = {},
    onStopScan: () -> Unit = {},
    onQrScanned: (String) -> Unit = {},
    /** Opens the Découvrir tab (from the empty state). */
    onDiscover: () -> Unit = {},
    onScanFeedbackShown: () -> Unit = {},
    onCelebrationShown: () -> Unit = {},
    /** The list played the stamp on a card: it can move down to Complétés. */
    onSettled: (eventId: String) -> Unit = {},
    /** Shown in the empty state. */
    avatar: Avatar = Avatar(),
) {
    // The scanner stays up a moment after a successful scan, so its success animation can play
    var scannerVisible by remember { mutableStateOf(false) }
    LaunchedEffect(state.isScanning) {
        if (state.isScanning) {
            scannerVisible = true
        } else if (scannerVisible) {
            val succeeded = state.scanFeedback is ScanFeedback.Stamped || state.scanFeedback is ScanFeedback.AlreadyStamped
            if (succeeded) delay(SCAN_SUCCESS_MOMENT_MS)
            scannerVisible = false
            onScanFeedbackShown()
        }
    }
    if (scannerVisible) {
        QrScannerOverlay(
            onDismiss = onStopScan,
            onQrCodeScanned = onQrScanned,
            eventIdHint = state.selectedId,
            eventTitle = state.selected?.title,
            feedback = state.scanFeedback,
            onFeedbackShown = onScanFeedbackShown,
        )
    }

    // Kept above the detail screen so the list comes back where it was
    val listState = rememberLazyListState()

    val selected = state.selected
    if (selected != null) {
        BackHandler(onBack = onClose)
        EventDetailScreen(
            event = selected,
            onBack = onClose,
            modifier = modifier,
            isCompleted = selected.id in state.completedEventIds,
            onStartScan = onStartScan,
            // the stamp lands once the scanner has closed
            celebrate = state.justStampedId == selected.id && !scannerVisible,
            onCelebrationShown = onCelebrationShown,
        )
        return
    }

    // Entrance plays once per visit to the tab: only for cards shown right after opening, never again on scroll
    val entrance = remember { ListEntrance() }
    LaunchedEffect(Unit) {
        delay(ListEntrance.WINDOW_MS)
        entrance.windowOpen = false
    }

    // A card waiting for its stamp might be off screen (e.g. scanned from the header): bring it into view first
    // ...and only once the scanner and the "Nouveau badge !" screen are gone, so the stamp is seen
    val celebrating = !scannerVisible && !state.isLoading && state.unlocked.isEmpty()
    val nextToCelebrate = state.settlingIds.firstOrNull { id -> state.events.any { it.id == id } }
    LaunchedEffect(nextToCelebrate, celebrating) {
        if (nextToCelebrate == null || !celebrating) return@LaunchedEffect
        val keys = itemKeys(state)
        val index = keys.indexOf(nextToCelebrate)
        if (index < 0) return@LaunchedEffect
        val visible = listState.layoutInfo.visibleItemsInfo
        val fullyVisible = visible.any { info ->
            info.key == nextToCelebrate && info.offset >= 0 && info.offset + info.size <= listState.layoutInfo.viewportEndOffset
        }
        if (!fullyVisible) listState.animateScrollToItem((index - 1).coerceAtLeast(0))
    }

    // Once a card has glided down to Complétés, follow it so it lands in full view
    var followId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(followId) {
        val id = followId ?: return@LaunchedEffect
        delay(120) // let the list lay out the card at its new place
        val layout = listState.layoutInfo
        val item = layout.visibleItemsInfo.firstOrNull { it.key == id }
        if (item == null) {
            val index = itemKeys(state).indexOf(id)
            if (index >= 0) listState.animateScrollToItem(index)
        } else {
            val overflow = item.offset + item.size - (layout.viewportEndOffset - layout.afterContentPadding)
            if (overflow > 0) listState.animateScrollBy(overflow.toFloat(), tween(900, easing = FastOutSlowInEasing))
        }
        followId = null
    }
    val settleAndFollow: (String) -> Unit = { id ->
        onSettled(id)
        followId = id
    }

    Column(modifier.fillMaxSize()) {
        Header(state.events.size, state.doneCount, onStartScan = onStartScan)
        Filters(state.filter, onFilter)
        when {
            state.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            state.thisWeek.isEmpty() && state.later.isEmpty() && state.done.isEmpty() -> {
                // A filter emptied the list (there are favourites of other types) or there are none at all
                val filtered = state.filter != EventCategory.TOUS && state.events.isNotEmpty()
                AnimatedEmptyState(
                    avatar = avatar,
                    title = if (filtered) "Rien dans cette catégorie" else "Pas encore de coups de cœur",
                    message = if (filtered) "Aucun favori de ce type pour l'instant. Tes autres coups de cœur sont dans Tous."
                    else "Swipe à droite les événements qui te plaisent dans Découvrir, ils t'attendront ici.",
                    actionLabel = if (filtered) "Voir tous mes favoris" else "Découvrir des événements",
                    onAction = { if (filtered) onFilter(EventCategory.TOUS) else onDiscover() },
                )
            }
            else -> LazyColumn(
                Modifier.fillMaxSize(),
                state = listState,
                contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val cards = Cards(state.completedEventIds, state.settlingIds, celebrating, entrance, onOpen, onRemove, settleAndFollow)
                section(KEY_THIS_WEEK, { SectionTitle("Cette semaine") }, state.thisWeek, cards)
                section(KEY_LATER, { SectionTitle("Plus tard") }, state.later, cards)
                section(KEY_DONE, { DoneTitle(state.done.size) }, state.done, cards)
            }
        }
    }
}

/** Keys of the list's items, in order, to find a card's index. */
private fun itemKeys(state: FavoritesUiState): List<String> = buildList {
    listOf(KEY_THIS_WEEK to state.thisWeek, KEY_LATER to state.later, KEY_DONE to state.done).forEach { (key, events) ->
        if (events.isNotEmpty()) {
            add(key)
            events.forEach { add(it.id) }
        }
    }
}

/** What every card in the list needs. */
private class Cards(
    val completedIds: Set<String>,
    val settlingIds: Set<String>,
    val celebrating: Boolean,
    val entrance: ListEntrance,
    val onOpen: (String) -> Unit,
    val onRemove: (String) -> Unit,
    val onSettled: (String) -> Unit,
)

private fun LazyListScope.section(
    key: String,
    title: @Composable () -> Unit,
    events: List<Event>,
    cards: Cards,
) {
    if (events.isEmpty()) return
    item(key = key) {
        Box(Modifier.animateItem(placementSpec = GlideSpec)) { title() }
    }
    itemsIndexed(events, key = { _, event -> event.id }) { index, event ->
        FavoriteCard(
            event = event,
            isCompleted = event.id in cards.completedIds,
            celebrate = event.id in cards.settlingIds && cards.celebrating,
            onCelebrated = { cards.onSettled(event.id) },
            onClick = { cards.onOpen(event.id) },
            onRemove = { cards.onRemove(event.id) },
            // animateItem: removing, filtering and moving to Complétés slide and fade instead of jumping
            modifier = Modifier
                .animateItem(placementSpec = GlideSpec)
                .slideInOnFirstShow(index, event.id, cards.entrance),
        )
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(title, fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold)
}

/** "Complétés" with a count that rolls up when a card arrives. */
@Composable
private fun DoneTitle(count: Int) {
    val accent = LocalSeasonColors.current.secondary
    Row(
        Modifier.padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(painterResource(R.drawable.ic_lucide_check), contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
        Text("Complétés", fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold)
        Box(Modifier.background(accent.copy(alpha = 0.15f), Pill).padding(horizontal = 8.dp, vertical = 2.dp)) {
            RollingNumber(count, color = accent)
        }
    }
}

/** A number that rolls up (or down) when it changes. */
@Composable
private fun RollingNumber(value: Int, color: Color, suffix: String = "") {
    AnimatedContent(
        targetState = value,
        transitionSpec = {
            val up = targetState > initialState
            (slideInVertically { if (up) it else -it } + fadeIn()) togetherWith (slideOutVertically { if (up) -it else it } + fadeOut())
        },
        label = "rolling-number",
    ) { n ->
        Text("$n$suffix", fontSize = 12.sp, lineHeight = 15.sp, fontWeight = FontWeight.Bold, color = color)
    }
}

@Composable
private fun Header(count: Int, doneCount: Int, onStartScan: () -> Unit) {
    Column {
        ScreenHeader(
            title = "Mes favoris",
            subtitle = if (count == 1) "1 événement sauvegardé" else "$count événements sauvegardés",
            action = {
                IconButton(onClick = onStartScan) {
                    Icon(
                        painter = painterResource(R.drawable.ic_camera),
                        contentDescription = "Scanner QR Code",
                        tint = LocalSeasonColors.current.secondary
                    )
                }
            },
        )
        if (count > 0) StampProgress(doneCount, count, Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp))
    }
}

/** Passport progress: a bar in the season colour that fills with a glint when a place gets stamped. */
@Composable
private fun StampProgress(done: Int, total: Int, modifier: Modifier = Modifier) {
    val accent = LocalSeasonColors.current.secondary
    val fraction by animateFloatAsState(
        if (total == 0) 0f else done.toFloat() / total,
        spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessVeryLow),
        label = "stamp-progress",
    )
    // A glint runs along the bar each time the count goes up
    val glint = remember { Animatable(1f) }
    var last by remember { mutableStateOf(done) }
    LaunchedEffect(done) {
        if (done > last) {
            glint.snapTo(0f)
            glint.animateTo(1f, tween(900, delayMillis = 250, easing = FastOutSlowInEasing))
        }
        last = done
    }
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            Modifier
                .weight(1f)
                .height(8.dp)
                .clip(Pill)
                .background(SurfaceMuted)
        ) {
            Box(
                Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(fraction)
                    .clip(Pill)
                    .background(accent)
                    .drawWithContent {
                        drawContent()
                        val g = glint.value
                        if (g in 0f..0.999f) {
                            val x = -size.width * 0.3f + g * size.width * 1.6f
                            drawRect(
                                Brush.horizontalGradient(
                                    listOf(Color.Transparent, Color.White.copy(alpha = 0.75f), Color.Transparent),
                                    startX = x - 40.dp.toPx(),
                                    endX = x + 40.dp.toPx(),
                                )
                            )
                        }
                    }
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            RollingNumber(done, color = if (done == total) accent else TextSecondary)
            Text(
                if (done == total) "/$total tamponnés 🎉" else "/$total tamponnés",
                fontSize = 12.sp,
                lineHeight = 15.sp,
                fontWeight = FontWeight.Bold,
                color = if (done == total) accent else TextSecondary,
            )
        }
    }
}

@Composable
private fun Filters(selected: EventCategory, onFilter: (EventCategory) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(start = 16.dp, top = 4.dp, end = 16.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        EventCategory.entries.forEach { category ->
            FilterChip(
                label = category.label,
                icon = category.iconRes,
                selected = selected == category,
                onClick = { onFilter(category) },
            )
        }
    }
}

/** A filter pill with its icon, like Découvrir's categories; the selected one in the season colour. */
@Composable
private fun FilterChip(label: String, @DrawableRes icon: Int, selected: Boolean, onClick: () -> Unit) {
    val content = if (selected) Color.White else TextSecondary
    Row(
        Modifier
            .clip(Pill)
            .then(
                if (selected) Modifier.background(LocalSeasonColors.current.secondary)
                else Modifier.background(LocalSeasonColors.current.surface).border(1.dp, Outline, Pill)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = content, modifier = Modifier.size(16.dp))
        Text(label, fontSize = 14.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, color = content)
    }
}

/**
 * Remembers, for one visit to the screen, which cards already played their entrance.
 * The list recreates cards that scroll back into view; without this they would animate again.
 */
private class ListEntrance {
    val played = mutableSetOf<String>()

    /** True only just after the screen opens: cards revealed later by scrolling don't animate. */
    var windowOpen = true

    /** True once per [key], and only while the window is open. */
    fun shouldPlay(key: String): Boolean = windowOpen && played.add(key)

    companion object {
        const val WINDOW_MS = 700L
    }
}

/** Slides and fades a card in from the right, staggered by [index] (capped), once per visit (see [ListEntrance]). */
@Composable
private fun Modifier.slideInOnFirstShow(index: Int, key: String, entrance: ListEntrance): Modifier {
    val play = remember { entrance.shouldPlay(key) }
    val shown = remember { Animatable(if (play) 0f else 1f) }
    if (play) {
        LaunchedEffect(Unit) {
            delay(index.coerceAtMost(8) * 55L)
            shown.animateTo(1f, spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow))
        }
    }
    return graphicsLayer {
        val t = shown.value
        alpha = t.coerceIn(0f, 1f)
        translationX = (1f - t) * 48.dp.toPx()
    }
}

/** Draws the content with its colour saturation at [saturation] (1 = normal, 0 = grayscale). Works on every API level. */
private fun Modifier.saturation(saturation: () -> Float): Modifier = drawWithCache {
    val paint = Paint()
    val matrix = ColorMatrix()
    onDrawWithContent {
        val s = saturation().coerceIn(0f, 1f)
        if (s >= 0.999f) {
            drawContent()
        } else {
            matrix.setToSaturation(s)
            paint.colorFilter = ColorFilter.colorMatrix(matrix)
            drawIntoCanvas { canvas ->
                canvas.saveLayer(Rect(Offset.Zero, size), paint)
                drawContent()
                canvas.restore()
            }
        }
    }
}

/**
 * A favourite. Stamped ones are faded to grayscale with a small orange seal on the photo.
 * On [celebrate] (just stamped), the card plays it out in place: the seal slams onto the photo with a thump
 * and a shock ring, the colour drains away under a sweep of light, then [onCelebrated] sends it down the list.
 */
@Composable
private fun FavoriteCard(
    event: Event,
    isCompleted: Boolean,
    celebrate: Boolean,
    onCelebrated: () -> Unit,
    onClick: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(12.dp)
    val accent = LocalSeasonColors.current.secondary
    val haptics = LocalHapticFeedback.current
    val settle by rememberUpdatedState(onCelebrated)

    // 0 → 1 for each beat of the stamp; already stamped cards start at the end
    val startDone = isCompleted && !celebrate
    val stamp = remember { Animatable(if (startDone) 1f else 0f) }
    val drain = remember { Animatable(if (startDone) 1f else 0f) }
    val ring = remember { Animatable(1f) }
    val bump = remember { Animatable(1f) }
    val sweep = remember { Animatable(1f) }

    LaunchedEffect(celebrate) {
        if (!celebrate) return@LaunchedEffect
        stamp.snapTo(0f)
        drain.snapTo(0f)
        delay(450) // let the list settle and the eye find the card
        launch {
            snapshotFlow { stamp.value }.first { it >= 0.92f }
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            launch { bump.snapTo(0f); bump.animateTo(1f, tween(380, easing = FastOutSlowInEasing)) }
            launch { ring.snapTo(0f); ring.animateTo(1f, tween(650, easing = FastOutSlowInEasing)) }
            launch { sweep.snapTo(0f); sweep.animateTo(1f, tween(900, delayMillis = 120, easing = LinearEasing)) }
            drain.animateTo(1f, tween(900, delayMillis = 150, easing = FastOutSlowInEasing))
        }
        stamp.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMediumLow))
        // wait for the colour to drain, then glide down to Complétés
        snapshotFlow { drain.value }.first { it >= 1f }
        delay(250)
        settle()
    }
    // Back to colour if the stamp goes away (shouldn't happen, but never leave a card gray by mistake)
    LaunchedEffect(isCompleted) {
        if (!isCompleted) {
            stamp.snapTo(0f)
            drain.snapTo(0f)
        }
    }

    // Press feedback: the card sinks a little under the finger
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(if (pressed) 0.97f else 1f, spring(stiffness = Spring.StiffnessMediumLow), label = "press")
    Row(
        modifier
            .graphicsLayer {
                // the card dips under the stamp's impact
                val impact = 1f - 0.035f * sin(PI.toFloat() * bump.value)
                scaleX = pressScale * impact
                scaleY = pressScale * impact
            }
            .fillMaxWidth()
            .clip(shape)
            .background(lerp(Color.White, DoneCard, drain.value))
            .border(1.dp, Outline.copy(alpha = 1f - 0.4f * drain.value), shape)
            .clickable(interactionSource = interaction, indication = LocalIndication.current, onClick = onClick)
            .drawWithContent {
                drawContent()
                // a sweep of light across the card as it turns gray
                val s = sweep.value
                if (s < 0.999f) {
                    val x = -size.width * 0.4f + s * size.width * 1.8f
                    drawRect(
                        Brush.linearGradient(
                            listOf(Color.Transparent, Color.White.copy(alpha = 0.7f), Color.Transparent),
                            start = Offset(x - 90.dp.toPx(), 0f),
                            end = Offset(x + 30.dp.toPx(), size.height),
                        )
                    )
                }
            }
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val badge = remember(event) { badgeFor(event) }
        Box(Modifier.size(96.dp)) {
            // Under its own badge the photo fades right out, so only the round stamp is left on the card
            val photoFade = if (badge != null) 1f else 0.3f
            EventPhoto(
                imageUrl = event.imageUrl,
                placeholderIconSize = 24.dp,
                modifier = Modifier
                    .fillMaxSize()
                    .saturation { 1f - 0.9f * drain.value }
                    .graphicsLayer { alpha = 1f - photoFade * drain.value }
                    .clip(RoundedCornerShape(8.dp))
                    .background(SurfaceMuted),
            )
            if (isCompleted && badge != null) {
                EarnedBadge(badge, stamp = { stamp.value }, ring = { ring.value }, modifier = Modifier.fillMaxSize())
            } else if (isCompleted) {
                MiniSeal(
                    stamp = { stamp.value },
                    ring = { ring.value },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = 8.dp, y = 8.dp)
                        .size(44.dp),
                )
            }
        }
        val fade = 1f - 0.4f * drain.value
        Column(
            Modifier
                .weight(1f)
                .graphicsLayer { alpha = fade },
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            // One line, always 24dp: the stickers that fit whole (a second one only if there's room), and on a
            // stamped card "Complété" in their place, as the seal lands; side by side they didn't fit and it wrapped
            Box(Modifier.fillMaxWidth().height(24.dp), contentAlignment = Alignment.CenterStart) {
                FlowRow(
                    modifier = Modifier.graphicsLayer { alpha = if (isCompleted) 1f - stamp.value.coerceIn(0f, 1f) else 1f },
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    maxLines = 1,
                ) {
                    event.stickers(max = 2).forEach { spec ->
                        CategoryTag(spec, color = lerp(spec.color, SurfaceMuted, drain.value))
                    }
                }
                if (isCompleted) {
                    Text(
                        "✓ Complété",
                        modifier = Modifier
                            .graphicsLayer {
                                alpha = stamp.value.coerceIn(0f, 1f)
                                val pop = 0.6f + 0.4f * stamp.value
                                scaleX = pop
                                scaleY = pop
                                transformOrigin = TransformOrigin(0f, 0.5f)
                            }
                            .background(accent.copy(alpha = 0.15f), Pill)
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                        fontSize = 12.sp,
                        lineHeight = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = accent,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
            Text(
                event.title,
                fontSize = 16.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = lerp(Color.Black, TextSecondary, drain.value),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Meta(R.drawable.ic_lucide_calendar, formatDate(event.startsAt))
            Meta(R.drawable.ic_lucide_map_pin, event.address)
        }
        IconButton(onClick = onRemove, modifier = Modifier.align(Alignment.Top)) {
            Icon(
                painterResource(R.drawable.ic_lucide_heart_filled),
                contentDescription = "Retirer des favoris",
                tint = lerp(HeartRed, Outline, drain.value * 0.6f),
            )
        }
    }
}

/**
 * The event's own passport badge, slammed onto the photo: [stamp] 0 → 1 brings it from big, tilted and transparent
 * to in place at a stamp's slight tilt; [ring] 0 → 1 sends a shock ring out from it as it lands.
 * The same badge the "Nouveau badge !" screen showed, so the card says which badge this place earned.
 */
@Composable
private fun EarnedBadge(badge: PassportBadge, stamp: () -> Float, ring: () -> Float, modifier: Modifier = Modifier) {
    val accent = LocalSeasonColors.current.secondary
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = ring()
            if (r < 0.999f) {
                drawCircle(
                    accent.copy(alpha = 0.55f * (1f - r)),
                    radius = size.minDimension / 2f * (1f + 1.1f * r),
                    style = Stroke(width = (3f * (1f - r) + 0.5f).dp.toPx()),
                )
            }
        }
        StampBadge(
            badge,
            96.dp,
            modifier = Modifier.graphicsLayer {
                val t = stamp()
                val scale = 1.9f - 0.9f * t
                scaleX = scale
                scaleY = scale
                rotationZ = -34f + 26f * t // lands at -8°, a little crooked like a real stamp
                alpha = (t * 2.5f).coerceIn(0f, 1f)
            },
            perforation = DoneCard,
        )
    }
}

/**
 * Small seal, in the season colour, for the photo's corner. [stamp] 0 → 1 slams it down (big, tilted and transparent → in place);
 * [ring] 0 → 1 sends a shock ring out from it as it lands.
 */
@Composable
private fun MiniSeal(stamp: () -> Float, ring: () -> Float, modifier: Modifier = Modifier) {
    val accent = LocalSeasonColors.current.secondary
    Box(modifier, contentAlignment = Alignment.Center) {
        // shock ring, drawn outside the seal's bounds
        Canvas(Modifier.fillMaxSize()) {
            val r = ring()
            if (r < 0.999f) {
                drawCircle(
                    accent.copy(alpha = 0.55f * (1f - r)),
                    radius = size.minDimension / 2f * (1f + 1.6f * r),
                    style = Stroke(width = (3f * (1f - r) + 0.5f).dp.toPx()),
                )
            }
        }
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val t = stamp()
                    val scale = 2.8f - 1.8f * t
                    scaleX = scale
                    scaleY = scale
                    rotationZ = -45f + 33f * t // lands at -12°, like the big seal
                    alpha = (t * 2.5f).coerceIn(0f, 1f)
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(Color.White)
                drawCircle(accent.copy(alpha = 0.14f))
                drawCircle(accent, style = Stroke(width = 2.5.dp.toPx()))
                drawCircle(accent, radius = size.minDimension / 2f - 5.dp.toPx(), style = Stroke(width = 1.dp.toPx()))
            }
            Icon(painterResource(R.drawable.ic_lucide_check), contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
        }
    }
}

private fun Color.compositeOverWhite(): Color = lerp(Color.White, copy(alpha = 1f), alpha)

/** Background of a stamped card, once its colour has drained. */
private val DoneCard = SurfaceMuted.copy(alpha = 0.6f).compositeOverWhite()

@Composable
private fun Meta(@DrawableRes icon: Int, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(
            painterResource(icon),
            contentDescription = null,
            tint = TextSecondary,
            modifier = Modifier.size(16.dp)
        )
        Text(text, fontSize = 14.sp, lineHeight = 17.sp, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

// java.time needs API 26, minSdk is 25
private fun formatDate(startsAt: Long?): String =
    if (startsAt == null) "Toujours ouvert"
    else SimpleDateFormat("EEE d MMM · HH'h'mm", Locale.CANADA_FRENCH).format(Date(startsAt))
