package xyz.yuuki.navidroid

import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class NightcoreTest {
    private val original = Song.from(JSONObject("""{"id":"a","artist":"Sample Artist","title":"Sample Song","genre":"Pop"}"""))
    private val edit = original.copy(id = "b", genre = "Nightcore")
    private val seed = edit.copy(id = "seed")
    private val unknown = original.copy(id = "unknown", genre = null)

    @Test fun onlyAnExplicitGenreTagEnablesTheRule() {
        for (genre in listOf("nIgHtCoRe", " Nightcore ", "Dance; Nightcore", "Pop / Nightcore | Electronic", "Rock,Nightcore")) {
            assertTrue(genre, original.copy(genre = genre).hasNightcoreGenre)
        }
        assertFalse(unknown.copy(title = "Nightcore", artist = "Nightcore", album = "Nightcore").hasNightcoreGenre)
        assertFalse(original.copy(genre = "Not Nightcore").hasNightcoreGenre)
        assertFalse(original.copy(genre = "Nightcoreish").hasNightcoreGenre)
    }

    @Test fun secondaryTagsSurviveQueueAndRecentSearchRoundTrips() {
        val track = Song.from(JSONObject("""{"id":"tagged","genre":"Pop","genres":[{"name":"Pop"},{"name":"Nightcore"}]}"""))
        assertTrue(track.hasNightcoreGenre)
        assertEquals("Pop", track.genre)
        assertEquals(track, Song.from(JSONObject(track.toJson().toString())))
        assertEquals(track, Recent.from(Recent.of(track).toJson()).song)
        assertTrue(Song.from(JSONObject("""{"id":"flat","genres":[null,"nightcore"]}""")).hasNightcoreGenre)
        assertFalse(original.hasNightcoreGenre)
    }

    @Test fun radioFiltersEverySourceBeforeDeduplicationAndRanking() {
        val queued = edit.copy(id = "queued")
        val sources = listOf(listOf(original, unknown), listOf(original.copy(id = edit.id)), listOf(queued, seed, edit))
        assertEquals(listOf(edit), radioMix(seed, sources, setOf(queued.id), limit = 1, fresh = true))
        assertTrue(radioMix(seed, listOf(listOf(original, unknown))).isEmpty())
        assertEquals(listOf(original, edit), radioMix(unknown, listOf(listOf(original, edit))))
    }

    @Test fun externalStationRemainsRestrictedAcrossRefillsAndAManualTrack() {
        val radio = DiscoveryRadio(seed.radioSeed)
        val outside = unknown.copy(id = "external", title = "Sample Song [Nightcore]", isExternal = true)
        val batch = listOf(original.copy(isExternal = true), unknown.copy(isExternal = true), edit, outside, outside)
        for (track in listOf(seed, outside, original)) {
            radio.finished(track.radioSeed)
            val requested = requireNotNull(radio.seed(5))
            assertEquals(track.id, requested.id)
            assertEquals(listOf(outside), outsideSongs(requested.related(batch), emptySet()))
            assertTrue(outsideSongs(requested.related(batch), setOf(outside.id)).isEmpty())
            assertNull(radio.seed(6))
        }
    }

    @Test fun outsideCreditsQualifyCandidatesButDoNotTurnThemIntoTaggedSeeds() {
        val external = unknown.copy(isExternal = true)
        val versions = listOf(
            external.copy(id = "credit", artist = "Sample Artist, NIGHTCORE"),
            external.copy(id = "suffix", title = "Sample Song (feat. Guest) [Night-core]"),
            external.copy(id = "space", title = "Night Core - Sample Song"),
            external.copy(id = "credits", artists = listOf("other" to "Nightcore")),
        )
        val others = listOf(
            external, external.copy(title = "Sample Song (Sped Up)"), external.copy(title = "Speed Up"),
            external.copy(album = "Nightcore"), original.copy(title = "Sample Song (Nightcore)"),
        )
        assertEquals(versions, seed.radioSeed.related(others + versions))
        assertTrue(versions.none { it.radioSeed.nightcoreOnly })
    }

    @Test fun outsideRadioSearchesForVersionsAndNeverReusesTheOriginalId() = runBlocking {
        val external = unknown.copy(isExternal = true)
        val version = external.copy(id = "version", artist = "Sample Artist, Nightcore")
        val related = seed.radioSeed.outsidePicks(listOf(external, original)) { query ->
            assertEquals("nightcore Sample Artist", query)
            listOf(external, version, version, edit)
        }
        assertEquals(listOf(version), related)
        val radio = DiscoveryRadio(QueuePolicy(QueueMode.Discovery, true).seed(related.first()))
        radio.finished(version.radioSeed)
        val refill = requireNotNull(radio.seed(5)).outsidePicks(listOf(external)) { query ->
            assertEquals("nightcore Sample Artist", query)
            listOf(external, version)
        }
        assertTrue(refill.isEmpty())
        assertEquals(listOf(external), original.radioSeed.outsidePicks(listOf(external)) { error("Unexpected search") })
    }

    @Test fun failedSearchKeepsOnlyVerifiedSimilarTracks() = runBlocking {
        val version = unknown.copy(id = "outside", isExternal = true, title = "Sample Song (Nightcore)")
        val picks = seed.radioSeed.outsidePicks(listOf(version, original.copy(isExternal = true))) {
            throw ApiException("Unavailable")
        }
        assertEquals(listOf(version), picks)
    }

    @Test fun localStationKeepsItsRuleWhenItsLastSongChanges() {
        val restricted = QueuePolicy(QueueMode.Standard, true)
        val normal = QueuePolicy(QueueMode.Standard, false)
        val result = listOf(original, edit)
        assertEquals(listOf(edit), restricted.seed(unknown).related(result))
        assertEquals(result, normal.seed(edit).related(result))
    }

    @Test fun ordinaryStationDoesNotLockToOneTaggedResult() {
        val radio = DiscoveryRadio(original.radioSeed)
        radio.finished(edit.radioSeed)
        assertFalse(requireNotNull(radio.seed(4)).nightcoreOnly)
        radio.finished(original.radioSeed)
        assertFalse(requireNotNull(radio.seed(4)).nightcoreOnly)
    }

    @Test fun restoringAStationHonorsItsOriginalPolicy() {
        val saved = JSONObject("""{"mode":"Discovery","nightcoreOnly":true}""")
        val policy = QueuePolicy.restore(saved, original)
        assertEquals(QueueMode.Discovery, policy.mode)
        assertTrue(requireNotNull(DiscoveryRadio(policy.seed(original)).seed(0)).nightcoreOnly)
        assertFalse(QueuePolicy.restore(saved.put("nightcoreOnly", false), edit).seed(edit).nightcoreOnly)
        val external = edit.copy(isExternal = true)
        assertTrue(QueuePolicy.restore(JSONObject(), external).seed(external).nightcoreOnly)
        val regular = QueuePolicy.restore(JSONObject(), original)
        assertFalse(regular.seed(original).nightcoreOnly)
        assertTrue(regular.seed(edit).nightcoreOnly)
    }

    @Test fun autoplayUsesOnlyTaggedTracksEvenWhenTheServerIgnoresTheGenre() = runBlocking {
        val picks = autoplayPicks(listOf(seed.radioSeed, original.radioSeed), setOf(seed.id),
            similar = { listOf(original, unknown, seed) },
            random = { genre ->
                assertEquals("Nightcore", genre)
                listOf(original, edit, unknown, edit, seed)
            },
        )
        assertEquals(listOf(edit), picks)
        val empty = autoplayPicks(listOf(seed.radioSeed), emptySet(), { error("Offline") }, { listOf(original, unknown) })
        assertTrue(empty.isEmpty())
    }

    @Test fun ordinaryAutoplayOnlyConstrainsTheTaggedSource() = runBlocking {
        val picks = autoplayPicks(listOf(original.radioSeed, seed.radioSeed), emptySet(),
            similar = { if (it == seed.id) listOf(original, edit) else listOf(unknown) },
            random = { error("Unexpected fallback") },
        )
        assertEquals(listOf(unknown, edit), picks)
        val fallback = autoplayPicks(listOf(original.radioSeed), emptySet(), { emptyList() }, { genre ->
            assertNull(genre)
            listOf(unknown, edit)
        })
        assertEquals(listOf(unknown, edit), fallback)
    }
}
