package xyz.yuuki.navidroid

import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import okhttp3.mockwebserver.SocketPolicy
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
    fun aLongPlaylistFitsInTheRequest() {
        // What nginx and Cloudflare take before answering 414.
        val room = 8_000
        for (m in listOf("updatePlaylist", "createPlaylist")) on(m) { if (it.http.requestUrl.toString().length > room) MockResponse().setResponseCode(414) else ok(playlistJson("p")) }
        val ids = List(500) { "0123456789abcdef0123456789abcde$it" }
        run { app.api.addToPlaylist("p", ids) }
        assertEquals(ids, asked.last { it.method == "updatePlaylist" }.all("songIdToAdd"))
        run { app.api.createPlaylist("New", ids) }
        assertEquals(ids, asked.last { it.method == "createPlaylist" }.all("songId"))
    }

    @Test
    fun playsHeardOfflineAreSentOnceWhateverTheIdLooksLike() {
        val ids = List(5) { "ext:provider:$it" }
        app.prefs.pendingScrobbles = ids.mapIndexed { i, id -> "$id:${1_700_000_000_000 + i}" }
        val both = CountDownLatch(2)
        on("scrobble") {
            both.countDown()
            both.await(300, TimeUnit.MILLISECONDS)
            ok()
        }
        // The network came back twice in a row, as it does when Wi-Fi takes over from mobile data.
        run { app.api.pickFastest() }
        run { app.api.pickFastest() }
        until("every play to be sent") { app.prefs.pendingScrobbles.isEmpty() }
        assertEquals(ids, asked.filter { it.method == "scrobble" }.map { it["id"] })
        assertEquals("1700000000000", asked.first { it.method == "scrobble" }["time"])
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

    /** The songs of playlist "p" as the server keeps them, edited the way it is asked to. */
    private var held = emptyList<String>()

    private fun edit(r: Req) {
        // Navidrome leaves the songs as they are when it is given none.
        if (r.method == "createPlaylist") held = r.all("songId").ifEmpty { held }
        val gone = r.all("songIndexToRemove").map { it.toInt() }
        held = held.filterIndexed { i, _ -> i !in gone }
    }

    private fun draft(vararg ids: String) = EditDraft("List p", "", false, ids.map(::song))

    @Test
    fun editingAPlaylistThatChangedMeanwhileLosesNothing() {
        held = listOf("new", "1", "2", "3")
        on("getPlaylist") { ok(playlistJson("p", *held.toTypedArray())) }
        for (m in listOf("createPlaylist", "updatePlaylist")) on(m) { edit(it); ok() }
        // Opened before "new" was added elsewhere. Then one song is dropped, or the rest are put in another order.
        for (d in listOf(draft("1", "3"), draft("3", "2", "1"))) {
            val saved = runCatching { run { app.api.editPlaylist("p", listOf("1", "2", "3").map(::song), d) } }
            assertEquals(listOf("new", "1", "2", "3"), held)
            assertTrue("it says so", saved.isFailure)
        }
    }

    @Test
    fun aRemovalWhoseAnswerGotLostTakesNoOtherSong() {
        held = listOf("1", "2", "3", "4")
        val songs = held.map(::song)
        on("getPlaylist") { ok(playlistJson("p", *held.toTypedArray())) }
        // Two addresses of the same server. The first one dies once the change is made, with its answer on the way.
        val (first, second) = listOf("localhost", "127.0.0.1").map { "http://$it:${server.port}" }
        app.prefs.endpoints = listOf(first, second)
        app.api.endpoint.value = first
        var dead = false
        fun atFirst(r: Req) = r.http.getHeader("Host")!!.startsWith("localhost")
        on("ping") { if (dead && atFirst(it)) MockResponse().setResponseCode(502) else ok() }
        on("updatePlaylist") {
            edit(it)
            dead = true
            if (atFirst(it)) MockResponse().setResponseCode(502) else ok()
        }
        runCatching { run { app.api.editPlaylist("p", songs, draft("1", "3", "4")) } }
        assertEquals(listOf("1", "3", "4"), held)
        // Saving again finds it done.
        run { app.api.editPlaylist("p", songs, draft("1", "3", "4")) }
        assertEquals(listOf("1", "3", "4"), held)
    }

    @Test
    fun aRemovalOverADyingConnectionTakesNoOtherSong() {
        held = listOf("1", "2", "3", "4")
        val songs = held.map(::song)
        on("getPlaylist") { ok(playlistJson("p", *held.toTypedArray())) }
        on("updatePlaylist") { edit(it); if (it.http.sequenceNumber > 0) MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AFTER_REQUEST) else ok() }
        // One request on the connection first, as OkHttp only sends again over one it kept.
        run { app.api.collection(Kind.Playlist, "p") }
        runCatching { run { app.api.editPlaylist("p", songs, draft("1", "3", "4")) } }
        assertEquals(listOf("1", "3", "4"), held)
    }

    /** Like Navidrome 0.64.2 with a file gone: the playlist comes without it, and only the list of playlists and the positions still count it. */
    private fun missingFirstSong() {
        held = listOf("gone", "1", "2")
        on("getPlaylist") { ok(playlistJson("p", "1", "2")) }
        on("getPlaylists") { ok(""""playlists":{"playlist":[{"id":"p","name":"List p","owner":"demo","songCount":${held.size}}]}""") }
        for (m in listOf("createPlaylist", "updatePlaylist")) on(m) { edit(it); ok() }
    }

    @Test
    fun aSongTheServerHidesDoesNotShiftARemoval() {
        missingFirstSong()
        runCatching { run { app.api.editPlaylist("p", listOf("1", "2").map(::song), draft("1")) } }
        assertEquals(listOf("gone", "1", "2"), held)
    }

    @Test
    fun songsTheServerHidesGoOnlyWhenAgreedTo() {
        missingFirstSong()
        val songs = listOf("1", "2").map(::song)
        val asks = runCatching { run { app.api.editPlaylist("p", songs, draft("1")) } }.exceptionOrNull()
        assertEquals(1, (asks as MissingSongs).count)
        run { app.api.editPlaylist("p", songs, draft("1"), dropMissing = true) }
        assertEquals(listOf("1"), held)
    }

    @Test
    fun emptyingAPlaylistTakesTheSongsTheServerHidesToo() {
        missingFirstSong()
        run { app.api.editPlaylist("p", listOf("1", "2").map(::song), draft(), dropMissing = true) }
        assertEquals(emptyList<String>(), held)
    }

    @Test
    fun aLongListFollowsARedirect() {
        // An address saved with http, on a server that sends everything on to https.
        val old = MockWebServer()
        old.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest) = MockResponse().setResponseCode(301).setHeader("Location", server.url(request.path!!).toString())
        }
        old.start()
        app.prefs.endpoints = listOf("http://localhost:${old.port}")
        app.api.endpoint.value = app.prefs.endpoints[0]
        val ids = List(500) { "0123456789abcdef0123456789abcde$it" }
        run { app.api.addToPlaylist("p", ids) }
        old.shutdown()
        assertEquals(ids, asked.last { it.method == "updatePlaylist" }.all("songIdToAdd"))
        assertEquals("demo", asked.last()["u"])
    }

    @Test
    fun aLongListIsNotSentOnToAnotherServer() {
        // The sign-in page of a Wi-Fi, which every address leads to.
        val portal = MockWebServer()
        portal.start()
        portal.enqueue(MockResponse().setBody("<html>Sign in to this Wi-Fi</html>"))
        on("updatePlaylist") { MockResponse().setResponseCode(302).setHeader("Location", "http://127.0.0.1:${portal.port}/") }
        app.prefs.endpoints = listOf("http://localhost:${server.port}")
        app.api.endpoint.value = app.prefs.endpoints[0]
        runCatching { run { app.api.addToPlaylist("p", List(500) { "0123456789abcdef0123456789abcde$it" }) } }
        val got = List(portal.requestCount) { portal.takeRequest().run { requestUrl.toString() + body.readUtf8() } }
        portal.shutdown()
        assertTrue("$got", got.isNotEmpty() && got.none { "secret" in it })
    }
}
