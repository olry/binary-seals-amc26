package binary.seals.amc26.data

import binary.seals.amc26.model.Category
import binary.seals.amc26.model.Event
import binary.seals.amc26.model.EventType
import org.json.JSONObject

/** Parses the content of assets/events.json. Pure function, no Android Context. */
object EventJsonParser {
    fun parse(json: String): List<Event> {
        val array = JSONObject(json).getJSONArray("events")
        return (0 until array.length()).map { i -> parseEvent(array.getJSONObject(i)) }
    }

    private fun parseEvent(o: JSONObject) = Event(
        id = o.getString("id"),
        title = o.getString("title"),
        description = o.optString("description"),
        type = EventType.valueOf(o.getString("type")),
        imageUrl = o.optString("imageUrl"),
        price = o.optDouble("price", 0.0),
        startsAt = o.optLongOrNull("startsAt"),
        endsAt = o.optLongOrNull("endsAt"),
        address = o.optString("address"),
        hotmeter = o.optDoubleOrNull("hotmeter"),
        categories = o.optJSONArray("categories")?.let { a -> (0 until a.length()).map { Category.valueOf(a.getString(it)) } }.orEmpty(),
        badgeId = o.optString("badge").ifEmpty { null },
    )

    private fun JSONObject.optLongOrNull(key: String): Long? = if (isNull(key)) null else getLong(key)
    private fun JSONObject.optDoubleOrNull(key: String): Double? = if (isNull(key)) null else getDouble(key)
}
