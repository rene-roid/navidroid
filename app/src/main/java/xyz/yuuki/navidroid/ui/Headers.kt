package xyz.yuuki.navidroid.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.calculateTargetValue
import androidx.compose.animation.rememberSplineBasedDecay
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import xyz.yuuki.navidroid.Collection
import xyz.yuuki.navidroid.Mix
import xyz.yuuki.navidroid.Song
import xyz.yuuki.navidroid.paletteColor
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.hypot
import xyz.yuuki.navidroid.ui.glass.LocalSeen
import xyz.yuuki.navidroid.ui.glass.inSight
import xyz.yuuki.navidroid.ui.glass.isGlass

// Animated headers for collections and artists, one idea per kind: a genre is a hand of cards, an album a record
// sliding out of its sleeve, a playlist its cover before a wall of its albums, a mix a cover flow, an artist their releases rolling past.

/**
 * How a header is drawn when it fills the top of a page instead of a card, as in Liquid Glass: [back] goes on what's at the
 * back, which is to fade into the page, and what's at the front is [side] wide [low] under the middle and
 * [aside] from it.
 */
class Stage(val back: Modifier, val side: Dp, val low: Dp, val aside: Dp)

/** Clipped to its bounds, but on a [stage] not at the top: pulled down with the page, its back grows out of there. */
private fun Modifier.clipped(stage: Stage?) = if (stage == null) clipToBounds() else drawWithContent { clipRect(top = -size.height) { this@drawWithContent.drawContent() } }

/**
 * One cover per album, leaving out [except]'s album. Songs each carry their own cover id (`mf-…`) even within one
 * album, and an album's own is `al-<albumId>_…`, so they are told apart by album.
 *
 * A folder of loose songs is often tagged as one album (every song in "2021 nightcore" is on the album "2021 nightcore")
 * while each file has its own art, so with too few albums to go round the songs' own covers make up the rest.
 */
fun albumCovers(songs: List<Song>, except: String? = null): List<String> {
    val own = songs.filter { it.albumId != null && except?.contains(it.albumId) != true }
    val perAlbum = own.distinctBy { it.albumId }.mapNotNull { it.coverArt }
    return if (perAlbum.size >= 6) perAlbum else (perAlbum + own.mapNotNull { it.coverArt }).distinct()
}

/** [covers] minus those that failed to load, so a blank tile drops out and the next cover takes its place. */
@Composable
private fun rememberLoadable(covers: List<String>): Pair<List<String>, (String) -> Unit> {
    val broken = remember { mutableStateListOf<String>() }
    return covers.filter { it !in broken } to { id: String -> broken += id }
}

/** Seconds since this was first shown, ticking every frame. Read it in draw or layer blocks so only drawing repeats. */
@Composable
private fun rememberSeconds(): State<Float> {
    val t = remember { mutableFloatStateOf(0f) }
    val seen = LocalSeen.current
    LaunchedEffect(seen) {
        while (true) {
            snapshotFlow(seen).first { it }
            val start = withFrameNanos { it } - (t.floatValue * 1e9f).toLong()
            while (seen()) withFrameNanos { t.floatValue = (it - start) / 1e9f }
        }
    }
    return t
}

// ---- genre: a hand of cards ----------------------------------------------------------------------

/** Tinted from the genre's cover so card and header match; the palette colour shows until it loads. */
@Composable
fun rememberGenreTint(name: String, art: String?): Color {
    // The cover colour is darkened for headers, so lift it back to one even, vivid brightness.
    val cover = rememberCoverColor(art, Color(paletteColor(name)))
    return remember(cover) {
        val hsv = FloatArray(3).also { android.graphics.Color.colorToHSV(cover.toArgb(), it) }
        Color(android.graphics.Color.HSVToColor(floatArrayOf(hsv[0], hsv[1].coerceAtLeast(0.45f), 0.6f)))
    }
}

/** The card's cover first, then one per other album. */
fun genreHand(c: Collection?) = listOfNotNull(c?.coverArt) + albumCovers(c?.songs.orEmpty(), c?.coverArt)

/** A genre's header: up to three of its covers fanned out like a hand of cards, over bands of its name sliding past. */
@Composable
fun GenreHeader(name: String, covers: List<String>, modifier: Modifier, stage: Stage? = null) = BoxWithConstraints(modifier) {
    val s = maxWidth
    val card = stage?.side ?: (s * 0.46f)
    val bg = rememberGenreTint(name, covers.firstOrNull())
    val measurer = rememberTextMeasurer()
    val band = remember(name, s) {
        measurer.measure(name.uppercase() + "  ", TextStyle(fontSize = (s.value * 0.2f).sp, fontWeight = FontWeight.Black, lineHeight = (s.value * 0.2f).sp))
    }
    val slide = if (inSight()) rememberInfiniteTransition("bands").animateFloat(0f, 1f, infiniteRepeatable(tween(14000, easing = LinearEasing)), "slide") else null
    val stroke = with(LocalDensity.current) { Stroke(1.5.dp.toPx()) }
    Canvas(Modifier.fillMaxSize().then(stage?.back ?: Modifier)) {
        drawRect(Brush.linearGradient(listOf(lerp(bg, Color.White, 0.15f), lerp(bg, Color.Black, if (stage != null) 0.2f else 0.6f))))
        // Rows alternate filled and outlined and slide opposite ways.
        val w = band.size.width.toFloat()
        val h = band.size.height * 0.92f
        for (row in 0..(size.height / h).toInt()) {
            val even = row % 2 == 0
            val at = slide?.value ?: 0f
            var x = -w * (if (even) at else 1f - at) - (row % 3) * w / 3
            while (x < size.width) {
                drawText(band, Color.White, Offset(x, row * h - h * 0.15f), alpha = if (even) 0.1f else 0.28f, drawStyle = if (even) Fill else stroke)
                x += w
            }
        }
    }
    // Fanned out from a neat stack when the covers arrive. The first cover is the card's, so it goes on top.
    val fan = remember { Animatable(0f) }
    LaunchedEffect(covers.size) { if (covers.isNotEmpty()) fan.animateTo(1f, spring(0.55f, Spring.StiffnessVeryLow)) }
    val (ok, onError) = rememberLoadable(covers)
    val hand = ok.take(3)
    val spots = when (hand.size) {
        1 -> listOf(0f to -6f)
        2 -> listOf(-0.1f to -8f, 0.1f to 8f)
        else -> listOf(0f to -3f, -0.22f to -16f, 0.22f to 13f)
    }
    hand.zip(spots).asReversed().forEach { (id, spot) ->
        val (dx, angle) = spot
        Cover(
            id, if (stage != null) coverSize(card) else 300, onError = { onError(id) }, modifier = Modifier.align(Alignment.Center).offset(x = stage?.aside ?: 0.dp).graphicsLayer {
                val w = card.toPx() / 0.46f
                translationX = w * dx * fan.value
                translationY = w * ((if (stage != null) 0f else 0.06f) + abs(dx) * 0.2f * fan.value) + (stage?.low ?: 0.dp).toPx()
                rotationZ = angle * fan.value
            }.size(card).shadow(16.dp, coverShape(4.dp)),
        )
    }
}

// ---- album: a record out of its sleeve -------------------------------------------------------------

/**
 * An album's header: its sleeve, with the record sliding out from behind once the art is in. The record's label is the
 * cover too, and turns at 33⅓ rpm while the album plays. It is [sleeve] tall and 1.4 sleeves wide.
 */
@Composable
fun AlbumHeader(art: String?, spinning: Boolean, sleeve: Dp, modifier: Modifier = Modifier) {
    val out = remember { Animatable(0f) }
    LaunchedEffect(art != null) {
        if (art == null) return@LaunchedEffect
        delay(200)
        out.animateTo(1f, spring(0.65f, Spring.StiffnessVeryLow))
    }
    val d = sleeve * 0.94f
    Box(modifier.width(sleeve * 1.4f).height(sleeve)) {
        Record(
            art, spinning,
            Modifier.align(Alignment.CenterStart).offset(x = (sleeve - d) / 2).size(d)
                .graphicsLayer { translationX = out.value * sleeve.toPx() * 0.42f }.shadow(10.dp, CircleShape),
        )
        Cover(art, if (isGlass) coverSize(sleeve) else 600, Modifier.size(sleeve).shadow(20.dp, coverShape(4.dp)))
    }
}

/** A record with the cover as its label, turning at 33⅓ rpm while [spinning]; [modifier] gives it a square to fill. */
@Composable
fun Record(art: String?, spinning: Boolean, modifier: Modifier) {
    // Keeps its angle when paused, like a real turntable.
    val angle = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(spinning) {
        if (!spinning) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (true) withFrameNanos {
            angle.floatValue = (angle.floatValue + (it - last) / 1e9f * 200f) % 360f
            last = it
        }
    }
    Box(modifier) {
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension / 2
            drawCircle(Brush.radialGradient(listOf(Color(0xFF1C1C1C), Color(0xFF080808)), center, r))
            // Fine grooves, darker gaps between tracks, and a lighter lip at the edge.
            var g = r * 0.42f
            while (g < r * 0.97f) {
                drawCircle(Color.White.copy(alpha = 0.05f), g, style = Stroke(0.6.dp.toPx()))
                g += 1.8.dp.toPx()
            }
            for (gap in floatArrayOf(0.55f, 0.68f, 0.83f)) drawCircle(Color.Black, r * gap, style = Stroke(2.dp.toPx()))
            drawCircle(Color.White.copy(alpha = 0.12f), r - 1.dp.toPx(), style = Stroke(1.dp.toPx()))
        }
        Cover(art, 300, Modifier.align(Alignment.Center).fillMaxSize(0.38f).graphicsLayer { rotationZ = angle.floatValue }, CircleShape)
        // Light catching the grooves stays put while the record turns under it.
        Canvas(Modifier.fillMaxSize()) {
            val glint = Color.White.copy(alpha = 0.13f)
            drawCircle(Brush.sweepGradient(listOf(Color.Transparent, glint, Color.Transparent, Color.Transparent, glint, Color.Transparent, Color.Transparent)))
            drawCircle(Color(0xFF121212), 2.5.dp.toPx())
        }
    }
}

// ---- playlist: a wall of covers --------------------------------------------------------------------

/** A playlist's backdrop: its albums' covers on a tilted wall whose columns slide past each other, up and down. */
@Composable
fun PlaylistWall(covers: List<String>, modifier: Modifier) = BoxWithConstraints(modifier.clipToBounds()) {
    // Two dozen are plenty to look endless, and loading every cover of a long playlist starves the track list's art.
    val (loadable, onError) = rememberLoadable(covers)
    val ok = loadable.take(24)
    val t = rememberSeconds()
    val tint = rememberCoverColor(ok.firstOrNull())
    Canvas(Modifier.fillMaxSize()) { drawRect(Brush.verticalGradient(listOf(tint, lerp(tint, Color.Black, 0.5f)))) }
    if (ok.isEmpty()) return@BoxWithConstraints
    // The tilted grid has to reach past the corners, so it is as wide and tall as the diagonal.
    val diag = hypot(maxWidth.value, maxHeight.value).dp
    val tile = (maxWidth / 3.4f).coerceAtMost(130.dp)
    val gap = 6.dp
    val step = tile + gap
    val cols = ceil(diag / step).toInt() + 1
    // Each column repeats its run of covers until one run is taller than the wall, then twice, and loops by one run.
    val run = maxOf(ok.size, ceil(diag / step).toInt())
    Row(Modifier.align(Alignment.Center).requiredSize(diag).graphicsLayer { rotationZ = -14f }) {
        repeat(cols) { col ->
            val up = col % 2 == 0
            val speed = if (up) 9f else 6.5f
            Column(
                Modifier.width(step).wrapContentHeight(Alignment.Top, unbounded = true).graphicsLayer {
                    val loop = run * step.toPx()
                    val y = (t.value * speed.dp.toPx() + col * step.toPx() * 0.37f) % loop
                    translationY = if (up) -y else y - loop
                },
            ) {
                repeat(run * 2) { row ->
                    val id = ok[(row + col * 3) % ok.size]
                    Cover(id, 300, Modifier.padding(end = gap, bottom = gap).size(tile), RoundedCornerShape(4.dp), onError = { onError(id) }, haze = false)
                }
            }
        }
    }
}

/** A playlist's own cover in front of its wall: square, lifted off it by a shadow and a faint rim. */
@Composable
fun PlaylistFront(art: String?, modifier: Modifier, size: Int = 600) = coverShape(6.dp).let { Cover(art, size, modifier.shadow(24.dp, it).border(1.dp, Color.White.copy(alpha = 0.15f), it), it) }

// ---- mix: a cover flow ----------------------------------------------------------------------------

/**
 * A mix's header: its own tile, as on Home, leading its albums in a cover flow that steps along by itself, reflected on
 * a dark floor in the mix's colour.
 */
@Composable
fun MixFlow(mix: Mix, coverArt: String?, covers: List<String>, modifier: Modifier, stage: Stage? = null) = BoxWithConstraints(modifier.clipped(stage)) {
    val color = Color(mix.color)
    val (loadable, onError) = rememberLoadable(covers)
    // null is the mix's own tile.
    val ok = listOf(null) + loadable.take(9)
    val n = ok.size
    Canvas(Modifier.fillMaxSize().then(stage?.back ?: Modifier)) {
        if (stage != null) drawRect(Brush.verticalGradient(listOf(lerp(color, Color.White, 0.08f), lerp(color, Color.Black, 0.2f))))
        else drawRect(Brush.verticalGradient(0f to lerp(color, Color.White, 0.08f), 0.55f to lerp(color, Color.Black, 0.35f), 0.7f to lerp(color, Color.Black, 0.85f), 1f to Color(0xFF0A0A0A)))
        drawCircle(Brush.radialGradient(listOf(lerp(color, Color.White, 0.35f).copy(alpha = 0.55f), Color.Transparent), Offset(center.x, size.height * 0.45f), size.minDimension * 0.5f), size.minDimension * 0.5f, Offset(center.x, size.height * 0.45f))
    }
    val side = stage?.side ?: minOf(maxWidth * 0.42f, maxHeight * 0.5f)
    // Position along the flow in covers; whole numbers are a cover dead centre.
    val pos = remember { Animatable(0f) }
    // Bumped by every swipe, which stops the spin or the stepping and starts the stepping again after a pause.
    var touched by remember { mutableIntStateOf(0) }
    val seen = inSight()
    LaunchedEffect(n > 1, touched, seen) {
        if (n <= 1 || !seen) return@LaunchedEffect
        // On arrival it spins through at least a dozen covers like a wheel, slowing to land on the mix's own tile.
        // Once: back in sight after a while, it goes on from the cover it had stepped to.
        val landing = n * ceil(12f / n)
        if (touched == 0 && pos.value < landing) pos.animateTo(landing, tween(2600, easing = CubicBezierEasing(0.1f, 0.75f, 0.1f, 1f)))
        else {
            if (touched == 0) pos.animateTo(kotlin.math.round(pos.value), spring(0.85f, Spring.StiffnessVeryLow)) // a step cut short, as the page went out of sight
            delay(3000)
        }
        while (true) {
            delay(2800)
            pos.animateTo(kotlin.math.round(pos.value) + 1f, spring(0.85f, Spring.StiffnessVeryLow))
        }
    }
    val scope = rememberCoroutineScope()
    val decay = rememberSplineBasedDecay<Float>()
    val step = with(LocalDensity.current) { side.toPx() * 0.78f }
    val swipe = Modifier.pointerInput(n) {
        if (n <= 1) return@pointerInput
        val tracker = VelocityTracker()
        detectHorizontalDragGestures(
            onDragStart = {
                tracker.resetTracking()
                touched++
            },
            onHorizontalDrag = { change, dx ->
                tracker.addPosition(change.uptimeMillis, change.position)
                change.consume()
                scope.launch { pos.snapTo(pos.value - dx / step) }
            },
            onDragEnd = {
                // Flung, it coasts on and snaps to whichever cover it slows down at.
                val v = -tracker.calculateVelocity().x / step
                scope.launch { pos.animateTo(kotlin.math.round(decay.calculateTargetValue(pos.value, v)), spring(0.8f, Spring.StiffnessLow), v) }
            },
        )
    }
    Box(Modifier.fillMaxSize().then(swipe))
    // Each cover's place relative to the front one, wrapping round so the flow never runs out; drawn back to front.
    val places = List(n) { i -> i to ((i - pos.value) % n + n) % n }.map { (i, d) -> i to if (d > n / 2f) d - n else d }
    // Keyed, or reordering hands each card another's slot and the mix tile's art reloads mid-flow.
    places.filter { abs(it.second) < 2.6f }.sortedByDescending { abs(it.second) }.forEach { (i, d) -> key(i) {
        val near = d.coerceIn(-1f, 1f)
        val far = abs(d) - abs(near)
        Column(
            Modifier.align(Alignment.Center).offset(stage?.aside ?: 0.dp, side * 0.2f + (stage?.low ?: 0.dp)).graphicsLayer {
                translationX = (near * 0.78f + kotlin.math.sign(d) * far * 0.32f) * side.toPx()
                rotationY = -near * 48f
                cameraDistance = 10 * density
                scaleX = 1 - 0.2f * abs(near)
                scaleY = scaleX
                alpha = (1 - (abs(d) - 2f) / 0.6f).coerceIn(0f, 1f)
            },
        ) {
            val id = ok[i]
            val card = @Composable { m: Modifier -> if (id == null) MixCover(mix, coverArt, m, if (isGlass) coverSize(side) else 300) else Cover(id, if (isGlass) coverSize(side) else 600, m, onError = { onError(id) }) }
            card(Modifier.size(side).shadow(14.dp, coverShape(4.dp)))
            // The floor's reflection: the cover flipped, fading out fast.
            Box(
                Modifier.padding(top = 3.dp).size(side, side * if (stage != null) 0.26f else 0.4f).clipToBounds().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        drawRect(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.3f), Color.Transparent)), blendMode = BlendMode.DstIn)
                    },
            ) {
                card(Modifier.wrapContentHeight(Alignment.Top, unbounded = true).size(side).graphicsLayer { scaleY = -1f })
            }
        }
    } }
}

// ---- artist: their releases rolling past ---------------------------------------------------------

/**
 * An artist's header: their photo in a ring over rows of their releases sliding past in alternate directions.
 * The photo falls back to [fallback] (their most played album) when the server has none.
 */
@Composable
fun ArtistHeader(photo: String?, fallback: String?, covers: List<String>, tint: Color, modifier: Modifier, stage: Stage? = null) = BoxWithConstraints(modifier.clipped(stage)) {
    val t = rememberSeconds()
    val (ok, onError) = rememberLoadable(covers)
    val rows = 3
    val gap = 6.dp
    val tile = (maxHeight - gap * (rows - 1)) / rows
    val step = tile + gap
    // Each row repeats its run of covers until one run is wider than the screen, then twice, and loops by one run.
    val run = maxOf(ok.size, ceil(maxWidth / step).toInt() + 1)
    Box(Modifier.fillMaxSize().then(stage?.back ?: Modifier)) {
        if (ok.isNotEmpty()) Column(Modifier.fillMaxSize(), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(gap)) {
            repeat(rows) { row ->
                Row(
                    Modifier.wrapContentWidth(Alignment.Start, unbounded = true).graphicsLayer {
                        val loop = run * step.toPx()
                        val x = (t.value * (if (row == 1) 11f else 8f).dp.toPx() + row * step.toPx() * 0.5f) % loop
                        translationX = if (row % 2 == 0) -x else x - loop
                    },
                ) {
                    repeat(run * 2) { i ->
                        val id = ok[(i + row * 2) % ok.size]
                        Cover(id, 300, Modifier.padding(end = gap).size(tile), RoundedCornerShape(4.dp), onError = { onError(id) }, haze = false)
                    }
                }
            }
        }
        // Dim the rows in the artist's colour so the photo stands out.
        Canvas(Modifier.fillMaxSize()) {
            val deep = lerp(tint, Color.Black, 0.3f)
            drawRect(Brush.verticalGradient(if (stage != null) listOf(deep.copy(alpha = if (ok.isEmpty()) 1f else 0.5f), tint.copy(alpha = 0.4f)) else listOf(deep.copy(alpha = 0.65f), Color.Black.copy(alpha = 0.7f))))
        }
    }
    var src by remember(photo) { mutableStateOf(photo ?: fallback) }
    val ring = stage?.side ?: (maxHeight * 0.42f)
    Cover(
        src, if (stage != null) coverSize(ring) else 600,
        Modifier.align(Alignment.Center).offset(stage?.aside ?: 0.dp, stage?.low ?: (-maxHeight * 0.1f)).size(ring).shadow(24.dp, CircleShape)
            .border(3.dp, lerp(tint, Color.White, 0.55f), CircleShape),
        CircleShape, onError = { if (src != fallback) src = fallback },
    )
}
