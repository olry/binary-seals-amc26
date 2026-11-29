package binary.seals.amc26.logic

/**
 * What a venue's QR code contains: `amc26:stamp:<eventId>`.
 * The prefix keeps random QR codes (menus, URLs) from being read as stamps.
 */
object StampQr {
    private const val PREFIX = "amc26:stamp:"
    private val EVENT_ID = Regex("[A-Za-z0-9_-]{1,100}")

    fun encode(eventId: String): String {
        require(EVENT_ID.matches(eventId)) { "Invalid event id: $eventId" }
        return PREFIX + eventId
    }

    /** The event id in [text], or null if it isn't one of our stamp codes. Surrounding whitespace is ignored. */
    fun parse(text: String): String? {
        val trimmed = text.trim()
        if (!trimmed.startsWith(PREFIX)) return null
        return trimmed.removePrefix(PREFIX).takeIf { EVENT_ID.matches(it) }
    }
}
