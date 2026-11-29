package binary.seals.amc26.ui.passport

import binary.seals.amc26.R
import org.junit.Assert.assertEquals
import org.junit.Test

class DancingMascotTest {
    @Test
    fun `the dance goes through every Figma frame`() {
        val frames = setOf("Repos", "Inspire", "Expire", "Cligne", "Touché", "Saut-prépa", "Saut-haut", "Atterrit")
        assertEquals(frames, MascotDance.map { it.first.name }.toSet())
    }

    @Test
    fun `every animal dances as itself`() {
        assertEquals(R.drawable.dance_castor, danceArt("Castor").body)
        assertEquals(R.drawable.dance_tamia, danceArt("Tamia rayé").body)
        assertEquals(R.drawable.dance_orignal, danceArt("Orignal").body)
        assertEquals(R.drawable.dance_harfang, danceArt("Harfang des neiges").body)
    }
}
