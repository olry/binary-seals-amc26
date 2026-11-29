package binary.seals.amc26.model

/** A stamp with the event it was earned at, for showing the passport. */
data class Visit(
    val stamp: Stamp,
    val event: Event,
)
