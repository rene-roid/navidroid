package xyz.yuuki.navidroid.ui.glass

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import xyz.yuuki.navidroid.ui.Route
import xyz.yuuki.navidroid.ui.encode
import xyz.yuuki.navidroid.ui.isTablet
import xyz.yuuki.navidroid.ui.isWide

/** Whether Settings fits as its list beside what's open of it. */
@Composable
fun hasPanes(): Boolean {
    val c = LocalConfiguration.current
    val side = if (!isTablet()) 90 else if (c.screenWidthDp > c.screenHeightDp) 324 else 104
    return isWide() && c.screenWidthDp - side >= 600
}

/** Settings as on an iPad: its list, and beside it the last of [page]'s inner pages. [content] draws a route. */
@Composable
fun SettingsPanes(stack: PageStack, page: Page, content: @Composable (Route) -> Unit) {
    val edges = LocalEdges.current
    val open = page.inner.lastOrNull() ?: Route.Playback
    val list = edges.start + 300.dp
    val rest = pageWidth() - list
    Row(Modifier.fillMaxSize()) {
        Box(Modifier.width(list)) { CompositionLocalProvider(LocalEdges provides edges.copy(end = 0.dp), LocalPane provides list) { content(Route.Settings) } }
        Box(Modifier.weight(1f)) {
            key(open) {
                // Its title and buttons are its own, not the bar's.
                CompositionLocalProvider(LocalEdges provides edges.copy(start = 0.dp), LocalPane provides rest, LocalPage provides remember { Page("${page.key}/${open.encode()}", open) }) {
                    stack.holder.SaveableStateProvider("${page.key}/${open.encode()}") { content(open) }
                }
            }
        }
    }
}
