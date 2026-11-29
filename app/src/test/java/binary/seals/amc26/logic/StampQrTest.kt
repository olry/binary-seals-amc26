package binary.seals.amc26.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StampQrTest {
    @Test
    fun `encode then parse gives the event id back`() {
        assertEquals("st-viateur-bagel", StampQr.parse(StampQr.encode("st-viateur-bagel")))
    }

    @Test
    fun `surrounding whitespace from scanners is ignored`() {
        assertEquals("market", StampQr.parse("  amc26:stamp:market\n"))
    }

    @Test
    fun `codes that aren't ours are rejected`() {
        listOf("https://example.com", "market", "amc26:other:market", "AMC26:STAMP:market", "").forEach {
            assertNull(it, StampQr.parse(it))
        }
    }

    @Test
    fun `malformed ids are rejected`() {
        listOf("amc26:stamp:", "amc26:stamp:has space", "amc26:stamp:../etc", "amc26:stamp:" + "x".repeat(101)).forEach {
            assertNull(it, StampQr.parse(it))
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun `encoding a bad id fails loudly`() {
        StampQr.encode("not ok")
    }
}
