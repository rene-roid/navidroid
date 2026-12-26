package xyz.yuuki.navidroid.ui.glass

import android.annotation.SuppressLint
import android.view.View
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.SpringSpec
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalContext
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.currentCompositionLocalContext
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.dialog
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Something open above the page. It stays composed, [leaving], until its way out ends. */
@Stable
class Overlay internal constructor(locals: CompositionLocalContext, internal val exit: SpringSpec<Float>) {
    /** 0 closed, 1 open. */
    val shown = Animatable(0f)
    var leaving by mutableStateOf(false)
        internal set
    internal var locals by mutableStateOf(locals)
    internal var content: @Composable (Backdrop) -> Unit = {}
    internal var layer: LayerBackdrop? = null
}

@Stable
class Overlays internal constructor(private val scope: CoroutineScope) {
    internal val list = mutableStateListOf<Overlay>()
    val any get() = list.isNotEmpty()

    internal fun open(o: Overlay, enter: SpringSpec<Float>) {
        list += o
        scope.launch { o.shown.animateTo(1f, enter) }
    }

    internal fun close(o: Overlay) {
        o.leaving = true
        scope.launch { try { o.shown.animateTo(0f, o.exit) } finally { list -= o } }
    }
}

val LocalOverlays = staticCompositionLocalOf<Overlays?> { null }

/**
 * Where menus, dialogs and sheets of Liquid Glass live: above [content] in the same window, because glass can only refract
 * what its own window draws. In Classic it is a plain box and Material's open their own windows as ever.
 */
@SuppressLint("UnusedBoxWithConstraintsScope")
@Composable
fun OverlayHost(content: @Composable () -> Unit) {
    val scope = rememberCoroutineScope()
    val overlays = remember(scope) { Overlays(scope) }
    val all = rememberLayerBackdrop()
    val glass = isGlass
    val input = LocalInputModeManager.current
    val back = LocalOnBackPressedDispatcherOwner.current
    val view = LocalView.current
    // A keyboard goes back to where it was.
    var from by remember { mutableStateOf<(() -> Unit)?>(null) }
    LaunchedEffect(overlays.any) { if (!overlays.any) { if (input.inputMode == InputMode.Keyboard) from?.invoke(); from = null } }
    // Escape closes what's open, as it does Material's, also when it was opened by touch and nothing in it has the focus.
    fun escape(k: android.view.KeyEvent) = (k.keyCode == android.view.KeyEvent.KEYCODE_ESCAPE).also { if (it && k.action == android.view.KeyEvent.ACTION_UP && overlays.list.any { o -> !o.leaving }) back?.onBackPressedDispatcher?.onBackPressed() }
    if (overlays.any) DisposableEffect(view) {
        val keys = View.OnUnhandledKeyEventListener { _, k -> escape(k) }
        view.addOnUnhandledKeyEventListener(keys)
        onDispose { view.removeOnUnhandledKeyEventListener(keys) }
    }
    CompositionLocalProvider(LocalOverlays provides overlays) {
        Box(propagateMinConstraints = true) {
            // What's behind something open is not read out, and a keyboard can't go there.
            Box(
                if (!glass) Modifier else Modifier.layerBackdrop(all).then(if (overlays.any) Modifier.clearAndSetSemantics {} else Modifier)
                    .focusProperties { onEnter = { if (overlays.list.any { !it.leaving }) cancelFocusChange() } }.focusGroup(),
                propagateMinConstraints = true,
            ) { content() }
            overlays.list.forEachIndexed { i, o ->
                key(o) {
                    val own = rememberLayerBackdrop()
                    o.layer = own
                    val below = listOf(all) + overlays.list.take(i).mapNotNull { it.layer }
                    // It keeps one slot per layer: with a menu gone from under a sheet they'd no longer match.
                    val behind = key(below.size) { rememberCombinedBackdrop(*below.toTypedArray()) }
                    CompositionLocalProvider(o.locals) {
                        CompositionLocalProvider(LocalOverlays provides overlays) {
                            val into = remember { FocusRequester() }
                            var fresh by remember { mutableStateOf(false) } // a key held since before this opened isn't for it
                            // Its own composition, done while laying out and so after its caller's. In the caller's frame but before it, what
                            // the caller captured could change without this ever hearing: a list that loads just then stayed on its spinner.
                            BoxWithConstraints(Modifier.fillMaxSize().onPreviewKeyEvent { if (it.type == KeyEventType.KeyDown && it.nativeKeyEvent.repeatCount == 0) fresh = true; !fresh }
                                .onKeyEvent { i == overlays.list.lastIndex && escape(it.nativeKeyEvent) }
                                .focusRequester(into).focusGroup().layerBackdrop(own).then(if (i < overlays.list.lastIndex) Modifier.clearAndSetSemantics {} else Modifier)) {
                                o.content(behind)
                                // From the first key on. Not by touch: it would open the keyboard on a field.
                                val keys = input.inputMode == InputMode.Keyboard && i == overlays.list.lastIndex
                                LaunchedEffect(o, keys) {
                                    if (!keys) return@LaunchedEffect
                                    if (from == null) from = lastFocus
                                    if (!into.saveFocusedChild()) into.requestFocus() // unless a field in it has it
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Shows [content] above the page for as long as this is composed. */
@Composable
private fun Above(enter: SpringSpec<Float>, exit: SpringSpec<Float>, content: @Composable (Overlay, Backdrop) -> Unit) {
    if (!LocalFront.current) return // its page went under another, opened from a widget or a link
    val overlays = LocalOverlays.current ?: return
    val locals = currentCompositionLocalContext
    val latest by rememberUpdatedState(content)
    val o = remember { Overlay(locals, exit).also { o -> o.content = { latest(o, it) } } }
    SideEffect { if (!o.leaving) o.locals = locals }
    DisposableEffect(o) {
        overlays.open(o, enter)
        onDispose { overlays.close(o) }
    }
}

@Composable
private fun Scrim(o: Overlay, strength: Float, onTap: () -> Unit) = Box(
    Modifier.fillMaxSize().drawBehind { drawRect(Color.Black, alpha = (strength * o.shown.value).coerceIn(0f, 1f)) }
        // On the way up: a swipe back starts with a touch here too, and closing at once would leave it the page to close as well.
        .pointerInput(o) { detectTapGestures { if (!o.leaving) onTap() } },
)

/** A pane whose own glass is what the controls on it refract. */
@Composable
private fun PaneContent(pane: Backdrop, content: @Composable () -> Unit) =
    CompositionLocalProvider(LocalBehind provides pane, LocalContentColor provides LocalPalette.current.text, LocalTextStyle provides glassText(17f), content = content)

/** A rounded shape whose radius is read while drawing. */
fun liveRadius(px: () -> Float) = RoundedCornerShape(object : CornerSize { override fun toPx(shapeSize: Size, density: Density) = px().coerceAtLeast(0f) })

// ---- where things are -------------------------------------------------------------------------

/** Remembers where an element is, so that a menu can grow from it. */
@Stable
class Anchor {
    var at: LayoutCoordinates? = null
    /** The menu that came out of it, while there is one. */
    var menu by mutableStateOf<Overlay?>(null)
    /** Unclipped: a card cut by the edge of the screen is lifted whole. */
    val rect: Rect get() = at?.takeIf { it.isAttached }?.let { it.findRootCoordinates().localBoundingBoxOf(it, clipBounds = false) } ?: Rect.Zero
}

@Composable fun rememberAnchor() = remember { Anchor() }
fun Modifier.anchor(a: Anchor) = onGloballyPositioned { a.at = it }

/** Away while its copy is lifted beside the menu: from when the copy is opaque, or it would blink. */
fun Modifier.lifts(a: Anchor) = graphicsLayer { alpha = if ((a.menu?.shown?.value ?: 0f) >= 0.2f) 0f else 1f }

/** Puts the content in a rectangle that may change every frame. */
fun Modifier.inRect(r: Density.() -> Rect) = layout { m, _ ->
    val q = r()
    val p = m.measure(Constraints.fixed(q.width.roundToInt().coerceAtLeast(0), q.height.roundToInt().coerceAtLeast(0)))
    layout(p.width, p.height) { p.place(q.left.roundToInt(), q.top.roundToInt()) }
}

// ---- menus ------------------------------------------------------------------------------------

internal class MenuEntry(var bounds: Rect = Rect.Zero, var enabled: Boolean = true, var action: () -> Unit = {})

/** The open menu: its rows sign up, and the finger may press one, or slide over them and let go. */
@Stable
class MenuState internal constructor(internal val overlay: Overlay) {
    private val entries = mutableStateListOf<MenuEntry>()
    private var marked by mutableStateOf<MenuEntry?>(null)
    internal var panel: LayoutCoordinates? = null
    /** Too tall for the screen: it scrolls, and sliding over it does that instead of choosing. */
    internal var scrolls by mutableStateOf(false)

    internal fun at(o: Offset) = entries.firstOrNull { it.enabled && it.bounds.contains(o) }
    internal fun mark(e: Any?) = (e != marked).also { marked = e as MenuEntry? }
    internal fun run() { marked?.let { m -> marked = null; if (!overlay.leaving) m.action() } }

    @Composable
    internal fun entry(enabled: Boolean, action: () -> Unit): Pair<Modifier, Boolean> {
        val e = remember { MenuEntry() }
        SideEffect { e.enabled = enabled; e.action = action }
        DisposableEffect(e) { entries += e; onDispose { entries -= e } }
        val p = LocalPalette.current
        val on = marked === e
        return Modifier.onGloballyPositioned { c -> panel?.takeIf { it.isAttached }?.let { e.bounds = it.localBoundingBoxOf(c, clipBounds = false) } }
            .clip(RoundedCornerShape(22.dp)).background(if (on) p.text.copy(0.12f) else Color.Transparent)
            .then(
                if (scrolls) Modifier.tap(enabled = enabled) { if (!overlay.leaving) action() }
                // The panel takes the touches; this is for a keyboard.
                else Modifier.onFocusChanged { if (it.isFocused) marked = e else if (marked === e) marked = null }.onKeyEvent { k ->
                    val chooses = enabled && (k.key == Key.Enter || k.key == Key.NumPadEnter || k.key == Key.DirectionCenter || k.key == Key.Spacebar)
                    if (chooses && k.type == KeyEventType.KeyUp && !overlay.leaving) action()
                    chooses
                }.focusable(enabled),
            )
            .semantics(mergeDescendants = true) { role = Role.Button; if (enabled) onClick { if (!overlay.leaving) action(); true } else disabled() } to on
    }
}

val LocalMenu = staticCompositionLocalOf<MenuState?> { null }

/** Width of a menu for the text size in use: it grows with large text, up to 1.4 times. */
@Composable
private fun menuScale() = LocalDensity.current.fontScale.coerceIn(1f, 1.4f)

/**
 * A menu that grows out of [anchor], or beside [preview], what was pressed and held, lifted off the page.
 * [content] is made of [GlassMenuItem], [MenuShortcuts] and [MenuRule].
 */
@Composable
fun GlassMenu(open: Boolean, onDismiss: () -> Unit, anchor: Anchor, preview: (@Composable () -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    if (!open) return
    val front = LocalFront.current
    LaunchedEffect(front) { if (!front) onDismiss() } // or it would be there again on the way back
    // It keeps the colours it opened with, even if what it does changes the page.
    val palette = LocalPalette.current
    val kept = remember { palette }
    Above(swiftSpring(0.42f, 0.78f), swiftSpring(0.30f, 0.95f)) { o, behind ->
        DisposableEffect(o) { anchor.menu = o; onDispose { if (anchor.menu === o) anchor.menu = null } }
        CompositionLocalProvider(LocalPalette provides kept) { MenuPanel(o, behind, remember { anchor.rect }, preview, onDismiss, content) }
    }
}

@Composable
private fun MenuPanel(o: Overlay, behind: Backdrop, from: Rect, preview: (@Composable () -> Unit)?, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val p = LocalPalette.current
    val density = LocalDensity.current
    val h = LocalHapticFeedback.current
    val menu = remember(o) { MenuState(o) }
    val dismiss by rememberUpdatedState(onDismiss)
    BackHandler(!o.leaving) { dismiss() }
    val insets = WindowInsets.systemBars.union(WindowInsets.displayCutout).union(WindowInsets.ime)
    BoxWithConstraints(Modifier.fillMaxSize().pointerInput(o) { detectTapGestures { if (!o.leaving) dismiss() } }) {
        val screen = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())
        val margin = with(density) { 12.dp.toPx() }
        val roof = insets.getTop(density) + margin
        val floor = screen.height - insets.getBottom(density) - margin
        val width = minOf(with(density) { 250.dp.toPx() } * menuScale(), screen.width - 2 * margin)
        val gap = with(density) { 14.dp.toPx() }
        // A wide row opens its menu from its end, where its value is.
        val origin = if (preview == null && from.width > with(density) { 130.dp.toPx() }) Rect(Offset(from.right - with(density) { 64.dp.toPx() }, from.center.y - with(density) { 22.dp.toPx() }), Size(with(density) { 52.dp.toPx() }, with(density) { 44.dp.toPx() })) else from
        // A card cut by the edge comes whole into the screen as its menu opens, and a row as wide as the screen clears both sides.
        val lifted = if (preview == null) origin else minOf(origin.width, screen.width - 2 * margin).let { w ->
            Rect(Offset(origin.left.coerceIn(margin, maxOf(margin, screen.width - margin - w)), origin.top.coerceIn(roof, maxOf(roof, floor - origin.height))), Size(w, origin.height))
        }
        var push by remember { mutableFloatStateOf(0f) } // down, to leave the menu room over what it's for
        if (preview != null) {
            Box(Modifier.fillMaxSize().drawBehind { drawRect(Color.Black, alpha = (if (p.dark) 0.34f else 0.20f) * o.shown.value.coerceIn(0f, 1f)) })
            Box(
                Modifier.offset { val v = o.shown.value; IntOffset(mix(origin.left, lifted.left, v).roundToInt(), mix(origin.top, lifted.top + push, v).roundToInt()) }
                    .size(with(density) { lifted.width.toDp() }, with(density) { lifted.height.toDp() })
                    .graphicsLayer { val e = 1f + minOf(0.04f, margin / lifted.width) * o.shown.value; scaleX = e; scaleY = e; alpha = ramp(0f, 0.2f, o.shown.value) },
            ) { preview() }
        }
        val rightwards = lifted.center.x > screen.width / 2 + margin // a row across the screen isn't quite centred
        val end = remember { FloatArray(4) } // where the open panel is: left, top, height, 1 when it opens upwards
        fun place(natural: Float): Rect {
            val left = (if (rightwards) lifted.right - width else lifted.left).coerceIn(margin, maxOf(margin, screen.width - width - margin))
            val below = if (preview != null) lifted.bottom + gap else lifted.top
            val height = natural.coerceAtMost((floor - roof).coerceAtLeast(0f))
            val up = below + height > floor
            push = if (preview == null || !up) 0f else (roof + height + gap - lifted.top).coerceIn(0f, maxOf(0f, floor - lifted.bottom))
            val top = (if (!up) below else if (preview != null) lifted.top + push - gap - height else lifted.bottom - height).coerceIn(roof, maxOf(roof, floor - height))
            end[0] = left; end[1] = top; end[2] = height; end[3] = if (up) 1f else 0f
            return Rect(Offset(left, top), Size(width, height))
        }
        fun now(open: Rect): Rect {
            // From a button, the button itself becomes the panel; beside a preview it sprouts from its corner.
            val start = if (preview == null) origin else Rect(
                Offset(if (rightwards) open.right - width * 0.3f else open.left, if (end[3] == 1f) open.bottom - open.height * 0.2f else open.top), Size(width * 0.3f, open.height * 0.2f),
            )
            return mix(start, open, o.shown.value.coerceAtLeast(0f))
        }
        val pane = rememberLayerBackdrop()
        val round = with(density) { 32.dp.toPx() }
        Box(
            Modifier.layout { m, _ ->
                val natural = m.maxIntrinsicHeight(width.roundToInt()).toFloat()
                val open = place(natural)
                menu.scrolls = natural > open.height + 1f
                val q = now(open)
                val placed = m.measure(Constraints.fixed(q.width.roundToInt().coerceAtLeast(0), q.height.roundToInt().coerceAtLeast(0)))
                layout(placed.width, placed.height) { placed.place(q.left.roundToInt(), q.top.roundToInt()) }
            }.graphicsLayer { alpha = if (preview != null || o.leaving) ramp(0f, 0.25f, o.shown.value) else ramp(-0.01f, 0.06f, o.shown.value); compositingStrategy = CompositingStrategy.ModulateAlpha }
                .glass(behind, remember(o) { liveRadius { mix(minOf(origin.height, origin.width) / 2, round, o.shown.value.coerceIn(0f, 1f)) } }, tone = panelColor(), lens = 18.dp, tint = panelTint, exportTo = pane)
                .onGloballyPositioned { menu.panel = it }
                .pointerInput(menu, menu.scrolls) {
                    if (menu.scrolls) return@pointerInput
                    awaitEachGesture {
                        val d = awaitFirstDown(); d.consume(); menu.mark(menu.at(d.position))
                        while (true) {
                            val c = awaitPointerEvent().changes.first()
                            if (!c.pressed && c.isConsumed) { menu.mark(null); return@awaitEachGesture } // taken away by the system
                            c.consume()
                            if (!c.pressed) break
                            if (menu.mark(menu.at(c.position)) && haptics.value) h.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        }
                        if (haptics.value) h.performHapticFeedback(HapticFeedbackType.Confirm)
                        menu.run()
                    }
                }.semantics { paneTitle = "Menu" },
        ) {
            Column(
                Modifier.layout { m, c ->
                    // Asked how tall it would like to be, it answers for what it holds.
                    if (!c.hasBoundedHeight) return@layout m.measure(c).let { layout(it.width, it.height) {} }
                    // Always laid out as it will be open, whatever the size of the panel right now.
                    val inner = m.measure(Constraints.fixed(width.roundToInt(), end[2].roundToInt()))
                    layout(c.maxWidth, c.maxHeight) { inner.place(if (rightwards) c.maxWidth - inner.width else 0, if (end[3] == 1f) c.maxHeight - inner.height else 0) }
                }.graphicsLayer {
                    val v = ramp(0.30f, 0.85f, o.shown.value); alpha = v
                    val e = mix(0.72f, 1f, o.shown.value.coerceAtMost(1f)); scaleX = e; scaleY = e
                    transformOrigin = TransformOrigin(if (rightwards) 1f else 0f, end[3])
                    val b = (1f - v) * 10.dp.toPx(); renderEffect = if (b > 0.5f) BlurEffect(b, b) else null
                }.verticalScroll(rememberScrollState(), enabled = menu.scrolls, flingBehavior = IosFling).padding(8.dp),
            ) { CompositionLocalProvider(LocalMenu provides menu) { PaneContent(pane) { content() } } }
        }
    }
}

@Composable
fun GlassMenuItem(text: @Composable () -> Unit, onClick: () -> Unit, enabled: Boolean = true, danger: Boolean = false, leading: (@Composable () -> Unit)? = null, trailing: (@Composable () -> Unit)? = null) {
    val menu = LocalMenu.current ?: return
    val p = LocalPalette.current
    val (mark, _) = menu.entry(enabled, onClick)
    val color = (if (danger) p.danger else p.text).let { if (enabled) it else it.copy(alpha = .35f) }
    Row(
        mark.fillMaxWidth().heightIn(min = 44.dp * menuScale()).padding(start = if (leading != null) 17.dp else 20.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
        Arrangement.spacedBy(10.dp), Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalContentColor provides color, LocalTextStyle provides glassText(16.5f, color = color, leading = 1.2f)) {
            if (leading != null) Box(Modifier.size(24.dp), Alignment.Center) { leading() }
            Box(Modifier.weight(1f)) { text() }
            trailing?.invoke()
        }
    }
}

/** Up to four actions in a row at the top of a menu, icon over name. */
@Composable
fun MenuShortcuts(content: @Composable RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth(), content = content)
    MenuRule()
}

@Composable
fun RowScope.MenuShortcut(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, enabled: Boolean = true, tint: Color = LocalPalette.current.text, onClick: () -> Unit) {
    val menu = LocalMenu.current ?: return
    val (mark, _) = menu.entry(enabled, onClick)
    Column(
        mark.weight(1f).heightIn(min = 66.dp).padding(horizontal = 2.dp, vertical = 8.dp), Arrangement.spacedBy(6.dp, Alignment.CenterVertically), Alignment.CenterHorizontally,
    ) {
        val c = if (enabled) tint else tint.copy(alpha = .35f)
        Glyph(icon, 22.dp, c)
        androidx.compose.material3.Text(label, style = glassText(11.5f, 500, if (enabled) LocalPalette.current.text else c), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
    }
}

@Composable
fun MenuRule() = Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp).background(LocalPalette.current.text.copy(0.18f)).heightIn(min = 0.7.dp))

/**
 * A round glass button that turns into its menu. [beside] shares the capsule with it, as in iOS' bars. [content] gets what closes the menu.
 */
@Composable
fun GlassMenuButton(
    behind: Backdrop, modifier: Modifier = Modifier, side: Dp = 44.dp, label: String = "More", beside: (@Composable RowScope.() -> Unit)? = null, content: @Composable ColumnScope.(close: () -> Unit) -> Unit,
) {
    val a = rememberAnchor()
    var open by remember { mutableStateOf(false) }
    val q = rememberPress()
    // The panel fades just as the button comes back.
    Row(
        modifier.anchor(a).graphicsLayer {
            val o = a.menu
            alpha = when { o == null -> 1f; o.leaving -> 1f - ramp(0f, 0.25f, o.shown.value); else -> 0f }
            compositingStrategy = CompositingStrategy.ModulateAlpha
        }.glass(behind, Capsule, q, lens = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        beside?.invoke(this)
        Box(Modifier.size(side).tap(label, mark = if (beside == null) FocusMark else HeldDisc) { open = true }, Alignment.Center) { Glyph(GlassIcons.More, 20.dp) }
    }
    GlassMenu(open, { open = false }, a) { content { open = false } }
}

// ---- dialogs ----------------------------------------------------------------------------------

/** Set for the buttons of a dialog, which are drawn as capsules side by side. */
val LocalInDialog = staticCompositionLocalOf { false }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GlassDialog(onDismiss: () -> Unit, title: (@Composable () -> Unit)?, text: (@Composable () -> Unit)?, confirm: @Composable () -> Unit, cancel: (@Composable () -> Unit)?) =
    Above(swiftSpring(0.34f, 0.82f), swiftSpring(0.22f, 1f)) { o, behind ->
        val p = LocalPalette.current
        val dismiss by rememberUpdatedState(onDismiss)
        BackHandler(!o.leaving) { dismiss() }
        Scrim(o, if (p.dark) 0.42f else 0.26f) { dismiss() }
        val pane = rememberLayerBackdrop()
        Box(Modifier.fillMaxSize().imePadding().windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout)).padding(20.dp), Alignment.Center) {
            Column(
                Modifier.graphicsLayer {
                    val v = o.shown.value
                    alpha = ramp(0f, if (o.leaving) 1f else 0.6f, v); compositingStrategy = CompositingStrategy.ModulateAlpha
                    val e = if (o.leaving) mix(0.97f, 1f, v) else mix(1.14f, 1f, v); scaleX = e; scaleY = e
                }.glass(behind, RoundedCornerShape(34.dp), tone = panelColor(), lens = 22.dp, exportTo = pane, tint = panelTint)
                    .pointerInput(Unit) { detectTapGestures { } }.semantics { paneTitle = "Dialog"; dialog(); dismiss { dismiss(); true } }
                    .widthIn(max = 340.dp).fillMaxWidth().padding(16.dp),
            ) {
                PaneContent(pane) {
                    // On a phone on its side the keyboard leaves room for little more than the buttons: there they scroll with the rest.
                    val low = WindowInsets.isImeVisible && LocalConfiguration.current.screenHeightDp < 480
                    val scroll = rememberScrollState()
                    Column(if (low) Modifier.verticalScroll(scroll) else Modifier) {
                        Column((if (low) Modifier else Modifier.weight(1f, fill = false).verticalScroll(scroll)).padding(horizontal = 8.dp)) {
                            if (title != null) CompositionLocalProvider(LocalTextStyle provides glassText(18f, 700)) { Box(Modifier.padding(top = 6.dp)) { title() } }
                            if (text != null) CompositionLocalProvider(LocalTextStyle provides glassText(15f, 400, leading = 1.32f)) { Box(Modifier.padding(top = 8.dp)) { text() } }
                        }
                        CompositionLocalProvider(LocalInDialog provides true) {
                            // Side by side, or one over the other when large text wouldn't fit.
                            if (LocalDensity.current.fontScale > 1.25f) Column(Modifier.padding(top = 18.dp), Arrangement.spacedBy(8.dp)) { confirm(); cancel?.invoke() }
                            else Row(Modifier.padding(top = 18.dp), Arrangement.spacedBy(10.dp)) {
                                if (cancel != null) Box(Modifier.weight(1f)) { cancel() }
                                Box(Modifier.weight(1f)) { confirm() }
                            }
                        }
                    }
                }
            }
        }
    }

// ---- sheets -----------------------------------------------------------------------------------

/** The rounding of the glass by the screen's own corners. */
val SCREEN_RADIUS = 44.dp

/** A sheet as tall as its content: a pane of glass off the edges, dragged down to close, also from the top of its list. */
@Composable
fun GlassSheet(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) = Above(swiftSpring(0.42f, 0.86f), swiftSpring(0.32f, 1f)) { o, behind ->
    val p = LocalPalette.current
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    val dismiss by rememberUpdatedState({ focus.clearFocus(); onDismiss() })
    var height by remember { mutableFloatStateOf(1f) }
    val drag = remember { Animatable(0f) }
    fun pull(d: Float) { if (!o.leaving) scope.launch { drag.snapTo((drag.value + if (drag.value + d < 0f) d * 0.2f else d).coerceAtLeast(-24f)) } }
    fun release(v: Float) { if (o.leaving) return; scope.launch {
        // Asked to close it may stay, to ask whether to discard what's written.
        if (v > 900f || (drag.value > height * 0.3f && v > -300f)) { dismiss(); repeat(2) { withFrameNanos { } }; if (o.leaving) return@launch }
        drag.animateTo(0f, swiftSpring(0.4f, 0.85f, 0.5f))
    } }
    BackHandler(!o.leaving) { dismiss() }
    Scrim(o, if (p.dark) 0.36f else 0.22f) { dismiss() }
    val pane = rememberLayerBackdrop()
    val list = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (drag.value <= 0f || available.y >= 0f) return Offset.Zero
                val used = maxOf(available.y, -drag.value)
                pull(used)
                return Offset(0f, used)
            }
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput || available.y <= 0f) return Offset.Zero
                pull(available.y)
                return Offset(0f, available.y)
            }
            override suspend fun onPreFling(available: Velocity): Velocity {
                if (drag.value <= 0f) return Velocity.Zero
                release(available.y)
                return available
            }
        }
    }
    val hand = rememberDraggableState(::pull)
    Box(Modifier.fillMaxSize().imePadding().windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.displayCutout).union(WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal))).padding(top = 28.dp), Alignment.BottomCenter) {
        Column(
            Modifier.padding(8.dp).graphicsLayer { translationY = (1f - o.shown.value) * (size.height + 48.dp.toPx()) + drag.value }
                .onSizeChanged { height = it.height.toFloat() }
                .draggable(hand, Orientation.Vertical, enabled = !o.leaving, onDragStopped = { release(it) })
                .pointerInput(Unit) { detectTapGestures { } }
                .glass(behind, RoundedCornerShape(34.dp, 34.dp, SCREEN_RADIUS, SCREEN_RADIUS), tone = panelColor(), lens = 22.dp, exportTo = pane, tint = panelTint)
                .semantics { paneTitle = "Sheet"; dialog(); dismiss { dismiss(); true } }
                .widthIn(max = 560.dp).fillMaxWidth().nestedScroll(list).windowInsetsPadding(WindowInsets.navigationBars),
        ) {
            Box(Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp, bottom = 14.dp).background(p.text3, Capsule).size(38.dp, 5.dp))
            PaneContent(pane) { content() }
        }
    }
}
