package xyz.yuuki.navidroid.ui

import android.content.Context
import android.widget.Toast
import android.util.LruCache
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.draw.scale
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ArrowCircleDown
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import xyz.yuuki.navidroid.ui.glass.HeldDisc
import xyz.yuuki.navidroid.ui.glass.LocalFront
import xyz.yuuki.navidroid.ui.glass.Waiting
import xyz.yuuki.navidroid.ui.glass.Rule
import xyz.yuuki.navidroid.ui.glass.tap
import xyz.yuuki.navidroid.ui.glass.Glyph
import xyz.yuuki.navidroid.ui.glass.glassText
import xyz.yuuki.navidroid.ui.glass.LocalPalette
import xyz.yuuki.navidroid.ui.glass.GlassSheet
import xyz.yuuki.navidroid.ui.glass.AlertDialog
import xyz.yuuki.navidroid.ui.glass.GlassIcons
import xyz.yuuki.navidroid.ui.glass.MenuShortcut
import xyz.yuuki.navidroid.ui.glass.MenuShortcuts
import xyz.yuuki.navidroid.ui.glass.SongMoreButton
import xyz.yuuki.navidroid.ui.glass.glass
import xyz.yuuki.navidroid.ui.glass.isGlass
import xyz.yuuki.navidroid.ui.glass.panelColor
import xyz.yuuki.navidroid.ui.glass.panelTint
import com.kyant.backdrop.Backdrop
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.rounded.Add
import xyz.yuuki.navidroid.ui.glass.OutlinedTextField
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import xyz.yuuki.navidroid.ui.glass.DropdownMenu
import xyz.yuuki.navidroid.ui.glass.DropdownMenuItem
import xyz.yuuki.navidroid.ui.glass.Icon
import xyz.yuuki.navidroid.ui.glass.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import xyz.yuuki.navidroid.ui.glass.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.abs
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.palette.graphics.Palette
import coil3.compose.AsyncImage
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.delay
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.draw.paint
import android.graphics.Bitmap
import coil3.transform.Transformation
import coil3.request.transformations
import coil3.request.CachePolicy
import coil3.memory.MemoryCache
import coil3.compose.asPainter
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import xyz.yuuki.navidroid.App
import xyz.yuuki.navidroid.CacheOnly
import xyz.yuuki.navidroid.CoverArt
import xyz.yuuki.navidroid.Kind
import xyz.yuuki.navidroid.LibraryState
import xyz.yuuki.navidroid.Mix
import xyz.yuuki.navidroid.Playlist
import xyz.yuuki.navidroid.Song
import xyz.yuuki.navidroid.networkReason
import xyz.yuuki.navidroid.splitDuplicates
import xyz.yuuki.navidroid.tile
import xyz.yuuki.navidroid.Tile

// ---- navigation -----------------------------------------------------------------------------

sealed interface Route {
    data object Home : Route
    data object Search : Route
    data object Discover : Route
    data object Library : Route
    /** The user's own, a tab of Liquid Glass; Classic has them in its library. */
    data object Playlists : Route
    data object Settings : Route
    data object Downloads : Route
    data object Appearance : Route
    data object HiddenPlaylists : Route
    data object SongCache : Route
    data object ImageCache : Route
    data object SavedInfo : Route
    data object Playback : Route
    data object DownloadSettings : Route
    data object Server : Route
    data object Storage : Route
    data object About : Route
    data class Open(val kind: Kind, val id: String) : Route
    data class More(val section: String) : Route
    /** A Jam joined as a guest; [base] is its link. */
    data class Jam(val base: String) : Route
    data object Stats : Route
}

class Nav {
    var discovery by mutableStateOf(false)
    val stack = androidx.compose.runtime.mutableStateListOf<Route>(Route.Home)

    /** The colour a page wants behind it; in landscape the shell paints it under the rail and the player card too. */
    val tints = mutableStateMapOf<Route, Color>()

    /** The cover a page is about, so the aurora can take its colours. */
    val arts = mutableStateMapOf<Route, String>()

    /** Bumped for each page asked for, even the one already in front. */
    var asked by androidx.compose.runtime.mutableIntStateOf(0)

    fun go(r: Route) {
        asked++
        // In Liquid Glass a page comes in from the far side, and a second tap in the meantime would open it twice.
        if (!isGlass || stack.last() != r) stack.add(r)
    }

    fun back() {
        if (stack.size > 1) stack.removeAt(stack.lastIndex)
    }

    /** Bumped when the tab the user is already on gets tapped again. */
    var retap by androidx.compose.runtime.mutableIntStateOf(0)

    /** After a change of style: see [rooted]. */
    fun reroot() = rooted(stack.toList(), isGlass).let { if (it != stack.toList()) { stack.clear(); stack.addAll(it) } }

    fun tab(r: Route) {
        if (stack.toList() == listOf(r)) retap++
        stack.clear()
        stack.add(r)
    }

    /** What a page was opened with, for it to show while it loads. Only in memory. */
    val hints = mutableMapOf<Route, Tile>()

    fun open(t: Tile) {
        val r = Route.Open(t.kind, t.id)
        hints.keys.retainAll(stack.toSet())
        hints[r] = t
        go(r)
    }

    /** Settings, or back to its first page from any of the others. */
    fun settings() {
        val at = stack.settingsAt()
        if (at < 0) return go(Route.Settings)
        asked++
        while (stack.lastIndex > at) back()
    }

    /** A category from Settings' list, which stays in sight beside another one where there's room. */
    fun category(r: Route) { settings(); go(r) }

    companion object {
        /** The stack as strings, so it comes back after the process was killed. */
        val Saver = androidx.compose.runtime.saveable.listSaver<Nav, String>(
            save = { nav -> nav.stack.map(Route::encode) },
            restore = { saved -> Nav().apply { saved.mapNotNull(::decodeRoute).takeIf { it.isNotEmpty() }?.let { stack.clear(); stack.addAll(it); reroot() } } },
        )
    }
}

val LocalNav = staticCompositionLocalOf<Nav> { error("no nav") }
val LocalPlayer = staticCompositionLocalOf<PlayerState?> { null }

// ---- data loading ---------------------------------------------------------------------------

private val uiCache = HashMap<String, Any?>()
private val versions = mutableStateMapOf<String, Int>()

/** Makes every open [rememberLoad] with one of [keys] fetch again, keeping what it shows until the answer comes. */
fun invalidate(vararg keys: String) = keys.forEach { versions[it] = (versions[it] ?: 0) + 1 }

/** Everything that lists playlists or one playlist's songs, after a playlist was made, changed or deleted. */
fun playlistsChanged(id: String? = null) = invalidate("playlists", "home", *listOfNotNull(id?.let { "c:${Kind.Playlist}:$it" }).toTypedArray())

fun toast(msg: String) = Toast.makeText(App.it, msg, Toast.LENGTH_SHORT).show()

/** Makes a share link for [id], then opens the share sheet, or copies it when [copy]. A refusal (sharing off, no share role) is shown as the server worded it. */
fun shareLink(scope: kotlinx.coroutines.CoroutineScope, id: String, title: String, copy: Boolean) = scope.launch {
    try {
        val url = App.it.api.share(id, title)
        if (copy) {
            App.it.getSystemService(android.content.ClipboardManager::class.java).setPrimaryClip(android.content.ClipData.newPlainText(title, url))
            toast("Link copied")
        } else App.it.startActivity(
            android.content.Intent.createChooser(
                android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain")
                    .putExtra(android.content.Intent.EXTRA_SUBJECT, title).putExtra(android.content.Intent.EXTRA_TEXT, url),
                null,
            ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        toast("Couldn't share: ${e.message ?: "server refused"}")
    }
}

/** The "Share link" and "Copy link" entries of a menu. */
@Composable
fun ShareItems(id: String, title: String, close: () -> Unit) {
    val scope = rememberCoroutineScope()
    DropdownMenuItem({ Text("Share link") }, { close(); shareLink(scope, id, title, false) }, leadingIcon = { Icon(Icons.Rounded.Share, null) })
    DropdownMenuItem({ Text("Copy link") }, { close(); shareLink(scope, id, title, true) }, leadingIcon = { Icon(Icons.Rounded.Link, null) })
}

/** A menu button for an album or playlist page. */
@Composable
fun ShareMenu(id: String, title: String) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton({ open = true }) { Icon(Icons.Rounded.MoreVert, "More", tint = Sub) }
        DropdownMenu(open, { open = false }, containerColor = Elevated) { ShareItems(id, title) { open = false } }
    }
}

class Load<T>(val data: T?, val error: String?, val loading: Boolean, val refresh: () -> Unit)

/** Shows the last result for [key] instantly, from memory or else from disk, then refreshes it. Makes back navigation free. */
@Suppress("UNCHECKED_CAST")
@Composable
fun <T> rememberLoad(key: String, loader: suspend () -> T): Load<T> {
    var data by remember(key) { mutableStateOf(uiCache[key] as T?) }
    var error by remember(key) { mutableStateOf<String?>(null) }
    var loading by remember(key) { mutableStateOf(true) }
    var tick by remember(key) { mutableIntStateOf(0) }
    val version = versions[key] ?: 0
    // In Liquid Glass a page stays under the one on top of it: back in front it loads again, as one of Classic does.
    val front = LocalFront.current
    LaunchedEffect(key, tick, version, front) {
        if (!front && data != null) return@LaunchedEffect
        loading = true
        // Nothing in memory yet: open from the server's last answers on disk while the fresh ones load.
        if (data == null) try {
            data = withContext(CacheOnly()) { loader() }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
        try {
            val v = loader()
            uiCache[key] = v
            data = v
            error = null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = e.message ?: "Couldn't reach the server"
        }
        loading = false
    }
    return Load(data, error, loading) { loading = true; tick++ }
}

@Suppress("UNCHECKED_CAST")
fun <T> cachedUi(key: String) = uiCache[key] as T?

// ---- likes ----------------------------------------------------------------------------------

/** Starred songs, albums and artists (on the server) and saved playlists (on the phone). */
object Likes {
    private val overrides = mutableStateMapOf<String, Boolean>()
    var playlists by mutableStateOf(App.it.prefs.savedPlaylists)
        private set

    fun isLiked(s: Song) = if (s.isExternal) Saves.liked(s) else isLiked(s.id, s.starred)
    fun isLiked(id: String, starred: Boolean) = overrides[id] ?: starred

    fun toggle(s: Song) {
        if (s.isExternal) Saves.save(s) else toggle(s.id, s.starred)
    }

    /** [param] as in [xyz.yuuki.navidroid.Api.setStarred]. */
    fun toggle(id: String, starred: Boolean, param: String = "id") {
        val on = !isLiked(id, starred)
        overrides[id] = on
        App.it.scope.launch {
            runCatching { App.it.api.setStarred(id, on, param) }.onFailure { withContext(Dispatchers.Main) { overrides[id] = !on } }
        }
    }

    fun togglePlaylist(id: String) {
        playlists = if (id in playlists) playlists - id else playlists + id
        App.it.prefs.savedPlaylists = playlists
    }

    /** Artist mixes and radios saved to the library. */
    var mixes by mutableStateOf(App.it.prefs.savedMixes)
        private set

    fun hasMix(kind: Kind, id: String) = mixes.any { it.kind == kind && it.id == id }

    fun forget() {
        overrides.clear()
        playlists = emptySet()
        mixes = emptyList()
        App.it.prefs.savedPlaylists = playlists
        App.it.prefs.savedMixes = mixes
    }

    fun toggleMix(t: Tile) {
        mixes = if (hasMix(t.kind, t.id)) mixes.filterNot { it.kind == t.kind && it.id == t.id } else mixes + t
        App.it.prefs.savedMixes = mixes
    }
}

/** Logging out: nothing of this account's may show up under the next one. */
fun forgetAccount() {
    uiCache.clear()
    Mood.change()
    Likes.forget()
    Saves.reset()
    Hidden.set(Hidden.playlists, false)
}

@Composable
fun HeartButton(liked: Boolean, size: Dp = 28.dp, onClick: () -> Unit) = IconButton(onClick) {
    if (liked) LikedHeart(Modifier.size(size), "Remove from Your Library")
    else Icon(Icons.Rounded.FavoriteBorder, "Save to Your Library", Modifier.size(size), tint = Sub)
}

/** Accent-filled with a white rim, so it stands out on any cover-tinted background, even one close to the accent. */
@Composable
fun LikedHeart(modifier: Modifier, description: String?) = Box(modifier) {
    Icon(Icons.Rounded.Favorite, description, Modifier.matchParentSize(), tint = Color.White)
    Icon(Icons.Rounded.Favorite, null, Modifier.matchParentSize().scale(.82f), tint = AccentInk)
}

/** Playlists hidden from home and the library, on this phone only; Settings lists them to bring back. */
object Hidden {
    var playlists by mutableStateOf(App.it.prefs.hiddenPlaylists)
        private set

    fun set(ids: Collection<String>, hidden: Boolean) {
        playlists = if (hidden) playlists + ids else playlists - ids.toSet()
        App.it.prefs.hiddenPlaylists = playlists
    }

    fun shows(t: Tile) = t.kind != Kind.Playlist || t.id !in playlists
}

// ---- selection ------------------------------------------------------------------------------

/** Songs, or playlists, albums and artists, picked by pressing and holding; [SelectionBar] acts on them all. Never both at once. */
object Selection {
    val items = mutableStateListOf<Any>()
    val active get() = items.isNotEmpty()

    /** What "Select all" picks: what the page in front shows, set by the page. */
    var pool by mutableStateOf<List<Any>>(emptyList())

    private fun key(x: Any) = if (x is Song) "song:${x.id}" else (x as Tile).run { "$kind:$id" }

    fun has(x: Any) = items.any { key(it) == key(x) }

    fun toggle(x: Any) {
        if (items.firstOrNull()?.let { it::class != x::class } == true) items.clear()
        if (!items.removeAll { key(it) == key(x) }) items += x
    }

    fun clear() = items.clear()

    fun selectAll() {
        items.clear()
        items.addAll(pool.distinctBy(::key))
    }
}

/** Tap does [onClick], or while picking adds or drops [item]; press and hold starts picking. */
@Composable
fun Modifier.pickable(item: Any, onClick: () -> Unit): Modifier {
    val haptics = LocalHapticFeedback.current
    return combinedClickable(
        onClick = { if (Selection.active) Selection.toggle(item) else onClick() },
        onLongClick = {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            Selection.toggle(item)
        },
    ).then(if (Selection.has(item)) Modifier.background(Accent.copy(alpha = .25f)) else Modifier)
}

internal suspend fun songsOf(t: Tile) = with(App.it.api) { if (t.kind == Kind.Artist) artistSongs(artist(t.id)) else collection(t.kind, t.id).songs }

/** What can be done with everything picked; floats at the bottom of the page while picking. */
@Composable
fun SelectionBar(modifier: Modifier = Modifier, behind: Backdrop? = null) {
    val player = LocalPlayer.current
    val scope = rememberCoroutineScope()
    var adding by remember { mutableStateOf<List<Song>?>(null) }
    adding?.let { AddToPlaylist(it) { adding = null } }
    val items = Selection.items.toList()
    if (items.isEmpty()) return
    val songs = items.filterIsInstance<Song>()
    val tiles = items.filterIsInstance<Tile>()
    // Playlists, albums and artists are fetched only once an action needs their songs.
    fun withSongs(action: (List<Song>) -> Unit) {
        Selection.clear()
        scope.launch {
            val all = songs + coroutineScope { tiles.map { t -> async { runCatching { songsOf(t) }.getOrDefault(emptyList()) } }.awaitAll().flatten() }
            if (all.isNotEmpty()) action(all)
        }
    }
    val glass = behind != null
    val pane = if (behind != null) Modifier.glass(behind, RoundedCornerShape(30.dp), tone = panelColor(), tint = panelTint).pointerInput(Unit) {} else Modifier.clip(RoundedCornerShape(16.dp)).background(Elevated)
    Column(modifier.padding(horizontal = if (glass) 12.dp else 8.dp).fillMaxWidth().then(pane).padding(start = if (glass) 6.dp else 0.dp, top = if (glass) 6.dp else 0.dp, end = if (glass) 6.dp else 0.dp, bottom = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(Selection::clear) { Icon(Icons.Rounded.Close, "Cancel", if (glass) Modifier.size(17.dp) else Modifier) }
            Text("${items.size} selected", Modifier.weight(1f).semantics { if (glass) liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.titleMedium)
            val pool = Selection.pool
            if (pool.isNotEmpty() && pool.first()::class == items.first()::class) {
                val all = pool.all(Selection::has)
                if (!all) TextButton(Selection::selectAll) { Text("Select all", color = AccentInk) }
                // One or the other in the glass, whose cross is right there too.
                if (!glass || all) TextButton(Selection::clear) { Text("None", color = Sub) }
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
            @Composable
            fun action(label: String, icon: ImageVector, onClick: () -> Unit) = Column(
                Modifier.weight(1f).clip(RoundedCornerShape(if (glass) 20.dp else 8.dp)).clickable(role = Role.Button, onClick = onClick).padding(vertical = if (glass) 8.dp else 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(if (glass) 3.dp else 0.dp),
            ) {
                Icon(icon, null, if (glass) Modifier.size(22.dp) else Modifier)
                val style = MaterialTheme.typography.labelSmall
                // Shrinks rather than cut off with large fonts and six actions.
                BasicText(label, Modifier.padding(top = 2.dp), style.copy(color = Ink), maxLines = 1, autoSize = TextAutoSize.StepBased(8.sp, style.fontSize))
            }
            action("Play", Icons.Rounded.PlayArrow) {
                withSongs { if (tiles.isEmpty() && it.size == 1) player?.playRadio(it[0]) else player?.play(it, from = tiles.singleOrNull()?.title) }
            }
            action("Next", Icons.AutoMirrored.Rounded.PlaylistPlay) { withSongs { player?.playNext(it) } }
            action("Queue", Icons.AutoMirrored.Rounded.QueueMusic) { withSongs { player?.enqueue(it) } }
            action("Playlist", Icons.AutoMirrored.Rounded.PlaylistAdd) { withSongs { adding = it } }
            val likeable = songs.filterNot { Saves.state(it) == LibraryState.Held }
            if (tiles.isEmpty() && likeable.isNotEmpty()) {
                val all = likeable.all(Likes::isLiked)
                action(if (all) "Unlike" else "Like", if (all) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder) {
                    likeable.filter { Likes.isLiked(it) == all }.forEach(Likes::toggle)
                    Selection.clear()
                }
            }
            val keepable = tiles.filter { it.kind != Kind.Artist }
            if (keepable.isNotEmpty()) action("Download", Icons.Rounded.DownloadForOffline) {
                Selection.clear()
                scope.launch {
                    val cs = keepable.mapNotNull { t -> runCatching { App.it.api.collection(t.kind, t.id) }.getOrNull() }
                    App.it.offline.pin(*cs.toTypedArray())
                }
            }
            if (tiles.isNotEmpty() && tiles.all { it.kind == Kind.Playlist }) action("Hide", Icons.Rounded.VisibilityOff) {
                Hidden.set(tiles.map { it.id }, true)
                Selection.clear()
            }
        }
    }
}

// ---- images ---------------------------------------------------------------------------------

fun coverRequest(ctx: Context, id: String, size: Int): ImageRequest.Builder {
    val file = App.it.offline.coverFile(id).takeIf { it.exists() }
    return ImageRequest.Builder(ctx)
        .data(file ?: CoverArt(id, size))
        // Keyed by id, not URL: the URL changes with the endpoint and the auth salt.
        .memoryCacheKey("$id@$size")
}

/** The sizes covers are asked for. A few, for one asked for here to serve there. */
private val COVER_SIZES = intArrayOf(120, 300, 600, 1000)

/** Which of [COVER_SIZES] is sharp [px] wide. */
internal fun coverSize(px: Float) = COVER_SIZES.firstOrNull { px <= it * 1.1f } ?: COVER_SIZES.last()

/** How big a cover to ask for where it's [width] wide: phones put anything from 1.5 to 4 pixels in a dp. */
@Composable
fun coverSize(width: Dp) = coverSize(with(LocalDensity.current) { width.toPx() })

/** A picture of a few pixels, blurred for its squares not to be seen when it's blown up. */
private object Haze : Transformation() {
    override val cacheKey = "haze"
    override suspend fun transform(input: Bitmap, size: coil3.size.Size): Bitmap {
        val (w, h) = input.width to input.height
        var from = IntArray(w * h).also { input.getPixels(it, 0, w, 0, 0, w, h) }
        var to = IntArray(w * h)
        val r = maxOf(1, w / 12)
        // Twice each way comes close to a gaussian.
        repeat(4) { pass ->
            val (dx, dy) = if (pass % 2 == 0) 1 to 0 else 0 to 1
            for (y in 0 until h) for (x in 0 until w) {
                var red = 0; var green = 0; var blue = 0
                for (k in -r..r) from[(y + k * dy).coerceIn(0, h - 1) * w + (x + k * dx).coerceIn(0, w - 1)].let { red += it shr 16 and 255; green += it shr 8 and 255; blue += it and 255 }
                val n = 2 * r + 1
                to[y * w + x] = 255 shl 24 or (red / n shl 16) or (green / n shl 8) or blue / n
            }
            from = to.also { to = from }
        }
        return Bitmap.createBitmap(from, w, h, Bitmap.Config.ARGB_8888)
    }
}

/** The blurred cover that's there until the real one is: less than a kilobyte. */
fun hazeRequest(ctx: Context, id: String) = coverRequest(ctx, id, 32).memoryCacheKey("$id@haze").size(32).allowHardware(false).transformations(Haze).build()

/** What's drawn under a cover until it's [there]. [other]: it's the cover there was before, which can't stay if this one never comes. */
private class StandIn(first: Painter?, var other: Boolean) {
    var painter by mutableStateOf(first); var there by mutableStateOf(false)
    fun failed() { if (other) painter = null }
}

/**
 * A cover stood in for until it's here at [size]: by a smaller one that's on the phone already, or else by a blur of it
 * once there's one, and by the one before it until then. Null for one in memory, and for the small ones, which come as
 * fast as their blur.
 */
@Composable
private fun rememberStandIn(id: String?, size: Int): StandIn? {
    if (size <= COVER_SIZES[0]) return null
    val ctx = LocalContext.current
    fun kept(key: String) = ctx.imageLoader.memoryCache?.get(MemoryCache.Key(key))?.image?.asPainter(ctx)
    fun own() = COVER_SIZES.filter { it < size }.reversed().firstNotNullOfOrNull { kept("$id@$it") } ?: kept("$id@haze")
    val before = remember { arrayOfNulls<String>(1) }
    val s = remember(id, size) {
        val was = before[0]
        before[0] = id
        if (id == null || kept("$id@$size") != null) null else own().let { StandIn(it ?: was?.let { w -> kept("$w@$size") }, it == null) }
    }
    if (id != null && s != null) LaunchedEffect(s) {
        val better = if (own() == null && !App.it.offline.coverFile(id).exists()) launch {
            suspend fun load(r: ImageRequest) = (ctx.imageLoader.execute(r) as? SuccessResult)?.image?.asPainter(ctx)
            (COVER_SIZES.filter { it < size }.reversed().firstNotNullOfOrNull { load(coverRequest(ctx, id, it).networkCachePolicy(CachePolicy.DISABLED).build()) } ?: load(hazeRequest(ctx, id)))?.let { s.painter = it; s.other = false }
        } else null
        snapshotFlow { s.there }.first { it }
        better?.cancel()
        delay(400) // the real one fades in over it; from then on nothing's drawn twice
        s.painter = null
    }
    return s
}

@Composable
fun Cover(
    id: String?, size: Int, modifier: Modifier = Modifier, shape: Shape = coverShape(4.dp, size <= 120), alpha: Float = 1f, colorFilter: ColorFilter? = null,
    onError: (() -> Unit)? = null, haze: Boolean = true,
) {
    val ctx = LocalContext.current
    // One decoded for a smaller place isn't enough for a big one, but stands in for it.
    val req = remember(id, size) { id?.let { coverRequest(ctx, it, size).placeholderMemoryCacheKey("$it@$size").build() } }
    val standIn = if (haze) rememberStandIn(id, size) else null
    AsyncImage(
        model = req, contentDescription = null, contentScale = ContentScale.Crop, alpha = alpha, colorFilter = colorFilter,
        onSuccess = standIn?.let { { _ -> it.there = true } }, onError = if (standIn == null && onError == null) null else ({ standIn?.failed(); onError?.invoke() }),
        // In glass a faint cover lets what's under it through: a mix's colour, which light mode's grey would wash out.
        modifier = modifier.clip(shape).background(if (isGlass && alpha < 1f) Color.Transparent else Elevated)
            .then(standIn?.painter?.let { Modifier.paint(it, sizeToIntrinsics = false, contentScale = ContentScale.Crop, alpha = alpha, colorFilter = colorFilter) } ?: Modifier),
    )
}

/** How round a cover is: [classic], or iOS' in Liquid Glass, tighter for the small ones of a list. */
@Composable
fun coverShape(classic: Dp, small: Boolean = false) = RoundedCornerShape(if (!isGlass) classic else if (small) 7.dp else 10.dp)

private val colors = LruCache<String, Color>(300)

/** A dark, saturated colour from the cover, for headers and the player background. */
@Composable
fun rememberCoverColor(id: String?, fallback: Color = Color(0xFF404040)): Color {
    val ctx = LocalContext.current
    var c by remember(id) { mutableStateOf(id?.let { colors[it] } ?: fallback) }
    LaunchedEffect(id) {
        if (id == null || colors[id] != null) return@LaunchedEffect
        val p = coverPalette(ctx, id) ?: return@LaunchedEffect
        val sw = p.vibrantSwatch ?: p.darkVibrantSwatch ?: p.dominantSwatch ?: return@LaunchedEffect
        var color = Color(sw.rgb)
        while (color.luminance() > 0.22f) color = lerp(color, Color.Black, 0.15f)
        colors.put(id, color)
        c = color
    }
    return animateColorAsState(c, tween(400), label = "cover").value
}

suspend fun coverPalette(ctx: Context, id: String): Palette? {
    val res = ctx.imageLoader.execute(coverRequest(ctx, id, 300).allowHardware(false).memoryCacheKey("pal:$id").build())
    val bmp = (res as? SuccessResult)?.image?.toBitmap() ?: return null
    return withContext(Dispatchers.Default) { Palette.from(bmp).maximumColorCount(16).generate() }
}

private val grayscale = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })

private fun darken(c: Color, by: Float = 0.55f) = Color(c.red * (1 - by), c.green * (1 - by), c.blue * (1 - by))

/** Cover art for a NaviBeat/Explo mix, drawn like the web UI: photo with a colour band, or a gradient. [bare]: without its title and mark. */
@Composable
fun MixCover(mix: Mix, coverArt: String?, modifier: Modifier = Modifier, size: Int = 300, bare: Boolean = false) {
    val color = Color(mix.color)
    val art by produceState(
        initialValue = if (mix.photo && mix.subject != null && (mix.kind == "dailymix" || mix.kind == "artistradio")) null else coverArt,
        mix.subject,
    ) {
        if (value == null && mix.subject != null) value = runCatching { App.it.api.artistCover(mix.subject) }.getOrNull() ?: coverArt
    }
    BoxWithConstraints(modifier.aspectRatio(1f).clip(coverShape(6.dp)).background(Elevated)) {
        val w = maxWidth
        val sp = with(LocalDensity.current) { { f: Float -> (w * f).toSp() } }
        val shadow = Shadow(Color(0x40000000), androidx.compose.ui.geometry.Offset(0f, 2f), 12f)
        if (mix.photo) {
            Cover(art, size, Modifier.fillMaxSize(), RoundedCornerShape(0.dp))
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = .25f), .22f to Color.Transparent,
                        .34f to color.copy(alpha = 0f), .42f to color.copy(alpha = .04f), .49f to color.copy(alpha = .12f),
                        .56f to color.copy(alpha = .25f), .62f to color.copy(alpha = .42f), .67f to color.copy(alpha = .6f),
                        .72f to color.copy(alpha = .76f), .77f to color.copy(alpha = .89f), .82f to color.copy(alpha = .97f),
                        .86f to color, 1f to color,
                    ),
                ),
            )
            if (w >= 96.dp && !bare) Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().fillMaxHeight(.28f).padding(horizontal = w * .07f), contentAlignment = Alignment.CenterStart) {
                Text(
                    mix.title, fontSize = sp(.10f), lineHeight = sp(.105f), fontWeight = FontWeight.W800, maxLines = 2,
                    overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium.copy(color = Color.White, shadow = shadow),
                )
            }
        } else {
            Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(color, darken(color)))))
            Cover(art, size, Modifier.fillMaxSize(), RoundedCornerShape(0.dp), alpha = .35f, colorFilter = grayscale)
            if (w >= 96.dp && !bare) Text(
                mix.title, fontSize = sp(.13f), lineHeight = sp(.135f), fontWeight = FontWeight.W800, maxLines = 2,
                overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium.copy(color = Color.White, shadow = shadow),
                modifier = Modifier.align(Alignment.BottomStart).padding(w * .07f),
            )
        }
        if (!bare) Box(Modifier.offset(w * .06f, w * .06f).size(w * .09f).clip(CircleShape).background(Color.White).padding(w * .09f * .28f)) {
            Box(Modifier.fillMaxSize().clip(CircleShape).background(color))
        }
    }
}

@Composable
fun LikedCover(modifier: Modifier = Modifier) = BoxWithConstraints(
    modifier.aspectRatio(1f).clip(coverShape(4.dp)).background(Brush.linearGradient(listOf(Color(0xFF450AF5), Color(0xFFC4EFD9)))),
    contentAlignment = Alignment.Center,
) {
    Icon(Icons.Rounded.Favorite, null, Modifier.size(maxWidth * .38f), tint = Color.White)
}

@Composable
fun GenreCover(name: String, modifier: Modifier = Modifier) = BoxWithConstraints(
    modifier.aspectRatio(1f).clip(coverShape(4.dp)).background(Color(xyz.yuuki.navidroid.paletteColor(name))),
) {
    Text(name, Modifier.padding(maxWidth * .08f), Color.White, fontWeight = FontWeight.W800, fontSize = with(LocalDensity.current) { (maxWidth * .14f).toSp() }, maxLines = 2)
}

/** The right artwork for any tile: mix art, Liked Songs, an artist (round) or plain cover. */
@Composable
fun TileCover(kind: Kind, id: String, coverArt: String?, mix: Mix?, modifier: Modifier = Modifier, size: Int = 300) = when {
    mix != null -> MixCover(mix, coverArt, modifier, size)
    kind == Kind.Liked -> LikedCover(modifier)
    kind == Kind.Genre && coverArt == null -> GenreCover(id, modifier)
    kind == Kind.Artist -> Cover(coverArt, size, modifier.aspectRatio(1f), CircleShape)
    else -> Cover(coverArt, size, modifier.aspectRatio(1f))
}

// ---- building blocks ------------------------------------------------------------------------

/** Landscape, or a tablet in portrait: the shell has a rail and screens split into two sides instead of stretching the phone layout. */
@Composable
fun isWide() = LocalConfiguration.current.run { screenWidthDp > screenHeightDp || screenWidthDp >= 600 }

/** At least 600 dp both ways: room for labels on the rail and, in landscape, the library beside the page. */
@Composable
fun isTablet() = LocalConfiguration.current.run { minOf(screenWidthDp, screenHeightDp) >= 600 }

/** Room at the end of every list for the mini player, the tab bar, the fade above them and the system navigation bar. */
@Composable
fun BottomSpacer() = Spacer(Modifier.navigationBarsPadding().height(200.dp))

@Composable
fun Card(t: Tile, width: Dp = 150.dp, modifier: Modifier = Modifier) {
    val nav = LocalNav.current
    Column(modifier.width(width).clip(RoundedCornerShape(6.dp)).pickable(t) { nav.open(t) }.padding(6.dp)) {
        TileCover(t.kind, t.id, t.coverArt, t.mix, Modifier.fillMaxWidth(), coverSize(width))
        Spacer(Modifier.height(8.dp))
        Text(t.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(t.subtitle, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 16.sp)
    }
}

@Composable
fun SectionHeader(title: String, onMore: (() -> Unit)? = null) = Row(
    Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 24.dp, bottom = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    Text(title, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
    if (onMore != null) TextButton(onMore) { Text("Show all", style = MaterialTheme.typography.labelLarge, color = Sub) }
}

@Composable
fun PlayButton(playing: Boolean, size: Dp = 56.dp, onClick: () -> Unit) = Box(
    Modifier.size(size).clip(CircleShape).background(Accent).clickable(onClick = onClick),
    contentAlignment = Alignment.Center,
) {
    Icon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, if (playing) "Pause" else "Play", Modifier.size(size * .55f), tint = OnAccent)
}

@Composable
fun FavoriteMark() = LikedHeart(Modifier.padding(end = 4.dp).size(14.dp), "Saved")

@Composable
fun DownloadedMark() = Icon(Icons.Rounded.ArrowCircleDown, "Downloaded", Modifier.padding(end = 4.dp).size(14.dp), tint = AccentInk)

@Composable
fun TrackRow(song: Song, onClick: () -> Unit, number: Int? = null, showArt: Boolean = true, inset: androidx.compose.ui.unit.Dp = 16.dp) {
    val player = LocalPlayer.current
    val current = player?.song?.id == song.id
    val compact = LocalCompact.current
    // Its own state only: the map changes once per song a sync downloads, and every row on screen would redraw each time.
    val downloaded by remember(song.id) {
        App.it.offline.states.map { it[song.id] == androidx.media3.exoplayer.offline.Download.STATE_COMPLETED }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(App.it.offline.isDownloaded(song.id))
    SwipeActions(
        Icons.AutoMirrored.Rounded.PlaylistPlay, Icons.AutoMirrored.Rounded.QueueMusic,
        onRight = { player?.playNext(listOf(song)); toast("Playing next") },
        onLeft = { player?.enqueue(listOf(song)); toast("Added to queue") },
    ) { Row(
        Modifier.fillMaxWidth().pickable(song, onClick).padding(start = inset, top = if (compact) 2.dp else 6.dp, bottom = if (compact) 2.dp else 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (number != null) Text("$number", Modifier.width(28.dp), color = if (current) AccentInk else Sub, style = MaterialTheme.typography.bodyMedium)
        if (showArt) {
            Cover(song.coverArt, 120, Modifier.size(if (compact) 40.dp else 48.dp))
            Spacer(Modifier.width(12.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(song.title, style = MaterialTheme.typography.bodyLarge, color = if (current) AccentInk else Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val held = Saves.state(song) == LibraryState.Held
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!held) ServerMark(song)
                if (downloaded) DownloadedMark()
                Text(song.artist, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (held) ServerMark(song)
        }
        if (song.isExternal) SaveButton(song)
        else if (Likes.isLiked(song)) LikedHeart(Modifier.size(16.dp), "Liked")
        SongMenu(song)
    } }
}

/** For who can't drag the handle of row [at] of [size]: a screen reader offers these on it instead. */
fun Modifier.moves(at: Int, size: Int, to: (Int) -> Unit) = semantics {
    customActions = listOfNotNull(
        if (at > 0) CustomAccessibilityAction("Move up") { to(at - 1); true } else null,
        if (at < size - 1) CustomAccessibilityAction("Move down") { to(at + 1); true } else null,
    )
}

/**
 * A row that follows the finger sideways and always slides back. Let go past a quarter of its width and it does
 * [onRight] or [onLeft]; the icon of that side ([right], [left]) shows how close it is, with a tick when it arms.
 */
@Composable
internal fun SwipeActions(right: ImageVector, left: ImageVector, onRight: () -> Unit, onLeft: () -> Unit, content: @Composable () -> Unit) {
    val dx = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val doRight by rememberUpdatedState(onRight)
    val doLeft by rememberUpdatedState(onLeft)
    Box(
        Modifier.pointerInput(Unit) {
            fun armed() = size.width / 4f
            detectHorizontalDragGestures(
                onDragEnd = {
                    if (dx.value >= armed()) doRight() else if (dx.value <= -armed()) doLeft()
                    scope.launch { dx.animateTo(0f) }
                },
                onDragCancel = { scope.launch { dx.animateTo(0f) } },
                onHorizontalDrag = { change, amount ->
                    change.consume()
                    val was = dx.value
                    val now = (was + amount).coerceIn(-size.width / 2f, size.width / 2f)
                    if (abs(was) < armed() && abs(now) >= armed() && (!isGlass || xyz.yuuki.navidroid.ui.glass.haptics.value)) haptics.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
                    scope.launch { dx.snapTo(now) }
                },
            )
        },
    ) {
        @Composable
        fun side(icon: ImageVector, at: Alignment, sign: Float) = Icon(
            // Unnamed, as it would be read out on every row; the row's menu has both actions.
            icon, null,
            Modifier.align(at).padding(horizontal = 20.dp).graphicsLayer { alpha = (sign * dx.value / 96.dp.toPx()).coerceIn(0f, 1f) },
            tint = AccentInk,
        )
        side(right, Alignment.CenterStart, 1f)
        side(left, Alignment.CenterEnd, -1f)
        Box(Modifier.graphicsLayer { translationX = dx.value }) { content() }
    }
}

/** [more]: rows of the screen's own after the song's; they get what closes the menu. */
@Composable
fun SongMenu(song: Song, tint: Color = Sub, more: @Composable (close: () -> Unit) -> Unit = {}) {
    if (isGlass) return SongMoreButton(song, color = tint, more = more)
    var open by remember { mutableStateOf(false) }
    var pick by remember { mutableStateOf(false) }
    val goToArtist = rememberGoToArtist()
    Box {
        IconButton({ open = true }) { Icon(Icons.Rounded.MoreVert, "More", tint = tint) }
        DropdownMenu(open, { open = false }, containerColor = Elevated) { SongMenuItems(song, { open = false }, { pick = true }, { goToArtist(song) }, more) }
    }
    if (pick) AddToPlaylist(listOf(song)) { pick = false }
}

/** What a song's menu offers, in either style. */
@Composable
internal fun ColumnScope.SongMenuItems(song: Song, close: () -> Unit, onAddToPlaylist: () -> Unit, onArtist: () -> Unit, more: @Composable (close: () -> Unit) -> Unit) {
    val nav = LocalNav.current
    val player = LocalPlayer.current
    @Composable
    fun item(text: String, icon: ImageVector, action: () -> Unit) =
        DropdownMenuItem({ Text(text) }, { close(); action() }, leadingIcon = { Icon(icon, null) })

    val liked = Likes.isLiked(song)
    val next = { player?.playNext(listOf(song)); toast("Playing next") }
    val queue = { player?.enqueue(listOf(song)); toast("Added to queue") }
    if (isGlass) MenuShortcuts {
        val state = Saves.state(song)
        if (song.isExternal) MenuShortcut("Save", GlassIcons.Heart, state.canSave) { close(); Saves.save(song) }
        else MenuShortcut(if (liked) "Unlike" else "Like", if (liked) GlassIcons.HeartFill else GlassIcons.Heart) { close(); Likes.toggle(song) }
        MenuShortcut("Play next", GlassIcons.PlayNext) { close(); next() }
        MenuShortcut("Queue", GlassIcons.PlayLast) { close(); queue() }
    } else {
        if (song.isExternal) {
            val state = Saves.state(song)
            DropdownMenuItem({ Text(state.action) }, { close(); Saves.save(song) },
                enabled = state.canSave, leadingIcon = { Icon(Icons.Rounded.FavoriteBorder, null) })
        } else item(if (liked) "Remove from Liked Songs" else "Add to Liked Songs", if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder) { Likes.toggle(song) }
        item("Play next", Icons.AutoMirrored.Rounded.PlaylistPlay) { next() }
        item("Add to queue", Icons.AutoMirrored.Rounded.QueueMusic) { queue() }
    }
    item("Start song radio", Icons.Rounded.Radio) { player?.playRadio(song) }
    item("Add to playlist", Icons.AutoMirrored.Rounded.PlaylistAdd) { onAddToPlaylist() }
    song.albumId?.let { id -> item("Go to album", Icons.Rounded.Album) { nav.open(Tile(Kind.Album, id, song.album, song.artist, song.coverArt)) } }
    if (song.artistId != null) item("Go to artist", Icons.Rounded.Person) { onArtist() }
    if (!song.isExternal) ShareItems(song.id, song.title, close)
    more(close)
}

/** Opens a song's artist, or asks which one when it has several. [before] runs right before leaving (closes the player). */
@Composable
fun rememberGoToArtist(before: () -> Unit = {}): (Song) -> Unit {
    val nav = LocalNav.current
    val scope = rememberCoroutineScope()
    var choices by remember { mutableStateOf<List<xyz.yuuki.navidroid.Artist>>(emptyList()) }
    fun go(t: Tile) {
        choices = emptyList()
        before()
        nav.open(t)
    }
    if (choices.isNotEmpty()) AlertDialog(
        onDismissRequest = { choices = emptyList() },
        containerColor = Elevated,
        title = { Text("Choose artist") },
        text = {
            Column {
                choices.forEach { a ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(if (isGlass) 12.dp else 4.dp)).clickable { go(a.tile()) }.padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Cover(a.coverArt, 120, Modifier.size(44.dp), CircleShape)
                        Text(a.name, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        },
        confirmButton = { TextButton({ choices = emptyList() }) { Text("Cancel", color = Sub) } },
    )
    return { song ->
        scope.launch {
            val all = runCatching { App.it.api.songArtists(song) }.getOrNull().orEmpty()
            if (all.size > 1) choices = all else (all.firstOrNull()?.tile() ?: song.artistId?.let { Tile(Kind.Artist, it, song.artist, "Artist", null) })?.let(::go)
        }
    }
}

/** How a sheet of Liquid Glass starts: its title, and what closes it. */
@Composable
internal fun SheetHead(title: String, onClose: () -> Unit) = Row(Modifier.fillMaxWidth().padding(start = 22.dp, end = 18.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
    Text(title, Modifier.weight(1f).semantics { heading() }, style = glassText(26f, 800))
    Box(Modifier.size(44.dp).tap("Close", mark = HeldDisc, onClick = onClose), Alignment.Center) { Box(Modifier.size(38.dp).background(LocalPalette.current.fill, CircleShape), Alignment.Center) { Glyph(GlassIcons.Close, 14.dp) } }
}

@Composable
fun AddToPlaylist(songs: List<Song>, onDone: () -> Unit) {
    val scope = rememberCoroutineScope()
    val lists = rememberLoad("playlists") { App.it.api.playlists() }
    val user = App.it.prefs.username
    var naming by remember { mutableStateOf(false) }
    // The playlist picked, the songs of [songs] it lacks, and those it already has.
    var dupes by remember { mutableStateOf<Triple<Playlist, List<Song>, List<Song>>?>(null) }
    if (naming) return NewPlaylist(songs) { onDone() }
    suspend fun add(p: Playlist, these: List<Song>) {
        runCatching { App.it.api.addToPlaylist(p.id, these.map { it.id }) }
            .onSuccess { playlistsChanged(p.id); toast("Added to ${p.name}") }
            .onFailure { toast("Couldn't add: ${networkReason(it)}") }
        onDone()
    }
    dupes?.let { (p, fresh, there) ->
        return AlertDialog(
            onDismissRequest = { dupes = null },
            containerColor = Elevated,
            title = { Text("Already in ${p.name}") },
            text = { Text(if (fresh.isEmpty()) "Every song is already in this playlist." else "${there.size} of ${songs.size} songs are already in this playlist.") },
            confirmButton = {
                if (fresh.isEmpty()) TextButton({ scope.launch { add(p, songs) } }) { Text("Add anyway", color = AccentInk) }
                else TextButton({ scope.launch { add(p, fresh) } }) { Text("Skip duplicates", color = AccentInk) }
            },
            dismissButton = {
                if (fresh.isEmpty()) TextButton({ dupes = null }) { Text("Cancel", color = Sub) }
                else TextButton({ scope.launch { add(p, songs) } }) { Text("Add anyway", color = Sub) }
            },
        )
    }
    fun pick(p: Playlist) = scope.launch {
        val have = runCatching { App.it.api.collection(Kind.Playlist, p.id).songs }.getOrNull()
        val (fresh, there) = if (have == null) songs to emptyList() else splitDuplicates(have, songs)
        if (there.isEmpty()) add(p, songs) else dupes = Triple(p, fresh, there)
    }
    val mine = lists.data.orEmpty().filter { it.editableBy(user) && it.id !in Hidden.playlists }
    if (isGlass) return GlassSheet(onDone) {
        SheetHead("Add to playlist", onDone)
        val c = LocalPalette.current
        @Composable
        fun row(title: String, note: String?, onClick: () -> Unit, cover: @Composable (Modifier) -> Unit) = Column(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).padding(horizontal = 22.dp)) {
            Row(Modifier.fillMaxWidth().heightIn(min = 62.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                cover(Modifier.size(48.dp))
                Column(Modifier.weight(1f)) {
                    Text(title, style = glassText(17f, color = if (note == null) c.accent else c.text), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (note != null) Text(note, style = glassText(13.5f, color = c.text2), maxLines = 1)
                }
            }
            Rule(60.dp)
        }
        LazyColumn(Modifier.fillMaxWidth(), contentPadding = PaddingValues(bottom = 16.dp)) {
            item("new") { row("New playlist", null, { naming = true }) { Box(it.background(c.fill, RoundedCornerShape(7.dp)), Alignment.Center) { Glyph(GlassIcons.Add, 20.dp, c.accent) } } }
            items(mine, key = Playlist::id) { p -> row(p.name, if (p.songCount == 1) "1 song" else "${p.songCount} songs", { pick(p) }) { Cover(p.coverArt, 120, it) } }
            if (lists.data == null) item("wait") { if (lists.loading) Waiting() else Text(lists.error ?: "", Modifier.padding(22.dp), style = glassText(15f, color = c.text2)) }
        }
    }
    AlertDialog(
        onDismissRequest = onDone,
        containerColor = Elevated,
        title = { Text("Add to playlist") },
        text = {
            LazyColumn(Modifier.height(360.dp)) {
                item("new") {
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)).clickable { naming = true }.padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(Modifier.size(44.dp).background(Surface, RoundedCornerShape(4.dp)), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Add, null) }
                        Text("New playlist")
                    }
                }
                items(mine, key = Playlist::id) { p ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)).clickable { pick(p) }.padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Cover(p.coverArt, 120, Modifier.size(44.dp))
                        Text(p.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        },
        confirmButton = { TextButton(onDone) { Text("Cancel", color = Sub) } },
    )
}

/** Names and creates a playlist holding [songs]; [onDone] gets its id, or null if cancelled or it failed. */
@Composable
fun NewPlaylist(songs: List<Song> = emptyList(), onDone: (String?) -> Unit) {
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val focus = remember { FocusRequester() }
    fun create() {
        if (name.isBlank() || busy) return
        busy = true
        scope.launch {
            runCatching { App.it.api.createPlaylist(name.trim(), songs.map { it.id }) }
                .onSuccess { playlistsChanged(); toast("Created ${name.trim()}"); onDone(it) }
                .onFailure { error = it.message ?: "Couldn't create the playlist"; busy = false }
        }
    }
    AlertDialog(
        onDismissRequest = { onDone(null) },
        containerColor = Elevated,
        title = { Text("New playlist") },
        text = {
            LaunchedEffect(Unit) { focus.requestFocus() }
            OutlinedTextField(
                name, { name = it; error = null }, Modifier.fillMaxWidth().focusRequester(focus), singleLine = true, colors = fieldColors,
                placeholder = { Text("Playlist name") }, isError = error != null, supportingText = error?.let { { Text(it) } },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { create() }),
            )
        },
        confirmButton = { TextButton(::create, enabled = name.isNotBlank() && !busy) { Text("Create", color = AccentInk) } },
        dismissButton = { TextButton({ onDone(null) }) { Text("Cancel", color = Sub) } },
    )
}
