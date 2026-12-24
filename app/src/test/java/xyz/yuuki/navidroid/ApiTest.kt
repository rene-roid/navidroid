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
    fun anAnswerCountsEvenWhenThePhoneHasNoRoomToKeepIt() {
        on("getPlaylist") { ok(playlistJson("p", "1", "2")) }
        // A folder that is a file refuses writes like a full disk does.
        meta.deleteRecursively()
        meta.writeText("")
        assertEquals(listOf("1", "2"), run { app.api.collection(Kind.Playlist, "p") }.songs.map { it.id })
    }

    @Test
    fun aWifiSignInPageIsNotAnAnswer() {
        on("getPlaylist") { ok(playlistJson("p", "1", "2")) }
        run { app.api.collection(Kind.Playlist, "p") }
        for (m in listOf("getPlaylist", "ping")) on(m) { MockResponse().setBody("<html>Sign in to this Wi-Fi</html>").setHeader("Content-Type", "text/html") }
        assertEquals("the copy on disk stands in", listOf("1", "2"), run { app.api.collection(Kind.Playlist, "p") }.songs.map { it.id })
    }

    @Test
    fun savedAnswersLeaveNoLeftovers() {
        on("getPlaylist") { ok(playlistJson("p", "1")) }
        repeat(3) { run { app.api.collection(Kind.Playlist, "p") } }
        assertEquals(1, meta.listFiles()!!.size)
    }

    @Test
    fun whatOtherAppsAreHandedCannotLogIn() {
        on("getPlaylists") { ok(""""playlists":{"playlist":[{"id":"p","name":"List p","owner":"demo","songCount":1,"coverArt":"cp"}]}""") }
        val item = song("1").toMediaItem()
        val uris = listOf(item.mediaMetadata.artworkUri.toString()) + run { browseChildren(app, "home") }.orEmpty().map { it.mediaMetadata.artworkUri.toString() }
        for (u in uris) assertFalse(u, "secret" in u)
        assertTrue("$uris", "c1" in uris.first() && uris.any { "cp" in it })
    }
}
