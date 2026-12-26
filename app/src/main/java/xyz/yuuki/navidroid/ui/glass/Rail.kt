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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlin.math.roundToInt
import xyz.yuuki.navidroid.ui.LibraryScreen
import xyz.yuuki.navidroid.ui.LocalNav
import xyz.yuuki.navidroid.ui.Route
import xyz.yuuki.navidroid.ui.isTablet
import xyz.yuuki.navidroid.ui.settingsAt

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
            val each = constraints.maxHeight / count
            val gap = if (tablet || with(density) { 48.dp.roundToPx() + 4.dp.roundToPx() <= each }) 4.dp else 2.dp
            val room = with(density) { each - gap.roundToPx() }
            val item = with(density) { room.toDp().coerceIn(44.dp, 48.dp) }
            val scroll = !tablet && with(density) { room < 44.dp.roundToPx() }
            Column(Modifier.fillMaxSize().then(if (scroll) Modifier.verticalScroll(rememberScrollState(), flingBehavior = IosFling) else Modifier), Arrangement.spacedBy(gap)) {
                if (!tablet && !scroll) RailTabs(selected, item, gap, rememberCombinedBackdrop(behind, pane), onPick)
                else TABS.forEachIndexed { i, t ->
                    // The library is right below.
                    if (!column || t.route != Route.Library) SideItem(t.name, t.icon, i == selected, column, item) { onPick(i) }
                }
                if (column) Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(20.dp))) {
                    CompositionLocalProvider(LocalBehind provides pane, LocalEdges provides Edges(bottom = 8.dp)) { LibraryScreen(column = true) }
                } else Spacer(Modifier.weight(1f))
                val open = { if (!downloads) nav.go(Route.Downloads) }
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

/** Only the tabs share a lens. The real buttons under its touch surface stay in the keyboard and accessibility trees. */
@Composable
private fun RailTabs(selected: Int, item: Dp, gap: Dp, behind: Backdrop, onPick: (Int) -> Unit) {
    val p = LocalPalette.current
    val scope = rememberCoroutineScope()
    val copy = rememberLayerBackdrop()
    val now by rememberUpdatedState(selected)
    val pick by rememberUpdatedState(onPick)
    val height = with(LocalDensity.current) { item.roundToPx().toFloat() }
    val step = height + with(LocalDensity.current) { gap.roundToPx() }
    val lens = remember(height, step) {
        var y = 0f
        LensDrag(
            scope, selected.coerceAtLeast(0).toFloat(), 0f..TABS.lastIndex.toFloat(), pressedScale = 1.15f, pressedScaleX = 1.38f, upright = true,
            onStart = { y = (it.y - height / 2) / step; follow(y) }, onMove = { y += it.y / step; follow(y) }, stays = true,
            onRelease = { target.roundToInt().let { travel(it.toFloat()); pick(it) } }, onCancel = { if (now >= 0) travel(now.toFloat()) },
        )
    }
    LaunchedEffect(selected, lens) { if (selected >= 0) lens.settle(selected) }
    Box(Modifier.fillMaxWidth()) {
        val pill = Modifier.fillMaxWidth().height(item)
        if (selected >= 0) Box(pill.graphicsLayer { translationY = lens.value * step; alpha = 1f - lens.pressure }.background(p.fill, Capsule))
        Column(verticalArrangement = Arrangement.spacedBy(gap)) {
            TABS.forEachIndexed { i, t ->
                Box(pill.sideTab(t.name, i == selected) { onPick(i) }, Alignment.Center) {
                    Glyph(t.icon, 23.dp, p.text, Modifier.graphicsLayer {
                        if (i == selected) colorFilter = ColorFilter.tint(lerp(p.accent, p.text, lens.pressure))
                    })
                }
            }
        }
        Column(Modifier.matchParentSize().clearAndSetSemantics {}.alpha(0f).layerBackdrop(copy), Arrangement.spacedBy(gap)) {
            TABS.forEach { t -> Box(pill, Alignment.Center) { Glyph(t.icon, 27.dp, p.accent) } }
        }
        Box(Modifier.matchParentSize().then(lens.gestures))
        Box(pill.graphicsLayer { translationY = lens.value * step; alpha = ramp(0f, 0.12f, lens.pressure) }
            .lensOf(rememberCombinedBackdrop(behind, copy), lens, Color.Transparent, thickness = 10.dp, strength = 14.dp))
    }
}

@Composable
private fun Modifier.sideTab(name: String?, on: Boolean, onClick: () -> Unit): Modifier {
    val h = LocalHapticFeedback.current
    return (if (name == null) this else semantics { contentDescription = name }).selectable(on, interactionSource = null, indication = FocusMark, role = Role.Tab) { if (haptics.value) h.performHapticFeedback(HapticFeedbackType.ContextClick); onClick() }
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
