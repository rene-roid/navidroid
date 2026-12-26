package xyz.yuuki.navidroid.ui.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import xyz.yuuki.navidroid.App
import xyz.yuuki.navidroid.ui.Section
import xyz.yuuki.navidroid.ui.SwitchRow
import xyz.yuuki.navidroid.ui.ownPalette
import kotlin.math.roundToInt

// Settings' pieces in Liquid Glass: iOS' grouped cards. ui/Settings.kt has the pages, for both styles.

private val ROUND = 26.dp

/** For what is read as a column: past a phone's width it stays in the middle, its title included. [width]: how much of it at most. */
@Composable
fun SettingsColumn(width: Dp = 640.dp, content: @Composable () -> Unit) {
    val e = LocalEdges.current
    val spare = ((pageWidth() - e.start - e.end - width) / 2).coerceAtLeast(0.dp)
    CompositionLocalProvider(LocalEdges provides e.copy(start = e.start + spare, end = e.end + spare, spare = spare), content = content)
}

@Composable
fun GroupTitle(title: String, action: @Composable () -> Unit = {}) = Row(
    Modifier.fillMaxWidth().inPage().padding(start = 16.dp, top = 12.dp).heightIn(min = 40.dp), verticalAlignment = Alignment.CenterVertically,
) {
    Text(title, Modifier.weight(1f).semantics { heading() }, style = glassText(15f, 600, LocalPalette.current.text2))
    action()
}

/** A card of rows, each of which draws its own [rowRule]. [foot] says more about them, under it. */
@Composable
fun Group(title: String?, foot: String?, action: @Composable () -> Unit, content: @Composable ColumnScope.() -> Unit) = Column {
    if (title != null) GroupTitle(title, action)
    Column(Modifier.inPage().padding(top = if (title == null) 16.dp else 0.dp).fillMaxWidth().clip(RoundedCornerShape(ROUND)).background(LocalPalette.current.raised), content = content)
    if (foot != null) GroupFoot(foot)
}

@Composable
fun GroupFoot(text: String) = Text(text, Modifier.fillMaxWidth().inPage().padding(start = 16.dp, end = 16.dp, top = 8.dp), style = glassText(13f, color = LocalPalette.current.text2, leading = 1.3f))

/** Item [i] of [n] of a list drawn as one card, with a hairline from [rule] on between them. In Classic, just the row. */
@Composable
fun Slice(i: Int, n: Int, rule: Dp = 16.dp, content: @Composable () -> Unit) {
    if (!isGlass) return content()
    val top = if (i == 0) ROUND else 0.dp
    val bottom = if (i == n - 1) ROUND else 0.dp
    Column(Modifier.inPage().fillMaxWidth().clip(RoundedCornerShape(top, top, bottom, bottom)).background(LocalPalette.current.raised)) {
        if (i > 0) Rule(rule)
        content()
    }
}

/** A hairline over a row from [start] on. The first row's falls outside the card, which clips it. */
@Composable
fun Modifier.rowRule(start: Dp = 16.dp): Modifier {
    if (!isGlass) return this
    val color = LocalPalette.current.line
    return drawBehind {
        val from = start.toPx(); val thick = 0.6.dp.toPx()
        drawRect(color, Offset(if (layoutDirection == LayoutDirection.Rtl) 0f else from, -thick), size.copy(width = size.width - from, height = thick))
    }
}

/** The category that's open beside the list: a rounded fill in the accent, just inside its card. */
fun Modifier.marked(fill: Color) = drawBehind {
    val i = 4.dp.toPx()
    drawRoundRect(fill, Offset(i, i), Size(size.width - 2 * i, size.height - 2 * i), CornerRadius((ROUND - 4.dp).toPx()))
}

// ---- what only this style lets you choose -----------------------------------------------------

private const val TINT = .42f

val glassDefault get() = appearance.value == Appearance.Auto && glassTint == TINT && liveBackground.value && haptics.value

private fun setTint(v: Float = glassTint) {
    glassTint = v
    App.it.prefs.glassTint = (v * 100).roundToInt()
}

fun resetGlass() {
    appearance.value = Appearance.Auto
    setTint(TINT)
    liveBackground.value = true
    haptics.value = true
}

@Composable
fun GlassLook(reset: @Composable (Boolean, () -> Unit) -> Unit) = Column {
    val p = LocalPalette.current
    Section("Appearance") {
        Segments(Appearance.entries.map { it.label }, appearance.value.ordinal, Modifier.padding(12.dp)) { appearance.value = Appearance.entries[it] }
    }
    Section("Glass", action = { reset(glassTint != TINT) { setTint(TINT) } }) {
        Sample()
        Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 12.dp)) {
            GlassSlider(glassTint, { glassTint = it }, onDone = { setTint() }, label = "Glass, from clear to tinted")
            Row(Modifier.fillMaxWidth().clearAndSetSemantics {}, Arrangement.SpaceBetween) {
                Text("Clear", style = glassText(13f, color = p.text2))
                Text("Tinted", style = glassText(13f, color = p.text2))
            }
        }
    }
    Section {
        SwitchRow("Living background", "The player's colours drift while music plays", liveBackground.value) { liveBackground.value = it }
        SwitchRow("Haptics", "Short vibrations as you press, hold and drag", haptics.value) { haptics.value = it }
    }
}

/** A piece of the glass being set, over something with colours and edges to bend. */
@Composable
private fun Sample() = Box(Modifier.fillMaxWidth().height(140.dp).clearAndSetSemantics {}, Alignment.Center) {
    val art = rememberLayerBackdrop()
    val colors = ownPalette
    Box(Modifier.matchParentSize().layerBackdrop(art).clipToBounds().drawBehind {
        drawRect(colors[0])
        val step = 26.dp.toPx()
        val rings = (size.width / step).toInt() + 2
        for (k in rings downTo 1) drawCircle(colors[k % colors.size], k * step, Offset(size.width * .22f, size.height * 1.05f))
    })
    Row(Modifier.glass(art, Capsule).padding(horizontal = 28.dp, vertical = 17.dp), Arrangement.spacedBy(32.dp)) {
        TABS.forEachIndexed { i, t -> Glyph(t.icon, 25.dp, LocalPalette.current.run { if (i == 0) accent else text }) }
    }
}
