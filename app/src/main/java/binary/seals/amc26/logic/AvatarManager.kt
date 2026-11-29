package binary.seals.amc26.logic

import binary.seals.amc26.data.LocalRepository
import binary.seals.amc26.model.Avatar
import binary.seals.amc26.model.Slot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class EquipResult { Equipped, Locked, UnknownItem }

/** A new player arrives already wearing the free Montréal hoodie (from the welcome pack), not bare. */
val NEW_PLAYER = Avatar(equipped = mapOf(Slot.TOP to "hoodie-mtl"))

/** Reads stamps straight from [localRepository] to know which items are unlocked. */
class AvatarManager(
    private val localRepository: LocalRepository,
    private val rewardManager: RewardManager,
) {
    /** The saved avatar, or a new player's look. */
    suspend fun getAvatar(): Avatar = localRepository.getAvatar() ?: NEW_PLAYER

    /** The avatar (a new player's look if none saved): the current one, then every change. */
    fun observeAvatar(): Flow<Avatar> = localRepository.observeAvatar().map { it ?: NEW_PLAYER }

    /** Equips [itemId] in its slot, replacing the previous item there and keeping the other slots. */
    suspend fun equip(itemId: String): EquipResult {
        val rewards = rewardManager.evaluate(localRepository.getStamps())
        if (rewards.allItems.none { it.id == itemId }) return EquipResult.UnknownItem
        val item = rewards.unlockedItems.find { it.id == itemId } ?: return EquipResult.Locked
        val avatar = getAvatar()
        // Trying it on counts as having seen it
        localRepository.saveAvatar(avatar.copy(equipped = avatar.equipped + (item.slot to item.id), seenItemIds = avatar.seenItemIds + item.id))
        return EquipResult.Equipped
    }

    /** Empties [slot], keeping the other slots. */
    suspend fun unequip(slot: Slot) {
        val avatar = getAvatar()
        if (slot in avatar.equipped) {
            localRepository.saveAvatar(avatar.copy(equipped = avatar.equipped - slot))
        }
    }

    /** Remembers that the player has seen [itemIds] in the wardrobe, so they lose their "Nouveau" tag. */
    suspend fun markSeen(itemIds: Collection<String>) {
        val avatar = getAvatar()
        if (!avatar.seenItemIds.containsAll(itemIds)) {
            localRepository.saveAvatar(avatar.copy(seenItemIds = avatar.seenItemIds + itemIds))
        }
    }

    /** Selects [animal] species for the avatar. */
    suspend fun selectAnimal(animal: String) {
        val avatar = getAvatar()
        if (avatar.animal != animal) {
            localRepository.saveAvatar(avatar.copy(animal = animal))
        }
    }
}
