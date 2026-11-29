package binary.seals.amc26.logic

import binary.seals.amc26.fakes.FakeEventRepository
import binary.seals.amc26.fakes.FakeRewardRepository
import binary.seals.amc26.fakes.testAchievement
import binary.seals.amc26.fakes.testEvent
import binary.seals.amc26.fakes.testItem
import binary.seals.amc26.fakes.testPassport
import binary.seals.amc26.fakes.testStamps
import binary.seals.amc26.model.Achievement
import binary.seals.amc26.model.AchievementRule
import binary.seals.amc26.model.EventType
import binary.seals.amc26.model.Passport
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Spec for RewardManager. */
class RewardManagerTest {
    private val events = listOf(
        testEvent("market", type = EventType.PLACE),
        testEvent("bagel", type = EventType.RESTAURANT),
        testEvent("poutine", type = EventType.RESTAURANT),
        testEvent("jazz", type = EventType.EVENT),
    )
    private val beret = testItem("beret")
    private val apron = testItem("apron")
    private val visit3 = testAchievement("visit-3", AchievementRule.VisitCount(3), "beret")
    private val resto2 = testAchievement("resto-2", AchievementRule.VisitTypeCount(EventType.RESTAURANT, 2), "apron")

    private val foodTour = testPassport("food-tour", "bagel", "poutine")
    private val downtown = testPassport("downtown", "market", "bagel", "jazz")

    private fun manager(
        achievements: List<Achievement> = listOf(visit3, resto2),
        passports: List<Passport> = listOf(foodTour, downtown),
    ) = RewardManager(
        FakeRewardRepository(items = listOf(beret, apron), achievements = achievements, passports = passports),
        FakeEventRepository(events),
    )

    private suspend fun RewardManager.progressOf(achievement: Achievement, vararg stampedEventIds: String) =
        getProgress(testStamps(*stampedEventIds)).first { it.achievement == achievement }

    // --- passports ---

    @Test
    fun `passport progress has one entry per passport, in repository order`() = runTest {
        assertEquals(listOf(foodTour, downtown), manager().getPassportProgress(emptyList()).map { it.passport })
    }

    @Test
    fun `one stamp counts for every passport containing that place`() = runTest {
        val progress = manager().getPassportProgress(testStamps("bagel"))

        assertEquals(listOf(1, 1), progress.map { it.visitedCount })
    }

    @Test
    fun `a passport is complete when all its places are stamped`() = runTest {
        val (tour, town) = manager().getPassportProgress(testStamps("bagel", "poutine"))

        assertTrue(tour.isComplete)
        assertEquals(1f, tour.fraction, 0f)
        assertEquals(false, town.isComplete)
    }

    @Test
    fun `passport places that don't exist are skipped`() = runTest {
        val withGhost = testPassport("ghost", "bagel", "deleted-event")

        val progress = manager(passports = listOf(withGhost)).getPassportProgress(testStamps("bagel")).single()

        assertEquals(listOf("bagel"), progress.events.map { it.id })
        assertTrue(progress.isComplete)
    }

    @Test
    fun `completing a passport completes its achievement and unlocks the reward`() = runTest {
        val tourDone = testAchievement("tour-done", AchievementRule.CompletePassport("food-tour"), "apron")
        val manager = manager(achievements = listOf(tourDone))

        val half = manager.getProgress(testStamps("bagel")).single()
        assertEquals(1, half.current)
        assertEquals(2, half.target)
        assertEquals(listOf(apron), manager.getUnlockedItems(testStamps("bagel", "poutine")))
    }

    @Test
    fun `an unknown passport can never be completed`() = runTest {
        val impossible = testAchievement("nope", AchievementRule.CompletePassport("does-not-exist"), "apron")

        val progress = manager(achievements = listOf(impossible)).getProgress(testStamps("market", "bagel", "poutine", "jazz")).single()

        assertEquals(false, progress.isUnlocked)
        assertEquals(1, progress.target)
    }

    // --- performance ---

    @Test
    fun `evaluate reads each repository once and agrees with the separate functions`() = runTest {
        val events = FakeEventRepository(this@RewardManagerTest.events)
        val rewards = FakeRewardRepository(items = listOf(beret, apron), achievements = listOf(visit3, resto2), passports = listOf(foodTour, downtown))
        val manager = RewardManager(rewards, events)
        val stamps = testStamps("market", "bagel", "poutine")

        val snapshot = manager.evaluate(stamps)

        assertEquals(1, events.calls)
        assertEquals(3, rewards.calls)
        assertEquals(manager.getPassportProgress(stamps), snapshot.passports)
        assertEquals(manager.getProgress(stamps), snapshot.achievements)
        assertEquals(manager.getUnlockedItems(stamps), snapshot.unlockedItems)
        assertEquals(listOf(beret, apron), snapshot.allItems)
    }

    // --- achievements ---

    @Test
    fun `getAllItems returns every item, locked or not`() = runTest {
        assertEquals(listOf(beret, apron), manager().getAllItems())
    }

    @Test
    fun `no stamps unlocks nothing`() = runTest {
        assertTrue(manager().getUnlockedItems(emptyList()).isEmpty())
    }

    @Test
    fun `progress has one entry per achievement, in repository order`() = runTest {
        assertEquals(listOf(visit3, resto2), manager().getProgress(emptyList()).map { it.achievement })
    }

    @Test
    fun `VisitCount counts every stamp`() = runTest {
        assertEquals(2, manager().progressOf(visit3, "market", "jazz").current)
    }

    @Test
    fun `VisitTypeCount counts only stamps of that type`() = runTest {
        assertEquals(1, manager().progressOf(resto2, "market", "bagel", "jazz").current)
    }

    @Test
    fun `stamps of deleted events count for no rule`() = runTest {
        val manager = manager()

        assertEquals(1, manager.progressOf(visit3, "deleted-event", "bagel").current)
        assertEquals(1, manager.progressOf(resto2, "deleted-event", "bagel").current)
    }

    @Test
    fun `progress carries its reward items, skipping unknown ids`() = runTest {
        val multi = testAchievement("multi", AchievementRule.VisitCount(1), "beret", "ghost", "apron")

        assertEquals(listOf(beret, apron), manager(listOf(multi)).progressOf(multi).rewards)
    }

    @Test
    fun `reaching a VisitCount target unlocks its reward`() = runTest {
        assertEquals(listOf(beret), manager().getUnlockedItems(testStamps("market", "bagel", "jazz")))
    }

    @Test
    fun `reaching a VisitTypeCount target unlocks its reward`() = runTest {
        assertEquals(listOf(apron), manager().getUnlockedItems(testStamps("bagel", "poutine")))
    }

    @Test
    fun `an achievement with several rewards unlocks all of them, in item-list order`() = runTest {
        val both = testAchievement("both", AchievementRule.VisitCount(1), "apron", "beret")

        assertEquals(listOf(beret, apron), manager(listOf(both)).getUnlockedItems(testStamps("market")))
    }

    @Test
    fun `an item rewarded by two unlocked achievements appears once`() = runTest {
        val alsoGivesBeret = testAchievement("visit-1", AchievementRule.VisitCount(1), "beret")

        assertEquals(listOf(beret), manager(listOf(visit3, alsoGivesBeret)).getUnlockedItems(testStamps("market", "bagel", "jazz")))
    }

    // --- visit-event rule ---

    @Test
    fun `a visit-event achievement unlocks only once that event is stamped`() = runTest {
        val jazzFace = testAchievement("jazz-face", AchievementRule.VisitEvent("jazz"), "beret")
        val manager = manager(achievements = listOf(jazzFace))

        assertEquals(false, manager.progressOf(jazzFace, "market", "bagel").isUnlocked)
        assertEquals(true, manager.progressOf(jazzFace, "jazz").isUnlocked)
        assertEquals(listOf(beret), manager.getUnlockedItems(testStamps("jazz")))
    }

    @Test
    fun `a visit-event achievement for an unknown event never unlocks`() = runTest {
        val ghost = testAchievement("ghost", AchievementRule.VisitEvent("nowhere"), "beret")

        assertEquals(false, manager(achievements = listOf(ghost)).progressOf(ghost, "market", "bagel", "poutine", "jazz").isUnlocked)
    }
}
