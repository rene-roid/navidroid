package xyz.yuuki.navidroid.ui

import android.content.Context
import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import android.app.Activity
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.core.view.WindowCompat
import xyz.yuuki.navidroid.ui.glass.Dim
import xyz.yuuki.navidroid.ui.glass.IosBounceFactory
import xyz.yuuki.navidroid.ui.glass.LocalPalette
import xyz.yuuki.navidroid.ui.glass.OverlayHost
import xyz.yuuki.navidroid.ui.glass.Palette
import xyz.yuuki.navidroid.ui.glass.contrast
import xyz.yuuki.navidroid.ui.glass.glassTypography
import xyz.yuuki.navidroid.ui.glass.isDarkGlass
import xyz.yuuki.navidroid.ui.glass.isGlass
import xyz.yuuki.navidroid.ui.glass.readable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import xyz.yuuki.navidroid.App
import xyz.yuuki.navidroid.R

// The server's "Spotify" theme: Classic, and the home screen widgets in either style.
val ClassicBg = Color(0xFF121212)
val ClassicSurface = Color(0xFF1F1F1F)
val ClassicElevated = Color(0xFF282828)
val ClassicTile = Color(0xFF2A2A2A)
val ClassicSub = Color(0xFFB3B3B3)
private val ClassicFaint = Color(0xFF7A7A7A)

// The same by what they're for, in the style in use. In Liquid Glass they follow the surface they're on.
val Bg @Composable @ReadOnlyComposable get() = if (isGlass) LocalPalette.current.bg else ClassicBg
val Surface @Composable @ReadOnlyComposable get() = if (isGlass) LocalPalette.current.raised else ClassicSurface
val Elevated @Composable @ReadOnlyComposable get() = if (isGlass) LocalPalette.current.raised else ClassicElevated
val Tile @Composable @ReadOnlyComposable get() = if (isGlass) LocalPalette.current.fill else ClassicTile
val Sub @Composable @ReadOnlyComposable get() = if (isGlass) LocalPalette.current.text2 else ClassicSub
val Faint @Composable @ReadOnlyComposable get() = if (isGlass) LocalPalette.current.text3 else ClassicFaint
/** Text and icons: white in Classic, whatever is read on the surface in Liquid Glass. */
val Ink @Composable @ReadOnlyComposable get() = if (isGlass) LocalPalette.current.text else Color.White
/** The accent as text and icons: moved just enough to be read on a light page. */
val AccentInk @Composable @ReadOnlyComposable get() = if (isGlass) LocalPalette.current.accent else Accent
/** What deletes or went wrong. */
val Danger @Composable @ReadOnlyComposable get() = if (isGlass) LocalPalette.current.danger else Color(0xFFF15E6C)

val Blue = Color(0xFF0085FF) // Navidrome's brand blue
val Green = Color(0xFF1DB954)
val Purple = Color(0xFF8B5CF6)

/** Colour of buttons and highlights, picked in Settings; global so a change applies everywhere at once. */
var Accent by mutableStateOf(App.it.prefs.run { (if (accentWallpaper) wallpaperAccent(App.it) else null) ?: Color(accent) })

/** The wallpaper's colour (Material You), on the Androids that have one. */
fun wallpaperAccent(ctx: Context) = if (Build.VERSION.SDK_INT >= 31) dynamicDarkColorScheme(ctx).primary else null

// What Settings > Appearance chooses besides colours; global like Accent, and saved by whoever changes them.
var accentFromWallpaper by mutableStateOf(App.it.prefs.accentWallpaper)
var homeSaved by mutableStateOf(App.it.prefs.homeOrder)
var homeHidden by mutableStateOf(App.it.prefs.homeHidden)
var compactLists by mutableStateOf(App.it.prefs.compactLists)
/** 0 the cover, 1 the cover on a turning record, 2 lyrics first. */
var nowPlayingStyle by mutableIntStateOf(App.it.prefs.nowPlayingStyle)
var largeControls by mutableStateOf(App.it.prefs.largeControls)

/** Whether lists are drawn tight: smaller covers, less air between rows. */
val LocalCompact = compositionLocalOf { false }
/** What's read on the accent. iOS keeps white for as long as it can. */
val OnAccent get() = if (if (isGlass) contrast(Accent, Color.White) < 3f else Accent.luminance() > .18f) Color.Black else Color.White
val HomeTint = Color(0xFF2E2745)

private fun figtree(weight: Int) = Font(R.font.figtree, FontWeight(weight), variationSettings = FontVariation.Settings(FontVariation.weight(weight)))

val Figtree = FontFamily(figtree(400), figtree(500), figtree(600), figtree(700), figtree(800), figtree(900))

private val base = TextStyle(fontFamily = Figtree, color = Color.White)

private val typography = Typography(
    displaySmall = base.copy(fontSize = 34.sp, fontWeight = FontWeight.W800, letterSpacing = (-0.5).sp),
    headlineMedium = base.copy(fontSize = 26.sp, fontWeight = FontWeight.W800, letterSpacing = (-0.3).sp),
    headlineSmall = base.copy(fontSize = 22.sp, fontWeight = FontWeight.W700),
    titleLarge = base.copy(fontSize = 20.sp, fontWeight = FontWeight.W700),
    titleMedium = base.copy(fontSize = 16.sp, fontWeight = FontWeight.W600),
    titleSmall = base.copy(fontSize = 14.sp, fontWeight = FontWeight.W600),
    bodyLarge = base.copy(fontSize = 16.sp),
    bodyMedium = base.copy(fontSize = 14.sp),
    bodySmall = base.copy(fontSize = 13.sp, color = ClassicSub),
    labelLarge = base.copy(fontSize = 14.sp, fontWeight = FontWeight.W700),
    labelMedium = base.copy(fontSize = 12.sp, fontWeight = FontWeight.W600),
    labelSmall = base.copy(fontSize = 11.sp, fontWeight = FontWeight.W600),
)

/** The theme in the style in use, with the layer its menus, dialogs and sheets open in. */
@Composable
fun NavidroidTheme(content: @Composable () -> Unit) {
    val ctx = LocalContext.current
    // A new wallpaper recreates the activity, which comes back through here.
    if (accentFromWallpaper) LaunchedEffect(LocalConfiguration.current) { wallpaperAccent(ctx)?.let { Accent = it } }
    val dark = isDarkGlass()
    // The same tree in both styles, so switching keeps the page, the player and everything else where it was.
    val palette = remember(dark, Accent) { Palette(dark, readable(Accent, dark)) }
    CompositionLocalProvider(LocalCompact provides compactLists) {
        if (isGlass) LocalActivity.current?.let { SystemBars(it, dark) }
        WithPalette(palette) { OverlayHost(content) }
    }
}

/** [p]'s colours for everything in [content]: the player's glass is dark even in light mode. */
@Composable
fun WithPalette(p: Palette, content: @Composable () -> Unit) {
    val glass = isGlass
    MaterialTheme(
        colorScheme = when {
            !glass -> darkColorScheme(
                primary = Accent,
                onPrimary = OnAccent,
                secondary = Accent,
                background = ClassicBg,
                onBackground = Color.White,
                surface = ClassicBg,
                onSurface = Color.White,
                onSurfaceVariant = ClassicSub,
                surfaceContainer = ClassicElevated,
                surfaceContainerHigh = ClassicElevated,
                surfaceContainerHighest = ClassicTile,
                surfaceContainerLow = ClassicSurface,
                outline = ClassicFaint,
                outlineVariant = Color(0xFF3E3E3E),
            )
            else -> (if (p.dark) darkColorScheme() else lightColorScheme()).copy(
                primary = p.accent, onPrimary = OnAccent, secondary = p.accent, background = p.bg, onBackground = p.text, surface = p.bg, onSurface = p.text,
                onSurfaceVariant = p.text2, surfaceContainer = p.raised, surfaceContainerHigh = p.raised, surfaceContainerHighest = p.fill,
                surfaceContainerLow = p.raised, outline = p.text3, outlineVariant = p.line, error = p.danger,
            )
        },
        typography = if (glass) remember(p) { glassTypography(p) } else typography,
    ) {
        // One call for both styles: with one each, switching would build everything under it again and lose the page you're on.
        val locals = if (glass) arrayOf(LocalPalette provides p, LocalContentColor provides p.text, LocalIndication provides Dim, LocalOverscrollFactory provides IosBounceFactory)
        else arrayOf(LocalContentColor provides Color.White)
        CompositionLocalProvider(*locals, content = content)
    }
}

/** Dark clock and icons over a light page; Classic's are always white. A page may ask for the other with [LightBars]. */
@Composable
private fun SystemBars(activity: Activity, dark: Boolean) {
    val light = dark || lightBars > 0
    val top = light || lightStatus > 0
    // enableEdgeToEdge puts its own back on every change of configuration, such as turning the phone.
    DisposableEffect(light, top, LocalConfiguration.current) {
        val c = WindowCompat.getInsetsController(activity.window, activity.window.decorView)
        c.isAppearanceLightStatusBars = !top
        c.isAppearanceLightNavigationBars = !light
        onDispose { c.isAppearanceLightStatusBars = false; c.isAppearanceLightNavigationBars = false }
    }
}

private var lightBars by mutableIntStateOf(0)
private var lightStatus by mutableIntStateOf(0)

/** While [on], white system bar icons in light mode too: the player is under them. */
@Composable
fun LightBars(on: Boolean = true) {
    if (on) DisposableEffect(Unit) { lightBars++; onDispose { lightBars-- } }
}

/** The same for the ones at the top alone: a page's picture is under them. */
@Composable
fun LightStatus(on: Boolean) {
    if (on) DisposableEffect(Unit) { lightStatus++; onDispose { lightStatus-- } }
}

fun formatTime(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(s / 60, s % 60)
}

fun formatLength(seconds: Int): String {
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    return if (h > 0) "$h hr $m min" else "$m min ${seconds % 60} sec"
}

fun formatBytes(b: Long): String = when {
    b >= 1L shl 30 -> "%.1f GB".format(b / (1L shl 30).toDouble())
    b >= 1L shl 20 -> "%.0f MB".format(b / (1L shl 20).toDouble())
    else -> "%.0f KB".format(b / 1024.0)
}
