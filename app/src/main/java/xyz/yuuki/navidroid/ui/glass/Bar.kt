package xyz.yuuki.navidroid.ui.glass

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop

/** Back, title and actions. The glass doesn't travel with the page: only what's on it changes. */
@Composable
internal fun BoxScope.TopBar(stack: PageStack, behind: Backdrop, edges: Edges) {
    val n = stack.pages.size
    val page = stack.pages.last()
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
    if (n > 1) GlassButton(
        GlassIcons.Back, "Back", behind,
        Modifier.padding(start = edges.start + 16.dp, top = edges.top).graphicsLayer { appear(if (n == 2) stack.shown.value else 1f) },
    ) { stack.leave() }
    page.trailing?.let { actions ->
        Box(Modifier.align(Alignment.TopEnd).padding(end = edges.end + 16.dp, top = edges.top).graphicsLayer { appear(if (n < 2) 1f else stack.shown.value) }) { actions(behind) }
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
