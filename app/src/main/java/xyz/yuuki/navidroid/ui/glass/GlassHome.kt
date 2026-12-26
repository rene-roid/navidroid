package xyz.yuuki.navidroid.ui.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kyant.backdrop.Backdrop
import xyz.yuuki.navidroid.App
import xyz.yuuki.navidroid.Kind
import xyz.yuuki.navidroid.Tile
import xyz.yuuki.navidroid.ui.Avatar
import xyz.yuuki.navidroid.ui.Cover
import xyz.yuuki.navidroid.ui.Hidden
import xyz.yuuki.navidroid.ui.HomeState
import xyz.yuuki.navidroid.ui.LikedCover
import xyz.yuuki.navidroid.ui.LocalCompact
import xyz.yuuki.navidroid.ui.LocalNav
import xyz.yuuki.navidroid.ui.MixCover
import xyz.yuuki.navidroid.ui.Route
import xyz.yuuki.navidroid.ui.Selection
import xyz.yuuki.navidroid.ui.homeAsItWas
import xyz.yuuki.navidroid.ui.isWide
import xyz.yuuki.navidroid.ui.keyOf
import xyz.yuuki.navidroid.ui.rememberCoverColor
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
                Carousel(s.tiles, { s.keyOf(it) }) { t ->
                    when {
                        s.key == "quick" -> Featured(t)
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

/** A tall card whose cover melts into its own colour, where the text goes. */
@Composable
private fun Featured(t: Tile) {
    val a = rememberAnchor()
    var open by remember { mutableStateOf(false) }
    val mix = t.mix
    val liked = t.kind == Kind.Liked
    val cover = rememberCoverColor(t.coverArt.takeIf { mix == null && !liked })
    // Liked Songs' is the one its cover starts with.
    val color = if (mix != null) underWhite(Color(mix.color)) else if (liked) Color(0xFF450AF5) else underWhite(cover)
    // On its side a phone has no room for the whole of it.
    val side = if (LocalConfiguration.current.screenHeightDp < 480) 180.dp else 250.dp
    val shape = RoundedCornerShape(16.dp)
    val card: @Composable () -> Unit = {
        Box(Modifier.fillMaxSize().clip(shape).background(color)) {
            val art = Modifier.fillMaxWidth().aspectRatio(1f)
            if (mix != null) MixCover(mix, t.coverArt, art, 600, bare = true) else if (liked) LikedCover(art) else Cover(t.coverArt, 600, art, RectangleShape)
            // Tied to the text and not to the card, so that large letters don't climb over the picture.
            Column(
                Modifier.align(Alignment.BottomStart).fillMaxWidth().background(Brush.verticalGradient(0f to color.copy(0f), 0.46f to color)).heightIn(min = side * 0.67f).padding(16.dp).padding(top = side * 0.24f),
                Arrangement.Bottom,
            ) {
                Text(t.title, style = glassText(19f, 700, Color.White), maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (t.subtitle.isNotBlank()) Text(t.subtitle, Modifier.padding(top = 1.dp), style = glassText(14f, color = Color.White.copy(0.78f)), maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
    Column(Modifier.width(side).opens(t) { open = true }) {
        Text(if (liked) "Your likes" else if (mix != null) "Made for you" else "Recently played", Modifier.padding(bottom = 7.dp), style = glassText(13.5f, 500, LocalPalette.current.text2), maxLines = 1)
        Box(Modifier.fillMaxWidth().height(side * 1.33f).anchor(a).lifts(a)) {
            card()
            Picked(Selection.active && Selection.has(t), shape)
        }
    }
    TileMenu(t, open, { open = false }, a, card)
}
