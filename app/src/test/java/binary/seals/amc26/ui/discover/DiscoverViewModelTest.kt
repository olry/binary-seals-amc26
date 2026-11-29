package binary.seals.amc26.ui.discover

import binary.seals.amc26.MainDispatcherRule
import binary.seals.amc26.fakes.FakeEventRepository
import binary.seals.amc26.fakes.FakeLocalRepository
import binary.seals.amc26.fakes.testEvent
import binary.seals.amc26.logic.SwipeManager
import binary.seals.amc26.model.Category
import binary.seals.amc26.model.Swipe
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class DiscoverViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val local = FakeLocalRepository()
    private val events = listOf(testEvent("a"), testEvent("b"))
    private fun viewModel() = DiscoverViewModel(SwipeManager(FakeEventRepository(events), local))

    @Test
    fun `deck shows initial events`() {
        val vm = viewModel()
        assertEquals(2, vm.state.value.events.size)
        assertEquals("a", vm.state.value.events[0].id)
        assertFalse(vm.state.value.canGoBack)
    }

    @Test
    fun `swiping right removes event and saves swipe`() {
        val vm = viewModel()
        val card = vm.state.value.events[0]
        vm.swipeRight(card)

        assertEquals(1, vm.state.value.events.size)
        assertEquals("b", vm.state.value.events[0].id)
        assertTrue(vm.state.value.canGoBack)
        assertEquals(listOf(Swipe(1, "a", liked = true)), local.swipes)
    }

    @Test
    fun `undoing previous card restores it to the top`() {
        val vm = viewModel()
        val card = vm.state.value.events[0]
        vm.swipeRight(card)
        vm.previousCard()

        assertEquals(2, vm.state.value.events.size)
        assertEquals("a", vm.state.value.events[0].id)
        assertFalse(vm.state.value.canGoBack)
    }

    @Test
    fun `undoing a like also forgets the saved swipe`() {
        val vm = viewModel()
        vm.swipeRight(vm.state.value.events[0])

        vm.previousCard()

        assertTrue(local.swipes.isEmpty())
    }

    @Test
    fun `undoing a card the filter hides goes back to all events`() {
        val music = testEvent("m", categories = listOf(Category.MUSIQUE))
        val sport = testEvent("s", categories = listOf(Category.SPORT))
        val vm = DiscoverViewModel(SwipeManager(FakeEventRepository(listOf(sport, music)), local))
        vm.swipeLeft(vm.state.value.events[0]) // sport, under Tous
        vm.selectCategory(EventCategory.MUSIQUE)

        vm.previousCard()

        assertEquals(EventCategory.TOUS, vm.state.value.selectedCategory)
        assertEquals("s", vm.state.value.events[0].id)
    }

    @Test
    fun `selecting category updates state`() {
        val vm = viewModel()
        vm.selectCategory(EventCategory.MUSIQUE)
        assertEquals(EventCategory.MUSIQUE, vm.state.value.selectedCategory)
    }

    @Test
    fun `event with several categories shows in each filter and gets one tag per category`() {
        val jazzDinner = testEvent("jazz", categories = listOf(Category.MUSIQUE, Category.GASTRONOMIE))
        val vm = DiscoverViewModel(SwipeManager(FakeEventRepository(listOf(jazzDinner, testEvent("hockey", categories = listOf(Category.SPORT)))), local))

        assertEquals(
            listOf(EventTag("Musique", EventCategory.MUSIQUE), EventTag("Gastronomie", EventCategory.GASTRONOMIE)),
            vm.state.value.events[0].tags,
        )
        vm.selectCategory(EventCategory.MUSIQUE)
        assertEquals(listOf("jazz"), vm.state.value.events.map { it.id })
        vm.selectCategory(EventCategory.GASTRONOMIE)
        assertEquals(listOf("jazz"), vm.state.value.events.map { it.id })
        vm.selectCategory(EventCategory.CULTURE)
        assertTrue(vm.state.value.events.isEmpty())
    }

    @Test
    fun `deal-in plays once`() {
        val vm = viewModel()
        assertTrue(vm.state.value.playDealIn)
        vm.dealInPlayed()
        assertFalse(vm.state.value.playDealIn)
    }
}
