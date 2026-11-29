package binary.seals.amc26.ui.avatar

import binary.seals.amc26.logic.NEW_PLAYER
import binary.seals.amc26.MainDispatcherRule
import binary.seals.amc26.fakes.FakeEventRepository
import binary.seals.amc26.data.InMemoryLocalRepository
import binary.seals.amc26.fakes.FakeRewardRepository
import binary.seals.amc26.fakes.testAchievement
import binary.seals.amc26.fakes.testEvent
import binary.seals.amc26.fakes.testItem
import binary.seals.amc26.fakes.testPassport
import binary.seals.amc26.logic.AvatarManager
import binary.seals.amc26.logic.DemoTools
import binary.seals.amc26.logic.RewardManager
import binary.seals.amc26.logic.StampManager
import binary.seals.amc26.logic.StampQr
import binary.seals.amc26.model.AchievementRule
import binary.seals.amc26.model.Avatar
import binary.seals.amc26.model.Slot
import binary.seals.amc26.model.Stamp
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Relies on the threading rule: managers never switch dispatchers, so every update lands immediately here. */
class AvatarViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val beret = testItem("beret", Slot.HAT)
    private val crown = testItem("crown", Slot.HAT)
    private val explorer = testAchievement("visit-1", AchievementRule.VisitCount(1), "beret")
    private val king = testAchievement("visit-99", AchievementRule.VisitCount(99), "crown")

    private val events = FakeEventRepository(listOf(testEvent("market"), testEvent("bagel")))
    private val rewardRepository = FakeRewardRepository(items = listOf(beret, crown), achievements = listOf(explorer, king))
    private val rewards = RewardManager(rewardRepository, events)
    private val local = InMemoryLocalRepository()
    private val stamps = StampManager(events, local)

    private fun viewModel(local: InMemoryLocalRepository = this.local) =
        AvatarViewModel(StampManager(events, local), rewards, AvatarManager(local, rewards))

    // --- loading ---

    @Test
    fun `loads on creation`() {
        assertFalse(viewModel().state.value.isLoading)
    }

    @Test
    fun `shows every item, locked by default`() {
        val items = viewModel().state.value.items

        assertEquals(listOf(beret, crown), items.map { it.item })
        assertTrue(items.none { it.isUnlocked })
    }

    @Test
    fun `shows every achievement with its progress`() {
        val achievements = viewModel().state.value.achievements

        assertEquals(listOf(explorer, king), achievements.map { it.achievement })
        assertTrue(achievements.all { it.current == 0 })
    }

    @Test
    fun `no celebration or message on start`() {
        val state = viewModel().state.value

        assertFalse(state.hasCelebration)
        assertNull(state.message)
    }

    @Test
    fun `progress already saved shows on start without a celebration`() {
        val state = viewModel(InMemoryLocalRepository(initialStamps = listOf(Stamp("market", 1L)))).state.value

        assertTrue(state.items.first { it.item == beret }.isUnlocked)
        assertFalse(state.hasCelebration)
    }

    // --- visits and celebration ---

    @Test
    fun `first visit celebrates the completed achievement and its item`() {
        val vm = viewModel()

        vm.onSimulateVisit()

        assertEquals(listOf(explorer), vm.state.value.newlyCompleted.map { it.achievement })
        assertEquals(listOf(beret), vm.state.value.newlyUnlocked)
        assertEquals(listOf("market"), vm.state.value.visits.map { it.event.id })
    }

    @Test
    fun `a visit that unlocks nothing new has no celebration`() {
        val vm = viewModel()
        vm.onSimulateVisit()
        vm.onCelebrationShown()

        vm.onSimulateVisit()

        assertEquals(2, vm.state.value.visits.size)
        assertFalse(vm.state.value.hasCelebration)
    }

    @Test
    fun `celebration survives other updates until it is shown`() {
        val vm = viewModel()
        vm.onSimulateVisit()

        vm.onEquip("beret")
        assertTrue(vm.state.value.hasCelebration)

        vm.onCelebrationShown()
        assertFalse(vm.state.value.hasCelebration)
    }

    @Test
    fun `a stamp added outside the screen updates the state and celebrates`() = runTest {
        val vm = viewModel()

        stamps.addStamp("bagel")

        assertEquals(listOf("bagel"), vm.state.value.visits.map { it.event.id })
        assertEquals(listOf(beret), vm.state.value.newlyUnlocked)
    }

    @Test
    fun `nothing left to visit shows a message`() {
        val vm = viewModel()
        vm.onSimulateVisit()
        vm.onSimulateVisit()

        vm.onSimulateVisit()

        assertEquals(AvatarMessage.NothingLeftToVisit, vm.state.value.message)
    }

    @Test
    fun `unlocks pile up in the celebration until it is shown`() {
        val scarf = testItem("scarf", Slot.ACCESSORY)
        val twoVisits = testAchievement("visit-2", AchievementRule.VisitCount(2), "scarf")
        val rewards = RewardManager(FakeRewardRepository(items = listOf(beret, scarf), achievements = listOf(explorer, twoVisits)), events)
        val vm = AvatarViewModel(StampManager(events, local), rewards, AvatarManager(local, rewards))

        vm.onSimulateVisit()
        vm.onSimulateVisit()

        assertEquals(listOf(explorer, twoVisits), vm.state.value.newlyCompleted.map { it.achievement })
        assertEquals(listOf(beret, scarf), vm.state.value.newlyUnlocked)
    }

    // --- passports ---

    @Test
    fun `passports show in the state and update with each stamp`() {
        val tour = testPassport("tour", "market", "bagel")
        val rewards = RewardManager(FakeRewardRepository(items = listOf(beret), achievements = listOf(explorer), passports = listOf(tour)), events)
        val vm = AvatarViewModel(StampManager(events, local), rewards, AvatarManager(local, rewards))
        assertEquals(0, vm.state.value.passports.single().visitedCount)

        vm.onSimulateVisit()

        assertEquals(1, vm.state.value.passports.single().visitedCount)
        assertTrue(vm.state.value.newlyCompletedPassports.isEmpty())
    }

    @Test
    fun `completing a passport is celebrated`() {
        val tour = testPassport("tour", "market", "bagel")
        val rewards = RewardManager(FakeRewardRepository(items = listOf(beret), achievements = listOf(explorer), passports = listOf(tour)), events)
        val vm = AvatarViewModel(StampManager(events, local), rewards, AvatarManager(local, rewards))
        vm.onSimulateVisit()
        vm.onCelebrationShown()

        vm.onSimulateVisit()

        assertEquals(listOf(tour), vm.state.value.newlyCompletedPassports.map { it.passport })
        assertTrue(vm.state.value.hasCelebration)

        vm.onCelebrationShown()
        assertFalse(vm.state.value.hasCelebration)
    }

    // --- QR scanning ---

    @Test
    fun `scanning a valid code stamps the place and celebrates`() {
        val vm = viewModel()

        vm.onQrScanned(StampQr.encode("bagel"))

        assertEquals(listOf("bagel"), vm.state.value.visits.map { it.event.id })
        assertEquals(listOf(beret), vm.state.value.newlyUnlocked)
        assertNull(vm.state.value.message)
    }

    @Test
    fun `scanning a code that isn't ours shows InvalidQr`() {
        val vm = viewModel()

        vm.onQrScanned("https://example.com/menu")

        assertEquals(AvatarMessage.InvalidQr, vm.state.value.message)
        assertTrue(vm.state.value.visits.isEmpty())
    }

    @Test
    fun `scanning a place the app doesn't know shows UnknownPlace`() {
        val vm = viewModel()

        vm.onQrScanned(StampQr.encode("closed-forever"))

        assertEquals(AvatarMessage.UnknownPlace, vm.state.value.message)
    }

    @Test
    fun `scanning the same place twice shows AlreadyVisited`() {
        val vm = viewModel()
        vm.onQrScanned(StampQr.encode("bagel"))

        vm.onQrScanned(StampQr.encode("bagel"))

        assertEquals(AvatarMessage.AlreadyVisited, vm.state.value.message)
        assertEquals(1, vm.state.value.visits.size)
    }

    // --- demo tools ---

    private fun demoViewModel(): AvatarViewModel {
        val tour = testPassport("tour", "market", "bagel")
        val rewards = RewardManager(FakeRewardRepository(items = listOf(beret), achievements = listOf(explorer), passports = listOf(tour)), events)
        val stamps = StampManager(events, local)
        return AvatarViewModel(stamps, rewards, AvatarManager(local, rewards), DemoTools(stamps, rewards, local))
    }

    @Test
    fun `demo set-up isn't celebrated, the final scan is`() {
        val vm = demoViewModel()

        vm.onDemoAlmostComplete("tour")

        assertEquals(AvatarMessage.DemoReady("Event bagel"), vm.state.value.message)
        assertEquals(1, vm.state.value.visits.size)
        assertFalse(vm.state.value.hasCelebration)

        vm.onMessageShown()
        vm.onQrScanned(StampQr.encode("bagel"))

        assertEquals(listOf("tour"), vm.state.value.newlyCompletedPassports.map { it.passport.id })
    }

    @Test
    fun `demo reset clears progress, avatar and any pending celebration`() {
        val vm = demoViewModel()
        vm.onSimulateVisit()
        vm.onEquip("beret")
        assertTrue(vm.state.value.hasCelebration)

        vm.onDemoReset()

        assertTrue(vm.state.value.visits.isEmpty())
        assertEquals(NEW_PLAYER, vm.state.value.avatar)
        assertFalse(vm.state.value.hasCelebration)
        assertEquals(AvatarMessage.DemoReset, vm.state.value.message)
    }

    @Test
    fun `without demo tools (release) the demo actions do nothing`() {
        val vm = viewModel()
        val before = vm.state.value

        vm.onDemoAlmostComplete("tour")
        vm.onDemoReset()

        assertEquals(before, vm.state.value)
    }

    // --- failures ---

    @Test
    fun `a broken data file stops loading and shows LoadFailed`() {
        rewardRepository.failing = true

        val state = viewModel().state.value

        assertFalse(state.isLoading)
        assertEquals(AvatarMessage.LoadFailed, state.message)
    }

    @Test
    fun `after a failure the next change loads normally, without a false celebration`() = runTest {
        local.saveStamp(Stamp("market", 1L))
        rewardRepository.failing = true
        val vm = viewModel()

        rewardRepository.failing = false
        stamps.addStamp("bagel")

        assertTrue(vm.state.value.items.first { it.item == beret }.isUnlocked)
        assertEquals(2, vm.state.value.visits.size)
        assertFalse(vm.state.value.hasCelebration)
    }

    @Test
    fun `a failing action shows LoadFailed instead of crashing`() {
        val vm = viewModel()
        rewardRepository.failing = true

        vm.onEquip("beret")

        assertEquals(AvatarMessage.LoadFailed, vm.state.value.message)
    }

    // --- wardrobe ---

    @Test
    fun `equipping an unlocked item marks it equipped`() {
        val vm = viewModel()
        vm.onSimulateVisit()

        vm.onEquip("beret")

        assertTrue(vm.state.value.items.first { it.item == beret }.isEquipped)
        assertEquals("beret", vm.state.value.avatar.equipped[Slot.HAT])
    }

    @Test
    fun `unequipping takes the item off`() {
        val vm = viewModel()
        vm.onSimulateVisit()
        vm.onEquip("beret")

        vm.onUnequip(Slot.HAT)

        assertEquals(null, vm.state.value.avatar.equipped[Slot.HAT])
        assertFalse(vm.state.value.items.first { it.item == beret }.isEquipped)
    }

    @Test
    fun `equipping a locked item shows a message and changes nothing else`() {
        val vm = viewModel()
        val before = vm.state.value

        vm.onEquip("crown")

        assertEquals(AvatarMessage.ItemLocked, vm.state.value.message)
        assertEquals(before.copy(message = AvatarMessage.ItemLocked), vm.state.value)
    }

    @Test
    fun `equipping an unknown item shows UnknownItem`() {
        val vm = viewModel()

        vm.onEquip("does-not-exist")

        assertEquals(AvatarMessage.UnknownItem, vm.state.value.message)
    }

    @Test
    fun `message clears once shown`() {
        val vm = viewModel()
        vm.onEquip("crown")

        vm.onMessageShown()

        assertNull(vm.state.value.message)
    }

    @Test
    fun `selecting animal updates the avatar animal`() {
        val vm = viewModel()

        vm.onSelectAnimal("Castor")

        assertEquals("Castor", vm.state.value.avatar.animal)
    }

    // --- "Nouveau" tags ---

    @Test
    fun `an item won by playing is new until the wardrobe has been seen`() = runTest {
        val vm = viewModel()
        stamps.stamp("market")
        assertTrue(vm.state.value.items.single { it.item == beret }.isNew)

        vm.onWardrobeSeen()

        assertFalse(vm.state.value.items.single { it.item == beret }.isNew)
        assertFalse("seen stays saved", viewModel().state.value.items.single { it.item == beret }.isNew)
    }

    @Test
    fun `locked items and starter items are never new`() = runTest {
        val starter = testItem("hoodie", Slot.TOP)
        val welcome = testAchievement("welcome", AchievementRule.VisitCount(0), "hoodie")
        val repo = FakeRewardRepository(items = listOf(beret, crown, starter), achievements = listOf(explorer, king, welcome))
        val manager = RewardManager(repo, events)
        val vm = AvatarViewModel(StampManager(events, local), manager, AvatarManager(local, manager))
        stamps.stamp("market")

        assertEquals(listOf("beret"), vm.state.value.items.filter { it.isNew }.map { it.item.id })
    }

    @Test
    fun `trying an item on clears its tag`() = runTest {
        val vm = viewModel()
        stamps.stamp("market")

        vm.onEquip("beret")

        assertFalse(vm.state.value.items.single { it.item == beret }.isNew)
    }
}
