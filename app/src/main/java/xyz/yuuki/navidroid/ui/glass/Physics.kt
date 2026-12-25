package xyz.yuuki.navidroid.ui.glass

import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.spring
import androidx.compose.foundation.OverscrollEffect
import androidx.compose.foundation.OverscrollFactory
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.Velocity
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sign
import kotlinx.coroutines.withContext

/** A spring with SwiftUI's numbers: [response] in seconds, [damping] 1 for no bounce. */
fun swiftSpring(response: Float = 0.5f, damping: Float = 1f, threshold: Float = 0.001f): SpringSpec<Float> =
    (2 * PI.toFloat() / response).let { spring(damping, it * it, threshold) }

fun mix(a: Float, b: Float, t: Float) = a + (b - a) * t
fun mix(a: Rect, b: Rect, t: Float) = Rect(mix(a.left, b.left, t), mix(a.top, b.top, t), mix(a.right, b.right, t), mix(a.bottom, b.bottom, t))

/** 0 before [a], 1 after [b], smooth in between. */
fun ramp(a: Float, b: Float, x: Float) = ((x - a) / (b - a)).coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }

/** UIScrollView's rubber band: the further you pull, the less it gives. */
fun rubber(x: Float, size: Float) = if (size <= 0f) 0f else sign(x) * (1f - 1f / (abs(x) * 0.55f / size + 1f)) * size
fun rubberInverse(y: Float, size: Float) = if (size <= 0f) 0f else sign(y) * size / 0.55f * (1f / (1f - (abs(y) / size).coerceAtMost(0.98f)) - 1f)

/** Coasting isn't decoration: with the system's animations off it keeps its speed instead of jumping to the end. */
object OwnPace : MotionDurationScale { override val scaleFactor get() = 1f }

/** UIScrollView's normal deceleration: speed is multiplied by 0.998 every millisecond. */
object IosFling : FlingBehavior {
    private val decay = exponentialDecay<Float>(frictionMultiplier = 0.477f, absVelocityThreshold = 12f)
    override suspend fun ScrollScope.performFling(initialVelocity: Float): Float {
        if (abs(initialVelocity) < 1f) return initialVelocity
        var left = initialVelocity
        var last = 0f
        withContext(OwnPace) {
            AnimationState(initialValue = 0f, initialVelocity = initialVelocity).animateDecay(decay) {
                val delta = value - last
                val done = scrollBy(delta)
                last = value
                left = velocity
                if (abs(delta - done) > 0.5f) cancelAnimation()
            }
        }
        return left
    }
}

/** The fling of the style in use, for lists both styles share. */
@Composable
fun styleFling(): FlingBehavior = if (isGlass) IosFling else ScrollableDefaults.flingBehavior()

/** An elastic bounce at both ends, in place of Android's stretch. */
class IosBounce : OverscrollEffect {
    private var pull by mutableStateOf(Offset.Zero) // how far the finger went past the end
    private var size = IntSize.Zero
    private var turn = 0
    val offset: Offset get() = Offset(rubber(pull.x, size.width.toFloat()), rubber(pull.y, size.height.toFloat()))

    override val isInProgress: Boolean get() = pull != Offset.Zero

    override fun applyToScroll(delta: Offset, source: NestedScrollSource, performScroll: (Offset) -> Offset): Offset {
        val finger = source == NestedScrollSource.UserInput
        if (finger) turn++
        fun release(t: Float, d: Float) = if (t == 0f || sign(t) == sign(d)) 0f else if (abs(d) >= abs(t)) -t else d
        val back = if (finger) Offset(release(pull.x, delta.x), release(pull.y, delta.y)) else Offset.Zero
        if (back != Offset.Zero) pull += back
        val rest = delta - back
        val over = rest - performScroll(rest)
        if (finger) pull += Offset(if (abs(over.x) > 0.5f) over.x else 0f, if (abs(over.y) > 0.5f) over.y else 0f)
        // A finger is told all of it moved; a fling only what did, so that it hits the end and bounces.
        return if (finger) delta else delta - over
    }

    override suspend fun applyToFling(velocity: Velocity, performFling: suspend (Velocity) -> Velocity) {
        val mine = turn
        val v = if (pull == Offset.Zero) velocity - performFling(velocity) else velocity
        if (mine != turn) return
        val vertical = abs(v.y) + abs(pull.y) >= abs(v.x) + abs(pull.x)
        val length = (if (vertical) size.height else size.width).toFloat()
        val d = offset
        // Coming back never bounces; hitting the end brings the fling's speed.
        animate(if (vertical) d.y else d.x, 0f, (if (vertical) v.y else v.x) * 0.6f, swiftSpring(0.46f, 1f, 0.5f)) { y, _ ->
            if (mine == turn) rubberInverse(y, length).let { pull = if (vertical) Offset(0f, it) else Offset(it, 0f) }
        }
        if (mine == turn) pull = Offset.Zero
    }

    override val node: DelegatableNode = object : Modifier.Node(), LayoutModifierNode {
        override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
            val p = measurable.measure(constraints)
            size = IntSize(p.width, p.height)
            return layout(p.width, p.height) { p.placeWithLayer(IntOffset.Zero) { translationX = offset.x; translationY = offset.y } }
        }
    }
}

data object IosBounceFactory : OverscrollFactory { override fun createOverscrollEffect() = IosBounce() }

fun contrast(a: Color, b: Color): Float {
    val (x, y) = a.luminance() to b.luminance()
    return (maxOf(x, y) + .05f) / (minOf(x, y) + .05f)
}

/** [c] darkened until white text can be read on it, the dim one too: a cover, a mix or a genre comes in any colour. */
fun underWhite(c: Color) = generateSequence(c) { lerp(it, Color.Black, .08f) }.first { it.luminance() <= .09f }

/** What [readable] asks for over a coloured page or the player: enough for a dark surface that the colour shows through. */
const val OVER_COLOUR = 7f

/** The user's colour, moved only as far towards black or white as it takes to be read as text on a [dark] or light page. */
fun readable(c: Color, dark: Boolean, least: Float = 3.2f): Color {
    val page = if (dark) Color.Black else Color.White
    var x = c
    repeat(20) { if (contrast(x, page) < least) x = lerp(x, if (dark) Color.White else Color.Black, .06f) }
    return x
}
