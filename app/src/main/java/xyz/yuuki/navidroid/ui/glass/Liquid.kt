// DampedDragAnimation and inspectDragGestures: ported from Backdrop's catalogue (© Kyant, Apache-2.0),
// https://github.com/Kyant0/AndroidLiquidGlass, with the bounded release that 896kb/ai-usage-companion (MIT) added.
package xyz.yuuki.navidroid.ui.glass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.MutatorMutex
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.positionChangeIgnoreConsumed
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastFirstOrNull
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.android.awaitFrame
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** Watches a drag without taking it: the lens reads the finger and what's under it still gets its touches. */
suspend fun PointerInputScope.inspectDragGestures(
    onDragStart: (PointerInputChange) -> Unit = {}, onDragEnd: () -> Unit = {}, onDragCancel: () -> Unit = {},
    onDrag: (PointerInputChange, Offset) -> Unit,
) = awaitEachGesture {
    val first = awaitFirstDown(false, PointerEventPass.Initial)
    onDragStart(awaitFirstDown(false))
    if (follow(first.id) { onDrag(it, it.positionChange()) }) onDragEnd() else onDragCancel()
}

private suspend inline fun AwaitPointerEventScope.follow(id: PointerId, onMove: (PointerInputChange) -> Unit): Boolean {
    var finger = id
    if (currentEvent.changes.fastFirstOrNull { it.id == finger }?.pressed != true) return false
    while (true) {
        val ev = awaitPointerEvent()
        val c = ev.changes.fastFirstOrNull { it.id == finger } ?: return false
        if (c.changedToUpIgnoreConsumed()) {
            if (c.isConsumed) return false // the system took the touch away, for a swipe home or back
            finger = (ev.changes.fastFirstOrNull { it.pressed } ?: return true).id
        }
        else if (c.previousPosition != c.position) { if (c.isConsumed) return false; onMove(c) }
    }
}

/** The lens' physics: a value on a firm spring, pressure, a scale per axis, and speed, to squash it when thrown. [stays]: drifting across doesn't call it off. [upright]: it goes up and down. */
class LensDrag(
    private val scope: CoroutineScope, first: Float, private val range: ClosedFloatingPointRange<Float>, private val pressedScale: Float,
    private val onRelease: LensDrag.() -> Unit, private val onStart: LensDrag.(Offset) -> Unit = {}, private val pressedScaleX: Float = pressedScale,
    private val onCancel: (LensDrag.() -> Unit)? = null, private val stays: Boolean = onCancel == null, private val upright: Boolean = false, private val onMove: LensDrag.(Offset) -> Unit,
) {
    private val threshold = (range.endInclusive - range.start) * 0.001f
    private val valueA = Animatable(first, threshold)
    private val speedA = Animatable(0f, 5f)
    private val pressA = Animatable(0f, 0.001f)
    private val scaleXA = Animatable(1f, 0.001f)
    private val scaleYA = Animatable(1f, 0.001f)
    private val turn = MutatorMutex()
    private val track = VelocityTracker()
    private var lowering: Job? = null

    val value get() = valueA.value
    /** Where it's going. Set at once: the animation starts a little later, and a quick tap can be over by then. */
    var target = first
        private set
    private var held = false
    val fraction get() = (value - range.start) / (range.endInclusive - range.start)
    val pressure get() = pressA.value
    private val along get() = 1f / (1f - (speedA.value / 10f * 0.75f).coerceIn(-0.2f, 0.2f))
    private val across get() = 1f - (speedA.value / 10f * 0.25f).coerceIn(-0.2f, 0.2f)
    val scaleX get() = scaleXA.value * if (upright) across else along
    val scaleY get() = scaleYA.value * if (upright) along else across

    // The touch is the control's: a row that can be tapped as well doesn't answer to it too.
    val gestures = Modifier.pointerInput(this) { awaitEachGesture { awaitFirstDown(requireUnconsumed = false).consume() } }.pointerInput(this) {
        awaitEachGesture {
            val first = awaitFirstDown(false, PointerEventPass.Initial)
            onStart(awaitFirstDown(false).position)
            held = true
            press()
            var went = Offset.Zero
            val lifted = try { follow(first.id) { c ->
                went += c.positionChange()
                val (on, off) = if (upright) abs(went.y) to abs(went.x) else abs(went.x) to abs(went.y)
                // Its own way it's taken, so that it doesn't drag the sheet it's on as well. Across it's left to the page, to scroll.
                if (stays || on >= off) c.consume() else if (off > viewConfiguration.touchSlop) { onCancel?.invoke(this@LensDrag); release(); return@awaitEachGesture }
                onMove(c.positionChangeIgnoreConsumed())
            } } finally { held = false }
            if (lifted || onCancel == null) onRelease() else onCancel()
            release()
        }
    }

    fun press() {
        lowering?.cancel()
        track.resetTracking()
        scope.launch {
            launch { pressA.animateTo(1f, spring(1f, 1000f, 0.001f)) }
            launch { scaleXA.animateTo(pressedScaleX, spring(0.6f, 250f, 0.001f)) }
            launch { scaleYA.animateTo(pressedScale, spring(0.7f, 250f, 0.001f)) }
        }
    }

    fun release() = lower(showPress = false)

    internal fun releaseWhenSeen() = lower(showPress = true)

    private fun lower(showPress: Boolean) {
        lowering?.cancel()
        lowering = scope.launch {
            awaitFrame()
            if (showPress) withTimeoutOrNull(120) { snapshotFlow { pressure }.first { it >= 0.6f } }
            // Bounded: should another animation cut this one short, the lens doesn't stay up for ever.
            withTimeoutOrNull(1200) { snapshotFlow { valueA.value }.first { abs(it - target) < (range.endInclusive - range.start) * 0.025f } }
            launch { pressA.animateTo(0f, spring(1f, 1000f, 0.001f)) }
            launch { scaleXA.animateTo(1f, spring(0.6f, 250f, 0.001f)) }
            launch { scaleYA.animateTo(1f, spring(0.7f, 250f, 0.001f)) }
        }
    }

    fun follow(v: Float) {
        val to = v.coerceIn(range)
        target = to
        scope.launch {
            valueA.animateTo(to, spring(1f, 1000f, threshold)) {
                track.addPosition(System.currentTimeMillis(), Offset(value, 0f))
                val speed = track.calculateVelocity().x / (range.endInclusive - range.start)
                scope.launch { speedA.animateTo(speed, spring(0.5f, 300f, 0.01f)) }
            }
        }
    }

    /** To the choice [i], made elsewhere or a moment ago: a finger that's already on another isn't sent back to it. */
    fun settle(i: Int) { if (!held && target.roundToInt() != i) travel(i.toFloat()) }

    fun travel(v: Float) {
        val to = v.coerceIn(range)
        target = to
        scope.launch {
            turn.mutate {
                press()
                launch { valueA.animateTo(to, spring(1f, 700f, threshold)) }
                launch { speedA.animateTo(0f, spring(0.5f, 300f, 0.01f)) }
                release()
            }
        }
    }
}

internal fun sliderTouchFraction(x: Float, width: Int, rtl: Boolean): Float {
    if (width <= 0) return 0f
    val at = (x / width).coerceIn(0f, 1f)
    return if (rtl) 1f - at else at
}

/** Preview on down, then let the first axis to pass touch slop take the drag. */
internal fun LensDrag.scrub(
    rtl: Boolean, preview: (Float?) -> Unit, move: (Float) -> Unit, commit: (Float) -> Unit,
) = Modifier.pointerInput(this, rtl) {
    awaitEachGesture {
        val down = awaitFirstDown()
        if (size.width == 0) return@awaitEachGesture
        down.consume()
        press()
        var committed = false
        try {
            preview(sliderTouchFraction(down.position.x, size.width, rtl))
            var horizontal = false
            while (true) {
                val change = awaitPointerEvent().changes.fastFirstOrNull { it.id == down.id } ?: break
                if (change.isConsumed) break
                if (!horizontal) {
                    val d = change.position - down.position
                    if (abs(d.y) > viewConfiguration.touchSlop && abs(d.y) > abs(d.x)) break
                    horizontal = abs(d.x) > viewConfiguration.touchSlop
                }
                val at = sliderTouchFraction(change.position.x, size.width, rtl)
                if (change.changedToUpIgnoreConsumed()) {
                    change.consume()
                    preview(at)
                    committed = true
                    commit(at)
                    break
                }
                preview(at)
                if (horizontal) {
                    change.consume()
                    move(at)
                } else if (awaitPointerEvent(PointerEventPass.Final).changes.fastFirstOrNull { it.id == down.id }?.isConsumed == true) {
                    break
                }
            }
        } finally {
            preview(null)
            if (committed) releaseWhenSeen() else release()
        }
    }
}

/** The lens itself: solid at rest, clear glass with dispersion while held. */
@Composable
fun Modifier.lensOf(behind: Backdrop, a: LensDrag, rest: Color, thickness: Dp = 7.dp, strength: Dp = 13.dp): Modifier = drawBackdrop(
    backdrop = behind, shape = { Capsule },
    effects = { lens(thickness.toPx() * a.pressure, strength.toPx() * a.pressure, chromaticAberration = true) },
    highlight = { Highlight.Default.copy(alpha = a.pressure) },
    shadow = { Shadow(radius = mix(6f, 18f, a.pressure).dp, color = Color.Black.copy(0.14f)) },
    innerShadow = { InnerShadow(radius = 7.dp * a.pressure, alpha = a.pressure) },
    layerBlock = { scaleX = a.scaleX; scaleY = a.scaleY },
    onDrawSurface = { drawRect(rest, alpha = (1f - a.pressure).coerceIn(0f, 1f)) },
)

/** [onChange] null: it only shows the state, and what it's in takes the touch. */
@Composable
fun GlassSwitch(on: Boolean, onChange: ((Boolean) -> Unit)?, modifier: Modifier = Modifier, enabled: Boolean = true, label: String? = null) {
    val p = LocalPalette.current
    val scope = rememberCoroutineScope()
    val px = with(LocalDensity.current) { 22.dp.toPx() }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val change by rememberUpdatedState(onChange)
    val state by rememberUpdatedState(on)
    val a = remember {
        var across = 0f
        LensDrag(
            scope, if (on) 1f else 0f, 0f..1f, 1.45f, onStart = { across = 0f },
            // A tap flips it, a drag decides by where it's let go, and leaving up or down calls it off.
            onRelease = { val now = if (abs(across) >= 6f) target > 0.5f else !state; travel(if (now) 1f else 0f); if (now != state) change?.invoke(now) },
            onCancel = { travel(if (state) 1f else 0f) },
            onMove = { d -> val x = if (rtl) -d.x else d.x; across += x; if (abs(across) >= 6f) follow(target + x / px) },
        )
    }
    LaunchedEffect(on) { if ((a.target > 0.5f) != on) a.travel(if (on) 1f else 0f) }
    val track = rememberLayerBackdrop()
    val sign = if (rtl) -1 else 1
    Box(
        modifier.alpha(if (enabled) 1f else .4f).size(64.dp, 28.dp).semantics { if (label != null) contentDescription = label }.then(
            // The finger is for the lens, which takes it first: this is for a keyboard and a screen reader.
            if (onChange != null) Modifier.toggleable(on, null, FocusMark, enabled, Role.Switch, onChange).then(if (enabled) a.gestures else Modifier)
            else Modifier.semantics { role = Role.Switch; toggleableState = ToggleableState(on) },
        ), Alignment.CenterStart,
    ) {
        Box(Modifier.layerBackdrop(track).fillMaxSize().clip(Capsule).drawBehind { drawRect(p.fill); drawRect(p.accent, alpha = a.fraction.coerceIn(0f, 1f)) })
        Box(Modifier.padding(horizontal = 2.dp).graphicsLayer { translationX = sign * a.fraction * 20.dp.toPx() }.lensOf(rememberCombinedBackdrop(behindControls(), track), a, Color.White).size(40.dp, 24.dp))
    }
}

/** For what is dragged sideways: a keyboard's arrows [move] it a step on (1) or back (-1), and let go they're [done]. */
@Composable
fun Modifier.arrows(move: (Int) -> Unit, done: () -> Unit = {}): Modifier {
    val source = remember { MutableInteractionSource() }
    val on = if (LocalLayoutDirection.current == LayoutDirection.Rtl) Key.DirectionLeft else Key.DirectionRight
    return onKeyEvent {
        if (it.key != Key.DirectionLeft && it.key != Key.DirectionRight) return@onKeyEvent false
        if (it.type == KeyEventType.KeyDown) move(if (it.key == on) 1 else -1) else done()
        true
    }.indication(source, FocusMark).focusable(interactionSource = source)
}

/** [steps] as in Material: the stops between both ends, 0 for none. */
@Composable
fun GlassSlider(
    value: Float, onChange: (Float) -> Unit, modifier: Modifier = Modifier, range: ClosedFloatingPointRange<Float> = 0f..1f, steps: Int = 0,
    onDone: (() -> Unit)? = null, color: Color = LocalPalette.current.accent, label: String? = null,
) {
    val p = LocalPalette.current
    val scope = rememberCoroutineScope()
    val track = rememberLayerBackdrop()
    val change by rememberUpdatedState(onChange)
    val done by rememberUpdatedState(onDone)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val length = range.endInclusive - range.start
    fun snapped(f: Float) = if (steps == 0) f else (f * (steps + 1)).roundToInt() / (steps + 1f)
    fun out(f: Float) = range.start + snapped(f.coerceIn(0f, 1f)) * length
    val at = ((value - range.start) / length).coerceIn(0f, 1f)
    BoxWithConstraints(
        modifier.fillMaxWidth().height(36.dp).semantics {
            if (label != null) contentDescription = label
            progressBarRangeInfo = ProgressBarRangeInfo(value, range, steps)
            setProgress { change(it.coerceIn(range)); done?.invoke(); true }
        }.arrows({ change((value + it * length / if (steps > 0) steps + 1 else 100).coerceIn(range)) }) { done?.invoke() }, Alignment.CenterStart,
    ) {
        val room by rememberUpdatedState(constraints.maxWidth - with(LocalDensity.current) { 40.dp.toPx() })
        val a = remember {
            // Where the finger is; the thumb goes to the nearest stop.
            var free = at
            LensDrag(
                scope, at, 0f..1f, 1.45f, onStart = { free = target }, onRelease = { done?.invoke() }, onCancel = { done?.invoke() },
                onMove = { d -> free = (free + (if (rtl) -d.x else d.x) / room).coerceIn(0f, 1f); follow(snapped(free)); change(out(free)) },
            )
        }
        LaunchedEffect(at) { if (abs(a.target - at) > 0.001f) a.follow(at) }
        Box(Modifier.layerBackdrop(track).fillMaxWidth().height(36.dp), Alignment.CenterStart) {
            Box(Modifier.padding(horizontal = 4.dp).fillMaxWidth().height(6.dp).clip(Capsule).drawBehind {
                drawRect(p.fill)
                val w = (a.fraction * room + 16.dp.toPx()).coerceAtMost(size.width)
                drawRect(color, Offset(if (rtl) size.width - w else 0f, 0f), size.copy(width = w))
            })
        }
        Box(Modifier.graphicsLayer { translationX = (if (rtl) -1 else 1) * a.fraction * room }.then(a.gestures).lensOf(rememberCombinedBackdrop(behindControls(), track), a, Color.White).size(40.dp, 24.dp))
    }
}

@Composable
fun Segments(options: List<String>, picked: Int, modifier: Modifier = Modifier, enabled: Boolean = true, onPick: (Int) -> Unit) {
    val p = LocalPalette.current
    val scope = rememberCoroutineScope()
    val track = rememberLayerBackdrop()
    val pick by rememberUpdatedState(onPick)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val sign = if (rtl) -1 else 1
    BoxWithConstraints(modifier.alpha(if (enabled) 1f else .5f).fillMaxWidth().heightIn(min = 38.dp).height(38.dp * LocalDensity.current.fontScale.coerceIn(1f, 1.5f)), Alignment.CenterStart) {
        val width by rememberUpdatedState((constraints.maxWidth - with(LocalDensity.current) { 6.dp.toPx() }) / options.size)
        val a = remember(options.size) {
            val settle: LensDrag.() -> Unit = { target.roundToInt().let { travel(it.toFloat()); pick(it) } }
            LensDrag(
                scope, picked.toFloat(), 0f..(options.size - 1f), 1.37f, pressedScaleX = 1.1f, onRelease = settle, onCancel = settle,
                onMove = { d -> follow(target + sign * d.x / width) },
            )
        }
        LaunchedEffect(picked) { a.settle(picked) }
        Box(Modifier.layerBackdrop(track).fillMaxSize()) {
            Box(Modifier.fillMaxSize().background(p.fill, Capsule))
            // At rest the pill is under the text; held, it rises and refracts it.
            Box(
                Modifier.padding(3.dp).graphicsLayer { translationX = sign * a.value * width; alpha = 1f - a.pressure }
                    .background(if (p.dark) Color.White.copy(0.20f) else Color.White.copy(0.90f), Capsule).fillMaxHeight().fillMaxWidth(1f / options.size),
            )
            Row(Modifier.fillMaxSize().padding(3.dp)) {
                options.forEachIndexed { i, o ->
                    Box(Modifier.weight(1f).fillMaxHeight().tap(role = Role.RadioButton, enabled = enabled) { onPick(i) }.semantics { selected = i == picked }, Alignment.Center) {
                        Text(o, style = glassText(14f, 600), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 4.dp))
                    }
                }
            }
        }
        if (enabled) Box(
            Modifier.padding(3.dp).graphicsLayer { translationX = sign * a.value * width; alpha = ramp(0f, 0.12f, a.pressure) }.then(a.gestures)
                .lensOf(rememberCombinedBackdrop(behindControls(), track), a, Color.Transparent).fillMaxHeight().fillMaxWidth(1f / options.size),
        )
    }
}
