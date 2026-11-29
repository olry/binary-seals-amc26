package binary.seals.amc26.fakes

import binary.seals.amc26.data.RewardRepository
import binary.seals.amc26.model.Achievement
import binary.seals.amc26.model.Item
import binary.seals.amc26.model.Passport

/** Set [failing] to make every call throw, like a broken JSON file. [calls] counts reads. */
class FakeRewardRepository(
    private val items: List<Item> = emptyList(),
    private val achievements: List<Achievement> = emptyList(),
    private val passports: List<Passport> = emptyList(),
    var failing: Boolean = false,
) : RewardRepository {
    var calls = 0
        private set

    override suspend fun getItems(): List<Item> = items.also { read() }
    override suspend fun getAchievements(): List<Achievement> = achievements.also { read() }
    override suspend fun getPassports(): List<Passport> = passports.also { read() }

    private fun read() {
        if (failing) throw IllegalStateException("broken rewards file")
        calls++
    }
}
