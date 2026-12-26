package xyz.yuuki.navidroid.ui.glass

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.kyant.backdrop.Backdrop

/**
 * Back, title and actions. The glass doesn't travel with the page: what's of the page on top comes in as what's of the one
 * under it leaves, by how far in the page is. The one under may be the ghost of another tab's.
 */
@Composable
internal fun BoxScope.TopBar(stack: PageStack, behind: Backdrop, edges: Edges) {
    val top = stack.pages.last()
    val under = stack.under
    val short = isShort()
    fun GraphicsLayerScope.appear(v: Float) {
        alpha = ramp(0.05f, 0.6f, v); compositingStrategy = CompositingStrategy.ModulateAlpha
        val s = mix(0.55f, 1f, v); scaleX = s; scaleY = s
    }
    listOfNotNull(under, top).forEach { x ->
        key(x.key) {
            val rises = x === top
            val front = x === stack.front // the one to touch: it goes above the other, where they overlap
            val v = { stack.arrived.let { if (rises) it else 1f - it } }
            val seen = remember(x) { { stack.pages.lastOrNull() === x || stack.arrived < 1f } }
            Layout({
                // On a short screen the page's own small title is on this line.
                Text(if (short || x.ownBar) "" else x.title, Modifier.graphicsLayer {
                    alpha = x.under() * ramp(0.3f, 1f, v())
                    if (stack.ghost == null) translationX = (1f - v()) * 70.dp.toPx() * if (rises) 1f else -1f
                }.clearAndSetSemantics {}, style = glassText(17f, 600), maxLines = 1, overflow = TextOverflow.Ellipsis)
                // The buttons of the page under stay made, for the first frame of the way back.
                Box(Modifier.placedWhile { v() > 0f }.graphicsLayer { appear(v()) }.then(if (front) Modifier else Modifier.inert())) {
                    CompositionLocalProvider(LocalFront provides front, LocalSeen provides seen) { x.trailing?.invoke(behind) }
                }
            }, Modifier.zIndex(if (front) 1f else 0f).padding(top = edges.top, start = edges.start, end = edges.end).fillMaxWidth()) { (title, actions), c ->
                val side = 16.dp.roundToPx()
                val gap = 8.dp.roundToPx()
                val end = actions.measure(Constraints())
                val before = if (x.deep) side + 44.dp.roundToPx() + gap else side
                val after = if (end.width > 0) side + end.width + gap else side
                val text = title.measure(Constraints(maxWidth = (c.maxWidth - before - after).coerceAtLeast(0)))
                val line = maxOf(44.dp.roundToPx(), text.height)
                layout(c.maxWidth, maxOf(line, end.height)) {
                    end.placeRelative(c.maxWidth - side - end.width, 0)
                    // In the middle if it fits there, as UIKit has it; or else in the room the buttons leave.
                    text.placeRelative(((c.maxWidth - text.width) / 2).coerceIn(before, (c.maxWidth - after - text.width).coerceAtLeast(before)), (line - text.height) / 2)
                }
            }
        }
    }
    // Back is of any page that has one under it: it comes or goes between one that does and one that doesn't.
    if (top.deep || under?.deep == true) GlassButton(
        GlassIcons.Back, "Back", behind,
        Modifier.zIndex(2f).padding(start = edges.start + 16.dp, top = edges.top).graphicsLayer { appear(mix(if (under?.deep != false) 1f else 0f, if (top.deep) 1f else 0f, stack.arrived)) }
            .then(if (stack.front?.deep == true) Modifier else Modifier.inert()),
    ) { stack.leave() }
}

/** Several icons in one capsule, for a page's end of the bar. */
@Composable
fun BarButtons(behind: Backdrop, content: @Composable () -> Unit) {
    val q = rememberPress()
    Row(Modifier.glass(behind, Capsule, q, lens = 12.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) { content() }
}

@Composable
fun BarButton(icon: ImageVector, label: String, color: Color = LocalPalette.current.text, onClick: () -> Unit) =
    Box(Modifier.size(42.dp, 44.dp).tap(label, mark = HeldDisc, onClick = onClick), Alignment.Center) { Glyph(icon, 20.dp, color) }
