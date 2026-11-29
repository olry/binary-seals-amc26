package binary.seals.amc26.model

/** A themed bundle of places, e.g. "Mile End" or "Bagels". One stamp counts for every passport that contains its place. */
data class Passport(
    val id: String,
    val title: String,
    val theme: String,
    val imageUrl: String,
    val eventIds: List<String>,
)

/**
 * How far the user is in one [passport].
 * [events] are the passport's places that exist (unknown ids are skipped), in passport order.
 */
data class PassportProgress(
    val passport: Passport,
    val events: List<Event>,
    val visitedEventIds: Set<String>,
) {
    val visitedCount: Int get() = events.count { it.id in visitedEventIds }
    val total: Int get() = events.size
    val isComplete: Boolean get() = total > 0 && visitedCount == total

    /** 0.0..1.0. */
    val fraction: Float get() = if (total == 0) 0f else visitedCount.toFloat() / total
}
