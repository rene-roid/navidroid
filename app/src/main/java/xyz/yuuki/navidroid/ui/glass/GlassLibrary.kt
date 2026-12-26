package xyz.yuuki.navidroid.ui.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import xyz.yuuki.navidroid.ALWAYS
import xyz.yuuki.navidroid.App
import xyz.yuuki.navidroid.FACETS
import xyz.yuuki.navidroid.Facet
import xyz.yuuki.navidroid.Kind
import xyz.yuuki.navidroid.LibFilter
import xyz.yuuki.navidroid.LibSort
import xyz.yuuki.navidroid.LibType
import xyz.yuuki.navidroid.Tile
import xyz.yuuki.navidroid.libraryTypes
import xyz.yuuki.navidroid.ui.LibraryRows
import xyz.yuuki.navidroid.ui.LocalCompact
import xyz.yuuki.navidroid.ui.LocalNav
import xyz.yuuki.navidroid.ui.NewPlaylist
import xyz.yuuki.navidroid.ui.OnAccent
import xyz.yuuki.navidroid.ui.Route
import xyz.yuuki.navidroid.ui.SORTS
import xyz.yuuki.navidroid.ui.fadesAtTop
import xyz.yuuki.navidroid.ui.label
import xyz.yuuki.navidroid.ui.librarySections
import xyz.yuuki.navidroid.ui.rememberLibrary
import xyz.yuuki.navidroid.visibleTypes

/** [column]: inside the sidebar of a landscape tablet, on its glass, instead of a page. */
@Composable
fun GlassLibrary(column: Boolean) {
    val nav = LocalNav.current
    val p = LocalPalette.current
    val prefs = App.it.prefs
    val scope = rememberCoroutineScope()
    var filter by rememberSaveable(stateSaver = Saver({ it.encode() }, LibFilter::decode)) { mutableStateOf(LibFilter()) }
    var sort by remember { mutableStateOf(LibSort.entries[prefs.librarySort.coerceIn(0, LibSort.entries.size - 1)]) }
    var grid by remember { mutableStateOf(prefs.libraryGrid) }
    var showMixes by remember { mutableStateOf(prefs.libraryMixes) }
    var field by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue()) }
    val query = field.text
    val state = rememberLazyListState()
    val listCols = if (column) 1 else listColumns()
    val across by rememberUpdatedState(if (grid) (if (column) 2 else columns(105.dp)) else listCols)
    val library = rememberLibrary(filter, sort, showMixes, query, own = if (column) null else false) {
        (state.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0) * across
    }
    var creating by remember { mutableStateOf(false) }
    if (creating) NewPlaylist { id ->
        creating = false
        if (id != null) { library.refresh(); nav.go(Route.Open(Kind.Playlist, id)) }
    }
    HideKeyboardOnScroll(state)

    val types = remember(library.all) { libraryTypes(library.all) }
    LaunchedEffect(types, library.loading, filter.type) {
        if (!column && !library.loading && filter.type != null && filter.type !in types) filter = filter.pick(null)
    }
    fun narrow(f: LibFilter) {
        filter = f
        scope.launch { state.scrollToItem(0) }
    }

    val options: @Composable ColumnScope.(() -> Unit) -> Unit = { close ->
        ViewOptions(sort, grid, showMixes, withMixes = true, withCreator = true, close, { sort = it; prefs.librarySort = it.ordinal }, { grid = it; prefs.libraryGrid = it }) {
            showMixes = !showMixes; prefs.libraryMixes = showMixes
        }
    }
    val rows: LazyListScope.() -> Unit = {
        if (library.failed) item("retry") { RetryBanner(library.retry) }
        if (column && filter.type == LibType.Playlists && filter.facets.isEmpty() && query.isBlank()) item("new") { CreateRow { creating = true } }
        librarySections(library.shown, filter.type, sort, library.saved).forEach { (title, tiles) ->
            if (title != null) item("section:$title") { GlassSection(title) }
            tileItems(tiles, library, grid, across)
        }
        if (library.loading) item("loading") { Waiting() }
        else if (library.shown.isEmpty()) item("none") {
            if (query.isNotBlank()) Empty("No results for “${query.trim()}”", "Nothing in your library matches.", GlassIcons.Search)
            else if (Facet.Downloaded in filter.facets) Empty("Nothing downloaded here yet", "Tap the download button on a playlist or album to keep it on this phone.", GlassIcons.Download)
            else if (filter.facets.isNotEmpty()) Empty("Nothing here yet", "Tap the heart on a playlist, album or artist.", GlassIcons.Heart)
        }
    }

    if (column) CompositionLocalProvider(LocalEdges provides Edges(start = (-8).dp, end = (-8).dp), LocalCompact provides true) {
        val chips = rememberScrollState()
        LaunchedEffect(filter) { chips.animateScrollTo(0) }
        Column(Modifier.fillMaxSize().padding(top = 4.dp)) {
            Row(Modifier.padding(start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                SearchField(field, { field = it }, "Search your library", Modifier.weight(1f).background(p.fill, Capsule))
                val a = rememberAnchor()
                var open by remember { mutableStateOf(false) }
                Box(Modifier.size(44.dp).anchor(a).tap("View options", mark = HeldDisc) { open = true }, Alignment.Center) { Glyph(GlassIcons.More, 20.dp) }
                GlassMenu(open, { open = false }, a) { options { open = false } }
            }
            Row(Modifier.fillMaxWidth().horizontalScroll(chips, flingBehavior = IosFling).padding(start = 4.dp, end = 4.dp, top = 4.dp), Arrangement.spacedBy(8.dp)) {
                @Composable
                fun facet(f: Facet) = (f in filter.facets).let { on ->
                    val icon = when (f) { Facet.Saved -> if (on) GlassIcons.HeartFill else GlassIcons.Heart; Facet.Downloaded -> GlassIcons.Download; else -> null }
                    Chip(f.label, on, icon, bare = icon != null) { narrow(filter.toggle(f)) }
                }
                val type = filter.type
                ALWAYS.forEach { facet(it) }
                if (filter.active) Chip("Clear filters", icon = GlassIcons.Close, bare = true) { narrow(LibFilter()) }
                if (type == null) visibleTypes(library.all).forEach { t -> Chip(t.name, false) { narrow(filter.pick(t)) } }
                else Chip(type.name, true) { narrow(filter.pick(null)) }
                (FACETS.getValue(type) - ALWAYS).forEach { facet(it) }
            }
            LazyColumn(Modifier.fillMaxSize().fadesAtTop(state), state, PaddingValues(top = 4.dp, bottom = 12.dp), flingBehavior = IosFling, content = rows)
        }
    } else {
        val short = isShort()
        val page = LocalPage.current
        SideEffect { page.ownBar = short }
        val extraFacets = FACETS.getValue(filter.type) - ALWAYS
        val bottomPad = if (!short) FILTER_BAR_HEIGHT * LocalDensity.current.fontScale.coerceIn(1f, 1.2f) + 16.dp else 0.dp
        GlassPage(
            "Library", state,
            trailing = { behind ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassMenuButton(behind, label = "View options") { options(it) }
                    HomeButtons(behind)
                }
            },
            over = { behind -> FilterBar(behind, filter, types, short) { narrow(it) } },
            bottomExtra = bottomPad,
        ) {
            item("field") { SearchField(field, { field = it }, "Search your library", Modifier.inPage(16.dp, 16.dp).padding(top = 10.dp, bottom = 6.dp).fillMaxWidth().background(p.fill, Capsule)) }
            if (extraFacets.isNotEmpty()) item("facets") {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState(), flingBehavior = IosFling).inPage().padding(bottom = 4.dp), Arrangement.spacedBy(8.dp)) {
                    extraFacets.forEach { f -> Chip(f.label, f in filter.facets) { narrow(filter.toggle(f)) } }
                }
            }
            rows()
        }
    }
}

/** The playlists the user made. */
@Composable
fun GlassPlaylists() {
    val nav = LocalNav.current
    val p = LocalPalette.current
    val prefs = App.it.prefs
    val scope = rememberCoroutineScope()
    var filter by rememberSaveable(stateSaver = Saver({ it.encode() }, LibFilter::decode)) { mutableStateOf(LibFilter()) }
    var sort by remember { mutableStateOf(LibSort.entries[prefs.librarySort.coerceIn(0, LibSort.entries.size - 1)]) }
    var grid by remember { mutableStateOf(prefs.libraryGrid) }
    var field by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue()) }
    val query = field.text
    val state = rememberLazyListState()
    val across by rememberUpdatedState(if (grid) columns(105.dp) else listColumns())
    val library = rememberLibrary(filter, sort, showMixes = false, query, own = true) {
        (state.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0) * across
    }
    var creating by remember { mutableStateOf(false) }
    if (creating) NewPlaylist { id ->
        creating = false
        if (id != null) { library.refresh(); nav.go(Route.Open(Kind.Playlist, id)) }
    }
    HideKeyboardOnScroll(state)

    GlassPage(
        "Playlists", state,
        trailing = { behind ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassMenuButton(behind, label = "View options") { close ->
                    ViewOptions(sort, grid, showMixes = false, withMixes = false, withCreator = false, close, { sort = it; prefs.librarySort = it.ordinal }, { grid = it; prefs.libraryGrid = it }) {}
                }
                HomeButtons(behind)
            }
        },
    ) {
        item("field") { SearchField(field, { field = it }, "Search playlists", Modifier.inPage(16.dp, 16.dp).padding(top = 10.dp, bottom = 6.dp).fillMaxWidth().background(p.fill, Capsule)) }
        item("toggles") {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState(), flingBehavior = IosFling).inPage().padding(bottom = 4.dp), Arrangement.spacedBy(8.dp)) {
                ALWAYS.forEach { f ->
                    val on = f in filter.facets
                    val icon = if (f == Facet.Saved) (if (on) GlassIcons.HeartFill else GlassIcons.Heart) else GlassIcons.Download
                    Chip(f.label, on, icon) { filter = filter.toggle(f); scope.launch { state.scrollToItem(0) } }
                }
            }
        }
        if (library.failed) item("retry") { RetryBanner(library.retry) }
        val showEmptyInvite = !library.loading && library.shown.isEmpty() && query.isBlank() && filter.facets.isEmpty()
        if (query.isBlank() && filter.facets.isEmpty() && !showEmptyInvite) item("new") { CreateRow { creating = true } }
        tileItems(library.shown, library, grid, across)
        if (library.loading) item("loading") { Waiting() }
        else if (library.shown.isEmpty()) item("none") {
            when {
                query.isNotBlank() -> Empty("No results for “${query.trim()}”", "None of your playlists match.", GlassIcons.Search)
                Facet.Downloaded in filter.facets -> Empty("Nothing downloaded yet", "Tap the download button on a playlist to keep it on this phone.", GlassIcons.Download)
                Facet.Saved in filter.facets -> Empty("No saved playlists yet", "Tap the heart on a playlist to pin it to the top.", GlassIcons.Heart)
                else -> Empty("No playlists yet", "Create a playlist, then add songs from any song's menu.", GlassIcons.Playlist) {
                    FilledButton(GlassIcons.Add, "Create playlist", "Create playlist", p.accent, OnAccent, height = 44.dp) { creating = true }
                }
            }
        }
    }
}

/** Two list columns whenever each gets 280 dp or more inside the page's margins. */
@Composable
private fun listColumns(): Int {
    val e = LocalEdges.current
    return if (pageWidth() - e.start - e.end - MARGIN * 2 >= 576.dp) 2 else 1
}

private fun LazyListScope.tileItems(tiles: List<Tile>, library: LibraryRows, grid: Boolean, across: Int) {
    val key = { t: Tile -> "${t.kind}:${t.id}" }
    fun saved(t: Tile) = library.saved(t) && t.kind != Kind.Liked
    if (grid) grid(tiles, across, key, gap = 12.dp) { t, m ->
        Box(m) {
            TileCard(t, width = null)
            Row(Modifier.align(Alignment.TopEnd).padding(5.dp), Arrangement.spacedBy(3.dp)) {
                if (saved(t)) Badge(GlassIcons.HeartFill, "Saved")
                if (library.pinned(t)) Badge(GlassIcons.Download, "Downloaded")
            }
        }
    } else if (across > 1) {
        val pairs = tiles.chunked(across)
        itemsIndexed(pairs, { _, pair -> key(pair.first()) }) { r, pair ->
            Row(Modifier.fillMaxWidth().inPage(), Arrangement.spacedBy(16.dp)) {
                pair.forEach { t ->
                    Column(Modifier.weight(1f)) {
                        TileRow(t) { RowMarks(saved(t), library.pinned(t)) }
                        if (r < pairs.lastIndex) Rule(if (LocalCompact.current) 54.dp else 68.dp)
                    }
                }
                repeat(across - pair.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    } else itemsIndexed(tiles, { _, t -> key(t) }) { i, t ->
        TileRow(t, Modifier.inPage()) { RowMarks(saved(t), library.pinned(t)) }
        if (i < tiles.lastIndex) RowRule()
    }
}

@Composable
private fun RowMarks(saved: Boolean, pinned: Boolean) {
    val p = LocalPalette.current
    if (saved) Glyph(GlassIcons.HeartFill, 13.dp, p.accent, Modifier.semantics { contentDescription = "Saved" })
    if (pinned) Glyph(GlassIcons.Downloaded, 15.dp, p.text2, Modifier.semantics { contentDescription = "Downloaded" })
}

@Composable
private fun ColumnScope.ViewOptions(
    sort: LibSort, grid: Boolean, showMixes: Boolean, withMixes: Boolean, withCreator: Boolean,
    close: () -> Unit, onSort: (LibSort) -> Unit, onGrid: (Boolean) -> Unit, onMixes: () -> Unit,
) {
    val p = LocalPalette.current
    @Composable
    fun choice(title: String, on: Boolean, icon: ImageVector? = null, pick: () -> Unit) = GlassMenuItem(
        { Text(title, Modifier.semantics { selected = on }) }, { close(); pick() }, leading = { if (on) Glyph(GlassIcons.Check, 17.dp) }, trailing = icon?.let { { Glyph(it, 19.dp) } },
    )
    Text("Sort by", Modifier.padding(start = 20.dp, top = 8.dp, bottom = 2.dp).semantics { heading() }, style = glassText(13.5f, 500, p.text.copy(0.62f)))
    SORTS.filter { withCreator || it.first != LibSort.Creator }.forEach { (s, title) ->
        val on = if (withCreator) sort == s else (s == LibSort.Default && sort == LibSort.Default || s == LibSort.Alphabetical && sort != LibSort.Default)
        choice(title, on) { onSort(s) }
    }
    MenuRule()
    choice("List", !grid, GlassIcons.List) { onGrid(false) }
    choice("Grid", grid, GlassIcons.Grid) { onGrid(true) }
    if (withMixes) {
        MenuRule()
        choice("Show mixes & radios", showMixes, pick = onMixes)
    }
}

@Composable
private fun RetryBanner(retry: () -> Unit) = LocalPalette.current.let { p ->
    Row(
        Modifier.inPage().padding(top = 8.dp, bottom = 4.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(p.fill).heightIn(min = 52.dp).padding(start = 16.dp, end = 6.dp),
        Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
    ) {
        Glyph(GlassIcons.Offline, 21.dp, p.text2)
        Text("Couldn't load all of your library", Modifier.weight(1f).padding(vertical = 8.dp), style = glassText(14.5f, leading = 1.3f))
        TextButton(retry) { Text("Retry") }
    }
}

/** What a tile of the grid has, on its cover. */
@Composable
private fun Badge(icon: ImageVector, label: String) =
    Box(Modifier.size(22.dp).clip(Capsule).background(Color.Black.copy(0.5f)).semantics { contentDescription = label }, Alignment.Center) { Glyph(icon, 12.dp, Color.White) }

/** Between two rows of tiles, from where their text starts. */
@Composable
private fun RowRule() = Row { Spacer(Modifier.width(LocalEdges.current.start + MARGIN)); Rule(if (LocalCompact.current) 54.dp else 68.dp) }

@Composable
private fun CreateRow(onClick: () -> Unit) {
    val p = LocalPalette.current
    val side = if (LocalCompact.current) 42.dp else 56.dp
    Row(Modifier.inPage().fillMaxWidth().pressable("Create", onTap = onClick).heightIn(min = side + 12.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        Box(Modifier.size(side).clip(RoundedCornerShape(10.dp)).background(p.fill), Alignment.Center) { Glyph(GlassIcons.Add, 22.dp, p.accent) }
        Column(Modifier.weight(1f)) {
            Text("Create playlist", style = glassText(16.5f, color = p.accent), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("Then add songs from any song's menu", style = glassText(13.5f, color = p.text2), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
    RowRule()
}
