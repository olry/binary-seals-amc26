package binary.seals.amc26.ui.favorites

import binary.seals.amc26.MainDispatcherRule
import binary.seals.amc26.fakes.FakeEventRepository
import binary.seals.amc26.fakes.FakeLocalRepository
import binary.seals.amc26.fakes.testEvent
import binary.seals.amc26.logic.StampManager
import binary.seals.amc26.logic.SwipeManager
import binary.seals.amc26.model.Category
import binary.seals.amc26.model.EventType
import binary.seals.amc26.model.Swipe
import binary.seals.amc26.ui.discover.EventCategory
import binary.seals.amc26.ui.passport.passportBadges
import binary.seals.amc26.ui.favorites.FavoritesUiState.Companion.WEEK_MILLIS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class FavoritesViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val now = 1_000_000L
    private val local = FakeLocalRepository(
        listOf(Swipe(1, "soon", liked = true), Swipe(1, "far", liked = true), Swipe(1, "open", liked = true), Swipe(1, "x", liked = false)),
    )
    private val events = listOf(
        testEvent("soon", startsAt = now + 1000, categories = listOf(Category.GASTRONOMIE)).copy(badgeId = "poutine"),
        testEvent("far", startsAt = now + WEEK_MILLIS + 1000, categories = listOf(Category.SPORT)),
        testEvent("open", type = EventType.RESTAURANT, categories = listOf(Category.GASTRONOMIE)),
        testEvent("x"),
    )
    private val repo = FakeEventRepository(events)
    private val manager = SwipeManager(repo, local)
    private val stampManager = StampManager(repo, local, now = { now })
    private fun viewModel() = FavoritesViewModel(manager, stampManager = stampManager, now = { now })

    @Test
    fun `loading until load is called`() {
        assertTrue(viewModel().state.value.isLoading)
    }

    @Test
    fun `splits liked events into this week and later`() {
        val vm = viewModel()
        vm.load()
        assertEquals(listOf("soon", "open"), vm.state.value.thisWeek.map { it.id })
        assertEquals(listOf("far"), vm.state.value.later.map { it.id })
    }

    @Test
    fun `filter keeps only that category`() {
        val vm = viewModel()
        vm.load()
        vm.onFilter(EventCategory.GASTRONOMIE)
        assertEquals(listOf("soon", "open"), vm.state.value.thisWeek.map { it.id })
        assertTrue(vm.state.value.later.isEmpty())
    }

    @Test
    fun `removing a favorite moves it to passed`() {
        val vm = viewModel()
        vm.load()
        vm.onRemove("soon")
        assertEquals(listOf("far", "open"), vm.state.value.events.map { it.id })
        vm.load()
        assertEquals(listOf("far", "open"), vm.state.value.events.map { it.id })
        assertTrue(Swipe(1, "soon", liked = false) in local.swipes)
    }

    @Test
    fun `opening a favorite shows its details until closed`() {
        val vm = viewModel()
        vm.load()
        vm.open("far")
        assertEquals("far", vm.state.value.selected?.id)
        vm.close()
        assertEquals(null, vm.state.value.selected)
    }

    @Test
    fun `start and stop scanning toggles isScanning state`() {
        val vm = viewModel()
        assertFalse(vm.state.value.isScanning)
        vm.startScanning()
        assertTrue(vm.state.value.isScanning)
        vm.stopScanning()
        assertFalse(vm.state.value.isScanning)
    }

    @Test
    fun `scanning a qr code marks event as completed and adds stamp`() {
        val vm = viewModel()
        vm.load()
        vm.startScanning()
        vm.onQrCodeScanned("soon")
        assertTrue("soon" in vm.state.value.completedEventIds)
        assertFalse(vm.state.value.isScanning)
        assertTrue(local.stamps.any { it.eventId == "soon" })
    }

    @Test
    fun `a stamped place stays in place until the list celebrated it, then moves down to done`() {
        val vm = viewModel()
        vm.load()
        vm.onQrCodeScanned("soon")
        with(vm.state.value) {
            assertEquals(listOf("soon", "open"), thisWeek.map { it.id })
            assertTrue(done.isEmpty())
            assertEquals(0, doneCount)
        }
        vm.settled("soon")
        with(vm.state.value) {
            assertEquals(listOf("open"), thisWeek.map { it.id })
            assertEquals(listOf("soon"), done.map { it.id })
            assertEquals(1, doneCount)
        }
    }

    @Test
    fun `places stamped before opening the tab start in done`() {
        val vm = viewModel()
        vm.load()
        vm.onQrCodeScanned("far")
        vm.settled("far")
        val again = viewModel()
        again.load()
        with(again.state.value) {
            assertTrue(later.isEmpty())
            assertEquals(listOf("far"), done.map { it.id })
            assertTrue(settlingIds.isEmpty())
        }
    }

    @Test
    fun `done respects the category filter`() {
        val vm = viewModel()
        vm.load()
        vm.onQrCodeScanned("soon")
        vm.settled("soon")
        vm.onFilter(EventCategory.SPORT)
        assertTrue(vm.state.value.done.isEmpty())
        assertEquals(1, vm.state.value.doneCount)
    }

    @Test
    fun `a first stamp shows only the event's badge, not a second screen for the any-visit badge`() {
        val vm = viewModel()
        vm.load()
        vm.onQrCodeScanned("soon")
        // the event's own badge, built on its poutine theme
        assertEquals(listOf("soon"), vm.state.value.unlocked.map { it.badge.id })
        assertEquals("poutine", vm.state.value.unlocked.first().badge.tagline.let { passportBadges.first { b -> b.tagline == it }.id })
        assertEquals("soon", vm.state.value.unlocked.first().event.id)
        vm.onBadgeShown()
        assertTrue(vm.state.value.unlocked.isEmpty())
    }

    @Test
    fun `a first stamp at an event without a badge shows the any-visit badge`() {
        val vm = viewModel()
        vm.load()
        vm.onQrCodeScanned("far")
        assertEquals(listOf("hackathon"), vm.state.value.unlocked.map { it.badge.id })
    }

    @Test
    fun `scanning an event already stamped shows no badge`() {
        val vm = viewModel()
        vm.load()
        vm.onQrCodeScanned("soon")
        vm.onBadgeShown()
        vm.onQrCodeScanned("soon")
        assertTrue(vm.state.value.unlocked.isEmpty())
    }

    @Test
    fun `a later stamp at an event without a badge earns nothing new`() {
        val vm = viewModel()
        vm.load()
        vm.onQrCodeScanned("soon")
        vm.onBadgeShown()
        vm.onQrCodeScanned("far")
        assertTrue(vm.state.value.unlocked.isEmpty())
    }
}
