package binary.seals.amc26.data

import binary.seals.amc26.model.Swipe
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SwipeJsonTest {
    @Test
    fun `empty swipes list`() {
        assertTrue(SwipeJson.parse("""{"swipes": []}""").isEmpty())
    }

    @Test
    fun `round trips swipes`() {
        val swipes = listOf(Swipe(1, "jean-talon", liked = true), Swipe(1, "b", liked = false))

        assertEquals(swipes, SwipeJson.parse(SwipeJson.serialize(swipes)))
    }
}
