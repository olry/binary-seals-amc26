package binary.seals.amc26.ui.swipe

import binary.seals.amc26.model.Event

data class SwipeUiState(
    val isLoading: Boolean = true,
    val cards: List<Event> = emptyList(),
) {
    val isFinished: Boolean get() = !isLoading && cards.isEmpty()
}
