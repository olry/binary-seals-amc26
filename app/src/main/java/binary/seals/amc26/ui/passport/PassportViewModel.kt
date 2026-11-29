package binary.seals.amc26.ui.passport

import binary.seals.amc26.ui.avatar.itemArt
import binary.seals.amc26.model.Item
import binary.seals.amc26.model.Event
import binary.seals.amc26.model.AchievementRule
import binary.seals.amc26.logic.RewardManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import binary.seals.amc26.logic.AvatarManager
import binary.seals.amc26.logic.StampManager
import binary.seals.amc26.model.Avatar
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

data class PassportUiState(
    val isLoading: Boolean = true,
    val badges: List<BadgeProgress> = emptyList(),
    val avatar: Avatar = Avatar(),
    /** Every event by id, so a badge can say where it's won and open that event. */
    val events: Map<String, Event> = emptyMap(),
    /** The visible avatar items each event gives, by event id: what a badge's place also wins you. */
    val prizes: Map<String, List<Item>> = emptyMap(),
    /** Where each stamp was earned, by stamp time: tells where an any-visit badge was won. */
    val visitedAt: Map<Long, Event> = emptyMap(),
) {
    val earned: List<BadgeProgress> get() = badges.filter { it.isEarned }
}

/** The passport badges and avatar state. */
class PassportViewModel(
    private val stampManager: StampManager,
    avatarManager: AvatarManager? = null,
    private val rewardManager: RewardManager? = null,
) : ViewModel() {
    private val _state = MutableStateFlow(PassportUiState())
    val state: StateFlow<PassportUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            // The collection is one badge per event, so it only depends on the catalog: build it once
            val events = stampManager.getEvents()
            val catalog = eventBadges(events)
            val eventsById = events.associateBy { it.id }
            val prizes = prizesByEvent()
            if (avatarManager != null) {
                combine(stampManager.observeStamps(), avatarManager.observeAvatar(), ::Pair)
                    .collect { (stamps, avatar) ->
                        val visits = stampManager.toVisits(stamps)
                        _state.value = PassportUiState(
                            isLoading = false,
                            badges = badgeProgress(visits, catalog),
                            avatar = avatar,
                            events = eventsById,
                            prizes = prizes,
                            visitedAt = visits.associate { it.stamp.earnedAt to it.event },
                        )
                    }
            } else {
                stampManager.observeStamps().collect { stamps ->
                    _state.value = PassportUiState(isLoading = false, badges = badgeProgress(stampManager.toVisits(stamps), catalog))
                }
            }
        }
    }

    /** Items with a drawing won by visiting one given event (VisitEvent achievements). */
    private suspend fun prizesByEvent(): Map<String, List<Item>> {
        val achievements = rewardManager?.evaluate(emptyList())?.achievements ?: return emptyMap()
        return achievements
            .mapNotNull { a -> (a.achievement.rule as? AchievementRule.VisitEvent)?.let { it.eventId to a.rewards } }
            .groupBy({ it.first }, { it.second })
            .mapValues { (_, lists) -> lists.flatten().distinctBy { it.id }.filter { itemArt(it.id) != null } }
    }

    companion object {
        fun factory(stampManager: StampManager, avatarManager: AvatarManager? = null, rewardManager: RewardManager? = null) = viewModelFactory {
            initializer { PassportViewModel(stampManager, avatarManager, rewardManager) }
        }
    }
}
