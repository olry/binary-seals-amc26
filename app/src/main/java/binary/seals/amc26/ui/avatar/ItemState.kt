package binary.seals.amc26.ui.avatar

import binary.seals.amc26.model.Item

/** An item as shown in the wardrobe. */
data class ItemState(
    val item: Item,
    val isUnlocked: Boolean,
    val isEquipped: Boolean,
    /** Won by playing and not looked at in the wardrobe yet (the starter items never are). */
    val isNew: Boolean = false,
)
