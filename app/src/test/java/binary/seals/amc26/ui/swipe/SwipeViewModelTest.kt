package binary.seals.amc26.ui.swipe

import binary.seals.amc26.MainDispatcherRule
import binary.seals.amc26.fakes.FakeEventRepository
import binary.seals.amc26.fakes.FakeLocalRepository
import binary.seals.amc26.fakes.testEvent
import binary.seals.amc26.logic.SwipeManager
import binary.seals.amc26.model.Swipe
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test

class SwipeViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val local = FakeLocalRepository()
    private val events = listOf(testEvent("a"), testEvent("b"))
    private fun viewModel() = SwipeViewModel(SwipeManager(FakeEventRepository(events), local))

    @Test
    fun `loads the deck on creation`() {
        assertFalse(viewModel().state.value.isLoading)
    }

    @Test
    fun `deck shows the manager's cards`() {
        assertEquals(listOf("a", "b"), viewModel().state.value.cards.map { it.id })
    }

    @Test
    fun `swiping removes the card from the deck`() {
        val vm = viewModel()
        vm.onSwipe("a", liked = true)
        assertEquals(listOf("b"), vm.state.value.cards.map { it.id })
    }

    @Test
    fun `swiping is saved`() {
        viewModel().onSwipe("a", liked = false)
        assertEquals(listOf(Swipe(1, "a", liked = false)), local.swipes)
    }
}
