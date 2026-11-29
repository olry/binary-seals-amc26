package binary.seals.amc26.ui.liked

import binary.seals.amc26.MainDispatcherRule
import binary.seals.amc26.fakes.FakeEventRepository
import binary.seals.amc26.fakes.FakeLocalRepository
import binary.seals.amc26.fakes.testEvent
import binary.seals.amc26.logic.SwipeManager
import binary.seals.amc26.model.Swipe
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class LikedViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val local = FakeLocalRepository(listOf(Swipe(1, "a", liked = true), Swipe(1, "b", liked = false)))
    private val events = listOf(testEvent("a"), testEvent("b"), testEvent("c"))
    private fun viewModel() = LikedViewModel(SwipeManager(FakeEventRepository(events), local))

    @Test
    fun `loading until load is called`() {
        assertTrue(viewModel().state.value.isLoading)
    }

    @Test
    fun `shows only events swiped right`() {
        val vm = viewModel()
        vm.load()
        assertEquals(listOf("a"), vm.state.value.events.map { it.id })
    }

    @Test
    fun `reload picks up new likes`() {
        val vm = viewModel()
        vm.load()
        local.swipes += Swipe(1, "c", liked = true)
        vm.load()
        assertEquals(listOf("a", "c"), vm.state.value.events.map { it.id })
    }

    @Test
    fun `open shows the event, close goes back to the list`() {
        val vm = viewModel()
        vm.load()

        vm.open("a")
        assertEquals("a", vm.state.value.selected?.id)

        vm.close()
        assertNull(vm.state.value.selected)
    }

    @Test
    fun `selection survives a reload`() {
        val vm = viewModel()
        vm.load()
        vm.open("a")
        vm.load()
        assertEquals("a", vm.state.value.selected?.id)
    }
}
