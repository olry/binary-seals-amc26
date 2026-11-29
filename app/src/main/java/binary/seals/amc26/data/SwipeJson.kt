package binary.seals.amc26.data

import binary.seals.amc26.model.Swipe
import org.json.JSONArray
import org.json.JSONObject

/** Converts swipes to/from the JSON stored on disk by [FileLocalRepository]. */
object SwipeJson {
    fun parse(json: String): List<Swipe> {
        val array = JSONObject(json).getJSONArray("swipes")
        return (0 until array.length()).map { i ->
            val o = array.getJSONObject(i)
            Swipe(
                userId = o.getInt("userId"),
                eventId = o.getString("eventId"),
                liked = o.getBoolean("liked"),
            )
        }
    }

    fun serialize(swipes: List<Swipe>): String {
        val array = JSONArray()
        swipes.forEach { s ->
            array.put(
                JSONObject()
                    .put("userId", s.userId)
                    .put("eventId", s.eventId)
                    .put("liked", s.liked)
            )
        }
        return JSONObject().put("swipes", array).toString()
    }
}
