package binary.seals.amc26.model

import binary.seals.amc26.fakes.testAchievement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AchievementProgressTest {
    private val visit3 = testAchievement("visit-3", AchievementRule.VisitCount(3))
    private val restaurants5 = testAchievement("resto-5", AchievementRule.VisitTypeCount(EventType.RESTAURANT, 5))

    @Test
    fun `target comes from VisitCount`() {
        assertEquals(3, AchievementProgress(visit3, current = 0).target)
    }

    @Test
    fun `target comes from VisitTypeCount`() {
        assertEquals(5, AchievementProgress(restaurants5, current = 0).target)
    }

    @Test
    fun `locked below target`() {
        assertFalse(AchievementProgress(visit3, current = 2).isUnlocked)
    }

    @Test
    fun `unlocked at target`() {
        assertTrue(AchievementProgress(visit3, current = 3).isUnlocked)
    }

    @Test
    fun `stays unlocked above target`() {
        assertTrue(AchievementProgress(visit3, current = 7).isUnlocked)
    }

    @Test
    fun `fraction grows with progress`() {
        assertEquals(0f, AchievementProgress(visit3, current = 0).fraction, 0f)
        assertEquals(2f / 3f, AchievementProgress(visit3, current = 2).fraction, 0.0001f)
    }

    @Test
    fun `fraction is capped at 1`() {
        assertEquals(1f, AchievementProgress(visit3, current = 7).fraction, 0f)
    }
}
