package xyz.yuuki.navidroid

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class DiscoveryTest {
    private fun album(id: String, plays: Int = 0) = Album(id, id, "", null, null, 2000, 5, plays)
    private fun song(id: String, artistId: String?, plays: Int = 0) = Song(id, id, "", artistId, "", null, null, 0, 0, 0, false, null, 0, playCount = plays)

    @Test
    fun becauseShelfTakesTurnsAndSkipsRecent() {
        val shelf = becauseShelf(listOf(listOf(album("a1"), album("a2"), album("a3")), listOf(album("b1"), album("a1"))), listOf(album("a2")))
        assertEquals(listOf("a1", "b1", "a3"), shelf.map { it.id })
        assertEquals(10, becauseShelf(listOf((1..30).map { album("x$it") }), emptyList()).size)
    }

    @Test
    fun unplayedKeepsOnlyZeroPlaysUpToTwelve() {
        val random = (1..40).map { album("r$it", plays = it % 2) }
        assertEquals((1..40).filter { it % 2 == 0 }.take(12).map { "r$it" }, unplayedShelf(random).map { it.id })
    }

    @Test
    fun jumpBackIsPlayedAlbumsNotInRecent() {
        val frequent = listOf(album("f1", 3), album("f2", 0), album("f3", 5), album("f4", 1))
        val shelf = jumpBackShelf(frequent, listOf(album("f3")), Random(1)).map { it.id }
        assertEquals(setOf("f1", "f4"), shelf.toSet())
        // Only the 6 newest are left out, so a small library still has a shelf.
        assertEquals(setOf("f1", "f4", "f3"), jumpBackShelf(frequent, listOf("x1", "x2", "x3", "x4", "x5", "x6", "f3").map { album(it) }).map { it.id }.toSet())
        assertEquals(10, jumpBackShelf((1..50).map { album("g$it", 1) }, emptyList()).size)
    }

    @Test
    fun throwbackLooksBackTenTwentyThirty() {
        assertEquals(listOf(2016 to "Released 10 years ago", 2006 to "Released 20 years ago", 1996 to "Released 30 years ago"), throwbackYears(2026))
    }

    @Test
    fun spotlightTakesOneOfEachShelfAndNothingSeen() {
        val shelves = listOf("because", "genre", "unplayed", "throwback", "jump-back", "favorites", "recently-added").map { k -> Section(k, k, (1..5).map { album("$k$it").tile() } + album("same").tile()) }
        val seen = listOf(album("same").tile())
        val picks = spotlight(shelves + Section("recently-played", "", listOf(album("no").tile())), seen, Random(1))
        assertEquals(6, picks.map { it.tile.id }.toSet().size)
        assertEquals(6, picks.map { it.tile.id.dropLast(1) }.toSet().size)
        assertTrue(picks.none { it.tile.id == "same" || it.tile.id == "no" })
        assertTrue((2..6).any { spotlight(shelves, seen, Random(it)) != picks })
        assertTrue(spotlight(emptyList(), emptyList(), Random(1)).isEmpty())
    }

    @Test
    fun homeShuffledKeepsTheTopAndLosesNothing() {
        val all = HOME_SECTIONS.map { it.first }
        val a = homeShuffled(all, Random(1))
        assertEquals(listOf(SPOTLIGHT, "quick", "recently-played", "made-for-you"), a.take(4))
        assertEquals(all.toSet(), a.toSet())
        assertEquals(all.size, a.size)
    }

    @Test
    fun freshRadioPutsUnplayedFirstAndKeepsTheInterleave() {
        val seed = song("seed", "A")
        val src = listOf(song("a1", "A", 4), song("a2", "A"), song("b1", "B", 2), song("b2", "B"), song("c1", "C"))
        assertEquals(listOf("a1", "b1", "b2", "a2", "c1"), radioMix(seed, listOf(src)).map { it.id })
        // Unplayed first inside each group: own = a2, a1; others = b2, c1, b1.
        assertEquals(listOf("a2", "b2", "c1", "a1", "b1"), radioMix(seed, listOf(src), fresh = true).map { it.id })
    }

    @Test
    fun genreRadioStartsWithAnySongAndHasEachOnce() {
        val songs = (1..9).map { song("s$it", "A${it % 3}") }
        val mix = shuffledRadio(songs, fresh = true, rnd = Random(7))
        assertEquals(9, mix.size)
        assertEquals(songs.map { it.id }.toSet(), mix.map { it.id }.toSet())
        assertTrue(shuffledRadio(emptyList(), true).isEmpty())
    }

    @Test
    fun smartPlaylistsAreTheOnesWithValidUntil() {
        val json = """{"id":"1","name":"Never played","comment":"Auto-imported from 'Unplayed.nsp'","owner":"test","readonly":true,"validUntil":"2026-11-24T19:55:43Z"}"""
        assertTrue(Playlist.from(JSONObject(json)).smart)
        assertEquals("Smart playlist • By test", Playlist.from(JSONObject(json)).tile().subtitle)
        assertEquals("By test", Playlist.from(JSONObject("""{"id":"2","name":"x","owner":"test"}""")).tile().subtitle)
    }

    @Test
    fun discoverRadiosAreOnePerArtistRecentFirst() {
        fun by(id: String, artist: String?) = Album(id, id, "Name $artist", artist, null, 2000, 5, 1)
        val radios = discoverRadios(listOf(by("r1", "a"), by("r2", "b"), by("r3", "a"), by("r4", null)), listOf(by("f1", "c"), by("f2", "b")))
        assertEquals(listOf("a", "b", "c"), radios.map { it.id })
        assertEquals(listOf("Name a Radio", "Name b Radio", "Name c Radio"), radios.map { it.title })
        assertEquals(Kind.ArtistRadio, radios.first().kind)
    }

    @Test
    fun discoverPlaylistsSkipTheUsersOwnHandPickedOnes() {
        fun pl(id: String, owner: String, comment: String = "", smart: Boolean = false) = Playlist(id, id, comment, owner, 1, 1, null, smart = smart)
        val shown = discoverPlaylists(
            listOf(pl("mine", "yuuki"), pl("shared", "ana"), pl("smart", "yuuki", smart = true), pl("mix", "yuuki", "nb1:dailymix:dailymix-1")),
            "yuuki",
        )
        assertEquals(listOf("smart", "mix", "shared"), shown.map { it.id })
    }
}
