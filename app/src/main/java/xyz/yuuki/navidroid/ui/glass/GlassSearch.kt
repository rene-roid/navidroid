package xyz.yuuki.navidroid.ui.glass

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import xyz.yuuki.navidroid.App
import xyz.yuuki.navidroid.Genre
import xyz.yuuki.navidroid.Kind
import xyz.yuuki.navidroid.Recent
import xyz.yuuki.navidroid.Song
import xyz.yuuki.navidroid.tile
import xyz.yuuki.navidroid.ui.Cover
import xyz.yuuki.navidroid.ui.Hidden
import xyz.yuuki.navidroid.ui.Hits
import xyz.yuuki.navidroid.ui.JoinJam
import xyz.yuuki.navidroid.ui.LocalCompact
import xyz.yuuki.navidroid.ui.LocalNav
import xyz.yuuki.navidroid.ui.LocalPlayer
import xyz.yuuki.navidroid.ui.OnAccent
import xyz.yuuki.navidroid.ui.Route
import xyz.yuuki.navidroid.ui.art
import xyz.yuuki.navidroid.ui.discover
import xyz.yuuki.navidroid.ui.genreArt
import xyz.yuuki.navidroid.ui.key
import xyz.yuuki.navidroid.ui.loadDiscover
import xyz.yuuki.navidroid.ui.rememberFound
import xyz.yuuki.navidroid.ui.rememberGenreTint
import xyz.yuuki.navidroid.ui.rememberLoad
import xyz.yuuki.navidroid.ui.rememberRecents
import xyz.yuuki.navidroid.ui.tile

/**
 * The field starts under the title; touched or scrolled, it rises to the bar and turns to glass. Title and field are over
 * the list and not in it, so that pulling the list down doesn't push one into the other.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GlassSearch() {
    val nav = LocalNav.current
    val player = LocalPlayer.current
    val scope = rememberCoroutineScope()
    val p = LocalPalette.current
    val edges = LocalEdges.current
    val page = LocalPage.current
    val keyboard = LocalSoftwareKeyboardController.current
    val manager = LocalFocusManager.current
    val state = rememberLazyListState()
    var field by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue()) }
    val q = field.text
    val found = rememberFound(q)
    val recents = rememberRecents()
    val genres = rememberLoad("genres") { App.it.api.genres() }
    val decades = rememberLoad("decades") { App.it.api.decades() }
    LaunchedEffect(nav.discovery) { if (!nav.discovery && discover == null) loadDiscover() }
    var tab by rememberSaveable { mutableStateOf("All") }
    var showAll by rememberSaveable { mutableStateOf(false) }
    var showOutside by remember(q) { mutableStateOf(false) }
    var joining by remember { mutableStateOf(false) }
    if (joining) JoinJam { joining = false }

    // Tapping the Search tab again jumps into the search box.
    val focus = remember { FocusRequester() }
    var focused by remember { mutableStateOf(false) }
    val retapAtOpen = remember { nav.retap }
    LaunchedEffect(nav.retap) { if (nav.retap != retapAtOpen) { focus.requestFocus(); keyboard?.show() } }
    // Closed with Back, the keyboard takes the focus along, so that the next tap selects again. Closed by scrolling, the search stays open.
    var scrolled by remember { mutableStateOf(false) }
    HideKeyboardOnScroll(state) { scrolled = true }
    val typing = WindowInsets.isImeVisible
    val front = LocalFront.current
    LaunchedEffect(typing) { if (!typing && !scrolled && front) manager.clearFocus(); scrolled = false }

    // 0 with the field under the title, 1 with it in the bar.
    val searching = focused || q.isNotEmpty()
    val up = animateFloatAsState(if (searching) 1f else 0f, swiftSpring(0.38f, 0.9f), label = "field")
    val drop = with(LocalDensity.current) { 54.dp.toPx() * fontScale.coerceAtLeast(1f) }
    val rise = remember(drop) { { maxOf(up.value, if (state.firstVisibleItemIndex > 0) 1f else (state.firstVisibleItemScrollOffset / drop).coerceIn(0f, 1f)) } }
    val stuck by remember(rise) { derivedStateOf { rise() > 0.5f } }
    val cancel by remember { derivedStateOf { up.value > 0.01f } }
    SideEffect { page.ownBar = true }

    val each = columns(162.dp)
    val circles = columns(105.dp)
    /** Anything opened or played leaves the keyboard behind, or it would cover the player. */
    fun open(r: Recent, play: Boolean = false) { manager.clearFocus(); recents.open(r, play) }
    fun show(kind: String) { tab = kind; scope.launch { state.scrollToItem(0) } }

    GlassPage(null, state, over = { behind ->
        Box(
            Modifier.inPage().padding(top = edges.top).heightIn(min = 44.dp).graphicsLayer { val r = rise(); translationY = -drop * r; alpha = 1f - ramp(0f, 0.6f, r) }.semantics { traversalIndex = -2f }, Alignment.CenterStart,
        ) { Text("Search", Modifier.semantics { heading() }, style = glassText(34f, 800, leading = 1.1f)) }
        Row(Modifier.offset { IntOffset(0, (edges.top.toPx() + drop * (1f - rise())).roundToInt()) }.inPage(16.dp, 16.dp).fillMaxWidth().semantics { isTraversalGroup = true; traversalIndex = -1f }, verticalAlignment = Alignment.CenterVertically) {
            SearchField(
                field, { if (it.text != q) scope.launch { state.scrollToItem(0) }; field = it }, "What do you want to listen to?",
                Modifier.weight(1f).then(if (stuck) Modifier.glass(behind, lens = 12.dp) else Modifier.background(p.fill, Capsule)), focus, found.searching,
            ) { focused = it }
            // It makes its room as the field rises.
            if (cancel) Box(Modifier.layout { m, c ->
                val b = m.measure(c)
                val v = up.value.coerceIn(0f, 1f)
                layout(((b.width + 10.dp.toPx()) * v).roundToInt(), b.height) {
                    b.placeWithLayer(10.dp.roundToPx(), 0) { alpha = ramp(0.2f, 1f, v); compositingStrategy = CompositingStrategy.ModulateAlpha; scaleX = mix(0.6f, 1f, v); scaleY = scaleX }
                }
            }) { GlassButton(GlassIcons.Close, "Cancel", behind, glyph = 17.dp) { field = TextFieldValue(); manager.clearFocus(); scope.launch { state.scrollToItem(0) } } }
        }
    }) {
        item("top") {
            Spacer(Modifier.fillMaxWidth().layout { m, c ->
                val h = (drop * (1f - up.value) + 50.dp.toPx()).roundToInt()
                m.measure(c.copy(minHeight = h, maxHeight = h)).run { layout(width, h) { place(0, 0) } }
            })
        }
        if (q.isBlank()) {
            if (recents.list.isNotEmpty()) {
                item("recents") { GlassSection("Recent searches") { TextButton({ recents.save(emptyList()) }) { Text("Clear all") } } }
                items(if (showAll) recents.list else recents.list.take(4), { "recent:${it.key}" }) { r -> RecentRow(r, Modifier.animateItem(), { recents.save(recents.list - r) }) { open(r) } }
                if (recents.list.size > 4) item("more") { Box(Modifier.inPage(8.dp)) { TextButton({ showAll = !showAll }) { Text(if (showAll) "Show less" else "Show all") } } }
            }
            discover?.takeUnless { nav.discovery }?.let { d ->
                item("discover") { GlassSection("Discover") { IconButton({ scope.launch { loadDiscover() } }) { Icon(GlassIcons.Refresh, "Refresh", Modifier.size(20.dp), p.text2) } } }
                listOf("Albums you haven't played yet" to d.albums.map { it.tile() }, "Radios like what you play" to d.radios, "Playlists to explore" to d.playlists.filter(Hidden::shows)).forEachIndexed { i, (title, tiles) ->
                    if (tiles.isNotEmpty()) item(title) {
                        Text(title, Modifier.inPage().padding(top = if (i == 0) 0.dp else 22.dp, bottom = 10.dp).semantics { heading() }, style = glassText(15f, 500, p.text2))
                        Carousel(tiles, { it.id }) { TileCard(it) }
                    }
                }
            }
            item("do") {
                FlowRow(Modifier.inPage().padding(top = 22.dp), Arrangement.spacedBy(8.dp)) {
                    Chip("Shuffle your library", icon = GlassIcons.Shuffle) { scope.launch { runCatching { player?.play(App.it.api.randomSongs(100), from = "Your library") } } }
                    Chip("Join a Jam", icon = GlassIcons.People) { joining = true }
                }
            }
            decades.data.orEmpty().let { all ->
                if (all.isNotEmpty()) item("decades") {
                    GlassSection("Decades")
                    Carousel(all, { it.first }) { (start, art) -> BrowseCard("${start}s", art.ifEmpty { null }, Modifier.width(162.dp)) { nav.go(Route.Open(Kind.Decade, "$start")) } }
                }
            }
            val list = genres.data.orEmpty().take(60)
            if (list.isNotEmpty()) item("genres") { GlassSection("Genres") }
            grid(list, each, { "genre:${it.name}" }, gap = 12.dp, top = 12.dp) { g, m -> BrowseCard(g.name, genreArt(g.name), m) { nav.go(Route.Open(Kind.Genre, g.name)) } }
            if (genres.data == null) item("wait") { if (genres.loading) Waiting() else Empty("Couldn't load the genres", "Check your connection. Your downloads still work.", GlassIcons.Offline) }
        } else {
            val hits = Hits(q, found, genres.data.orEmpty())
            val shown = tab.takeIf { it in hits.lists } ?: "All"
            if (hits.lists.isNotEmpty()) item("kinds") {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState(), flingBehavior = IosFling).inPage().padding(top = 12.dp), Arrangement.spacedBy(8.dp)) {
                    (listOf("All") + hits.lists.keys).forEach { Chip(it, shown == it) { show(it) } }
                }
            }
            if (hits.none) item("none") {
                if (found.failed) Empty("Couldn't search", "Check your connection and try again.", GlassIcons.Offline)
                else Empty("No results for “${q.trim()}”", "Check the spelling, or try an artist, an album or a song.", GlassIcons.Search)
            }
            fun songs(list: List<Any>, from: String) = list.filterIsInstance<Song>().let { l -> itemsIndexed(l, { _, s -> "$from:${s.id}" }) { i, s -> SongRow(s, { open(Recent.of(s)) }, last = i == l.lastIndex) } }
            fun outside() {
                if (!nav.discovery || shown !in listOf("All", "Songs")) return
                val short = !showOutside && shown == "All" && hits.long
                if (found.outsideLoading || hits.outside.isNotEmpty() || found.outsideFailed) item("outside") {
                    GlassSection("Not in your library") { if (found.outsideLoading) Spinner(size = 20.dp) else if (short) TextButton({ showOutside = true }) { Text("See all") } }
                }
                if (found.outsideFailed) item("outside failed") { Text("Couldn't search outside your library", Modifier.inPage().padding(vertical = 6.dp), style = glassText(15f, color = p.text2)) }
                songs(if (short) hits.outside.take(4) else hits.outside, "outside")
            }
            if (shown == "Genres") grid(hits.genres.filterIsInstance<Genre>(), each, { "genre:${it.name}" }, gap = 12.dp, top = 12.dp) { g, m -> BrowseCard(g.name, genreArt(g.name), m) { open(Recent.of(g)) } }
            else if (shown == "Songs") { item("songs") { Spacer(Modifier.size(8.dp)) }; songs(hits.songs, "song") }
            else if (shown != "All") grid(hits.lists.getValue(shown).map(Recent::of), if (shown == "Artists") circles else each, { it.key }) { r, m -> TileCard(r.tile()!!, m, null) { open(r) } }
            else if (hits.lists.isNotEmpty()) {
                item("top hit") { TopHit(hits.top, { open(hits.top, play = true) }) { open(hits.top) } }
                if (hits.songs.isNotEmpty()) item("songs") { GlassSection(if (nav.discovery) "In your library" else "Songs", if (hits.songs.size > 4) ({ show("Songs") }) else null) }
                songs(hits.songs.take(4), "song")
                outside()
                for ((title, list) in listOf("Artists" to hits.artists, "Albums" to hits.albums)) if (list.isNotEmpty()) item(title) {
                    GlassSection(title, { show(title) })
                    Carousel(list.map(Recent::of), { it.key }) { r -> TileCard(r.tile()!!, width = if (title == "Artists") 112.dp else 140.dp) { open(r) } }
                }
            }
            if (hits.lists.isEmpty() || shown != "All") outside()
        }
    }
}

/** Dragging [state]'s list puts the keyboard away and leaves the cursor where it is. */
@Composable
internal fun HideKeyboardOnScroll(state: LazyListState, onHide: () -> Unit = {}) {
    val keyboard by rememberUpdatedState(LocalSoftwareKeyboardController.current)
    val hidden by rememberUpdatedState(onHide)
    LaunchedEffect(state) { state.interactionSource.interactions.collect { if (it is DragInteraction.Start) { hidden(); keyboard?.hide() } } }
}

/** A search box that takes the cursor wherever it's touched. [busy] turns its magnifier into a spinner. */
@Composable
internal fun SearchField(
    value: TextFieldValue, onChange: (TextFieldValue) -> Unit, hint: String, modifier: Modifier, focus: FocusRequester = remember { FocusRequester() }, busy: Boolean = false, onFocus: (Boolean) -> Unit = {},
) {
    val p = LocalPalette.current
    val keyboard = LocalSoftwareKeyboardController.current
    val manager = LocalFocusManager.current
    // Taking the cursor selects what's there, so that typing replaces it. The tap that brought it then places the cursor,
    // so the first change of only the selection is turned back into all of it.
    var selecting by remember { mutableStateOf(false) }
    fun all(v: TextFieldValue) = v.copy(selection = TextRange(0, v.text.length))
    Row(
        modifier.heightIn(min = 44.dp).pointerInput(Unit) { detectTapGestures { focus.requestFocus(); keyboard?.show() } }.padding(start = 14.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically,
    ) {
        if (busy) Spinner(size = 18.dp) else Glyph(GlassIcons.Search, 18.dp, p.text2)
        BasicTextField(
            value, { onChange(if (selecting && it.text == value.text) all(it) else it); selecting = false },
            Modifier.weight(1f).focusRequester(focus).onFocusChanged { if (it.isFocused && value.text.isNotEmpty()) { onChange(all(value)); selecting = true }; onFocus(it.isFocused) },
            textStyle = glassText(17f, color = p.text), singleLine = true, cursorBrush = SolidColor(p.accent),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), keyboardActions = KeyboardActions(onSearch = { manager.clearFocus() }),
        ) { text ->
            Box(contentAlignment = Alignment.CenterStart) {
                if (value.text.isEmpty()) Text(hint, style = glassText(17f, color = p.text2), maxLines = 1, overflow = TextOverflow.Ellipsis)
                text()
            }
        }
        if (value.text.isEmpty()) Spacer(Modifier.width(6.dp)) else Box(Modifier.size(44.dp).tap("Clear") { onChange(TextFieldValue()) }, Alignment.Center) { Glyph(GlassIcons.Clear, 18.dp, p.text2) }
    }
}

/** A flat capsule: a filter that is [on] or not, or with null just something to do. With [bare] only its icon is seen. */
@Composable
internal fun Chip(label: String, on: Boolean? = null, icon: ImageVector? = null, bare: Boolean = false, onClick: () -> Unit) {
    val p = LocalPalette.current
    val ink = if (on == true) OnAccent else p.text
    Box(Modifier.heightIn(min = 44.dp).pressable("Choose", onTap = onClick).semantics { role = Role.Button; if (on != null) selected = on; if (bare) contentDescription = label }, Alignment.Center) {
        Row(Modifier.clip(Capsule).background(if (on == true) p.accent else p.fill).heightIn(min = 34.dp).padding(horizontal = if (bare) 12.dp else 14.dp), Arrangement.spacedBy(7.dp), Alignment.CenterVertically) {
            if (icon != null) Glyph(icon, 17.dp, ink)
            if (!bare) Text(label, style = glassText(15f, 500, ink), maxLines = 1)
        }
    }
}

/** Something opened from search before. */
@Composable
private fun RecentRow(r: Recent, modifier: Modifier, onRemove: () -> Unit, onOpen: () -> Unit) {
    val p = LocalPalette.current
    val side = if (LocalCompact.current) 38.dp else 46.dp
    Column(modifier) {
        Row(Modifier.fillMaxWidth().pressable(if (r.song != null) "Play" else "Open", onTap = onOpen).inPage(end = 8.dp).heightIn(min = side + 12.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            Cover(r.art(), 120, Modifier.size(side), if (r.kind == Kind.Artist) CircleShape else RoundedCornerShape(7.dp))
            Column(Modifier.weight(1f)) {
                Text(r.title, style = glassText(16f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(r.subtitle, style = glassText(13.5f, color = p.text2), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Box(Modifier.size(44.dp).tap("Remove ${r.title}", onClick = onRemove), Alignment.Center) { Glyph(GlassIcons.Close, 13.dp, p.text2) }
        }
        Row { Spacer(Modifier.width(LocalEdges.current.start + MARGIN)); Rule(side + 12.dp) }
    }
}

@Composable
private fun TopHit(r: Recent, onPlay: () -> Unit, onOpen: () -> Unit) {
    val p = LocalPalette.current
    Row(
        Modifier.inPage().padding(top = 12.dp).fillMaxWidth().pressable(if (r.song != null) "Play" else "Open", onTap = onOpen).clip(RoundedCornerShape(22.dp)).background(p.raised).padding(14.dp),
        Arrangement.spacedBy(14.dp), Alignment.CenterVertically,
    ) {
        Cover(r.art(), 300, Modifier.size(84.dp), if (r.kind == Kind.Artist) CircleShape else RoundedCornerShape(10.dp))
        Column(Modifier.weight(1f)) {
            Text("Top result", style = glassText(13f, 500, p.text2))
            Text(r.title, style = glassText(20f, 700), maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(r.subtitle, style = glassText(14f, color = p.text2), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        FilledButton(GlassIcons.Play, null, "Play ${r.title}", p.accent, OnAccent, Modifier.size(44.dp), 44.dp, onPlay)
    }
}

/** A genre or a decade: its colour, with a cover at the corner. */
@Composable
private fun BrowseCard(name: String, art: String?, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val c = rememberGenreTint(name, art)
    Box(
        modifier.pressable("Open", onTap = onClick).clip(RoundedCornerShape(16.dp)).fillMaxWidth().heightIn(min = 104.dp)
            // Darkest where the name goes.
            .background(Brush.linearGradient(listOf(lerp(c, Color.White, 0.12f), c, lerp(c, Color.Black, 0.3f)), Offset(Float.POSITIVE_INFINITY, 0f), Offset(0f, Float.POSITIVE_INFINITY))),
    ) {
        if (art != null) Cover(art, 300, Modifier.align(Alignment.TopEnd).offset(14.dp, (-10).dp).rotate(20f).size(80.dp), RoundedCornerShape(8.dp))
        Text(
            name, Modifier.align(Alignment.BottomStart).padding(12.dp), style = glassText(16.5f, 700, Color.White, 1.15f).copy(shadow = Shadow(Color.Black.copy(0.35f), blurRadius = 10f)),
            maxLines = 2, overflow = TextOverflow.Ellipsis,
        )
    }
}
