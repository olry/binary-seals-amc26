package binary.seals.amc26.data

import binary.seals.amc26.model.Event

interface EventRepository {
    suspend fun getEvents(): List<Event>
}
