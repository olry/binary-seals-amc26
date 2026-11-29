package binary.seals.amc26.ui.avatar

import androidx.compose.ui.graphics.Color
import binary.seals.amc26.data.RewardJsonParser
import binary.seals.amc26.model.Slot
import binary.seals.amc26.ui.theme.SeasonDecor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import java.io.File

class ItemArtTest {
    private val items = RewardJsonParser.parseItems(File("src/main/assets/items.json").readText())

    @Test
    fun `every clothing drawing belongs to a shipped item`() {
        val ids = items.map { it.id }
        listOf(
            "hoodie", "chemise-rouge", "manteau-hiver", "chandail-hockey", "maillot-cycliste", "maillot-equipe",
            "tshirt-groupe", "impermeable", "beret", "chapeau-paille", "patins",
            "theme-hiver", "theme-printemps", "theme-ete", "theme-automne",
            "visage-neutre", "visage-content", "visage-surpris", "visage-clin-doeil", "visage-amoureux",
            "visage-endormi", "visage-etoiles",
        ).forEach { id ->
            assertNotNull("no item $id in items.json", ids.find { it == id })
            assertNotNull("no drawing for $id", itemArt(id))
        }
    }

    /** An item without a drawing is hidden from the editor and the prize screen: winning it would show nothing. */
    @Test
    fun `every shipped item has a drawing`() {
        val undrawn = items.filter { itemArt(it.id) == null }.map { it.id }
        assertEquals("items the player could win but never see", emptyList<String>(), undrawn)
    }

    @Test
    fun `every achievement gives at least one item the player can see`() {
        val achievements = RewardJsonParser.parseAchievements(File("src/main/assets/achievements.json").readText())
        val empty = achievements.filter { a -> a.rewardItemIds.none { itemArt(it) != null } }.map { it.id }
        assertEquals("achievements that reward nothing visible", emptyList<String>(), empty)
    }

    @Test
    fun `every piece of clothing in the editor is drawn on the mascot`() {
        val clothing = items.filter { it.slot in setOf(Slot.HAT, Slot.TOP, Slot.ACCESSORY) && itemArt(it.id) != null }
        assertEquals(18, clothing.size)
        clothing.forEach { assertNotNull("${it.id} isn't drawn on the mascot", itemArt(it.id)?.worn) }
        assertEquals("each piece has its own drawing", clothing.size, clothing.map { itemArt(it.id)?.worn }.toSet().size)
    }

    @Test
    fun `each theme is one Figma Tokens mode, neutral surface + brand strong + decor`() {
        fun mode(id: String) = itemArt(id)!!.let { Triple(it.panel, it.accent, it.decor) }
        assertEquals(Triple(Color(0xFFEEF5FB), Color(0xFF1F6FB8), SeasonDecor.HIVER), mode("theme-hiver"))
        assertEquals(Triple(Color(0xFFF1F8F0), Color(0xFF25753E), SeasonDecor.PRINTEMPS), mode("theme-printemps"))
        assertEquals(Triple(Color(0xFFEEF9FA), Color(0xFF0B7C87), SeasonDecor.ETE), mode("theme-ete"))
        assertEquals(Triple(Color(0xFFF2F2F2), Color(0xFFE00000), SeasonDecor.AUTOMNE), mode("theme-automne"))
        assertEquals(Triple(Color(0xFFF1F2F7), Color(0xFF5B6CB8), SeasonDecor.MARQUE), mode("theme-marque"))
    }

    @Test
    fun `chips, tabs and the scan button share the brand colour`() {
        listOf("theme-hiver", "theme-printemps", "theme-ete", "theme-automne", "theme-marque").forEach {
            assertEquals(it, itemArt(it)?.accent, itemArt(it)?.secondary)
        }
    }

    @Test
    fun `every face picks its own pose for every animal, and Neutre is the plain mascot`() {
        val animals = listOf("Harfang des neiges", "Orignal", "Castor", "Tamia rayé")
        val faces = listOf("visage-content", "visage-surpris", "visage-clin-doeil", "visage-amoureux", "visage-endormi", "visage-etoiles")
        animals.forEach { animal ->
            val neutral = avatarArt(animal, itemArt("visage-neutre")?.expression)
            val poses = faces.map { avatarArt(animal, itemArt(it)?.expression) }
            assertEquals("$animal: each face needs its own pose", faces.size + 1, (poses + neutral).toSet().size)
        }
        assertEquals("one pose set per animal", 4, animals.map { avatarArt(it, null) }.toSet().size)
    }

    @Test
    fun `tops and hats have a moose cut, the other animals share theirs`() {
        listOf("hoodie", "chemise-rouge", "manteau-hiver", "chandail-hockey", "maillot-cycliste", "maillot-equipe",
            "tshirt-groupe", "impermeable", "beret", "chapeau-paille").forEach { id ->
            val art = itemArt(id)!!
            assertNotNull("$id has no moose cut", art.wornOnMoose)
            assertEquals(art.wornOnMoose, art.wornOn("Orignal"))
            listOf("Harfang des neiges", "Castor", "Tamia rayé").forEach { animal ->
                assertEquals("$id on $animal", art.worn, art.wornOn(animal))
            }
        }
        // the feet are the same on every animal
        val patins = itemArt("patins")!!
        assertEquals(patins.worn, patins.wornOn("Orignal"))
        assertEquals(patins.worn, patins.wornOn("Castor"))
    }

    @Test
    fun `clothes are drawn in the mascot's own box, so they land on its body`() {
        val drawables = File("src/main/res/drawable")
        fun viewport(file: File) = Regex("""android:viewportWidth="([0-9.]+)"[^>]*android:viewportHeight="([0-9.]+)"""")
            .find(file.readText())!!.destructured.let { (w, h) -> w to h }
        val mascots = drawables.listFiles { f -> f.name.matches(Regex("avatar_(harfang|orignal|castor|tamia)_.*\\.xml")) }!!
        val clothes = drawables.listFiles { f -> f.name.startsWith("avatar_wear_") }!!
        assertEquals(28, mascots.size)
        assertEquals(34, clothes.size)
        val box = mascots.map(::viewport).toSet().single()
        clothes.forEach { assertEquals("${it.name} isn't in the mascot's box", box, viewport(it)) }
    }
}
