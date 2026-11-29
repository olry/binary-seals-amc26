package binary.seals.amc26.model

enum class Slot { HAT, TOP, ACCESSORY, BACKGROUND, FACE }

/** A cosmetic the avatar can wear in one [slot]. */
data class Item(
    val id: String,
    val name: String,
    val slot: Slot,
    val imageUrl: String,
)
