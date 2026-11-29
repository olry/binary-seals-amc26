package binary.seals.amc26.ui.passed

import binary.seals.amc26.MainDispatcherRule
import binary.seals.amc26.fakes.FakeEventRepository
import binary.seals.amc26.fakes.FakeLocalRepository
import binary.seals.amc26.fakes.testEvent
import binary.seals.amc26.logic.SwipeManager
import binary.seals.amc26.model.Swipe
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class PassedViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val local = FakeLocalRepository(listOf(Swipe(1, "a", liked = true), Swipe(1, "b", liked = false)))
    private val events = listOf(testEvent("a"), testEvent("b"), testEvent("c"))
    private fun viewModel() = PassedViewModel(SwipeManager(FakeEventRepository(events), local))

    @Test
    fun `loading until load is called`() {
        assertTrue(viewModel().state.value.isLoading)
    }

    @Test
    fun `shows only events swiped left`() {
        val vm = viewModel()
        vm.load()
        assertEquals(listOf("b"), vm.state.value.events.map { it.id })
    }

    @Test
    fun `reload picks up new swipes`() {
        val vm = viewModel()
        vm.load()
        runBlocking { local.saveSwipe(Swipe(1, "c", liked = false)) }
        vm.load()
        assertEquals(listOf("b", "c"), vm.state.value.events.map { it.id })
    }
}
