package xyz.yuuki.navidroid

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import xyz.yuuki.navidroid.ui.Route
import xyz.yuuki.navidroid.ui.action
import xyz.yuuki.navidroid.ui.canSave
import xyz.yuuki.navidroid.ui.decodeRoute
import xyz.yuuki.navidroid.ui.encode
import kotlin.random.Random

class OctoTest {
    private val own = Song.from(JSONObject("""{"id":"same"}"""))
    private val stream = own.copy(isExternal = true)
    private val saving = Acquisition(LibraryState.Saving)
    private val failed = Acquisition(LibraryState.Failed)
    private val saved = Acquisition(LibraryState.Saved)

    @Test fun onlyTheServerFlagIdentifiesOutsideSongs() {
        assertFalse(own.isExternal)
        assertFalse(Song.from(JSONObject("""{"id":"ext-1","isExternal":false}""")).isExternal)
        assertEquals(stream, Song.from(JSONObject(stream.toJson().toString())))
        assertEquals(own, Song.from(own.toJson()))
    }

    @Test fun onlyAcquisitionsEnablesDiscover() {
        fun server(name: String) = JSONObject("""{"openSubsonicExtensions":[{"name":"$name"}]}""")
        assertFalse(supportsDiscovery(JSONObject()))
        assertFalse(supportsDiscovery(server("octoRadioDiscovery")))
        assertTrue(supportsDiscovery(server("octoAcquisitions")))
        assertEquals(Route.Discover, decodeRoute(Route.Discover.encode()))
    }

    @Test fun weeklyIsIdentifiedByCommentNotName() {
        val playlist = Playlist("p", "Weekly Discovery", "", "", 3, 0, null)
        assertFalse(playlist.weekly)
        assertFalse(playlist.copy(comment = "other hibiki:weekly").weekly)
        val weekly = playlist.copy(name = "Picks", comment = "hibiki:weekly demo")
        assertTrue(weekly.weekly)
        val collection = Collection.of(weekly, listOf(stream))
        assertNull(collection.displayDescription)
        assertEquals(weekly.comment, collection.description)
    }

    @Test fun newestSongJobWinsAndAlbumJobsAreIgnored() {
        val result = acquisitions(JSONObject("""{"acquisitions":{"acquisition":[
            {"id":"a","kind":"album","state":"done"},
            {"id":"b","state":"downloading"},
            {"id":"b","state":"failed"},
            {"id":"c","state":"done","libraryId":"new"},
            {"id":"d","state":"failed"},
            {"id":"e","state":"done","libraryId":null}
        ]}}"""))
        assertEquals(mapOf("b" to saving, "c" to saved.copy(libraryId = "new"), "d" to failed, "e" to saved), result)
    }

    @Test fun verificationHoldsOverrideInProgressStatesWithoutFastPolling() {
        val jobs = acquisitions(JSONObject("""{"acquisitions":{"acquisition":[
            {"id":"same","state":"verifying","keepAnyway":true,"key":"job/1 + 2","note":"Low confidence"},
            {"id":"same","state":"queued","keepAnyway":true,"key":"old"},
            {"id":"b","state":"queued","keepAnyway":true,"key":"job-b"},
            {"id":"c","state":"verifying","keepAnyway":false,"key":"job-c"}
        ]}}"""))
        val held = jobs.getValue(stream.id)
        assertEquals(Acquisition(LibraryState.Held, keepKey = "job/1 + 2"), held)
        assertEquals(LibraryState.Held, jobs.getValue("b").state)
        assertFalse(held.busy)
        assertTrue(held.state.canSave)
        assertEquals("Save it anyway", held.state.action)
        assertEquals(LibraryState.Saved, own.libraryState(held))
        assertEquals(saving, jobs["c"])
        assertTrue(saving.busy)
    }

    @Test fun confirmingAHoldWaitsForTheRowToChangeAndNeverHidesANewHold() {
        val held = Acquisition(LibraryState.Held, keepKey = "first")
        val confirming = held.copy(state = LibraryState.Saving)
        val other = held.copy(keepKey = "second")
        assertEquals(held, nextAcquisition(saving, held, 200))
        assertEquals(confirming, nextAcquisition(confirming, held, -1))
        assertEquals(confirming, nextAcquisition(confirming, held, 2_000))
        assertEquals(other, nextAcquisition(confirming, other, 2_000))
        assertEquals(saving, nextAcquisition(confirming, saving, 2_000))
        assertEquals(saved, nextAcquisition(confirming, saved, 2_000))
        assertEquals(held, nextAcquisition(saving, held, null))
    }

    @Test fun localTracksNeverShowAnAcquisitionBadge() {
        assertEquals(LibraryState.Saved, own.libraryState(failed))
        assertEquals(LibraryState.Streaming, stream.libraryState(null))
        for (job in listOf(saving, failed, saved)) assertEquals(job.state, stream.libraryState(job))
    }

    @Test fun retriesAllowTimeForTheNewJobToAppear() {
        assertEquals(saving, nextAcquisition(saving, failed, -1))
        assertEquals(saving, nextAcquisition(saving, failed, 500))
        assertEquals(saving, nextAcquisition(saving, null, 2_000))
        assertEquals(failed, nextAcquisition(saving, null, 6_000))
        assertEquals(saved, nextAcquisition(saving, saved, 100))
        assertEquals(saved, nextAcquisition(saved, null, null))
        assertEquals(failed, nextAcquisition(saving, failed, null))
    }

    @Test fun radioStartsImmediatelyThenUsesOnlyTheLastCompletion() {
        val tap = stream.copy(id = "tap").radioSeed
        val first = stream.copy(id = "first").radioSeed
        val second = stream.copy(id = "second").radioSeed
        val radio = DiscoveryRadio(tap)
        assertEquals(tap, radio.seed(0))
        assertNull(radio.seed(6))
        radio.finished(first)
        assertEquals(first, radio.seed(5))
        assertEquals(first, radio.seed(1))
        radio.finished(second)
        assertNull(radio.seed(25))
        assertEquals(second, radio.seed(5))
    }

    @Test fun radioRejectsOwnedQueuedAndDuplicateSongs() {
        val a = stream.copy(id = "a")
        assertEquals(listOf(a), outsideSongs(listOf(own.copy(id = "local"), stream, a, a), setOf(stream.id)))
    }

    @Test fun recentSeedsPreferFreshPlaysAndSpreadArtists() {
        val played = (1..10).map { own.copy(id = "$it", artist = "artist $it") }
        val fresh = stream.copy(artist = played.first().artist)
        assertEquals(listOf(fresh) + played.drop(1).take(5), recentSeeds(listOf(fresh), played))
    }

    @Test fun externalRequiresNinetyPercentOrNaturalEndEvenForLongSongs() {
        assertFalse(scrobbleDue(true, 600_000, 539_999, false))
        assertTrue(scrobbleDue(true, 600_000, 540_000, false))
        assertFalse(scrobbleDue(true, 0, 900_000, false))
        assertTrue(scrobbleDue(true, 0, 30_000, true))
        assertTrue(scrobbleDue(false, 600_000, 240_000, false))
        assertTrue(scrobbleDue(false, 120_000, 60_000, false))
    }

    @Test fun clearedRadioStaysEmptyAfterRestoringAnExternalTrack() {
        assertEquals(QueueMode.Discovery, QueueMode.start(stream))
        assertEquals(QueueMode.Standard, QueueMode.restore("", own))
        assertEquals(QueueMode.Cleared, QueueMode.restore(QueueMode.Cleared.name, stream))
        assertEquals(QueueMode.Discovery, QueueMode.restore(QueueMode.Discovery.name, own))
    }

    @Test fun clearIsIndependentOfTheVisibleWindow() {
        assertEquals(listOf(4..1000), clearRanges((0..1000).toList(), 3))
        assertTrue(clearRanges(listOf(1, 0), 0).isEmpty())
        assertTrue(clearRanges(emptyList(), 0).isEmpty())
    }

    @Test fun shuffledClearPreservesHistoryCurrentAndOptionallyManualEntries() {
        val order = (0..1000).shuffled(Random(1))
        for (autoOnly in listOf(true, false)) {
            val queue = order.sorted().toMutableList()
            val ranges = clearRanges(order, order[300]) { !autoOnly || it % 2 == 0 }
            ranges.forEach { queue.subList(it.first, it.last + 1).clear() }
            assertEquals(order.filterIndexed { i, id -> i <= 300 || autoOnly && id % 2 != 0 }.sorted(), queue)
        }
    }
}
