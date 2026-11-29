package binary.seals.amc26.model

/**
 * Selected animal species and equipped item id per slot. Empty = default look.
 * [seenItemIds]: won items the player has already looked at in the wardrobe; the others wear a "Nouveau" tag there.
 */
data class Avatar(
    val equipped: Map<Slot, String> = emptyMap(),
    val animal: String = "Orignal",
    val seenItemIds: Set<String> = emptySet(),
)
