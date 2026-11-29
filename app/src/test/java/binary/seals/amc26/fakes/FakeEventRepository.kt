package binary.seals.amc26.fakes

import binary.seals.amc26.data.EventRepository
import binary.seals.amc26.model.Event

/** [calls] counts reads, to check how often logic hits the repository. */
class FakeEventRepository(private val events: List<Event> = emptyList()) : EventRepository {
    var calls = 0
        private set

    override suspend fun getEvents(): List<Event> = events.also { calls++ }
}
