package binary.seals.amc26.logic

import binary.seals.amc26.data.EventRepository
import binary.seals.amc26.data.LocalRepository
import binary.seals.amc26.model.Event
import binary.seals.amc26.model.Stamp
import binary.seals.amc26.model.Visit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

sealed interface StampResult {
    data class Stamped(val stamp: Stamp) : StampResult
    data object UnknownPlace : StampResult
    data object AlreadyStamped : StampResult
}

class StampManager(
    private val eventRepository: EventRepository,
    private val localRepository: LocalRepository,
    private val now: () -> Long = System::currentTimeMillis,
) {
    /**
     * Saves a stamp for [eventId] at the current time.
     * Returns null if the event is unknown or already stamped (checked against saved stamps, so it holds across restarts).
     */
    suspend fun addStamp(eventId: String): Stamp? = (stamp(eventId) as? StampResult.Stamped)?.stamp

    /** Same as [addStamp], but says why nothing was stamped. */
    suspend fun stamp(eventId: String): StampResult {
        if (eventRepository.getEvents().none { it.id == eventId }) return StampResult.UnknownPlace
        if (localRepository.getStamps().any { it.eventId == eventId }) return StampResult.AlreadyStamped
        val stamp = Stamp(eventId, now())
        localRepository.saveStamp(stamp)
        return StampResult.Stamped(stamp)
    }

    /** Saved stamps, oldest first. */
    suspend fun getStamps(): List<Stamp> = localRepository.getStamps().sortedBy { it.earnedAt }

    /** Saved stamps, oldest first: the current list, then every change. */
    fun observeStamps(): Flow<List<Stamp>> = localRepository.observeStamps().map { stamps -> stamps.sortedBy { it.earnedAt } }

    /** Pairs [stamps] with their event, keeping their order. Stamps whose event no longer exists are skipped. */
    suspend fun toVisits(stamps: List<Stamp>): List<Visit> {
        val eventsById = eventRepository.getEvents().associateBy { it.id }
        return stamps.mapNotNull { stamp -> eventsById[stamp.eventId]?.let { Visit(stamp, it) } }
    }

    /** Every event, in repository order. */
    suspend fun getEvents(): List<Event> = eventRepository.getEvents()

    /** Events not stamped yet, in repository order. Used by the debug "simulate visit" button. */
    suspend fun getUnvisitedEvents(): List<Event> {
        val stamped = localRepository.getStamps().map { it.eventId }.toSet()
        return eventRepository.getEvents().filter { it.id !in stamped }
    }
}
