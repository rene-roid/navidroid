package xyz.yuuki.navidroid

import android.content.Intent
import android.media.AudioManager
import android.os.Bundle
import android.os.Looper
import androidx.media3.common.Player
import androidx.media3.session.MediaSession
import okhttp3.mockwebserver.MockResponse
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ServiceController
import java.time.Duration
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.Future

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

    private fun asks(method: String) = asked.count { it.method == method }

    /** A song that was playing when the server stopped answering, once the quick tries to go on are over. */
    private fun startAndLoseTheServer(): Player {
        for (m in listOf("ping", "stream")) on(m) { MockResponse().setResponseCode(503) }
        leaveQueue("1", "2")
        val player = start()
        until("the queue to come back") { player.mediaItemCount == 2 }
        player.play()
        // Between two of its quick tries it isn't stopped for this long.
        var stopped = 0
        until("it to give up") {
            stopped = if (player.playerError != null) stopped + 1 else 0
            asks("ping") >= 3 && stopped > 100
        }
        return player
    }

    @Test
    fun aSongStoppedByAServerOutOfReachGoesOnOnceItIsBack() {
        val player = startAndLoseTheServer()
        on("ping") { ok() }
        val before = asks("stream")
        // The network never changed, so nothing but the app itself can find out.
        until("the song to be asked for again") { asks("stream") > before }
        assertTrue(player.playWhenReady)
    }

    @Test
    fun aSongStoppedByAServerOutOfReachDoesNotTalkOverAnotherApp() {
        val player = startAndLoseTheServer()
        shadowOf(app.getSystemService(AudioManager::class.java)).setIsMusicActive(true)
        app.api.online.value = false
        app.api.online.value = true
        until("the song to load again") { player.playerError == null }
        assertFalse("music started over the other app", player.playWhenReady)
    }

    @Test
    fun aPausedSongDoesNotKeepAskingForAServer() {
        val player = startAndLoseTheServer()
        player.pause()
        until("the wait to end") { true }
        repeat(100) { shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1)) }
        val before = asks("ping")
        repeat(100) { shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1)) }
        assertEquals(before, asks("ping"))
    }

    @Test
    fun aQueueThatCannotBeSavedDoesNotCloseTheApp() {
        val crashes = CopyOnWriteArrayList<Throwable>()
        val before = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { _, e -> crashes += e }
        try {
            // A file that is a folder refuses writes like a full disk does.
            saved.mkdirs()
            val player = start()
            Thread.sleep(100)
            until("it to be ready") { true }
            player.setMediaItem(song("1").toMediaItem())
            until("it to be saved") { true }
            Thread.sleep(300)
        } finally {
            Thread.setDefaultUncaughtExceptionHandler(before)
        }
        assertEquals(emptyList<Throwable>(), crashes)
    }

    @Test
    fun aServiceThatEndsBeforeTheQueueIsBackKeepsIt() {
        leaveQueue("1", "2")
        // Whether it was lost came down to which of two threads was faster.
        repeat(10) {
            start()
            service!!.destroy()
            service = null
            until("everything to settle") { true }
            Thread.sleep(50)
        }
        val player = start()
        until("the queue to come back") { player.mediaItemCount == 2 }
        assertEquals(1, player.currentMediaItemIndex)
        assertEquals(5000, player.currentPosition)
    }

    @Test
    fun whereItWasSurvivesTheServiceEnding() {
        leaveQueue("1", "2", "3")
        val player = start()
        until("the queue to come back") { player.mediaItemCount == 3 }
        player.seekTo(2, 42_000)
        service!!.destroy()
        service = null
        until("everything to settle") { true }
        Thread.sleep(300)
        val again = start()
        until("the queue to come back") { again.mediaItemCount == 3 }
        assertEquals(2 to 42_000L, again.currentMediaItemIndex to again.currentPosition)
    }

    /** Another app, one Media3 has no reason to trust. */
    private fun other(name: String) =
        MediaSession.ControllerInfo.createTestOnlyControllerInfo(name, 1, 12_345, MediaSession.ControllerInfo.LEGACY_CONTROLLER_VERSION, 0, false, Bundle.EMPTY, true)

    /** What the service lets the app [name] do with the player. */
    private fun allowed(name: String): Player.Commands {
        val who = other(name)
        // Media3 keeps to itself the step that asks the service.
        val session = MediaSession::class.java.getDeclaredMethod("getImpl").apply { isAccessible = true }.invoke(service!!.get().onGetSession(who))!!
        val answer = session.javaClass.getMethod("onConnectOnHandler", who.javaClass).apply { isAccessible = true }.invoke(session, who) as Future<*>
        return (answer.get() as MediaSession.ConnectionResult).availablePlayerCommands
    }

    @Test
    fun androidAutoPlaysWithoutAccessToTheNotifications() {
        start()
        val auto = allowed("com.google.android.projection.gearhead")
        val another = allowed("some.other.app")
        for (command in listOf(Player.COMMAND_PLAY_PAUSE, Player.COMMAND_SET_MEDIA_ITEM, Player.COMMAND_SEEK_TO_NEXT)) {
            assertTrue("Android Auto: $command", auto.contains(command))
            assertFalse("another app: $command", another.contains(command))
        }
    }

    @Test
    fun theHeartShowsWithNoScreenOpen() {
        leaveQueue("1", "2")
        start()
        val session = service!!.get().onGetSession(other("a.car"))!!
        until("the heart") { session.mediaButtonPreferences.isNotEmpty() }
    }

    @Test
    fun playOnTheWidgetWithNothingToPlayLeavesTheAppRunning() {
        val press = Intent(app, PlaybackService::class.java).putExtra(EXTRA_PLAY, true)
        service = Robolectric.buildService(PlaybackService::class.java, press).create().startCommand(0, 1)
        // What Android waits 30 seconds for before it closes the app.
        until("the notification to come and go") { shadowOf(service!!.get()).isForegroundStopped }
        assertTrue(shadowOf(service!!.get()).isStoppedBySelf)
    }
}
