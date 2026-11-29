package binary.seals.amc26.model

data class Swipe(
    val userId: Int,
    val eventId: String,
    val liked: Boolean,         // true = swiped right, event is saved for the user
)
