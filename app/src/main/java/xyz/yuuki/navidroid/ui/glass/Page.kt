package xyz.yuuki.navidroid.ui.glass

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.exoplayer.offline.Download
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import xyz.yuuki.navidroid.App
import xyz.yuuki.navidroid.Kind
import xyz.yuuki.navidroid.LibraryState
import xyz.yuuki.navidroid.Pin
import xyz.yuuki.navidroid.Song
import xyz.yuuki.navidroid.Tile
import xyz.yuuki.navidroid.ui.AddToPlaylist
import xyz.yuuki.navidroid.ui.Cover
import xyz.yuuki.navidroid.ui.Hidden
import xyz.yuuki.navidroid.ui.Likes
import xyz.yuuki.navidroid.ui.LocalCompact
import xyz.yuuki.navidroid.ui.LocalNav
import xyz.yuuki.navidroid.ui.LocalPlayer
import xyz.yuuki.navidroid.ui.Route
import xyz.yuuki.navidroid.ui.SaveButton
import xyz.yuuki.navidroid.ui.Saves
import xyz.yuuki.navidroid.ui.Selection
import xyz.yuuki.navidroid.ui.ServerMark
import xyz.yuuki.navidroid.ui.SongMenuItems
import xyz.yuuki.navidroid.ui.SwipeActions
import xyz.yuuki.navidroid.ui.TileCover
import xyz.yuuki.navidroid.ui.fadesAtTop
import xyz.yuuki.navidroid.ui.rememberGoToArtist
import xyz.yuuki.navidroid.ui.shareLink
import xyz.yuuki.navidroid.ui.songsOf
import xyz.yuuki.navidroid.ui.toast

val MARGIN = 20.dp

/**
 * What the shell covers of a page on each side. [top] is where the bar's buttons start; [bottom] clears the dock. [spare]
 * is how much of [start] and [end] is a centred column's own margin instead.
 */
data class Edges(val top: Dp = 0.dp, val bottom: Dp = 0.dp, val start: Dp = 0.dp, val end: Dp = 0.dp, val spare: Dp = 0.dp)

val LocalEdges = compositionLocalOf { Edges() }

/** How wide the pane is that a page is in, where it shares the screen; [LocalEdges] are its own then. */
val LocalPane = compositionLocalOf<Dp?> { null }

/** From side to side of the page, before its [LocalEdges]. */
@Composable
fun pageWidth(): Dp = LocalPane.current ?: LocalConfiguration.current.screenWidthDp.dp

/**
 * A pane of Settings, where there's room for two: [open] is the category marked in the list's; [back] what the Back of a
 * deeper page's does; [from], how far from the screen's side it starts.
 */
class Beside(val open: Route? = null, val back: (() -> Unit)? = null, val from: Dp = 0.dp)

val LocalBeside = compositionLocalOf<Beside?> { null }

/** A phone on its side: what's fixed at the top or the bottom would leave little of the page. */
@Composable
fun isShort() = LocalConfiguration.current.screenHeightDp < 480

/** The aurora as recorded by the shell, when it's on; each page draws it as its own background. */
val LocalSky = staticCompositionLocalOf<LayerBackdrop?> { null }

@Composable
fun Modifier.pageBackground(color: Color): Modifier {
    val sky = LocalSky.current
    val from = LocalBeside.current?.from ?: 0.dp // one sky across both panes
    return if (sky != null && color == LocalPalette.current.bg) drawBehind { translate(-from.toPx()) { drawLayer(sky.graphicsLayer) } } else background(color)
}

/** The padding from the page's sides: the usual margin, past the sidebar and the cutout. The library's column, with its negative edges, sits closer. */
@Composable
fun Modifier.inPage(start: Dp = MARGIN, end: Dp = MARGIN): Modifier = LocalEdges.current.let { padding(start = (it.start + start).coerceAtLeast(0.dp), end = (it.end + end).coerceAtLeast(0.dp)) }

/** How many columns of about [each] fit across the page. */
@Composable
fun columns(each: Dp): Int {
    val e = LocalEdges.current
    return ((pageWidth() - e.start - e.end - MARGIN * 2 + 16.dp) / (each + 16.dp)).toInt().coerceAtLeast(2)
}

/** [first] is the title's place in the list: what's before it, gone or not, doesn't count. */
internal fun under(state: LazyListState, density: Float, from: Float, to: Float, first: Int = 0) = state.firstVisibleItemIndex.let {
    if (it > first) 1f else if (it < first) 0f else ramp(from * density, to * density, state.firstVisibleItemScrollOffset.toFloat())
}

/**
 * A page: large title that leaves with the content, veil under the bar, bounce at both ends. Where height [isShort], or in
 * a pane, the title is small, on the line of Back and the buttons, only the status bar is veiled and nothing takes the
 * title's place in the bar. [title] null: no title of its own, nor in the bar; [own]: [content] has it, and it's under the bar
 * once scrolled so many dp. [onRefresh]: pulling down past the top calls it. [over] is drawn on top, with the page to refract.
 */
@Composable
fun GlassPage(
    title: String?, state: LazyListState = rememberLazyListState(), refreshing: Boolean = false, onRefresh: (() -> Unit)? = null,
    trailing: (@Composable (Backdrop) -> Unit)? = null, over: @Composable BoxScope.(Backdrop) -> Unit = {}, horizontalAlignment: Alignment.Horizontal = Alignment.Start, own: Float? = null,
    bottomExtra: Dp = 0.dp, content: LazyListScope.() -> Unit,
) {
    val edges = LocalEdges.current
    val page = LocalPage.current
    val color = LocalPalette.current.bg
    val density = LocalDensity.current.density
    val here = rememberLayerBackdrop()
    val bounce = remember { IosBounce() }
    val root = page.key.startsWith("0:")
    val beside = LocalBeside.current
    val small = isShort() || beside != null
    val status = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val h = LocalHapticFeedback.current
    val first = if (onRefresh != null) 1 else 0
    // The list beside Settings' pane: the bar's Back is on it, so its title's line stays and the rows go away under that.
    val stays = beside?.open != null
    // The title on the line of Back and the buttons, past Back: the bar's or the pane's, which a centred column starts well after.
    val line: @Composable (String, Modifier) -> Unit = { text, modifier ->
        Box(
            modifier.fillMaxWidth().heightIn(min = 44.dp).padding(start = edges.start + if (root) MARGIN else (72.dp - edges.spare).coerceAtLeast(MARGIN), end = edges.end + if (trailing != null) 158.dp else MARGIN),
            Alignment.CenterStart,
        ) { Text(text, Modifier.semantics { heading() }, style = glassText(20f, 700), maxLines = 1, overflow = TextOverflow.Ellipsis) }
    }
    SideEffect {
        page.title = title.orEmpty()
        page.under = { if (title == null || small) 0f else under(state, density, own ?: 24f, (own ?: 24f) + 16f, first) }
        page.trailing = trailing
        page.toTop = { state.animateScrollToItem(0) }
    }
    if (onRefresh != null) {
        val refresh by rememberUpdatedState(onRefresh)
        val threshold = with(LocalDensity.current) { 84.dp.toPx() }
        LaunchedEffect(bounce) {
            snapshotFlow { bounce.offset.y > threshold }.collect { if (it) { if (haptics.value) h.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate); refresh() } }
        }
    }
    Box(Modifier.fillMaxSize().then(if (stays) Modifier.pageBackground(color) else Modifier)) {
        LazyColumn(
            Modifier.fillMaxSize().then(if (stays) Modifier.padding(top = edges.top + 44.dp).fadesAtTop(state).layerBackdrop(here) else Modifier.layerBackdrop(here).pageBackground(color)), state,
            PaddingValues(top = if (stays) 0.dp else if (root || small && title != null && own == null) edges.top else edges.top + 52.dp, bottom = edges.bottom + bottomExtra),
            horizontalAlignment = horizontalAlignment, flingBehavior = IosFling, overscrollEffect = bounce,
        ) {
            if (onRefresh != null) item("refresh") {
                val room by animateFloatAsState(if (refreshing) 1f else 0f, swiftSpring(0.4f), label = "refresh")
                Box(Modifier.fillMaxWidth().height(44.dp * room), Alignment.Center) { if (room > 0.05f) Spinner(Modifier.alpha(room)) }
            }
            if (title != null && own == null && !stays) item("title") {
                if (small) line(title, Modifier)
                else Box(Modifier.fillMaxWidth().heightIn(min = if (root) 44.dp else 50.dp).inPage(end = if (root) 158.dp else MARGIN), Alignment.CenterStart) {
                    val style = glassText(34f, 800, leading = 1.1f)
                    // Beside the bar's buttons there's one line, and Home's greeting is a long title.
                    if (root) BasicText(title, Modifier.semantics { heading() }, style, maxLines = 1, overflow = TextOverflow.Ellipsis, autoSize = TextAutoSize.StepBased(22.sp, style.fontSize, 1.sp))
                    else Text(title, Modifier.semantics { heading() }, style = style)
                }
            }
            content()
        }
        val early = root || small
        if (stays) line(title.orEmpty(), Modifier.padding(top = edges.top))
        else Box(
            Modifier.fillMaxWidth().height(if (small) status + 14.dp else edges.top + 70.dp)
                .softEdge(here, color, if (small) status else edges.top + 44.dp) { under(state, density, if (early) 2f else 30f, if (early) 26f else 54f, first) },
        )
        beside?.back?.let { GlassButton(GlassIcons.Back, "Back", here, Modifier.padding(start = edges.start - edges.spare + 16.dp, top = edges.top), onClick = it) }
        over(here)
    }
}

/** Capsule with a solid colour that gives under the finger. */
@Composable
fun FilledButton(icon: ImageVector?, text: String?, label: String, fill: Color, ink: Color, modifier: Modifier = Modifier, height: Dp = 50.dp, onClick: () -> Unit) {
    val q = rememberPress()
    Row(
        modifier.graphicsLayer { with(q) { deform() } }.clip(Capsule).background(fill).then(q.glow).then(q.gestures).tap(label, onClick = onClick).heightIn(min = height).padding(horizontal = if (text != null) 16.dp else 0.dp),
        Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Alignment.CenterVertically,
    ) {
        if (icon != null) Glyph(icon, 20.dp, ink)
        if (text != null) Text(text, style = glassText(17f, 600, ink), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Play and Shuffle side by side, over a plain list of songs. */
@Composable
fun PlayPair(songs: List<Song>, from: String?, modifier: Modifier = Modifier) {
    val player = LocalPlayer.current
    val p = LocalPalette.current
    Row(modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
        FilledButton(GlassIcons.Play, "Play", "Play", p.fill, p.accent, Modifier.weight(1f)) { player?.play(songs, from = from) }
        FilledButton(GlassIcons.Shuffle, "Shuffle", "Shuffle", p.fill, p.accent, Modifier.weight(1f)) { player?.play(songs, shuffled = true, from = from) }
    }
}

// ---- pieces -----------------------------------------------------------------------------------

/** A section's title. [onMore] makes it a link, with its chevron. */
@Composable
fun GlassSection(title: String, onMore: (() -> Unit)? = null, trailing: @Composable RowScope.() -> Unit = {}) = Row(
    Modifier.fillMaxWidth().inPage().padding(top = 28.dp, bottom = 10.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically,
) {
    Row(Modifier.weight(1f).then(if (onMore != null) Modifier.tap("$title, show all", onClick = onMore) else Modifier), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f, fill = false).semantics { heading() }, style = glassText(22f, 700), maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (onMore != null) Glyph(GlassIcons.Forward, 15.dp, LocalPalette.current.text2)
    }
    trailing()
}

@Composable
fun <T> Carousel(items: List<T>, key: ((T) -> Any)? = null, gap: Dp = 12.dp, cell: @Composable (T) -> Unit) {
    val s = rememberLazyListState()
    val e = LocalEdges.current
    LazyRow(
        state = s, contentPadding = PaddingValues(start = e.start + MARGIN, end = e.end + MARGIN), horizontalArrangement = Arrangement.spacedBy(gap),
        flingBehavior = rememberSnapFlingBehavior(s, SnapPosition.Start),
    ) { items(items, key) { cell(it) } }
}

/** [cells] in rows of [across], each as wide as its share. Rows are keyed by their first cell. */
fun <T> LazyListScope.grid(cells: List<T>, across: Int, key: (T) -> Any, gap: Dp = 16.dp, top: Dp = 14.dp, cell: @Composable (T, Modifier) -> Unit) = items(cells.chunked(across), key = { key(it.first()) }) { row ->
    Row(Modifier.fillMaxWidth().inPage().padding(top = top), Arrangement.spacedBy(gap)) {
        row.forEach { cell(it, Modifier.weight(1f)) }
        repeat(across - row.size) { Spacer(Modifier.weight(1f)) }
    }
}

/** A hairline, from [start] past the page's edge. */
@Composable
fun Rule(start: Dp = 0.dp, color: Color = LocalPalette.current.line) = Box(Modifier.padding(start = start).fillMaxWidth().height(0.6.dp).background(color))

@Composable
fun Empty(title: String, note: String? = null, icon: ImageVector? = null, action: (@Composable () -> Unit)? = null) = Column(
    Modifier.fillMaxWidth().inPage(40.dp, 40.dp).padding(vertical = if (isShort()) 12.dp else 72.dp), Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally,
) {
    if (icon != null && !isShort()) Glyph(icon, 44.dp, LocalPalette.current.text3, Modifier.padding(bottom = 8.dp))
    Text(title, style = glassText(20f, 700), textAlign = TextAlign.Center)
    if (note != null) Text(note, style = glassText(15f, color = LocalPalette.current.text2, leading = 1.3f), textAlign = TextAlign.Center)
    if (action != null) Box(Modifier.padding(top = 10.dp)) { action() }
}

@Composable
fun Waiting() = Box(Modifier.fillMaxWidth().padding(56.dp), Alignment.Center) { Spinner(size = 30.dp) }

/** Gives a little when pressed. Tap and hold are named for screen readers. */
@Composable
fun Modifier.pressable(label: String, onHold: (() -> Unit)? = null, holdLabel: String = "Options", onTap: () -> Unit): Modifier {
    val i = remember { MutableInteractionSource() }
    val pressed by i.collectIsPressedAsState()
    val e by animateFloatAsState(if (pressed) 0.965f else 1f, swiftSpring(0.3f, 0.7f), label = "press")
    val h = LocalHapticFeedback.current
    return graphicsLayer { scaleX = e; scaleY = e }.combinedClickable(
        interactionSource = i, indication = FocusMark, onClickLabel = label, onLongClickLabel = if (onHold != null) holdLabel else null, role = Role.Button,
        onLongClick = onHold?.let { f -> { if (haptics.value) h.performHapticFeedback(HapticFeedbackType.LongPress); f() } }, hapticFeedbackEnabled = false, onClick = onTap,
    )
}

/** Bars that dance beside the song that plays. */
@Composable
fun Bars(color: Color, modifier: Modifier = Modifier, alive: Boolean) {
    val t = if (alive && inSight()) rememberInfiniteTransition(label = "bars").animateFloat(0f, 2 * PI.toFloat(), infiniteRepeatable(tween(2400, easing = LinearEasing)), label = "t") else null
    // Some 30 steps a second: each one makes the glass above blur the page again.
    val step by remember(t) { derivedStateOf { t?.let { (it.value * 12).toInt() / 12f } } }
    Canvas(modifier) {
        val w = size.width / 7f
        for (k in 0..3) {
            val h = size.height * (step?.let { 0.30f + 0.35f * (1f + sin(it * (2 + k % 3) + k * 1.7f)) } ?: 0.22f)
            drawRoundRect(color, Offset(k * 2 * w, (size.height - h) / 2), Size(w, h), CornerRadius(w / 2))
        }
    }
}

/** The mark of what's picked, over a cover. */
@Composable
internal fun BoxScope.Picked(on: Boolean, shape: CornerBasedShape) {
    if (!Selection.active) return
    val p = LocalPalette.current
    if (on) Box(Modifier.matchParentSize().clip(shape).background(Color.Black.copy(0.35f)))
    Box(Modifier.align(Alignment.BottomEnd).padding(4.dp).size(20.dp).clip(CircleShape).background(if (on) p.accent else Color.Black.copy(0.25f)).border(1.5.dp, Color.White, CircleShape), Alignment.Center) {
        if (on) Glyph(GlassIcons.Check, 11.dp, Color.White)
    }
}

// ---- albums, playlists, artists, mixes --------------------------------------------------------

private fun shapeOf(t: Tile): CornerBasedShape = if (t.kind == Kind.Artist) CircleShape else RoundedCornerShape(10.dp)

/** A cover with its title under it. Held, it lifts and opens its menu. [width] null: as wide as it's given. */
@Composable
fun TileCard(t: Tile, modifier: Modifier = Modifier, width: Dp? = if (LocalCompact.current) 132.dp else 162.dp, onOpen: (() -> Unit)? = null) {
    val nav = LocalNav.current
    val a = rememberAnchor()
    var open by remember { mutableStateOf(false) }
    val round = t.kind == Kind.Artist
    val picked = Selection.active && Selection.has(t)
    Column(
        modifier.let { if (width != null) it.width(width) else it }.pressable(
            if (Selection.active) "Select" else "Open", { if (Selection.active) Selection.toggle(t) else open = true },
        ) { if (Selection.active) Selection.toggle(t) else if (onOpen != null) onOpen() else nav.open(t) }
            .semantics(mergeDescendants = true) { if (Selection.active) selected = picked },
        horizontalAlignment = if (round) Alignment.CenterHorizontally else Alignment.Start,
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(1f).anchor(a).lifts(a)) {
            TileCover(t.kind, t.id, t.coverArt, t.mix, Modifier.fillMaxSize())
            Picked(picked, shapeOf(t))
        }
        Text(t.title, Modifier.padding(top = 7.dp), style = glassText(14f, 500), maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = if (round) TextAlign.Center else null)
        if (!round && t.subtitle.isNotBlank()) Text(t.subtitle, style = glassText(13.5f, color = LocalPalette.current.text2), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
    TileMenu(t, open, { open = false }, a) { TileCover(t.kind, t.id, t.coverArt, t.mix, Modifier.fillMaxSize()) }
}

/** The same as a row of a list. */
@Composable
fun TileRow(t: Tile, modifier: Modifier = Modifier, trailing: @Composable RowScope.() -> Unit = {}) {
    val nav = LocalNav.current
    val a = rememberAnchor()
    var open by remember { mutableStateOf(false) }
    val picked = Selection.active && Selection.has(t)
    val side = if (LocalCompact.current) 42.dp else 56.dp
    Row(
        modifier.fillMaxWidth().anchor(a).lifts(a).pressable(if (Selection.active) "Select" else "Open", { if (Selection.active) Selection.toggle(t) else open = true }) { if (Selection.active) Selection.toggle(t) else nav.open(t) }
            .semantics(mergeDescendants = true) { if (Selection.active) selected = picked }.heightIn(min = side + 12.dp),
        Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
    ) {
        Box(Modifier.size(side)) { TileCover(t.kind, t.id, t.coverArt, t.mix, Modifier.fillMaxSize(), 120); Picked(picked, shapeOf(t)) }
        Column(Modifier.weight(1f)) {
            Text(t.title, style = glassText(16.5f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (t.subtitle.isNotBlank()) Text(t.subtitle, style = glassText(13.5f, color = LocalPalette.current.text2), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        trailing()
        if (!Selection.active) Glyph(GlassIcons.Forward, 14.dp, LocalPalette.current.text3)
    }
    TileMenu(t, open, { open = false }, a) { Lifted { TileCover(t.kind, t.id, t.coverArt, t.mix, Modifier.size(side), 120); Titles(t.title, t.subtitle) } }
}

/** What's lifted off a list when a row is held. */
@Composable
private fun Lifted(content: @Composable RowScope.() -> Unit) = LocalPalette.current.let { p ->
    Row(Modifier.fillMaxSize().clip(RoundedCornerShape(22.dp)).background(if (p.dark) p.raised else p.bg).padding(horizontal = 10.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically, content)
}

@Composable
private fun RowScope.Titles(title: String, sub: String) = Column(Modifier.weight(1f)) {
    Text(title, style = glassText(17f, 600), maxLines = 1, overflow = TextOverflow.Ellipsis)
    Text(sub, style = glassText(14.5f, color = LocalPalette.current.text2), maxLines = 1, overflow = TextOverflow.Ellipsis)
}

/** Everything that can be done with an album, playlist, artist or mix without opening it. */
@Composable
fun TileMenu(t: Tile, open: Boolean, onDismiss: () -> Unit, anchor: Anchor, preview: @Composable () -> Unit) {
    val player = LocalPlayer.current
    val scope = rememberCoroutineScope()
    var adding by remember { mutableStateOf<List<Song>?>(null) }
    adding?.let { AddToPlaylist(it) { adding = null } }
    GlassMenu(open, onDismiss, anchor, preview) {
        /** Closes, fetches the songs, and then [act]s on them. */
        fun withSongs(act: (List<Song>) -> Unit) {
            onDismiss()
            // Not the card's: scrolled away, it would take this with it.
            App.it.scope.launch(Dispatchers.Main) { runCatching { songsOf(t) }.onSuccess { if (it.isEmpty()) toast("Nothing to play in ${t.title}") else act(it) }.onFailure { toast("Couldn't load ${t.title}") } }
        }
        MenuShortcuts {
            MenuShortcut("Shuffle", GlassIcons.Shuffle) { withSongs { player?.play(it, shuffled = true, from = t.title) } }
            MenuShortcut("Play next", GlassIcons.PlayNext) { withSongs { player?.playNext(it); toast("Playing next") } }
            MenuShortcut("Queue", GlassIcons.PlayLast) { withSongs { player?.enqueue(it); toast("Added to queue") } }
        }
        @Composable
        fun item(text: String, icon: ImageVector, danger: Boolean = false, act: () -> Unit) = GlassMenuItem({ Text(text) }, act, danger = danger, leading = { Icon(icon, null, Modifier.size(20.dp)) })
        item("Play", GlassIcons.Play) { withSongs { player?.play(it, from = t.title) } }
        item("Add to playlist", GlassIcons.AddToPlaylist) { withSongs { adding = it } }
        if (t.kind == Kind.Playlist) {
            val saved = t.id in Likes.playlists
            item(if (saved) "Remove from Your Library" else "Save to Your Library", if (saved) GlassIcons.HeartFill else GlassIcons.Heart) { onDismiss(); Likes.togglePlaylist(t.id) }
        }
        if (t.kind == Kind.ArtistMix || t.kind == Kind.ArtistRadio) {
            val saved = Likes.hasMix(t.kind, t.id)
            item(if (saved) "Remove from Your Library" else "Save to Your Library", if (saved) GlassIcons.HeartFill else GlassIcons.Heart) { onDismiss(); Likes.toggleMix(t) }
        }
        if (t.kind != Kind.Artist) {
            val pins by App.it.offline.pins.collectAsStateWithLifecycle()
            val pinned = Pin(t.kind, t.id) in pins
            item(if (pinned) "Remove download" else "Download", if (pinned) GlassIcons.Downloaded else GlassIcons.Download) {
                onDismiss()
                if (pinned) App.it.offline.unpin(t.kind, t.id)
                else App.it.scope.launch(Dispatchers.Main) { runCatching { App.it.api.collection(t.kind, t.id) }.onSuccess { App.it.offline.pin(it) }.onFailure { toast("Couldn't download ${t.title}") } }
            }
        }
        if (t.kind == Kind.Album || t.kind == Kind.Playlist) {
            item("Share link", GlassIcons.Share) { onDismiss(); shareLink(scope, t.id, t.title, false) }
            item("Copy link", GlassIcons.Link) { onDismiss(); shareLink(scope, t.id, t.title, true) }
        }
        MenuRule()
        if (t.kind == Kind.Playlist) item("Hide", GlassIcons.Hide) { onDismiss(); Hidden.set(listOf(t.id), true); toast("Hidden. Settings > Library brings it back") }
        item("Select", GlassIcons.Check) { onDismiss(); Selection.toggle(t) }
    }
}

// ---- songs ------------------------------------------------------------------------------------

/**
 * A song of a list, over a hairline unless it's the [last]. [number] goes in place of the cover, as in an album. A tap on
 * the song that already plays pauses it, if it does [from] here (null: from anywhere). Held, it lifts and opens its menu; dragged aside, it's queued as in Classic.
 */
@Composable
fun SongRow(song: Song, onPlay: () -> Unit, modifier: Modifier = Modifier, number: Int? = null, last: Boolean = false, note: String? = null, from: String? = null) {
    val player = LocalPlayer.current
    val p = LocalPalette.current
    val compact = LocalCompact.current
    val a = rememberAnchor()
    var open by remember { mutableStateOf(false) }
    val current = player?.song?.id == song.id
    val here = current && (from == null || player.from == from)
    val picked = Selection.active && Selection.has(song)
    val liked = !song.isExternal && Likes.isLiked(song)
    val held = Saves.state(song) == LibraryState.Held
    // Its own state only: the map changes once per song a sync downloads.
    val downloaded by remember(song.id) {
        App.it.offline.states.map { it[song.id] == Download.STATE_COMPLETED }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(App.it.offline.isDownloaded(song.id))
    val side = if (compact) 38.dp else 46.dp
    val shape = RoundedCornerShape(7.dp)
    Column(modifier.fillMaxWidth()) {
        SwipeActions(
            GlassIcons.PlayNext, GlassIcons.PlayLast, onRight = { player?.playNext(listOf(song)); toast("Playing next") }, onLeft = { player?.enqueue(listOf(song)); toast("Added to queue") },
        ) {
            Row(
                Modifier.fillMaxWidth().lifts(a).pressable(
                    if (Selection.active) "Select" else if (here && player.isPlaying) "Pause" else "Play", { if (Selection.active) Selection.toggle(song) else open = true },
                ) { if (Selection.active) Selection.toggle(song) else if (here) player.toggle() else onPlay() }
                    .semantics { listOfNotNull("Playing".takeIf { current && player.isPlaying }, "Liked".takeIf { liked }, "Downloaded".takeIf { downloaded }).let { if (it.isNotEmpty()) stateDescription = it.joinToString() }; if (Selection.active) selected = picked }
                    .inPage(end = 10.dp).anchor(a).heightIn(min = if (compact) 46.dp else if (number != null) 52.dp else 60.dp),
                Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
            ) {
                if (number != null) Box(Modifier.widthIn(min = 26.dp), Alignment.Center) {
                    if (current) Bars(p.accent, Modifier.size(15.dp, 14.dp), player.isPlaying) else Text("$number", style = glassText(16f, color = p.text2), maxLines = 1)
                    if (Selection.active) Box(Modifier.size(24.dp)) { Picked(picked, CircleShape) }
                } else Box(contentAlignment = Alignment.Center) {
                    Cover(song.coverArt, 120, Modifier.size(side), shape)
                    if (current) Box(Modifier.size(side).clip(shape).background(Color.Black.copy(0.45f)), Alignment.Center) { Bars(Color.White, Modifier.size(18.dp, 16.dp), player.isPlaying) }
                    Box(Modifier.size(side)) { Picked(picked, shape) }
                }
                Column(Modifier.weight(1f).padding(vertical = 4.dp)) {
                    Text(song.title, style = glassText(16f, color = if (current) p.accent else p.text), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (note != "" || downloaded || song.isExternal && !held) Row(verticalAlignment = Alignment.CenterVertically) {
                        if (!held) ServerMark(song)
                        if (downloaded) Glyph(GlassIcons.Downloaded, 13.dp, p.text2, Modifier.padding(end = 1.dp))
                        Text(note ?: song.artist, Modifier.padding(start = if (downloaded) 4.dp else 0.dp), style = glassText(13.5f, color = p.text2), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (held) ServerMark(song)
                }
                if (song.isExternal) SaveButton(song) else if (liked) Glyph(GlassIcons.HeartFill, 12.dp, p.accent)
                SongMoreButton(song)
            }
        }
        if (!last) Row { Spacer(Modifier.width(LocalEdges.current.start + MARGIN)); Rule(if (number != null) 38.dp else side + 12.dp) }
    }
    SongMenuAt(song, open, { open = false }, a, preview = { Lifted { Cover(song.coverArt, 120, Modifier.size(side), shape); Titles(song.title, song.artist) } })
}

/** The dots at the end of a song, which open its menu. [more] adds rows of the screen's own. */
@Composable
fun SongMoreButton(song: Song, glyph: Dp = 19.dp, color: Color = LocalPalette.current.text, more: (@Composable (close: () -> Unit) -> Unit)? = null) {
    val a = rememberAnchor()
    var open by remember { mutableStateOf(false) }
    Box(Modifier.size(38.dp, 44.dp).anchor(a).tap("Options for ${song.title}", mark = HeldDisc) { open = true }, Alignment.Center) { Glyph(GlassIcons.More, glyph, color) }
    SongMenuAt(song, open, { open = false }, a, more = more)
}

@Composable
fun SongMenuAt(of: Song, open: Boolean, onDismiss: () -> Unit, anchor: Anchor, preview: (@Composable () -> Unit)? = null, more: (@Composable (close: () -> Unit) -> Unit)? = null) {
    val song = remember(open) { of } // the one it opened on: the player may go on to another
    var pick by remember { mutableStateOf<Song?>(null) }
    val goToArtist = rememberGoToArtist()
    GlassMenu(open, onDismiss, anchor, preview) {
        SongMenuItems(song, onDismiss, { pick = song }, { goToArtist(song) }, more ?: {})
        // Held in a list is also where picking several starts.
        if (preview != null) {
            MenuRule()
            GlassMenuItem({ Text("Select") }, { onDismiss(); Selection.toggle(song) }, leading = { Icon(GlassIcons.Check, null, Modifier.size(20.dp)) })
        }
    }
    pick?.let { AddToPlaylist(listOf(it)) { pick = null } }
}
