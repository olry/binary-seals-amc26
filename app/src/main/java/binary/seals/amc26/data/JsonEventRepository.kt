package binary.seals.amc26.data

import android.content.Context
import binary.seals.amc26.model.Event

/** Reads assets/events.json once (off the main thread), then serves it from memory. */
class JsonEventRepository(private val context: Context) : EventRepository {
    private val events = LoadOnce {
        EventJsonParser.parse(context.assets.open(FILE_NAME).bufferedReader().use { it.readText() })
    }

    override suspend fun getEvents(): List<Event> = events.get()

    private companion object {
        const val FILE_NAME = "events.json"
    }
}
