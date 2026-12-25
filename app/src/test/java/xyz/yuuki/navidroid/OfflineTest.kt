package xyz.yuuki.navidroid

import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.media3.common.C
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.exoplayer.offline.Download
import okhttp3.mockwebserver.MockResponse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowNetworkCapabilities
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class OfflineTest : ServerTest() {
    private val offline get() = app.offline

    /** Each quality is a file of its own byte, so what was read says where it came from. */
    private fun audio(r: Req): ByteArray = ByteArray(if (r["format"] == "opus") 40_000 else 60_000) { _ -> (r["maxBitRate"]?.toInt() ?: 1).toByte() }

    @Before
    fun audioAndCovers() {
        app.prefs.downloadBitrate = 160
        app.prefs.streamBitrateMobile = 96
        app.prefs.streamBitrateWifi = 96
        app.prefs.wifiOnlyDownloads = false
        on("getCoverArt") { cover(it["id"]!!) }
        on("stream") { r ->
            val all = audio(r)
            val from = r.http.getHeader("Range")?.removePrefix("bytes=")?.substringBefore('-')?.toInt() ?: 0
            if (from == 0) bytes(all) else bytes(all.copyOfRange(from, all.size)).setResponseCode(206).setHeader("Content-Range", "bytes $from-${all.size - 1}/${all.size}")
        }
    }

    private fun cover(id: String) = bytes(id.toByteArray()).setHeader("Content-Type", "image/jpeg")

    private fun DataSource.read(from: Long, n: Int): List<Byte> {
        val out = ByteArray(n)
        var got = 0
        try {
            open(DataSpec.Builder().setUri(songUri("1")).setKey("1").setPosition(from).build())
            while (got < n) read(out, got, n - got).also { if (it == C.RESULT_END_OF_INPUT) return out.take(got) else got += it }
        } finally {
            close()
        }
        return out.toList()
    }

    /** The two ends of one song read through one source, as the player does around a dropped connection or a seek. */
    private fun ends(between: () -> Unit) = run {
        val s = offline.playback.createDataSource()
        val head = s.read(0, 10_000)
        between()
        (head + s.read(10_000, 10_000)).toSet()
    }

    @Test
    fun aSongKeepsItsQualityWhenTheNetworkChangesHalfwayThrough() {
        assertEquals(setOf(96.toByte()), ends { app.prefs.streamBitrateMobile = 32; app.prefs.streamBitrateWifi = 32 })
    }

    @Test
    fun aHalfDownloadedSongIsNotSplicedWithAStream() {
        // Downloads wait for a network that Android has checked.
        val cm = app.getSystemService(ConnectivityManager::class.java)
        shadowOf(cm).setNetworkCapabilities(cm.activeNetwork, ShadowNetworkCapabilities.newInstance().also { shadowOf(it).addCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) })
        offline.manager.resumeDownloads()
        // The download stops partway: its start is on disk and nothing says how it goes on.
        on("stream") { r -> if (r["format"] == "opus") bytes(audio(r).copyOf(12_000)).setHeader("Content-Length", 40_000).setSocketPolicy(okhttp3.mockwebserver.SocketPolicy.DISCONNECT_AT_END) else bytes(audio(r)) }
        offline.pin(playlist("p", "1").also { on("getPlaylist") { ok(playlistJson("p", "1")) } })
        until("part of the download to be on disk") { offline.cache.getCachedSpans("1").sumOf { it.length } > 0 }
        assertEquals("one quality from end to end", 1, run { offline.playback.createDataSource().read(0, 20_000) }.toSet().size)
    }

    @Test
    fun aSongHeardWholePlaysOfflineWhateverTheNetworkWas() {
        app.prefs.streamBitrateMobile = 0
        app.prefs.streamBitrateWifi = 0
        run { offline.playback.createDataSource().read(0, 60_001) }
        app.prefs.streamBitrateMobile = 96
        app.prefs.streamBitrateWifi = 96
        server.shutdown()
        run { app.api.pickFastest() }
        assertEquals(60_000, run { offline.playback.createDataSource().read(0, 60_000) }.size)
    }

    private fun settled() = until("the sync to end") { !offline.syncing.value }
    private fun downloads() = offline.states.value.keys

    @Test
    fun whatIsPinnedDuringASyncDownloadsToo() {
        val covers = CountDownLatch(1)
        on("getCoverArt") { covers.await(5, TimeUnit.SECONDS); cover(it["id"]!!) }
        on("getPlaylist") { ok(playlistJson(it["id"]!!, if (it["id"] == "a") "1" else "2")) }
        offline.pin(playlist("a", "1"))
        until("the first sync to reach the covers") { asked.any { it.method == "getCoverArt" } }
        offline.pin(playlist("b", "2"))
        covers.countDown()
        until("both to be queued") { downloads() == setOf("1", "2") }
    }

    @Test
    fun whatIsUnpinnedDuringASyncStaysGone() {
        val slow = CountDownLatch(1)
        on("getPlaylist") { slow.await(5, TimeUnit.SECONDS); ok(playlistJson("a", "1")) }
        offline.pin(playlist("a", "1"))
        until("the sync to ask") { asked.any { it.method == "getPlaylist" } }
        offline.unpinAll()
        slow.countDown()
        settled()
        Thread.sleep(200)
        settled()
        assertEquals(null, offline.snapshot(Kind.Playlist, "a"))
        assertEquals(emptySet<String>(), downloads())
    }

    @Test
    fun aPlaylistDeletedOnTheServerDoesNotHoldUpTheRest() {
        on("getPlaylist") { ok(playlistJson(it["id"]!!, *if (it["id"] == "a") arrayOf("1", "2") else arrayOf("3"))) }
        offline.pin(playlist("a", "1", "2"), playlist("b", "3"))
        until("all three to be queued") { downloads() == setOf("1", "2", "3") }
        settled()
        app.prefs.lastSync = 0
        on("getPlaylist") { if (it["id"] == "b") refused("Playlist not found") else ok(playlistJson("a", "1")) }
        offline.sync()
        until("the song that left the other playlist to go") { downloads() == setOf("1", "3") }
        settled()
        assertTrue("the sync counts as done", app.prefs.lastSync > 0)
    }

    @Test
    fun aFailedAlbumDoesNotCostADecadeItsDownloads() {
        fun album(id: String) = """{"id":"$id","name":"$id","year":1995}"""
        on("getAlbumList2") { ok(""""albumList2":{"album":[${album("x")},${album("y")}]}""") }
        on("getAlbum") { ok(""""album":{"id":"${it["id"]}","name":"n","song":[${songJson(if (it["id"] == "x") "1" else "2")}]}""") }
        offline.pin(run { app.api.collection(Kind.Decade, "1990") })
        until("both to be queued") { downloads() == setOf("1", "2") }
        settled()
        app.cacheDir("meta").listFiles()!!.forEach { it.delete() }
        on("getAlbum") { if (it["id"] == "y") refused("Temporary failure") else ok(""""album":{"id":"x","name":"n","song":[${songJson("1")}]}""") }
        offline.sync()
        settled()
        Thread.sleep(200)
        settled()
        assertEquals(setOf("1", "2"), downloads())
    }

    @Test
    fun coversGoWithTheDownloadsTheyCameWith() {
        on("getPlaylist") { ok(playlistJson(it["id"]!!, if (it["id"] == "a") "1" else "2")) }
        offline.pin(playlist("a", "1"), playlist("b", "2"))
        until("the covers of both playlists and their songs") { asked.count { it.method == "getCoverArt" } == 4 }
        settled()
        val both = offline.bytesUsed()
        offline.unpin(Kind.Playlist, "b")
        until("its covers to go") { offline.bytesUsed() == both / 2 }
        settled()
        assertTrue(offline.coverFile("c1").exists())
        offline.unpinAll()
        until("nothing left") { offline.bytesUsed() == 0L }
    }

    @Test
    fun anErrorIsNotKeptAsACover() {
        on("getCoverArt") { refused("Artwork not found") }
        on("getPlaylist") { ok(playlistJson("a", "1")) }
        offline.pin(playlist("a", "1"))
        until("the cover to be asked for") { asked.any { it.method == "getCoverArt" } }
        settled()
        assertEquals(0L, offline.bytesUsed())
    }

    @Test
    fun downloadsCutShortGoOnAtTheNextSync() {
        on("getPlaylist") { ok(playlistJson("a", "1")) }
        offline.pin(playlist("a", "1"))
        until("it to be queued") { downloads() == setOf("1") }
        settled()
        // The app was closed before it could download, and is opened hours later.
        val started = shadowOf(app)
        while (started.nextStartedService != null) {}
        offline.sync()
        settled()
        assertEquals(DownloadSvc::class.java.name, started.nextStartedService?.component?.className)
    }

    @Test
    fun clearingTheSongCacheWhileOnePlaysDoesNotChangeItsQuality() {
        app.prefs.streamBitrateMobile = 0
        app.prefs.streamBitrateWifi = 0
        run { offline.playback.createDataSource().read(0, 60_001) }
        // Heard whole at home, and now again out of it.
        app.prefs.streamBitrateMobile = 96
        app.prefs.streamBitrateWifi = 96
        assertEquals(setOf(1.toByte()), ends { offline.clearStreamCache() })
    }

    @Test
    fun whatIsPinnedAgainWhileItIsBeingRemovedComesBack() {
        on("getPlaylist") { ok(playlistJson("a", "1")) }
        until("the downloads to be read") { offline.manager.isInitialized }
        // A long playlist takes a while to go, song by song.
        offline.states.value = mapOf("1" to Download.STATE_REMOVING)
        offline.pin(playlist("a", "1"))
        until("it to be queued anew") { offline.manager.currentDownloads.any { it.request.id == "1" } }
    }

    @Test
    fun anAnswerThatMayPassDoesNotCountAsASync() {
        on("getPlaylist") { ok(playlistJson("a", "1")) }
        offline.pin(playlist("a", "1"))
        until("it to be queued") { downloads() == setOf("1") }
        settled()
        app.prefs.lastSync = 0
        on("getPlaylist") { MockResponse().setBody("""{"subsonic-response":{"status":"failed","error":{"code":40,"message":"Wrong username or password"}}}""") }
        offline.sync()
        settled()
        assertEquals(0, app.prefs.lastSync)
        assertEquals(setOf("1"), downloads())
    }
}
