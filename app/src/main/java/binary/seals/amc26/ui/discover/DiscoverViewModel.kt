package binary.seals.amc26.ui.discover

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import binary.seals.amc26.logic.SwipeManager
import binary.seals.amc26.model.Event
import binary.seals.amc26.model.EventType
import binary.seals.amc26.ui.components.interestedIn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DiscoverViewModel(
    private val swipeManager: SwipeManager,
) : ViewModel() {

    private val _state = MutableStateFlow(DiscoverUiState())
    val state: StateFlow<DiscoverUiState> = _state.asStateFlow()

    private var allDeckEvents: List<Event> = emptyList()
    private val historyStack = mutableListOf<Pair<Event, EventCardUi>>()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            allDeckEvents = swipeManager.getDeck()
            updateFilteredEvents()
        }
    }

    fun selectCategory(category: EventCategory) {
        _state.update { it.copy(selectedCategory = category) }
        updateFilteredEvents()
    }

    fun selectTab(tab: MainTab) {
        _state.update { it.copy(activeTab = tab) }
    }

    fun dealInPlayed() {
        _state.update { it.copy(playDealIn = false) }
    }

    fun swipeLeft(eventCard: EventCardUi) {
        swipe(eventCard, liked = false)
    }

    fun swipeRight(eventCard: EventCardUi) {
        swipe(eventCard, liked = true)
    }

    private fun swipe(eventCard: EventCardUi, liked: Boolean) {
        allDeckEvents.find { it.id == eventCard.id }?.let { event ->
            historyStack.add(event to eventCard)
        }
        allDeckEvents = allDeckEvents.filterNot { it.id == eventCard.id }
        updateFilteredEvents()
        viewModelScope.launch {
            swipeManager.swipe(eventCard.id, liked)
        }
    }

    fun previousCard() {
        val (event, _) = historyStack.removeLastOrNull() ?: return
        allDeckEvents = listOf(event) + allDeckEvents
        // A card the current filter hides would come back invisible: show everything again instead
        val category = _state.value.selectedCategory.category
        if (category != null && category !in event.categories) {
            _state.update { it.copy(selectedCategory = EventCategory.TOUS) }
        }
        updateFilteredEvents()
        // The saved choice goes too, or an undone like would stay in Favoris (and the card vanish on restart)
        viewModelScope.launch { swipeManager.undoSwipe(event.id) }
    }

    private fun updateFilteredEvents() {
        val category = _state.value.selectedCategory
        val filtered = allDeckEvents.filter { event ->
            category.category == null || category.category in event.categories
        }.map { it.toUiModel() }

        _state.update { s ->
            s.copy(
                events = filtered,
                canGoBack = historyStack.isNotEmpty(),
            )
        }
    }

    companion object {
        fun factory(swipeManager: SwipeManager) = viewModelFactory {
            initializer { DiscoverViewModel(swipeManager) }
        }
    }
}

fun Event.toUiModel(): EventCardUi {
    // Always-open places have no date: an empty badge rather than today's date
    val dayNum = startsAt?.let { SimpleDateFormat("dd", Locale.CANADA_FRENCH).format(Date(it)) } ?: ""
    val monthStr = startsAt?.let { SimpleDateFormat("MMM", Locale.CANADA_FRENCH).format(Date(it)).uppercase().removeSuffix(".") } ?: ""
    // Same "Samedi 22 novembre · 11h00 – 14h00" style as Favoris and the event page
    val dateStr = startsAt?.let { start ->
        val from = SimpleDateFormat("EEEE d MMMM · HH'h'mm", Locale.CANADA_FRENCH).format(Date(start)).replaceFirstChar { it.uppercase() }
        endsAt?.let { from + " – " + SimpleDateFormat("HH'h'mm", Locale.CANADA_FRENCH).format(Date(it)) } ?: from
    } ?: "Toujours ouvert"

    // One tag per category; events without categories fall back to their type
    val tags = categories
        .map { c -> EventCategory.entries.first { it.category == c } }
        .map { EventTag(it.label, it) }
        .ifEmpty {
            listOf(
                EventTag(
                    when (type) {
                        EventType.EVENT -> "Événement"
                        EventType.PLACE -> "Culture"
                        EventType.RESTAURANT -> "Gastronomie"
                    }
                )
            )
        }

    val formattedPrice = if (price > 0) String.format(Locale.FRANCE, "%.2f $", price) else "Gratuit"

    return EventCardUi(
        id = id,
        title = title,
        tags = tags,
        dayNumber = dayNum,
        monthShort = monthStr,
        dateLabel = dateStr,
        locationLabel = address,
        imageUrl = imageUrl.ifEmpty { null },
        description = description,
        priceLabel = formattedPrice,
        interested = interestedIn(id, hotmeter),
    )
}
