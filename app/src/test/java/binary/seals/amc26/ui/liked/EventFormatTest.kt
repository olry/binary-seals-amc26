package binary.seals.amc26.ui.liked

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class EventFormatTest {
    @Test
    fun `no start time means always open`() {
        assertEquals("Always open", formatWhen(null, null))
    }

    @Test
    fun `dated event shows start and end`() {
        val text = formatWhen(1_795_305_600_000L, 1_795_316_400_000L, Locale.US)
        assertTrue(text, text.contains("2026") && text.contains(" – "))
    }

    @Test
    fun `zero price is free`() {
        assertEquals("Free", formatPrice(0.0))
    }

    @Test
    fun `price has two decimals`() {
        assertEquals("$14.50", formatPrice(14.5))
    }
}
