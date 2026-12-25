package xyz.yuuki.navidroid

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import xyz.yuuki.navidroid.ui.glass.OVER_COLOUR
import xyz.yuuki.navidroid.ui.glass.contrast
import xyz.yuuki.navidroid.ui.glass.readable

class StyleTest {
    @Test
    fun liquidGlassIsTheDefaultWhereItCanBeDrawn() {
        assertTrue(usesGlass(STYLE_UNSET, 33))
        assertTrue(usesGlass(STYLE_UNSET, 36))
        assertFalse(usesGlass(STYLE_UNSET, 32))
    }

    @Test
    fun whatWasPickedStaysAndOldAndroidsAreAlwaysClassic() {
        assertFalse(usesGlass(STYLE_CLASSIC, 36))
        assertTrue(usesGlass(STYLE_GLASS, 36))
        // Restored from a newer phone's backup.
        assertFalse(usesGlass(STYLE_GLASS, 30))
    }

    @Test
    fun anyAccentCanBeReadOnBothPagesAndAGoodOneIsLeftAlone() {
        for (c in listOf(Color.White, Color.Black, Color.Yellow, Color(0xFF0085FF), Color(0xFF14B8A6), Color(0xFFF59E0B), Color(0xFF1A0033))) {
            assertTrue("$c on white", contrast(readable(c, dark = false), Color.White) >= 3f)
            assertTrue("$c on black", contrast(readable(c, dark = true), Color.Black) >= 3f)
            assertTrue("$c on a coloured page", contrast(readable(c, dark = true, OVER_COLOUR), Color(0xFF463C4B)) >= 2.8f)
        }
        assertEquals(Color(0xFF0085FF), readable(Color(0xFF0085FF), dark = true))
    }
}
