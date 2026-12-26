// Press's glow and deformation come from Backdrop's catalogue (InteractiveHighlight, LiquidButton; © Kyant, Apache-2.0),
// https://github.com/Kyant0/AndroidLiquidGlass
@file:SuppressLint("NewApi") // Only drawn where isGlass, which asks for the Android these need.

package xyz.yuuki.navidroid.ui.glass

import android.annotation.SuppressLint
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequesterModifierNode
import androidx.compose.ui.focus.requestFocus
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.BackdropEffectScope
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.rememberCanvasBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.drawPlainBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.effect
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow
import kotlin.math.tanh
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

val Capsule = RoundedCornerShape(percent = 50)

/**
 * What a control refracts: the glass of the panel it's on, or null on a page, where it's just the page's colour.
 * A glass must never read a layer it is part of, so nobody provides the page itself here.
 */
val LocalBehind = staticCompositionLocalOf<Backdrop?> { null }

@Composable
fun behindControls(): Backdrop {
    val bg = LocalPalette.current.bg
    return LocalBehind.current ?: rememberCanvasBackdrop { drawRect(bg) }
}

// ---- the material -----------------------------------------------------------------------------

fun BackdropEffectScope.glassMaterial(tint: Float, dark: Boolean) {
    colorControls(brightness = if (dark) -0.02f else 0.01f, saturation = 1.3f)
    blur(mix(2.5f, 15f, tint).dp.toPx())
}

/** Dark glass lightens black (to about #202020) and dims what's bright, which is why its tint is grey and not black. */
fun glassColor(p: Palette, tint: Float) =
    if (p.dark) mix(0.31f, 0.15f, tint).let { Color(it, it, it * 1.03f, mix(0.36f, 0.84f, tint)) }
    else Color.White.copy(alpha = mix(0.30f, 0.86f, tint))

/** The colour of a panel with text on it: a sheet, a menu, a dialog. */
@Composable
fun panelColor() = glassColor(LocalPalette.current, (glassTint + 0.24f).coerceAtMost(1f))

/** The tint of the mini player where it isn't one of the dock's drops: enough to be read over any cover. */
val miniTint get() = maxOf(glassTint, 0.7f)

/** A pane of glass: refracts what's [behind], shines along its rim and stretches under [press]. */
@Composable
fun Modifier.glass(
    behind: Backdrop, shape: CornerBasedShape = Capsule, press: Press? = null, tone: Color? = null, lens: Dp = 16.dp, exportTo: LayerBackdrop? = null, tint: Float = glassTint,
): Modifier {
    val p = LocalPalette.current
    return drawBackdrop(
        backdrop = behind, shape = { shape },
        effects = { glassMaterial(tint, p.dark); lens(lens.toPx(), (lens * 1.5f).toPx(), chromaticAberration = true) },
        highlight = { Highlight.Default.copy(width = 0.7.dp) },
        shadow = { Shadow(radius = 20.dp, color = Color.Black.copy(if (p.dark) 0.28f else 0.12f)) },
        exportedBackdrop = exportTo,
        layerBlock = press?.let { q -> { with(q) { deform() } } },
        onDrawSurface = { drawRect(tone ?: glassColor(p, tint)) },
    ).let { if (press != null) it.then(press.glow).then(press.gestures) else it }
}

// ---- pressing ---------------------------------------------------------------------------------

private const val GLOW = """
uniform float2 centre; uniform float radius; layout(color) uniform half4 tone;
half4 main(float2 p) { return half4(tone.rgb * tone.a, tone.a) * smoothstep(radius, radius * 0.15, distance(p, centre)); }"""

/** How a glass answers a finger: it swells, leans towards it and lights up underneath. */
class Press(private val scope: CoroutineScope) {
    private val pressed = Animatable(0f, 0.001f)
    private val shader by lazy { RuntimeShader(GLOW) }
    private var release: Job? = null
    internal var finger by mutableStateOf(Offset.Zero)
        private set
    val progress: Float get() = pressed.value.coerceIn(0f, 1f)
    internal var dark = true

    // The finger is relative to the centre. A long capsule has no more room to grow at its ends than a button does.
    internal fun lean(px: Float) = Offset(tanh(finger.x / (30f * px)), tanh(finger.y / (30f * px))) * (4f * px * progress)
    internal fun growth(length: Float, px: Float) = minOf(length * 0.12f, 9f * px) * progress

    fun GraphicsLayerScope.deform(bounds: Size = size) {
        val o = lean(density)
        translationX = o.x; translationY = o.y
        scaleX = 1f + growth(bounds.width, density) / bounds.width.coerceAtLeast(1f)
        scaleY = 1f + growth(bounds.height, density) / bounds.height.coerceAtLeast(1f)
    }

    /** Light under the finger. On white, a slight shade inside a bright rim. */
    val glow = Modifier.drawWithContent {
        val v = progress
        if (v > 0f) {
            val ink = if (dark) Color.White else Color(0xFF27354B)
            val how = if (dark) BlendMode.Plus else BlendMode.SrcOver
            drawRect(ink.copy(0.055f * v), blendMode = how)
            val at = center + finger
            shader.setFloatUniform("centre", at.x.coerceIn(0f, size.width), at.y.coerceIn(0f, size.height))
            shader.setFloatUniform("radius", size.minDimension * 1.35f)
            shader.setColorUniform("tone", ink.copy((if (dark) 0.16f else 0.09f) * v).toArgb())
            drawRect(ShaderBrush(shader), blendMode = how)
            drawRoundRect(Color.White, cornerRadius = CornerRadius(size.minDimension / 2), alpha = (if (dark) 0.32f else 0.95f) * v, style = Stroke(3.dp.toPx()))
        }
        drawContent()
    }

    fun surface(fill: Color) = Modifier.graphicsLayer { deform() }.clip(Capsule).background(fill).then(glow)

    val gestures = Modifier.pointerInput(this) {
        // A tap is over before anything has moved: it's seen all the same.
        fun up() {
            release = scope.launch {
                withTimeoutOrNull(160) { snapshotFlow { pressed.value }.first { it > 0.7f } }
                pressed.animateTo(0f, spring(0.7f, 300f, 0.001f))
            }
        }
        fun point(p: Offset) { finger = p - Offset(size.width / 2f, size.height / 2f) }
        // A text field takes the drag to place its cursor. Keep watching it without consuming it.
        awaitEachGesture {
            val down = awaitFirstDown(false, PointerEventPass.Initial)
            release?.cancel()
            // The search box itself moves when it gets focus. Only a moving finger leaves the control.
            var at = down.position
            val bounds = size
            point(at)
            scope.launch { pressed.animateTo(1f, spring(0.7f, 500f, 0.001f)) }
            try {
                while (true) {
                    val c = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: break
                    at += c.position - c.previousPosition
                    if (!c.pressed || at.x !in 0f..bounds.width.toFloat() || at.y !in 0f..bounds.height.toFloat()) break
                    point(at)
                }
            } finally { up() }
        }
    }
}

@Composable
fun rememberPress(): Press {
    val s = rememberCoroutineScope()
    val dark = LocalPalette.current.dark
    return remember(s) { Press(s) }.also { SideEffect { it.dark = dark } }
}

/** The same response on a flat capsule as on a pane of glass. */
@Composable
internal fun Modifier.held(fill: Color = Color.Transparent, enabled: Boolean = true): Modifier {
    if (!enabled) return clip(Capsule).background(fill)
    val q = rememberPress()
    return then(q.surface(fill)).then(q.gestures)
}

/** Goes back to what a keyboard was last on. */
internal var lastFocus: (() -> Unit)? = null

private enum class Held { Nothing, Grey, Disc }

/** What's [held] is marked so, and what a keyboard is on, with a grey. */
private class Mark(private val held: Held) : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = object : Modifier.Node(), DrawModifierNode, CompositionLocalConsumerModifierNode, FocusRequesterModifierNode {
        private val a = Animatable(0f)
        private var focused by mutableStateOf(false)
        private val back = { if (isAttached && currentValueOf(LocalFront)) requestFocus() }
        override fun onDetach() { if (lastFocus === back) lastFocus = null }
        override fun onAttach() {
            var press: Job? = null
            var release: Job? = null
            coroutineScope.launch {
                interactionSource.interactions.collect { i ->
                    if (i is FocusInteraction) { focused = i is FocusInteraction.Focus; if (focused) lastFocus = back }
                    else if (held == Held.Nothing) return@collect
                    else if (i is PressInteraction.Press) { release?.cancel(); press = launch { a.animateTo(1f, spring(1f, 1500f)) } }
                    // A tap is over before anything has moved: it's seen all the same.
                    else if (i is PressInteraction.Release || i is PressInteraction.Cancel) { val up = press; release = launch { up?.join(); a.animateTo(0f, spring(1f, 300f)) } }
                }
            }
        }

        override fun ContentDrawScope.draw() {
            val v = a.value.coerceIn(0f, 1f)
            if (held == Held.Disc) {
                if (v > 0f) {
                    val r = minOf(size.minDimension / 2, 22.dp.toPx()) * (0.8f + 0.2f * v)
                    drawCircle(currentValueOf(LocalPalette).text, r, alpha = 0.11f * v)
                    drawCircle(Color.White, r, alpha = 0.36f * v, style = Stroke(1.dp.toPx()))
                }
                scale(1f - 0.10f * v) { this@draw.drawContent() }
            } else {
                if (v > 0f) drawRect(currentValueOf(LocalPalette).text, alpha = 0.10f * v)
                drawContent()
            }
            if (focused) drawRoundRect(currentValueOf(LocalPalette).text, alpha = 0.22f, cornerRadius = CornerRadius(minOf(12.dp.toPx(), size.minDimension / 2)))
        }
    }
    override fun hashCode() = held.hashCode()
    override fun equals(other: Any?) = other is Mark && other.held == held
}

/** What a plain `clickable` shows in this style instead of Material's ripple: iOS' grey while held. */
val Dim: IndicationNodeFactory = Mark(Held.Grey)

/** For what answers a finger in its own way: only a keyboard's focus is marked. */
val FocusMark: IndicationNodeFactory = Mark(Held.Nothing)

/** For an icon with nothing around it: it gives a little, on a soft disc. */
val HeldDisc: IndicationNodeFactory = Mark(Held.Disc)

/** The short vibration of a click, for as long as Haptics is on. */
@Composable
fun rememberTick(): () -> Unit {
    val h = LocalHapticFeedback.current
    return remember(h) { { if (haptics.value) h.performHapticFeedback(HapticFeedbackType.ContextClick) } }
}

/** A click with iOS' touch feedback, and no [mark] while held unless given one: most of what uses this is in a [Press]. */
@Composable
fun Modifier.tap(label: String? = null, role: Role = Role.Button, enabled: Boolean = true, mark: IndicationNodeFactory = FocusMark, onClick: () -> Unit): Modifier {
    val tick = rememberTick()
    return clickable(interactionSource = null, indication = mark, enabled = enabled, role = role) {
        tick()
        onClick()
    }.let { if (label != null) it.semantics { contentDescription = label } else it }
}

@Composable
fun Glyph(i: ImageVector, size: Dp, color: Color = LocalPalette.current.text, modifier: Modifier = Modifier) =
    Image(i, null, modifier.size(size), colorFilter = ColorFilter.tint(color))

@Composable
fun GlassButton(
    i: ImageVector, label: String, behind: Backdrop, modifier: Modifier = Modifier, side: Dp = 44.dp, glyph: Dp = 20.dp, color: Color = LocalPalette.current.text, tone: Color? = null, onClick: () -> Unit,
) {
    val q = rememberPress()
    Box(modifier.glass(behind, Capsule, q, tone, lens = 12.dp).tap(label, onClick = onClick).size(side), Alignment.Center) { Glyph(i, glyph, color) }
}

// ---- drops: several panes in one pass, which melt together as they come close -----------------

/**
 * The content comes in already blurred. For each pixel: the distance to the SMOOTH union of up to four rounded
 * rectangles; near the edge the sample bends inwards along the gradient (the lens), each channel a little
 * differently (dispersion); then tint, rim and shadow on top.
 */
private const val DROPS = """
uniform shader content;
uniform float4 box[4];
uniform float radius[4];
uniform float merge;
uniform float margin;
uniform float thickness;
uniform float strength;
uniform float px;
uniform float shade;
uniform float rim;
layout(color) uniform half4 tint;
uniform float4 lit;
uniform float2 finger;
uniform float light;
uniform float dark;

float boxSd(float2 p, float4 b, float r) {
    float2 q = abs(p - b.xy) - b.zw + r;
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
}
float field(float2 p) {
    float d = 1e5;
    for (int i = 0; i < 4; i++) {
        if (box[i].z > 0.5) {
            float e = boxSd(p, box[i], radius[i]);
            float h = max(merge - abs(d - e), 0.0) / max(merge, 0.001);
            d = min(d, e) - h * h * merge * 0.25;
        }
    }
    return d;
}
half4 main(float2 c) {
    float2 p = c - margin;
    float d = field(p);
    float R = 26.0 * px;
    if (d > R) return half4(0.0);
    float s = 1.0 - clamp((field(p - float2(0.0, 5.0 * px)) + 9.0 * px) / (R + 4.0 * px), 0.0, 1.0);
    half4 outside = half4(0.0, 0.0, 0.0, s * s * s * shade);
    if (d > 1.0) return outside;

    float2 g = float2(field(p + float2(1.0, 0.0)) - field(p - float2(1.0, 0.0)), field(p + float2(0.0, 1.0)) - field(p - float2(0.0, 1.0)));
    g /= max(length(g), 0.0001);
    float x = clamp(1.0 + d / thickness, 0.0, 1.0);
    float bend = (1.0 - sqrt(1.0 - x * x)) * strength;
    float2 o = -g * bend;
    half4 k;
    k.r = content.eval(c + o * 1.12).r;
    k.g = content.eval(c + o).g;
    k.b = content.eval(c + o * 0.88).b;
    k.a = 1.0;
    k.rgb = mix(k.rgb, tint.rgb, tint.a);
    float shine = 0.0;
    if (light > 0.0 && lit.z > 0.0 && boxSd(p, lit, min(lit.z, lit.w)) < 1.0) {
        float glow = smoothstep(75.0 * px, 6.0 * px, distance(p, finger));
        k.rgb += light * (dark > 0.5 ? half3(0.05 + 0.15 * glow) : -half3(0.85, 0.79, 0.70) * (0.055 + 0.09 * glow));
        shine = light * smoothstep(2.0 * px, 0.0, abs(d)) * 0.4;
    }

    // Whatever is behind, what's written on it can be read: dark glass never gets lighter than this, nor light glass darker.
    half l = dot(k.rgb, half3(0.299, 0.587, 0.114));
    k.rgb = dark > 0.5 ? k.rgb * min(1.0, 0.40 / max(l, 0.001)) : 1.0 - (1.0 - k.rgb) * min(1.0, 0.20 / max(1.0 - l, 0.001));

    // iOS 27's rim: a bright line above and below that fades inwards, and a dark edge on the sides.
    float line = smoothstep(0.75 * px, 0.0, abs(d + 0.5 * px)) + 0.34 * exp(d / (1.7 * px));
    float upright = pow(abs(g.y), 1.8);
    k.rgb += shine + rim * line * upright * (g.y < 0.0 ? 1.0 : 0.72);
    k.rgb *= 1.0 - 0.34 * smoothstep(1.3 * px, 0.0, abs(d + 0.5 * px)) * pow(abs(g.x), 2.5);
    if (lit.z == 0.0) k.rgb += light * (0.05 + 0.20 * smoothstep(90.0 * px, 8.0 * px, distance(p, finger)));
    k.rgb = clamp(k.rgb, 0.0, 1.0);

    float a = clamp(0.5 - d, 0.0, 1.0);
    return k * a + outside * (1.0 - a);
}"""

class Drops internal constructor(density: Density) : Density by density {
    internal val boxes = FloatArray(16)
    internal val radii = FloatArray(4)
    internal val lit = FloatArray(4)
    internal var n = 0

    /** How far apart, in pixels, two drops start pulling at each other. */
    var merge = 0f
    var finger = Offset.Zero
    var light = 0f
    fun drop(x: Float, y: Float, width: Float, height: Float, radius: Float = Float.POSITIVE_INFINITY, press: Press? = null) {
        if (width <= 1f || height <= 1f || n == 4) return
        val centre = Offset(x + width / 2, y + height / 2) + (press?.lean(density) ?: Offset.Zero)
        val w = (width + (press?.growth(width, density) ?: 0f)) / 2
        val h = (height + (press?.growth(height, density) ?: 0f)) / 2
        val at = n * 4
        boxes[at] = centre.x; boxes[at + 1] = centre.y; boxes[at + 2] = w; boxes[at + 3] = h
        radii[n++] = minOf(radius, w, h)
        // One light, confined to its own drop even when the mini player is right beside it.
        if (press != null && press.progress > light) {
            boxes.copyInto(lit, startIndex = at, endIndex = at + 4)
            light = press.progress
            finger = centre + press.finger
        }
    }
}

/** Draws in this rectangle the drops [shapes] places; evaluated again whenever what it reads changes. */
@Composable
fun Modifier.drops(behind: Backdrop, exportTo: LayerBackdrop? = null, shapes: Drops.(Size) -> Unit): Modifier {
    val p = LocalPalette.current
    val density = LocalDensity.current
    val drops = remember(density) { Drops(density) }
    return drawPlainBackdrop(behind, { RectangleShape }, exportedBackdrop = exportTo, effects = {
        glassMaterial(glassTint, p.dark)
        drops.n = 0; drops.boxes.fill(0f); drops.lit.fill(0f); drops.merge = 0f; drops.light = 0f
        drops.shapes(size)
        val s = obtainRuntimeShader("Drops", DROPS)
        s.setFloatUniform("box", drops.boxes)
        s.setFloatUniform("radius", drops.radii)
        s.setFloatUniform("merge", drops.merge)
        s.setFloatUniform("margin", padding)
        s.setFloatUniform("thickness", 17.dp.toPx())
        s.setFloatUniform("strength", 26.dp.toPx())
        s.setFloatUniform("px", this.density)
        s.setFloatUniform("shade", if (p.dark) 0.34f else 0.16f)
        s.setFloatUniform("rim", if (p.dark) 0.42f else 0.70f)
        s.setColorUniform("tint", glassColor(p, glassTint).toArgb())
        s.setFloatUniform("lit", drops.lit)
        s.setFloatUniform("finger", drops.finger.x, drops.finger.y)
        s.setFloatUniform("light", drops.light)
        s.setFloatUniform("dark", if (p.dark) 1f else 0f)
        effect(RenderEffect.createRuntimeShaderEffect(s, "content"))
    })
}

/** iOS 27's scroll edge: an even, blurred veil under the bar with a short fade and no line. */
private const val EDGE = """
uniform shader content; uniform float bar; uniform float end; uniform float a; uniform float veil; layout(color) uniform half4 tone;
half4 main(float2 p) {
    float m = (1.0 - smoothstep(bar, end, p.y)) * a;
    half3 c = mix(content.eval(p).rgb, tone.rgb, veil);
    return half4(c, 1.0) * m;
}"""

@Composable
fun Modifier.softEdge(behind: Backdrop, color: Color, bar: Dp, veil: Float = if (LocalPalette.current.dark) 0.58f else 0.73f, alpha: () -> Float = { 1f }): Modifier {
    // At zero there's nothing to see, yet it would be blurred again each time the page changes.
    val how by rememberUpdatedState(alpha)
    val shown by remember { derivedStateOf { how() > 0f } }
    return if (!shown) this else drawPlainBackdrop(behind, { RectangleShape }, effects = {
        blur(11.dp.toPx())
        val s = obtainRuntimeShader("Edge", EDGE)
        s.setFloatUniform("bar", bar.toPx()); s.setFloatUniform("end", size.height); s.setFloatUniform("a", how()); s.setFloatUniform("veil", veil)
        s.setColorUniform("tone", color.toArgb())
        effect(RenderEffect.createRuntimeShaderEffect(s, "content"))
    })
}
