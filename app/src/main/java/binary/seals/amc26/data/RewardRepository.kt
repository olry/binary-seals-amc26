package binary.seals.amc26.data

import binary.seals.amc26.model.Achievement
import binary.seals.amc26.model.Item
import binary.seals.amc26.model.Passport

interface RewardRepository {
    suspend fun getItems(): List<Item>
    suspend fun getAchievements(): List<Achievement>
    suspend fun getPassports(): List<Passport>
}
