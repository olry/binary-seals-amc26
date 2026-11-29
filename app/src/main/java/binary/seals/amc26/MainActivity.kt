package binary.seals.amc26

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Alignment
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.lifecycle.viewmodel.compose.viewModel
import binary.seals.amc26.model.Avatar
import binary.seals.amc26.model.Slot
import binary.seals.amc26.ui.avatar.AvatarScreen
import binary.seals.amc26.ui.avatar.AvatarTransition
import binary.seals.amc26.ui.avatar.AvatarViewModel
import binary.seals.amc26.ui.avatar.itemArt
import binary.seals.amc26.ui.components.AppBottomBar
import binary.seals.amc26.ui.components.BottomBarItem
import binary.seals.amc26.ui.components.LaunchSplash
import binary.seals.amc26.ui.discover.DiscoverScreen
import binary.seals.amc26.ui.discover.DiscoverViewModel
import binary.seals.amc26.ui.discover.MainTab
import binary.seals.amc26.ui.favorites.FavoritesScreen
import binary.seals.amc26.ui.favorites.FavoritesViewModel
import binary.seals.amc26.ui.passport.BadgeUnlockedScreen
import binary.seals.amc26.ui.passport.PassportScreen
import binary.seals.amc26.ui.passport.PassportViewModel
import binary.seals.amc26.ui.theme.AMC26Theme
import binary.seals.amc26.ui.theme.LocalSeasonColors
import binary.seals.amc26.ui.theme.Orange
import binary.seals.amc26.ui.theme.SeasonColors
import binary.seals.amc26.ui.theme.SeasonDecor
import binary.seals.amc26.ui.theme.SurfaceMuted
import binary.seals.amc26.ui.components.SeasonHeaderBand

/** Bottom tabs with the Figma design-system icons (Lucide). Favoris fills its heart when active. */
private enum class Tab(val item: BottomBarItem) {
    DISCOVER(BottomBarItem("Découvrir", R.drawable.ic_lucide_search)),
    LIKED(BottomBarItem("Favoris", R.drawable.ic_lucide_heart, R.drawable.ic_lucide_heart_filled)),
    PASSED(BottomBarItem("Passeport", R.drawable.ic_passport)),
}

/** The launch screen: up, opening onto the app (which shows through), then gone for the rest of the session. */
private enum class SplashPhase { SHOWING, LEAVING, GONE }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Light app on every phone: dark status/navigation bar icons even when the phone is in dark mode
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        val container = (application as AmcApplication).container
        setContent {
            // The season theme equipped on the avatar recolors some buttons and tabs (Automne and no theme keep orange)
            val savedAvatar by remember { container.avatarManager.observeAvatar() }.collectAsState(initial = null)
            val avatar = savedAvatar ?: Avatar()
            val season = avatar.equipped[Slot.BACKGROUND]?.let { itemArt(it) }
            val seasonColors = SeasonColors(
                accent = season?.accent ?: Orange,
                secondary = season?.secondary ?: Orange,
                surface = season?.panel ?: SurfaceMuted,
                decor = season?.decor ?: SeasonDecor.AUTOMNE,
            )
            AMC26Theme(seasonColors) {
                var tab by rememberSaveable { mutableStateOf(Tab.DISCOVER) }
                var splash by rememberSaveable { mutableStateOf(SplashPhase.SHOWING) }
                // Activity-scoped, so the Favoris tab and the badge screen below share it
                val favoritesVm: FavoritesViewModel = viewModel(factory = FavoritesViewModel.factory(container.swipeManager, container.stampManager, container.rewardManager, container.avatarManager))
                val favoritesState by favoritesVm.state.collectAsState()
                Box(Modifier.fillMaxSize().background(ComposeColor.White)) {
                    // The seasonal band sits under the status bar and the top of every tab; the tabs draw over it
                    SeasonHeaderBand(Modifier.align(Alignment.TopCenter))
                    Scaffold(
                        Modifier.fillMaxSize(),
                        containerColor = ComposeColor.Transparent,
                        bottomBar = {
                            AppBottomBar(
                                items = Tab.entries.map { it.item },
                                selectedIndex = tab.ordinal,
                                onSelect = { tab = Tab.entries[it] },
                            )
                        },
                    ) { padding ->
                        when (tab) {
                            Tab.DISCOVER -> {
                                // Held back while the launch screen is up, so the cards deal in where you can see them
                                if (splash != SplashPhase.SHOWING) {
                                    val vm: DiscoverViewModel = viewModel(factory = DiscoverViewModel.factory(container.swipeManager))
                                    val state by vm.state.collectAsState()
                                    DiscoverScreen(
                                        uiState = state,
                                        onSelectCategory = vm::selectCategory,
                                        onSwipeLeft = vm::swipeLeft,
                                        onSwipeRight = vm::swipeRight,
                                        onPreviousCard = vm::previousCard,
                                        onDealInPlayed = vm::dealInPlayed,
                                        onSelectTab = { mainTab ->
                                            tab = when (mainTab) {
                                                MainTab.DECOUVRIR -> Tab.DISCOVER
                                                MainTab.FAVORIS -> Tab.LIKED
                                                MainTab.PASSEPORT -> Tab.PASSED
                                            }
                                        },
                                        modifier = Modifier.padding(padding),
                                        showBottomBar = false,
                                        avatar = avatar,
                                    )
                                }
                            }
                            Tab.LIKED -> {
                                LaunchedEffect(Unit) { favoritesVm.load() }
                                FavoritesScreen(
                                    state = favoritesState,
                                    onFilter = favoritesVm::onFilter,
                                    onRemove = favoritesVm::onRemove,
                                    onOpen = favoritesVm::open,
                                    onClose = favoritesVm::close,
                                    onStartScan = favoritesVm::startScanning,
                                    onStopScan = favoritesVm::stopScanning,
                                    onQrScanned = favoritesVm::onQrCodeScanned,
                                    onDiscover = { tab = Tab.DISCOVER },
                                    onScanFeedbackShown = favoritesVm::scanFeedbackShown,
                                    onCelebrationShown = favoritesVm::celebrationShown,
                                    onSettled = favoritesVm::settled,
                                    avatar = avatar,
                                    modifier = Modifier.padding(padding),
                                )
                            }
                            Tab.PASSED -> {
                                var isEditingAvatar by rememberSaveable { mutableStateOf(false) }
                                // Made with the passport, not on tap: the editor then opens already loaded, so the
                                // card-to-editor animation has its final layout from the first frame (no jitter)
                                val avatarVm: AvatarViewModel = viewModel(
                                    factory = AvatarViewModel.factory(
                                        container.stampManager,
                                        container.rewardManager,
                                        container.avatarManager,
                                    )
                                )
                                // The avatar card grows into the editor and back (ui/avatar/AvatarTransition.kt)
                                SharedTransitionLayout {
                                    AnimatedContent(
                                        targetState = isEditingAvatar,
                                        transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(220)) },
                                        label = "passportEditor",
                                    ) { editing ->
                                        AvatarTransition(this@SharedTransitionLayout, this) {
                                            if (editing) {
                                                val avatarState by avatarVm.state.collectAsState()
                                                AvatarScreen(
                                                    state = avatarState,
                                                    onEquip = avatarVm::onEquip,
                                                    onUnequip = avatarVm::onUnequip,
                                                    onSelectAnimal = avatarVm::onSelectAnimal,
                                                    onClose = { isEditingAvatar = false },
                                                    onMessageShown = avatarVm::onMessageShown,
                                                    onWardrobeSeen = avatarVm::onWardrobeSeen,
                                                    modifier = Modifier.padding(padding),
                                                )
                                            } else {
                                                val vm: PassportViewModel = viewModel(factory = PassportViewModel.factory(container.stampManager, container.avatarManager, container.rewardManager))
                                                val state by vm.state.collectAsState()
                                                PassportScreen(
                                                    state = state,
                                                    onClose = { tab = Tab.DISCOVER },
                                                    onEditAvatar = { isEditingAvatar = true },
                                                    modifier = Modifier.padding(padding),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    // Above the scaffold, so it also covers the bottom bar
                    favoritesState.unlocked.firstOrNull()?.let { unlock ->
                        key(unlock) {
                            BadgeUnlockedScreen(
                                badge = unlock.badge,
                                event = unlock.event,
                                prizes = unlock.prizes,
                                avatar = avatar,
                                onClose = favoritesVm::onBadgeShown,
                                onWear = favoritesVm::wear,
                                onSeePassport = {
                                    favoritesVm.onBadgeShown()
                                    favoritesVm.close()
                                    tab = Tab.PASSED
                                },
                            )
                        }
                    }
                    if (splash != SplashPhase.GONE) {
                        LaunchSplash(
                            color = LocalSeasonColors.current.secondary,
                            animal = avatar.animal,
                            ready = savedAvatar != null,
                            onLeaving = { splash = SplashPhase.LEAVING },
                            onFinished = { splash = SplashPhase.GONE },
                        )
                    }
                }
            }
        }
    }
}
