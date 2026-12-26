package xyz.yuuki.navidroid.ui.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kyant.backdrop.Backdrop
import xyz.yuuki.navidroid.App
import xyz.yuuki.navidroid.Tile
import xyz.yuuki.navidroid.ui.Avatar
import xyz.yuuki.navidroid.ui.Hidden
import xyz.yuuki.navidroid.ui.HomeState
import xyz.yuuki.navidroid.ui.LocalCompact
import xyz.yuuki.navidroid.ui.LocalNav
import xyz.yuuki.navidroid.ui.Route
import xyz.yuuki.navidroid.ui.Selection
import xyz.yuuki.navidroid.ui.TileCover
import xyz.yuuki.navidroid.ui.homeAsItWas
import xyz.yuuki.navidroid.ui.isWide
import xyz.yuuki.navidroid.ui.keyOf
import xyz.yuuki.navidroid.ui.rememberHome
import xyz.yuuki.navidroid.ui.rememberKept

@Composable
fun GlassHome() {
    val nav = LocalNav.current
    val h = rememberHome()
    val data = h.home.data
    val offline = !h.online || data == null && h.home.error != null
    val pins by App.it.offline.pins.collectAsStateWithLifecycle()
    val kept = if (offline) rememberKept(pins).map { it.tile } else emptyList()
    val across = tileColumns()
    val compact = LocalCompact.current
    val (pulled, pull) = rememberPull(h.home.loading, h.refresh)
    GlassPage(data?.greeting ?: "Hello", refreshing = pulled, onRefresh = pull, trailing = { HomeButtons(it, home = true) }) {
        if (offline) {
            item("offline") {
                if (data != null || kept.isNotEmpty() || h.home.loading) OfflineNote(h)
                else Empty("Can't reach your server", "What you download can be played without it, and will show up here.", GlassIcons.Offline) { TextButton(h.refresh) { Text("Try again") } }
            }
            if (kept.isNotEmpty()) item("kept") { GlassSection("On this phone", { nav.go(Route.Downloads) }) }
            grid(kept, across, { "${it.kind}:${it.id}" }, top = 4.dp) { t, m -> TileCard(t, m.padding(bottom = 10.dp), null) }
        }
        h.weekly?.let { item("weekly") { WeeklyHero(it) } }
        h.sections.forEach { s ->
            item(s.key) {
                GlassSection(s.title, if (s.key in h.pages) ({ nav.go(Route.More(s.key)) }) else null)
                if (s.key == "quick") QuickGrid(s.tiles)
                else Carousel(s.tiles, { s.keyOf(it) }) { t ->
                    when {
                        // Who listens and where is what matters here, and it takes a line.
                        s.key == "listening" -> TileRow(t, Modifier.width(300.dp))
                        s.key == "made-for-you" && !compact -> TileCard(t, width = 220.dp)
                        else -> TileCard(t)
                    }
                }
            }
        }
        if (data == null && h.home.loading) item("loading") { Waiting() }
        else if (data != null && h.sections.isEmpty() && h.weekly == null && !offline) item("empty") {
            Empty("Nothing on Home", "Every section is hidden or has nothing yet. Settings > Appearance chooses them.", GlassIcons.Hide)
        }
    }
}

/** The covers of one of Home's sections, all of them. */
@Composable
fun GlassMore(key: String) {
    val load = homeAsItWas()
    val section = load.data?.sections?.firstOrNull { it.key == key }
    val across = tileColumns()
    GlassPage(section?.title.orEmpty()) {
        if (load.data == null) item("wait") {
            if (load.error == null || load.loading) Waiting()
            else Empty("Couldn't load this", load.error, GlassIcons.Offline) { TextButton(load.refresh) { Text("Try again") } }
        }
        grid(section?.tiles.orEmpty().filter(Hidden::shows), across, { "${it.kind}:${it.id}" }) { t, m -> TileCard(t, m, null) }
    }
}

@Composable
private fun tileColumns() = columns(if (LocalCompact.current) 120.dp else 158.dp)

/** Whether a pull is still being answered, and what a pull does. A page that comes back also loads again, but quietly: only a pull makes room for the spinner. */
@Composable
internal fun rememberPull(loading: Boolean, refresh: () -> Unit): Pair<Boolean, () -> Unit> {
    var pulled by remember { mutableStateOf(false) }
    LaunchedEffect(loading) { if (!loading) pulled = false }
    return pulled to { pulled = true; refresh() }
}

/** The avatar, which opens Settings; at [home] with the pages that have no tab: Discover, and Downloads where the sidebar doesn't have them. */
@Composable
internal fun HomeButtons(behind: Backdrop, home: Boolean = false) {
    val nav = LocalNav.current
    BarButtons(behind) {
        if (home && hasDiscover.value) BarButton(GlassIcons.Discover, "Discover") { nav.go(Route.Discover) }
        if (home && !isWide()) BarButton(GlassIcons.Download, "Downloads") { nav.go(Route.Downloads) }
        val settings = { nav.go(Route.Settings); Unit }
        Box(Modifier.size(if (home) 42.dp else 36.dp, 44.dp).tap("Settings", mark = HeldDisc, onClick = settings), Alignment.Center) {
            CompositionLocalProvider(LocalContentColor provides Color.White) { Box(Modifier.clearAndSetSemantics {}) { Avatar(30.dp, settings) } }
        }
    }
}

@Composable
private fun OfflineNote(h: HomeState) = LocalPalette.current.let { p ->
    Row(
        Modifier.inPage().padding(top = 14.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(p.fill).heightIn(min = 56.dp).padding(start = 16.dp, end = 6.dp),
        Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
    ) {
        Glyph(GlassIcons.Offline, 22.dp, p.text2)
        Text("Can't reach your server. Your downloads still work.", Modifier.weight(1f).padding(vertical = 10.dp), style = glassText(14.5f, color = p.text, leading = 1.3f))
        if (h.home.loading) Spinner(Modifier.padding(horizontal = 16.dp), size = 20.dp) else TextButton(h.refresh) { Text("Try again") }
    }
}

// ---- top picks --------------------------------------------------------------------------------

/** What [TileCard] does when tapped and held, for a card drawn another way. */
@Composable
internal fun Modifier.opens(t: Tile, menu: () -> Unit): Modifier {
    val nav = LocalNav.current
    val picking = Selection.active
    return pressable(if (picking) "Select" else "Open", { if (picking) Selection.toggle(t) else menu() }) { if (picking) Selection.toggle(t) else nav.open(t) }
        .semantics(mergeDescendants = true) { if (picking) selected = Selection.has(t) }
}

/** Compact two-across grid in portrait, widening to as many columns as fit in landscape. */
@Composable
private fun QuickGrid(tiles: List<Tile>) {
    val e = LocalEdges.current
    val cols = ((pageWidth() - e.start - e.end - MARGIN * 2) / 180.dp).toInt().coerceAtLeast(2)
    Column(Modifier.inPage().fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
        tiles.chunked(cols).forEach { row ->
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                row.forEach { t -> QuickCard(t, Modifier.weight(1f)) }
                repeat(cols - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun QuickCard(t: Tile, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    val a = rememberAnchor()
    var open by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(10.dp)
    val h = 56.dp * LocalDensity.current.fontScale.coerceIn(1f, 1.2f)
    val card: @Composable () -> Unit = {
        Row(Modifier.fillMaxSize().clip(shape).background(p.raised), verticalAlignment = Alignment.CenterVertically) {
            TileCover(t.kind, t.id, t.coverArt, t.mix, Modifier.size(h), 120)
            Text(t.title, Modifier.weight(1f).padding(horizontal = 10.dp), style = glassText(13.5f, 600, leading = 1.2f), maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
    Box(modifier.height(h).opens(t) { open = true }.anchor(a).lifts(a)) {
        card()
        Picked(Selection.active && Selection.has(t), shape)
    }
    TileMenu(t, open, { open = false }, a, card)
}
