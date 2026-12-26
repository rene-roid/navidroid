package xyz.yuuki.navidroid.ui.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import xyz.yuuki.navidroid.ui.LibraryScreen
import xyz.yuuki.navidroid.ui.LocalNav
import xyz.yuuki.navidroid.ui.Route
import xyz.yuuki.navidroid.ui.isTablet

/** On wide screens the tabs stand in a pane of glass at the side: icons on a phone, names too on a tablet, and in landscape the library under them. */
@Composable
internal fun Sidebar(tab: Int, behind: Backdrop, column: Boolean, modifier: Modifier, onPick: (Int) -> Unit) {
    val nav = LocalNav.current
    val here = nav.stack.last()
    val pane = rememberLayerBackdrop()
    Column(modifier.glass(behind, RoundedCornerShape(28.dp), exportTo = pane, tint = panelTint, tone = panelColor()).pointerInput(Unit) {}.padding(8.dp), Arrangement.spacedBy(4.dp), Alignment.CenterHorizontally) {
        CompositionLocalProvider(LocalBehind provides pane) {
            TABS.forEachIndexed { i, t ->
                // The library is right below, playlists included.
                if (!column || t.route != Route.Library && t.route != Route.Playlists) SideItem(t.name, t.icon, i == tab, column) { onPick(i) }
            }
            if (column) Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(20.dp))) { CompositionLocalProvider(LocalEdges provides Edges(bottom = 8.dp)) { LibraryScreen(column = true) } }
            else Spacer(Modifier.weight(1f))
            if (column) Row(Modifier.fillMaxWidth()) {
                Box(Modifier.weight(1f)) { SideItem("Downloads", GlassIcons.Download, here == Route.Downloads, true) { if (here != Route.Downloads) nav.go(Route.Downloads) } }
                Box(Modifier.weight(1f)) { SideItem("Settings", GlassIcons.Settings, here == Route.Settings, true) { if (here != Route.Settings) nav.go(Route.Settings) } }
            } else {
                SideItem("Downloads", GlassIcons.Download, here == Route.Downloads, false) { if (here != Route.Downloads) nav.go(Route.Downloads) }
                SideItem("Settings", GlassIcons.Settings, here == Route.Settings, false) { if (here != Route.Settings) nav.go(Route.Settings) }
            }
        }
    }
}

@Composable
private fun SideItem(name: String, icon: ImageVector, on: Boolean, row: Boolean, onClick: () -> Unit) {
    val p = LocalPalette.current
    val color = if (on) p.accent else p.text
    val base = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(if (on) p.fill else Color.Transparent).selectable(on, role = Role.Tab, onClick = onClick)
    when {
        row -> Row(base.heightIn(min = 46.dp).padding(horizontal = 12.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            Glyph(icon, 22.dp, color)
            Text(name, style = glassText(15.5f, 600, color), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        isTablet() -> Column(base.padding(vertical = 9.dp), Arrangement.spacedBy(3.dp), Alignment.CenterHorizontally) {
            Glyph(icon, 24.dp, color)
            Text(name, style = glassText(11f, 600, color), maxLines = 1)
        }
        else -> Box(base.height(48.dp).semantics { contentDescription = name }, Alignment.Center) { Glyph(icon, 23.dp, color) }
    }
}
