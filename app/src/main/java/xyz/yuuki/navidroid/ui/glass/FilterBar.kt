package xyz.yuuki.navidroid.ui.glass

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt
import xyz.yuuki.navidroid.ALWAYS
import xyz.yuuki.navidroid.Facet
import xyz.yuuki.navidroid.LibFilter
import xyz.yuuki.navidroid.LibType
import xyz.yuuki.navidroid.ui.LocalPlayer
import xyz.yuuki.navidroid.ui.OnAccent
import xyz.yuuki.navidroid.ui.Selection
import xyz.yuuki.navidroid.ui.label

/** Resting height of the floating filter capsule in portrait, before font-scale growth. */
internal val FILTER_BAR_HEIGHT = 48.dp

/** What the bar's buttons take of a short screen's top line, and what its title does. */
private val ACTIONS_ROOM = 124.dp

@Composable
private fun titleRoom() = 84.dp * LocalDensity.current.fontScale.coerceIn(1f, 1.35f)

/** Whether the filters go in the top bar's line: on a short screen where that leaves the toggles and at least a type or two. */
@Composable
internal fun filtersInBar(): Boolean {
    val edges = LocalEdges.current
    return isShort() && LocalConfiguration.current.screenWidthDp.dp - edges.start - edges.end - MARGIN - titleRoom() - ACTIONS_ROOM >= 200.dp
}

/**
 * Library's filters as a glass capsule: floating right above the mini player (or dock) in portrait, following it down as
 * it shrinks, or sitting in the top bar's line when [filtersInBar]. Saved and Downloaded are independent icon toggles; the type
 * choice has a glass pill that travels between measured bounds and refracts under a held finger. Without [types] it's the two
 * toggles alone, at the end.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BoxScope.FilterBar(
    behind: Backdrop, filter: LibFilter, types: List<LibType>, onFilter: (LibFilter) -> Unit,
) {
    val p = LocalPalette.current
    val edges = LocalEdges.current
    val dock = LocalDock.current
    val playing = LocalPlayer.current?.song != null
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val tick = rememberTick()
    val short = filtersInBar()

    val hide = Selection.active || WindowInsets.isImeVisible
    val away by animateFloatAsState(if (hide) 1f else 0f, swiftSpring(0.35f, 1f), label = "filterAway")
    val h = if (short) 44.dp * density.fontScale.coerceIn(1f, 1.15f) else FILTER_BAR_HEIGHT * density.fontScale.coerceIn(1f, 1.2f)
    val pillH = h - 8.dp
    val options = remember(types) { listOf<LibType?>(null) + types }
    val picked = options.indexOf(filter.type).coerceAtLeast(0)
    val last = options.lastIndex.coerceAtLeast(1)
    val bounds = remember(options) { mutableStateMapOf<Int, Pair<Float, Float>>() }
    val scroll = rememberScrollState()
    var viewport by remember { mutableIntStateOf(0) }

    val currentPick by rememberUpdatedState(picked)
    val onSelect by rememberUpdatedState(onFilter)
    val currentFilter by rememberUpdatedState(filter)
    val currentOptions by rememberUpdatedState(options)

    val lens = remember(options) {
        var dragX = 0f
        LensDrag(
            scope, picked.toFloat(), 0f..last.toFloat(), pressedScale = 1.24f, pressedScaleX = 1.12f,
            onStart = { pos ->
                // When scrollable, the gesture box starts at the active pill; otherwise at 0.
                val base = if (scroll.maxValue > 0) bounds[currentPick]?.first ?: 0f else 0f
                dragX = base + pos.x
                follow(indexAt(dragX, bounds, currentOptions.size))
            },
            onMove = { d ->
                dragX += d.x
                follow(indexAt(dragX, bounds, currentOptions.size))
            },
            onRelease = {
                // Where the finger is, not the nearest middle: beside a narrow label, a wide one's edge is nearer the other's.
                val i = currentOptions.indices.firstOrNull { bounds[it]?.let { (l, w) -> dragX in l..l + w } == true } ?: target.roundToInt().coerceIn(0, currentOptions.lastIndex)
                travel(i.toFloat())
                tick()
                val t = currentOptions[i]
                if (currentFilter.type != t) onSelect(currentFilter.pick(t))
            },
            onCancel = { travel(currentPick.toFloat()) },
            stays = true,
        )
    }
    LaunchedEffect(picked, lens) { lens.settle(picked) }
    LaunchedEffect(picked, bounds[picked], viewport, scroll.maxValue) {
        val (left, width) = bounds[picked] ?: return@LaunchedEffect
        if (viewport <= 0 || scroll.maxValue <= 0) return@LaunchedEffect
        val pad = with(density) { 16.dp.toPx() }
        val target = when {
            left - pad < scroll.value -> (left - pad).roundToInt()
            left + width + pad > scroll.value + viewport -> (left + width + pad - viewport).roundToInt()
            else -> return@LaunchedEffect
        }.coerceIn(0, scroll.maxValue)
        scroll.animateScrollTo(target)
    }

    val pane = rememberLayerBackdrop()
    val copy = rememberLayerBackdrop()
    val ink = if (p.dark) p.accent else remember(p.accent) { readable(p.accent, false, 5f) }
    val pillFill = if (p.dark) Color.Black.copy(0.34f) else Color(0xFF8E8E93).copy(0.16f)

    val place = if (short) {
        Modifier.align(Alignment.TopEnd)
            .padding(top = edges.top, start = edges.start + MARGIN + titleRoom(), end = edges.end + ACTIONS_ROOM)
            .graphicsLayer { alpha = 1f - away; val s = mix(1f, 0.92f, away); scaleX = s; scaleY = s }
    } else {
        Modifier.align(if (types.isEmpty()) Alignment.BottomEnd else Alignment.BottomCenter).inPage(21.dp, 21.dp).offset {
            val above = dock?.run { top(playing) } ?: (edges.bottom - 12.dp).toPx()
            IntOffset(0, (-(above + 8.dp.toPx()) + away * 190.dp.toPx()).roundToInt())
        }.graphicsLayer { alpha = 1f - away }
    }

    Box(place.placedWhile { away < 0.99f }.then(if (hide) Modifier.clearAndSetSemantics {} else Modifier)) {
        Row(
            Modifier.height(h).glass(behind, Capsule, exportTo = pane, lens = 14.dp, tint = panelTint).padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ALWAYS.forEach { f ->
                val on = f in filter.facets
                val icon = if (f == Facet.Saved) (if (on) GlassIcons.HeartFill else GlassIcons.Heart) else GlassIcons.Download
                Box(
                    Modifier.width(if (types.isEmpty()) 44.dp else 35.dp).fillMaxHeight().tap(f.label, Role.Checkbox, mark = HeldDisc) { onFilter(filter.toggle(f)) }.semantics { toggleableState = ToggleableState(on) },
                    Alignment.Center,
                ) {
                    if (on) Box(Modifier.size(34.dp).background(p.accent, Capsule))
                    Glyph(icon, 17.dp, if (on) OnAccent else p.text)
                }
            }
            if (types.isEmpty()) return@Row
            Box(Modifier.padding(horizontal = 2.dp).width(0.8.dp).height(20.dp).background(p.line))

            Box(
                Modifier.weight(1f, fill = false).fillMaxHeight()
                    .onSizeChanged { viewport = it.width }
                    .fadesEnds(scroll)
                    .horizontalScroll(scroll, flingBehavior = IosFling),
                contentAlignment = Alignment.CenterStart,
            ) {
                Box(Modifier.fillMaxHeight(), contentAlignment = Alignment.CenterStart) {
                    // 1. Resting pill under the chosen type; fades out as the lens lifts.
                    Box(
                        Modifier.matchParentSize().at(pillH) { pillSpan(lens.value, bounds, options.size) }.graphicsLayer { alpha = (1f - lens.pressure).coerceIn(0f, 1f) }.clip(Capsule).background(pillFill),
                    )
                    // 2. The type labels themselves, measured for the pill's bounds.
                    TypeLabels(
                        options, picked, pillH, { i -> if (i == picked) lerp(ink, p.text, lens.pressure) else p.text },
                        onMeasured = { i, l, w -> bounds[i] = l to w },
                    ) { i ->
                        val t = options[i]
                        if (filter.type != t) onFilter(filter.pick(t))
                    }
                    // 3. Accent-coloured copy, only seen refracted through the glass lens.
                    Box(Modifier.matchParentSize().clearAndSetSemantics {}.alpha(0f).layerBackdrop(copy), contentAlignment = Alignment.CenterStart) {
                        TypeLabels(options, picked, pillH, { p.accent }, scale = 1.12f, onMeasured = null, onTap = null)
                    }
                    // 4. Touch target for LensDrag: whole strip when it fits, or just the active pill when scrolling sideways.
                    if (scroll.maxValue == 0) {
                        Box(Modifier.matchParentSize().then(lens.gestures))
                    } else {
                        Box(Modifier.matchParentSize().at(pillH) { bounds[picked] }.then(lens.gestures))
                    }
                    // 5. The refracting glass lens pill, travelling and lifting above the labels.
                    Box(
                        Modifier.matchParentSize().at(pillH) { pillSpan(lens.value, bounds, options.size) }.graphicsLayer { alpha = ramp(0f, 0.12f, lens.pressure) }
                            .lensOf(rememberCombinedBackdrop(behind, pane, copy), lens, Color.Transparent, thickness = 10.dp, strength = 14.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun TypeLabels(
    options: List<LibType?>, picked: Int, height: Dp, color: (Int) -> Color,
    onMeasured: ((Int, Float, Float) -> Unit)?, scale: Float = 1f, onTap: ((Int) -> Unit)?,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        options.forEachIndexed { i, t ->
            val label = t?.name ?: "All"
            Box(
                Modifier.height(height)
                    .then(if (onMeasured != null) Modifier.onPlaced { onMeasured(i, it.positionInParent().x, it.size.width.toFloat()) } else Modifier)
                    .then(if (onTap != null) Modifier.clip(Capsule).tap(label, Role.Tab, mark = Dim) { onTap(i) }.semantics { selected = i == picked } else Modifier)
                    .padding(horizontal = 9.dp),
                Alignment.Center,
            ) {
                BasicText(label, Modifier.graphicsLayer { scaleX = scale; scaleY = scale }, glassText(13.5f, 600), maxLines = 1, softWrap = false, color = { color(i) })
            }
        }
    }
}

/** As wide as [span] says, from where it says, and [height] tall in the middle. */
private fun Modifier.at(height: Dp, span: () -> Pair<Float, Float>?) = layout { m, c ->
    val s = span()
    val q = m.measure(Constraints.fixed(s?.second?.roundToInt()?.coerceAtLeast(0) ?: 0, height.roundToPx()))
    layout(c.maxWidth, c.maxHeight) { if (s != null) q.place(s.first.roundToInt(), (c.maxHeight - q.height) / 2) }
}

/** Softly fades overflowing edges inside the capsule when the type strip scrolls sideways. */
private fun Modifier.fadesEnds(scroll: ScrollState): Modifier =
    if (!scroll.canScrollBackward && !scroll.canScrollForward) this
    else graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
        drawContent()
        val fade = minOf(18.dp.toPx(), size.width * 0.16f)
        if (scroll.canScrollBackward) drawRect(Brush.horizontalGradient(listOf(Color.Transparent, Color.Black), 0f, fade), blendMode = BlendMode.DstIn)
        if (scroll.canScrollForward) drawRect(Brush.horizontalGradient(listOf(Color.Black, Color.Transparent), size.width - fade, size.width), blendMode = BlendMode.DstIn)
    }

/** Interpolates measured `(left, width)` between adjacent indices as the pill travels. */
internal fun pillSpan(v: Float, bounds: Map<Int, Pair<Float, Float>>, count: Int): Pair<Float, Float>? {
    if (count <= 0) return null
    val clamped = v.coerceIn(0f, (count - 1).toFloat())
    val lo = floor(clamped).toInt().coerceIn(0, count - 1)
    val hi = ceil(clamped).toInt().coerceIn(0, count - 1)
    val a = bounds[lo] ?: return null
    val b = bounds[hi] ?: a
    val t = clamped - lo
    return mix(a.first, b.first, t) to mix(a.second, b.second, t)
}

/** Maps a finger's physical [x] inside the strip to a continuous option index (works in LTR and RTL). */
internal fun indexAt(x: Float, bounds: Map<Int, Pair<Float, Float>>, count: Int): Float {
    val centers = (0 until count).mapNotNull { i -> bounds[i]?.let { (l, w) -> i to (l + w / 2f) } }
    if (centers.isEmpty()) return 0f
    val sorted = centers.sortedBy { it.second }
    if (x <= sorted.first().second) return sorted.first().first.toFloat()
    if (x >= sorted.last().second) return sorted.last().first.toFloat()
    for (k in 0 until sorted.lastIndex) {
        val (i0, c0) = sorted[k]
        val (i1, c1) = sorted[k + 1]
        if (x in c0..c1) {
            val f = if (c1 > c0) (x - c0) / (c1 - c0) else 0f
            return mix(i0.toFloat(), i1.toFloat(), f)
        }
    }
    return sorted.last().first.toFloat()
}
