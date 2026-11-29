package binary.seals.amc26.data

import binary.seals.amc26.model.EventType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Sanity checks on the shipped assets/events.json. */
class EventsAssetTest {
    private val events = EventJsonParser.parse(File("src/main/assets/events.json").readText())

    @Test
    fun `has at least 25 events`() {
        assertTrue(events.size >= 25)
    }

    @Test
    fun `ids are unique`() {
        val ids = events.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun `dated events start before they end, places and restaurants are always open`() {
        events.forEach { e ->
            if (e.type == EventType.EVENT) {
                assertNotNull(e.id, e.startsAt)
                assertTrue(e.id, e.startsAt!! < e.endsAt!!)
            } else {
                assertNull(e.id, e.startsAt)
            }
        }
    }

    @Test
    fun `every event has at least one category`() {
        events.forEach { assertTrue(it.id, it.categories.isNotEmpty()) }
    }

    @Test
    fun `hotmeter is within 0 to 1`() {
        events.mapNotNull { it.hotmeter }.forEach { assertTrue(it in 0.0..1.0) }
    }
}
