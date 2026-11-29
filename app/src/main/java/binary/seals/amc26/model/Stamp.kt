package binary.seals.amc26.model

/** A visit to an event/place. One stamp per event. */
data class Stamp(
    val eventId: String,
    val earnedAt: Long,         // epoch millis
)
