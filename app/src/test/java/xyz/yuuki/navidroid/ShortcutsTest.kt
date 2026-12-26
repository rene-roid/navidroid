package xyz.yuuki.navidroid

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import xyz.yuuki.navidroid.ui.Route
import xyz.yuuki.navidroid.ui.decodeRoute
import xyz.yuuki.navidroid.ui.Fold
import xyz.yuuki.navidroid.ui.encode
import xyz.yuuki.navidroid.ui.folded
import xyz.yuuki.navidroid.ui.rooted
import xyz.yuuki.navidroid.ui.settingsAt

class ShortcutsTest {
    private val routes = listOf(
        Route.Home, Route.Search, Route.Library, Route.Playlists, Route.Discover, Route.Settings, Route.Downloads, Route.Appearance, Route.HiddenPlaylists, Route.SongCache,
        Route.ImageCache, Route.SavedInfo, Route.Playback, Route.DownloadSettings, Route.Server, Route.Storage, Route.About, Route.Stats,
        Route.Open(Kind.Playlist, "pl-1"), Route.Open(Kind.Album, "a:b:c"), Route.Open(Kind.Artist, "ar-9"), Route.Open(Kind.Liked, "liked"),
        Route.Open(Kind.Genre, "Bossa Nova"), Route.Open(Kind.ArtistMix, "7"), Route.Open(Kind.ArtistRadio, "7"),
        Route.More("top-mixes"), Route.More("a:b"), Route.Jam("http://10.0.2.18:8765/j/ABC123"), Route.Open(Kind.Decade, "1990"),
    )

    @Test
    fun everyRouteSurvivesEncoding() {
        assertEquals(routes, routes.map { decodeRoute(it.encode())!! })
        assertEquals("Open:Playlist:pl-1", Route.Open(Kind.Playlist, "pl-1").encode())
        assertEquals("More:top-mixes", Route.More("top-mixes").encode())
    }

    @Test
    fun everySimpleRouteHasADistinctName() {
        assertEquals(routes.size, routes.map { it.encode() }.toSet().size)
    }

    @Test
    fun everyStackBeginsAtATab() {
        val album = Route.Open(Kind.Album, "1")
        assertEquals(listOf(Route.Home, Route.Discover, album), rooted(listOf(Route.Discover, album), glass = true))
        assertEquals(listOf(Route.Discover, album), rooted(listOf(Route.Discover, album), glass = false))
        for (glass in listOf(true, false)) {
            assertEquals(listOf(Route.Home, Route.Downloads), rooted(listOf(Route.Downloads), glass))
            assertEquals(listOf(Route.Home), rooted(emptyList(), glass))
            assertEquals(listOf(Route.Search, album), rooted(listOf(Route.Search, album), glass))
        }
        assertEquals(listOf(Route.Playlists, Route.Settings), rooted(listOf(Route.Playlists, Route.Settings), glass = true))
        assertEquals(listOf(Route.Library, Route.Settings), rooted(listOf(Route.Playlists, Route.Settings), glass = false))
    }

    @Test
    fun settingsWithRoomForTwoPanesIsOnePage() {
        val album = Route.Open(Kind.Album, "1")
        val deep = listOf(Route.Home, Route.Settings, Route.Storage, Route.SongCache)
        assertEquals(listOf(Fold(0, Route.Home), Fold(1, Route.Settings, listOf(Route.Storage, Route.SongCache))), folded(deep, panes = true))
        assertEquals(deep.mapIndexed { i, r -> Fold(i, r) }, folded(deep, panes = false))
        // What isn't Settings goes over it, and keeps its place in the stack.
        assertEquals(listOf(Fold(0, Route.Home), Fold(1, Route.Settings, listOf(Route.Stats)), Fold(3, album)), folded(listOf(Route.Home, Route.Settings, Route.Stats, album), panes = true))
        assertEquals(1, deep.settingsAt())
        assertEquals(-1, listOf(Route.Home, Route.Settings, Route.Stats, album).settingsAt())
        assertEquals(-1, listOf<Route>(Route.Stats).settingsAt())
    }

    @Test
    fun unknownRoutesDecodeToNull() {
        listOf("", "Nope", "Open", "Open:Playlist", "Open:Nope:1", "More").forEach { assertNull(it, decodeRoute(it)) }
    }

    @Test
    fun shortcutsRoundTrip() {
        val all = listOf(
            ShortcutAction.Search, ShortcutAction.Shuffle, ShortcutAction.Play(Kind.Liked, "liked"),
            ShortcutAction.Open(Kind.Playlist, "x:y"), ShortcutAction.Open(Kind.Album, "al-1"), ShortcutAction.Play(Kind.Playlist, "p1"),
        )
        assertEquals(all, all.map { ShortcutAction.parse(it.spec) })
        assertEquals("play:Liked:liked", ShortcutAction.Play(Kind.Liked, "liked").spec)
        assertEquals(ShortcutAction.Open(Kind.Playlist, "x:y"), ShortcutAction.parse("open:Playlist:x:y"))
    }

    @Test
    fun badShortcutsParseToNull() {
        listOf(null, "", "nope", "play", "play:Liked", "play:Liked:", "play:Artist:1", "open:Nope:1", "search:x").forEach { assertNull(it, ShortcutAction.parse(it)) }
    }
}
