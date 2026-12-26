package xyz.yuuki.navidroid.ui.glass

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.SaveableStateHolder
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import xyz.yuuki.navidroid.ui.Fold
import xyz.yuuki.navidroid.ui.Nav
import xyz.yuuki.navidroid.ui.Route
import xyz.yuuki.navidroid.ui.encode
import xyz.yuuki.navidroid.ui.folded

/** One page of the stack, and what it tells the bar above it. The page fills it in. */
@Stable
class Page(val key: String, val route: Route) {
    /** Over another page, and not a tab's first. */
    val deep get() = !key.startsWith("0:")

    /** The title the bar shows once the page's own has scrolled under it, as far as [under] says: 0 to 1. */
    var title by mutableStateOf("")
    var under: () -> Float by mutableStateOf({ 0f })

    /** With room for two panes, what's open of Settings beside its list: its category, and what was opened from there. */
    var inner by mutableStateOf<List<Route>>(emptyList())

    /** What the bar shows at its end; gets the backdrop its glass reads. */
    var trailing: (@Composable (Backdrop) -> Unit)? by mutableStateOf(null)

    /** The page draws the whole bar itself, as Search does with its field. */
    var ownBar by mutableStateOf(false)

    /** How far down it's being pulled past its top, in pixels. */
    var pull: () -> Float by mutableStateOf({ 0f })

    /** What a tap on the active tab does at the root. */
    var toTop: suspend () -> Unit = {}
}

val LocalPage = staticCompositionLocalOf { Page("", Route.Home) }

/** Whether this page is the one in front. The one under it stays composed, for the way back. */
val LocalFront = compositionLocalOf { true }

/** Whether any of this page is in sight: not while another page, or the player, covers it whole. */
val LocalSeen = staticCompositionLocalOf<() -> Boolean> { { true } }

/** [LocalSeen], for what never stops moving by itself. */
@Composable
fun inSight(): Boolean {
    val seen = LocalSeen.current
    return remember(seen) { derivedStateOf(seen) }.value
}

/** Measured but not placed while not [on]: transparent, a keyboard's focus would still go there. */
@Composable
fun Modifier.placedWhile(on: () -> Boolean): Modifier {
    val how by rememberUpdatedState(on)
    val placed by remember { derivedStateOf { how() } }
    return layout { m, c -> m.measure(c).let { layout(it.width, it.height) { if (placed) it.place(0, 0) } } }
}

/** There to be seen and no more: no touch, no keyboard's focus, nothing for a screen reader. */
internal fun Modifier.inert() = clearAndSetSemantics {}.focusProperties { onEnter = { cancelFocusChange() } }.focusGroup()
    .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() } } }

/** How long another tab's page takes to fade in, in nanoseconds. */
private const val SWAP = 0.25e9f

/**
 * `Nav`'s stack with its transitions. [Nav] is the only truth: this follows it, and animates what changed. [shown] is how
 * far in the page on top is, and can be caught and turned around at any point. With [panes], Settings is one page: see [folded].
 * Another tab doesn't slide: its page fades in over the [ghost] of the one that was there.
 */
@Stable
class PageStack(private val nav: Nav, private val scope: CoroutineScope, internal val holder: SaveableStateHolder, val panes: Boolean) {
    val pages = mutableStateListOf<Page>().apply { folded(nav.stack, panes).forEach { add(page(it)) } }
    val shown = Animatable(1f)
    private var swap by mutableFloatStateOf(1f) // how much of the fade over the ghost is done, in time
    private var leaving by mutableStateOf<Page?>(null)
    /** The page that was on top when another tab was picked: no longer in the stack, it's drawn as it was until the new one is all in. */
    var ghost by mutableStateOf<Page?>(null)
        private set
    /** What the page on top covers as it comes or goes, and how far over it that one is: the bar crosses what's theirs by it. */
    val under get() = ghost ?: pages.getOrNull(pages.size - 2)
    val arrived get() = if (ghost != null) ramp(0f, 1f, swap) else if (pages.size < 2) 1f else shown.value
    /** The page in use: once it's going, the one on top no longer is. */
    val front get() = pages.lastOrNull { it !== leaving }
    private var job: Job? = null
    private var velocity = 0f

    // The depth is part of it: the same album can be twice in one stack.
    private fun keyOf(f: Fold) = "${f.at}:${f.route.encode()}"
    private fun page(f: Fold) = Page(keyOf(f), f.route).apply { inner = f.inner }

    internal fun follow(stack: List<Route>) {
        val target = folded(stack, panes)
        val now = pages.filter { it !== leaving }
        val same = now.zip(target).takeWhile { (p, f) -> p.route == f.route }.size
        now.zip(target).take(same).forEach { (p, f) -> p.inner = f.inner }
        if (target.isEmpty() || same == now.size && same == target.size) return
        val was = ghost
        val crossed = swap
        settle()
        when {
            // One or more in front.
            same == now.size -> {
                target.drop(same).forEach { pages += page(it) }
                job = scope.launch { shown.snapTo(0f); shown.animateTo(1f, swiftSpring(0.42f)) }
            }
            // Back, maybe past several: only the one in front is seen leaving.
            same == target.size -> {
                while (pages.size > target.size + 1) drop(target.size)
                val top = pages.last()
                leaving = top
                val v = velocity
                job = scope.launch { shown.animateTo(0f, swiftSpring(0.40f), v); if (leaving === top) { leaving = null; drop(pages.lastIndex); shown.snapTo(1f) } }
            }
            // Another tab, or another page in this one's place.
            else -> {
                // Straight back to the one that was still fading away: it's that same page, and the fade turns around.
                val again = was?.takeIf { it.key == keyOf(target.last()) }
                // On to a third while two were crossing: the one more in sight is the one that stays.
                val old = was?.takeIf { again == null && crossed < 0.5f } ?: pages.last()
                while (pages.size > same) pages.removeAt(pages.lastIndex).let { if (it !== old) forget(it) }
                target.drop(same).forEach { f -> pages += again?.takeIf { f === target.last() }?.apply { inner = f.inner } ?: page(f) }
                // Never beside a page with its key: they'd be one and the same.
                ghost = old.takeIf { g -> pages.none { it.key == g.key } }
                swap = if (again != null) 1f - crossed else 0f
                job = scope.launch {
                    shown.snapTo(1f)
                    // Frame by frame and not by the clock: the frames a page is made in are long, and the fade would be over when they end.
                    val pace = coroutineContext[MotionDurationScale]?.scaleFactor ?: 1f
                    var last = withFrameNanos { it }
                    while (swap < 1f) withFrameNanos { swap = if (pace <= 0f) 1f else (swap + minOf(it - last, 34_000_000L) / (SWAP * pace)).coerceAtMost(1f); last = it }
                    if (ghost === old) retire()
                }
            }
        }
        velocity = 0f
    }

    /** A page on its way out when something else is asked for is taken as gone. */
    private fun settle() {
        job?.cancel()
        retire()
        val left = leaving ?: return
        leaving = null
        drop(pages.indexOf(left))
        job = scope.launch { shown.snapTo(1f) }
    }

    /** Tabs keep their place for when they come back; a page above one starts afresh next time. */
    private fun forget(p: Page) { if (p.deep) holder.removeState(p.key) }
    private fun drop(i: Int) = forget(pages.removeAt(i))
    private fun retire() { ghost?.let { ghost = null; forget(it) } }

    val canGoBack get() = nav.stack.size > 1

    /** Back is a step inside the page on top: it stays where it is, and only how far the finger went counts. */
    private val inside get() = (front?.inner?.size ?: 0) > 1
    private var pulled = 0f

    fun drag(by: Float) {
        if (!canGoBack) return
        if (leaving != null || ghost != null) settle()
        if (inside) { pulled += by; return }
        scope.launch { shown.snapTo((shown.value + by).coerceIn(0f, 1f)) }
    }

    fun release(v: Float) {
        if (leaving != null || !canGoBack) return
        val at = if (inside) 1f + pulled else shown.value
        pulled = 0f
        if (v < -1.2f || (at < 0.6f && v < 0.8f)) back(v) else if (!inside) job = scope.launch { shown.animateTo(1f, swiftSpring(0.38f), v) }
    }

    fun back(v: Float = 0f) {
        pulled = 0f
        if (inside) nav.back() else leave(v)
    }

    /** Goes back from the page on top, whatever is open in it. */
    fun leave(v: Float = 0f) {
        velocity = v
        // A category isn't a step of its own beside the list it was picked from.
        repeat((front?.inner?.size ?: 0) + 1) { nav.back() }
    }

}

@Composable
fun rememberPageStack(nav: Nav): PageStack {
    val scope = rememberCoroutineScope()
    val holder = rememberSaveableStateHolder()
    val panes = hasPanes()
    // Another stack and not a change in this one: with the phone turned, nothing should be seen coming or going.
    val stack = remember(nav, panes) { PageStack(nav, scope, holder, panes) }
    LaunchedEffect(stack) { snapshotFlow { nav.stack.toList() }.collect(stack::follow) }
    return stack
}

/** A swipe back from the left edge, before a row or a carousel there takes it. Up and down it's still theirs. */
private fun Modifier.fromEdge(stack: PageStack) = pointerInput(stack) {
    awaitEachGesture {
        val d = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        if (d.position.x > 18.dp.toPx() || !stack.canGoBack) return@awaitEachGesture
        val speed = VelocityTracker()
        var going = false
        while (true) {
            val c = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == d.id } ?: break
            speed.addPointerInputChange(c)
            if (!c.pressed || c.isConsumed) { if (going) stack.release(if (c.isConsumed) 1f else -speed.calculateVelocity().x / size.width); break }
            val moved = c.position - d.position
            if (!going && (abs(moved.y) > viewConfiguration.touchSlop || c.uptimeMillis - d.uptimeMillis > viewConfiguration.longPressTimeoutMillis)) break
            if (going || moved.x > viewConfiguration.touchSlop) { going = true; stack.drag(-c.positionChange().x / size.width); c.consume() }
        }
    }
}

@Composable
fun StackView(stack: PageStack, active: Boolean, covered: () -> Boolean, content: @Composable (Route) -> Unit) {
    PredictiveBackHandler(active && stack.canGoBack) { gesture ->
        try {
            var before = 0f
            gesture.collect { stack.drag((before - it.progress) * 0.35f); before = it.progress }
            stack.back()
        } catch (e: CancellationException) {
            stack.release(1f)
            throw e
        }
    }
    BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black).fromEdge(stack)) {
        val width = constraints.maxWidth.toFloat()
        val drag = rememberDraggableState { stack.drag(-it / width) }
        val n = stack.pages.size
        val ghost = stack.ghost
        // In one loop, so that a page is still itself, where it was scrolled to, once it's the ghost.
        (listOfNotNull(ghost) + stack.pages.takeLast(2)).forEach { page ->
            key(page.key) {
                val i = stack.pages.indexOf(page)
                val gone = page === ghost
                val onTop = i == n - 1
                val front = page === stack.front
                Box(
                    Modifier.fillMaxSize().graphicsLayer {
                        val a = stack.shown.value
                        if (onTop) {
                            translationX = (1f - a) * size.width
                            if (a < 1f) { clip = true; shape = RoundedCornerShape(SCREEN_RADIUS * ramp(0f, 0.06f, 1f - a)) }
                            if (ghost != null) stack.arrived.let { alpha = it; scaleX = mix(0.975f, 1f, it); scaleY = scaleX }
                        } else if (!gone) {
                            translationX = -0.3f * a * size.width
                            alpha = if (a >= 1f) 0f else 1f // Covered whole, it isn't drawn.
                        }
                    }.drawWithContent {
                        drawContent()
                        if (!onTop && !gone) drawRect(Color.Black, alpha = (0.10f * stack.shown.value).coerceIn(0f, 1f))
                    }
                        // From anywhere else, unless a carousel or a row claims the drag.
                        .draggable(drag, Orientation.Horizontal, enabled = front && i > 0, onDragStopped = { stack.release(-it / width) })
                        .then(if (gone) Modifier.inert() else if (front) Modifier else Modifier.clearAndSetSemantics {}).placedWhile { gone || onTop || stack.shown.value < 1f },
                ) {
                    val seen = remember(page) { { !covered() && (stack.shown.value < 1f || stack.pages.lastOrNull() === page || stack.ghost === page) } }
                    CompositionLocalProvider(LocalPage provides page, LocalFront provides front, LocalSeen provides seen) { stack.holder.SaveableStateProvider(page.key) { if (stack.panes && page.route == Route.Settings) SettingsPanes(stack, page, content) else content(page.route) } }
                }
            }
        }
    }
}
