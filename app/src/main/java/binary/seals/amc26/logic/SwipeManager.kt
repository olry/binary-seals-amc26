package binary.seals.amc26.logic

import binary.seals.amc26.data.EventRepository
import binary.seals.amc26.data.LocalRepository
import binary.seals.amc26.model.Event
import binary.seals.amc26.model.Swipe

class SwipeManager(
    private val eventRepository: EventRepository,
    private val localRepository: LocalRepository,
    private val now: () -> Long = System::currentTimeMillis,
    private val userId: Int = CURRENT_USER_ID,
) {
    /** Events not swiped yet and not over (always-open places never are), in catalog order. */
    suspend fun getDeck(): List<Event> {
        val swiped = userSwipes().map { it.eventId }.toSet()
        val now = now()
        return eventRepository.getEvents().filterNot { it.id in swiped || it.isOver(now) }
    }

    /** Over once its end (or its start, without an end) is past: no point suggesting it. */
    private fun Event.isOver(now: Long): Boolean = (endsAt ?: startsAt)?.let { it < now } ?: false

    /** Saves the choice; a right swipe ([liked]) saves the event for the user. */
    suspend fun swipe(eventId: String, liked: Boolean) {
        localRepository.saveSwipe(Swipe(userId, eventId, liked))
    }

    /** Takes back the choice on [eventId] (undo): it leaves the favourites and can be dealt again. */
    suspend fun undoSwipe(eventId: String) {
        localRepository.removeSwipe(userId, eventId)
    }

    /** Events the user swiped right on. */
    suspend fun getSavedEvents(): List<Event> = eventsSwiped(liked = true)

    /** Events the user swiped left on. */
    suspend fun getPassedEvents(): List<Event> = eventsSwiped(liked = false)

    private suspend fun eventsSwiped(liked: Boolean): List<Event> {
        val ids = userSwipes().filter { it.liked == liked }.map { it.eventId }.toSet()
        return eventRepository.getEvents().filter { it.id in ids }
    }

    private suspend fun userSwipes() = localRepository.getSwipes().filter { it.userId == userId }

    companion object {
        const val DECK_SIZE = 12

        /** No login yet, so everyone is user 1. */
        const val CURRENT_USER_ID = 1
    }
}
