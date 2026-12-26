package xyz.yuuki.navidroid.ui.glass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import xyz.yuuki.navidroid.Song
import xyz.yuuki.navidroid.ui.Cover
import xyz.yuuki.navidroid.ui.Likes
import xyz.yuuki.navidroid.ui.LocalNav
import xyz.yuuki.navidroid.App
import xyz.yuuki.navidroid.ui.PlayerState
import xyz.yuuki.navidroid.ui.Route
import xyz.yuuki.navidroid.ui.SaveButton

class Tab(val route: Route, val name: String, val icon: ImageVector)

/** Whether the server had Discover the last time it was asked, so that its button doesn't come in after the rest of Home. */
val hasDiscover = Kept(App.it.prefs.discovery) { App.it.prefs.discovery = it }

/** Shrunk, the bar leaves the tab in use at one end and [SEARCH] at the other. */
val TABS = listOf(
    Tab(Route.Home, "Home", GlassIcons.Home), Tab(Route.Search, "Search", GlassIcons.Search),
    Tab(Route.Library, "Library", GlassIcons.Library), Tab(Route.Playlists, "Playlists", GlassIcons.Playlist),
)
val SEARCH = TABS.indexOfFirst { it.route == Route.Search }

// iOS 27's measures, on a 402 pt wide screen.
private val SIDE = 21.dp
private val BAR = 62.dp
internal val MINI = 48.dp
private val GAP = 8.dp

// Shrunk, the three pieces part a little more from the edges and from each other.
private val SIDE_SMALL = 28.dp
private val GAP_SMALL = 14.dp
private val PILL_HEIGHT = 54.dp

/** From the bar's bottom to the mini player's top. */
val DOCK_HEIGHT = BAR + GAP + MINI

/** Two springs: the bar shrinks fast with the slightest bounce, the mini player comes down slower and without one. */
@Stable
class DockState(private val scope: CoroutineScope, private val reading: () -> Boolean) {
    val bar = Animatable(0f)
    val mini = Animatable(0f)
    var small by mutableStateOf(false)
        private set

    /** From the bottom of the screen: clear of the system's navigation. */
    var lift by mutableStateOf(SIDE)

    /** On wide screens there's no bar, and the mini player floats in the middle of the page, between these two. */
    var wide: Pair<Dp, Dp>? by mutableStateOf(null)

    /** Where height is [isShort], it's at the start, and narrow enough for what's beside it, without the heart. */
    var short by mutableStateOf(false)

    fun shrink(on: Boolean) {
        // Never with a screen reader on: what goes away couldn't be found.
        if (on == small || on && reading()) return
        small = on
        scope.launch { bar.animateTo(if (on) 1f else 0f, swiftSpring(0.32f, 0.80f)) }
        scope.launch { mini.animateTo(if (on) 1f else 0f, swiftSpring(0.45f, 1f)) }
    }

    /** It shrinks on the way down, and only comes back at the very top or when touched, not at the first step back. */
    val onScroll = object : NestedScrollConnection {
        private var sum = 0f
        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
            sum = if (consumed.y < 0f) sum + consumed.y else 0f
            // Only under the finger: a page still coasting would undo a tap on it.
            if (sum < -40f && source == NestedScrollSource.UserInput) shrink(true) else if (available.y > 0.5f) shrink(false)
            return Offset.Zero
        }
    }

    internal fun Density.liftSmall() = maxOf(SIDE_SMALL, lift).toPx()

    /** The mini player on a screen of [size]. */
    fun Density.miniRect(size: Size): Rect {
        wide?.let { (start, end) ->
            val room = size.width - start.toPx() - end.toPx()
            val w = minOf(room - 32.dp.toPx(), (if (short) 248.dp else 460.dp).toPx())
            return Rect(Offset(start.toPx() + if (short) 16.dp.toPx() else (room - w) / 2, size.height - lift.toPx() - WIDE_MINI.toPx()), Size(w, WIDE_MINI.toPx()))
        }
        val x = mix(SIDE.toPx(), (SIDE_SMALL + MINI + GAP_SMALL).toPx(), bar.value)
        val bottom = mix((lift + BAR + GAP).toPx(), liftSmall(), mini.value)
        return Rect(Offset(x, size.height - bottom - MINI.toPx()), Size(size.width - 2 * x, MINI.toPx()))
    }

    /** From the bottom of the screen to the top of all this, for what floats right above; [playing]: the mini player is there. */
    fun Density.top(playing: Boolean): Float = when {
        playing -> Size(1000f, 0f).let { -miniRect(it).top }
        wide != null -> lift.toPx()
        else -> mix((lift + BAR).toPx(), liftSmall() + MINI.toPx(), bar.value)
    }
}

internal val WIDE_MINI = 56.dp

/** The shell's dock, for what a page floats above it. */
val LocalDock = staticCompositionLocalOf<DockState?> { null }

/**
 * Tab bar, search drop and mini player: one glass that parts and melts together. [open] is how far the player has grown
 * out of the mini, and [away] how far everything is off the bottom, for the bar of a selection.
 */
@Composable
fun BoxScope.Dock(
    state: DockState, tab: Int, left: Int, size: Size, behind: Backdrop, player: PlayerState?, open: () -> Float, away: () -> Float,
    onTab: (Int) -> Unit, onOpen: () -> Unit, onPull: (Float) -> Unit, onLetGo: (Float) -> Unit,
) {
    val p = LocalPalette.current
    // Over a dark cover the light glass goes grey, so the colour of the tab in use is darker than on a page.
    val ink = if (p.dark) p.accent else remember(p.accent) { readable(p.accent, false, 5f) }
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val pane = rememberLayerBackdrop()
    val copy = rememberLayerBackdrop()
    val last = TABS.lastIndex
    val pill = with(density) { ((size.width - 2 * SIDE.toPx() - GAP.toPx()) / TABS.size).toDp().coerceIn(77.dp, 112.dp) }
    val step = with(density) { (size.width - 2 * SIDE.toPx() - GAP.toPx() - pill.toPx()) / last }
    val pick by rememberUpdatedState(onTab)
    val now by rememberUpdatedState(tab)
    val tick = rememberTick()
    val lens = remember(step) {
        val half = with(density) { (4.dp + pill / 2).toPx() }
        LensDrag(
            scope, tab.toFloat(), 0f..last.toFloat(), pressedScale = 80f / 54f, pressedScaleX = 1.18f, onStart = { follow((it.x - half) / step) },
            onRelease = { target.roundToInt().let { travel(it.toFloat()); tick(); pick(it) } }, onCancel = { travel(now.toFloat()) }, stays = true,
            onMove = { d -> follow(target + d.x / step) },
        )
    }
    LaunchedEffect(tab, lens) { lens.settle(tab) }
    val nav = LocalNav.current
    val current = rememberPress()
    val search = rememberPress()
    val mini = rememberPress()
    val song = player?.song
    val lift = state.lift
    fun Density.down() = (ramp(0f, 0.45f, open()) + away()) * 190.dp.toPx()

    Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(DOCK_HEIGHT + lift + 24.dp)) {
        // 1. All the glass in one pass.
        Box(Modifier.fillMaxSize().drops(behind, pane) { t ->
            val b = state.bar.value
            val h = mix(BAR.toPx(), MINI.toPx(), b)
            val side = mix(SIDE.toPx(), SIDE_SMALL.toPx(), b)
            val y = t.height - mix(lift.toPx(), state.run { liftSmall() }, b) - h + down()
            val grow = 16.dp.toPx() * lens.pressure
            val w = mix(t.width - 2 * SIDE.toPx(), MINI.toPx(), b)
            light = lens.pressure * 0.6f
            finger = Offset(SIDE.toPx() + (4.dp + pill / 2).toPx() + lens.value * step, y + h / 2)
            drop(side - grow / 2, y - grow * 0.09f, w + grow, h + grow * 0.18f, press = current)
            drop(t.width - side - h, y, h, h, press = search)
            if (song != null && open() < 0.02f) state.run { miniRect(size) }.let { drop(it.left, it.top - (size.height - t.height) + away() * 190.dp.toPx(), it.width, it.height, press = mini) }
            // They only pull at each other while moving: at rest each piece is its own.
            merge = 34.dp.toPx() * (sin(PI.toFloat() * b.coerceIn(0f, 1f)).coerceAtLeast(0f) + sin(PI.toFloat() * state.mini.value.coerceIn(0f, 1f)) * 0.5f).coerceAtMost(1f)
        })

        // 2. The tabs.
        Box(Modifier.fillMaxSize().graphicsLayer { translationY = down() }) {
            val place = Modifier.align(Alignment.BottomStart).padding(start = SIDE + 4.dp, bottom = lift + 4.dp)
            Box(place.graphicsLayer {
                translationX = lens.value * step
                alpha = (1f - lens.pressure) * (1f - ramp(0f, 0.25f, state.bar.value))
            }.clip(Capsule).size(pill, PILL_HEIGHT).background(if (p.dark) Color.Black.copy(0.34f) else Color(0xFF8E8E93).copy(0.16f)))
            TabRow(state, tab, left, step, pill, { lerp(ink, p.text, lens.pressure) }, press = { if (it == SEARCH) search else current }, onTap = onTab)
            if (state.small) {
                // Keep both targets on their drops even while the icons are fading between positions.
                @Composable
                fun SmallTab(i: Int, at: Alignment, q: Press) {
                    Box(Modifier.align(at).padding(horizontal = SIDE_SMALL).padding(bottom = maxOf(SIDE_SMALL, lift)).size(MINI)
                        .then(q.gestures).tap(TABS[i].name, Role.Tab) {
                            if (i == tab && nav.stack.size == 1) state.shrink(false) else onTab(i)
                        }.semantics { selected = i == tab })
                }
                SmallTab(left, Alignment.BottomStart, current)
                SmallTab(SEARCH, Alignment.BottomEnd, search)
            } else {
                // A copy in the accent colour, only seen through the lens.
                Box(Modifier.fillMaxSize().clearAndSetSemantics {}.alpha(0f).layerBackdrop(copy)) { TabRow(state, tab, left, step, pill, { p.accent }, 1.18f, onTap = null) }
                Box(Modifier.align(Alignment.BottomCenter).padding(horizontal = SIDE).padding(bottom = lift).fillMaxWidth().height(BAR).then(lens.gestures))
                Box(place.graphicsLayer { translationX = lens.value * step; alpha = ramp(0f, 0.12f, lens.pressure) }
                    .lensOf(rememberCombinedBackdrop(behind, pane, copy), lens, Color.Transparent, thickness = 11.dp, strength = 15.dp).size(pill, PILL_HEIGHT))
            }
        }

        // 3. The mini player.
        if (player != null && song != null) Mini(state, player, song, Modifier.inRect { state.run { miniRect(size) }.translate(0f, (DOCK_HEIGHT + lift + 24.dp).toPx() - size.height + away() * 190.dp.toPx()) }, open, onOpen, onPull, onLetGo, mini)
    }
}

/** The mini player's content and gestures; the glass under it is drawn by whoever places it. */
@Composable
internal fun Mini(state: DockState, player: PlayerState, song: Song, modifier: Modifier, open: () -> Float, onOpen: () -> Unit, onPull: (Float) -> Unit, onLetGo: (Float) -> Unit, press: Press = rememberPress()) {
    val scope = rememberCoroutineScope()
    val pull = rememberDraggableState { onPull(it) }
    // Sideways goes to another song: what's shown leaves on one side and comes in from the other.
    val slide = remember { Animatable(0f) }
    var width by remember { mutableStateOf(1f) }
    val sides = rememberDraggableState { d -> scope.launch { slide.snapTo(slide.value + d) } }
    fun go(to: Int) = scope.launch {
        if (to != 0) {
            // Touched again halfway, the song still changes.
            try { slide.animateTo(to * width * 0.75f, tween(120, easing = FastOutLinearInEasing)) } finally { if (to < 0) player.c.seekToNextMediaItem() else player.c.seekToPreviousMediaItem() }
            slide.snapTo(-to * width * 0.75f)
        }
        slide.animateTo(0f, swiftSpring(0.32f, 0.85f))
    }
    fun letGo(v: Float) = go(
        when {
            (slide.value < -width * 0.22f || v < -1200f) && player.c.hasNextMediaItem() -> -1
            (slide.value > width * 0.22f || v > 1200f) && player.c.hasPreviousMediaItem() -> 1
            else -> 0
        },
    )
    Box(
        modifier.layout { m, c -> val q = m.measure(c); width = q.width.toFloat(); layout(q.width, q.height) { q.place(0, 0) } }.graphicsLayer { alpha = if (open() > 0.02f) 0f else 1f }
            .draggable(pull, Orientation.Vertical, onDragStopped = { onLetGo(it) }).draggable(sides, Orientation.Horizontal, onDragStopped = { letGo(it) })
            .graphicsLayer { with(press) { deform() } }.clip(Capsule).then(press.gestures)
            .tap("Open the player: ${song.title}, ${if (player.failed) "can't play, tap play to retry" else song.artist}", onClick = onOpen),
    ) { MiniContent(state, player, song, onNext = { if (player.c.hasNextMediaItem() && !player.failed) go(-1) else player.skip(true) }) { slide.value } }
}

/** Where the cover is in the mini player: the big one flies out of it. */
internal val MINI_ART = 30.dp
internal val MINI_INSET = 16.dp

@Composable
internal fun MiniContent(state: DockState, player: PlayerState, song: Song, withArt: Boolean = true, onNext: () -> Unit = {}, slide: () -> Float) {
    // The capsule can't grow, so its text grows only a little.
    val density = LocalDensity.current
    fun fixed(size: Float) = with(density) { size.dp.toSp().value * fontScale.coerceIn(1f, 1.15f) }
    val p = LocalPalette.current
    val art = if (state.wide != null) MINI_ART + 6.dp else MINI_ART
    Row(Modifier.fillMaxSize().padding(start = MINI_INSET, end = 6.dp), Arrangement.spacedBy(9.dp), Alignment.CenterVertically) {
        fun Modifier.slides() = graphicsLayer { translationX = slide(); alpha = 1f - (abs(slide()) / (size.width + 120.dp.toPx())).coerceAtMost(1f) }
        if (withArt) Cover(song.coverArt, 120, Modifier.slides().size(art), RoundedCornerShape(7.dp)) else Spacer(Modifier.size(art))
        Column(Modifier.weight(1f).slides().clearAndSetSemantics {}) {
            Text(song.title, style = glassText(fixed(14f), 600, leading = 1.18f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(if (player.failed) "Can't play · Tap play to retry" else song.artist, style = glassText(fixed(12f), color = p.text.copy(alpha = 0.62f), leading = 1.18f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        // Down in the phone's row there's only room for play, as in iOS.
        val row = state.wide == null
        fun Modifier.goes() = layout { m, c ->
            val q = if (row) 1f - ramp(0f, 0.5f, state.bar.value) else 1f
            val b = m.measure(c)
            layout((b.width * q).roundToInt(), b.height) { b.placeWithLayer(0, 0) { alpha = q } }
        }
        if (!state.short) Box(Modifier.goes()) {
            if (song.isExternal) SaveButton(song, 22.dp) else {
                val liked = Likes.isLiked(song)
                Box(Modifier.size(38.dp, 44.dp).tap(if (liked) "Unlike" else "Like", mark = HeldDisc, enabled = !(row && state.small)) { Likes.toggle(song) }, Alignment.Center) {
                    Glyph(if (liked) GlassIcons.HeartFill else GlassIcons.Heart, 20.dp, if (liked) p.accent else p.text)
                }
            }
        }
        Box(Modifier.size(40.dp, 44.dp).tap(if (player.isPlaying) "Pause" else "Play", mark = HeldDisc, onClick = player::toggle), Alignment.Center) {
            if (player.loading) Spinner(Modifier.size(22.dp)) else Glyph(if (player.isPlaying) GlassIcons.Pause else GlassIcons.Play, 23.dp)
        }
        Box(Modifier.goes()) { Box(Modifier.size(40.dp, 44.dp).tap("Next", mark = HeldDisc, enabled = !(row && state.small), onClick = onNext), Alignment.Center) { Glyph(GlassIcons.Next, 25.dp) } }
    }
}

@Composable
private fun TabRow(state: DockState, tab: Int, left: Int, step: Float, pill: Dp, accent: () -> Color, scale: Float = 1f, press: ((Int) -> Press)? = null, onTap: ((Int) -> Unit)?) {
    val density = LocalDensity.current
    val last = TABS.lastIndex
    val p = LocalPalette.current
    Box(Modifier.fillMaxSize()) {
        TABS.forEachIndexed { i, t ->
            // Shrunk, only the tab in use and Search stay.
            val stays = i == left || i == SEARCH
            // Search would cross the mini, and any tab after it would cross Search. Change ends only at zero opacity.
            val jumps = i == SEARCH || i == left && i > SEARCH
            val q = if (stays) press?.invoke(i) else null
            val ink = if (onTap == null) accent() else p.text
            Column(
                Modifier.align(Alignment.BottomStart).padding(start = SIDE + 4.dp, bottom = state.lift + 4.dp).graphicsLayer {
                    val b = state.bar.value
                    val centre = if (i == SEARCH) size.width / 2 + last * step + (pill / 2 + 4.dp - MINI / 2 - (SIDE_SMALL - SIDE)).toPx() else (MINI / 2 - 4.dp + SIDE_SMALL - SIDE).toPx()
                    if (q != null) with(q) { deform(Size(MINI.toPx(), MINI.toPx())) } else { scaleX = scale; scaleY = scale }
                    val out = 1f - ramp(0f, 0.32f, b)
                    val across = when { !stays -> b * 0.6f; !jumps -> b; out > 0f -> 0f; else -> 1f }
                    translationX += mix(i * step, centre - size.width / 2, across)
                    translationY += mix(0f, (BAR - MINI).toPx() / 2 - (state.run { liftSmall() } - state.lift.toPx()), b)
                    alpha = if (jumps) out + ramp(0.32f, 0.85f, b) else if (stays) 1f else out
                    if (onTap != null && i == tab) {
                        val color = accent()
                        colorFilter = ColorFilter.tint(if (p.dark && q != null) lerp(color, Color.White, q.progress * 0.4f) else color)
                    }
                }.size(pill, PILL_HEIGHT).then(
                    if (onTap == null || state.small) Modifier.clearAndSetSemantics {}
                    // With the bar out the lens, which is above, takes the touches; this is for screen readers and keyboards.
                    else Modifier.tap(t.name, Role.Tab) { onTap(i) }.semantics { selected = i == tab },
                ),
                Arrangement.Center, Alignment.CenterHorizontally,
            ) {
                Glyph(t.icon, 25.dp, ink, Modifier.graphicsLayer { translationY = state.bar.value * 6.5.dp.toPx() })
                BasicText(
                    t.name, Modifier.graphicsLayer { alpha = 1f - ramp(0f, 0.35f, state.bar.value) }.padding(top = 1.dp).height(13.dp).clearAndSetSemantics {},
                    glassText(with(density) { 10.dp.toSp().value }, 600, ink), maxLines = 1,
                )
            }
        }
    }
}
