package xyz.yuuki.navidroid.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.ui.platform.LocalConfiguration
import xyz.yuuki.navidroid.ui.glass.AlertDialog
import xyz.yuuki.navidroid.ui.glass.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import xyz.yuuki.navidroid.ui.glass.HeldDisc
import xyz.yuuki.navidroid.ui.glass.Icon
import xyz.yuuki.navidroid.ui.glass.IconButton
import xyz.yuuki.navidroid.ui.glass.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import xyz.yuuki.navidroid.ui.glass.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import xyz.yuuki.navidroid.ui.glass.OutlinedTextField
import xyz.yuuki.navidroid.ui.glass.RadioButton
import xyz.yuuki.navidroid.ui.glass.Slider
import androidx.compose.material3.SliderDefaults
import xyz.yuuki.navidroid.ui.glass.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import xyz.yuuki.navidroid.ui.glass.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import xyz.yuuki.navidroid.App
import xyz.yuuki.navidroid.Jam
import xyz.yuuki.navidroid.JamOrder
import xyz.yuuki.navidroid.JamSong
import xyz.yuuki.navidroid.JamState
import xyz.yuuki.navidroid.SkipVotes
import xyz.yuuki.navidroid.Song
import xyz.yuuki.navidroid.jamBase
import xyz.yuuki.navidroid.list
import xyz.yuuki.navidroid.ui.glass.CapsuleButton
import xyz.yuuki.navidroid.ui.glass.Empty
import xyz.yuuki.navidroid.ui.glass.GlassIcons
import xyz.yuuki.navidroid.ui.glass.GlassPage
import xyz.yuuki.navidroid.ui.glass.GlassSection
import xyz.yuuki.navidroid.ui.glass.GlassSheet
import xyz.yuuki.navidroid.ui.glass.GlassSlider
import xyz.yuuki.navidroid.ui.glass.GlassSwitch
import xyz.yuuki.navidroid.ui.glass.Glyph
import xyz.yuuki.navidroid.ui.glass.LocalFront
import xyz.yuuki.navidroid.ui.glass.LocalPalette
import xyz.yuuki.navidroid.ui.glass.Rule
import xyz.yuuki.navidroid.ui.glass.Segments
import xyz.yuuki.navidroid.ui.glass.Waiting
import xyz.yuuki.navidroid.ui.glass.glassText
import xyz.yuuki.navidroid.ui.glass.inPage
import xyz.yuuki.navidroid.ui.glass.isGlass
import xyz.yuuki.navidroid.ui.glass.tap
import java.io.IOException
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

private fun people(n: Int) = if (n == 1) "1 guest" else "$n guests"

private val accentButton @Composable get() = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = OnAccent, disabledContainerColor = Tile, disabledContentColor = Faint)

@Composable
private fun Chip(label: String, on: Boolean, onClick: () -> Unit) = Box(
    Modifier.clip(CircleShape).background(if (on) Accent else Tile).selectable(on, role = Role.RadioButton, onClick = onClick).heightIn(min = 40.dp).padding(horizontal = 16.dp),
    contentAlignment = Alignment.Center,
) { Text(label, style = MaterialTheme.typography.labelLarge, color = if (on) OnAccent else Ink) }

// ---- hosting --------------------------------------------------------------------------------

/** On the player: starts a Jam, or while one runs shows its name and how many joined. Opens the Jam sheet. */
@Composable
fun JamPill(modifier: Modifier = Modifier) {
    val session by Jam.session.collectAsStateWithLifecycle()
    val settings by Jam.settings.collectAsStateWithLifecycle()
    var open by remember { mutableStateOf(false) }
    if (open) JamSheet { open = false }
    val live = session
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Row(
            Modifier.clip(CircleShape).background(if (live != null) Accent else Ink.copy(alpha = .12f)).clickable(role = Role.Button) { open = true }
                .heightIn(min = if (isGlass) 44.dp else 40.dp).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val tint = if (live != null) OnAccent else Ink
            Icon(Icons.Rounded.Groups, null, Modifier.size(20.dp), tint = tint)
            Text(
                if (live != null) "${settings.name} · ${people(live.guests.size)}" else "Start a Jam", style = MaterialTheme.typography.labelLarge, color = tint,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun shareJam(ctx: Context, url: String) {
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, "Join my Jam and pick the music: $url")
    ctx.startActivity(Intent.createChooser(send, "Share the Jam"))
}

private fun copyJam(ctx: Context, url: String) {
    ctx.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("Jam link", url))
    Toast.makeText(ctx, "Link copied", Toast.LENGTH_SHORT).show()
}

private fun joined(live: Jam.Session) =
    if (live.guests.isEmpty()) "Nobody has joined yet. Guests need to be on the same Wi-Fi as this phone." else "${people(live.guests.size)}: ${live.guests.joinToString()}"

/** The host's side of a Jam: its link while it runs, and its rules, which apply as they change. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JamSheet(onDismiss: () -> Unit) {
    if (isGlass) return GlassJamSheet(onDismiss)
    val session by Jam.session.collectAsStateWithLifecycle()
    val s by Jam.settings.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var error by remember { mutableStateOf<String?>(null) }
    var name by remember { mutableStateOf(s.name) }
    val live = session
    ModalBottomSheet(onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = Elevated) {
        Column(Modifier.padding(horizontal = 24.dp).padding(bottom = 24.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(if (live == null) "Start a Jam" else "Your Jam", style = MaterialTheme.typography.titleLarge)
            if (live == null) Text("Friends on your Wi-Fi open a link and pick songs for your queue. They don't need the app.", style = MaterialTheme.typography.bodySmall)
            else {
                Text(live.url, style = MaterialTheme.typography.bodyLarge, color = AccentInk)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        { shareJam(ctx, live.url) },
                        Modifier.weight(1f).heightIn(min = 48.dp), colors = accentButton,
                    ) {
                        Icon(Icons.Rounded.Share, null, Modifier.size(18.dp))
                        Text("Share", Modifier.padding(start = 8.dp), color = LocalContentColor.current, style = MaterialTheme.typography.labelLarge)
                    }
                    Button(
                        { copyJam(ctx, live.url) },
                        Modifier.weight(1f).heightIn(min = 48.dp), colors = ButtonDefaults.buttonColors(containerColor = Tile, contentColor = Ink),
                    ) {
                        Icon(Icons.Rounded.ContentCopy, null, Modifier.size(18.dp))
                        Text("Copy", Modifier.padding(start = 8.dp), color = LocalContentColor.current, style = MaterialTheme.typography.labelLarge)
                    }
                }
                Text(joined(live), style = MaterialTheme.typography.bodySmall)
            }

            OutlinedTextField(
                name, { name = it.take(30); Jam.update(s.copy(name = name.trim().ifEmpty { "Jam" })) }, Modifier.fillMaxWidth(), singleLine = true, colors = fieldColors,
                label = { Text("Jam name") }, keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
            )
            Row(Modifier.fillMaxWidth().clickable { Jam.update(s.copy(canAdd = !s.canAdd)) }, verticalAlignment = Alignment.CenterVertically) {
                Text("Guests can add songs", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                Switch(s.canAdd, { Jam.update(s.copy(canAdd = it)) }, colors = SwitchDefaults.colors(checkedTrackColor = Accent))
            }
            if (s.canAdd) {
                Column {
                    Row {
                        Text("Songs each guest can have waiting", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                        Text(if (s.maxPerGuest == 0) "No limit" else "${s.maxPerGuest}", style = MaterialTheme.typography.bodyLarge, color = AccentInk)
                    }
                    // 1 to 10, and one notch further for no limit.
                    Slider(
                        if (s.maxPerGuest == 0) 11f else s.maxPerGuest.toFloat(), { v -> Jam.update(s.copy(maxPerGuest = Math.round(v).let { if (it > 10) 0 else it })) },
                        valueRange = 1f..11f, steps = 9, colors = SliderDefaults.colors(thumbColor = Accent, activeTrackColor = Accent),
                    )
                }
                Text("Guests' songs play", style = MaterialTheme.typography.bodyLarge)
                Column {
                    JamOrder.entries.forEach { o ->
                        Row(Modifier.fillMaxWidth().clickable { Jam.update(s.copy(order = o)) }, verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(s.order == o, { Jam.update(s.copy(order = o)) })
                            Text(o.label, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }
            Text("Guests' votes it takes to skip a song", style = MaterialTheme.typography.bodyLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SkipVotes.entries.forEach { v -> Chip(v.label, s.skip == v) { Jam.update(s.copy(skip = v)) } }
            }

            error?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
            if (live == null) Button({ scope.launch { error = Jam.start() } }, Modifier.fillMaxWidth().heightIn(min = 52.dp), colors = accentButton) {
                Text("Start Jam", color = LocalContentColor.current, style = MaterialTheme.typography.titleMedium)
            } else TextButton({ Jam.stop(); onDismiss() }, Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text("End Jam", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun GlassJamSheet(onDismiss: () -> Unit) {
    val session by Jam.session.collectAsStateWithLifecycle()
    val s by Jam.settings.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var error by remember { mutableStateOf<String?>(null) }
    var name by remember { mutableStateOf(s.name) }
    val live = session
    val wide = LocalConfiguration.current.run { screenWidthDp > maxOf(screenHeightDp, 560) || screenWidthDp >= 600 } // not in half a phone's screen
    GlassSheet(onDismiss) {
        val p = LocalPalette.current
        // The title scrolls too: on a phone on its side there's only room for the field over the keyboard.
        Column(Modifier.verticalScroll(rememberScrollState())) { SheetHead(if (live == null) "Start a Jam" else "Your Jam", onDismiss); Column(Modifier.padding(horizontal = 22.dp).padding(bottom = 22.dp), Arrangement.spacedBy(18.dp)) {
            if (live == null) Text("Friends on your Wi-Fi open a link and pick songs for your queue. They don't need the app.", style = glassText(15f, color = p.text2, leading = 1.3f))
            else {
                val code = remember(live.url) { qrCode(live.url) }
                val card = @Composable { if (code != null) QrCard(code, if (wide) 150.dp else 190.dp) }
                val link: @Composable (Modifier) -> Unit = { m ->
                    Column(m, Arrangement.spacedBy(12.dp), if (wide) Alignment.Start else Alignment.CenterHorizontally) {
                        SelectionContainer { Text(live.url, style = glassText(16f, 600), textAlign = if (wide) TextAlign.Start else TextAlign.Center) }
                        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
                            SheetButton(GlassIcons.Share, "Share", Accent, OnAccent, Modifier.weight(1f)) { shareJam(ctx, live.url) }
                            SheetButton(GlassIcons.Copy, "Copy", p.fill, p.text, Modifier.weight(1f)) { copyJam(ctx, live.url) }
                        }
                        Text(joined(live), style = glassText(14f, color = p.text2, leading = 1.3f), textAlign = if (wide) TextAlign.Start else TextAlign.Center)
                    }
                }
                if (wide) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(20.dp), Alignment.CenterVertically) { card(); link(Modifier.weight(1f)) }
                else Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(14.dp), Alignment.CenterHorizontally) { card(); link(Modifier.fillMaxWidth()) }
            }
            OutlinedTextField(
                name, { name = it.take(30); Jam.update(s.copy(name = name.trim().ifEmpty { "Jam" })) }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Jam name", color = LocalContentColor.current) },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
            )
            Row(Modifier.fillMaxWidth().heightIn(min = 44.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                Text("Guests can add songs", Modifier.weight(1f).pointerInput(s) { detectTapGestures { Jam.update(s.copy(canAdd = !s.canAdd)) } }.padding(vertical = 10.dp).clearAndSetSemantics {}, style = glassText(17f))
                GlassSwitch(s.canAdd, { Jam.update(s.copy(canAdd = it)) }, label = "Guests can add songs")
            }
            if (s.canAdd) {
                val limit = if (s.maxPerGuest == 0) "No limit" else "${s.maxPerGuest}"
                Rule()
                Column {
                    Row(Modifier.padding(bottom = 6.dp).clearAndSetSemantics {}, Arrangement.spacedBy(12.dp)) {
                        Text("Songs each guest can have waiting", Modifier.weight(1f), style = glassText(17f))
                        Text(limit, style = glassText(17f, 600, p.accent))
                    }
                    // 1 to 10, and one notch further for no limit.
                    GlassSlider(
                        if (s.maxPerGuest == 0) 11f else s.maxPerGuest.toFloat(), { v -> Jam.update(s.copy(maxPerGuest = v.roundToInt().let { if (it > 10) 0 else it })) },
                        Modifier.semantics { stateDescription = limit }, 1f..11f, 9, label = "Songs each guest can have waiting",
                    )
                }
                Rule()
                Column {
                    Text("Guests' songs play", Modifier.padding(bottom = 4.dp).semantics { heading() }, style = glassText(15f, 600, p.text2))
                    JamOrder.entries.forEach { o ->
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).selectable(s.order == o, role = Role.RadioButton) { Jam.update(s.copy(order = o)) }.heightIn(min = 46.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(o.label, Modifier.weight(1f), style = glassText(17f))
                            if (s.order == o) Glyph(GlassIcons.Check, 18.dp, p.accent)
                        }
                    }
                }
            }
            Rule()
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("Guests' votes it takes to skip a song", Modifier.semantics { heading() }, style = glassText(15f, 600, p.text2))
                Segments(SkipVotes.entries.map { it.label }, s.skip.ordinal) { Jam.update(s.copy(skip = SkipVotes.entries[it])) }
            }
            error?.let { Text(it, style = glassText(15f, color = p.danger)) }
            if (live == null) SheetButton(null, "Start Jam", Accent, OnAccent, Modifier.fillMaxWidth()) { scope.launch { error = Jam.start() } }
            else SheetButton(null, "End Jam", p.fill, p.danger, Modifier.fillMaxWidth()) { Jam.stop(); onDismiss() }
        } }
    }
}

@Composable
private fun SheetButton(icon: ImageVector?, text: String, fill: Color, ink: Color, modifier: Modifier, onClick: () -> Unit) = CapsuleButton(onClick, modifier.heightIn(min = 50.dp), true, fill, ink) {
    if (icon != null) Glyph(icon, 18.dp, ink, Modifier.padding(end = 8.dp))
    Text(text, style = glassText(17f, 600, ink), maxLines = 1, overflow = TextOverflow.Ellipsis)
}

/** Black on white in both modes, with the margin around it that a camera needs. */
@Composable
private fun QrCard(code: Array<BooleanArray>, side: Dp) = Canvas(
    Modifier.clip(RoundedCornerShape(22.dp)).background(Color.White).padding(18.dp).size(side).semantics { contentDescription = "QR code of the Jam's link" },
) {
    val cell = size.width / code.size
    // A hair wider than the cell, so no seam shows between two.
    code.forEachIndexed { y, row -> row.forEachIndexed { x, on -> if (on) drawRect(Color.Black, Offset(x * cell, y * cell), Size(cell + .5f, cell + .5f)) } }
}

/**
 * [text] as a QR code, true where it's dark; null past 53 bytes, far more than a Jam's link takes. Always version 3, level L
 * and mask 0: one block, and a mask that any reader takes even where another would be a little easier on it.
 */
internal fun qrCode(text: String): Array<BooleanArray>? {
    val bytes = text.toByteArray().map { it.toInt() and 255 }
    if (bytes.size > 53) return null
    // The mode is half a byte, so the length and all that follows sit across two.
    val words = IntArray(70)
    (listOf(bytes.size) + bytes).forEachIndexed { i, b -> words[i] = words[i] or (b shr 4); words[i + 1] = (b and 15) shl 4 }
    words[0] = words[0] or 0x40
    for (i in bytes.size + 2 until 55) words[i] = if ((i - bytes.size) % 2 == 0) 0xEC else 0x11
    // Reed-Solomon: the remainder of dividing by the product of (x + 2^i) in GF(256).
    fun mul(a: Int, b: Int): Int = if (b == 0) 0 else (if (b and 1 == 1) a else 0) xor mul((a shl 1).let { if (it > 255) it xor 0x11D else it }, b shr 1)
    var divisor = intArrayOf(1)
    var root = 1
    repeat(15) { val d = divisor; divisor = IntArray(d.size + 1) { i -> d.getOrElse(i) { 0 } xor mul(d.getOrElse(i - 1) { 0 }, root) }; root = mul(root, 2) }
    val rest = words.copyOf()
    for (i in 0 until 55) { val f = rest[i]; divisor.forEachIndexed { j, d -> rest[i + j] = rest[i + j] xor mul(d, f) } }
    rest.copyInto(words, 55, 55)

    val n = 29
    val dark = Array(n) { BooleanArray(n) }
    val taken = Array(n) { BooleanArray(n) }
    fun set(x: Int, y: Int, on: Boolean) { if (x in 0 until n && y in 0 until n) { dark[y][x] = on; taken[y][x] = true } }
    fun rings(cx: Int, cy: Int, r: Int, light: Set<Int>) { for (dy in -r..r) for (dx in -r..r) set(cx + dx, cy + dy, max(abs(dx), abs(dy)) !in light) }
    for (i in 0 until n) { set(6, i, i % 2 == 0); set(i, 6, i % 2 == 0) }
    rings(3, 3, 4, setOf(2, 4)); rings(n - 4, 3, 4, setOf(2, 4)); rings(3, n - 4, 4, setOf(2, 4))
    rings(22, 22, 2, setOf(1))
    // Level L with mask 0, twice.
    for (i in 0..14) {
        val on = 0x77C4 shr i and 1 == 1
        if (i < 6) set(8, i, on) else if (i < 8) set(8, i + 1, on) else if (i == 8) set(7, 8, on) else set(14 - i, 8, on)
        if (i < 8) set(n - 1 - i, 8, on) else set(8, n - 15 + i, on)
    }
    set(8, n - 8, true)
    // Up and down in columns two wide from the right, past the timing column.
    var bit = 0
    for (c in listOf(28, 26, 24, 22, 20, 18, 16, 14, 12, 10, 8, 5, 3, 1)) for (v in 0 until n) for (x in listOf(c, c - 1)) {
        val y = if ((c + 1) and 2 == 0) n - 1 - v else v
        if (taken[y][x]) continue
        dark[y][x] = (bit < 560 && words[bit / 8] shr (7 - bit % 8) and 1 == 1) != ((x + y) % 2 == 0)
        bit++
    }
    return dark
}

// ---- joining --------------------------------------------------------------------------------

/** Asks for a Jam's link and opens it. */
@Composable
fun JoinJam(onDone: () -> Unit) {
    val nav = LocalNav.current
    var link by remember { mutableStateOf("") }
    val base = jamBase(link)
    fun join() {
        if (base == null) return
        onDone()
        nav.go(Route.Jam(base))
    }
    AlertDialog(
        onDismissRequest = onDone,
        containerColor = Elevated,
        title = { Text("Join a Jam") },
        text = {
            OutlinedTextField(
                link, { link = it }, Modifier.fillMaxWidth(), singleLine = true, colors = fieldColors,
                placeholder = { Text("Paste the Jam link") }, isError = link.isNotBlank() && base == null,
                supportingText = {
                    val wrong = link.isNotBlank() && base == null
                    Text(if (wrong) "That isn't a Jam link" else "The host shares it from their player. You need to be on the same Wi-Fi.", color = if (isGlass && wrong) Danger else Color.Unspecified)
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go), keyboardActions = KeyboardActions(onGo = { join() }),
            )
        },
        confirmButton = { TextButton(::join, enabled = base != null) { Text("Join", color = if (base != null) AccentInk else Faint) } },
        dismissButton = { TextButton(onDone) { Text("Cancel", color = Sub) } },
    )
}

private class JamError(val code: Int, message: String) : IOException(message)

/** The id each Jam's host gave this phone, so leaving the page and coming back is the same guest. */
private val guestIds = HashMap<String, String>()

private suspend fun jamCall(base: String, path: String, post: Boolean, params: List<Pair<String, String?>>): JSONObject = withContext(Dispatchers.IO) {
    val url = "$base/$path".toHttpUrl().newBuilder().apply { params.forEach { (k, v) -> if (v != null) addQueryParameter(k, v) } }.build()
    val req = Request.Builder().url(url).apply { if (post) post(ByteArray(0).toRequestBody()) }.build()
    App.it.api.http.newCall(req).execute().use { r ->
        val o = runCatching { JSONObject(r.body!!.string()) }.getOrElse { JSONObject() }
        if (!r.isSuccessful) throw JamError(r.code, o.optString("error").ifEmpty { "Something went wrong" })
        o
    }
}

@Composable
private fun JamCover(base: String, id: String?, size: Dp) = AsyncImage(
    model = id?.let { "$base/cover/".toHttpUrl().newBuilder().addPathSegment(it).build().toString() }, contentDescription = null, contentScale = ContentScale.Crop,
    modifier = Modifier.size(size).clip(coverShape(4.dp, size < 60.dp)).background(Elevated),
)

@Composable
private fun JamRow(base: String, song: Song, by: String?, trailing: @Composable () -> Unit = {}) = Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
    JamCover(base, song.coverArt, 48.dp)
    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
        Text(song.title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(if (by != null) "${song.artist} · Added by $by" else song.artist, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
    trailing()
}

/** A guest's side of the Jam at [base], whichever style draws it: who they are there, what the host last said, and what they ask of it. */
private class JamGuest(val base: String, private val scope: CoroutineScope, private val ctx: Context, name: MutableState<String>, q: MutableState<String>) {
    var id by mutableStateOf(guestIds[base])
    var state by mutableStateOf<JamState?>(null)
    var problem by mutableStateOf<String?>(null)
    var ended by mutableStateOf(false)
    var name by name
    var q by q
    var results by mutableStateOf(emptyList<Song>())

    private suspend fun call(path: String, post: Boolean = false, vararg params: Pair<String, String?>) = jamCall(base, path, post, listOf("g" to id) + params)

    suspend fun refresh() {
        try {
            state = JamState.from(call("state"))
            problem = null
        } catch (e: JamError) {
            if (e.code == 401) { guestIds.remove(base); id = null } else if (e.code == 403) ended = true else problem = e.message
        } catch (_: IOException) {
            problem = "Can't reach the host. Are you on the same Wi-Fi?"
        }
    }

    /** Something the guest asked for: the host's answer shows as it is, and the page catches up at once. */
    fun act(path: String, done: String? = null, vararg params: Pair<String, String?>) = scope.launch {
        val said = try {
            call(path, true, *params)
            done
        } catch (e: IOException) {
            if (e is JamError) e.message else "Can't reach the host"
        }
        said?.let { Toast.makeText(ctx, it, Toast.LENGTH_SHORT).show() }
        refresh()
    }

    fun join() = scope.launch {
        try {
            val g = jamCall(base, "join", true, listOf("name" to name)).getString("id")
            guestIds[base] = g
            id = g
        } catch (e: IOException) {
            problem = if (e is JamError) e.message else "Can't reach the host. Are you on the same Wi-Fi?"
        }
    }

    suspend fun search() {
        if (q.isBlank() || id == null) { results = emptyList(); return }
        delay(300)
        try {
            results = call("search", false, "q" to q.trim()).list("songs").map(Song::from)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
    }
}

@Composable
private fun rememberJamGuest(base: String): JamGuest {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val name = rememberSaveable { mutableStateOf(displayName()) }
    val q = rememberSaveable { mutableStateOf("") }
    val g = remember { JamGuest(base, scope, ctx, name, q) }
    // Only from the page in front: Liquid Glass keeps the one under it, and a guest who left would still count.
    val front = LocalFront.current
    LaunchedEffect(g.id, g.ended, front) {
        while (front && g.id != null && !g.ended) {
            g.refresh()
            delay(2_500)
        }
    }
    LaunchedEffect(g.q, g.id) { g.search() }
    return g
}

/** Where the host's song is, running on between polls while it plays. */
@Composable
private fun jamPosition(st: JamState): State<Long> = produceState(st.positionMs, st.positionMs, st.playing, st.now?.song?.id) {
    val since = SystemClock.elapsedRealtime()
    value = st.positionMs
    while (st.playing) {
        value = st.positionMs + SystemClock.elapsedRealtime() - since
        delay(500)
    }
}

private val JamState.who get() = "You are $you · ${people(guests.size)}" + if (guests.size > 1) ": ${guests.joinToString()}" else ""
private val JamState.full get() = maxPerGuest > 0 && mine >= maxPerGuest
private val JamState.vote get() = "${if (voted) "You voted to skip" else "Vote to skip"} · $votes of $votesNeeded"
/** Why nothing can be added now, or null. */
private val JamState.closed get() = if (!canAdd) "The host turned off adding songs for now." else if (full) "You have $mine of $maxPerGuest songs waiting. Add more once one has played." else null

/** Someone else's Jam, from the guest's side: what's playing there, what's next, and a search of the host's library to add from. */
@Composable
fun JamScreen(base: String) {
    val g = rememberJamGuest(base)
    if (isGlass) return GlassJam(g)
    val st = g.state
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 16.dp)) {
        item("title") {
            BackTitle(st?.name ?: "Join a Jam")
        }
        when {
            g.ended -> item { Text("This Jam has ended. Ask the host for a new link.", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 24.dp)) }
            g.id == null -> item("join") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("At ${base.toHttpUrl().run { "$host:$port" }}. Your name shows next to the songs you add.", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        g.name, { g.name = it.take(24) }, Modifier.fillMaxWidth(), singleLine = true, colors = fieldColors, label = { Text("Your name") },
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Go), keyboardActions = KeyboardActions(onGo = { g.join() }),
                    )
                    g.problem?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
                    Button({ g.join() }, Modifier.fillMaxWidth().heightIn(min = 52.dp), enabled = g.name.isNotBlank(), colors = accentButton) {
                        Text("Join", color = LocalContentColor.current, style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
            st == null -> item { g.problem?.let { ErrorText(it) } ?: Loading() }
            else -> {
                item("now") {
                    Column {
                        Text(st.who, style = MaterialTheme.typography.bodySmall)
                        g.problem?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 4.dp)) }
                        val now = st.now
                        Row(
                            Modifier.padding(top = 12.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Surface).padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (now == null) Text("Nothing is playing. Add a song to start.", style = MaterialTheme.typography.bodySmall)
                            else {
                                JamCover(base, now.song.coverArt, 88.dp)
                                Column(Modifier.weight(1f).padding(start = 14.dp)) {
                                    Text(now.song.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(now.song.artist, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    now.by?.let { Text("Added by $it", style = MaterialTheme.typography.bodySmall, color = AccentInk, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                    val pos by jamPosition(st)
                                    val dur = now.song.duration * 1000f
                                    LinearProgressIndicator(
                                        { if (dur > 0) (pos / dur).coerceIn(0f, 1f) else 0f }, Modifier.padding(top = 10.dp).fillMaxWidth(),
                                        color = Ink, trackColor = Ink.copy(alpha = .2f), drawStopIndicator = {},
                                    )
                                }
                            }
                        }
                        if (st.votesNeeded > 0 && now != null) Button(
                            { g.act("skip") }, Modifier.padding(top = 12.dp).fillMaxWidth().heightIn(min = 48.dp), enabled = !st.voted,
                            colors = ButtonDefaults.buttonColors(containerColor = Tile, contentColor = Ink, disabledContainerColor = Tile, disabledContentColor = Sub),
                        ) {
                            Text(st.vote, color = LocalContentColor.current, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
                val queued = st.queue.map { it.song.id }.toSet()
                item("search") {
                    Column {
                        Text("Add a song", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 28.dp, bottom = 8.dp))
                        OutlinedTextField(
                            g.q, { g.q = it }, Modifier.fillMaxWidth(), singleLine = true, colors = fieldColors, placeholder = { Text("Search the host's songs") },
                            leadingIcon = { Icon(Icons.Rounded.Search, null) }, keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            trailingIcon = { if (g.q.isNotEmpty()) IconButton({ g.q = "" }) { Icon(Icons.Rounded.Close, "Clear") } },
                        )
                        st.closed?.let { Text(it, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp)) }
                    }
                }
                items(g.results, key = { "hit:${it.id}" }) { s ->
                    JamRow(base, s, null) {
                        val added = s.id in queued
                        TextButton({ g.act("add", "Added ${s.title}", "id" to s.id) }, enabled = st.closed == null && !added) {
                            Text(if (added) "Added" else "Add", color = if (st.closed == null && !added) AccentInk else Faint, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
                item("next") { Text("Up next", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 28.dp, bottom = 8.dp)) }
                if (st.queue.isEmpty()) item { Text("Nothing queued yet.", style = MaterialTheme.typography.bodySmall) }
                items(st.queue, key = { "q:${it.index}:${it.song.id}" }) { x: JamSong ->
                    JamRow(base, x.song, x.by) {
                        if (x.by == st.you) IconButton({ g.act("remove", null, "index" to "${x.index}", "id" to x.song.id) }) { Icon(Icons.Rounded.Close, "Remove", tint = Sub) }
                    }
                }
            }
        }
        item("end") { BottomSpacer() }
    }
}

@Composable
private fun GlassJam(g: JamGuest) {
    val p = LocalPalette.current
    val st = g.state
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    GlassPage(st?.name ?: "Join a Jam", list) {
        when {
            g.ended -> item("ended") { Empty("This Jam has ended", "Ask the host for a new link.", GlassIcons.People) }
            g.id == null -> item("join") {
                Column(Modifier.inPage().widthIn(max = 480.dp).padding(top = 10.dp), Arrangement.spacedBy(16.dp)) {
                    Text("At ${g.base.toHttpUrl().run { "$host:$port" }}. Your name shows next to the songs you add.", style = glassText(16f, color = p.text2, leading = 1.3f))
                    OutlinedTextField(
                        g.name, { g.name = it.take(24) }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Your name", color = LocalContentColor.current) },
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Go), keyboardActions = KeyboardActions(onGo = { g.join() }),
                    )
                    g.problem?.let { Text(it, style = glassText(15f, color = p.danger)) }
                    Button({ g.join() }, Modifier.fillMaxWidth().heightIn(min = 50.dp), enabled = g.name.isNotBlank(), colors = accentButton) { Text("Join", color = LocalContentColor.current, style = glassText(17f, 600)) }
                }
            }
            st == null -> item("wait") { g.problem?.let { Empty("No answer", it, GlassIcons.Offline) } ?: Waiting() }
            else -> {
                item("now") {
                    Column(Modifier.fillMaxWidth().inPage().padding(top = 4.dp), Arrangement.spacedBy(12.dp)) {
                        Text(st.who, style = glassText(15f, color = p.text2, leading = 1.3f))
                        g.problem?.let { Text(it, style = glassText(15f, color = p.danger)) }
                        val now = st.now
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(p.raised).padding(14.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
                            if (now == null) Text("Nothing is playing. Add a song to start.", style = glassText(15f, color = p.text2))
                            else {
                                JamCover(g.base, now.song.coverArt, 84.dp)
                                Column(Modifier.weight(1f)) {
                                    Text(now.song.title, style = glassText(18f, 700), maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Text(now.song.artist, style = glassText(15.5f, color = p.text2), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    now.by?.let { Text("Added by $it", style = glassText(13.5f, color = p.accent), maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                    val pos by jamPosition(st)
                                    LinearProgressIndicator({ played(pos, now.song.duration * 1000f) }, Modifier.padding(top = 10.dp).fillMaxWidth(), color = p.text)
                                }
                            }
                        }
                        if (st.votesNeeded > 0 && now != null) CapsuleButton({ g.act("skip") }, Modifier.fillMaxWidth().heightIn(min = 48.dp), !st.voted, p.fill, if (st.voted) p.text2 else p.accent) {
                            if (!st.voted) Glyph(GlassIcons.Next, 20.dp, p.accent, Modifier.padding(end = 8.dp))
                            Text(st.vote, style = glassText(16f, 600))
                        }
                    }
                }
                item("search") {
                    Column {
                        GlassSection("Add a song")
                        OutlinedTextField(
                            // Up to the top as it's typed in, or the keyboard would be over what it finds.
                            g.q, { g.q = it }, Modifier.fillMaxWidth().inPage().onFocusChanged { if (it.isFocused) scope.launch { list.animateScrollToItem(2) } }, singleLine = true,
                            placeholder = { Text("Search the host's songs") }, leadingIcon = { Icon(Icons.Rounded.Search, null, Modifier.size(20.dp)) }, keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            trailingIcon = { if (g.q.isNotEmpty()) IconButton({ g.q = "" }) { Icon(Icons.Rounded.Close, "Clear", Modifier.size(16.dp)) } },
                        )
                        st.closed?.let { Text(it, Modifier.inPage().padding(top = 8.dp), style = glassText(14f, color = p.text2, leading = 1.3f)) }
                    }
                }
                val queued = st.queue.map { it.song.id }.toSet()
                items(g.results, key = { "hit:${it.id}" }) { s ->
                    GlassJamRow(g.base, s, null) {
                        val added = s.id in queued
                        val can = st.closed == null && !added
                        Box(Modifier.heightIn(min = 44.dp).tap("${if (added) "Added" else "Add"} ${s.title}", enabled = can) { g.act("add", "Added ${s.title}", "id" to s.id) }, Alignment.Center) {
                            Text(if (added) "Added" else "Add", Modifier.clip(CircleShape).background(if (added) Color.Transparent else p.fill).padding(horizontal = 14.dp, vertical = 6.dp), style = glassText(15f, 600, if (can) p.accent else p.text2))
                        }
                    }
                }
                item("next") { GlassSection("Up next") }
                if (st.queue.isEmpty()) item("none") { Text("Nothing queued yet.", Modifier.inPage(), style = glassText(15f, color = p.text2)) }
                items(st.queue, key = { "q:${it.index}:${it.song.id}" }) { x ->
                    GlassJamRow(g.base, x.song, x.by) {
                        if (x.by == st.you) Box(Modifier.size(44.dp).tap("Remove ${x.song.title}", mark = HeldDisc) { g.act("remove", null, "index" to "${x.index}", "id" to x.song.id) }, Alignment.Center) { Glyph(GlassIcons.Close, 15.dp, p.text2) }
                    }
                }
            }
        }
        item("keyboard") { Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.ime)) }
    }
}

@Composable
private fun GlassJamRow(base: String, song: Song, by: String?, trailing: @Composable () -> Unit) = Column(Modifier.fillMaxWidth().inPage()) {
    Row(Modifier.fillMaxWidth().heightIn(min = 60.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        JamCover(base, song.coverArt, 46.dp)
        Column(Modifier.weight(1f).padding(vertical = 4.dp)) {
            Text(song.title, style = glassText(16f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(if (by != null) "${song.artist} · Added by $by" else song.artist, style = glassText(13.5f, color = LocalPalette.current.text2), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        trailing()
    }
    Rule(58.dp)
}
