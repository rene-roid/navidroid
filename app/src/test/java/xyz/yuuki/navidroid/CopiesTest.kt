package xyz.yuuki.navidroid

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CopiesTest {
    private val compact = "s@160opus"

    @Test
    fun aWholeCopyPlaysWhenItIsAtLeastAsGoodAsTheStream() {
        assertEquals("s@320mp3", copyToPlay(listOf("s@192mp3", "s@320mp3"), compact, wanted = 192, online = true))
        assertEquals("the original beats any bitrate", "s@0mp3", copyToPlay(listOf("s@0mp3", "s@320mp3"), compact, wanted = 192, online = true))
        assertEquals("the copy that took the original's place", compact, copyToPlay(listOf(compact, "s@320mp3"), compact, wanted = 0, online = true))
    }

    @Test
    fun aLesserCopyOnlyPlaysWithoutAServer() {
        assertNull(copyToPlay(listOf("s@192mp3"), compact, wanted = 0, online = true))
        assertEquals("s@192mp3", copyToPlay(listOf("s@96mp3", "s@192mp3"), compact, wanted = 0, online = false))
        assertNull(copyToPlay(emptyList(), compact, wanted = 0, online = false))
    }

    @Test
    fun keysSayTheirBitrateWhateverTheSongId() {
        assertEquals(192, keyBitrate("a@b@192mp3"))
        assertEquals(160, keyBitrate("s@160opus"))
        assertNull(keyBitrate("s@stream"))
    }
}
