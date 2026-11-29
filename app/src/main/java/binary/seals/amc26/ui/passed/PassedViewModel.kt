package binary.seals.amc26.ui.passed

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import binary.seals.amc26.logic.SwipeManager
import binary.seals.amc26.model.Event
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class PassedUiState(
    val isLoading: Boolean = true,
    val events: List<Event> = emptyList(),
)

/** Events the user swiped left on. */
class PassedViewModel(
    private val swipeManager: SwipeManager,
) : ViewModel() {
    private val _state = MutableStateFlow(PassedUiState())
    val state: StateFlow<PassedUiState> = _state.asStateFlow()

    /** Called each time the tab is shown, so new swipes show up. */
    fun load() {
        viewModelScope.launch {
            _state.value = PassedUiState(isLoading = false, events = swipeManager.getPassedEvents())
        }
    }

    companion object {
        fun factory(swipeManager: SwipeManager) = viewModelFactory {
            initializer { PassedViewModel(swipeManager) }
        }
    }
}
