package binary.seals.amc26.data

import binary.seals.amc26.model.Avatar
import binary.seals.amc26.model.Slot
import binary.seals.amc26.model.Stamp
import org.json.JSONArray
import org.json.JSONObject

/** What [FilePassportRepository] keeps on disk. */
data class PassportFile(
    val stamps: List<Stamp> = emptyList(),
    val avatar: Avatar? = null,
)

/**
 * Converts [PassportFile] to/from JSON:
 * `{"stamps": [{"eventId": "x", "earnedAt": 1}], "avatar": {"HAT": "beret"}, "animal": "Castor", "seen": ["beret"]}`.
 * Unknown slot names are skipped, so an older app can read a newer file; a file without an animal keeps the default one,
 * and one without "seen" (older app) has seen nothing yet.
 */
object PassportJson {
    fun serialize(file: PassportFile): String {
        val stamps = JSONArray()
        file.stamps.forEach { stamps.put(JSONObject().put("eventId", it.eventId).put("earnedAt", it.earnedAt)) }
        val root = JSONObject().put("stamps", stamps)
        file.avatar?.let { avatar ->
            val equipped = JSONObject()
            avatar.equipped.forEach { (slot, itemId) -> equipped.put(slot.name, itemId) }
            root.put("avatar", equipped)
            root.put("animal", avatar.animal)
            root.put("seen", JSONArray(avatar.seenItemIds.sorted()))
        }
        return root.toString()
    }

    fun parse(json: String): PassportFile {
        val root = JSONObject(json)
        val stampsArray = root.optJSONArray("stamps") ?: JSONArray()
        val stamps = (0 until stampsArray.length()).map { i ->
            val o = stampsArray.getJSONObject(i)
            Stamp(eventId = o.getString("eventId"), earnedAt = o.getLong("earnedAt"))
        }
        val avatar = root.optJSONObject("avatar")?.let { o ->
            val slots = Slot.entries.associateBy { it.name }
            val equipped = o.keys().asSequence().mapNotNull { key -> slots[key]?.let { it to o.getString(key) } }.toMap()
            val seen = root.optJSONArray("seen")?.let { a -> (0 until a.length()).mapTo(HashSet()) { a.getString(it) } }.orEmpty()
            if (root.has("animal")) Avatar(equipped, root.getString("animal"), seen) else Avatar(equipped, seenItemIds = seen)
        }
        return PassportFile(stamps, avatar)
    }
}
