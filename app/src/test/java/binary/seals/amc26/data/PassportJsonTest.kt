package binary.seals.amc26.data

import binary.seals.amc26.model.Avatar
import binary.seals.amc26.model.Slot
import binary.seals.amc26.model.Stamp
import org.junit.Assert.assertEquals
import org.junit.Test

class PassportJsonTest {
    @Test
    fun `round trip keeps stamps and avatar`() {
        val file = PassportFile(
            stamps = listOf(Stamp("market", 1L), Stamp("bagel", 2L)),
            avatar = Avatar(mapOf(Slot.HAT to "beret", Slot.TOP to "apron"), animal = "Castor"),
        )

        assertEquals(file, PassportJson.parse(PassportJson.serialize(file)))
    }

    @Test
    fun `empty passport round trips`() {
        assertEquals(PassportFile(), PassportJson.parse(PassportJson.serialize(PassportFile())))
    }

    @Test
    fun `unknown slots from a newer app are skipped`() {
        val parsed = PassportJson.parse("""{"stamps": [], "avatar": {"HAT": "beret", "SHOES": "boots"}}""")

        assertEquals(Avatar(mapOf(Slot.HAT to "beret")), parsed.avatar)
    }

    @Test
    fun `a file saved before the animal was kept gets the default animal`() {
        val parsed = PassportJson.parse("""{"stamps": [], "avatar": {"TOP": "chemise-rouge"}}""")

        assertEquals(Avatar().animal, parsed.avatar?.animal)
    }

    @Test
    fun `seen items round trip, and an older file has seen nothing`() {
        val file = PassportFile(avatar = Avatar(mapOf(Slot.HAT to "beret"), "Castor", setOf("beret", "patins")))
        assertEquals(file, PassportJson.parse(PassportJson.serialize(file)))
        assertEquals(emptySet<String>(), PassportJson.parse("""{"stamps": [], "avatar": {}}""").avatar?.seenItemIds)
    }
}
