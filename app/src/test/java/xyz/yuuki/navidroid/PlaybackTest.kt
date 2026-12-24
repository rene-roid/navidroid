package xyz.yuuki.navidroid

import android.content.Intent
import androidx.media3.common.Player
import okhttp3.mockwebserver.MockResponse
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ServiceController
import java.util.concurrent.CopyOnWriteArrayList

class PlaybackTest : ServerTest() {
    private var service: ServiceController<PlaybackService>? = null
    private val saved get() = app.dir("queue.json")

    /** The service as Android starts it, with whatever queue the last one left. */
    private fun start(): Player {
        service = Robolectric.buildService(PlaybackService::class.java).create()
        return Jam.player!!
    }

    private fun leaveQueue(vararg ids: String, rest: String = "") = saved.writeText("""{"items":[${ids.joinToString { songJson(it) }}],"index":1,"position":5000$rest}""")

    @After
    fun stop() {
        service?.destroy()
    }

    @Test
    fun aRestoredSongThatFailsToLoadStaysPaused() {
        on("stream") { MockResponse().setResponseCode(503) }
        leaveQueue("1", "2")
        val player = start()
        until("the song to fail") { player.playerError != null }
        until("a second try") { player.playerError == null }
        assertFalse("music started by itself", player.playWhenReady)
    }
}
