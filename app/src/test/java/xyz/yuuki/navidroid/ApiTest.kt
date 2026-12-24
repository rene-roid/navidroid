package xyz.yuuki.navidroid

import okhttp3.mockwebserver.MockResponse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class ApiTest : ServerTest() {
    private val meta get() = app.cacheDir("meta")

    @Test
    fun whatOtherAppsAreHandedCannotLogIn() {
        on("getPlaylists") { ok(""""playlists":{"playlist":[{"id":"p","name":"List p","owner":"demo","songCount":1,"coverArt":"cp"}]}""") }
        val item = song("1").toMediaItem()
        val uris = listOf(item.mediaMetadata.artworkUri.toString()) + run { browseChildren(app, "home") }.orEmpty().map { it.mediaMetadata.artworkUri.toString() }
        for (u in uris) assertFalse(u, "secret" in u)
        assertTrue("$uris", "c1" in uris.first() && uris.any { "cp" in it })
    }
}
