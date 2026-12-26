package xyz.yuuki.navidroid.ui.glass

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.media.AudioManager
import android.media.MediaRouter2
import android.os.Build
import android.view.accessibility.AccessibilityManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.ScrollAxisRange
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.scrollBy
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.semantics.verticalScrollAxisRange
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.media3.common.Player
import coil3.imageLoader
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlin.coroutines.coroutineContext
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import xyz.yuuki.navidroid.App
import xyz.yuuki.navidroid.Jam
import xyz.yuuki.navidroid.LyricLine
import xyz.yuuki.navidroid.Lyrics
import xyz.yuuki.navidroid.Song
import xyz.yuuki.navidroid.ui.Cover
import xyz.yuuki.navidroid.ui.JamPill
import xyz.yuuki.navidroid.ui.JamSheet
import xyz.yuuki.navidroid.ui.Likes
import xyz.yuuki.navidroid.ui.NewPlaylist
import xyz.yuuki.navidroid.ui.PlaybackStatus
import xyz.yuuki.navidroid.ui.PlayerMenu
import xyz.yuuki.navidroid.ui.PlayerState
import xyz.yuuki.navidroid.ui.QueueUi
import xyz.yuuki.navidroid.ui.Queued
import xyz.yuuki.navidroid.ui.Record
import xyz.yuuki.navidroid.ui.SaveButton
import xyz.yuuki.navidroid.ui.ServerMark
import xyz.yuuki.navidroid.ui.WithPalette
import xyz.yuuki.navidroid.ui.coverRequest
import xyz.yuuki.navidroid.ui.formatTime
import xyz.yuuki.navidroid.ui.isWide
import xyz.yuuki.navidroid.ui.largeControls
import xyz.yuuki.navidroid.ui.moves
import xyz.yuuki.navidroid.ui.nowPlayingStyle
import xyz.yuuki.navidroid.ui.queueKeys
import xyz.yuuki.navidroid.ui.rememberCoverColor
import xyz.yuuki.navidroid.ui.rememberGoToArtist
import xyz.yuuki.navidroid.ui.rememberLoad
import xyz.yuuki.navidroid.ui.rememberPosition
import xyz.yuuki.navidroid.ui.rememberQueueUi

enum class Panel { Lyrics, Queue }

/** How far the player is out of the mini, and what it shows. */
@Stable
class PlayerSheet(private val scope: CoroutineScope, open: Boolean) {
    val p = Animatable(if (open) 1f else 0f)
    /** How far down it has been dragged. */
    var pull by mutableFloatStateOf(0f)
        private set
    /** 0 the big cover, 1 lyrics or queue. */
    val mode = Animatable(0f)
    var panel by mutableStateOf<Panel?>(null)
        private set
    var last by mutableStateOf(Panel.Lyrics)
        private set
    val isOpen by derivedStateOf { p.targetValue > 0.5f }
    val visible by derivedStateOf { p.value > 0.001f || p.targetValue > 0f }
    val covers by derivedStateOf { p.value >= 1f && pull == 0f }
    private var back: Job? = null

    fun open() { scope.launch { p.animateTo(1f, swiftSpring(0.36f, 1f)) } }
    fun close(v: Float = 0f) {
        if (p.value == 0f) return
        scope.launch { p.animateTo(0f, swiftSpring(0.31f, 0.92f), -v); pull = 0f; panel = null; mode.snapTo(0f) }
    }
    fun pullFromMini(d: Float) { scope.launch { p.snapTo((p.value - d / 1700f).coerceIn(0f, 1f)) } }
    fun letGoFromMini(v: Float) { if (v < -400f || (p.value > 0.3f && v < 400f)) open() else close() }
    fun pull(d: Float) { back?.cancel(); pull = (pull + d).coerceAtLeast(0f) }
    fun letGo(v: Float, height: Float) {
        if (v > 1500f || (pull > height * 0.2f && v > -300f)) close(v / height)
        else back = scope.launch { animate(pull, 0f, v, swiftSpring(0.4f, 0.9f, 0.5f)) { x, _ -> pull = x.coerceAtLeast(0f) } }
    }
    fun show(x: Panel) {
        val away = panel == x
        panel = if (away) null else x
        if (!away) last = x
        scope.launch { mode.animateTo(if (away) 0f else 1f, swiftSpring(0.5f, 0.86f)) }
    }
}

private data class RectShape(val r: Rect, val radius: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density) = Outline.Rounded(RoundRect(r, CornerRadius(radius)))
}

private val SIDE = 32.dp

/** The size of the words over the cover. */
private const val SAYS = 12.5f

/** Where everything goes, for the size of the screen: one column, or two panes when it's wider than tall. */
private class Places(val size: Size, val density: Density, val edges: Edges, val safeBottom: Dp, val wide: Boolean, val large: Boolean) {
    val w = with(density) { size.width.toDp() }
    val h = with(density) { size.height.toDp() }
    val top = edges.top
    val short = h < if (wide) 440.dp else 560.dp
    private val extra = if (large) 40.dp else 0.dp
    val volume = !short || wide && h - safeBottom >= 338.dp + extra
    val block = if (!short) 402.dp + extra else if (volume) 338.dp + extra else 314.dp + extra
    val columnWidth = if (wide) minOf(w / 2 - 12.dp, 460.dp) else minOf(w, 600.dp)
    val columnLeft = if (wide) w / 2 + (w / 2 - columnWidth) / 2 - 8.dp else (w - columnWidth) / 2
    val columnTop = if (wide) ((h - block) / 2 + 6.dp).coerceIn(0.dp, (h - safeBottom - block).coerceAtLeast(0.dp)) else h - block - (safeBottom - 21.dp).coerceAtLeast(0.dp)
    val small = if (wide) 56.dp else 72.dp
    /** From the bar to the small cover. */
    val drop = 33.dp
    /** Where the words over the cover start, and where the cover can: it keeps clear of them whatever the size of the text. */
    val saysAt = if (wide) 30.dp else top + 11.dp
    private val clear = saysAt + with(density) { SAYS.sp.toDp() } * 1.4f + 12.dp
    val side = (if (wide) minOf(w / 2 - 72.dp - edges.end, h + 12.dp - clear * 2) else minOf(columnWidth - 48.dp, columnTop - 14.dp - clear)).coerceAtLeast(40.dp)
    /** Too short for lyrics or the queue over the controls, as in a split screen: there they take their place. */
    val cramped = !wide && columnTop < top + 160.dp
    /** Two panes in half a screen: the buttons need all the width there is. */
    val tight = columnWidth < 300.dp
    val bigCentre = if (wide) (w / 2 - 12.dp) / 2 + 12.dp to h / 2 + 6.dp else w / 2 to (clear + columnTop - 14.dp) / 2
    val smallAt = if (wide) columnLeft + SIDE to columnTop + 2.dp else columnLeft + SIDE to top + drop
}

/** The whole player: a sheet that grows out of the mini, one cover that flies between both, lyrics and the queue. */
@Composable
fun GlassPlayer(s: PlayerSheet, dock: DockState, p: PlayerState, behind: Backdrop, size: Size) {
    if (!s.visible) return
    val song = p.song ?: return
    val edges = LocalEdges.current
    val density = LocalDensity.current
    val wide = size.width > maxOf(size.height, with(density) { 560.dp.toPx() }) // half a phone's screen has no room for two panes
    val at = remember(size, density, edges, dock.lift, wide, largeControls) { Places(size, density, edges, dock.lift, wide, largeControls) }
    val mini = LocalPalette.current
    val palette = remember(mini.accent) { Palette(true, readable(mini.accent, true, OVER_COLOUR)) }
    val lyrics = rememberLoad("lyrics:${song.id}") { App.it.api.lyrics(song.id) }
    BackHandler(s.isOpen) { s.panel?.let(s::show) ?: s.close() }
    // Lyrics first: they open by themselves, once each time the player does. A song without any shows its cover, and the next with them opens them again.
    var shownOnce by remember { mutableStateOf(false) }
    val overlays = LocalOverlays.current
    LaunchedEffect(s.isOpen, lyrics.data != null, lyrics.loading) {
        if (!s.isOpen) shownOnce = false
        else if (nowPlayingStyle == 2) {
            snapshotFlow { overlays?.any == true }.first { !it } // a menu or a sheet would go with the header it was opened from
            if (lyrics.data != null) { if (!shownOnce) { shownOnce = true; if (s.panel == null) s.show(Panel.Lyrics) } }
            else if (!lyrics.loading && s.panel == Panel.Lyrics) { s.show(Panel.Lyrics); shownOnce = false }
        }
    }
    val early by remember(s) { derivedStateOf { s.p.value < 0.45f } }
    val background = rememberLayerBackdrop()

    WithPalette(palette) {
        Box(Modifier.fillMaxSize().let { if (s.isOpen) it.pointerInput(Unit) { detectTapGestures { } }.semantics { paneTitle = "Now playing" } else it }) {
            val w = size.width
            val h = size.height
            fun small(): Rect = with(density) { dock.run { miniRect(size) } }
            fun sheet() = mix(small(), Rect(0f, s.pull, w, h + s.pull), s.p.value.coerceIn(0f, 1f))
            fun radius() = with(density) {
                val q = s.p.value.coerceIn(0f, 1f)
                mix(small().height / 2, SCREEN_RADIUS.toPx(), q) * (1f - ramp(0.97f, 1f, q) * (1f - (s.pull / 24.dp.toPx()).coerceAtMost(1f)))
            }

            // The mini's glass grows and, right away, gives way to the cover's colour.
            if (early) WithPalette(mini) {
                Box(Modifier.inRect { sheet() }.glass(behind, remember { liveRadius(::radius) }, tint = miniTint)) {
                    Box(Modifier.fillMaxWidth().height(if (dock.wide != null) WIDE_MINI else MINI).graphicsLayer { alpha = 1f - ramp(0f, 0.2f, s.p.value) }.clearAndSetSemantics {}) { MiniContent(dock, p, song, withArt = false) { 0f } }
                }
            }
            Box(Modifier.fillMaxSize().graphicsLayer { alpha = ramp(0.02f, 0.30f, s.p.value); clip = true; shape = RectShape(sheet(), radius()) }) {
                Box(Modifier.fillMaxSize().layerBackdrop(background).livingBackground(song.coverArt, liveBackground.value && s.isOpen && p.isPlaying))
            }

            // The content, cut to the sheet while it grows.
            val pull = rememberDraggableState(s::pull)
            Box(Modifier.fillMaxSize().graphicsLayer {
                alpha = ramp(0.45f, 0.9f, s.p.value)
                val q = sheet(); val e = q.width / w
                translationX = q.left; translationY = q.top; scaleX = e; scaleY = e; transformOrigin = TransformOrigin(0f, 0f)
                clip = true; shape = RectShape(Rect(0f, 0f, w, q.height / e), radius() / e)
            }) {
                val drag = Modifier.draggable(pull, Orientation.Vertical, onDragStopped = { s.letGo(it, h) })
                Content(s, p, song, lyrics.data, lyrics.loading, at, drag, background)
                Box(
                    Modifier.align(Alignment.TopCenter).then(drag).tap("Close the player", onClick = s::close).padding(start = 20.dp, top = if (wide) 8.dp else at.top + 3.dp, end = 20.dp, bottom = 10.dp)
                        .background(Color.White.copy(0.45f), Capsule).size(60.dp, 4.dp),
                )
            }

            Art(s, p, song, at, small = ::small, wide = dock.wide != null, Modifier.draggable(pull, Orientation.Vertical, enabled = s.isOpen, onDragStopped = { s.letGo(it, h) }))
        }
    }
}

/** The cover: a single picture that flies between the mini, the middle and the corner. Dragged aside, it changes song. */
@Composable
private fun Art(s: PlayerSheet, p: PlayerState, song: Song, at: Places, small: () -> Rect, wide: Boolean, drag: Modifier) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val vinyl = nowPlayingStyle == 1
    val rest by animateFloatAsState(if (p.isPlaying || p.loading) 1f else if (vinyl) 0.9f else 0.76f, swiftSpring(0.48f, 0.6f), label = "rest")
    val slide = remember { Animatable(0f) }
    val sides = rememberDraggableState { d -> scope.launch { slide.snapTo(slide.value + d) } }
    fun place(): Rect = with(density) {
        val m = small().let { r -> val a = (if (wide) MINI_ART + 6.dp else MINI_ART).toPx(); Rect(Offset(r.left + MINI_INSET.toPx(), r.center.y - a / 2), Size(a, a)) }
        val g = at.side.toPx() * rest
        val big = Rect(Offset(at.bigCentre.first.toPx() - g / 2 + slide.value * (1f - s.mode.value), at.bigCentre.second.toPx() - g / 2), Size(g, g))
        val corner = Rect(Offset(at.smallAt.first.toPx(), at.smallAt.second.toPx()), Size(at.small.toPx(), at.small.toPx()))
        mix(m, mix(big, corner, s.mode.value).translate(0f, s.pull), s.p.value.coerceIn(0f, 1.04f))
    }
    Box(
        Modifier.size(at.side).graphicsLayer {
            val a = place(); val e = a.width / size.width
            transformOrigin = TransformOrigin(0f, 0f); translationX = a.left; translationY = a.top; scaleX = e; scaleY = e
            if (at.side < 72.dp) alpha = maxOf(1f - ramp(0.5f, 1f, s.p.value), s.mode.value).coerceIn(0f, 1f) // a stamp over the controls says nothing
            // The record is round; it squares into the cover as it goes to the corner or the mini.
            val round = if (vinyl) ramp(0.5f, 1f, s.p.value) * (1f - s.mode.value.coerceIn(0f, 1f)) else 0f
            shape = RoundedCornerShape(mix(mix(7f, 12f, s.p.value.coerceIn(0f, 1f)).dp.toPx() / e, size.width / 2, round).coerceAtLeast(0f)); clip = true
            shadowElevation = 28.dp.toPx() * ramp(0.3f, 1f, s.p.value) * (1f - s.mode.value).coerceIn(0f, 1f); spotShadowColor = Color.Black; ambientShadowColor = Color.Black
        }.then(drag).draggable(sides, Orientation.Horizontal, enabled = s.isOpen && s.panel == null, onDragStopped = { v ->
            val room = with(density) { at.side.toPx() }
            scope.launch {
                val to = when {
                    (slide.value < -room * 0.25f || v < -1400f) && p.c.hasNextMediaItem() -> -1
                    (slide.value > room * 0.25f || v > 1400f) && p.c.hasPreviousMediaItem() -> 1
                    else -> 0
                }
                if (to != 0) {
                    try { slide.animateTo(to * room * 1.2f, swiftSpring(0.2f, threshold = 1f), v) } finally { if (to < 0) p.c.seekToNextMediaItem() else p.c.seekToPreviousMediaItem() }
                    slide.snapTo(-to * room * 1.2f)
                }
                slide.animateTo(0f, swiftSpring(0.36f, 0.86f))
            }
        }).let { if (s.panel != null) it.tap("Back to the cover") { s.panel?.let(s::show) } else it },
    ) {
        Crossfade(song.coverArt, animationSpec = tween(350), label = "cover") { Cover(it, 1000, Modifier.fillMaxSize(), RoundedCornerShape(0.dp)) }
        if (vinyl) Record(song.coverArt, p.isPlaying && s.isOpen && s.panel == null, Modifier.fillMaxSize().graphicsLayer { alpha = ramp(0.6f, 1f, s.p.value) * (1f - s.mode.value.coerceIn(0f, 1f)) })
    }
}

@Composable
private fun Content(s: PlayerSheet, p: PlayerState, song: Song, lyrics: Lyrics?, loading: Boolean, at: Places, drag: Modifier, behind: Backdrop) {
    val ctx = LocalContext.current
    var touch by remember { mutableIntStateOf(0) }
    var hands by remember { mutableIntStateOf(0) }
    val holding by remember { derivedStateOf { hands > 0 } }
    val hold: (Boolean) -> Unit = { hands += if (it) 1 else -1 }
    var hidden by remember { mutableStateOf(false) }
    // Its sheet is not among the controls: those leave by themselves.
    var jam by remember { mutableStateOf(false) }
    if (jam) JamSheet { jam = false }
    val goToArtist = rememberGoToArtist { s.close() }
    // With the lyrics up the controls leave by themselves, and a touch brings them back; never with a screen reader on.
    val reader = remember { ctx.getSystemService(AccessibilityManager::class.java) }
    LaunchedEffect(s.panel, touch, holding, p.isPlaying, song.id, lyrics?.synced, at.wide) {
        hidden = false
        if (!holding && !at.wide && s.panel == Panel.Lyrics && p.isPlaying && lyrics?.synced == true && !reader.isTouchExplorationEnabled) { delay(5000); hidden = true }
    }
    val out by animateFloatAsState(if (hidden || at.cramped && s.panel != null) 1f else 0f, swiftSpring(0.55f, 1f), label = "controls")
    // Out of sight they are removed: transparent, they would still take the lyrics' touches.
    val gone by remember { derivedStateOf { out > 0.98f } }
    val large = at.large
    val panelUp by remember(s) { derivedStateOf { s.mode.value > 0.01f || s.panel != null } }

    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxWidth().height(at.top + at.drop + at.small).then(drag))
        // Where it plays from, over the big cover.
        Text(
            "Playing from ${p.from ?: song.album}", Modifier.align(Alignment.TopStart).padding(top = at.saysAt).padding(horizontal = 40.dp).let { if (at.wide) it.width(at.w / 2 - 80.dp) else it.fillMaxWidth() }
                .graphicsLayer { alpha = 1f - ramp(0f, 0.4f, s.mode.value) },
            style = glassText(SAYS, 600, Color.White.copy(0.62f)), textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )

        if (panelUp) {
            if (!at.wide) Row(
                Modifier.absoluteOffset(at.columnLeft + SIDE + at.small + 12.dp, at.top + at.drop).width(at.columnWidth - SIDE * 2 - at.small - 12.dp).height(at.small).graphicsLayer { alpha = ramp(0.6f, 1f, s.mode.value) },
                Arrangement.spacedBy(6.dp), Alignment.CenterVertically,
            ) { Titles(p, song, Modifier.weight(1f), 17f) { goToArtist(song) }; TitleButtons(p, song) }
            val panel = if (at.wide) Modifier.absoluteOffset(12.dp, 0.dp).width(at.w / 2 - 12.dp).fillMaxSize().padding(top = 20.dp)
            else Modifier.absoluteOffset(at.columnLeft, 0.dp).width(at.columnWidth).fillMaxSize().padding(top = at.top + at.drop + at.small + 8.dp)
            Box(panel.graphicsLayer {
                alpha = ramp(0.45f, 1f, s.mode.value); translationY = (1f - s.mode.value) * 60.dp.toPx(); compositingStrategy = CompositingStrategy.Offscreen
            }.drawWithContent {
                drawContent()
                val end = if (at.wide) size.height else size.height - mix((at.h - at.columnTop - 72.dp).toPx(), 0f, out)
                drawRect(Brush.verticalGradient(0f to Color.Transparent, (if (s.last == Panel.Lyrics) 26.dp else 14.dp).toPx() / size.height to Color.Black), blendMode = BlendMode.DstIn)
                drawRect(Brush.verticalGradient(listOf(Color.Black, Color.Transparent), end - 70.dp.toPx(), end), blendMode = BlendMode.DstIn)
            }) {
                if (s.last == Panel.Lyrics) LyricsPanel(p, song, lyrics, loading, Modifier.fillMaxSize()) { touch++ }
                else QueuePanel(p, song, PaddingValues(top = 14.dp, bottom = if (at.wide || at.cramped) 60.dp else at.h - at.columnTop - 10.dp))
            }
        }

        // Play / pause, seek, volume and the three switches.
        if (!gone) Column(Modifier.absoluteOffset(at.columnLeft, at.columnTop).width(at.columnWidth).height(at.block).padding(horizontal = SIDE).graphicsLayer { translationY = out * 40.dp.toPx(); alpha = 1f - ramp(0f, 0.7f, out) }) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 58.dp).then(if (s.panel == null) drag else Modifier).graphicsLayer { alpha = if (at.wide) 1f else 1f - ramp(0f, 0.4f, s.mode.value) },
                Arrangement.spacedBy(6.dp), Alignment.CenterVertically,
            ) {
                // Beside the cover once it has come to this corner.
                if (at.wide) Spacer(Modifier.layout { m, _ ->
                    val w = ((at.small + 6.dp) * s.mode.value.coerceIn(0f, 1f)).roundToPx()
                    val q = m.measure(Constraints.fixed(w, 0)); layout(w, 0) { q.place(0, 0) }
                })
                val here = at.wide || s.panel == null
                Titles(p, song, Modifier.weight(1f).then(if (here) Modifier else Modifier.clearAndSetSemantics {}), if (large) 25f else 20f, here) { goToArtist(song) }
                if (here && !(at.tight && s.panel != null)) TitleButtons(p, song, large) // no room beside the small cover
            }
            Spacer(Modifier.height(if (at.short) 6.dp else 14.dp))
            key(song.id, p.index) { Seek(p, song, large, behind, hold) { touch++ } }
            val transport = if (at.short && at.volume) { if (large) 90.dp else 72.dp } else if (large) 116.dp else 88.dp
            Row(Modifier.fillMaxWidth().padding(top = if (at.short) 2.dp else 11.dp).padding(horizontal = if (at.tight) 0.dp else 12.dp).height(transport), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Transport(GlassIcons.Previous, "Previous", if (large) 58.dp else 44.dp) { touch++; p.skip(false) }
                Transport(if (p.isPlaying) GlassIcons.Pause else GlassIcons.Play, if (p.isPlaying) "Pause" else "Play", if (large) 76.dp else 54.dp, p.loading) { touch++; p.toggle() }
                Transport(GlassIcons.Next, "Next", if (large) 58.dp else 44.dp) { touch++; p.skip(true) }
            }
            if (at.volume) Volume(Modifier.padding(top = if (at.short) 4.dp else 12.dp), behind, hold) { touch++ }
            Row(Modifier.fillMaxWidth().padding(top = if (at.short) 6.dp else 10.dp).padding(horizontal = if (at.tight) 0.dp else 25.dp).height(50.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                val share = Modifier.weight(1f, fill = false)
                Toggle(if (s.panel == Panel.Lyrics) GlassIcons.LyricsFill else GlassIcons.Lyrics, "Lyrics", s.panel == Panel.Lyrics, share) { s.show(Panel.Lyrics) }
                // Android has its own picker of speakers and headphones from 14 on.
                if (Build.VERSION.SDK_INT >= 34) Toggle(GlassIcons.Output, "Audio output", false, share) { MediaRouter2.getInstance(ctx).showSystemOutputSwitcher() }
                val live = Jam.session.collectAsState().value != null
                Toggle(GlassIcons.People, if (live) "Jam settings" else "Start a Jam", live, share) { jam = true }
                Toggle(GlassIcons.Queue, "Queue", s.panel == Panel.Queue, share) { s.show(Panel.Queue) }
            }
        }
    }
}

@Composable
private fun Titles(p: PlayerState, song: Song, modifier: Modifier, size: Float, moving: Boolean = true, onArtist: () -> Unit) = Column(modifier) {
    Text(song.title, Modifier.semantics { heading() }.then(if (moving) Modifier.basicMarquee() else Modifier), style = glassText(size, 700, Color.White), maxLines = 1)
    Text(
        song.artist, if (song.artistId != null) Modifier.tap("Go to ${song.artist}", onClick = onArtist) else Modifier,
        style = glassText(size - 1.5f, color = Color.White.copy(0.66f)), maxLines = 1, overflow = TextOverflow.Ellipsis,
    )
    if (p.failed || song.isExternal) PlaybackStatus(song)
}

@Composable
private fun TitleButtons(p: PlayerState, song: Song, large: Boolean = false) = Row(verticalAlignment = Alignment.CenterVertically) {
    val glyph = if (large) 30.dp else 23.dp
    if (song.isExternal) SaveButton(song, glyph) else {
        val liked = Likes.isLiked(song)
        Box(Modifier.size(44.dp).tap(if (liked) "Unlike" else "Like", mark = HeldDisc) { Likes.toggle(song) }, Alignment.Center) {
            AnimatedContent(liked, transitionSpec = { (fadeIn(tween(120)) + scaleIn(swiftSpring(0.35f, 0.5f), 0.4f)) togetherWith fadeOut(tween(90)) }, label = "liked") {
                Glyph(if (it) GlassIcons.HeartFill else GlassIcons.Heart, glyph, if (it) LocalPalette.current.accent else Color.White)
            }
        }
    }
    PlayerMenu(p, song)
}

@Composable
private fun RowScope.Transport(i: ImageVector, name: String, size: Dp, busy: Boolean = false, onClick: () -> Unit) {
    val q = rememberPress()
    Box(
        Modifier.weight(1f, fill = false).size(size + 30.dp).drawBehind { drawCircle(Color.White.copy(0.14f * q.progress.coerceIn(0f, 1f)), this.size.minDimension / 2 * mix(0.7f, 1f, q.progress)) }
            .graphicsLayer { val e = 1f - 0.12f * q.progress; scaleX = e; scaleY = e }.then(q.gestures).tap(name, onClick = onClick), Alignment.Center,
    ) {
        if (busy) Spinner(color = Color.White, size = size * 0.7f)
        else AnimatedContent(i, transitionSpec = { (fadeIn(tween(140)) + scaleIn(swiftSpring(0.32f, 0.62f), 0.5f)) togetherWith (fadeOut(tween(110)) + scaleOut(tween(140), 0.5f)) }, label = name) { Glyph(it, size, Color.White) }
    }
}

@Composable
private fun Toggle(i: ImageVector, name: String, on: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val a by animateFloatAsState(if (on) 1f else 0f, swiftSpring(0.3f), label = name)
    Box(modifier.size(44.dp).tap(name, mark = HeldDisc, onClick = onClick).semantics { selected = on }.drawBehind { drawCircle(Color.White.copy((0.9f * a).coerceIn(0f, 1f))) }, Alignment.Center) { Glyph(i, 23.dp, lerp(Color.White.copy(0.72f), Color.Black.copy(0.8f), a.coerceIn(0f, 1f))) }
}

@Composable
private fun PlayerSlider(
    value: () -> Float, hand: MutableState<Float?>, name: String, behind: Backdrop, modifier: Modifier, says: (Float) -> String, enabled: Boolean = true,
    thick: Dp = 5.dp, increments: Int = 0, hold: (Boolean) -> Unit, move: (Float) -> Unit = {}, commit: (Float) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val lens = remember { LensDrag(scope, 0f, 0f..1f, 1.48f, pressedScaleX = 1.18f, onRelease = {}, onMove = {}) }
    val showLens by remember(hand, lens) { derivedStateOf { hand.value != null || lens.pressure > 0.001f } }
    var lensAt by remember { mutableFloatStateOf(0f) }
    val latestHold by rememberUpdatedState(hold)
    val latestMove by rememberUpdatedState(move)
    val latestCommit by rememberUpdatedState(commit)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val track = rememberLayerBackdrop()
    fun shown() = hand.value ?: value()
    BoxWithConstraints(modifier.fillMaxWidth().height(48.dp).semantics {
        val at = shown()
        contentDescription = name
        stateDescription = says(at)
        progressBarRangeInfo = ProgressBarRangeInfo(at, 0f..1f, (increments - 1).coerceAtLeast(0))
        if (enabled) setProgress { latestCommit(it.coerceIn(0f, 1f)); true } else disabled()
    }.let {
        val step = if (increments > 0) 1f / increments else 0.02f
        if (enabled) it.arrows({ direction -> latestCommit((shown() + direction * step).coerceIn(0f, 1f)) })
            .then(lens.scrub(rtl, { at ->
                if (at != null) lensAt = at
                val changed = (hand.value == null) != (at == null)
                hand.value = at
                if (changed) latestHold(at != null)
            }, { latestMove(it) }, { latestCommit(it) }))
        else it
    }, AbsoluteAlignment.CenterLeft) {
        val width = constraints.maxWidth
        Box(Modifier.fillMaxSize().then(if (showLens) Modifier.layerBackdrop(track) else Modifier).drawBehind {
            val high = (thick + 5.dp * lens.pressure).toPx()
            val top = Offset(0f, (size.height - high) / 2)
            val bar = Size(size.width, high)
            val corners = CornerRadius(high / 2)
            val filled = size.width * shown()
            drawRoundRect(Color.White.copy(0.24f), top, bar, corners)
            clipRect(left = if (rtl) size.width - filled else 0f, right = if (rtl) size.width else filled) {
                drawRoundRect(Color.White.copy(mix(0.76f, 1f, lens.pressure)), top, bar, corners)
            }
        })
        if (showLens) Box(Modifier.graphicsLayer {
            val at = lensAt
            translationX = width * (if (rtl) 1f - at else at) - size.width / 2
            alpha = ramp(0f, 0.12f, lens.pressure)
        }.lensOf(rememberCombinedBackdrop(behind, track), lens, Color.Transparent, thickness = 11.dp, strength = 15.dp).size(44.dp, 28.dp))
    }
}

internal fun seekFraction(position: Long, length: Long): Float =
    if (length > 0L) (position.toDouble() / length).coerceIn(0.0, 1.0).toFloat() else 0f

private fun seekPosition(fraction: Float, length: Long) = (fraction.toDouble() * length).roundToLong()

// A poll sees it a tick or a few after the target. Farther than that, it's where a seek before this one went.
internal fun seekReached(position: Long, from: Long, target: Long): Boolean =
    position == target || position - target in (if (target >= from) 0L else -200L)..1_000L && (target >= from || position < from)

private class SeekTarget(val position: Long, val from: Long)

@Composable
private fun Seek(p: PlayerState, song: Song, large: Boolean, behind: Backdrop, hold: (Boolean) -> Unit, onTouch: () -> Unit) {
    val pos = rememberPosition(p, 100)
    val index = p.index
    val mediaId = p.c.currentMediaItem?.mediaId
    fun duration() = (p.c.duration.takeIf { it > 0 } ?: (song.duration * 1000L)).coerceAtLeast(0L)
    var length by remember(song.duration) { mutableLongStateOf(duration()) }
    DisposableEffect(p.c, song.duration) {
        val watch = object : Player.Listener {
            override fun onEvents(player: Player, events: Player.Events) {
                if (events.contains(Player.EVENT_TIMELINE_CHANGED)) length = duration()
            }
        }
        p.c.addListener(watch)
        onDispose { p.c.removeListener(watch) }
    }
    val hand = remember { mutableStateOf<Float?>(null) }
    var pending by remember { mutableStateOf<SeekTarget?>(null) }
    val target = pending
    LaunchedEffect(target) {
        if (target == null) return@LaunchedEffect
        withTimeoutOrNull(1_500) { snapshotFlow { pos.value }.first { seekReached(it, target.from, target.position) } }
        if (pending === target) pending = null
    }
    fun now() = seekFraction(pending?.position ?: pos.value, length)
    Column {
        PlayerSlider(
            ::now, hand, "Position", behind, Modifier, { if (length > 0) "${formatTime(seekPosition(it, length))} of ${formatTime(length)}" else "Duration unavailable" },
            enabled = length > 0L, thick = if (large) 7.dp else 5.dp, hold = hold,
            commit = {
                if (p.c.currentMediaItemIndex == index && p.c.currentMediaItem?.mediaId == mediaId && length > 0L) {
                    val to = seekPosition(it, length)
                    pending = SeekTarget(to, pos.value)
                    p.c.seekTo(to)
                    onTouch()
                }
            },
        )
        SeekTimes(length, large) { hand.value ?: now() }
    }
}

@Composable
private fun SeekTimes(length: Long, large: Boolean, value: () -> Float) {
    val text = rememberTextMeasurer()
    val style = glassText(if (large) 16f else 12f, 600, Color.White.copy(0.82f))
    val height = with(LocalDensity.current) { text.measure("0:00", style).size.height.toDp() }
    val second by remember(length, value) { derivedStateOf { seekPosition(value(), length) / 1000 } }
    Box(Modifier.fillMaxWidth().height(height).drawBehind {
        val elapsed = text.measure(formatTime(second * 1000), style)
        val remaining = text.measure("-" + formatTime(length - second * 1000), style)
        val rtl = layoutDirection == LayoutDirection.Rtl
        drawText(elapsed, topLeft = Offset(if (rtl) size.width - elapsed.size.width else 0f, 0f))
        drawText(remaining, topLeft = Offset(if (rtl) 0f else size.width - remaining.size.width, 0f))
    })
}

/** The phone's own media volume. */
@Composable
private fun Volume(modifier: Modifier, behind: Backdrop, hold: (Boolean) -> Unit, onTouch: () -> Unit) {
    val ctx = LocalContext.current
    val audio = remember { ctx.getSystemService(AudioManager::class.java) }
    if (audio.isVolumeFixed) return Spacer(modifier.height(48.dp))
    val max = remember { audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    fun read() = audio.getStreamVolume(AudioManager.STREAM_MUSIC) / max.toFloat()
    var level by remember { mutableFloatStateOf(read()) }
    val hand = remember { mutableStateOf<Float?>(null) }
    DisposableEffect(Unit) {
        // Not in the SDK by name, but sent by every Android there is; without it the bar just wouldn't follow the buttons.
        val follow = object : BroadcastReceiver() { override fun onReceive(c: Context, i: Intent) { if (hand.value == null) level = read() } }
        ctx.registerReceiver(follow, IntentFilter("android.media.VOLUME_CHANGED_ACTION"), Context.RECEIVER_NOT_EXPORTED)
        onDispose { ctx.unregisterReceiver(follow) }
    }
    fun write(at: Float) {
        val step = (at * max).roundToInt()
        val before = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
        if (step != before) {
            runCatching { audio.setStreamVolume(AudioManager.STREAM_MUSIC, step, 0) } // refused in Do Not Disturb
            level = read()
        } else level = before / max.toFloat()
    }
    Row(modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        Glyph(GlassIcons.VolumeLow, 15.dp, Color.White.copy(0.6f))
        PlayerSlider(
            { level }, hand, "Volume", behind, Modifier.weight(1f), { "${(it * 100).roundToInt()}%" },
            increments = max,
            hold = { hold(it); if (!it) level = read() },
            move = ::write, commit = { write(it); onTouch() },
        )
        Glyph(GlassIcons.VolumeHigh, 18.dp, Color.White.copy(0.6f))
    }
}

// ---- lyrics -----------------------------------------------------------------------------------

/** The position on every frame, for what has to move with the voice. */
@Composable
private fun rememberLive(p: PlayerState): State<Long> {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    return produceState(p.c.currentPosition, p.song?.id, p.isPlaying) {
        value = p.c.currentPosition
        if (p.isPlaying) while (true) withFrameNanos { value = p.c.currentPosition }
        // Frames stop by themselves off screen; this wouldn't.
        else lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) { while (true) { value = p.c.currentPosition; delay(250) } }
    }
}

@Composable
private fun LyricsPanel(p: PlayerState, song: Song, lyrics: Lyrics?, loading: Boolean, modifier: Modifier, onTouch: () -> Unit) {
    val large = if (largeControls) 38f else 32f
    when {
        lyrics == null || lyrics.lines.isEmpty() -> Column(modifier.pointerInput(Unit) { detectTapGestures { onTouch() } }.padding(horizontal = SIDE).padding(top = 80.dp), Arrangement.spacedBy(12.dp)) {
            if (loading) Spinner(color = Color.White, size = 30.dp) else {
                Bars(Color.White, Modifier.size(34.dp, 30.dp), p.isPlaying)
                Text("No lyrics", style = glassText(30f, 800, Color.White))
                Text("The server has none for this song.", style = glassText(17f, color = Color.White.copy(0.6f)))
            }
        }
        !lyrics.synced -> LazyColumn(modifier.pointerInput(Unit) { detectTapGestures { onTouch() } }, contentPadding = PaddingValues(start = SIDE, end = SIDE, top = 30.dp, bottom = 360.dp), flingBehavior = IosFling) {
            itemsIndexed(lyrics.lines) { _, l -> Text(l.text.ifBlank { " " }, Modifier.padding(vertical = 5.dp), style = glassText(large - 8f, 700, Color.White.copy(0.92f), 1.25f)) }
        }
        else -> SyncedLyrics(p, song, lyrics.lines, modifier, large, onTouch)
    }
}

@Composable
private fun SyncedLyrics(p: PlayerState, song: Song, lines: List<LyricLine>, modifier: Modifier, size: Float, onTouch: () -> Unit) {
    val pos by rememberLive(p)
    val end = lines.lastOrNull()?.ms?.plus(6_000) ?: 0
    // The first entry is the wait before the first line.
    val active by remember(lines) { derivedStateOf { lines.indexOfLast { pos >= it.ms - 200 } } }
    val tops = remember(lines) { mutableStateListOf<Float>().apply { repeat(lines.size + 1) { add(0f) } } }
    val scope = rememberCoroutineScope()
    var manual by remember { mutableFloatStateOf(0f) }
    var moving by remember { mutableStateOf(false) }
    var job by remember { mutableStateOf<Job?>(null) }
    fun comeBack(wait: Long) { job?.cancel(); job = scope.launch { delay(wait); moving = false; animate(manual, 0f, 0f, swiftSpring(0.6f, 0.95f, 0.5f)) { x, _ -> manual = x } } }
    val finger = rememberDraggableState { d -> job?.cancel(); moving = true; manual += d }
    // By a screen reader or a keyboard, with time to read.
    fun moveTo(y: Float) { moving = true; manual = y; comeBack(10_000) }

    BoxWithConstraints(modifier.semantics {
        verticalScrollAxisRange = ScrollAxisRange({ tops[(active + 1).coerceAtLeast(0)] - manual }, { tops.last() })
        scrollBy { _, y -> tops[(active + 1).coerceAtLeast(0)].let { moveTo((manual - y).coerceIn(it - tops.last(), it)) }; true }
    }.pointerInput(Unit) { detectTapGestures { onTouch() } }.draggable(finger, Orientation.Vertical, onDragStopped = { v ->
        job?.cancel()
        job = scope.launch {
            withContext(OwnPace) { Animatable(manual).animateDecay(v, exponentialDecay(0.7f)) { manual = value } }
            delay(2200); moving = false; animate(manual, 0f, 0f, swiftSpring(0.6f, 0.95f, 0.5f)) { x, _ -> manual = x }
        }
    })) {
        val room = constraints.maxHeight
        val anchor = room * 0.09f
        // ponytail: every line is composed; window them if a song with hundreds of lines ever stutters
        Column(Modifier.padding(horizontal = SIDE).wrapContentHeight(Alignment.Top, unbounded = true)) {
            for (i in -1..lines.lastIndex) {
                val goal = anchor - tops[(active + 1).coerceAtLeast(0)]
                // Each line chases its place with a delay of its own: the wave of iOS' lyrics.
                val y = remember(lines) { Animatable(goal) }
                LaunchedEffect(goal) {
                    val d = i - active
                    if (d !in -3..14 && !moving) return@LaunchedEffect y.snapTo(goal).let { }
                    if (abs(y.value - goal) > 2f && d in -1..9) delay((d + 1).coerceAtLeast(0) * 38L)
                    y.animateTo(goal, swiftSpring(0.62f, 0.86f, 0.5f))
                }
                val far = abs(i - active)
                val blur by animateFloatAsState(if (moving || i == active) 0f else (far * 0.9f).coerceAtMost(4.5f), swiftSpring(0.5f), label = "focus")
                val glow by animateFloatAsState(if (i == active) 1f else if (moving) 0.55f else 0.36f, swiftSpring(0.45f), label = "glow")
                val layer = Modifier.onPlaced { val t = it.positionInParent().y; if (tops[i + 1] != t) tops[i + 1] = t }.graphicsLayer {
                    translationY = y.value + manual
                    // Off the panel it isn't drawn: blurred, each line would hold a surface of its own.
                    val top = tops[i + 1] + translationY
                    if (top > room || top + this.size.height < 0f) { alpha = 0f; return@graphicsLayer }
                    alpha = glow.coerceIn(0f, 1f)
                    val e = mix(0.965f, 1f, ((glow - 0.36f) / 0.64f).coerceIn(0f, 1f)); scaleX = e; scaleY = e; transformOrigin = TransformOrigin(0f, 0.5f)
                    val b = blur.dp.toPx(); renderEffect = if (b > 0.6f) BlurEffect(b, b, TileMode.Decal) else null
                }
                val from = if (i < 0) 0L else lines[i].ms
                val to = lines.getOrNull(i + 1)?.ms ?: end
                fun part() = if (to <= from) 1f else ((pos - from) / (to - from).toFloat()).coerceIn(0f, 1.2f)
                // Before the first line and where it says nothing, three dots count the wait.
                if (i < 0 || lines[i].text.isBlank()) Dots(layer, ::part, i == active && to - from > 1500)
                else Line(lines[i].text, i == active, ::part, layer.fillMaxWidth().padding(vertical = 11.dp).onFocusChanged { if (it.isFocused) { onTouch(); moveTo(tops[(active + 1).coerceAtLeast(0)] - tops[i + 1]) } }.tap("Go to: ${lines[i].text}") { onTouch(); if (active != i || moving) p.c.seekTo(lines[i].ms); comeBack(0) }, size)
            }
        }
    }
}

@Composable
private fun Dots(modifier: Modifier, part: () -> Float, on: Boolean) {
    val pulse by animateFloatAsState(if (on) 1f else 0f, swiftSpring(0.4f), label = "dots")
    Row(modifier.height(44.dp).graphicsLayer { val e = pulse * (0.94f + 0.08f * kotlin.math.sin(part() * 14f)); scaleX = e; scaleY = e; alpha = pulse.coerceIn(0f, 1f); transformOrigin = TransformOrigin(0f, 0.5f) }.clearAndSetSemantics {}, Arrangement.spacedBy(9.dp), Alignment.CenterVertically) {
        for (k in 0..2) Box(Modifier.size(12.dp).drawBehind { drawCircle(Color.White.copy(mix(0.3f, 1f, (part() * 3f - k).coerceIn(0f, 1f)))) })
    }
}

@Composable
private fun Line(text: String, active: Boolean, part: () -> Float, modifier: Modifier, size: Float) {
    var t by remember { mutableStateOf<TextLayoutResult?>(null) }
    BasicText(text, modifier.let { m ->
        if (!active) m else m.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
            drawContent()
            val l = t ?: return@drawWithContent
            // The light runs along the line, row by row. The server only says when a line starts, so it ends a little before the next.
            val total = (0 until l.lineCount).sumOf { (l.getLineRight(it) - l.getLineLeft(it)).toDouble() }.toFloat()
            var left = (part() * 1.15f).coerceAtMost(1.2f) * (total + 40.dp.toPx())
            for (k in 0 until l.lineCount) {
                val a = l.getLineLeft(k)
                val x = a + left
                drawRect(
                    Brush.horizontalGradient(listOf(Color.White, Color.White.copy(0.40f)), x - 40.dp.toPx(), x), Offset(0f, l.getLineTop(k)),
                    Size(this.size.width, l.getLineBottom(k) - l.getLineTop(k)), blendMode = BlendMode.DstIn,
                )
                left = (left - (l.getLineRight(k) - a)).coerceAtLeast(0f)
            }
        }
    }, glassText(size, 800, Color.White, 1.22f), onTextLayout = { t = it })
}

// ---- queue ------------------------------------------------------------------------------------

@Composable
private fun QueuePanel(p: PlayerState, song: Song, padding: PaddingValues) {
    val list = rememberLazyListState()
    val ui = rememberQueueUi(p, list)
    val prefs = App.it.prefs
    var autoplay by remember { mutableStateOf(prefs.autoplay) }
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = SIDE - 12.dp), list, padding, flingBehavior = IosFling) {
        item("modes") {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), Arrangement.spacedBy(10.dp)) {
                Pill(GlassIcons.Shuffle, "Shuffle", p.shuffle, Modifier.weight(1f)) { p.c.shuffleModeEnabled = !p.shuffle }
                Pill(if (p.repeat == Player.REPEAT_MODE_ONE) GlassIcons.RepeatOne else GlassIcons.Repeat, if (p.repeat == Player.REPEAT_MODE_ONE) "Repeat one" else "Repeat", p.repeat != Player.REPEAT_MODE_OFF, Modifier.weight(1f)) { p.cycleRepeat() }
                Pill(GlassIcons.Endless, "Autoplay", autoplay, Modifier.weight(1f)) { autoplay = !autoplay; prefs.autoplay = autoplay }
            }
            // Who's in it; starting one has its button below.
            if (Jam.session.collectAsState().value != null) JamPill(Modifier.padding(top = 14.dp))
        }
        item("head") { QueueHead(ui, song) }
        if (ui.history) {
            if (p.history.isEmpty()) item("none") { Hint("Nothing played yet") }
            itemsIndexed(p.history, key = { _, q -> "h${q.index}" }) { _, q -> QueueRow(p, q, Modifier.animateItem()) {} }
            return@LazyColumn
        }
        val rows = ui.rows
        if (rows.isEmpty()) item("none") { Hint(if (autoplay) "Songs like these will follow" else "Nothing left in the queue") }
        val keys = queueKeys(rows)
        itemsIndexed(rows, key = { n, _ -> keys[n] }) { n, q ->
            val key = keys[n]
            val held = q.index == ui.dragging
            val h = LocalHapticFeedback.current
            // What the gesture reads when it starts, long after it was set up.
            val row by rememberUpdatedState(q to key)
            Column(if (held) Modifier.zIndex(1f).graphicsLayer { translationY = ui.offsetOf(key)?.let { ui.top - it } ?: 0f } else Modifier.animateItem()) {
                if (q.auto != null && q.auto != rows.getOrNull(n - 1)?.auto) Row(Modifier.fillMaxWidth().padding(start = 12.dp, top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Autoplay", style = glassText(18f, 700, Color.White))
                        if (q.auto.isNotEmpty()) Text("Songs like ${q.auto}", style = glassText(14f, color = Color.White.copy(0.6f)), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    TextButton({ p.clearQueue(onlyAuto = true) }) { Text("Clear", style = glassText(15f, 500, Color.White.copy(0.75f))) }
                }
                QueueRow(p, q, if (held) Modifier.background(Color.White.copy(alpha = .14f), RoundedCornerShape(16.dp)) else Modifier) {
                    Box(Modifier.size(34.dp, 44.dp).tap("Remove ${q.song.title}", mark = HeldDisc) { p.c.removeMediaItem(q.index) }, Alignment.Center) { Glyph(GlassIcons.Close, 15.dp, Color.White.copy(0.6f)) }
                    Box(
                        Modifier.size(36.dp, 44.dp).semantics { contentDescription = "Hold and drag to reorder" }.moves(n, rows.size) { ui.step(n, it) }
                            // The row's own hold, which opens the menu, must not see this touch.
                            .pointerInput(Unit) { awaitEachGesture { awaitFirstDown(requireUnconsumed = false).consume() } }.pointerInput(Unit) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = { if (haptics.value) h.performHapticFeedback(HapticFeedbackType.LongPress); ui.start(row.first, row.second) }, onDragEnd = ui::drop, onDragCancel = ui::drop,
                            ) { c, by -> c.consume(); if (ui.dragging != null) { ui.top += by.y; ui.settle() } }
                        }, Alignment.Center,
                    ) { Glyph(GlassIcons.Drag, 19.dp, Color.White.copy(0.6f)) }
                }
            }
        }
    }
}

@Composable
private fun Hint(text: String) = Text(text, Modifier.padding(horizontal = 12.dp, vertical = 14.dp), style = glassText(15f, color = Color.White.copy(0.6f)))

/** "Up next" or "History", what swaps them, and what can be done with the whole queue. */
@Composable
private fun QueueHead(ui: QueueUi, song: Song) {
    val p = ui.p
    val a = rememberAnchor()
    var open by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf<List<Song>?>(null) }
    saving?.let { NewPlaylist(it) { saving = null } }
    Row(Modifier.fillMaxWidth().padding(start = 12.dp, top = 18.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(if (ui.history) "History" else "Up next", Modifier.semantics { heading() }, style = glassText(18f, 700, Color.White))
            Text("From ${p.from ?: song.album}", style = glassText(14f, color = Color.White.copy(0.6f)), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Toggle(GlassIcons.History, if (ui.history) "Show up next" else "Show history", ui.history) { ui.history = !ui.history }
        Box(Modifier.size(44.dp).anchor(a).tap("Queue options", mark = HeldDisc) { open = true }, Alignment.Center) { Glyph(GlassIcons.More, 21.dp, Color.White) }
    }
    GlassMenu(open, { open = false }, a) {
        GlassMenuItem({ Text("Save as playlist") }, { open = false; saving = p.queue() }, leading = { Icon(GlassIcons.AddToPlaylist, null, Modifier.size(20.dp)) })
        GlassMenuItem({ Text("Clear queue") }, { open = false; p.clearQueue() }, enabled = p.upNext.isNotEmpty(), danger = true, leading = { Icon(GlassIcons.Trash, null, Modifier.size(20.dp)) })
    }
}

/** One song of the queue; a tap jumps there. */
@Composable
private fun QueueRow(p: PlayerState, q: Queued, modifier: Modifier, trailing: @Composable () -> Unit) {
    val a = rememberAnchor()
    var menu by remember { mutableStateOf(false) }
    Row(
        modifier.fillMaxWidth().anchor(a).pressable("Play ${q.song.title}", { menu = true }) { p.c.seekTo(q.index, 0); if (p.c.playbackState == Player.STATE_IDLE) p.c.prepare(); p.c.play() }
            .padding(start = 12.dp).heightIn(min = 56.dp),
        Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
    ) {
        Cover(q.song.coverArt, 120, Modifier.size(44.dp), RoundedCornerShape(7.dp))
        Column(Modifier.weight(1f)) {
            Text(q.song.title, style = glassText(16f, color = Color.White), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically) {
                ServerMark(q.song)
                Text(if (q.jam != null) "${q.song.artist} · Added by ${q.jam}" else q.song.artist, style = glassText(13.5f, color = Color.White.copy(0.6f)), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        trailing()
    }
    SongMenuAt(q.song, menu, { menu = false }, a)
}

@Composable
private fun Pill(i: ImageVector, name: String, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val a by animateFloatAsState(if (on) 1f else 0f, swiftSpring(0.3f), label = name)
    Box(
        modifier.height(38.dp).tap(name, Role.Switch, onClick = onClick).semantics { toggleableState = ToggleableState(on) }
            .drawBehind { drawRoundRect(Color.White.copy(mix(0.16f, 0.9f, a).coerceIn(0f, 1f)), cornerRadius = CornerRadius(size.height / 2)) }, Alignment.Center,
    ) { Glyph(i, 20.dp, lerp(Color.White, Color.Black.copy(0.85f), a.coerceIn(0f, 1f))) }
}

// ---- the living background --------------------------------------------------------------------

/** The cover turned into blots of colour and stirred with domain noise. Two of them, so another song fades in instead of cutting. */
private const val LIVING = """
uniform shader a; uniform shader b; uniform float2 area; uniform float t; uniform float blend; uniform float roof;
float2 turn(float2 p, float g) { float s = sin(g); float c = cos(g); return float2(c * p.x - s * p.y, s * p.x + c * p.y); }
half4 main(float2 p) {
    float2 u = (p - 0.5 * area) / area.y;
    float2 q = u;
    for (int i = 1; i < 5; i++) {
        float f = float(i);
        q += 0.21 / f * float2(sin(f * 2.3 * q.y + t * 0.31 + f), cos(f * 2.1 * q.x - t * 0.27 + f * 1.7));
    }
    float2 x = (turn(q, 0.35 * sin(t * 0.09)) * 0.72 + 0.5) * 128.0;
    float2 y = (turn(q, 1.9 - 0.3 * sin(t * 0.07)) * 0.55 + 0.5) * 128.0;
    half3 ca = mix(a.eval(x).rgb, a.eval(y).rgb, 0.38);
    half3 cb = mix(b.eval(x).rgb, b.eval(y).rgb, 0.38);
    half3 c = mix(ca, cb, blend);
    float l = dot(c, half3(0.299, 0.587, 0.114));
    c = mix(half3(l), c, 1.45);
    c *= min(1.0, roof / max(l, 0.001)) * 0.94;
    c += (fract(sin(dot(p, float2(12.9898, 78.233))) * 43758.5453) - 0.5) / 160.0;
    return half4(clamp(c, 0.0, 1.0), 1.0);
}"""

private val blots = android.util.LruCache<String, Bitmap>(40)

/** The cover of [id] reduced to a few blots of colour, or null when there's none to be had. */
private suspend fun blotsOf(ctx: Context, id: String): Bitmap? = blots[id] ?: run {
    val res = ctx.imageLoader.execute(coverRequest(ctx, id, 300).allowHardware(false).memoryCacheKey("pal:$id").build())
    val b = (res as? SuccessResult)?.image?.toBitmap() ?: return null
    withContext(Dispatchers.Default) { Bitmap.createScaledBitmap(Bitmap.createScaledBitmap(b, 7, 7, true), 128, 128, true) }.also { blots.put(id, it) }
}

/** [roof]: the brightest it gets, so that white text is read over a white cover too. */
@SuppressLint("NewApi")
@Composable
private fun Modifier.livingBackground(cover: String?, alive: Boolean, roof: Float = 0.42f): Modifier {
    val ctx = LocalContext.current
    val plain = rememberCoverColor(cover)
    val s = remember { RuntimeShader(LIVING) }
    val brush = remember { ShaderBrush(s) }
    // What it was and what it's turning into; none until the first cover has loaded.
    var old by remember { mutableStateOf<BitmapShader?>(null) }
    var new by remember { mutableStateOf(cover?.let { blots[it] }?.let(::texture)) }
    val blend = remember { Animatable(1f) }
    LaunchedEffect(cover) {
        val t = texture(cover?.let { blotsOf(ctx, it) } ?: return@LaunchedEffect)
        old = new ?: t
        new = t
        blend.snapTo(0f)
        blend.animateTo(1f, tween(900))
    }
    var t by remember { mutableFloatStateOf(20f) }
    // Still with the system's animations off.
    LaunchedEffect(alive) {
        if (alive && coroutineContext[MotionDurationScale]?.scaleFactor != 0f) {
            // Some 30 times a second: it drifts too slowly for more to show.
            var before = withFrameNanos { it }
            while (true) { delay(33); withFrameNanos { t += (it - before) / 1e9f; before = it } }
        }
    }
    return drawBehind {
        val b = new
        if (b == null) return@drawBehind drawRect(plain)
        s.setInputShader("a", old ?: b); s.setInputShader("b", b)
        s.setFloatUniform("area", size.width, size.height); s.setFloatUniform("t", t); s.setFloatUniform("blend", blend.value); s.setFloatUniform("roof", roof)
        drawRect(brush)
    }
}

@SuppressLint("NewApi")
private fun texture(b: Bitmap) = BitmapShader(b, Shader.TileMode.MIRROR, Shader.TileMode.MIRROR).apply { filterMode = BitmapShader.FILTER_MODE_LINEAR }
