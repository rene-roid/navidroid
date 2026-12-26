package xyz.yuuki.navidroid.ui.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.media3.exoplayer.offline.Download
import coil3.compose.AsyncImage
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import xyz.yuuki.navidroid.App
import xyz.yuuki.navidroid.ArtistPage
import xyz.yuuki.navidroid.Collection
import xyz.yuuki.navidroid.Kind
import xyz.yuuki.navidroid.Song
import xyz.yuuki.navidroid.artistMixTile
import xyz.yuuki.navidroid.displayDescription
import xyz.yuuki.navidroid.shuffledRadio
import xyz.yuuki.navidroid.tile
import xyz.yuuki.navidroid.ui.AddToPlaylist
import xyz.yuuki.navidroid.ui.ArtistHeader
import xyz.yuuki.navidroid.ui.Cover
import xyz.yuuki.navidroid.ui.GenreHeader
import xyz.yuuki.navidroid.ui.Hidden
import xyz.yuuki.navidroid.ui.LikedCover
import xyz.yuuki.navidroid.ui.Likes
import xyz.yuuki.navidroid.ui.LocalNav
import xyz.yuuki.navidroid.ui.LocalPlayer
import xyz.yuuki.navidroid.ui.MixFlow
import xyz.yuuki.navidroid.ui.OnAccent
import xyz.yuuki.navidroid.ui.Pinned
import xyz.yuuki.navidroid.ui.PlaylistEdit
import xyz.yuuki.navidroid.ui.PlaylistWall
import xyz.yuuki.navidroid.ui.Route
import xyz.yuuki.navidroid.ui.Selection
import xyz.yuuki.navidroid.ui.TileCover
import xyz.yuuki.navidroid.ui.albumCovers
import xyz.yuuki.navidroid.ui.artistColor
import xyz.yuuki.navidroid.ui.collabs
import xyz.yuuki.navidroid.ui.collectionColor
import xyz.yuuki.navidroid.ui.count
import xyz.yuuki.navidroid.ui.coverPalette
import xyz.yuuki.navidroid.ui.coverRequest
import xyz.yuuki.navidroid.ui.fadesAtTop
import xyz.yuuki.navidroid.ui.formatLength
import xyz.yuuki.navidroid.ui.genreHand
import xyz.yuuki.navidroid.ui.isTablet
import xyz.yuuki.navidroid.ui.moves
import xyz.yuuki.navidroid.ui.pinnedOf
import xyz.yuuki.navidroid.ui.playlistSaver
import xyz.yuuki.navidroid.ui.release
import xyz.yuuki.navidroid.ui.rememberCoverColor
import xyz.yuuki.navidroid.ui.rememberLoad
import xyz.yuuki.navidroid.ui.shareLink
import xyz.yuuki.navidroid.ui.toast

private val api get() = App.it.api

/** Wider than tall, where a cover across the page would leave no room for songs: it goes beside the title. */
@Composable
private fun isLandscape() = LocalConfiguration.current.run { screenWidthDp > maxOf(screenHeightDp, 560) }

/** Positions where each disc of an album starts; empty for a single one. The server sends them in order without saying the disc, so it's where track numbers go back. */
internal fun discStarts(songs: List<Song>): List<Int> =
    songs.indices.filter { it > 0 && songs[it].track in 1 until songs[it - 1].track }.let { if (it.isEmpty()) it else listOf(0) + it }

// ---- pages with the colour of their cover -----------------------------------------------------

private val OnColour = Palette(true, Color.White)

/** A page tinted by [color], with [art] from edge to edge at the top, stretching when pulled; [head] goes over its lower part. */
@Composable
private fun ColourPage(
    title: String, color: Color, state: LazyListState = rememberLazyListState(), trailing: (@Composable (Backdrop) -> Unit)? = null,
    art: (@Composable (Modifier) -> Unit)?, head: @Composable () -> Unit, content: LazyListScope.() -> Unit,
) {
    val edges = LocalEdges.current
    val page = LocalPage.current
    val density = LocalDensity.current.density
    val here = rememberLayerBackdrop()
    val bounce = remember { IosBounce() }
    val config = LocalConfiguration.current
    // As tall as the screen lets it be with the first songs still in sight.
    val height = minOf(config.screenWidthDp.dp * 1.29f, config.screenHeightDp.dp * 0.62f).coerceAtLeast(320.dp)
    SideEffect {
        page.title = title
        page.under = { under(state, density, height.value * 0.58f, height.value * 0.64f) }
        page.trailing = trailing
        page.toTop = { state.animateScrollToItem(0) }
    }
    val accent = LocalPalette.current.accent
    // White where the accent wouldn't stand out, as iOS has all its text on covers' colours.
    WithDark(remember(accent, color) { OnColour.copy(accent = readable(accent, true, OVER_COLOUR).takeIf { contrast(it, color) >= 3f } ?: Color.White) }) {
        Box(Modifier.fillMaxSize().background(color)) {
            LazyColumn(Modifier.fillMaxSize().layerBackdrop(here).background(color), state, PaddingValues(bottom = edges.bottom), flingBehavior = IosFling, overscrollEffect = bounce) {
                item("head") {
                    if (art == null) Box(Modifier.fillMaxWidth().padding(top = edges.top + 52.dp)) { head() }
                    else Box(Modifier.fillMaxWidth().heightIn(min = height)) {
                        Box(Modifier.matchParentSize().graphicsLayer {
                            val s = 1f + bounce.offset.y.coerceAtLeast(0f) / size.height
                            scaleX = s; scaleY = s; transformOrigin = TransformOrigin(0.5f, 1f)
                            translationY = if (state.firstVisibleItemIndex == 0) state.firstVisibleItemScrollOffset * 0.28f else 0f
                        }) {
                            art(Modifier.fillMaxWidth().height(minOf(config.screenWidthDp.dp, height)))
                            Box(Modifier.fillMaxSize().drawWithCache {
                                val b = Brush.verticalGradient(0f to Color.Black.copy(0.30f), 0.2f to Color.Transparent, 0.44f to color.copy(0f), 0.60f to color.copy(0.55f), 0.76f to color)
                                onDrawBehind { drawRect(b) }
                            })
                        }
                        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Brush.verticalGradient(listOf(color.copy(0f), color.copy(0.75f)), endY = 90f * density)).padding(top = 90.dp)) { head() }
                    }
                }
                content()
            }
            Box(Modifier.fillMaxWidth().height(edges.top + 70.dp).softEdge(here, color, edges.top + 44.dp) { under(state, density, height.value * 0.48f, height.value * 0.60f) })
        }
    }
}

@Composable
private fun WithDark(p: Palette, content: @Composable () -> Unit) = xyz.yuuki.navidroid.ui.WithPalette(p, content)

// ---- head -------------------------------------------------------------------------------------

/** Title, who made it, facts, buttons and a longer note, over the art or beside [cover]. */
@Composable
private fun Head(title: String, facts: String, by: String? = null, onBy: (() -> Unit)? = null, note: String? = null, name: Boolean = false, cover: (@Composable (Modifier) -> Unit)?, buttons: @Composable RowScope.() -> Unit) {
    val align = if (cover == null) TextAlign.Center else TextAlign.Start
    @Composable
    fun words() {
        Text(
            title, Modifier.semantics { heading() }, textAlign = align, maxLines = 3, overflow = TextOverflow.Ellipsis,
            style = (if (name) glassText(38f, 800, leading = 1.08f) else glassText(27f, 700, leading = 1.15f)).copy(hyphens = Hyphens.Auto, lineBreak = LineBreak.Heading),
        )
        if (by != null) Text(by, if (onBy != null) Modifier.tap("Go to $by", onClick = onBy) else Modifier, Color.White.copy(0.92f), textAlign = align, maxLines = 2, overflow = TextOverflow.Ellipsis, style = glassText(20f, 500))
        Text(facts, Modifier.padding(top = 3.dp), Color.White.copy(0.7f), textAlign = align, style = glassText(13f, 500))
    }
    @Composable
    fun note(lines: Int) { if (note != null) Text(note, Modifier.fillMaxWidth().padding(top = 14.dp), Color.White.copy(0.85f), maxLines = lines, overflow = TextOverflow.Ellipsis, style = glassText(15f, leading = 1.3f)) }
    if (cover == null) Column(Modifier.fillMaxWidth().inPage().padding(bottom = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        words()
        Row(Modifier.padding(top = 16.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically, buttons)
        note(3)
    } else Row(Modifier.fillMaxWidth().inPage().padding(top = 4.dp, bottom = 14.dp), Arrangement.spacedBy(20.dp), Alignment.CenterVertically) {
        cover(Modifier.size(if (isTablet()) 220.dp else 128.dp))
        Column(Modifier.weight(1f)) {
            words()
            note(2)
            Row(Modifier.padding(top = 12.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically, buttons)
        }
    }
}

@Composable
private fun RoundButton(icon: ImageVector, label: String, onClick: () -> Unit) = FilledButton(icon, null, label, Color.White.copy(0.18f), Color.White, Modifier.width(48.dp), 48.dp, onClick)

/** Shuffle and Play, white with the page's [color] in it. */
@Composable
private fun RowScope.PlayButtons(color: Color, playing: Boolean, onShuffle: () -> Unit, onPlay: () -> Unit) {
    RoundButton(GlassIcons.Shuffle, "Shuffle", onShuffle)
    (if (playing) "Pause" else "Play").let { FilledButton(if (playing) GlassIcons.Pause else GlassIcons.Play, it, it, Color.White, color, Modifier.weight(1f, fill = false).width(164.dp), 48.dp, onPlay) }
}

@Composable
private fun HeartRound(on: Boolean, onClick: () -> Unit) = RoundButton(if (on) GlassIcons.HeartFill else GlassIcons.Heart, if (on) "Remove from Your Library" else "Save to Your Library", onClick)

/** Keeps a collection on the phone, with a ring that fills as its songs come in. */
@Composable
private fun PinButton(pin: Pinned, modifier: Modifier) {
    val coming = pin.on && pin.done < pin.total
    Box(
        modifier.tap(if (pin.on) "Remove download" else "Download", mark = HeldDisc) { pin.toggle() }.semantics { if (coming) stateDescription = "${pin.done} of ${pin.total} songs" }.drawBehind {
            if (!coming) return@drawBehind
            val s = Size(30.dp.toPx(), 30.dp.toPx())
            val at = Offset((size.width - s.width) / 2, (size.height - s.height) / 2)
            val line = Stroke(2.dp.toPx(), cap = StrokeCap.Round)
            drawArc(Color.White.copy(0.25f), 0f, 360f, false, at, s, style = line)
            drawArc(Color.White, -90f, 360f * pin.done / pin.total, false, at, s, style = line)
        }, Alignment.Center,
    ) { Glyph(if (pin.on && !coming) GlassIcons.Downloaded else GlassIcons.Download, if (coming) 14.dp else 20.dp, Color.White) }
}

/** A cover as wide as the page, a little darker at the top: the clock is white over any of them. The small one of the list it was opened from stands in until it's here. */
@Composable
private fun WideCover(id: String?, modifier: Modifier) {
    val ctx = LocalContext.current
    AsyncImage(remember(id) { id?.let { coverRequest(ctx, it, 1000).placeholderMemoryCacheKey("$it@300").build() } }, null, modifier.drawWithCache {
        val veil = Brush.verticalGradient(listOf(Color.Black.copy(0.38f), Color.Transparent), endY = 110.dp.toPx())
        onDrawWithContent { drawContent(); drawRect(veil) }
    }, contentScale = ContentScale.Crop)
}

/** The top of a collection's page: its cover, or something livelier where there's none or it says little. */
@Composable
private fun CollectionArt(kind: Kind, c: Collection, color: Color, modifier: Modifier) {
    val covers = remember(c) { albumCovers(c.songs) }
    when {
        c.mix != null -> MixFlow(c.mix, c.coverArt, covers, modifier)
        kind == Kind.Genre || kind == Kind.Decade -> GenreHeader(c.title, remember(c) { genreHand(c) }, modifier)
        kind == Kind.Liked -> Box(modifier) {
            PlaylistWall(covers, Modifier.fillMaxSize())
            Box(Modifier.fillMaxSize().background(color.copy(0.5f)))
            LikedCover(Modifier.align(BiasAlignment(0f, -0.05f)).size(150.dp).shadow(24.dp, RoundedCornerShape(10.dp)))
        }
        c.coverArt == null -> PlaylistWall(covers, modifier)
        else -> WideCover(c.coverArt, modifier)
    }
}

/** What a page shows until it has something, or why it never will. */
@Composable
private fun Pending(error: String?, retry: () -> Unit) =
    if (error == null) Waiting() else Empty("Couldn't load this", error, GlassIcons.Offline) { FilledButton(GlassIcons.Refresh, "Try again", "Try again", Color.White.copy(0.18f), Color.White, onClick = retry) }

@Composable
private fun MenuRow(text: String, icon: ImageVector, danger: Boolean = false, onClick: () -> Unit) = GlassMenuItem({ Text(text) }, onClick, danger = danger, leading = { Glyph(icon, 20.dp, if (danger) LocalPalette.current.danger else LocalPalette.current.text) })

// ---- album, playlist, mix, genre, decade, liked songs -----------------------------------------

@Composable
fun GlassCollection(kind: Kind, id: String) {
    val nav = LocalNav.current
    val player = LocalPlayer.current
    val load = rememberLoad("c:$kind:$id") { api.collection(kind, id) }
    val c = load.data
    val playing = player?.isPlaying == true && player.from == c?.title
    val color = underWhite(collectionColor(kind, id, c, playing))
    val front = LocalFront.current
    DisposableEffect(c, front) {
        if (front) Selection.pool = c?.songs.orEmpty()
        onDispose { if (front) Selection.pool = emptyList() }
    }
    val edit = remember(id) { PlaylistEdit() }
    var adding by remember { mutableStateOf(false) }
    val beside = isLandscape()

    ColourPage(
        c?.title.orEmpty(), color, trailing = c?.let { { behind -> CollectionBar(behind, it, edit) { adding = true } } },
        art = if (c == null || beside) null else { m -> CollectionArt(kind, c, color, m) },
        head = {
            if (c != null) Head(
                c.title, by = c.by, onBy = c.artistId?.let { { nav.go(Route.Open(Kind.Artist, it)) } }, note = c.displayDescription,
                facts = listOfNotNull(
                    if (c.mix != null) "Made For You" else if (kind == Kind.Album) c.songs.firstNotNullOfOrNull { it.genre } ?: "Album" else if (kind == Kind.Playlist) "Playlist" else null,
                    c.year.takeIf { it > 0 }?.toString(), length(c).takeIf { kind != Kind.Album && c.songs.isNotEmpty() },
                ).joinToString(" · "),
                cover = if (beside) { m -> TileCover(kind, id, c.coverArt, c.mix, m, 600) } else null,
            ) {
                if (c.songs.isNotEmpty()) PlayButtons(color, playing, { player?.play(c.songs, shuffled = true, from = c.title) }) { if (playing) player.toggle() else player?.play(c.songs, from = c.title) }
                when {
                    kind == Kind.Album -> HeartRound(Likes.isLiked(c.id, c.starred)) { Likes.toggle(c.id, c.starred, "albumId") }
                    kind == Kind.Playlist -> HeartRound(c.id in Likes.playlists) { Likes.togglePlaylist(c.id) }
                    kind == Kind.Genre || kind == Kind.Decade -> if (c.songs.isNotEmpty()) RoundButton(GlassIcons.Radio, "Radio") { player?.play(shuffledRadio(c.songs, App.it.prefs.radioFresh), from = "${c.title} Radio") }
                    c.mix != null && c.by != null -> HeartRound(Likes.hasMix(kind, id)) { Likes.toggleMix(artistMixTile(kind, id, c.by, c.coverArt)) }
                    else -> pinnedOf(c)?.let { PinButton(it, Modifier.size(48.dp).clip(CircleShape).background(Color.White.copy(0.18f))) }
                }
            }
        },
    ) {
        if (c == null) return@ColourPage item("loading") { Pending(load.error.takeUnless { load.loading }, load.refresh) }
        if (c.songs.isEmpty()) item("empty") { Empty("No songs", icon = GlassIcons.Note) } else item("line") { Box(Modifier.inPage(end = 0.dp)) { Rule() } }
        val discs = if (kind == Kind.Album) discStarts(c.songs) else emptyList()
        itemsIndexed(c.songs, key = { i, s -> "$i:${s.id}" }) { i, s ->
            if (i in discs) Text("Disc ${discs.indexOf(i) + 1}", Modifier.inPage().padding(top = 18.dp, bottom = 6.dp).semantics { heading() }, Color.White.copy(0.75f), style = glassText(15f, 600))
            SongRow(
                s, { player?.play(c.songs, i, from = c.title) }, number = if (kind == Kind.Album) s.track.takeIf { it > 0 } ?: (i + 1) else null, last = i == c.songs.lastIndex || i + 1 in discs, from = c.title,
                note = "".takeIf { kind == Kind.Album && s.artist == c.by }, // it's in the head already
            )
        }
        if (kind == Kind.Album) {
            if (c.songs.isNotEmpty()) item("length") { Text(length(c), Modifier.inPage().padding(vertical = 14.dp), Color.White.copy(0.65f), style = glassText(13f)) }
            if (c.artistId != null) item("more") { MoreBy(c.artistId, c.by.orEmpty(), id) }
        }
    }
    if (c != null && c.editableBy(App.it.prefs.username)) {
        val save = playlistSaver(edit, c)
        if (edit.on) EditSheet(edit, save)
    }
    if (adding && c != null) AddToPlaylist(c.songs) { adding = false }
}

private fun length(c: Collection) = "${count(c.songs.size, "song")}, ${formatLength(c.duration)}"

/** Their other releases, asked for once the end of the album is in sight. */
@Composable
private fun MoreBy(artist: String, name: String, except: String) {
    val nav = LocalNav.current
    val albums = rememberLoad("albums:$artist") { api.artistAlbums(artist) }.data.orEmpty().filter { it.id != except }.sortedByDescending { it.year }
    if (albums.isEmpty()) return
    Column {
        GlassSection("More by $name", { nav.go(Route.Open(Kind.Artist, artist)) })
        Carousel(albums, { it.id }) { TileCard(it.release()) }
    }
}

/** Download and menu, at the end of the bar. */
@Composable
private fun CollectionBar(behind: Backdrop, c: Collection, edit: PlaylistEdit, onAdd: () -> Unit) {
    val nav = LocalNav.current
    val player = LocalPlayer.current
    val scope = rememberCoroutineScope()
    // Liked songs, with no heart of their own, have it beside Play.
    val pin = if (c.kind == Kind.Liked) null else pinnedOf(c)
    GlassMenuButton(behind, beside = pin?.let { { PinButton(it, Modifier.padding(start = 4.dp).size(42.dp, 44.dp)) } }) { close ->
        MenuShortcuts {
            MenuShortcut("Play next", GlassIcons.PlayNext) { close(); player?.playNext(c.songs); toast("Playing next") }
            MenuShortcut("Queue", GlassIcons.PlayLast) { close(); player?.enqueue(c.songs); toast("Added to queue") }
            if (c.kind == Kind.Album || c.kind == Kind.Playlist) MenuShortcut("Share", GlassIcons.Share) { close(); shareLink(scope, c.id, c.title, false) }
        }
        MenuRow("Add to playlist", GlassIcons.AddToPlaylist) { close(); onAdd() }
        if (c.artistId != null) MenuRow("Go to artist", GlassIcons.Artist) { close(); nav.go(Route.Open(Kind.Artist, c.artistId)) }
        if (c.kind == Kind.Album || c.kind == Kind.Playlist) MenuRow("Copy link", GlassIcons.Copy) { close(); shareLink(scope, c.id, c.title, true) }
        if (c.kind == Kind.Playlist) {
            val hidden = c.id in Hidden.playlists
            MenuRow(if (hidden) "Show in the library" else "Hide", if (hidden) GlassIcons.Show else GlassIcons.Hide) { close(); Hidden.set(listOf(c.id), !hidden); if (!hidden) toast("Hidden. Settings > Library brings it back") }
        }
        if (c.editableBy(App.it.prefs.username)) {
            MenuRule()
            MenuRow("Edit", GlassIcons.Edit) { close(); Selection.clear(); edit.start(c) }
            MenuRow("Delete", GlassIcons.Trash, danger = true) { close(); edit.asking = true }
        }
    }
}

// ---- editing a playlist -----------------------------------------------------------------------

/** Name, description, who can see it, and its songs to take out or move, in a sheet that asks before it throws changes away. */
@Composable
private fun EditSheet(e: PlaylistEdit, save: () -> Unit) {
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var leaving by remember { mutableStateOf(false) }
    fun leave() { if (!e.busy) if (e.changed) leaving = true else e.on = false }
    // Held still at an end of the list, it keeps scrolling.
    LaunchedEffect(e.dragKey) { while (e.dragKey != null) { delay(24); e.drag(list, scope, 0f) } }
    GlassSheet(::leave) {
        val p = LocalPalette.current
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            GlassButton(GlassIcons.Close, "Cancel", behindControls(), onClick = ::leave)
            Text("Edit playlist", Modifier.weight(1f).semantics { heading() }, textAlign = TextAlign.Center, style = glassText(17f, 600))
            val ok = e.name.isNotBlank()
            if (e.busy) Box(Modifier.size(44.dp), Alignment.Center) { Spinner() }
            else GlassButton(GlassIcons.Check, "Save", behindControls(), Modifier.alpha(if (ok) 1f else 0.4f).semantics { if (!ok) disabled() }, color = OnAccent, tone = p.accent, onClick = save)
        }
        LazyColumn(Modifier.weight(1f, fill = false).padding(top = 8.dp).fillMaxWidth().fadesAtTop(list), list, PaddingValues(bottom = 16.dp)) {
            item("form") {
                Column(Modifier.padding(16.dp, 6.dp), Arrangement.spacedBy(10.dp)) {
                    val sentences = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
                    OutlinedTextField(e.name, { e.name = it }, Modifier.fillMaxWidth(), placeholder = { Text("Name") }, isError = e.name.isBlank(), singleLine = true, keyboardOptions = sentences)
                    OutlinedTextField(e.comment, { e.comment = it }, Modifier.fillMaxWidth(), placeholder = { Text("Description") }, maxLines = 4, keyboardOptions = sentences)
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(p.fill).padding(16.dp, 12.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Public", style = glassText(17f))
                            Text("Anyone on this server can play it", style = glassText(13.5f, color = p.text2))
                        }
                        GlassSwitch(e.isPublic, { e.isPublic = it }, label = "Public")
                    }
                }
            }
            itemsIndexed(e.rows, key = { _, r -> "r${r.first}" }) { at, (n, s) ->
                val key = "r$n"
                val held = e.dragKey == key
                Row(
                    (if (held) Modifier.zIndex(1f).graphicsLayer { translationY = e.dragDy }.padding(horizontal = 8.dp).shadow(12.dp, RoundedCornerShape(16.dp)).background(p.raised) else Modifier.animateItem().padding(horizontal = 8.dp)).fillMaxWidth().heightIn(min = 60.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(44.dp).tap("Remove ${s.title}", mark = HeldDisc) { e.rows.removeAll { it.first == n } }, Alignment.Center) {
                        Box(Modifier.size(22.dp).clip(CircleShape).background(p.danger), Alignment.Center) { Box(Modifier.size(11.dp, 2.dp).background(Color.White, Capsule)) }
                    }
                    Cover(s.coverArt, 120, Modifier.size(46.dp), RoundedCornerShape(7.dp))
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text(s.title, style = glassText(16f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(s.artist, style = glassText(13.5f, color = p.text2), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Box(
                        Modifier.size(48.dp).pointerInput(key) {
                            detectVerticalDragGestures({ e.hold(key) }, { e.hold(null) }, { e.hold(null) }) { change, dy -> change.consume(); e.drag(list, scope, dy) }
                        }.moves(at, e.rows.size) { e.rows.add(it, e.rows.removeAt(at)) }.semantics { contentDescription = "Move ${s.title}" }, Alignment.Center,
                    ) { Glyph(GlassIcons.Drag, 20.dp, p.text2) }
                }
            }
        }
    }
    if (leaving) AlertDialog(
        { leaving = false }, title = { Text("Discard changes?") }, text = { Text("The playlist stays as it was.") },
        confirmButton = { TextButton({ e.on = false }) { Text("Discard", color = LocalPalette.current.danger) } }, dismissButton = { TextButton({ leaving = false }) { Text("Keep editing") } },
    )
}

// ---- artist -----------------------------------------------------------------------------------

private val photos = HashMap<String, Boolean>()

/** Whether the server has a photo of an artist. Without one it sends a star on pale grey all the same, told apart by having no colour and nothing dark. Null until it's known. */
@Composable
private fun hasPhoto(cover: String?): Boolean? {
    val ctx = LocalContext.current
    return produceState(photos[cover], cover) {
        if (cover != null) value = photos[cover] ?: (coverPalette(ctx, cover)?.let { p -> p.swatches.any { it.hsl[1] > 0.1f || it.hsl[2] < 0.8f }.also { photos[cover] = it } } ?: false)
    }.value
}

@Composable
fun GlassArtist(id: String) {
    val player = LocalPlayer.current
    val scope = rememberCoroutineScope()
    val load = rememberLoad("artist:$id") { api.artist(id) }
    val a = load.data
    val similar = rememberLoad("similar:$id") { api.similarArtists(id) }.data.orEmpty()
    val collabs = remember(a) { a?.collabs().orEmpty() }
    var allTop by rememberSaveable { mutableStateOf(false) }
    var allCollabs by rememberSaveable { mutableStateOf(false) }
    var adding by remember { mutableStateOf<List<Song>?>(null) }
    val shell = artistColor(id, a)
    val photo = a?.artist?.coverArt
    val real = hasPhoto(photo)
    val color = underWhite(if (real == true) rememberCoverColor(photo) else shell)
    val beside = isLandscape()
    val title = a?.artist?.name.orEmpty()
    /** Everything of theirs, for [act]. */
    fun withSongs(p: ArtistPage, act: (List<Song>) -> Unit) = App.it.scope.launch(Dispatchers.Main) { runCatching { api.artistSongs(p) }.onSuccess(act).onFailure { toast("Couldn't load $title") } }

    ColourPage(
        title, color, trailing = a?.let {
            { behind ->
                GlassMenuButton(behind) { close ->
                    MenuShortcuts {
                        MenuShortcut("Play next", GlassIcons.PlayNext) { close(); withSongs(it) { s -> player?.playNext(s); toast("Playing next") } }
                        MenuShortcut("Queue", GlassIcons.PlayLast) { close(); withSongs(it) { s -> player?.enqueue(s); toast("Added to queue") } }
                    }
                    MenuRow("Add to playlist", GlassIcons.AddToPlaylist) { close(); withSongs(it) { s -> adding = s } }
                }
            }
        },
        art = if (a == null || beside) null else { m ->
            if (real == true) WideCover(photo, m)
            else if (real == false) ArtistHeader(null, a.image, remember(a) { (a.albums + a.appearsOn).mapNotNull { it.coverArt } }, color, m)
        },
        head = {
            if (a != null) Head(
                title, a.albums.partition { it.single }.let { (singles, albums) -> listOfNotNull(count(albums.size, "album"), count(singles.size, "single")).joinToString(" · ") }, name = true,
                cover = if (beside) { m -> Cover(if (real == false) a.image else photo, 600, m, CircleShape) } else null,
            ) {
                val playing = player?.isPlaying == true && player.from == title
                PlayButtons(color, playing, { withSongs(a) { player?.play(it, shuffled = true, from = title) } }) {
                    if (playing) player.toggle() else if (a.top.isNotEmpty()) player?.play(a.top, from = title) else withSongs(a) { player?.play(it, from = title) }
                }
                HeartRound(Likes.isLiked(id, a.artist.starred)) { Likes.toggle(id, a.artist.starred, "artistId") }
            }
        },
    ) {
        if (a == null) return@ColourPage item("loading") { Pending(load.error.takeUnless { load.loading }, load.refresh) }
        val (singles, albums) = a.albums.partition { it.single }
        /** The first five of [songs], up to [most] when opened. */
        fun some(name: String, songs: List<Song>, most: Int, open: Boolean, toggle: () -> Unit) {
            if (songs.isEmpty()) return
            item(name) { GlassSection(name) { if (songs.size > 5) TextButton(toggle) { Text(if (open) "Show less" else "See more", color = Color.White.copy(0.75f)) } } }
            val shown = songs.take(if (open) most else 5)
            itemsIndexed(shown, key = { _, s -> name + s.id }) { i, s -> SongRow(s, { player?.play(songs, i, from = title) }, last = i == shown.lastIndex, from = title) }
        }
        some("Popular", a.top, 10, allTop) { allTop = !allTop }
        item("mixes") {
            GlassSection("Mixes")
            Carousel(listOf(Kind.ArtistMix, Kind.ArtistRadio), { it.name }) { TileCard(artistMixTile(it, id, title, a.image)) }
        }
        for ((name, releases) in listOf("Albums" to albums, "Singles and EPs" to singles)) if (releases.isNotEmpty()) item(name) {
            GlassSection(name)
            Carousel(releases, { it.id }) { TileCard(it.release()) }
        }
        if (similar.isNotEmpty()) item("similar") {
            GlassSection("Fans also like")
            Carousel(similar, { it.id }) { TileCard(it.tile(), width = 116.dp) }
        }
        some("Collaborations", collabs, Int.MAX_VALUE, allCollabs) { allCollabs = !allCollabs }
        if (a.appearsOn.isNotEmpty()) item("Appears on") {
            GlassSection("Appears on")
            Carousel(a.appearsOn, { it.id }) { TileCard(it.tile()) }
        }
    }
    adding?.let { AddToPlaylist(it) { adding = null } }
}
