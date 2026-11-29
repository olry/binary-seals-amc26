package binary.seals.amc26.model

enum class EventType { EVENT, PLACE, RESTAURANT }

/** What an event is about. One event can have several (a jazz dinner is MUSIQUE and GASTRONOMIE). */
enum class Category { MUSIQUE, SPORT, CULTURE, GASTRONOMIE }

data class Event(
    val id: String,
    val title: String,
    val description: String,
    val type: EventType,
    val imageUrl: String,
    val price: Double,
    val startsAt: Long?,        // epoch millis, null = always open (place, restaurant)
    val endsAt: Long?,
    val address: String,
    val hotmeter: Double?,      // 0.0..1.0, null = not enough data, hide the flame
    val categories: List<Category> = emptyList(),
    /** Id of the passport badge a stamp here earns (see ui/passport/PassportBadge.kt), null = none. */
    val badgeId: String? = null,
)
