package xyz.yuuki.navidroid.ui.glass

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import xyz.yuuki.navidroid.App
import xyz.yuuki.navidroid.R

// ---- which style, and what only this one lets you choose --------------------------------------

/** Values of `Prefs.style`; [STYLE_UNSET] until the user picks one. */
const val STYLE_UNSET = -1
const val STYLE_CLASSIC = 0
const val STYLE_GLASS = 1

/** The first Android with RuntimeShader, which the glass is made of. */
const val GLASS_SDK = 33
val glassSupported get() = Build.VERSION.SDK_INT >= GLASS_SDK

/** Liquid Glass wherever it can be drawn, unless Classic was picked. */
fun usesGlass(saved: Int, sdk: Int) = sdk >= GLASS_SDK && saved != STYLE_CLASSIC

/** A setting that is read while drawing and saved as it changes. */
class Kept<T>(first: T, private val save: (T) -> Unit) {
    private val state = mutableStateOf(first)
    var value: T
        get() = state.value
        set(v) {
            state.value = v
            save(v)
        }
}

private var style by mutableIntStateOf(App.it.prefs.style)

/** Whether the app is drawn in Liquid Glass; setting it switches the style at once and saves it. */
var isGlass: Boolean
    get() = usesGlass(style, Build.VERSION.SDK_INT)
    set(v) {
        style = if (v) STYLE_GLASS else STYLE_CLASSIC
        App.it.prefs.style = style
    }

enum class Appearance(val label: String) { Auto("Automatic"), Light("Light"), Dark("Dark") }

val appearance = Kept(Appearance.entries.getOrElse(App.it.prefs.glassAppearance) { Appearance.Auto }) { App.it.prefs.glassAppearance = it.ordinal }

/** 0 clear glass, 1 tinted. Saved by the slider once let go. */
var glassTint by mutableFloatStateOf(App.it.prefs.glassTint / 100f)

/** The blur of sheets, menus and dialogs: with the slider at clear they keep just enough to be read. Their colour does follow it. */
val panelTint get() = maxOf(glassTint, 0.45f)

/** Whether the player's background moves. */
val liveBackground = Kept(App.it.prefs.glassLive) { App.it.prefs.glassLive = it }
val haptics = Kept(App.it.prefs.haptics) { App.it.prefs.haptics = it }

/** The aurora behind the pages, off unless asked for: the glass has its own look. */
val glassAurora = Kept(App.it.prefs.glassAurora) { App.it.prefs.glassAurora = it }

// ---- colours ----------------------------------------------------------------------------------

/** iOS' semantic colours, for a light or a dark surface. */
@Immutable
data class Palette(val dark: Boolean, val accent: Color) {
    val bg = if (dark) Color.Black else Color.White
    val raised = if (dark) Color(0xFF1C1C1E) else Color(0xFFF2F2F7)
    val text = if (dark) Color.White else Color.Black
    val text2 = if (dark) Color(0x99EBEBF5) else Color(0xA63C3C43)
    val text3 = if (dark) Color(0x4DEBEBF5) else Color(0x4D3C3C43)
    val line = if (dark) Color(0x52545458) else Color(0x2E3C3C43)
    val fill = if (dark) Color(0x3D767680) else Color(0x1F767680)
    val danger = if (dark) Color(0xFFFF453A) else Color(0xFFE0281E)
}

val LocalPalette = staticCompositionLocalOf { Palette(true, Color(0xFF0085FF)) }

fun contrast(a: Color, b: Color): Float {
    val (x, y) = a.luminance() to b.luminance()
    return (maxOf(x, y) + .05f) / (minOf(x, y) + .05f)
}

/** The user's colour, moved only as far towards black or white as it takes to be read as text on a [dark] or light page. */
fun readable(c: Color, dark: Boolean): Color {
    val page = if (dark) Color.Black else Color.White
    var x = c
    repeat(20) { if (contrast(x, page) < 3.2f) x = lerp(x, if (dark) Color.White else Color.Black, .06f) }
    return x
}

@Composable
fun isDarkGlass() = when (appearance.value) {
    Appearance.Auto -> isSystemInDarkTheme()
    Appearance.Light -> false
    Appearance.Dark -> true
}

// ---- text -------------------------------------------------------------------------------------

private fun inter(opticalSize: Float) = FontFamily(listOf(400, 500, 600, 700, 800).map { w ->
    Font(R.font.inter, FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w), FontVariation.Setting("opsz", opticalSize)))
})
private val InterText = inter(14f)
private val InterDisplay = inter(32f)

/** Inter at [size], drawn the way iOS sets San Francisco: a display cut and tighter spacing as it grows. */
fun glassText(size: Float, weight: Int = 400, color: Color = Color.Unspecified, leading: Float = 1.25f) = TextStyle(
    color = color, fontSize = size.sp, fontWeight = FontWeight(weight), fontFamily = if (size >= 19f) InterDisplay else InterText,
    letterSpacing = (if (size >= 28f) -0.018f else if (size >= 19f) -0.014f else if (size >= 15f) -0.012f else 0f).em,
    lineHeight = (size * leading).sp,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
)

/** Material's scale in iOS' sizes, for the screens both styles share. Without a colour, so text takes the surface's own. */
fun glassTypography(p: Palette) = Typography(
    displaySmall = glassText(34f, 800, leading = 1.15f),
    headlineMedium = glassText(28f, 800, leading = 1.18f),
    headlineSmall = glassText(22f, 700),
    titleLarge = glassText(20f, 700),
    titleMedium = glassText(17f, 600),
    titleSmall = glassText(15f, 600),
    bodyLarge = glassText(17f, 400),
    bodyMedium = glassText(15f, 400),
    bodySmall = glassText(13.5f, 400, p.text2, 1.3f),
    labelLarge = glassText(15f, 600),
    labelMedium = glassText(12.5f, 600),
    labelSmall = glassText(11f, 600),
)
