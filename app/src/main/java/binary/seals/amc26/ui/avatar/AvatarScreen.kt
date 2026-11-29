package binary.seals.amc26.ui.avatar

import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.animation.Crossfade
import kotlin.math.absoluteValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.BoxWithConstraints
import binary.seals.amc26.ui.passport.grayscale
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.Image
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.zIndex
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import binary.seals.amc26.model.Avatar
import binary.seals.amc26.model.Event
import binary.seals.amc26.model.Item
import binary.seals.amc26.model.Slot
import binary.seals.amc26.ui.components.ScreenHeader
import binary.seals.amc26.ui.liked.EventDetailScreen
import binary.seals.amc26.ui.theme.IconMuted
import binary.seals.amc26.ui.theme.LocalSeasonColors
import binary.seals.amc26.ui.theme.Outline
import binary.seals.amc26.ui.theme.SurfaceMuted
import binary.seals.amc26.ui.theme.TextSecondary
import kotlinx.coroutines.launch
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
import androidx.compose.runtime.DisposableEffect
import binary.seals.amc26.R

/** Figma "carrousel-avatar" order; swiping loops Harfang → Orignal → Castor → Tamia → Harfang. */
private val ANIMALS = listOf(
    "Harfang des neiges",
    "Orignal",
    "Castor",
    "Tamia rayé",
)

private enum class CustomizationTab(
    val label: String,
    val slots: List<Slot>,
) {
    THEME("Thème", listOf(Slot.BACKGROUND)),
    VISAGE("Visage", listOf(Slot.FACE)),
    VETEMENTS("Vêtements", listOf(Slot.TOP)),
    OBJETS("Objets", listOf(Slot.HAT, Slot.ACCESSORY));
}

/** The selected tab: the theme's color at 15% on white (orange gives the design system's OrangeTint). */
private const val SELECTED_TAB_TINT = 0.15f

/** How far the tab bar's shadow reaches above and below it. */
private val TAB_BAR_SHADOW = 8.dp

@Composable
fun AvatarScreen(
    state: AvatarUiState,
    onEquip: (itemId: String) -> Unit,
    onUnequip: (slot: Slot) -> Unit,
    onSelectAnimal: (animal: String) -> Unit,
    onClose: () -> Unit,
    onMessageShown: () -> Unit,
    modifier: Modifier = Modifier,
    /** Called when the editor goes away: what was new has now been seen. */
    onWardrobeSeen: () -> Unit = {},
) {
    BackHandler(onBack = onClose)
    // Tags stay up while the editor is open, so the player can find every new item, and clear once they leave
    val wardrobeSeen by rememberUpdatedState(onWardrobeSeen)
    DisposableEffect(Unit) { onDispose { wardrobeSeen() } }

    val snackbarHostState = remember { SnackbarHostState() }
    // The locked item whose card is open, and the event its card's button opened
    var lockedItem by remember { mutableStateOf<Item?>(null) }
    var openEvent by remember { mutableStateOf<Event?>(null) }
    BackHandler(enabled = openEvent != null) { openEvent = null }

    LaunchedEffect(state.message) {
        state.message?.let { msg ->
            val text = when (msg) {
                AvatarMessage.ItemLocked -> "Cet élément est verrouillé. Explore la ville pour le débloquer !"
                AvatarMessage.UnknownItem -> "Élément inconnu"
                AvatarMessage.AlreadyVisited -> "Lieu déjà visité"
                AvatarMessage.InvalidQr -> "Ce QR code n'est pas un tampon AMC"
                AvatarMessage.UnknownPlace -> "Ce lieu n'est pas dans l'application"
                is AvatarMessage.DemoReady -> "Prêt ! Scanne « ${msg.eventTitle} » pour compléter le passeport."
                AvatarMessage.DemoReset -> "Progression réinitialisée"
                AvatarMessage.NothingLeftToVisit -> "Tous les lieux ont été visités !"
                AvatarMessage.LoadFailed -> "Erreur de chargement"
            }
            snackbarHostState.showSnackbar(text)
            onMessageShown()
        }
    }

    // The event a locked item's card opened goes over the editor, which keeps its tab and scroll underneath
    Box(modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = Color.White,
            // MainActivity's scaffold already keeps clear of the status and navigation bars, like for the other tabs
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                // carrousel-animal: header and avatars over the equipped theme ("fond-theme")
                Box(Modifier.fillMaxWidth().sharedAvatarScene()) {
                    // Picking a theme dissolves the old scene into the new one
                    Crossfade(state.avatar.equipped[Slot.BACKGROUND], Modifier.matchParentSize(), tween(450), label = "theme") { themeId ->
                        ThemeBackground(themeId, Modifier.fillMaxSize())
                    }
                    SeasonParticles(state.avatar.equipped[Slot.BACKGROUND], Modifier.matchParentSize())
                    Column {
                        Header(onClose = onClose)
                        if (!state.isLoading) {
                            AnimalCarousel(
                                avatar = state.avatar,
                                onSelectAnimal = onSelectAnimal,
                            )
                        } else {
                            // Same height as the carousel, so the scene doesn't jump when it arrives mid-animation
                            Spacer(Modifier.height(CAROUSEL_HEIGHT))
                        }
                    }
                }
                if (state.isLoading) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else {
                    CustomizationPanel(
                        items = state.items,
                        themeTint = state.avatar.equipped[Slot.BACKGROUND]?.let { itemArt(it)?.panel },
                        onEquip = onEquip,
                        onUnequip = onUnequip,
                        onLockedClick = { lockedItem = it },
                        modifier = Modifier.weight(1f).swapSlideUp(),
                    )
                }
            }
        }
        openEvent?.let { event ->
            EventDetailScreen(event, onBack = { openEvent = null }, isCompleted = state.visits.any { it.event.id == event.id })
        }
    }

    lockedItem?.let { item ->
        val visitedIds = state.visits.mapTo(HashSet()) { it.event.id }
        LockedItemCard(
            item,
            unlockGuide(item.id, state.achievements, state.events, visitedIds),
            onOpenEvent = { event ->
                lockedItem = null
                openEvent = event
            },
            onDismiss = { lockedItem = null },
        )
    }
}

@Composable
private fun Header(onClose: () -> Unit) {
    ScreenHeader(
        title = "Personnaliser",
        navigation = {
            IconButton(onClick = onClose) {
                Icon(imageVector = Icons.Outlined.Close, contentDescription = "Fermer", tint = Color.Black)
            }
        },
    )
}

/** Virtual pages, so the carousel loops both ways without reaching an end. */
private const val CAROUSEL_LOOPS = 1000
/** Figma "carrousel-avatar": center mascot 230, neighbors 150 with their centers 208 apart. */
private val CENTER_SIZE = 230.dp
private val SLOT_SPACING = 208.dp
private const val SIDE_SCALE = 150f / 230f
/** The whole carousel: mascots, 8, name (20), 8, dots (8), bottom padding 16. */
private val CAROUSEL_HEIGHT = CENTER_SIZE + 8.dp + 20.dp + 8.dp + 8.dp + 16.dp

@Composable
private fun AnimalCarousel(
    avatar: Avatar,
    onSelectAnimal: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val animalIndex = ANIMALS.indexOf(avatar.animal).coerceAtLeast(0)
    val pagerState = rememberPagerState(
        initialPage = ANIMALS.size * (CAROUSEL_LOOPS / 2) + animalIndex,
        pageCount = { ANIMALS.size * CAROUSEL_LOOPS },
    )
    val coroutineScope = rememberCoroutineScope()
    val currentAnimal by rememberUpdatedState(avatar.animal)

    // Putting something on makes the mascot squash and spring back with a little wobble, like it's showing it off
    val dressUp = remember { Animatable(1f) }
    var lastOutfit by remember { mutableStateOf(avatar.equipped) }
    LaunchedEffect(avatar.equipped) {
        if (avatar.equipped == lastOutfit) return@LaunchedEffect
        lastOutfit = avatar.equipped
        dressUp.snapTo(0.88f)
        dressUp.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessMediumLow))
    }
    val selectAnimal by rememberUpdatedState(onSelectAnimal)

    // Select the animal once the carousel comes to rest on it, not on every frame of a swipe
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.collect { page ->
            val animal = ANIMALS[page % ANIMALS.size]
            if (animal != currentAnimal) selectAnimal(animal)
        }
    }

    // The animal changed from elsewhere: bring it to the center
    LaunchedEffect(animalIndex) {
        if (pagerState.settledPage % ANIMALS.size != animalIndex) {
            pagerState.animateScrollToPage(nearestPage(pagerState.currentPage, animalIndex))
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // scene-avatar
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(CENTER_SIZE),
        ) {
            HorizontalPager(
                state = pagerState,
                pageSize = PageSize.Fixed(SLOT_SPACING),
                contentPadding = PaddingValues(horizontal = (maxWidth - SLOT_SPACING) / 2),
                beyondViewportPageCount = 1,
                modifier = Modifier.fillMaxSize(),
            ) { page ->
                // Only the mascot in the middle is the one that flew in from the passport
                val sharedMascot = Modifier.sharedAvatarMascot()
                // 0 at the center, 1 once a page has slid to a neighbor's place
                val distance = (pagerState.currentPage - page + pagerState.currentPageOffsetFraction)
                    .absoluteValue.coerceIn(0f, 1f)
                val isCenter = page == pagerState.settledPage
                val scale = 1f - (1f - SIDE_SCALE) * distance
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        // Figma: tapping a side avatar brings it to the center
                        .clickable(remember { MutableInteractionSource() }, indication = null) {
                            coroutineScope.launch { pagerState.animateScrollToPage(page) }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    AvatarMascot(
                        animal = ANIMALS[page % ANIMALS.size],
                        avatar = avatar,
                        modifier = Modifier
                            .requiredSize(CENTER_SIZE)
                            .then(if (isCenter) sharedMascot else Modifier)
                            .graphicsLayer {
                                val pop = if (isCenter) dressUp.value else 1f
                                scaleX = scale * (2f - pop) // wider while squashed
                                scaleY = scale * pop
                                rotationZ = if (isCenter) (1f - pop) * -40f else 0f
                                transformOrigin = TransformOrigin(0.5f, 1f) // squash from the feet
                            },
                    )
                }
            }
        }

        // nom-animal
        Text(
            text = ANIMALS[pagerState.currentPage % ANIMALS.size],
            fontSize = 16.sp,
            lineHeight = 20.sp,
            color = Color.Black,
        )

        // pagination
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ANIMALS.indices.forEach { index ->
                val isSelected = index == pagerState.currentPage % ANIMALS.size
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(if (isSelected) LocalSeasonColors.current.secondary else Outline, CircleShape)
                        .clickable {
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(nearestPage(pagerState.currentPage, index))
                            }
                        }
                )
            }
        }
    }
}

/** The page closest to [fromPage] that shows the animal at [animalIndex], going whichever way is shorter. */
private fun nearestPage(fromPage: Int, animalIndex: Int): Int {
    var delta = (animalIndex - fromPage % ANIMALS.size).mod(ANIMALS.size)
    if (delta > ANIMALS.size / 2) delta -= ANIMALS.size
    return fromPage + delta
}

@Composable
private fun CustomizationPanel(
    items: List<ItemState>,
    themeTint: Color?,
    onEquip: (itemId: String) -> Unit,
    onUnequip: (slot: Slot) -> Unit,
    onLockedClick: (Item) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Only items with a drawing are shown; a tab with none of those (e.g. Thème for now) is hidden
    val drawnItems = items.filter { itemArt(it.item.id) != null }
    val tabs = CustomizationTab.entries.filter { tab -> drawnItems.any { it.item.slot in tab.slots } }
        .ifEmpty { CustomizationTab.entries }
    // Opens on the newest win, so the first thing the player sees is what they just earned
    var chosenTab by rememberSaveable {
        mutableStateOf(tabs.firstOrNull { tab -> drawnItems.any { it.isNew && it.item.slot in tab.slots } } ?: CustomizationTab.THEME)
    }
    val selectedTab = if (chosenTab in tabs) chosenTab else tabs.first()

    Column(
        modifier = modifier
            .fillMaxWidth()
            // The equipped theme tints the item grid and the selected tab joined to it; the tab bar stays grey
            .background(themeTint ?: SurfaceMuted),
    ) {
        // onglets: the selected tab is a light tint of the theme's color, with its label and a full-width underline
        val accent = LocalSeasonColors.current.secondary
        val selectedTabBackground = lerp(Color.White, accent, SELECTED_TAB_TINT)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                // Above the grid below, so the bar's shadow falls on it
                .zIndex(1f)
                .drawBehind {
                    val depth = TAB_BAR_SHADOW.toPx()
                    val shade = Color.Black.copy(alpha = 0.12f)
                    drawRect(
                        Brush.verticalGradient(listOf(Color.Transparent, shade), startY = -depth, endY = 0f),
                        topLeft = Offset(0f, -depth),
                        size = Size(size.width, depth),
                    )
                    drawRect(
                        Brush.verticalGradient(listOf(shade, Color.Transparent), startY = size.height, endY = size.height + depth),
                        topLeft = Offset(0f, size.height),
                        size = Size(size.width, depth),
                    )
                }
                .background(SurfaceMuted),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            tabs.forEach { tab ->
                val isSelected = tab == selectedTab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .then(if (isSelected) Modifier.background(selectedTabBackground) else Modifier)
                        .clickable { chosenTab = tab },
                    contentAlignment = Alignment.Center,
                ) {
                    val newCount = drawnItems.count { it.isNew && it.item.slot in tab.slots }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = tab.label,
                            fontSize = 14.sp,
                            lineHeight = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isSelected) accent else TextSecondary,
                            textAlign = TextAlign.Center,
                        )
                        if (newCount > 0) NewCountDot(newCount, accent)
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(3.dp)
                            .background(
                                color = if (isSelected) accent else Color.Transparent,
                                shape = RoundedCornerShape(2.dp),
                            )
                    )
                }
            }
        }

        // grille-items
        val currentItems = drawnItems.filter { selectedTab.slots.contains(it.item.slot) }
        val unlockedItems = currentItems.filter { it.isUnlocked }
        val lockedItems = currentItems.filter { !it.isUnlocked }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            // Unlocked Section Header
            item(span = { GridItemSpan(2) }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Disponibles",
                        fontSize = 14.sp,
                        lineHeight = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.Black,
                    )
                    Text(
                        text = "${unlockedItems.size}",
                        fontSize = 12.sp,
                        lineHeight = 15.sp,
                        color = TextSecondary,
                    )
                }
            }

            // Unlocked Items
            items(unlockedItems, key = { it.item.id }) { itemState ->
                UnlockedItemTile(
                    itemState = itemState,
                    onClick = {
                        if (itemState.isEquipped) {
                            onUnequip(itemState.item.slot)
                        } else {
                            onEquip(itemState.item.id)
                        }
                    },
                )
            }

            // Locked Section Header (if any)
            if (lockedItems.isNotEmpty()) {
                item(span = { GridItemSpan(2) }) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "À débloquer",
                                fontSize = 14.sp,
                                lineHeight = 17.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.Black,
                            )
                            Text(
                                text = "${lockedItems.size}",
                                fontSize = 12.sp,
                                lineHeight = 15.sp,
                                color = TextSecondary,
                            )
                        }
                        Text(
                            text = "Participe à des événements pour gagner plus d'items.",
                            fontSize = 12.sp,
                            lineHeight = 15.sp,
                            color = TextSecondary,
                        )
                    }
                }

                // Locked Items
                items(lockedItems, key = { it.item.id }) { itemState ->
                    LockedItemTile(
                        itemState = itemState,
                        onClick = { onLockedClick(itemState.item) },
                    )
                }
            }
        }
    }
}

@Composable
private fun UnlockedItemTile(
    itemState: ItemState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // A new item pops in with a bounce, once
    val pop = remember { Animatable(if (itemState.isNew) 0.6f else 1f) }
    LaunchedEffect(Unit) {
        if (pop.value < 1f) pop.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow))
    }
    val accent = LocalSeasonColors.current.secondary
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // apercu-item
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
                .graphicsLayer {
                    scaleX = pop.value
                    scaleY = pop.value
                }
                .background(if (itemState.isNew) lerp(Color.White, accent, 0.06f) else Color.White, RoundedCornerShape(12.dp))
                .border(
                    width = if (itemState.isEquipped || itemState.isNew) 2.dp else 1.dp,
                    color = when {
                        itemState.isEquipped -> accent
                        itemState.isNew -> accent.copy(alpha = 0.5f)
                        else -> Outline
                    },
                    shape = RoundedCornerShape(12.dp),
                ),
            contentAlignment = Alignment.Center,
        ) {
            itemArt(itemState.item.id)?.let { ItemPicture(it, locked = false) }
            if (itemState.isNew) {
                NewItemShine(Modifier.matchParentSize())
                NewTag(Modifier.align(Alignment.TopStart).padding(8.dp))
            }

            // badge-selection
            if (itemState.isEquipped) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(24.dp)
                        .background(LocalSeasonColors.current.secondary, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = "Sélectionné",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }

        // Libellé
        Text(
            text = itemState.item.name,
            fontSize = 14.sp,
            lineHeight = 17.sp,
            color = Color.Black,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** "Nouveau" pill on a tile: the theme's color, with sparkles. */
@Composable
private fun NewTag(modifier: Modifier = Modifier) {
    val accent = LocalSeasonColors.current.secondary
    // A gentle breathing, so the eye lands on it without it shouting
    val breath by rememberInfiniteTransition(label = "newTag").animateFloat(
        initialValue = 1f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(700, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "newTagScale",
    )
    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = breath
                scaleY = breath
            }
            .background(accent, RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_lucide_sparkles),
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(11.dp),
        )
        Text("Nouveau", fontSize = 11.sp, lineHeight = 13.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
    }
}

/** A light band sweeping across a new item's tile now and then, like a freshly unwrapped card. */
@Composable
private fun NewItemShine(modifier: Modifier = Modifier) {
    val sweep by rememberInfiniteTransition(label = "shine").animateFloat(
        initialValue = -1f,
        targetValue = 2.5f, // past 1 = a pause off-tile between sweeps
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing)),
        label = "shineSweep",
    )
    Box(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .drawBehind {
                val band = size.width * 0.45f
                val x = sweep * size.width
                drawRect(
                    Brush.linearGradient(
                        listOf(Color.Transparent, Color.White.copy(alpha = 0.7f), Color.Transparent),
                        start = Offset(x - band, 0f),
                        end = Offset(x, size.height),
                    )
                )
            }
    )
}

/** How many new items a tab holds. */
@Composable
private fun NewCountDot(count: Int, color: Color) {
    Box(
        modifier = Modifier
            .size(18.dp)
            .background(color, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text("$count", fontSize = 10.sp, lineHeight = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
    }
}

@Composable
private fun LockedItemTile(
    itemState: ItemState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // apercu-item
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
                .background(Color.White, RoundedCornerShape(12.dp))
                .border(1.dp, Outline, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) {
            // Figma "Etat=Silhouette": the grey drawing alone says the item is locked
            itemArt(itemState.item.id)?.let { ItemPicture(it, locked = true) }
        }

        // Libellé
        Text(
            text = itemState.item.name,
            fontSize = 14.sp,
            lineHeight = 17.sp,
            color = IconMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/**
 * The item's drawing: clothing 110x92 centered as in the Figma (grey silhouette while [locked]),
 * themes as a scene filling the tile (greyed out while [locked]). [scale] enlarges both, for a bigger tile.
 */
@Composable
internal fun ItemPicture(art: ItemArt, locked: Boolean, modifier: Modifier = Modifier, scale: Float = 1f) {
    if (art.fillsTile) {
        Image(
            painter = painterResource(art.color),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(12.dp * scale))
                .then(if (locked) Modifier.grayscale().alpha(0.5f) else Modifier),
        )
    } else {
        Image(
            painter = painterResource(if (locked) art.silhouette ?: art.color else art.color),
            contentDescription = null,
            modifier = modifier.size(width = 110.dp * scale, height = 92.dp * scale),
        )
    }
}
