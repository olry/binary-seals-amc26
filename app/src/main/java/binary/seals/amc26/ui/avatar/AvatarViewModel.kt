package binary.seals.amc26.ui.avatar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import binary.seals.amc26.logic.AvatarManager
import binary.seals.amc26.logic.DemoTools
import binary.seals.amc26.logic.EquipResult
import binary.seals.amc26.logic.RewardManager
import binary.seals.amc26.logic.StampManager
import binary.seals.amc26.logic.StampQr
import binary.seals.amc26.logic.StampResult
import binary.seals.amc26.model.AchievementProgress
import binary.seals.amc26.model.Avatar
import binary.seals.amc26.model.Event
import binary.seals.amc26.model.PassportProgress
import binary.seals.amc26.model.Slot
import binary.seals.amc26.model.Stamp
import binary.seals.amc26.model.Visit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Everything the avatar screen needs, as one [state] that updates by itself
 * whenever stamps or the avatar change (from this screen or anywhere else, e.g. a future QR scan).
 */
class AvatarViewModel(
    private val stampManager: StampManager,
    private val rewardManager: RewardManager,
    private val avatarManager: AvatarManager,
    /** Demo helpers; null in release builds, which makes the demo actions do nothing. */
    private val demoTools: DemoTools? = null,
) : ViewModel() {
    private val _state = MutableStateFlow(AvatarUiState())
    val state: StateFlow<AvatarUiState> = _state.asStateFlow()

    /** User actions run one at a time, so quick taps can't interleave. */
    private val actions = Mutex()

    /** False until the first successful load, which never celebrates (even after a failed first attempt). */
    private var hasLoaded = false

    /** True while a demo action sets up data, so the set-up itself isn't celebrated. */
    private var celebrationMuted = false

    init {
        viewModelScope.launch {
            combine(stampManager.observeStamps(), avatarManager.observeAvatar(), ::Pair)
                .collect { (stamps, avatar) ->
                    // A failure keeps the last good state and waits for the next change, instead of killing the stream.
                    val content = tryOrReport { buildContent(stamps, avatar) } ?: return@collect
                    _state.update { it.withContent(content, celebrate = hasLoaded && !celebrationMuted) }
                    hasLoaded = true
                }
        }
    }

    fun onEquip(itemId: String) = launchAction {
        when (avatarManager.equip(itemId)) {
            EquipResult.Equipped -> Unit
            EquipResult.Locked -> showMessage(AvatarMessage.ItemLocked)
            EquipResult.UnknownItem -> showMessage(AvatarMessage.UnknownItem)
        }
    }

    fun onUnequip(slot: Slot) = launchAction {
        avatarManager.unequip(slot)
    }

    /** The wardrobe was shown: everything won so far stops being new. */
    fun onWardrobeSeen() = launchAction {
        avatarManager.markSeen(_state.value.items.filter { it.isNew }.map { it.item.id })
    }

    fun onSelectAnimal(animal: String) = launchAction {
        avatarManager.selectAnimal(animal)
    }

    /** Debug: stamps the next unvisited place, until the QR scan exists. */
    fun onSimulateVisit() = launchAction {
        val event = stampManager.getUnvisitedEvents().firstOrNull()
        when {
            event == null -> showMessage(AvatarMessage.NothingLeftToVisit)
            stampManager.addStamp(event.id) == null -> showMessage(AvatarMessage.AlreadyVisited)
        }
    }

    /** A QR code was scanned: [text] is its raw content. Stamps the place it points to. */
    fun onQrScanned(text: String) = launchAction {
        val eventId = StampQr.parse(text) ?: return@launchAction showMessage(AvatarMessage.InvalidQr)
        when (stampManager.stamp(eventId)) {
            is StampResult.Stamped -> Unit
            StampResult.UnknownPlace -> showMessage(AvatarMessage.UnknownPlace)
            StampResult.AlreadyStamped -> showMessage(AvatarMessage.AlreadyVisited)
        }
    }

    /** Demo (debug builds only): empty passport, bare avatar, no pending celebration. */
    fun onDemoReset() = launchAction {
        val demo = demoTools ?: return@launchAction
        muted { demo.reset() }
        _state.update { it.copy(newlyCompleted = emptyList(), newlyUnlocked = emptyList(), newlyCompletedPassports = emptyList()) }
        showMessage(AvatarMessage.DemoReset)
    }

    /** Demo (debug builds only): stamps all but one place of [passportId], so one scan completes it on stage. */
    fun onDemoAlmostComplete(passportId: String) = launchAction {
        val demo = demoTools ?: return@launchAction
        val leftToScan = muted { demo.almostComplete(passportId) }
        showMessage(if (leftToScan != null) AvatarMessage.DemoReady(leftToScan.title) else AvatarMessage.NothingLeftToVisit)
    }

    /**
     * Runs [block] without celebrating what it changes, then waits (at most [MUTE_TIMEOUT_MS])
     * until the state shows the resulting visits and avatar.
     */
    private suspend fun <T> muted(block: suspend () -> T): T {
        celebrationMuted = true
        try {
            val result = block()
            val expectedVisits = stampManager.toVisits(stampManager.getStamps())
            val expectedAvatar = avatarManager.getAvatar()
            withTimeoutOrNull(MUTE_TIMEOUT_MS) {
                _state.first { (it.visits == expectedVisits && it.avatar == expectedAvatar) || it.message == AvatarMessage.LoadFailed }
            }
            return result
        } finally {
            celebrationMuted = false
        }
    }

    fun onCelebrationShown() {
        _state.update { it.copy(newlyCompleted = emptyList(), newlyUnlocked = emptyList(), newlyCompletedPassports = emptyList()) }
    }

    fun onMessageShown() {
        _state.update { it.copy(message = null) }
    }

    private fun launchAction(block: suspend () -> Unit) {
        viewModelScope.launch { actions.withLock { tryOrReport { block() } } }
    }

    /** Runs [block]; on failure shows LoadFailed (and stops loading) and returns null. Cancellation is never swallowed. */
    private suspend fun <T> tryOrReport(block: suspend () -> T): T? = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        _state.update { it.copy(isLoading = false, message = AvatarMessage.LoadFailed) }
        null
    }

    private fun showMessage(message: AvatarMessage) {
        _state.update { it.copy(message = message) }
    }

    private suspend fun buildContent(stamps: List<Stamp>, avatar: Avatar): Content {
        val rewards = rewardManager.evaluate(stamps)
        val unlockedIds = rewards.unlockedItems.mapTo(HashSet()) { it.id }
        // What a brand-new player already owns is never "new"
        val starterIds = rewardManager.evaluate(emptyList()).unlockedItems.mapTo(HashSet()) { it.id }
        return Content(
            avatar = avatar,
            items = rewards.allItems.map { item ->
                ItemState(
                    item = item,
                    isUnlocked = item.id in unlockedIds,
                    isEquipped = avatar.equipped[item.slot] == item.id,
                    isNew = item.id in unlockedIds && item.id !in starterIds && item.id !in avatar.seenItemIds,
                )
            },
            achievements = rewards.achievements,
            visits = stampManager.toVisits(stamps),
            events = stampManager.getEvents(),
            passports = rewards.passports,
        )
    }

    /** Applies new data. If [celebrate], anything newly completed or unlocked is added to the celebration. */
    private fun AvatarUiState.withContent(content: Content, celebrate: Boolean): AvatarUiState {
        val completedBefore = achievements.filter { it.isUnlocked }.map { it.achievement.id }.toSet()
        val unlockedBefore = items.filter { it.isUnlocked }.map { it.item.id }.toSet()
        val passportsBefore = passports.filter { it.isComplete }.map { it.passport.id }.toSet()
        return copy(
            isLoading = false,
            avatar = content.avatar,
            items = content.items,
            achievements = content.achievements,
            visits = content.visits,
            events = content.events,
            passports = content.passports,
            newlyCompleted = if (!celebrate) newlyCompleted else
                newlyCompleted + content.achievements.filter { it.isUnlocked && it.achievement.id !in completedBefore },
            newlyUnlocked = if (!celebrate) newlyUnlocked else
                newlyUnlocked + content.items.filter { it.isUnlocked && it.item.id !in unlockedBefore }.map { it.item },
            newlyCompletedPassports = if (!celebrate) newlyCompletedPassports else
                newlyCompletedPassports + content.passports.filter { it.isComplete && it.passport.id !in passportsBefore },
        )
    }

    private data class Content(
        val avatar: Avatar,
        val items: List<ItemState>,
        val achievements: List<AchievementProgress>,
        val visits: List<Visit>,
        val events: List<Event>,
        val passports: List<PassportProgress>,
    )

    companion object {
        private const val MUTE_TIMEOUT_MS = 2_000L

        fun factory(
            stampManager: StampManager,
            rewardManager: RewardManager,
            avatarManager: AvatarManager,
            demoTools: DemoTools? = null,
        ) = viewModelFactory {
            initializer { AvatarViewModel(stampManager, rewardManager, avatarManager, demoTools) }
        }
    }
}
