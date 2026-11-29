package binary.seals.amc26.ui.favorites

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import binary.seals.amc26.logic.AvatarManager
import binary.seals.amc26.logic.RewardManager
import binary.seals.amc26.logic.StampManager
import binary.seals.amc26.logic.StampQr
import binary.seals.amc26.logic.StampResult
import binary.seals.amc26.logic.SwipeManager
import binary.seals.amc26.model.Event
import binary.seals.amc26.model.Item
import binary.seals.amc26.model.Stamp
import binary.seals.amc26.ui.discover.EventCategory
import binary.seals.amc26.ui.passport.PassportBadge
import binary.seals.amc26.ui.passport.badgeFor
import binary.seals.amc26.ui.passport.passportBadges
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FavoritesUiState(
    val isLoading: Boolean = true,
    val events: List<Event> = emptyList(),
    val filter: EventCategory = EventCategory.TOUS,
    val now: Long = 0L,
    val selectedId: String? = null,
    val completedEventIds: Set<String> = emptySet(),
    val isScanning: Boolean = false,
    /** What the last scan did; the scanner shows it, then calls scanFeedbackShown. */
    val scanFeedback: ScanFeedback? = null,
    /** Event stamped by the last scan, for the detail screen's celebration; cleared by celebrationShown. */
    val justStampedId: String? = null,
    /**
     * Just stamped, not yet celebrated in the list: these stay where they were (in colour) so the list can play
     * the stamp on them, then [FavoritesViewModel.settled] sends them down to [done].
     */
    val settlingIds: Set<String> = emptySet(),
    /** Badges to celebrate, one per scan, oldest first. The first one is on screen until onBadgeShown. */
    val unlocked: List<BadgeUnlock> = emptyList(),
) {
    /** The event whose detail screen is open, or null for the list. */
    val selected: Event? get() = events.firstOrNull { it.id == selectedId }

    private val visible: List<Event> get() =
        if (filter == EventCategory.TOUS || filter.category == null) events
        else events.filter { filter.category in it.categories }

    private fun isDone(id: String) = id in completedEventIds && id !in settlingIds
    private val toDo: List<Event> get() = visible.filterNot { isDone(it.id) }

    /** Starts within 7 days, or always open. Stamped places move down to [done]. */
    val thisWeek: List<Event> get() = toDo.filter { (it.startsAt ?: now) < now + WEEK_MILLIS }
    val later: List<Event> get() = toDo.filter { (it.startsAt ?: now) >= now + WEEK_MILLIS }

    /** Stamped places, at the bottom of the list. */
    val done: List<Event> get() = visible.filter { isDone(it.id) }

    /** Favourites stamped (and celebrated), for the header progress. */
    val doneCount: Int get() = events.count { isDone(it.id) }

    companion object {
        const val WEEK_MILLIS = 7 * 24 * 60 * 60 * 1000L
    }
}

/** A badge earned by scanning [event], with the avatar items that scan unlocked ([event]'s prize). */
data class BadgeUnlock(val badge: PassportBadge, val event: Event, val prizes: List<Item> = emptyList())

/** Outcome of a QR scan, shown by the scanner. */
sealed interface ScanFeedback {
    data class Stamped(val eventTitle: String) : ScanFeedback
    data object AlreadyStamped : ScanFeedback

    /** A stamp code, but for another place than the one open in the detail screen. */
    data object WrongPlace : ScanFeedback

    /** Not one of our stamp codes (a menu, a URL...), or a place the app doesn't know. */
    data object NotOurCode : ScanFeedback
}

/** Events the user swiped right on. */
class FavoritesViewModel(
    private val swipeManager: SwipeManager,
    private val stampManager: StampManager? = null,
    private val rewardManager: RewardManager? = null,
    private val avatarManager: AvatarManager? = null,
    private val now: () -> Long = System::currentTimeMillis,
) : ViewModel() {
    private val _state = MutableStateFlow(FavoritesUiState())
    val state: StateFlow<FavoritesUiState> = _state.asStateFlow()

    /** Called each time the tab is shown, so new swipes show up. */
    fun load() {
        viewModelScope.launch {
            val events = swipeManager.getSavedEvents()
            val stamps = stampManager?.getStamps() ?: emptyList()
            val completed = stamps.map { it.eventId }.toSet()
            _state.update { it.copy(isLoading = false, events = events, completedEventIds = completed, now = now()) }
        }
    }

    fun onFilter(category: EventCategory) = _state.update { it.copy(filter = category) }

    fun open(eventId: String) = _state.update { it.copy(selectedId = eventId) }

    fun close() = _state.update { it.copy(selectedId = null) }

    fun startScanning() = _state.update { it.copy(isScanning = true) }

    fun stopScanning() = _state.update { it.copy(isScanning = false) }

    /**
     * A QR code was read: stamps its place if it's one of our codes (`amc26:stamp:<id>`, or a plain known event id,
     * e.g. from the simulate button) and, when a detail screen is open, the code of that very place.
     * Wrong codes keep the scanner open with a message; a stamp (or an already stamped place) closes it.
     */
    fun onQrCodeScanned(qrContent: String) {
        viewModelScope.launch {
            val s = _state.value
            val scannedId = StampQr.parse(qrContent) ?: qrContent.trim().takeIf { id -> s.events.any { it.id == id } }
            val target = s.selectedId
            var stampedId: String? = null
            var unlocked: BadgeUnlock? = null
            val before = stampManager?.getStamps().orEmpty()
            val feedback: ScanFeedback = when {
                scannedId == null -> ScanFeedback.NotOurCode
                target != null && scannedId != target -> ScanFeedback.WrongPlace
                else -> when (val result = stampManager?.stamp(scannedId)) {
                    StampResult.AlreadyStamped -> ScanFeedback.AlreadyStamped
                    StampResult.UnknownPlace -> ScanFeedback.NotOurCode
                    else -> {
                        stampedId = scannedId
                        // Our badge screen: the badge this new stamp earns, if any
                        if (result is StampResult.Stamped) unlocked = newBadge(before, result.stamp)
                        ScanFeedback.Stamped(s.events.firstOrNull { it.id == scannedId }?.title ?: "")
                    }
                }
            }
            val completed = stampManager?.getStamps()?.map { it.eventId }?.toSet()
                ?: (s.completedEventIds + listOfNotNull(stampedId))
            val done = feedback is ScanFeedback.Stamped || feedback is ScanFeedback.AlreadyStamped
            _state.update {
                it.copy(
                    completedEventIds = completed,
                    scanFeedback = feedback,
                    isScanning = if (done) false else it.isScanning,
                    justStampedId = stampedId ?: it.justStampedId,
                    settlingIds = it.settlingIds + listOfNotNull(stampedId),
                    unlocked = it.unlocked + listOfNotNull(unlocked),
                )
            }
        }
    }

    fun scanFeedbackShown() = _state.update { it.copy(scanFeedback = null) }

    fun celebrationShown() = _state.update { it.copy(justStampedId = null) }

    /** The list played the stamp on [eventId]: it can move down to the done section. */
    fun settled(eventId: String) = _state.update { it.copy(settlingIds = it.settlingIds - eventId) }
    fun onBadgeShown() = _state.update { it.copy(unlocked = it.unlocked.drop(1)) }

    /** "Porter …" on the badge screen: puts the prize [itemId] on the avatar, then closes the screen. */
    fun wear(itemId: String) {
        viewModelScope.launch { avatarManager?.equip(itemId) }
        onBadgeShown()
    }

    /**
     * The badge to celebrate for [stamp]: the event's own (every place has one, and a place stamps only once,
     * so it is always new). The any-visit badge a first scan also earns shows up in the passport without a screen.
     */
    private suspend fun newBadge(before: List<Stamp>, stamp: Stamp): BadgeUnlock? {
        val manager = stampManager ?: return null
        val event = manager.toVisits(listOf(stamp)).firstOrNull()?.event ?: return null
        // An event without a theme (shouldn't happen with events.json) still gets the any-visit badge, once
        val badge = badgeFor(event)
            ?: passportBadges.firstOrNull { it.anyVisit }?.takeIf { before.isEmpty() }
            ?: return null
        val prizes = rewardManager?.let { rewards ->
            val owned = rewards.getUnlockedItems(before).map { it.id }.toSet()
            rewards.getUnlockedItems(before + stamp).filter { it.id !in owned }
        }.orEmpty()
        return BadgeUnlock(badge, event, prizes)
    }

    /** Removing a favorite turns it into a left swipe, so it moves to Passed. */
    fun onRemove(eventId: String) {
        _state.update { s -> s.copy(events = s.events.filterNot { it.id == eventId }) }
        viewModelScope.launch { swipeManager.swipe(eventId, liked = false) }
    }

    companion object {
        fun factory(
            swipeManager: SwipeManager,
            stampManager: StampManager? = null,
            rewardManager: RewardManager? = null,
            avatarManager: AvatarManager? = null,
        ) = viewModelFactory {
            initializer { FavoritesViewModel(swipeManager, stampManager = stampManager, rewardManager = rewardManager, avatarManager = avatarManager) }
        }
    }
}
