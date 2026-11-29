package binary.seals.amc26.ui.liked

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import binary.seals.amc26.logic.SwipeManager
import binary.seals.amc26.model.Event
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LikedUiState(
    val isLoading: Boolean = true,
    val events: List<Event> = emptyList(),
    val selectedId: String? = null,
) {
    /** The event whose detail screen is open, or null for the list. */
    val selected: Event? get() = events.firstOrNull { it.id == selectedId }
}

/** Events the user swiped right on, plus which one is open. */
class LikedViewModel(
    private val swipeManager: SwipeManager,
) : ViewModel() {
    private val _state = MutableStateFlow(LikedUiState())
    val state: StateFlow<LikedUiState> = _state.asStateFlow()

    /** Called each time the tab is shown, so new swipes show up. */
    fun load() {
        viewModelScope.launch {
            val events = swipeManager.getSavedEvents()
            _state.update { it.copy(isLoading = false, events = events) }
        }
    }

    fun open(eventId: String) {
        _state.update { it.copy(selectedId = eventId) }
    }

    fun close() {
        _state.update { it.copy(selectedId = null) }
    }

    companion object {
        fun factory(swipeManager: SwipeManager) = viewModelFactory {
            initializer { LikedViewModel(swipeManager) }
        }
    }
}
