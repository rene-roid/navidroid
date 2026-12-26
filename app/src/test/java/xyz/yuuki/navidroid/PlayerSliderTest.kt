package xyz.yuuki.navidroid

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import xyz.yuuki.navidroid.ui.glass.seekFraction
import xyz.yuuki.navidroid.ui.glass.seekReached
import xyz.yuuki.navidroid.ui.glass.sliderTouchFraction

class PlayerSliderTest {
    @Test
    fun playbackFractionStaysInRangeAndHandlesUnknownLength() {
        assertEquals(0.25f, seekFraction(25_000, 100_000), 0f)
        assertEquals(0f, seekFraction(-500, 100_000), 0f)
        assertEquals(1f, seekFraction(110_000, 100_000), 0f)
        assertEquals(0f, seekFraction(10_000, 0), 0f)
        assertEquals(0f, seekFraction(10_000, Long.MIN_VALUE), 0f)
    }

    @Test
    fun touchUsesTheFullTrackInEitherLayoutDirection() {
        assertEquals(0.25f, sliderTouchFraction(75f, 300, rtl = false), 0f)
        assertEquals(0.75f, sliderTouchFraction(75f, 300, rtl = true), 0f)
        assertEquals(0f, sliderTouchFraction(-200f, 300, rtl = false), 0f)
        assertEquals(1f, sliderTouchFraction(500f, 300, rtl = false), 0f)
        assertEquals(0f, sliderTouchFraction(75f, 0, rtl = false), 0f)
    }

    @Test
    fun forwardSeekHoldsUntilPlaybackActuallyReachesTheTarget() {
        assertFalse(seekReached(5_000, from = 5_000, target = 20_000))
        assertFalse(seekReached(19_999, from = 5_000, target = 20_000))
        assertTrue(seekReached(20_000, from = 5_000, target = 20_000))
        assertTrue(seekReached(20_100, from = 5_000, target = 20_000))
    }

    @Test
    fun backwardSeekWaitsForMovementThenAllowsThePollingDelay() {
        assertFalse(seekReached(20_000, from = 20_000, target = 19_950))
        assertFalse(seekReached(6_001, from = 20_000, target = 5_000))
        assertTrue(seekReached(5_200, from = 20_000, target = 5_000))
        assertTrue(seekReached(5_000, from = 20_000, target = 5_000))
    }

    @Test
    fun aSeekBeforeThisOneIsNotTakenForIt() {
        assertFalse(seekReached(70_000, from = 10_000, target = 30_000))
        assertFalse(seekReached(10_000, from = 80_000, target = 40_000))
    }
}
