package xyz.yuuki.navidroid.ui.glass

import android.view.accessibility.AccessibilityManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlinx.coroutines.flow.dropWhile
import kotlinx.coroutines.launch
import xyz.yuuki.navidroid.Levels
import xyz.yuuki.navidroid.ui.Aurora
import xyz.yuuki.navidroid.ui.HomeTint
import xyz.yuuki.navidroid.ui.LightBars
import xyz.yuuki.navidroid.ui.LocalNav
import xyz.yuuki.navidroid.ui.LocalPlayer
import xyz.yuuki.navidroid.ui.Route
import xyz.yuuki.navidroid.ui.Selection
import xyz.yuuki.navidroid.ui.SelectionBar
import xyz.yuuki.navidroid.ui.WithPalette
import xyz.yuuki.navidroid.ui.isTablet
import xyz.yuuki.navidroid.ui.isWide

/**
 * Liquid Glass' frame: pages at the back; above them the bar, whose glass stays while pages come and go, the dock or the
 * sidebar, and the player that grows out of the mini. [nowPlaying] is the shell's, so that a link or a switch of style
 * finds the player as it was; [page] draws a route.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GlassShell(nowPlaying: Boolean, onNowPlaying: (Boolean) -> Unit, page: @Composable (Route) -> Unit) {
    val nav = LocalNav.current
    val player = LocalPlayer.current
    val scope = rememberCoroutineScope()
    val base = LocalPalette.current
    val focus = LocalFocusManager.current
    val stack = rememberPageStack(nav)
    val ctx = LocalContext.current
    val reader = remember { ctx.getSystemService(AccessibilityManager::class.java) }
    val dock = remember { DockState(scope) { reader.isTouchExplorationEnabled } }
    val up = player?.song != null // until playback is back there's no player to cover the page with
    val sheet = remember { PlayerSheet(scope, nowPlaying && up) }
    val wide = isWide()
    val tabs = tabs(wide)
    val root = nav.stack.first()
    val tab = tabs.indexOfFirst { it.route == root } // none for Downloads in the sidebar
    var before by remember { mutableStateOf(0) } // the last tab that isn't Search
    SideEffect { if (tab in 0..<tabs.lastIndex) before = tab }

    // The player opens and closes by hand; what's remembered follows, and the other way around.
    val opened by rememberUpdatedState(onNowPlaying)
    LaunchedEffect(sheet.isOpen) { if (up) opened(sheet.isOpen) }
    LaunchedEffect(nowPlaying, up) { if (up && nowPlaying != sheet.isOpen) if (nowPlaying) sheet.open() else sheet.close() }
    LaunchedEffect(up) { if (player != null && !up) { sheet.close(); opened(false) } }
    // Whatever goes to a page from the player, or over it, closes it.
    val first = remember { nav.stack.toList() to nav.asked }
    LaunchedEffect(sheet) { snapshotFlow { nav.stack.toList() to nav.asked }.dropWhile { it == first }.collect { sheet.close(); opened(false) } }
    LaunchedEffect(sheet.covers) { if (sheet.covers) focus.clearFocus() }

    fun pick(i: Int) {
        focus.clearFocus()
        if (nav.stack.toList() == listOf(tabs[i].route)) scope.launch { stack.pages.last().toTop() }
        nav.tab(tabs[i].route)
        dock.shrink(false)
    }

    val behind = rememberLayerBackdrop()
    val sky = rememberLayerBackdrop()
    val aurora = glassAurora.value && base.dark
    SideEffect { if (!aurora) Levels.listening = false }
    val coloured by remember { derivedStateOf { stack.seen.coloured } }
    val over = if (coloured) remember(base.accent) { Palette(true, readable(base.accent, true, OVER_COLOUR)) } else base
    LightBars(coloured || sheet.isOpen)

    BoxWithConstraints(Modifier.fillMaxSize().background(base.bg)) {
        val size = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())
        val density = LocalDensity.current
        val direction = LocalLayoutDirection.current
        val column = wide && isTablet() && maxWidth > maxHeight
        val safe = WindowInsets.systemBars.union(WindowInsets.displayCutout).asPaddingValues()
        val below = safe.calculateBottomPadding()
        val lift = if (wide) maxOf(12.dp, below) else maxOf(21.dp, if (below > 30.dp) below + 6.dp else below)
        val sideStart = safe.calculateStartPadding(direction)
        val sideEnd = safe.calculateEndPadding(direction)
        val sidebar = if (!wide) 0.dp else sideStart + 12.dp + (if (column) 300.dp else if (isTablet()) 92.dp else 68.dp)
        SideEffect { dock.lift = lift; dock.wide = if (wide) sidebar to sideEnd else null }
        val edges = Edges(
            top = safe.calculateTopPadding() + if (wide) 12.dp else 6.dp, bottom = lift + (if (!wide) DOCK_HEIGHT else if (Selection.active) 118.dp else WIDE_MINI) + 20.dp,
            start = if (wide) sidebar else sideStart, end = sideEnd,
        )

        CompositionLocalProvider(LocalEdges provides edges, LocalSky provides if (aurora) sky else null) {
            fun Modifier.quiet(on: Boolean) = if (on) clearAndSetSemantics {} else this
            // With the player over it all, what's under isn't even drawn.
            Box(Modifier.fillMaxSize().graphicsLayer { alpha = if (sheet.covers) 0f else 1f }.quiet(sheet.isOpen).placedWhile { !sheet.covers }) {
                if (aurora) {
                    val here = nav.stack.last()
                    val editing = here == Route.Appearance
                    val listening = player != null && (player.isPlaying || player.loading)
                    // Recorded once, and drawn by each page as its own background.
                    Box(Modifier.fillMaxSize().alpha(0f).layerBackdrop(sky)) {
                        Aurora(player?.song?.coverArt?.takeIf { listening && !editing }, nav.tints[here], nav.arts[here], Modifier.fillMaxSize(), plain = nav.tints[here] ?: HomeTint.takeIf { here == Route.Home }, awake = { !sheet.covers && !coloured })
                    }
                }
                Box(Modifier.fillMaxSize().layerBackdrop(behind).nestedScroll(dock.onScroll)) { StackView(stack, active = !sheet.isOpen, covered = { sheet.covers }, page) }
                // Android's three buttons are drawn on the page itself: it fades out under them.
                if (below > 30.dp) Box(
                    Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(below + 28.dp)
                        .background(Brush.verticalGradient(listOf(Color.Transparent, if (coloured) Color.Black.copy(0.5f) else base.bg.copy(0.9f)))),
                )
                WithPalette(over) {
                    TopBar(stack, behind, edges)
                    val away by animateFloatAsState(if (Selection.active || WindowInsets.isImeVisible && !wide) 1f else 0f, swiftSpring(0.35f, 1f), label = "away")
                    if (wide) {
                        Sidebar(tabs, tab, behind, column, Modifier.align(Alignment.CenterStart).fillMaxHeight().width(sidebar).padding(start = sideStart + 12.dp, top = safe.calculateTopPadding() + 12.dp, bottom = maxOf(12.dp, below)), { pick(it) })
                        player?.song?.let { song ->
                            val drop: Dp = lift + WIDE_MINI + 20.dp
                            Box(Modifier.fillMaxSize().graphicsLayer { translationY = away * drop.toPx() }) {
                                val place = Modifier.inRect { dock.run { miniRect(size) } }
                                Box(place.graphicsLayer { alpha = if (sheet.p.value > 0.02f) 0f else 1f }.glass(behind, Capsule, tint = miniTint))
                                Mini(dock, player, song, place, { sheet.p.value }, sheet::open, sheet::pullFromMini, sheet::letGoFromMini)
                            }
                        }
                    } else Dock(dock, tabs, tab.coerceAtLeast(0), if (tab == tabs.lastIndex) before else tab.coerceAtLeast(0), size, behind, player, { sheet.p.value }, { away }, { pick(it) }, sheet::open, sheet::pullFromMini, sheet::letGoFromMini)
                    SelectionBar(Modifier.align(Alignment.BottomCenter).padding(start = edges.start, end = edges.end, bottom = lift).widthIn(max = 560.dp), behind)
                }
            }
            if (player != null) WithPalette(over) { GlassPlayer(sheet, dock, player, behind, size) }
        }
        // Nav's pages and not the ones being animated: on the way back those change once the one leaving is gone, when something else may have begun.
        LaunchedEffect(nav.stack.toList()) { Selection.clear(); dock.shrink(false); focus.clearFocus() }
        LaunchedEffect(Selection.active) { if (Selection.active) focus.clearFocus() } // its bar would be behind the keyboard
        BackHandler(Selection.active && !sheet.isOpen) { Selection.clear() }
    }
}
