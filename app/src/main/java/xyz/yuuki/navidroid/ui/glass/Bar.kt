package xyz.yuuki.navidroid.ui.glass

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.kyant.backdrop.Backdrop

/**
 * Back, title and actions. The glass doesn't travel with the page: what's of the page on top comes in as what's of the one
 * under it leaves, by how far in the page is.
 */
@Composable
internal fun BoxScope.TopBar(stack: PageStack, behind: Backdrop, edges: Edges) {
    val n = stack.pages.size
    val page = stack.pages.last()
    val under = stack.under
    fun GraphicsLayerScope.appear(v: Float) {
        alpha = ramp(0.05f, 0.6f, v); compositingStrategy = CompositingStrategy.ModulateAlpha
        val s = mix(0.55f, 1f, v); scaleX = s; scaleY = s
    }
    // Titles in the bar: the one on top comes in as the one under leaves.
    if (!page.ownBar) stack.pages.takeLast(2).forEach { x ->
        val rises = x === page
        val busy = if (x.key.startsWith("0:")) 128.dp else 116.dp
        Box(Modifier.align(Alignment.TopCenter).padding(top = edges.top, start = edges.start + busy, end = edges.end + busy).heightIn(min = 44.dp).graphicsLayer {
            val v = if (n < 2) 1f else if (rises) stack.shown.value else 1f - stack.shown.value
            alpha = x.under() * ramp(0.3f, 1f, v)
            translationX = (1f - v) * 70.dp.toPx() * if (rises) 1f else -1f
        }.clearAndSetSemantics {}, Alignment.Center) { Text(x.title, style = glassText(17f, 600), maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center) }
    }
    // Back is of any page that has one under it: it comes or goes between one that does and one that doesn't.
    if (page.deep || under?.deep == true) GlassButton(
        GlassIcons.Back, "Back", behind,
        Modifier.padding(start = edges.start + 16.dp, top = edges.top).graphicsLayer { appear(mix(if (under?.deep != false) 1f else 0f, if (page.deep) 1f else 0f, stack.arrived)) }
            .then(if (stack.front?.deep == true) Modifier else Modifier.inert()),
    ) { stack.leave() }
    listOfNotNull(under, page).forEach { x ->
        key(x.key) {
            val rises = x === page
            val front = x === stack.front // the one to touch: it goes above the other, where they overlap
            val v = { stack.arrived.let { if (rises) it else 1f - it } }
            val seen = remember(x) { { stack.pages.lastOrNull() === x || stack.arrived < 1f } }
            // The buttons of the page under stay made, for the first frame of the way back.
            Box(Modifier.align(Alignment.TopEnd).zIndex(if (front) 1f else 0f).padding(end = edges.end + 16.dp, top = edges.top).placedWhile { v() > 0f }.graphicsLayer { appear(v()) }.then(if (front) Modifier else Modifier.inert())) {
                CompositionLocalProvider(LocalFront provides front, LocalSeen provides seen) { x.trailing?.invoke(behind) }
            }
        }
    }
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
