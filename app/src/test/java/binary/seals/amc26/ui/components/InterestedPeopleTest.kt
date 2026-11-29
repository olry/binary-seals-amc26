package binary.seals.amc26.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InterestedPeopleTest {
    @Test
    fun `only crowded events are hot`() {
        assertTrue(interestedIn("hackathon-amc", 0.95).isHot)
        assertFalse(interestedIn("kazu", null).isHot)
        assertFalse(interestedIn("jazz-upstairs", 0.4).isHot)
        val busy = interestedIn("x", 0.9)
        assertEquals(busy.total >= HOT_TOTAL, busy.isHot)
    }

    @Test
    fun `the same event always has the same people`() {
        assertEquals(interestedIn("schwartz", 0.9), interestedIn("schwartz", 0.9))
    }
}
