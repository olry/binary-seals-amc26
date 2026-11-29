package binary.seals.amc26.ui.swipe

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import binary.seals.amc26.logic.SwipeManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SwipeViewModel(
    private val swipeManager: SwipeManager,
) : ViewModel() {
    private val _state = MutableStateFlow(SwipeUiState())
    val state: StateFlow<SwipeUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.value = SwipeUiState(
                isLoading = false,
                cards = swipeManager.getDeck()
            )
        }
    }

    fun onSwipe(eventId: String, liked: Boolean) {
        _state.update { s -> s.copy(cards = s.cards.filterNot { it.id == eventId }) }
        viewModelScope.launch {
            swipeManager.swipe(eventId, liked)
        }
    }

    companion object {
        fun factory(swipeManager: SwipeManager) = viewModelFactory {
            initializer { SwipeViewModel(swipeManager) }
        }
    }
}
