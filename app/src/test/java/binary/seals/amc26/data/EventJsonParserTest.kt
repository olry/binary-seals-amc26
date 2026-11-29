package binary.seals.amc26.data

import binary.seals.amc26.model.Category
import binary.seals.amc26.model.EventType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EventJsonParserTest {
    @Test
    fun `empty events list`() {
        assertTrue(EventJsonParser.parse("""{"events": []}""").isEmpty())
    }

    @Test
    fun `parses all fields`() {
        val json = """
            {"events": [{
              "id": "jean-talon", "title": "Marché Jean-Talon", "description": "Marché public",
              "type": "PLACE", "categories": ["GASTRONOMIE", "CULTURE"], "imageUrl": "https://x/y.jpg", "price": 5.5,
              "startsAt": 1000, "endsAt": 2000, "address": "7070 Av. Henri-Julien", "hotmeter": 0.8
            }]}
        """
        val e = EventJsonParser.parse(json).single()

        assertEquals("jean-talon", e.id)
        assertEquals("Marché Jean-Talon", e.title)
        assertEquals(EventType.PLACE, e.type)
        assertEquals(listOf(Category.GASTRONOMIE, Category.CULTURE), e.categories)
        assertEquals(5.5, e.price, 0.0)
        assertEquals(1000L, e.startsAt)
        assertEquals(2000L, e.endsAt)
        assertEquals(0.8, e.hotmeter!!, 0.0)
    }

    @Test
    fun `null times and hotmeter stay null`() {
        val json = """
            {"events": [{
              "id": "a", "title": "A", "type": "RESTAURANT",
              "startsAt": null, "endsAt": null, "hotmeter": null
            }]}
        """
        val e = EventJsonParser.parse(json).single()

        assertNull(e.startsAt)
        assertNull(e.endsAt)
        assertNull(e.hotmeter)
        assertTrue(e.categories.isEmpty())
    }
}
