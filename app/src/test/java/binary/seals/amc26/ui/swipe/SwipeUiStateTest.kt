package binary.seals.amc26.ui.swipe

import binary.seals.amc26.fakes.testEvent
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SwipeUiStateTest {
    @Test
    fun `not finished while loading`() {
        assertFalse(SwipeUiState(isLoading = true, cards = emptyList()).isFinished)
    }

    @Test
    fun `not finished while cards remain`() {
        assertFalse(SwipeUiState(isLoading = false, cards = listOf(testEvent("a"))).isFinished)
    }

    @Test
    fun `finished when loaded and no cards left`() {
        assertTrue(SwipeUiState(isLoading = false, cards = emptyList()).isFinished)
    }
}
