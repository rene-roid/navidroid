package xyz.yuuki.navidroid.ui.glass

import xyz.yuuki.navidroid.ui.rememberCoverColor
import xyz.yuuki.navidroid.ui.hazeRequest
import xyz.yuuki.navidroid.ui.coverSize
import xyz.yuuki.navidroid.ui.Stage
import xyz.yuuki.navidroid.ui.PlaylistFront
import xyz.yuuki.navidroid.ui.LightStatus
import xyz.yuuki.navidroid.ui.ArtistHeader
import xyz.yuuki.navidroid.ui.AlbumHeader
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.foundation.layout.offset
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.media3.exoplayer.offline.Download
import coil3.compose.AsyncImage
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import xyz.yuuki.navidroid.App
import xyz.yuuki.navidroid.ArtistPage
import xyz.yuuki.navidroid.Collection
import xyz.yuuki.navidroid.Kind
import xyz.yuuki.navidroid.Playlist
import xyz.yuuki.navidroid.Song
import xyz.yuuki.navidroid.Tile
import xyz.yuuki.navidroid.artistMixTile
import xyz.yuuki.navidroid.displayDescription
import xyz.yuuki.navidroid.shuffledRadio
import xyz.yuuki.navidroid.tile
import xyz.yuuki.navidroid.ui.AddToPlaylist
import xyz.yuuki.navidroid.ui.Cover
import xyz.yuuki.navidroid.ui.GenreHeader
import xyz.yuuki.navidroid.ui.Hidden
import xyz.yuuki.navidroid.ui.LikedCover
import xyz.yuuki.navidroid.ui.Likes
import xyz.yuuki.navidroid.ui.LocalCompact
import xyz.yuuki.navidroid.ui.LocalNav
import xyz.yuuki.navidroid.ui.LocalPlayer
import xyz.yuuki.navidroid.ui.MixFlow
import xyz.yuuki.navidroid.ui.OnAccent
import xyz.yuuki.navidroid.ui.Opened
import xyz.yuuki.navidroid.ui.Pinned
import xyz.yuuki.navidroid.ui.PlaylistEdit
import xyz.yuuki.navidroid.ui.PlaylistWall
import xyz.yuuki.navidroid.ui.Route
import xyz.yuuki.navidroid.ui.Selection
import xyz.yuuki.navidroid.ui.TileCover
import xyz.yuuki.navidroid.ui.albumCovers
import xyz.yuuki.navidroid.ui.cachedUi
import xyz.yuuki.navidroid.ui.collabs
import xyz.yuuki.navidroid.ui.count
import xyz.yuuki.navidroid.ui.coverPalette
import xyz.yuuki.navidroid.ui.fadesAtTop
import xyz.yuuki.navidroid.ui.formatLength
import xyz.yuuki.navidroid.ui.genreHand
import xyz.yuuki.navidroid.ui.moves
import xyz.yuuki.navidroid.ui.pinnedOf
import xyz.yuuki.navidroid.ui.playlistSaver
import xyz.yuuki.navidroid.ui.release
import xyz.yuuki.navidroid.ui.rememberLoad
import xyz.yuuki.navidroid.ui.shareLink
import xyz.yuuki.navidroid.ui.toast

private val api get() = App.it.api

/** Positions where each disc of an album starts; empty for a single one. The server sends them in order without saying the disc, so it's where track numbers go back. */
internal fun discStarts(songs: List<Song>): List<Int> =
    songs.indices.filter { it > 0 && songs[it].track in 1 until songs[it - 1].track }.let { if (it.isEmpty()) it else listOf(0) + it }

// ---- pages about one thing --------------------------------------------------------------------

/**
 * How a page's head is drawn: its cover [side] wide on a card over the words, in a [pane] with what's in the bar elsewhere;
 * or on a [stage] so tall across the top of the page, with the cover [low] under its middle and [aside] from it, where the words are.
 * [tall]: on a phone on its side all of it is small, and the cover gives way for the buttons to be seen in this height.
 */
@Immutable
private class HeadShape(val side: Dp, val pane: Boolean = false, val tall: Dp? = null, val stage: Dp? = null, val low: Dp = 0.dp, val aside: Dp = 0.dp) { val small get() = tall != null }

/**
 * A page about one thing: its [head] and then [content], or side by side where it's wider than tall, with nothing across
 * the top there: [bar], the actions at its end, goes in the head's pane too. [drawn]: there's a picture across the top already.
 */
@Composable
private fun CoverPage(title: String, drawn: Boolean, bar: (@Composable (Backdrop, pane: Boolean) -> Unit)?, head: (@Composable (HeadShape) -> Unit)?, content: LazyListScope.() -> Unit) {
    val e = LocalEdges.current
    val room = pageWidth() - e.start - e.end
    val (width, height) = LocalConfiguration.current.run { screenWidthDp.dp to screenHeightDp.dp }
    val list = rememberLazyListState()
    val panes = head != null && width >= height && room >= 560.dp
    // The head comes in over the first song when the phone is stood up: a list at its top stays there.
    DisposableEffect(panes) {
        if (list.firstVisibleItemIndex == 0 && list.firstVisibleItemScrollOffset == 0) list.requestScrollToItem(0)
        onDispose {}
    }
    if (head == null || !panes) {
        // The cover goes between the bar and where the picture behind it is nearly gone.
        val under = e.top + 54.dp
        val stage = minOf(pageWidth(), height * 0.46f).coerceAtLeast(under + 126.dp)
        val clear = stage - under - 30.dp
        val side = minOf(room * 0.58f, clear, 340.dp)
        val own = (stage - e.top - 24.dp).value
        val density = LocalDensity.current.density
        val over by remember(own) { derivedStateOf { under(list, density, own - 50f, own - 20f) < 0.5f } }
        LightStatus(head != null && drawn && over && LocalFront.current)
        return GlassPage(title, list, trailing = bar?.let { { behind -> it(behind, false) } }, own = own.takeIf { head != null }, bleed = head != null) {
            if (head != null) item("head") { head(HeadShape(side, stage = stage, low = under + clear / 2 - stage / 2, aside = (e.start - e.end) / 2)) }
            content()
        }
    }
    val page = LocalPage.current
    val short = isShort()
    val density = LocalDensity.current
    // Past the mini player, which is over this pane on a phone.
    val left = minOf(if (short) 352.dp else 420.dp, room / 2)
    // On a phone it's between Back and the menu.
    val shape = HeadShape(if (short) left - 136.dp else minOf(left - 100.dp, height * 0.42f), pane = true, tall = (height - e.top - e.bottom + 8.dp).takeIf { short })
    val scroll = rememberScrollState()
    val here = rememberLayerBackdrop()
    val bg = LocalPalette.current.bg
    SideEffect {
        page.title = title
        page.under = { 0f }
        page.trailing = null
        page.toTop = { coroutineScope { launch { scroll.animateScrollTo(0) }; list.animateScrollToItem(0) } }
    }
    Box(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxSize().layerBackdrop(here).pageBackground(bg)) {
            CompositionLocalProvider(LocalEdges provides e.copy(end = 0.dp), LocalPane provides e.start + left) {
                Column(Modifier.width(e.start + left).fillMaxHeight().verticalScroll(scroll, flingBehavior = IosFling).padding(top = if (short) e.top else e.top + 52.dp, bottom = e.bottom)) { head(shape) }
            }
            CompositionLocalProvider(LocalEdges provides e.copy(start = 0.dp), LocalPane provides room - left + e.end) {
                LazyColumn(Modifier.weight(1f).fillMaxHeight(), list, PaddingValues(top = e.top, bottom = e.bottom), flingBehavior = IosFling, content = content)
            }
        }
        // Only under the system's bar: the cover begins where it ends.
        Box(Modifier.fillMaxWidth().height(e.top).softEdge(here, bg, e.top - 16.dp) { maxOf(ramp(0f, 16f * density.density, scroll.value.toFloat()), under(list, density.density, 0f, 16f)) })
        if (bar != null) Box(Modifier.padding(start = e.start + left - 60.dp, top = e.top)) { bar(here, true) }
    }
}

/** A line of text, or its place while it isn't known: as tall as it, and drawn as far as [late] says. */
@Composable
private fun Line(text: String?, style: TextStyle, late: State<Float>, modifier: Modifier = Modifier, width: Dp = 120.dp, lines: Int = 1, on: Modifier = Modifier) = AnimatedContent(
    text, modifier, transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(250)) using null }, contentAlignment = Alignment.TopCenter, label = "line",
) { t -> if (t == null) Slot(style, late, Modifier.width(width)) else Text(t, on, style = style, textAlign = TextAlign.Center, maxLines = lines, overflow = TextOverflow.Ellipsis) }

@Composable
private fun Slot(style: TextStyle, late: State<Float>, modifier: Modifier) = LocalPalette.current.fill.let { fill ->
    Text("", modifier.clearAndSetSemantics {}.drawBehind {
        val h = style.fontSize.toPx() * 0.8f
        drawRoundRect(fill, Offset(0f, (size.height - h) / 2), Size(size.width, h), CornerRadius(h / 3), alpha = late.value)
    }, style = style)
}

/** From 0 to 1 once a page has been waiting for a moment: one that comes from the disk is there before anything grey is. */
@Composable
private fun rememberLate(): State<Float> = remember { Animatable(0f) }.also { LaunchedEffect(it) { delay(200); it.animateTo(1f, tween(300)) } }.asState()

/** What [Head] writes; null is what isn't known yet, and [by] "" that nobody is named. */
private class Words(val title: String?, val by: String?, val facts: String?, val note: String? = null)

/** Cover, title, who made it, facts, buttons and a longer note. Its height doesn't change as what's missing comes. [buttons] null: a place for them; [failed]: not even that. */
@Composable
private fun Head(shape: HeadShape, words: Words, late: State<Float>, failed: Boolean, onBy: (() -> Unit)? = null, artist: Boolean = false, cover: @Composable (Modifier, Stage?) -> Unit, buttons: (@Composable RowScope.() -> Unit)?) {
    val p = LocalPalette.current
    val small = shape.small
    val card = if (artist) CircleShape else RoundedCornerShape(if (small) 10.dp else 14.dp)
    @Composable
    fun art() = Box(
        (if (small) Modifier.aspectRatio(1f) else Modifier.size(shape.side)).shadow(if (small) 14.dp else 26.dp, card, ambientColor = Color.Black.copy(0.5f), spotColor = Color.Black.copy(0.6f)).clip(card).background(p.raised).border(0.6.dp, p.line, card),
    ) { cover(Modifier.fillMaxSize(), null) }
    @Composable
    fun words() {
        Line(
            words.title, (if (artist) glassText(if (small) 24f else 32f, 800, leading = 1.12f) else glassText(if (small) 20f else 24f, 700, leading = 1.2f)).copy(hyphens = Hyphens.Auto, lineBreak = LineBreak.Heading),
            late, width = shape.side * 0.8f, lines = 3, on = Modifier.semantics { heading() },
        )
        if (words.by != "") Line(
            words.by, glassText(if (small) 16f else 19f, 500, remember(p) { readable(p.accent, p.dark, 4.5f) }), late, Modifier.padding(top = 2.dp), lines = 2,
            on = if (onBy != null) Modifier.tap("Go to ${words.by}", onClick = onBy) else Modifier,
        )
        Line(words.facts, glassText(if (small) 12.5f else 13f, 500, p.text2), late, Modifier.padding(top = 4.dp), 150.dp, 2)
    }
    @Composable
    fun acts(modifier: Modifier) {
        val side = if (small) 44.dp else 48.dp
        if (failed) return
        AnimatedContent(buttons != null, modifier, transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(250)) using null }, contentAlignment = Alignment.TopCenter, label = "buttons") { there ->
            CompositionLocalProvider(LocalSide provides side) {
                Row(Modifier.heightIn(min = side), Arrangement.spacedBy(if (shape.pane) 12.dp else 14.dp), Alignment.CenterVertically) {
                    if (there) buttons?.invoke(this)
                    else for (i in 0..if (shape.pane && !artist) 3 else 2) Box((if (i == 1) Modifier.weight(1f, fill = false).width(PLAY) else Modifier.width(side)).height(side).graphicsLayer { alpha = late.value }.background(p.fill, Capsule))
                }
            }
        }
    }
    @Composable
    fun note(lines: Int) { if (words.note != null) Text(words.note, Modifier.fillMaxWidth().padding(top = 14.dp), p.text2, textAlign = TextAlign.Center, maxLines = lines, overflow = TextOverflow.Ellipsis, style = glassText(if (small) 13f else 14.5f, leading = 1.35f)) }
    if (shape.stage != null) return Column(Modifier.fillMaxWidth().padding(bottom = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth().height(shape.stage)) { cover(Modifier.fillMaxSize(), Stage(Modifier.fadesIntoPage(), shape.side, shape.low, shape.aside)) }
        Column(Modifier.inPage().padding(top = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) { words(); acts(Modifier.padding(top = 18.dp)); note(3) }
    }
    Column(Modifier.fillMaxWidth().inPage(if (shape.pane) 16.dp else MARGIN, if (shape.pane) 16.dp else MARGIN).padding(top = if (small) 0.dp else 8.dp, bottom = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Layout({
            art()
            Column(Modifier.padding(top = if (small) 10.dp else 20.dp), horizontalAlignment = Alignment.CenterHorizontally) { words(); acts(Modifier.padding(top = if (small) 12.dp else 18.dp)) }
        }) { (art, rest), c ->
            val under = rest.measure(c.copy(minWidth = 0, minHeight = 0))
            val side = shape.side.roundToPx().let { if (shape.tall != null) minOf(it, shape.tall.roundToPx() - under.height).coerceAtLeast(80.dp.roundToPx()) else it }
            val cover = art.measure(Constraints.fixed(side, side))
            layout(c.maxWidth, side + under.height) { cover.place((c.maxWidth - side) / 2, 0); under.place((c.maxWidth - under.width) / 2, side) }
        }
        note(3)
    }
}

/** What fills the top of a page and is gone by its own bottom. It grows as the page is pulled down, for its top to stay at the screen's. */
@Composable
private fun Modifier.fadesIntoPage(): Modifier {
    val page = LocalPage.current
    return graphicsLayer {
        val e = 1f + page.pull().coerceAtLeast(0f) / size.height
        scaleX = e; scaleY = e; transformOrigin = TransformOrigin(0.5f, 1f)
        compositingStrategy = CompositingStrategy.Offscreen
    }.drawWithContent {
        drawContent()
        // For the clock and the icons, which are white over any cover.
        drawRect(Brush.verticalGradient(listOf(Color.Black.copy(0.32f), Color.Transparent), endY = 110.dp.toPx()))
        drawRect(Brush.verticalGradient(0.42f to Color.Black, 0.58f to Color.Black.copy(0.84f), 0.74f to Color.Black.copy(0.46f), 0.88f to Color.Black.copy(0.13f), 1f to Color.Transparent), blendMode = BlendMode.DstIn)
    }
}

private val PLAY = 164.dp

/** How tall a head's buttons are. */
private val LocalSide = compositionLocalOf { 48.dp }

@Composable
private fun RoundButton(icon: ImageVector, label: String, color: Color = LocalPalette.current.text, onClick: () -> Unit) = LocalSide.current.let { FilledButton(icon, null, label, LocalPalette.current.fill, color, Modifier.width(it), it, onClick) }

@Composable
private fun RowScope.PlayButtons(playing: Boolean, onShuffle: () -> Unit, onPlay: () -> Unit) {
    RoundButton(GlassIcons.Shuffle, "Shuffle", onClick = onShuffle)
    (if (playing) "Pause" else "Play").let { FilledButton(if (playing) GlassIcons.Pause else GlassIcons.Play, it, it, LocalPalette.current.accent, OnAccent, Modifier.weight(1f, fill = false).width(PLAY), LocalSide.current, onPlay) }
}

@Composable
private fun HeartRound(on: Boolean, onClick: () -> Unit) =
    RoundButton(if (on) GlassIcons.HeartFill else GlassIcons.Heart, if (on) "Remove from Your Library" else "Save to Your Library", LocalPalette.current.run { if (on) accent else text }, onClick)

/** Keeps a collection on the phone, with a ring that fills as its songs come in. */
@Composable
private fun PinButton(pin: Pinned, modifier: Modifier) {
    val coming = pin.on && pin.done < pin.total
    val p = LocalPalette.current
    Box(
        modifier.tap(if (pin.on) "Remove download" else "Download", mark = HeldDisc) { pin.toggle() }.semantics { if (coming) stateDescription = "${pin.done} of ${pin.total} songs" }.drawBehind {
            if (!coming) return@drawBehind
            val s = Size(30.dp.toPx(), 30.dp.toPx())
            val at = Offset((size.width - s.width) / 2, (size.height - s.height) / 2)
            val line = Stroke(2.dp.toPx(), cap = StrokeCap.Round)
            drawArc(p.text3, 0f, 360f, false, at, s, style = line)
            drawArc(p.accent, -90f, 360f * pin.done / pin.total, false, at, s, style = line)
        }, Alignment.Center,
    ) { Glyph(if (pin.on && !coming) GlassIcons.Downloaded else GlassIcons.Download, if (coming) 14.dp else 20.dp) }
}

@Composable
private fun PinRound(pin: Pinned) = PinButton(pin, Modifier.size(LocalSide.current).clip(CircleShape).background(LocalPalette.current.fill))

/** A collection's page from the top of the screen: what moves behind goes from side to side and fades into the page, and its cover stands out in front. */
@Composable
private fun CollectionStage(c: Collection, playing: Boolean, modifier: Modifier, stage: Stage) = Box(modifier) {
    val covers = remember(c) { albumCovers(c.songs) }
    val front = Modifier.align(Alignment.Center).offset(stage.aside, stage.low)
    when {
        c.mix != null -> MixFlow(c.mix, c.coverArt, covers, Modifier.fillMaxSize(), Stage(stage.back, stage.side * 0.86f, stage.low - 8.dp, stage.aside)) // room for its reflection
        c.kind == Kind.Genre || c.kind == Kind.Decade -> GenreHeader(c.title, remember(c) { genreHand(c) }, Modifier.fillMaxSize(), stage)
        c.kind == Kind.Album -> {
            Haze(c.coverArt, Modifier.fillMaxSize().then(stage.back))
            AlbumHeader(c.coverArt, playing && inSight(), minOf(stage.side, (pageWidth() - 48.dp) / 1.4f), front)
        }
        else -> {
            val liked = c.kind == Kind.Liked
            Box(Modifier.fillMaxSize().then(stage.back)) {
                if (liked) Box(Modifier.fillMaxSize().background(Color(0xFF6A50C8))) else Haze(c.coverArt, Modifier.fillMaxSize())
                AnimatedVisibility(covers.isNotEmpty(), Modifier.fillMaxSize(), enter = fadeIn(tween(700)), exit = fadeOut()) { PlaylistWall(covers, Modifier.fillMaxSize()) }
                Box(Modifier.fillMaxSize().background(if (liked) Color(0x805038A0) else Color.Black.copy(0.2f)))
            }
            if (liked) LikedCover(front.size(stage.side).shadow(24.dp, RoundedCornerShape(10.dp)))
            else if (c.coverArt != null) PlaylistFront(c.coverArt, front.size(stage.side), coverSize(stage.side))
        }
    }
}

/** A cover blown up until only its colours are left. */
@Composable
private fun Haze(id: String?, modifier: Modifier) {
    val ctx = LocalContext.current
    AsyncImage(remember(id) { id?.let { hazeRequest(ctx, it) } }, null, modifier.background(rememberCoverColor(id)), contentScale = ContentScale.Crop)
}

/** A collection's cover, or something livelier once its songs are [there] where there's none or it says little. */
@Composable
private fun CollectionArt(c: Collection, there: Boolean, modifier: Modifier) {
    val lively = c.mix != null || c.kind == Kind.Genre || c.kind == Kind.Decade || c.kind == Kind.Liked || c.coverArt == null
    if (!lively) return Cover(c.coverArt, 1000, modifier, RectangleShape)
    Crossfade(there, animationSpec = tween(350), label = "art") { on ->
        val covers = remember(c) { albumCovers(c.songs) }
        when {
            !on -> TileCover(c.kind, c.id, c.coverArt, c.mix, modifier, 600)
            c.mix != null -> MixFlow(c.mix, c.coverArt, covers, modifier)
            c.kind == Kind.Genre || c.kind == Kind.Decade -> GenreHeader(c.title, remember(c) { genreHand(c) }, modifier)
            c.kind == Kind.Liked -> BoxWithConstraints(modifier) {
                PlaylistWall(covers, Modifier.fillMaxSize())
                Box(Modifier.fillMaxSize().background(Color(0x805038A0)))
                LikedCover(Modifier.align(Alignment.Center).size(maxWidth * 0.46f).shadow(18.dp, RoundedCornerShape(10.dp)))
            }
            else -> PlaylistWall(covers, modifier)
        }
    }
}

/** The places of songs that are on their way, as [SongRow] will draw them: with a number or with a cover. */
@Composable
private fun Coming(late: State<Float>, numbers: Boolean, section: Boolean = false, modifier: Modifier = Modifier) {
    val told by remember { derivedStateOf { late.value > 0f } }
    val fill = LocalPalette.current.fill
    val compact = LocalCompact.current
    val side = if (compact) 38.dp else 46.dp
    Column(modifier.fillMaxWidth().clearAndSetSemantics { if (told) { contentDescription = "Loading"; liveRegion = LiveRegionMode.Polite } }) {
        if (section) Box(Modifier.inPage().padding(top = 28.dp, bottom = 10.dp).heightIn(min = 40.dp), Alignment.CenterStart) { Slot(glassText(22f, 700), late, Modifier.width(110.dp)) }
        for (w in floatArrayOf(0.52f, 0.38f, 0.66f, 0.45f, 0.58f, 0.34f, 0.62f, 0.48f)) Row(
            Modifier.fillMaxWidth().inPage().heightIn(min = if (compact) 46.dp else if (numbers) 52.dp else 60.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
        ) {
            if (numbers) Box(Modifier.width(26.dp), Alignment.Center) { Slot(glassText(16f), late, Modifier.width(12.dp)) }
            else Box(Modifier.size(side).graphicsLayer { alpha = late.value }.background(fill, RoundedCornerShape(7.dp)))
            Column(Modifier.weight(1f).padding(vertical = 4.dp)) {
                Slot(glassText(16f), late, Modifier.fillMaxWidth(w))
                if (!numbers) Slot(glassText(13.5f), late, Modifier.fillMaxWidth(w * 0.6f))
            }
        }
    }
}

@Composable
private fun Failed(error: String, retry: () -> Unit) = LocalPalette.current.let { p -> Empty("Couldn't load this", error, GlassIcons.Offline) { FilledButton(GlassIcons.Refresh, "Try again", "Try again", p.fill, p.text, onClick = retry) } }

@Composable
private fun MenuRow(text: String, icon: ImageVector, danger: Boolean = false, onClick: () -> Unit) = GlassMenuItem({ Text(text) }, onClick, danger = danger, leading = { Glyph(icon, 20.dp, if (danger) LocalPalette.current.danger else LocalPalette.current.text) })

// ---- album, playlist, mix, genre, decade, liked songs -----------------------------------------

/** A collection without its songs, from what it was opened with and what the library knows of it. */
private fun sketch(kind: Kind, id: String, t: Tile?): Collection? =
    if (kind == Kind.Playlist) cachedUi<List<Playlist>>("playlists")?.find { it.id == id }?.let { Collection.of(it, emptyList()) } ?: t?.sketch()
    else if (kind == Kind.Liked) Collection(kind, id, "Liked Songs", null, App.it.prefs.username, null, emptyList())
    else if (kind == Kind.Genre || kind == Kind.Decade) Collection(kind, id, if (kind == Kind.Genre) id else "${id}s", null, "", t?.coverArt, emptyList())
    else t?.sketch()

private fun Tile.sketch() = Collection(kind, id, title, mix?.description, mix?.by, coverArt, emptyList(), mix)

@Composable
fun GlassCollection(kind: Kind, id: String) {
    val nav = LocalNav.current
    val player = LocalPlayer.current
    val load = rememberLoad("c:$kind:$id") { api.collection(kind, id) }
    val c = load.data
    val playing = player?.isPlaying == true && player.from == c?.title
    val front = LocalFront.current
    DisposableEffect(c, front) {
        if (front) Selection.pool = c?.songs.orEmpty()
        onDispose { if (front) Selection.pool = emptyList() }
    }
    Opened(c, playing)
    val edit = remember(id) { PlaylistEdit() }
    var adding by remember { mutableStateOf(false) }
    val late = rememberLate()
    val hint = remember(kind, id) { nav.hints[Route.Open(kind, id)] }
    val before = remember(kind, id) { sketch(kind, id, hint) }
    val shown = c ?: before
    val error = load.error.takeIf { c == null && !load.loading }

    CoverPage(
        shown?.title.orEmpty(), shown != null, c?.let { { behind, pane -> CollectionBar(behind, it, edit, pane) { adding = true } } },
        head = if (error != null && shown == null) null else { shape ->
            val what = if (kind == Kind.Album) c?.songs?.firstNotNullOfOrNull { it.genre } ?: "Album" else if (kind == Kind.Playlist && shown?.mix == null) "Playlist" else if (kind == Kind.Liked || kind == Kind.Genre || kind == Kind.Decade) null else "Made For You"
            Head(
                shape, Words(
                    shown?.title, shown?.by ?: "".takeIf { c != null },
                    if (c == null && kind == Kind.Album) hint?.subtitle?.ifBlank { null } else listOfNotNull(what, c?.year?.takeIf { it > 0 }?.toString(), c?.let(::length).takeIf { kind != Kind.Album && c?.songs?.isNotEmpty() == true }).joinToString(" · ").ifEmpty { if (c == null) null else "" },
                    // An artist's mix always has one.
                    if (shown == null && what == "Made For You") "" else shown?.displayDescription,
                ), late, error != null, onBy = c?.artistId?.let { { nav.open(Tile(Kind.Artist, it, c.by.orEmpty(), "Artist", null)) } },
                cover = { m, stage -> if (shown != null) { if (stage != null) CollectionStage(shown, playing, m, stage) else CollectionArt(shown, c != null, m) } },
                buttons = c?.let {
                    {
                        if (c.songs.isNotEmpty()) PlayButtons(playing, { player?.play(c.songs, shuffled = true, from = c.title) }) { if (playing) player.toggle() else player?.play(c.songs, from = c.title) }
                        when {
                            kind == Kind.Album -> HeartRound(Likes.isLiked(c.id, c.starred)) { Likes.toggle(c.id, c.starred, "albumId") }
                            kind == Kind.Playlist -> HeartRound(c.id in Likes.playlists) { Likes.togglePlaylist(c.id) }
                            kind == Kind.Genre || kind == Kind.Decade -> if (c.songs.isNotEmpty()) RoundButton(GlassIcons.Radio, "Radio") { player?.play(shuffledRadio(c.songs, App.it.prefs.radioFresh), from = "${c.title} Radio") }
                            c.mix != null && c.by != null -> HeartRound(Likes.hasMix(kind, id)) { Likes.toggleMix(artistMixTile(kind, id, c.by, c.coverArt)) }
                        }
                        // In the bar there's room for it, beside the menu, but Liked Songs have no heart.
                        if (shape.pane || kind == Kind.Liked) pinnedOf(c)?.let { PinRound(it) }
                    }
                },
            )
        },
    ) {
        if (error != null) return@CoverPage item("error") { Failed(error, load.refresh) }
        if (c == null) return@CoverPage item("loading") { Coming(late, kind == Kind.Album, modifier = Modifier.animateItem(FADE, null, FADE)) }
        if (c.songs.isEmpty()) item("empty") { Empty("No songs", icon = GlassIcons.Note) }
        val discs = if (kind == Kind.Album) discStarts(c.songs) else emptyList()
        itemsIndexed(c.songs, key = { i, s -> "$i:${s.id}" }) { i, s ->
            Column(Modifier.animateItem(FADE, null, null)) {
                if (i in discs) Text("Disc ${discs.indexOf(i) + 1}", Modifier.inPage().padding(top = 18.dp, bottom = 6.dp).semantics { heading() }, LocalPalette.current.text2, style = glassText(15f, 600))
                SongRow(
                    s, { player?.play(c.songs, i, from = c.title) }, number = if (kind == Kind.Album) s.track.takeIf { it > 0 } ?: (i + 1) else null, last = i == c.songs.lastIndex || i + 1 in discs, from = c.title,
                    note = "".takeIf { kind == Kind.Album && s.artist == c.by }, // it's in the head already
                )
            }
        }
        if (kind == Kind.Album) {
            if (c.songs.isNotEmpty()) item("length") { Text(length(c), Modifier.inPage().padding(vertical = 14.dp), LocalPalette.current.text2, style = glassText(13f)) }
            if (c.artistId != null) item("more") { MoreBy(c.artistId, c.by.orEmpty(), id) }
        }
    }
    if (c != null && c.editableBy(App.it.prefs.username)) {
        val save = playlistSaver(edit, c)
        if (edit.on) EditSheet(edit, save)
    }
    if (adding && c != null) AddToPlaylist(c.songs) { adding = false }
}

private val FADE = tween<Float>(250)

private fun length(c: Collection) = "${count(c.songs.size, "song")}, ${formatLength(c.duration)}"

/** Their other releases, asked for once the end of the album is in sight. */
@Composable
private fun MoreBy(artist: String, name: String, except: String) {
    val nav = LocalNav.current
    val albums = rememberLoad("albums:$artist") { api.artistAlbums(artist) }.data.orEmpty().filter { it.id != except }.sortedByDescending { it.year }
    if (albums.isEmpty()) return
    Column {
        GlassSection("More by $name", { nav.open(Tile(Kind.Artist, artist, name, "Artist", null)) })
        Carousel(albums, { it.id }) { TileCard(it.release()) }
    }
}

/** Download and menu, at the end of the bar. In a [pane] the first is with the rest of the buttons. */
@Composable
private fun CollectionBar(behind: Backdrop, c: Collection, edit: PlaylistEdit, pane: Boolean, onAdd: () -> Unit) {
    val nav = LocalNav.current
    val player = LocalPlayer.current
    val scope = rememberCoroutineScope()
    val pin = if (pane || c.kind == Kind.Liked) null else pinnedOf(c)
    GlassMenuButton(behind, beside = pin?.let { { PinButton(it, Modifier.padding(start = 4.dp).size(42.dp, 44.dp)) } }) { close ->
        MenuShortcuts {
            MenuShortcut("Play next", GlassIcons.PlayNext) { close(); player?.playNext(c.songs); toast("Playing next") }
            MenuShortcut("Queue", GlassIcons.PlayLast) { close(); player?.enqueue(c.songs); toast("Added to queue") }
            if (c.kind == Kind.Album || c.kind == Kind.Playlist) MenuShortcut("Share", GlassIcons.Share) { close(); shareLink(scope, c.id, c.title, false) }
        }
        MenuRow("Add to playlist", GlassIcons.AddToPlaylist) { close(); onAdd() }
        if (c.artistId != null) MenuRow("Go to artist", GlassIcons.Artist) { close(); nav.open(Tile(Kind.Artist, c.artistId, c.by.orEmpty(), "Artist", null)) }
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
    val load = rememberLoad("artist:$id") { api.artist(id) }
    val a = load.data
    val similar = rememberLoad("similar:$id") { api.similarArtists(id) }.data.orEmpty()
    val collabs = remember(a) { a?.collabs().orEmpty() }
    var allTop by rememberSaveable { mutableStateOf(false) }
    var allCollabs by rememberSaveable { mutableStateOf(false) }
    var adding by remember { mutableStateOf<List<Song>?>(null) }
    LaunchedEffect(a) { a?.let { App.it.offline.warm(it.top) } }
    val nav = LocalNav.current
    val late = rememberLate()
    val hint = remember(id) { nav.hints[Route.Open(Kind.Artist, id)] }
    val photo = a?.artist?.coverArt
    val real = hasPhoto(photo)
    val title = a?.artist?.name ?: hint?.title
    val error = load.error.takeIf { a == null && !load.loading }
    /** Everything of theirs, for [act]. */
    fun withSongs(p: ArtistPage, act: (List<Song>) -> Unit) = App.it.scope.launch(Dispatchers.Main) { runCatching { api.artistSongs(p) }.onSuccess(act).onFailure { toast("Couldn't load $title") } }

    CoverPage(
        title.orEmpty(), true, a?.let {
            { behind, _ ->
                GlassMenuButton(behind) { close ->
                    MenuShortcuts {
                        MenuShortcut("Play next", GlassIcons.PlayNext) { close(); withSongs(it) { s -> player?.playNext(s); toast("Playing next") } }
                        MenuShortcut("Queue", GlassIcons.PlayLast) { close(); withSongs(it) { s -> player?.enqueue(s); toast("Added to queue") } }
                    }
                    MenuRow("Add to playlist", GlassIcons.AddToPlaylist) { close(); withSongs(it) { s -> adding = s } }
                }
            }
        },
        head = if (error != null && title == null) null else { shape ->
            Head(
                shape, Words(title, "", if (a == null) hint?.subtitle else a.albums.partition { it.single }.let { (singles, albums) -> listOfNotNull(count(albums.size, "album"), count(singles.size, "single")).joinToString(" · ") }),
                late, error != null, artist = true,
                // Without a photo, their most played album.
                cover = { m, stage ->
                    val face = if (real == null) hint?.coverArt else if (real) photo else a?.image
                    if (stage == null) Cover(face, 1000, m, CircleShape)
                    else ArtistHeader(face, a?.image, remember(a) { (a?.albums.orEmpty() + a?.appearsOn.orEmpty()).mapNotNull { it.coverArt } }, rememberCoverColor(face), m, stage)
                },
                buttons = a?.let {
                    {
                        val playing = player?.isPlaying == true && player.from == title
                        PlayButtons(playing, { withSongs(a) { player?.play(it, shuffled = true, from = title) } }) {
                            if (playing) player.toggle() else if (a.top.isNotEmpty()) player?.play(a.top, from = title) else withSongs(a) { player?.play(it, from = title) }
                        }
                        HeartRound(Likes.isLiked(id, a.artist.starred)) { Likes.toggle(id, a.artist.starred, "artistId") }
                    }
                },
            )
        },
    ) {
        if (error != null) return@CoverPage item("error") { Failed(error, load.refresh) }
        if (a == null) return@CoverPage item("loading") { Coming(late, false, section = true, modifier = Modifier.animateItem(FADE, null, FADE)) }
        val (singles, albums) = a.albums.partition { it.single }
        /** The first five of [songs], up to [most] when opened. */
        fun some(name: String, songs: List<Song>, most: Int, open: Boolean, toggle: () -> Unit) {
            if (songs.isEmpty()) return
            item(name) { GlassSection(name) { if (songs.size > 5) TextButton(toggle) { Text(if (open) "Show less" else "See more") } } }
            val shown = songs.take(if (open) most else 5)
            itemsIndexed(shown, key = { _, s -> name + s.id }) { i, s -> SongRow(s, { player?.play(songs, i, from = title) }, last = i == shown.lastIndex, from = title) }
        }
        some("Popular", a.top, 10, allTop) { allTop = !allTop }
        item("mixes") {
            GlassSection("Mixes")
            Carousel(listOf(Kind.ArtistMix, Kind.ArtistRadio), { it.name }) { TileCard(artistMixTile(it, id, title.orEmpty(), a.image)) }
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
