package binary.seals.amc26.data

import android.content.Context
import binary.seals.amc26.model.Achievement
import binary.seals.amc26.model.Item
import binary.seals.amc26.model.Passport

/** Reads assets/items.json, achievements.json and passports.json once (off the main thread), then serves them from memory. */
class JsonRewardRepository(private val context: Context) : RewardRepository {
    private val items = LoadOnce { RewardJsonParser.parseItems(readAsset(ITEMS_FILE)) }
    private val achievements = LoadOnce { RewardJsonParser.parseAchievements(readAsset(ACHIEVEMENTS_FILE)) }
    private val passports = LoadOnce { RewardJsonParser.parsePassports(readAsset(PASSPORTS_FILE)) }

    override suspend fun getItems(): List<Item> = items.get()
    override suspend fun getAchievements(): List<Achievement> = achievements.get()
    override suspend fun getPassports(): List<Passport> = passports.get()

    private fun readAsset(name: String) = context.assets.open(name).bufferedReader().use { it.readText() }

    private companion object {
        const val ITEMS_FILE = "items.json"
        const val ACHIEVEMENTS_FILE = "achievements.json"
        const val PASSPORTS_FILE = "passports.json"
    }
}
