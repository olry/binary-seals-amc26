package binary.seals.amc26.ui.passport

import binary.seals.amc26.data.EventJsonParser
import binary.seals.amc26.fakes.testEvent
import binary.seals.amc26.model.Stamp
import binary.seals.amc26.model.Visit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class PassportBadgeTest {
    private val catalog = listOf(
        PassportBadge("food", "Food", "F", 0),
        PassportBadge("music", "Music", "M", 0),
        PassportBadge("any", "Any", "A", 0, anyVisit = true),
    )

    private fun visit(badgeId: String?, earnedAt: Long) =
        Visit(Stamp("e$earnedAt", earnedAt), testEvent("e$earnedAt").copy(badgeId = badgeId))

    @Test
    fun `nothing earned without visits, catalog order kept`() {
        val progress = badgeProgress(emptyList(), catalog)
        assertEquals(listOf("food", "music", "any"), progress.map { it.badge.id })
        assertEquals(listOf(false, false, false), progress.map { it.isEarned })
    }

    @Test
    fun `earned by the event's badge at the first visit, most recent first`() {
        val progress = badgeProgress(listOf(visit("food", 10), visit("food", 30), visit("music", 20)), catalog)
        assertEquals(listOf("music", "food", "any"), progress.map { it.badge.id })
        assertEquals(listOf(20L, 10L, 10L), progress.map { it.earnedAt })
    }

    @Test
    fun `anyVisit badge is earned by an event without a badge`() {
        val progress = badgeProgress(listOf(visit(null, 5)), catalog)
        assertEquals(listOf("any", "food", "music"), progress.map { it.badge.id })
        assertEquals(5L, progress.first().earnedAt)
    }

    @Test
    fun `badgeFor builds the event's own badge on its theme`() {
        val event = testEvent("x").copy(badgeId = "music", imageUrl = "file:///x.jpg")
        val badge = badgeFor(event, catalog)!!
        assertEquals("x", badge.id)
        assertEquals("x", badge.eventId)
        assertEquals("Event x", badge.title)
        assertEquals("M", badge.tag)
        assertEquals("file:///x.jpg", badge.photo)
        assertTrue(badge.isEventBadge)
        assertEquals(null, badgeFor(testEvent("x"), catalog))
        assertEquals(null, badgeFor(testEvent("x").copy(badgeId = "nope"), catalog))
        // an event on the any-visit theme (the hackathon itself) gets its own badge, earned by that event only
        val onAny = badgeFor(testEvent("x").copy(badgeId = "any"), catalog)!!
        assertEquals("x", onAny.eventId)
        assertEquals(false, onAny.anyVisit)
    }

    @Test
    fun `eventBadges is one badge per event then the any-visit ones, unknown themes skipped`() {
        val events = listOf(
            testEvent("a").copy(badgeId = "music"),
            testEvent("b").copy(badgeId = "food"),
            testEvent("c").copy(badgeId = "nope"),
            testEvent("d").copy(badgeId = "music"),
        )
        assertEquals(listOf("a", "b", "d", "any"), eventBadges(events, catalog).map { it.id })
    }

    @Test
    fun `an event badge is earned only by a stamp at that event`() {
        val a = testEvent("a").copy(badgeId = "music")
        val b = testEvent("b").copy(badgeId = "music")
        val collection = eventBadges(listOf(a, b), catalog)
        val progress = badgeProgress(listOf(Visit(Stamp("b", 7), b)), collection)
        assertEquals(listOf("b", "any", "a"), progress.map { it.badge.id })
        assertEquals(listOf(7L, 7L, null), progress.map { it.earnedAt })
    }

    @Test
    fun `every event in events_json has a badge from the catalog`() {
        val events = EventJsonParser.parse(File("src/main/assets/events.json").readText())
        val ids = passportBadges.map { it.id }.toSet()
        val bad = events.filter { it.badgeId !in ids }.map { "${it.id}:${it.badgeId}" }
        assertTrue("events with a missing or unknown badge: $bad", bad.isEmpty())
    }

    @Test
    fun `every event earns a badge of its own when stamped, so its scan always celebrates`() {
        val events = EventJsonParser.parse(File("src/main/assets/events.json").readText())
        val without = events.filter { badgeFor(it) == null }.map { it.id }
        assertTrue("events whose stamp earns no badge: $without", without.isEmpty())
    }
}
