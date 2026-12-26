package xyz.yuuki.navidroid.ui.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlin.math.abs
import kotlin.math.roundToInt
import xyz.yuuki.navidroid.ui.LibraryScreen
import xyz.yuuki.navidroid.ui.LocalNav
import xyz.yuuki.navidroid.ui.Route
import xyz.yuuki.navidroid.ui.isTablet
import xyz.yuuki.navidroid.ui.settingsAt

/** What the sidebar goes to, [at] so many buttons from the top. */
private class Stop(val name: String, val icon: ImageVector, val at: Float)

/** On wide screens the tabs stand in a pane of glass at the side: icons on a phone, names too on a tablet, and in landscape the library under them. */
@Composable
internal fun Sidebar(tab: Int, behind: Backdrop, column: Boolean, modifier: Modifier, onPick: (Int) -> Unit) {
    val nav = LocalNav.current
    val downloads = nav.stack.last() == Route.Downloads
    val settings = nav.stack.settingsAt() >= 0
    val selected = if (downloads || settings) -1 else tab
    val pane = rememberLayerBackdrop()
    val tablet = isTablet()
    Box(modifier.pointerInput(Unit) {}) {
        Box(Modifier.matchParentSize().glass(behind, RoundedCornerShape(28.dp), exportTo = pane, tint = panelTint, tone = panelColor()))
        BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = if (tablet) 8.dp else 6.dp)) {
            // The spacer between groups has a gap on each side. Count in pixels, as Column rounds each gap and item.
            val count = TABS.size + 2
            val density = LocalDensity.current
            val tall = constraints.maxHeight
            val each = tall / count
            val gap = if (tablet || with(density) { 48.dp.roundToPx() + 4.dp.roundToPx() <= each }) 4.dp else 2.dp
            val room = with(density) { each - gap.roundToPx() }
            val item = with(density) { room.toDp().coerceIn(44.dp, 48.dp) }
            val scroll = !tablet && with(density) { room < 44.dp.roundToPx() }
            Column(Modifier.fillMaxSize().then(if (scroll) Modifier.verticalScroll(rememberScrollState(), flingBehavior = IosFling) else Modifier), Arrangement.spacedBy(gap)) {
                val open = { if (!downloads) nav.go(Route.Downloads) }
                if (!tablet && !scroll) return@Column Rail(if (downloads) TABS.size else if (settings) TABS.size + 1 else tab, item, gap, tall, rememberCombinedBackdrop(behind, pane)) {
                    if (it < TABS.size) onPick(it) else if (it == TABS.size) open() else nav.settings()
                }
                TABS.forEachIndexed { i, t ->
                    // The library is right below.
                    if (!column || t.route != Route.Library) SideItem(t.name, t.icon, i == selected, column, item) { onPick(i) }
                }
                if (column) Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(20.dp))) {
                    CompositionLocalProvider(LocalBehind provides pane, LocalEdges provides Edges(bottom = 8.dp)) { LibraryScreen(column = true) }
                } else Spacer(Modifier.weight(1f))
                if (column) Row(Modifier.fillMaxWidth()) {
                    Box(Modifier.weight(1f)) { SideItem("Downloads", GlassIcons.Download, downloads, true, item, open) }
                    Box(Modifier.weight(1f)) { SideItem("Settings", GlassIcons.Settings, settings, true, item, nav::settings) }
                } else {
                    SideItem("Downloads", GlassIcons.Download, downloads, false, item, open)
                    SideItem("Settings", GlassIcons.Settings, settings, false, item, nav::settings)
                }
            }
        }
    }
}

/** The tabs at the top, and Downloads and Settings at the bottom of its [room], under one lens. The real buttons under its touch surface stay in the keyboard and accessibility trees. */
@Composable
private fun Rail(selected: Int, item: Dp, gap: Dp, room: Int, behind: Backdrop, onPick: (Int) -> Unit) {
    val p = LocalPalette.current
    val scope = rememberCoroutineScope()
    val copy = rememberLayerBackdrop()
    val now by rememberUpdatedState(selected)
    val pick by rememberUpdatedState(onPick)
    val tick = rememberTick()
    val height = with(LocalDensity.current) { item.roundToPx().toFloat() }
    val step = height + with(LocalDensity.current) { gap.roundToPx() }
    val stops = remember(step, room) {
        val end = (room - height) / step
        TABS.mapIndexed { i, t -> Stop(t.name, t.icon, i.toFloat()) } + Stop("Downloads", GlassIcons.Download, end - 1) + Stop("Settings", GlassIcons.Settings, end)
    }
    val lens = remember(stops) {
        var y = 0f
        LensDrag(
            scope, stops[selected.coerceAtLeast(0)].at, 0f..stops.last().at, pressedScale = 1.15f, pressedScaleX = 1.38f, upright = true,
            onStart = { y = (it.y - height / 2) / step; follow(y) }, onMove = { y += it.y / step; follow(y) }, stays = true,
            onRelease = { stops.indices.minBy { abs(stops[it].at - target) }.let { travel(stops[it].at); tick(); pick(it) } }, onCancel = { if (now >= 0) travel(stops[now].at) },
        )
    }
    LaunchedEffect(selected, lens) { if (selected >= 0) lens.settle(stops[selected].at) }
    Box(Modifier.fillMaxSize()) {
        val pill = Modifier.fillMaxWidth().height(item)
        if (selected >= 0) Box(pill.graphicsLayer { translationY = lens.value * step; alpha = 1f - lens.pressure }.background(p.fill, Capsule))
        fun place(s: Stop) = Modifier.offset { IntOffset(0, (s.at * step).roundToInt()) }.then(pill)
        stops.forEachIndexed { i, s ->
            Box(place(s).sideTab(s.name, i == selected) { onPick(i) }, Alignment.Center) {
                Glyph(s.icon, 23.dp, p.text, Modifier.graphicsLayer {
                    if (i == selected) colorFilter = ColorFilter.tint(lerp(p.accent, p.text, lens.pressure))
                })
            }
        }
        Box(Modifier.matchParentSize().clearAndSetSemantics {}.alpha(0f).layerBackdrop(copy)) {
            stops.forEach { s -> Box(place(s), Alignment.Center) { Glyph(s.icon, 27.dp, p.accent) } }
        }
        Box(Modifier.matchParentSize().then(lens.gestures))
        Box(pill.graphicsLayer { translationY = lens.value * step; alpha = ramp(0f, 0.12f, lens.pressure) }
            .lensOf(rememberCombinedBackdrop(behind, copy), lens, Color.Transparent, thickness = 10.dp, strength = 14.dp))
    }
}

@Composable
private fun Modifier.sideTab(name: String?, on: Boolean, onClick: () -> Unit): Modifier {
    val tick = rememberTick()
    return (if (name == null) this else semantics { contentDescription = name }).selectable(on, interactionSource = null, indication = FocusMark, role = Role.Tab) { tick(); onClick() }
}

@Composable
private fun SideItem(name: String, icon: ImageVector, on: Boolean, row: Boolean, item: Dp, onClick: () -> Unit) {
    val p = LocalPalette.current
    val color = if (on) p.accent else p.text
    val tablet = isTablet()
    val base = Modifier.fillMaxWidth().held(if (on) p.fill else Color.Transparent).sideTab(if (tablet) null else name, on, onClick)
    when {
        row -> Row(base.heightIn(min = 46.dp).padding(horizontal = 9.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            Glyph(icon, 22.dp, color)
            Text(name, style = glassText(15.5f, 600, color), autoSize = TextAutoSize.StepBased(11.sp, 15.5.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        tablet -> Column(base.padding(horizontal = 5.dp, vertical = 9.dp), Arrangement.spacedBy(3.dp), Alignment.CenterHorizontally) {
            Glyph(icon, 24.dp, color)
            Text(name, style = glassText(11f, 600, color), autoSize = TextAutoSize.StepBased(8.sp, 11.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        else -> Box(base.height(item), Alignment.Center) { Glyph(icon, 23.dp, color) }
    }
}
