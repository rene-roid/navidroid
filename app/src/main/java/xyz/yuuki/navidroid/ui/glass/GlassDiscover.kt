package xyz.yuuki.navidroid.ui.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import xyz.yuuki.navidroid.App
import xyz.yuuki.navidroid.Kind
import xyz.yuuki.navidroid.Playlist
import xyz.yuuki.navidroid.Ranked
import xyz.yuuki.navidroid.Song
import xyz.yuuki.navidroid.Tile
import xyz.yuuki.navidroid.tile
import xyz.yuuki.navidroid.ui.Cover
import xyz.yuuki.navidroid.ui.LocalPlayer
import xyz.yuuki.navidroid.ui.Selection
import xyz.yuuki.navidroid.ui.listened
import xyz.yuuki.navidroid.ui.plays
import xyz.yuuki.navidroid.ui.rememberCoverColor
import xyz.yuuki.navidroid.ui.rememberDiscover
import xyz.yuuki.navidroid.ui.rememberLoad

@Composable
fun GlassDiscover() {
    val d = rememberDiscover()
    val (pulled, pull) = rememberPull(d.busy, d.refresh)
    GlassPage("Discover", refreshing = pulled, onRefresh = pull, trailing = { behind ->
        if (d.busy) Box(Modifier.glass(behind, Capsule).size(44.dp), Alignment.Center) { Spinner(size = 20.dp) }
        else GlassButton(GlassIcons.Refresh, "Refresh", behind, onClick = d.refresh)
    }) {
        d.weekly?.let { item("weekly") { WeeklyHero(it) } }
        if (d.preview.isNotEmpty()) {
            item("preview") { GlassSection("From this week's picks") }
            songs(d.preview, d.play)
        }
        if (d.radios.isNotEmpty()) item("radios") {
            GlassSection("New music radio")
            Carousel(d.radios, Song::id) { RadioCard(it, it == d.starting) { d.start(it) } }
        }
        if (d.first != null && (d.picks.isNotEmpty() || d.picking)) {
            item("picks") { GlassSection("${d.because} ${d.first.title}") }
            songs(d.picks, d.play)
        }
        if (d.waiting) item("waiting") { Waiting() }
        else if (d.failed) item("failed") { Empty("Couldn't load all recommendations", null, GlassIcons.Offline) { TextButton(d.refresh) { Text("Try again") } } }
        else if (d.radios.isEmpty() && d.weekly == null) item("empty") {
            Empty("Nothing to go by yet", "Play or like a song to start discovering music. You can also search outside your library.", GlassIcons.Discover)
        }
    }
}

private fun LazyListScope.songs(list: List<Song>, play: (Song) -> Unit) = itemsIndexed(list, { _, s -> s.id }) { i, s -> SongRow(s, { play(s) }, last = i == list.lastIndex) }

/** A wide card of its cover's colour, with the cover melting into it from the end. */
@Composable
private fun WideCard(cover: String?, height: Dp, modifier: Modifier, corner: @Composable BoxScope.() -> Unit = {}, text: @Composable ColumnScope.() -> Unit) {
    val color = underWhite(rememberCoverColor(cover))
    Box(modifier.clip(RoundedCornerShape(24.dp)).background(color)) {
        Box(Modifier.matchParentSize(), Alignment.CenterEnd) {
            Cover(cover, 600, Modifier.fillMaxHeight().aspectRatio(1f).drawWithContent {
                drawContent()
                drawRect(Brush.horizontalGradient(0f to color, 0.40f to color.copy(0.86f), 1f to color.copy(0.05f)))
            }, RectangleShape)
        }
        Column(Modifier.fillMaxWidth(0.72f).heightIn(min = height).padding(20.dp), Arrangement.spacedBy(3.dp), content = text)
        corner()
    }
}

@Composable
private fun White(text: String, size: Float, weight: Int = 400, alpha: Float = 1f, lines: Int = 1) =
    Text(text, style = glassText(size, weight, Color.White.copy(alpha), 1.15f), maxLines = lines, overflow = TextOverflow.Ellipsis)

/** This week's playlist, at the head of Home and Discover. */
@Composable
internal fun WeeklyHero(playlist: Playlist) {
    val t = playlist.tile()
    val a = rememberAnchor()
    var open by remember { mutableStateOf(false) }
    val card: @Composable () -> Unit = {
        WideCard(playlist.coverArt, 176.dp, Modifier.fillMaxWidth()) {
            White("New this week", 14f, 600, 0.8f)
            White(playlist.name, 28f, 800, lines = 3)
            Spacer(Modifier.weight(1f).heightIn(min = 12.dp))
            White(if (playlist.songCount == 1) "1 song picked for you" else "${playlist.songCount} songs picked for you", 15f, alpha = 0.85f, lines = 2)
        }
    }
    Box(Modifier.padding(top = 14.dp).inPage().anchor(a).lifts(a).opens(t) { open = true }) {
        card()
        Picked(Selection.active && Selection.has(t), RoundedCornerShape(24.dp))
    }
    TileMenu(t, open, { open = false }, a, card)
}

/** Songs from outside the library like [song]. [starting]: they are being fetched. */
@Composable
private fun RadioCard(song: Song, starting: Boolean, start: () -> Unit) = WideCard(
    song.coverArt, 156.dp, Modifier.width(280.dp).pressable("Start radio", onTap = start).semantics(mergeDescendants = true) { if (starting) stateDescription = "Starting" },
    corner = {
        Box(Modifier.align(Alignment.BottomEnd).padding(16.dp).size(44.dp).background(Color.White, CircleShape), Alignment.Center) {
            if (starting) Spinner(color = Color.Black, size = 20.dp) else Glyph(GlassIcons.Radio, 22.dp, Color.Black)
        }
    },
) {
    White(song.title, 22f, 700, lines = 3)
    Spacer(Modifier.weight(1f).heightIn(min = 12.dp))
    White(song.artist, 15f, alpha = 0.85f, lines = 2)
}

// ---- your stats -------------------------------------------------------------------------------

@Composable
fun GlassStats() {
    val player = LocalPlayer.current
    val load = rememberLoad("stats") { App.it.api.stats() }
    val s = load.data
    val across = if (columns(165.dp) >= 4) 4 else 2
    GlassPage("Your stats") {
        if (s == null) return@GlassPage item("wait") {
            if (load.error == null || load.loading) Waiting() else Empty("Couldn't load your stats", load.error, GlassIcons.Offline) { TextButton(load.refresh) { Text("Try again") } }
        }
        if (s.plays == 0) return@GlassPage item("empty") { Empty("Nothing played yet", "Listen to some music and come back.", GlassIcons.Stats) }
        val figures = listOfNotNull(
            Figure("Songs played", "%,d".format(s.plays), GlassIcons.Note), Figure("Time listened", listened(s.minutes), GlassIcons.History),
            s.genre?.let { Figure("Top genre", it, GlassIcons.Equalizer) }, s.decade?.let { Figure("Top decade", "${it}s", GlassIcons.Album) },
        )
        grid(figures, across.coerceAtMost(figures.size), Figure::name, gap = 12.dp, top = 12.dp) { f, m -> FigureCard(f, m) }
        ranking("Top artists", s.artists) { Tile(Kind.Artist, it.id, it.name, plays(it.plays), it.coverArt) }
        ranking("Top albums", s.albums) { Tile(Kind.Album, it.id, it.name, plays(it.plays), it.coverArt) }
        if (s.songs.isNotEmpty()) item("songs") { GlassSection("Top songs") }
        itemsIndexed(s.songs, { _, x -> "song:${x.id}" }) { i, x ->
            Ranks(i + 1) { SongRow(x, { player?.play(s.songs, i, from = "Your top songs") }, Modifier.padding(start = RANK), last = true, note = "${x.artist} • ${plays(x.playCount)}", from = "Your top songs") }
        }
        if (s.discovered.isNotEmpty()) item("discovered") {
            GlassSection("${s.discovered.size} album${if (s.discovered.size == 1) "" else "s"} discovered this year")
            Carousel(s.discovered, { it.id }) { TileCard(it.tile()) }
        }
    }
}

private class Figure(val name: String, val value: String, val icon: ImageVector)

@Composable
private fun FigureCard(f: Figure, modifier: Modifier) = LocalPalette.current.let { p ->
    Column(modifier.clip(RoundedCornerShape(22.dp)).background(p.raised).semantics(mergeDescendants = true) {}.padding(16.dp), Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
            Glyph(f.icon, 17.dp, p.accent)
            Text(f.name, style = glassText(15f, 600, p.accent), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(f.value, style = glassText(34f, 800, leading = 1.1f), autoSize = TextAutoSize.StepBased(17.sp, 34.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

private val RANK = 30.dp

private fun LazyListScope.ranking(title: String, list: List<Ranked>, tile: (Ranked) -> Tile) {
    if (list.isNotEmpty()) item(title) { GlassSection(title) }
    itemsIndexed(list, { _, x -> "$title:${x.id}" }) { i, x -> Ranks(i + 1) { TileRow(tile(x), Modifier.inPage(start = MARGIN + RANK)) } }
}

/** A row with its place before it. Not read out: the rows come in order. */
@Composable
private fun Ranks(place: Int, row: @Composable () -> Unit) = Box(contentAlignment = Alignment.CenterStart) {
    row()
    Text("$place", Modifier.inPage().width(RANK - 8.dp).clearAndSetSemantics {}, style = glassText(17f, 700, LocalPalette.current.text2), textAlign = TextAlign.Center, maxLines = 1)
}
