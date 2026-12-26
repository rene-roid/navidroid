package xyz.yuuki.navidroid.ui

import xyz.yuuki.navidroid.Kind

/**
 * A route as one string, so the back stack survives process death: "Home", "Open:Playlist:42", "More:top-mixes".
 * Spelled out because class names don't survive R8, and exhaustive so a new Route can't be added without a name here.
 */
fun Route.encode(): String = when (this) {
    is Route.Open -> "Open:${kind.name}:$id"
    is Route.More -> "More:$section"
    is Route.Jam -> "Jam:$base"
    Route.Home -> "Home"
    Route.Search -> "Search"
    Route.Discover -> "Discover"
    Route.Library -> "Library"
    Route.Playlists -> "Playlists"
    Route.Settings -> "Settings"
    Route.Downloads -> "Downloads"
    Route.Appearance -> "Appearance"
    Route.HiddenPlaylists -> "HiddenPlaylists"
    Route.SongCache -> "SongCache"
    Route.ImageCache -> "ImageCache"
    Route.SavedInfo -> "SavedInfo"
    Route.Playback -> "Playback"
    Route.DownloadSettings -> "DownloadSettings"
    Route.Server -> "Server"
    Route.Storage -> "Storage"
    Route.About -> "About"
    Route.Stats -> "Stats"
}

private val simple = listOf(
    Route.Home, Route.Discover, Route.Search, Route.Library, Route.Playlists, Route.Settings, Route.Downloads, Route.Appearance, Route.HiddenPlaylists, Route.SongCache,
    Route.ImageCache, Route.SavedInfo, Route.Playback, Route.DownloadSettings, Route.Server, Route.Storage, Route.About, Route.Stats,
).associateBy { it.encode() }

/** Null for anything [encode] doesn't produce, such as a route a newer or older build had. */
fun decodeRoute(s: String): Route? {
    simple[s]?.let { return it }
    val p = s.split(":", limit = 3)
    return when (p[0]) {
        "Open" -> Route.Open(runCatching { Kind.valueOf(p.getOrNull(1) ?: return null) }.getOrNull() ?: return null, p.getOrNull(2) ?: return null)
        "More" -> p.getOrNull(1)?.let { Route.More(s.substringAfter(":")) }
        "Jam" -> Route.Jam(s.substringAfter(":"))
        else -> null
    }
}

/**
 * [stack] so that it begins at a tab the style has. Discover and Downloads are pages over Home, except that Classic has a
 * tab for Discover; only Liquid Glass has one for the user's playlists, which elsewhere are in the library.
 */
fun rooted(stack: List<Route>, glass: Boolean): List<Route> = when (stack.firstOrNull()) {
    null -> listOf(Route.Home)
    Route.Downloads -> listOf(Route.Home) + stack
    Route.Discover -> if (glass) listOf(Route.Home) + stack else stack
    Route.Playlists -> if (glass) stack else listOf(Route.Library) + stack.drop(1)
    else -> stack
}

/** The pages that open from Settings, or from one that does. */
private val settingsPages = setOf(
    Route.Playback, Route.DownloadSettings, Route.Appearance, Route.HiddenPlaylists, Route.Stats, Route.Server, Route.Storage, Route.About,
    Route.SongCache, Route.ImageCache, Route.SavedInfo,
)

/** Where in this stack the Settings are that the page on top is part of, or -1. */
fun List<Route>.settingsAt(): Int = indexOfLast { it !in settingsPages }.takeIf { it >= 0 && this[it] == Route.Settings } ?: -1

/** What's shown as one page: [route], [at] in the stack, and the pages of Settings after it when they share the screen. */
data class Fold(val at: Int, val route: Route, val inner: List<Route> = emptyList())

/** [stack] as pages: with [panes], Settings and what's open in it are one. */
fun folded(stack: List<Route>, panes: Boolean): List<Fold> = buildList {
    stack.forEachIndexed { i, r ->
        val into = lastOrNull()
        if (panes && into?.route == Route.Settings && r in settingsPages) this[lastIndex] = into.copy(inner = into.inner + r)
        else add(Fold(i, r))
    }
}
