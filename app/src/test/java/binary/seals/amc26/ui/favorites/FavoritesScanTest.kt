package binary.seals.amc26.ui.favorites

import binary.seals.amc26.MainDispatcherRule
import binary.seals.amc26.fakes.FakeEventRepository
import binary.seals.amc26.fakes.FakeLocalRepository
import binary.seals.amc26.fakes.testEvent
import binary.seals.amc26.logic.StampManager
import binary.seals.amc26.logic.StampQr
import binary.seals.amc26.logic.SwipeManager
import binary.seals.amc26.model.Stamp
import binary.seals.amc26.model.Swipe
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** QR scanning from Favoris: which codes stamp what, and what the scanner is told. */
class FavoritesScanTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val local = FakeLocalRepository(listOf(Swipe(1, "market", liked = true), Swipe(1, "bagel", liked = true)))
    private val repo = FakeEventRepository(listOf(testEvent("market"), testEvent("bagel")))
    private val stamps = StampManager(repo, local, now = { 1L })

    private fun viewModel(openedId: String? = null) =
        FavoritesViewModel(SwipeManager(repo, local), stampManager = stamps, now = { 0L }).apply {
            load()
            if (openedId != null) open(openedId)
            startScanning()
        }

    @Test
    fun `our printed code stamps the place and closes the scanner`() {
        val vm = viewModel()

        vm.onQrCodeScanned(StampQr.encode("market"))

        assertEquals(ScanFeedback.Stamped("Event market"), vm.state.value.scanFeedback)
        assertTrue("market" in vm.state.value.completedEventIds)
        assertFalse(vm.state.value.isScanning)
        assertEquals("market", vm.state.value.justStampedId)
    }

    @Test
    fun `a random qr code stamps nothing and keeps scanning`() {
        val vm = viewModel(openedId = "market")

        vm.onQrCodeScanned("https://example.com/menu")

        assertEquals(ScanFeedback.NotOurCode, vm.state.value.scanFeedback)
        assertTrue(local.stamps.isEmpty())
        assertTrue(vm.state.value.isScanning)
        assertNull(vm.state.value.justStampedId)
    }

    @Test
    fun `with a place open, another place's code is refused`() {
        val vm = viewModel(openedId = "market")

        vm.onQrCodeScanned(StampQr.encode("bagel"))

        assertEquals(ScanFeedback.WrongPlace, vm.state.value.scanFeedback)
        assertTrue(local.stamps.isEmpty())
        assertTrue(vm.state.value.isScanning)
    }

    @Test
    fun `scanning an already stamped place says so and closes, without a new celebration`() {
        local.stamps += Stamp("market", 1L)
        val vm = viewModel(openedId = "market")

        vm.onQrCodeScanned(StampQr.encode("market"))

        assertEquals(ScanFeedback.AlreadyStamped, vm.state.value.scanFeedback)
        assertEquals(1, local.stamps.size)
        assertFalse(vm.state.value.isScanning)
        assertNull(vm.state.value.justStampedId)
    }

    @Test
    fun `feedback and celebration clear once shown`() {
        val vm = viewModel()
        vm.onQrCodeScanned(StampQr.encode("market"))

        vm.scanFeedbackShown()
        vm.celebrationShown()

        assertNull(vm.state.value.scanFeedback)
        assertNull(vm.state.value.justStampedId)
    }
}
