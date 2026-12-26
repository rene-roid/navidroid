package xyz.yuuki.navidroid.ui

import xyz.yuuki.navidroid.LISTENING
import xyz.yuuki.navidroid.SPOTLIGHT
import androidx.compose.ui.graphics.lerp
import xyz.yuuki.navidroid.ui.glass.listColumns
import xyz.yuuki.navidroid.ui.glass.FocusMark
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.app.usage.NetworkStats
import android.app.usage.NetworkStatsManager
import android.net.ConnectivityManager
import android.os.Process
import java.util.Calendar
import android.os.Build
import android.text.format.DateUtils
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.core.graphics.drawable.toBitmap
import coil3.compose.AsyncImage
import org.json.JSONObject
import java.io.File
import xyz.yuuki.navidroid.Song
import xyz.yuuki.navidroid.Streamed
import xyz.yuuki.navidroid.s
import xyz.yuuki.navidroid.tile
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import xyz.yuuki.navidroid.R
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.ui.semantics.heading
import xyz.yuuki.navidroid.ui.glass.LocalBeside
import xyz.yuuki.navidroid.ui.glass.LocalFront
import xyz.yuuki.navidroid.ui.glass.readable
import xyz.yuuki.navidroid.ui.glass.glassText
import xyz.yuuki.navidroid.ui.glass.behindControls
import xyz.yuuki.navidroid.ui.glass.Rule
import xyz.yuuki.navidroid.ui.glass.GlassButton
import xyz.yuuki.navidroid.ui.glass.Button
import androidx.compose.material3.ButtonDefaults
import xyz.yuuki.navidroid.ui.glass.CircularProgressIndicator
import xyz.yuuki.navidroid.ui.glass.DropdownMenu
import xyz.yuuki.navidroid.ui.glass.DropdownMenuItem
import xyz.yuuki.navidroid.ui.glass.HorizontalDivider
import xyz.yuuki.navidroid.ui.glass.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import xyz.yuuki.navidroid.ui.glass.IconButton
import xyz.yuuki.navidroid.ui.glass.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import xyz.yuuki.navidroid.ui.glass.OutlinedButton
import xyz.yuuki.navidroid.ui.glass.TextField
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import xyz.yuuki.navidroid.HOME_SECTIONS
import xyz.yuuki.navidroid.homeOrder
import androidx.compose.material3.OutlinedTextFieldDefaults
import xyz.yuuki.navidroid.ui.glass.Slider
import androidx.compose.material3.SliderDefaults
import xyz.yuuki.navidroid.ui.glass.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import xyz.yuuki.navidroid.ui.glass.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.exoplayer.offline.Download
import coil3.imageLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import xyz.yuuki.navidroid.GainMode
import xyz.yuuki.navidroid.Playback
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.ExperimentalMaterial3Api
import xyz.yuuki.navidroid.ui.glass.ModalBottomSheet
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import androidx.compose.material.icons.rounded.SwapHoriz
import java.util.UUID
import xyz.yuuki.navidroid.Account
import xyz.yuuki.navidroid.DEFAULT_ACCOUNT
import xyz.yuuki.navidroid.Prefs
import xyz.yuuki.navidroid.accountLabel
import xyz.yuuki.navidroid.ApiException
import xyz.yuuki.navidroid.Probe
import xyz.yuuki.navidroid.networkReason
import xyz.yuuki.navidroid.probeAddress
import xyz.yuuki.navidroid.Api
import xyz.yuuki.navidroid.App
import xyz.yuuki.navidroid.song
import xyz.yuuki.navidroid.ui.glass.AlertDialog
import xyz.yuuki.navidroid.ui.glass.Empty
import xyz.yuuki.navidroid.ui.glass.GlassIcons
import xyz.yuuki.navidroid.ui.glass.GlassLook
import xyz.yuuki.navidroid.ui.glass.GlassPage
import xyz.yuuki.navidroid.ui.glass.Group
import xyz.yuuki.navidroid.ui.glass.GroupFoot
import xyz.yuuki.navidroid.ui.glass.GroupTitle
import xyz.yuuki.navidroid.ui.glass.LocalPalette
import xyz.yuuki.navidroid.ui.glass.RadioButton
import xyz.yuuki.navidroid.ui.glass.SettingsColumn
import xyz.yuuki.navidroid.ui.glass.Slice
import xyz.yuuki.navidroid.ui.glass.Waiting
import xyz.yuuki.navidroid.ui.glass.columns
import xyz.yuuki.navidroid.ui.glass.glassAurora
import xyz.yuuki.navidroid.ui.glass.glassDefault
import xyz.yuuki.navidroid.ui.glass.glassSupported
import xyz.yuuki.navidroid.ui.glass.grid
import xyz.yuuki.navidroid.ui.glass.isGlass
import xyz.yuuki.navidroid.ui.glass.marked
import xyz.yuuki.navidroid.ui.glass.resetGlass
import xyz.yuuki.navidroid.ui.glass.rowRule

val fieldColors @Composable get() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = Surface, unfocusedContainerColor = Surface, disabledContainerColor = Surface,
    focusedBorderColor = Accent, unfocusedBorderColor = Color.Transparent, cursorColor = Accent,
    focusedLabelColor = Accent, unfocusedLabelColor = Sub, focusedLeadingIconColor = Accent, unfocusedLeadingIconColor = Sub,
    focusedTrailingIconColor = Sub, unfocusedTrailingIconColor = Sub, focusedSupportingTextColor = Faint, unfocusedSupportingTextColor = Faint,
)

internal val fieldShape = RoundedCornerShape(14.dp)

/**
 * [fieldColors] for a field with a floating label. Those are filled TextFields: an outlined one lifts the label onto its
 * top border, which on a filled box with no border to notch looks cut in half.
 */
private val labelFieldColors @Composable get() = fieldColors.copy(focusedIndicatorColor = Color.Transparent, disabledIndicatorColor = Color.Transparent)

/** Something that went well, in a green that can be read. */
private val Good @Composable get() = if (isGlass) readable(Green, LocalPalette.current.dark) else Green

/**
 * A line of text to fill in under a floating [label]. [inCard]: a row of a [FieldCard] in Liquid Glass, which has the background.
 */
@Composable
private fun FormField(
    value: String, onValueChange: (String) -> Unit, label: String, icon: ImageVector, modifier: Modifier = Modifier, enabled: Boolean = true, inCard: Boolean = true, keys: KeyboardOptions, onGo: () -> Unit = {},
    secret: Boolean = false, supportingText: (@Composable () -> Unit)? = null, trailingIcon: (@Composable () -> Unit)? = null,
) {
    val name = @Composable { StateText(label) }
    val lead = @Composable { Icon(icon, null, if (isGlass) Modifier.size(20.dp) else Modifier) }
    val hidden = if (secret) PasswordVisualTransformation() else VisualTransformation.None
    val actions = KeyboardActions(onGo = { onGo() })
    if (!isGlass || !inCard) return TextField(
        value, onValueChange, modifier.fillMaxWidth(), shape = fieldShape, colors = labelFieldColors, enabled = enabled, singleLine = true, label = name, leadingIcon = lead, trailingIcon = trailingIcon,
        supportingText = supportingText, visualTransformation = hidden, keyboardOptions = keys, keyboardActions = actions,
    )
    val p = LocalPalette.current
    val none = Color.Transparent
    androidx.compose.material3.TextField(
        value, onValueChange, modifier.fillMaxWidth(), enabled, textStyle = glassText(17f), singleLine = true, label = name, leadingIcon = lead, trailingIcon = trailingIcon,
        supportingText = supportingText, visualTransformation = hidden, keyboardOptions = keys, keyboardActions = actions,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = none, unfocusedContainerColor = none, disabledContainerColor = none, focusedIndicatorColor = none, unfocusedIndicatorColor = none, disabledIndicatorColor = none,
            focusedLabelColor = p.text2, unfocusedLabelColor = p.text2, cursorColor = p.accent, focusedLeadingIconColor = p.text2, unfocusedLeadingIconColor = p.text2,
        ),
    )
}

/** Holds the fields of a form: one card in Liquid Glass, nothing in Classic, where each field is its own box. */
@Composable
private fun FieldCard(content: @Composable () -> Unit) = if (isGlass) Column(Modifier.fillMaxWidth().clip(CardShape).background(cardColor)) { content() } else content()

private val CardShape = RoundedCornerShape(24.dp)
private val cardColor @Composable get() = LocalPalette.current.run { if (dark) fill else bg.copy(alpha = .82f) }

/** A server address being typed and what answered at it; [result] is null while it is blank or being checked. */
internal class ServerField {
    var text by mutableStateOf("")
    var result by mutableStateOf<Pair<String, Probe>?>(null)
    var retries by mutableIntStateOf(0)

    /** The address to save, once a server answered there. */
    val found get() = result?.takeIf { it.second is Probe.Found }?.first
}

/** An address field that asks the address what it is as you type; [found] words the good news from the server's name. */
@Composable
internal fun ProbeField(
    f: ServerField, label: String, modifier: Modifier = Modifier, enabled: Boolean = true, hint: String = "", inCard: Boolean = false,
    none: String = "No Subsonic server here", found: (String) -> String = { it }, onGo: () -> Unit = {},
) {
    LaunchedEffect(f.text, f.retries) {
        f.result = null
        if (f.text.isBlank()) return@LaunchedEffect
        delay(400)
        f.result = withContext(Dispatchers.IO) { probeAddress(f.text) }
    }
    val r = f.result
    FormField(
        f.text, { f.text = it }, label, Icons.Rounded.Dns, modifier, enabled, inCard,
        KeyboardOptions(keyboardType = KeyboardType.Uri, capitalization = KeyboardCapitalization.None, autoCorrectEnabled = false, imeAction = ImeAction.Go), onGo,
        trailingIcon = {
            when {
                f.text.isBlank() -> {}
                r == null -> CircularProgressIndicator(Modifier.size(20.dp), color = Sub, strokeWidth = 2.dp)
                r.second is Probe.Found -> Icon(Icons.Rounded.Check, null, if (isGlass) Modifier.size(18.dp) else Modifier, tint = Good)
                else -> IconButton({ f.retries++ }) { Icon(Icons.Rounded.Refresh, "Check again") }
            }
        },
        supportingText = {
            val (text, color) = when {
                f.text.isBlank() -> hint to if (isGlass) Sub else Faint
                r == null -> "Checking…" to Sub
                else -> when (val p = r.second) {
                    is Probe.Found -> found(p.name) + (if (r.first.startsWith("http://")) " • not encrypted (http)" else "") to Good
                    Probe.NotSubsonic -> none to Danger
                    is Probe.Unreachable -> "Can't reach this address: ${p.reason}" to Danger
                }
            }
            // In a card it lines up with what's typed, off the card's edge.
            Text(text, if (isGlass && inCard) Modifier.padding(start = 36.dp, bottom = 12.dp) else Modifier, color = color, style = MaterialTheme.typography.bodySmall)
        },
    )
}

@Composable
private fun ErrorBox(lines: List<String>) = Row(
    Modifier.fillMaxWidth().clip(if (isGlass) CardShape else fieldShape).background(Danger.copy(alpha = .14f)).padding(14.dp),
    horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
) {
    Icon(Icons.Rounded.ErrorOutline, null, tint = Danger)
    Column { lines.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) } }
}

/**
 * Two steps on one card: find the server, then sign in to it. With [onCancel] it adds an account beside the ones
 * already here and restarts into it, so [onDone] is never reached.
 */
@Composable
fun LoginScreen(onCancel: (() -> Unit)? = null, onDone: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val servers = remember { mutableStateListOf(ServerField()) }
    var account by remember { mutableStateOf(false) }
    var user by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var showPass by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var errors by remember { mutableStateOf(emptyList<String>()) }
    val reachable = servers.mapNotNull { it.found }.distinct()
    val canSubmit = !busy && reachable.isNotEmpty() && user.isNotBlank() && pass.isNotEmpty()

    fun submit() {
        if (!canSubmit) return
        busy = true
        errors = emptyList()
        scope.launch {
            val name = user.trim()
            // Only the salted token is kept, and only the addresses that took it.
            val results = withContext(Dispatchers.IO) {
                reachable.map { ep -> async { ep to runCatching { Api.login(ep, name, pass) } } }.awaitAll()
            }
            val ok = results.mapNotNull { (ep, r) -> r.getOrNull()?.let { ep to it } }
            if (ok.isEmpty()) {
                val why = results.map { (ep, r) -> ep to r.exceptionOrNull()!!.let { (it as? ApiException)?.message ?: "Couldn't sign in: ${networkReason(it)}" } }
                // The same answer from every address, a wrong password say, is said once.
                errors = why.map { it.second }.distinct().singleOrNull()?.let(::listOf) ?: why.map { "${it.first}: ${it.second}" }
                busy = false
                return@launch
            }
            val app = App.it
            val adding = onCancel != null
            val label = accountLabel(name, ok[0].first)
            if (adding && app.accounts.list.any { it.label == label }) {
                errors = listOf("That account is already on this phone. Pick it under Switch account.")
                busy = false
                return@launch
            }
            val id = if (adding) app.accounts.newId(UUID.randomUUID().toString().take(8)) else app.account
            val prefs = if (adding) Prefs(app, id) else app.prefs
            prefs.endpoints = ok.map { it.first }
            prefs.username = name
            prefs.token = ok[0].second.first
            prefs.salt = ok[0].second.second
            prefs.active = ok[0].first
            val accounts = app.accounts.with(Account(id, label))
            if (adding) {
                prefs.flush()
                return@launch app.restartAs(accounts.copy(active = id))
            }
            app.accounts = accounts
            app.api = Api(prefs, app.scope).apply { clearSaved() }
            app.scope.launch { app.api.pickFastest() }
            onDone()
        }
    }

    BackHandler(onCancel != null && !busy) { onCancel?.invoke() }
    BackHandler(account && !busy) { account = false }
    val about = if (onCancel != null) "Add another account. The ones already here stay on this phone." else "Your whole library, streamed from your own server."
    @Composable
    fun Go(label: String, enabled: Boolean, onClick: () -> Unit) = Button(
        onClick, Modifier.fillMaxWidth().heightIn(min = 52.dp), enabled = enabled,
        colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = OnAccent, disabledContainerColor = if (isGlass) Tile else Elevated, disabledContentColor = Faint),
    ) {
        if (busy) CircularProgressIndicator(Modifier.size(22.dp), color = OnAccent, strokeWidth = 2.dp)
        else Text(label, color = LocalContentColor.current, style = MaterialTheme.typography.titleMedium)
    }
    // The step at hand, the same in both styles; what's around it isn't.
    val form = @Composable {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (account) "Your account" else "Your server", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
            Text(if (account) "Step 2 of 2" else "Step 1 of 2", style = MaterialTheme.typography.labelMedium, color = if (isGlass) Sub else Faint)
        }
        if (!account) {
            FieldCard {
                servers.forEachIndexed { i, f ->
                    key(f) {
                        if (isGlass && i > 0) Rule(52.dp)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ProbeField(
                                f, if (i == 0) "Server address" else "Another address", Modifier.weight(1f),
                                hint = if (i == 0) "music.example.com or 192.168.1.10:4533" else "Another way to the same server", inCard = true,
                            ) { if (reachable.isNotEmpty()) account = true }
                            if (i > 0) IconButton({ servers.remove(f) }) { Icon(Icons.Rounded.Close, "Remove address", if (isGlass) Modifier.size(16.dp) else Modifier, tint = Sub) }
                        }
                    }
                }
            }
            TextButton({ servers += ServerField() }) {
                Icon(Icons.Rounded.Add, null, Modifier.size(18.dp), tint = AccentInk)
                Spacer(Modifier.width(6.dp))
                Text("Add another address (e.g. your home network)", color = AccentInk)
            }
            Go("Continue", reachable.isNotEmpty()) { account = true }
        } else {
            Row(
                Modifier.fillMaxWidth().clip(if (isGlass) CardShape else fieldShape).background(if (isGlass) cardColor else Ink.copy(alpha = .06f)).padding(start = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Check, null, if (isGlass) Modifier.size(18.dp) else Modifier, tint = Good)
                Column(Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 10.dp)) {
                    Text(servers.firstNotNullOfOrNull { (it.result?.second as? Probe.Found)?.name } ?: "Server", style = MaterialTheme.typography.bodyLarge)
                    Text(reachable.joinToString("\n"), style = MaterialTheme.typography.bodySmall)
                }
                TextButton({ account = false }, enabled = !busy) { Text("Change", color = AccentInk) }
            }
            val focus = remember { FocusRequester() }
            LaunchedEffect(Unit) { focus.requestFocus() }
            FieldCard {
                FormField(
                    user, { user = it }, "Username", Icons.Rounded.Person, Modifier.focusRequester(focus).semantics { contentType = ContentType.Username }, !busy,
                    keys = KeyboardOptions(capitalization = KeyboardCapitalization.None, autoCorrectEnabled = false, imeAction = ImeAction.Next),
                )
                if (isGlass) Rule(52.dp)
                FormField(
                    pass, { pass = it }, "Password", Icons.Rounded.Lock, Modifier.semantics { contentType = ContentType.Password }, !busy,
                    keys = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Go), onGo = ::submit, secret = !showPass,
                    trailingIcon = {
                        IconButton({ showPass = !showPass }) {
                            Icon(if (showPass) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, if (showPass) "Hide password" else "Show password", if (isGlass) Modifier.size(20.dp) else Modifier)
                        }
                    },
                )
            }
            if (errors.isNotEmpty()) ErrorBox(errors)
            Go("Log in", canSubmit, ::submit)
        }
    }
    if (isGlass) return LoginPage(about, busy, onCancel, form)
    Box(Modifier.fillMaxSize().background(Bg)) {
        Aurora(null, null, modifier = Modifier.fillMaxSize())
        Column(
            Modifier.fillMaxSize().systemBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
        ) {
            LauncherIcon(icons[remember { currentIcon(ctx) }].res, 88.dp)
            Text("Navidroid", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(top = 12.dp))
            Text(about, style = MaterialTheme.typography.bodyMedium, color = Sub, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp, bottom = 20.dp))
            // Phone width on a tablet instead of fields across the whole screen.
            Column(Modifier.widthIn(max = 440.dp).fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Color.Black.copy(alpha = .45f)).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { form() }
            if (onCancel != null) TextButton(onCancel, Modifier.padding(top = 8.dp), enabled = !busy) { Text("Cancel", color = Ink) }
        }
    }
}

/** Liquid Glass' login: who the app is and the [form] under it, or beside it on a phone on its side, over a page with a breath of the accent. */
@Composable
private fun LoginPage(about: String, busy: Boolean, onCancel: (() -> Unit)?, form: @Composable () -> Unit) {
    val ctx = LocalContext.current
    val p = LocalPalette.current
    val head = @Composable {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            LauncherIcon(icons[remember { currentIcon(ctx) }].res, 76.dp)
            Text(if (onCancel != null) "Add account" else "Navidroid", Modifier.padding(top = 14.dp).semantics { heading() }, style = glassText(34f, 800, leading = 1.12f), textAlign = TextAlign.Center)
            Text(about, Modifier.padding(top = 6.dp), style = glassText(16f, color = p.text2, leading = 1.3f), textAlign = TextAlign.Center)
        }
    }
    Box(Modifier.fillMaxSize().background(if (p.dark) p.bg else p.raised).drawWithCache {
        fun light(x: Float, y: Float, a: Float) = Brush.radialGradient(listOf(p.accent.copy(alpha = a), Color.Transparent), Offset(size.width * x, size.height * y), size.maxDimension * .6f)
        val lights = listOf(light(.1f, 0f, .30f), light(1f, .9f, .16f))
        onDrawBehind { lights.forEach { drawRect(it) } }
    }) {
        Box(Modifier.fillMaxSize().safeDrawingPadding()) {
            val beside = isWide() && !isTablet()
            // The form is called from one place: turning the phone with the cursor in it doesn't start it again.
            Row(Modifier.fillMaxSize().padding(horizontal = if (beside) 12.dp else 0.dp)) {
                if (beside) Column(Modifier.weight(.8f).fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), Arrangement.Center) { head() }
                Column(Modifier.weight(1f).fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), Arrangement.Center, Alignment.CenterHorizontally) {
                    Column(Modifier.widthIn(max = if (beside) Dp.Unspecified else 440.dp), Arrangement.spacedBy(12.dp)) {
                        if (!beside) { head(); Spacer(Modifier.height(12.dp)) }
                        form()
                    }
                }
            }
            if (onCancel != null) GlassButton(GlassIcons.Close, "Cancel", behindControls(), Modifier.padding(start = 16.dp, top = 6.dp), color = if (busy) p.text3 else p.text) { if (!busy) onCancel() }
        }
    }
}

/** Our typography bakes in text colors, which would override the field's focused/disabled colors. */
@Composable
private fun StateText(text: String) = Text(text, color = LocalContentColor.current)

// ---- what every settings page is built from ---------------------------------------------------

internal val SettingsWidth = Modifier.widthIn(max = 640.dp).fillMaxWidth()

/** A settings page: its title, then [content] in a column no wider than a phone; in Classic, as wide as the screen with [wide]. */
@Composable
internal fun SettingsPage(title: String, wide: Boolean = false, content: LazyListScope.() -> Unit) {
    if (isGlass) return SettingsColumn(if (wide) 1000.dp else 640.dp) { GlassPage(title, content = content) }
    LazyColumn(Modifier.fillMaxSize(), horizontalAlignment = if (wide) Alignment.Start else Alignment.CenterHorizontally) {
        item { Box(if (wide) Modifier else SettingsWidth) { BackTitle(title) } }
        content()
        item { BottomSpacer() }
    }
}

/**
 * A card holding one group of settings, under a header if it has a [title]; [action] sits at the header's end.
 * [foot] goes under the card in Liquid Glass; Classic says it inside.
 */
@Composable
internal fun Section(title: String? = null, foot: String? = null, action: @Composable () -> Unit = {}, content: @Composable ColumnScope.() -> Unit) = if (isGlass) Group(title, foot, action, content)
else Column(SettingsWidth.padding(start = 16.dp, end = 16.dp, top = 12.dp)) {
    if (title != null) Row(Modifier.padding(start = 4.dp, top = 8.dp).heightIn(min = 40.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title.uppercase(), style = MaterialTheme.typography.labelMedium, letterSpacing = 1.sp, color = Sub, modifier = Modifier.weight(1f))
        action()
    }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Ink.copy(alpha = .06f)).padding(vertical = 4.dp), content = content)
}

/** A few words about the card above. */
@Composable
private fun Footnote(text: String) =
    if (isGlass) GroupFoot(text) else Text(text, SettingsWidth.padding(horizontal = 20.dp, vertical = 8.dp), style = MaterialTheme.typography.bodySmall)

/** A card with something else than rows in it; [classic] is what Classic draws it on. */
@Composable
private fun Card(classic: Modifier, content: @Composable ColumnScope.() -> Unit) =
    if (isGlass) Section { Column(Modifier.padding(16.dp), content = content) }
    else Column(Modifier.padding(horizontal = 16.dp).fillMaxWidth().then(classic).padding(16.dp), content = content)

/** The size of the glyphs on a row, which Material leaves at 24 dp. */
private val small @Composable get() = if (isGlass) Modifier.size(17.dp) else Modifier

/** For a text button at the end of a row, whose words then end where the other rows do. */
private val flush @Composable get() = if (isGlass) Modifier.offset(x = 12.dp) else Modifier

@Composable
internal fun IconTile(icon: ImageVector, tint: Color) = if (isGlass) {
    // Solid, over the card: the greys of this style let what's under through.
    val fill = tint.compositeOver(Elevated)
    Box(Modifier.size(30.dp).clip(RoundedCornerShape(8.dp)).background(fill), Alignment.Center) {
        Icon(icon, null, Modifier.size(18.dp), tint = if (fill.luminance() > .6f) Color.Black else Color.White)
    }
} else
    Box(Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(tint.copy(alpha = .18f)), contentAlignment = Alignment.Center) {
        Icon(icon, null, Modifier.size(20.dp), tint = tint)
    }

/**
 * Titles wrap rather than cut off, so a large font scale costs height, not words. A row that is a switch or an option says
 * so with [role], and whether it's on with [on]; its control is then only for the eyes and the finger. [ruled]: with
 * Liquid Glass' hairline over it. Not [merged], it's read as part of the row it's in. With a [source], whoever has it shows what's pressed.
 */
@Composable
internal fun SettingRow(
    title: String, subtitle: String? = null, onClick: (() -> Unit)? = null, icon: ImageVector? = null, tint: Color = Accent, subtitleLines: Int = Int.MAX_VALUE,
    color: Color = Color.Unspecified, role: Role = Role.Button, on: Boolean? = null, enabled: Boolean = true, ruled: Boolean = true, merged: Boolean = true,
    source: MutableInteractionSource? = null, trailing: @Composable () -> Unit = {},
) = Row(
    Modifier.fillMaxWidth().then(if (ruled) Modifier.rowRule(if (icon != null) 58.dp else 16.dp) else Modifier)
        .then(if (onClick != null) Modifier.clickable(source, if (source != null) FocusMark else LocalIndication.current, enabled, role = role, onClick = onClick) else Modifier)
        .semantics(mergeDescendants = merged) { if (on != null) if (role == Role.Switch) toggleableState = ToggleableState(on) else selected = on }
        .heightIn(min = if (isGlass) 52.dp else 60.dp).padding(horizontal = 16.dp, vertical = if (isGlass) 8.dp else 10.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    if (icon != null) {
        IconTile(icon, tint)
        Spacer(Modifier.width(if (isGlass) 12.dp else 14.dp))
    }
    Column(Modifier.weight(1f).padding(end = 8.dp)) {
        Text(title, color = color, style = MaterialTheme.typography.bodyLarge)
        subtitle?.let { Text(it, style = MaterialTheme.typography.bodySmall, maxLines = subtitleLines, overflow = TextOverflow.Ellipsis) }
    }
    trailing()
}

/** A row that opens a page. */
@Composable
internal fun NavRow(title: String, subtitle: String?, icon: ImageVector? = null, tint: Color = Accent, onClick: () -> Unit) =
    SettingRow(title, subtitle, onClick, icon, tint, subtitleLines = 2) { Chevron() }

/** Not in the list beside an open category, as on an iPad. */
@Composable
private fun Chevron() {
    if (LocalBeside.current?.open == null) Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, if (isGlass) Modifier.size(14.dp) else Modifier, tint = Faint)
}

@Composable
internal fun SwitchRow(title: String, subtitle: String?, checked: Boolean, icon: ImageVector? = null, tint: Color = Accent, onChange: (Boolean) -> Unit) =
    SettingRow(title, subtitle, { onChange(!checked) }, icon, tint, role = Role.Switch, on = checked) {
        Box(Modifier.clearAndSetSemantics {}) { Switch(checked, onChange, colors = SwitchDefaults.colors(checkedTrackColor = Accent)) }
    }

private fun quality(br: Int) = qualities.firstOrNull { it.first == br }?.second ?: "$br kbps"

private val qualities = listOf(0 to "Original", 320 to "320 kbps", 256 to "256 kbps", 192 to "192 kbps", 160 to "160 kbps", 128 to "128 kbps", 96 to "96 kbps")

/** A row showing one of [options], picked from a menu. */
@Composable
internal fun ChoiceRow(
    title: String, value: Int, options: List<Pair<Int, String>> = qualities, icon: ImageVector? = null, tint: Color = Accent, onChange: (Int) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    val now = options.firstOrNull { it.first == value }?.second ?: "$value kbps"
    Box {
        if (isGlass) SettingRow(title, null, { open = true }, icon, tint, role = Role.DropdownList) {
            // The name alone: what it means is in the menu.
            Text(now.substringBefore(": "), Modifier.widthIn(max = 180.dp), color = Sub, textAlign = TextAlign.End, style = MaterialTheme.typography.bodyLarge)
            Icon(Icons.Rounded.UnfoldMore, null, Modifier.padding(start = 6.dp).size(13.dp), tint = Faint)
        } else SettingRow(title, now, { open = true }, icon, tint) {
            Icon(Icons.Rounded.UnfoldMore, null, tint = Faint)
        }
        DropdownMenu(open, { open = false }, containerColor = Elevated) {
            options.forEach { (v, label) ->
                DropdownMenuItem({ Text(label) }, { onChange(v); open = false }, trailingIcon = { if (v == value) Icon(Icons.Rounded.Check, null, tint = AccentInk) })
            }
        }
    }
}

@Composable
private fun AuroraSwitch(t: Toggle) = SwitchRow(t.title, t.subtitle, t.on) { t.on = it }

private val storageColors = listOf(Color(0xFF509BF5), Color(0xFF8D67AB), Color(0xFF27856A), Color(0xFFF59B23))

/** Downloads, streamed songs, covers, saved info. */
private fun storageBytes(ctx: Context) = App.it.run { listOf(offline.bytesUsed(), offline.streamBytes(), ctx.imageLoader.diskCache?.size ?: 0L, api.savedBytes()) }

/** Bytes this app moved since the 1st, on Wi-Fi and on mobile data; null where Android won't say (mobile before Android 10). */
@Suppress("DEPRECATION")
private fun monthTraffic(ctx: Context): Pair<Long?, Long?> {
    val stats = ctx.getSystemService(NetworkStatsManager::class.java)
    val start = Calendar.getInstance().apply {
        set(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    fun sum(type: Int) = runCatching {
        stats.queryDetailsForUid(type, null, start, System.currentTimeMillis(), Process.myUid()).use { s ->
            val b = NetworkStats.Bucket()
            var total = 0L
            while (s.hasNextBucket()) {
                s.getNextBucket(b)
                total += b.rxBytes + b.txBytes
            }
            total
        }
    }.getOrNull()
    return sum(ConnectivityManager.TYPE_WIFI) to sum(ConnectivityManager.TYPE_MOBILE)
}

private val themes = listOf(
    "Blue" to Blue, "Green" to Green, "Purple" to Purple, "Pink" to Color(0xFFEC4899),
    "Amber" to Color(0xFFF59E0B), "Teal" to Color(0xFF14B8A6), "Red" to Color(0xFFEF4444),
)

private fun themeName() = if (accentFromWallpaper) "Wallpaper" else themes.firstOrNull { it.second == Accent }?.first ?: "Custom"

private fun setAccent(c: Color) {
    Accent = c
    App.it.prefs.accent = c.toArgb()
    accentFromWallpaper = false
    App.it.prefs.accentWallpaper = false
}

private val densities = listOf(0 to "Comfortable", 1 to "Compact")
private val playerStyles = listOf(0 to "Cover", 1 to "Vinyl", 2 to "Lyrics first")
private val homeKeys get() = HOME_SECTIONS.map { it.first }.filter { isGlass || it != SPOTLIGHT } // Classic has no big cards
private val layoutDefault get() = !compactLists && nowPlayingStyle == 0 && !largeControls && homeHidden.isEmpty() && homeOrder(homeSaved, homeKeys) == homeKeys

private fun setHome(order: List<String> = homeSaved, hidden: Set<String> = homeHidden) {
    val order = order.takeIf { it != homeKeys }.orEmpty() // as it comes, which in Liquid Glass is another each time
    homeSaved = order
    homeHidden = hidden
    App.it.prefs.homeOrder = order
    App.it.prefs.homeHidden = hidden
}

private fun setLayout(compact: Boolean = compactLists, style: Int = nowPlayingStyle, large: Boolean = largeControls) {
    compactLists = compact
    nowPlayingStyle = style
    largeControls = large
    val prefs = App.it.prefs
    prefs.compactLists = compact
    prefs.nowPlayingStyle = style
    prefs.largeControls = large
}

private val rainbow = Brush.sweepGradient(listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red))

/** A launcher entry in the manifest; the first is on unless another was picked. */
private class AppIcon(val alias: String, val name: String, val res: Int)

private val icons = listOf(
    AppIcon("IconAurora", "Solstice", R.mipmap.ic_launcher),
    AppIcon("IconDuet", "Duet", R.mipmap.ic_launcher_duet),
    AppIcon("IconNote", "Aurora note", R.mipmap.ic_launcher_note),
    AppIcon("IconVinyl", "Vinyl", R.mipmap.ic_launcher_vinyl),
    AppIcon("IconSky", "Aurora", R.mipmap.ic_launcher_aurora),
    AppIcon("IconMoonrise", "Moonrise", R.mipmap.ic_launcher_moonrise),
    AppIcon("IconPeaks", "Peaks", R.mipmap.ic_launcher_peaks),
    AppIcon("IconEclipse", "Eclipse", R.mipmap.ic_launcher_eclipse),
    AppIcon("IconBlue", "Classic", R.mipmap.ic_launcher_blue),
    AppIcon("IconGreen", "Classic green", R.mipmap.ic_launcher_green),
)

private fun iconComponent(ctx: Context, i: Int) = ComponentName(ctx, "xyz.yuuki.navidroid.${icons[i].alias}")

private fun currentIcon(ctx: Context) =
    icons.indices.firstOrNull { ctx.packageManager.getComponentEnabledSetting(iconComponent(ctx, it)) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED } ?: 0

/** Enables the chosen launcher entry before disabling the rest, so the app never has no icon. */
private fun setIcon(ctx: Context, chosen: Int) = icons.indices.sortedBy { it != chosen }.forEach {
    ctx.packageManager.setComponentEnabledSetting(
        iconComponent(ctx, it),
        if (it == chosen) PackageManager.COMPONENT_ENABLED_STATE_ENABLED else PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
        PackageManager.DONT_KILL_APP,
    )
}

/** Before IconAurora was the default, the classic icon was; whoever picked one keeps it instead of getting two. */
fun migrateIcon(ctx: Context) {
    if (ctx.packageManager.getComponentEnabledSetting(iconComponent(ctx, 0)) != PackageManager.COMPONENT_ENABLED_STATE_DEFAULT) return
    icons.indices.drop(1).firstOrNull { ctx.packageManager.getComponentEnabledSetting(iconComponent(ctx, it)) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED }
        ?.let { setIcon(ctx, it) }
}

/** The launcher icon as the launcher shows it, in this phone's icon shape. */
@Composable
private fun LauncherIcon(res: Int, size: Dp) {
    val resources = LocalResources.current
    val px = with(LocalDensity.current) { size.roundToPx() }
    val bmp = remember(resources, res, px) { resources.getDrawable(res, null).toBitmap(px, px).asImageBitmap() }
    Image(bmp, null, Modifier.size(size))
}

@Composable
private fun ColorDialog(initial: Color, onDismiss: () -> Unit, onPick: (Color) -> Unit) {
    val hsv = remember { FloatArray(3).also { android.graphics.Color.colorToHSV(initial.toArgb(), it) } }
    var hue by remember { mutableFloatStateOf(hsv[0]) }
    var sat by remember { mutableFloatStateOf(hsv[1]) }
    var value by remember { mutableFloatStateOf(hsv[2]) }
    val c = Color.hsv(hue, sat, value)
    val sliderColors = SliderDefaults.colors(thumbColor = c, activeTrackColor = c, inactiveTrackColor = Ink.copy(alpha = .15f))
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Elevated,
        title = { Text("Custom colour") },
        text = {
            Column {
                Box(Modifier.fillMaxWidth().height(48.dp).clip(CircleShape).background(c))
                Text("Hue", Modifier.padding(top = 16.dp), style = MaterialTheme.typography.bodySmall)
                Slider(hue, { hue = it }, valueRange = 0f..360f, colors = sliderColors)
                Text("Saturation", style = MaterialTheme.typography.bodySmall)
                Slider(sat, { sat = it }, colors = sliderColors)
                Text("Brightness", style = MaterialTheme.typography.bodySmall)
                Slider(value, { value = it }, valueRange = .3f..1f, colors = sliderColors)
            }
        },
        confirmButton = { TextButton({ onPick(c); onDismiss() }) { Text("Use", color = if (isGlass) readable(c, LocalPalette.current.dark) else c) } },
        dismissButton = { TextButton(onDismiss) { Text("Cancel", color = Ink) } },
    )
}

private const val REPO = "https://github.com/rene-roid/navidroid"

private fun onOff(on: Boolean) = if (on) "on" else "off"

private fun appVersion(ctx: Context) = ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName

/** A row of the settings home: the page it opens, and a line saying how things there stand right now. */
private class Category(val title: String, val icon: ImageVector, val tint: Color?, val route: Route, val summary: @Composable () -> String)

/** The settings home, one card per group. */
private val categories = listOf(
    listOf(
        Category("Playback", Icons.Rounded.GraphicEq, Green, Route.Playback) {
            App.it.prefs.run { "${quality(streamBitrateWifi)} on Wi-Fi • ${quality(streamBitrateMobile)} on mobile data • Autoplay ${onOff(autoplay)}" }
        },
        Category("Downloads", Icons.Rounded.DownloadForOffline, Color(0xFF509BF5), Route.DownloadSettings) {
            val pins by App.it.offline.pins.collectAsStateWithLifecycle()
            App.it.prefs.run { "${quality(downloadBitrate)} • ${if (wifiOnlyDownloads) "Wi-Fi only" else "Any network"} • ${pins.size} kept on this phone" }
        },
    ),
    listOf(
        Category("Appearance", Icons.Rounded.Palette, Purple, Route.Appearance) {
            val ctx = LocalContext.current
            "${if (isGlass) "Liquid Glass" else "Classic"} • ${themeName()} theme • ${icons[remember(LocalFront.current) { currentIcon(ctx) }].name} icon • Aurora ${onOff(auroraShown)}"
        },
        Category("Library", Icons.Rounded.LibraryMusic, Color(0xFFF59E0B), Route.HiddenPlaylists) {
            Hidden.playlists.size.let { if (it == 0) "No hidden playlists" else "$it hidden playlists" }
        },
        Category("Your stats", Icons.Rounded.BarChart, Color(0xFFE8115B), Route.Stats) { "Top artists, albums and songs, time listened" },
    ),
    listOf(
        Category("Server & connection", Icons.Rounded.Dns, Color(0xFF14B8A6), Route.Server) {
            val n = App.it.prefs.endpoints.size
            "${App.it.api.active.substringAfter("://")} in use • ${if (n == 1) "1 address" else "$n addresses"}"
        },
        Category("Storage", Icons.Rounded.Storage, Color(0xFFEC4899), Route.Storage) {
            val ctx = LocalContext.current
            val used by produceState<Long?>(null, LocalFront.current) { value = withContext(Dispatchers.IO) { storageBytes(ctx).sum() } }
            used?.let { "${formatBytes(it)} on this phone" } ?: "Counting…"
        },
    ),
    listOf(
        Category("About", Icons.Rounded.Info, null, Route.About) { "Version ${appVersion(LocalContext.current)}" },
    ),
)

/** The address in use and whether the addresses are being raced right now. */
private class Connection(val active: String, val checking: Boolean, val recheck: () -> Unit)

/** Races the addresses when first shown, and again on [Connection.recheck]. */
@Composable
private fun rememberConnection(): Connection {
    val scope = rememberCoroutineScope()
    val active by App.it.api.endpoint.collectAsStateWithLifecycle()
    var checking by remember { mutableStateOf(false) }
    fun recheck() {
        checking = true
        scope.launch {
            App.it.api.pickFastest()
            checking = false
        }
    }
    LaunchedEffect(Unit) { recheck() }
    return Connection(active, checking, ::recheck)
}

/** Who is logged in and where, and how the connection is doing. */
@Composable
private fun AccountCard(onLogout: () -> Unit, onAddAccount: () -> Unit) {
    var switching by remember { mutableStateOf(false) }
    val nav = LocalNav.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val conn = rememberConnection()
    val latency by App.it.api.latency.collectAsStateWithLifecycle()
    val server by produceState<Probe?>(null, conn.active) { value = withContext(Dispatchers.IO) { Api.probe(conn.active) } }
    var confirm by remember { mutableStateOf(false) }
    val pickAvatar = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            withContext(Dispatchers.IO) {
                runCatching { ctx.contentResolver.openInputStream(uri)!!.use { i -> avatarFile.outputStream().use { i.copyTo(it) } } }
            }
            avatarVersion++
        }
    }
    val where = (server as? Probe.Found)?.name ?: conn.active.substringAfter("://")
    val ms = latency[conn.active]
    val known = conn.active in latency
    val status = if (ms != null) "Connected • $ms ms" else if (known) "Can't reach the server" else "Checking…"
    @Composable
    fun light() = Box(Modifier.size(8.dp).clip(CircleShape).background(if (ms != null) Green else if (known) Danger else Faint))
    fun photo() = pickAvatar.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    // At the head of the list beside its categories it's kept short, so that they show: the server is one of them.
    val inList = LocalBeside.current?.open != null
    if (isGlass) Section {
        Row(Modifier.fillMaxWidth().padding(16.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
            Box(Modifier.clearAndSetSemantics { contentDescription = "Change your photo"; role = Role.Button; onClick { photo(); true } }) {
                CompositionLocalProvider(LocalContentColor provides Color.White, LocalTextStyle provides MaterialTheme.typography.headlineMedium) { Avatar(if (inList) 48.dp else 64.dp, ::photo) }
            }
            Column(Modifier.weight(1f)) {
                Text(displayName(), style = MaterialTheme.typography.headlineSmall)
                Text("${App.it.prefs.username} on $where", style = MaterialTheme.typography.bodyMedium, color = Sub)
            }
        }
        if (inList) FlowRow(Modifier.fillMaxWidth().rowRule().padding(horizontal = 4.dp), Arrangement.SpaceBetween) {
            TextButton({ switching = true }) { Text("Switch account") }
            TextButton({ confirm = true }) { Text("Log out", color = Danger) }
        } else {
            SettingRow("Server", onClick = { nav.category(Route.Server) }) {
                light()
                Text(status, Modifier.padding(horizontal = 8.dp).widthIn(max = 180.dp), color = Sub, style = MaterialTheme.typography.bodyMedium)
                Chevron()
            }
            SettingRow("Switch account", onClick = { switching = true }) { Chevron() }
            SettingRow("Log out", onClick = { confirm = true }, color = Danger)
        }
    } else Column(
        SettingsWidth.padding(horizontal = 16.dp).clip(RoundedCornerShape(20.dp))
            .background(Brush.linearGradient(listOf(Accent.copy(alpha = .3f), Ink.copy(alpha = .06f)))).padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // The avatar's initial is sized by the text style around it.
            ProvideTextStyle(MaterialTheme.typography.headlineMedium) {
                Avatar(72.dp, ::photo)
            }
            Column(Modifier.padding(start = 16.dp).weight(1f)) {
                Text(displayName(), style = MaterialTheme.typography.headlineSmall)
                Text("${App.it.prefs.username} on $where", style = MaterialTheme.typography.bodyMedium, color = Sub)
                Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    light()
                    Text(status, Modifier.padding(start = 8.dp), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton({ nav.category(Route.Server) }, Modifier.weight(1f)) {
                Icon(Icons.Rounded.Dns, null, Modifier.size(18.dp), tint = Ink)
                Spacer(Modifier.width(6.dp))
                Text("Server", color = Ink)
            }
            OutlinedButton({ confirm = true }, Modifier.weight(1f)) {
                Icon(Icons.AutoMirrored.Rounded.Logout, null, Modifier.size(18.dp), tint = Ink)
                Spacer(Modifier.width(6.dp))
                Text("Log out", color = Ink)
            }
        }
        OutlinedButton({ switching = true }, Modifier.fillMaxWidth().padding(top = 8.dp)) {
            Icon(Icons.Rounded.SwapHoriz, null, Modifier.size(18.dp), tint = Ink)
            Spacer(Modifier.width(6.dp))
            Text("Switch account", color = Ink)
        }
    }
    if (switching) AccountsSheet({ switching = false }) {
        switching = false
        onAddAccount()
    }
    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        containerColor = Elevated,
        title = { Text("Log out?") },
        text = {
            Text(
                "You'll need the server's address and your password to come back. " +
                    if (App.it.account == DEFAULT_ACCOUNT) "Downloads stay on this phone." else "This account's downloads are removed from this phone.",
            )
        },
        confirmButton = { TextButton({ confirm = false; onLogout() }) { Text("Log out", color = Danger) } },
        dismissButton = { TextButton({ confirm = false }) { Text("Cancel", color = Ink) } },
    )
}

/** Every account on this phone, the one in use ticked; picking another restarts into it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AccountsSheet(onDismiss: () -> Unit, onAdd: () -> Unit) {
    val app = App.it
    val accounts = remember { app.accounts }
    @Composable
    fun row(title: String, onClick: () -> Unit, badge: @Composable () -> Unit, trailing: @Composable () -> Unit = {}) = Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 24.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        badge()
        Text(title, Modifier.weight(1f).padding(horizontal = 16.dp), style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        trailing()
    }
    ModalBottomSheet(onDismiss, containerColor = Elevated) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
            Text("Switch account", Modifier.padding(start = 24.dp, end = 24.dp, bottom = 8.dp), style = MaterialTheme.typography.titleLarge)
            accounts.list.forEach { a ->
                val active = a.id == app.account
                row(
                    a.label, { if (active) onDismiss() else app.restartAs(accounts.copy(active = a.id)) },
                    { Box(Modifier.size(40.dp).clip(CircleShape).background(Color(0xFFE1118C)), contentAlignment = Alignment.Center) { Text(a.label.take(1).uppercase(), color = Color.White, fontWeight = FontWeight.W800) } },
                ) { if (active) Icon(Icons.Rounded.Check, "In use", tint = AccentInk) }
            }
            row("Add account", onAdd, { Box(Modifier.size(40.dp).clip(CircleShape).background(Tile), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Add, null, tint = Ink) } })
        }
    }
}

@Composable
fun SettingsScreen(onLogout: () -> Unit, onAddAccount: () -> Unit) {
    val nav = LocalNav.current
    val open = LocalBeside.current?.open // beside its open category, the list is names alone
    var held by remember { mutableStateOf<Route?>(null) } // the mark goes to what's under the finger, as it will be once it's let go
    SettingsPage("Settings") {
        item { AccountCard(onLogout, onAddAccount) }
        items(categories) { group ->
            Section {
                LocalFront.current // Liquid Glass keeps this page under the one a row opens: back in front, it says what changed there
                group.forEach { c ->
                    if (open == null) NavRow(c.title, c.summary(), c.icon, c.tint ?: Sub) { nav.category(c.route) }
                    else {
                        val source = remember { MutableInteractionSource() }
                        val pressed by source.collectIsPressedAsState()
                        LaunchedEffect(pressed) { if (pressed) held = c.route else if (held == c.route) held = null }
                        val mark by animateFloatAsState(if (c.route == (held ?: open)) 1f else 0f, tween(140), label = "mark")
                        Box(Modifier.marked(Accent.copy(alpha = mark))) {
                            SettingRow(
                                c.title, onClick = { nav.category(c.route) }, icon = c.icon, tint = c.tint ?: Sub, color = lerp(Ink, OnAccent, mark), role = Role.Tab, on = c.route == open,
                                ruled = false, source = source,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PlaybackSettingsScreen() {
    val prefs = App.it.prefs
    var wifi by remember { mutableIntStateOf(prefs.streamBitrateWifi) }
    var mobile by remember { mutableIntStateOf(prefs.streamBitrateMobile) }
    var autoplay by remember { mutableStateOf(prefs.autoplay) }
    var fresh by remember { mutableStateOf(prefs.radioFresh) }
    val gain by Playback.gain.collectAsStateWithLifecycle()
    SettingsPage("Playback") {
        item {
            Section("Streaming quality") {
                ChoiceRow("On Wi-Fi", wifi, icon = Icons.Rounded.Wifi, tint = Green) { wifi = it; prefs.streamBitrateWifi = it }
                ChoiceRow("On mobile data", mobile, icon = Icons.Rounded.SignalCellularAlt, tint = Green) { mobile = it; prefs.streamBitrateMobile = it }
            }
        }
        item {
            Section("Queue") {
                SwitchRow("Autoplay", "When the queue ends, keep playing songs like the last ones. Repeat all turns it off", autoplay, Icons.Rounded.AllInclusive, Green) {
                    autoplay = it
                    prefs.autoplay = it
                }
                SwitchRow("New to you first", "Song radio and autoplay start with songs you haven't played yet", fresh, Icons.Rounded.NewReleases, Green) {
                    fresh = it
                    prefs.radioFresh = it
                }
            }
        }
        item {
            Section("Volume") {
                ChoiceRow(
                    "ReplayGain", gain.ordinal,
                    listOf("Off", "Track: every song as loud as the next", "Album: albums keep their quiet and loud songs").mapIndexed { i, label -> i to label },
                    Icons.AutoMirrored.Rounded.VolumeUp, Green,
                ) { Playback.setGain(GainMode.entries[it]) }
            }
        }
    }
}

@Composable
fun DownloadSettingsScreen() {
    val nav = LocalNav.current
    val app = App.it
    val blue = Color(0xFF509BF5)
    var dl by remember { mutableIntStateOf(app.prefs.downloadBitrate) }
    var wifiOnly by remember { mutableStateOf(app.prefs.wifiOnlyDownloads) }
    var keepLiked by remember { mutableStateOf(app.prefs.keepLiked) }
    var keepMixes by remember { mutableStateOf(app.prefs.keepMixes) }
    val pins by app.offline.pins.collectAsStateWithLifecycle()
    SettingsPage("Downloads") {
        item {
            Section {
                ChoiceRow("Download quality", dl, icon = Icons.Rounded.HighQuality, tint = blue) { dl = it; app.prefs.downloadBitrate = it; app.offline.sync() }
                SwitchRow("Download on Wi-Fi only", "Pinned playlists wait for Wi-Fi", wifiOnly, Icons.Rounded.Wifi, blue) { wifiOnly = it; app.offline.setWifiOnly(it) }
            }
        }
        item {
            Section("Automatic") {
                SwitchRow("Keep Liked Songs downloaded", "Songs you like are added at each sync", keepLiked, Icons.Rounded.Favorite, blue) { keepLiked = it; app.prefs.keepLiked = it; app.offline.sync() }
                SwitchRow("Keep your daily mixes downloaded", "Daily Mixes, Discovery and On Repeat follow the server's new ones", keepMixes, Icons.Rounded.AutoAwesome, blue) { keepMixes = it; app.prefs.keepMixes = it; app.offline.sync() }
            }
        }
        item {
            Section {
                NavRow("Manage downloads", "${pins.size} playlists and albums kept on this phone", Icons.Rounded.DownloadForOffline, blue) { nav.go(Route.Downloads) }
            }
        }
    }
}

@Composable
fun ServerScreen() {
    val prefs = App.it.prefs
    val conn = rememberConnection()
    val latency by App.it.api.latency.collectAsStateWithLifecycle()
    var endpoints by remember { mutableStateOf(prefs.endpoints) }
    var adding by remember { mutableStateOf(false) }
    val info by produceState<Probe?>(null, conn.active) { value = withContext(Dispatchers.IO) { Api.probe(conn.active) } }
    fun save(list: List<String>) {
        endpoints = list
        prefs.endpoints = list
        conn.recheck()
    }
    SettingsPage("Server & connection") {
        item {
            Section("Addresses", action = {
                if (conn.checking) CircularProgressIndicator(Modifier.padding(12.dp).size(20.dp), color = AccentInk, strokeWidth = 2.dp)
                else IconButton(conn.recheck) { Icon(Icons.Rounded.Refresh, "Check again", small) }
            }) {
                endpoints.forEachIndexed { i, ep ->
                    val ms = latency[ep]
                    val testing = ep !in latency
                    SettingRow(
                        ep,
                        listOfNotNull("Preferred".takeIf { i == 0 && endpoints.size > 1 }, if (testing) "Checking…" else ms?.let { "$it ms" } ?: "Unreachable").joinToString(" • "),
                        if (i > 0) ({ save(listOf(ep) + (endpoints - ep)) }) else null,
                        if (testing) Icons.Rounded.MoreHoriz else if (ms != null) Icons.Rounded.Check else Icons.Rounded.CloudOff,
                        if (testing) Sub else if (ms != null) Green else Danger,
                    ) {
                        if (ep == conn.active) Text(
                            "In use", Modifier.clip(CircleShape).background(Accent.copy(alpha = .22f)).padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelMedium,
                        )
                        if (endpoints.size > 1) IconButton({ save(endpoints - ep) }) { Icon(Icons.Rounded.Close, "Remove $ep", small, tint = Sub) }
                    }
                }
                SettingRow("Add address", "Another way to the same server, like your home network", { adding = true }, Icons.Rounded.Add)
            }
        }
        item { Footnote("The preferred address is used whenever it answers, otherwise the fastest of the others. Tap an address to prefer it.") }
        item {
            Section("Server") {
                val found = info as? Probe.Found
                // "…" while asking, "—" when it did not answer.
                fun value(of: (Probe.Found) -> String) = found?.let(of) ?: if (info == null) "…" else "—"
                SettingRow("Type") { Text(value { it.type.replaceFirstChar(Char::uppercase) }, color = Sub) }
                SettingRow("Version") { Text(value { it.version.ifEmpty { "Unknown" } }, color = Sub) }
                SettingRow("OpenSubsonic", "Extras like synced lyrics and several artists per song") { Text(value { if (it.openSubsonic) "Yes" else "No" }, color = Sub) }
            }
        }
    }
    if (adding) AddAddressSheet(endpoints, { adding = false }) {
        adding = false
        save(endpoints + it)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddAddressSheet(known: List<String>, onDismiss: () -> Unit, onAdd: (String) -> Unit) {
    val field = remember { ServerField() }
    val found = field.found
    ModalBottomSheet(onDismiss, containerColor = Elevated) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(start = 24.dp, end = 24.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Add address", style = MaterialTheme.typography.titleLarge)
            Text("Another way to reach the same server. It is checked as you type.", style = MaterialTheme.typography.bodySmall)
            ProbeField(field, "Server address", hint = "music.example.com or 192.168.1.10:4533", none = "No server at this address", found = { "$it found" }) {
                if (found != null && found !in known) onAdd(found)
            }
            if (found != null && found in known) Text("That address is already on your list.", style = MaterialTheme.typography.bodySmall)
            Button(
                { onAdd(found!!) }, Modifier.fillMaxWidth().heightIn(min = 52.dp), enabled = found != null && found !in known,
                colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = OnAccent, disabledContainerColor = Tile, disabledContentColor = Faint),
            ) { Text("Add", color = LocalContentColor.current, style = MaterialTheme.typography.titleMedium) }
        }
    }
}

@Composable
fun StorageScreen() {
    val nav = LocalNav.current
    val ctx = LocalContext.current
    val app = App.it
    val scope = rememberCoroutineScope()
    var cleared by remember { mutableIntStateOf(0) }
    val storage by produceState(listOf(0L, 0L, 0L, 0L), cleared, LocalFront.current) { value = withContext(Dispatchers.IO) { storageBytes(ctx) } }
    val traffic by produceState<Pair<Long?, Long?>>(null to null) { value = withContext(Dispatchers.IO) { monthTraffic(ctx) } }
    fun clear(action: () -> Unit) {
        scope.launch {
            withContext(Dispatchers.IO) { action() }
            cleared++
        }
    }
    SettingsPage("Storage") {
        item {
            Section {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Text("${formatBytes(storage.sum())} on this phone", style = MaterialTheme.typography.titleMedium)
                    Row(Modifier.padding(top = 10.dp).fillMaxWidth().height(10.dp).clip(CircleShape).background(Ink.copy(alpha = .1f))) {
                        storage.forEachIndexed { i, b -> if (b > 0) Box(Modifier.weight(b.toFloat()).fillMaxHeight().background(storageColors[i])) }
                    }
                }
                // Tapping one shows what's inside.
                @Composable
                fun part(i: Int, title: String, about: String, open: Route, trailing: @Composable () -> Unit) =
                    Row(Modifier.clickable { nav.go(open) }, verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.padding(start = 16.dp).size(10.dp).clip(CircleShape).background(storageColors[i]))
                        Box(Modifier.weight(1f)) { SettingRow(title, "${formatBytes(storage[i])} • $about", merged = false, trailing = trailing) }
                    }
                part(0, "Downloads", "Pinned playlists and albums", Route.Downloads) {
                    TextButton({ nav.go(Route.Downloads) }, flush) { Text("Manage", color = AccentInk) }
                }
                part(1, "Song cache", "Songs heard or lined up next, up to 1 GB", Route.SongCache) {
                    TextButton({ clear(app.offline::clearStreamCache) }, flush) { Text("Clear", color = AccentInk) }
                }
                part(2, "Image cache", "Covers, fetched again as you browse", Route.ImageCache) {
                    TextButton({
                        ctx.imageLoader.memoryCache?.clear()
                        clear { ctx.imageLoader.diskCache?.clear() }
                    }, flush) { Text("Clear", color = AccentInk) }
                }
                part(3, "Saved info", "Albums, artists and playlists, to open fast and offline", Route.SavedInfo) {
                    TextButton({ clear { app.api.clearSaved() } }, flush) { Text("Clear", color = AccentInk) }
                }
            }
        }
        item {
            Section("Data used this month") {
                val (wifiBytes, mobileBytes) = traffic
                SettingRow("Wi-Fi", "Streaming at ${quality(app.prefs.streamBitrateWifi)}", icon = Icons.Rounded.Wifi, tint = Sub) { Text(wifiBytes?.let(::formatBytes) ?: "—") }
                SettingRow("Mobile data", "Streaming at ${quality(app.prefs.streamBitrateMobile)}", icon = Icons.Rounded.SignalCellularAlt, tint = Sub) {
                    Text(mobileBytes?.let(::formatBytes) ?: "—")
                }
            }
        }
        item { Footnote("Counted by Android, so it can lag by an hour or two.") }
    }
}

@Composable
fun AboutScreen() {
    val ctx = LocalContext.current
    val links = LocalUriHandler.current
    // No browser to open it with is not worth a crash.
    fun open(url: String) = runCatching { links.openUri(url) }
    SettingsPage("About") {
        item {
            Column(SettingsWidth.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                LauncherIcon(icons[remember { currentIcon(ctx) }].res, 80.dp)
                Text("Navidroid", Modifier.padding(top = 12.dp), style = MaterialTheme.typography.headlineSmall)
                Text("Version ${appVersion(ctx)}", style = MaterialTheme.typography.bodySmall)
            }
        }
        item {
            Section {
                NavRow("Source code", REPO.substringAfter("://"), Icons.Rounded.Code, Sub) { open(REPO) }
                NavRow("Report a problem", "Open an issue on GitHub", Icons.Rounded.BugReport, Sub) { open("$REPO/issues") }
                SettingRow(
                    "Licenses", "Navidroid is MIT licensed. It is built on Jetpack Compose, Media3, OkHttp, Coil and Kyant's Backdrop (Apache 2.0), with parts of ai-usage-companion and Framework7 Icons (MIT), and set in Figtree and Inter (SIL OFL 1.1).",
                    { open("$REPO/blob/main/LICENSE") }, Icons.Rounded.Gavel, Sub,
                )
            }
        }
    }
}

@Composable
fun DownloadsScreen() {
    val nav = LocalNav.current
    val offline = App.it.offline
    val pins by offline.pins.collectAsStateWithLifecycle()
    val states by offline.states.collectAsStateWithLifecycle()
    val syncing by offline.syncing.collectAsStateWithLifecycle()
    var paused by remember { mutableStateOf(offline.manager.downloadsPaused) }
    var confirmClear by remember { mutableStateOf(false) }
    var used by remember { mutableLongStateOf(0L) }
    // Media3 doesn't push progress, so poll it while this screen is open.
    val active by produceState(emptyList<Download>()) {
        while (true) {
            value = offline.manager.currentDownloads.filter { it.state == Download.STATE_DOWNLOADING || it.state == Download.STATE_QUEUED }
            used = withContext(Dispatchers.IO) { offline.bytesUsed() }
            delay(1000)
        }
    }
    val done = states.count { it.value == Download.STATE_COMPLETED }
    val failed = states.count { it.value == Download.STATE_FAILED }
    val kept = rememberKept(pins, states.size to syncing)
    val across = if (isGlass) listColumns() else 1

    SettingsPage("Downloads", wide = true) {
        item {
            Card(Modifier.clip(RoundedCornerShape(8.dp)).background(Surface)) {
                val words = @Composable {
                    Text("$done songs • ${formatBytes(used)}", style = MaterialTheme.typography.titleLarge)
                    Text(
                        buildString {
                            append(if (active.isEmpty()) "Everything is up to date" else "${active.size} left to download")
                            if (failed > 0) append(" • $failed failed, retried on next sync")
                        },
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                if (across == 1) { words(); Spacer(Modifier.height(12.dp)) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (across > 1) Column(Modifier.weight(2f)) { words() }
                    val half = if (isGlass) Modifier.weight(1f) else Modifier
                    Button(
                        { offline.sync() }, half, enabled = !syncing,
                        colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = OnAccent),
                    ) {
                        if (syncing) CircularProgressIndicator(Modifier.size(16.dp), color = OnAccent, strokeWidth = 2.dp) else Icon(Icons.Rounded.Sync, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (syncing) "Syncing" else "Sync now")
                    }
                    OutlinedButton({
                        if (paused) offline.resume() else offline.pause()
                        paused = !paused
                    }, half) {
                        Icon(if (paused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause, null, Modifier.size(18.dp), tint = Ink)
                        Spacer(Modifier.width(6.dp))
                        Text(if (paused) "Resume" else "Pause", color = Ink)
                    }
                }
            }
        }
        val about = "Pinned playlists re-sync when you open the app: new songs download, removed ones are deleted."
        val how = "Tap the download button on any playlist or album."
        if (!isGlass || pins.isNotEmpty()) item {
            ListTitle("Kept on this phone")
            if (!isGlass) Text(about, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 16.dp))
        }
        if (pins.isEmpty()) item {
            if (isGlass) Empty("Nothing kept on this phone yet", how, GlassIcons.Download)
            else Text("Nothing yet. $how", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(16.dp))
        }
        val rows = kept.chunked(across)
        itemsIndexed(rows, key = { _, it -> "${it[0].tile.kind}:${it[0].tile.id}" }) { i, row ->
            Slice(i, rows.size, 84.dp) { Cells(row, across) { k ->
                val t = k.tile
                val total = k.songs.size
                val have = k.songs.count { states[it] == Download.STATE_COMPLETED }
                Row(Modifier.fillMaxWidth().clickable { nav.open(t) }.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    TileCover(t.kind, t.id, t.coverArt, t.mix, Modifier.size(56.dp), 120)
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text(t.title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("$have of $total downloaded", style = MaterialTheme.typography.bodySmall)
                        if (have < total) LinearProgressIndicator(
                            progress = { have / total.toFloat() }, Modifier.padding(top = 6.dp).fillMaxWidth().height(3.dp),
                            color = AccentInk, trackColor = Ink.copy(alpha = .1f),
                        )
                    }
                    IconButton({ offline.unpin(t.kind, t.id) }) { Icon(Icons.Rounded.Close, "Remove download", small, tint = Sub) }
                }
            } }
        }
        if (isGlass && pins.isNotEmpty()) item { Footnote(about) }
        if (active.isNotEmpty()) {
            item { ListTitle("In progress") }
            val some = active.take(50).chunked(across)
            itemsIndexed(some, key = { _, it -> "dl" + it[0].request.id }) { i, row ->
                Slice(i, some.size, 68.dp) { Cells(row, across) { d ->
                    val s = runCatching { xyz.yuuki.navidroid.Song.from(org.json.JSONObject(String(d.request.data))) }.getOrNull()
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Cover(s?.coverArt, 120, Modifier.size(40.dp))
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Text(s?.title ?: d.request.id, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            LinearProgressIndicator(
                                progress = { (d.percentDownloaded / 100f).coerceIn(0f, 1f) }, Modifier.padding(top = 6.dp).fillMaxWidth().height(3.dp),
                                color = AccentInk, trackColor = Ink.copy(alpha = .1f),
                            )
                        }
                    }
                } }
            }
        }
        if (pins.isNotEmpty()) item {
            if (isGlass) Section { SettingRow("Remove all downloads", onClick = { confirmClear = true }, color = Danger) } else {
                HorizontalDivider(Modifier.padding(top = 24.dp), color = Elevated)
                TextButton({ confirmClear = true }, Modifier.padding(8.dp)) { Text("Remove all downloads", color = Danger) }
            }
        }
    }
    if (confirmClear) AlertDialog(
        onDismissRequest = { confirmClear = false },
        containerColor = Elevated,
        title = { Text("Remove all downloads?") },
        text = { Text("Everything you downloaded is deleted from this phone. Your playlists stay on the server.") },
        confirmButton = { TextButton({ offline.unpinAll(); confirmClear = false }) { Text("Remove", color = Danger) } },
        dismissButton = { TextButton({ confirmClear = false }) { Text("Cancel", color = Ink) } },
    )
}

/** A row's cells side by side, [across] of them where it's wide. */
@Composable
private fun <T> Cells(row: List<T>, across: Int, cell: @Composable (T) -> Unit) = if (across == 1) cell(row[0]) else Row {
    row.forEach { Box(Modifier.weight(1f)) { cell(it) } }
    repeat(across - row.size) { Spacer(Modifier.weight(1f)) }
}

/** Over a list that's drawn as a card of its own in Liquid Glass. */
@Composable
private fun ListTitle(text: String) =
    if (isGlass) GroupTitle(text) else Text(text, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(start = 16.dp, top = 24.dp, bottom = 4.dp))

/** A round choice with its name under it; [fill] paints the circle. */
@Composable
private fun Swatch(name: String, fill: Brush, selected: Boolean, onClick: () -> Unit) = Column(
    (if (isGlass) Modifier.widthIn(min = 72.dp) else Modifier.width(72.dp)).clip(RoundedCornerShape(12.dp)).selectable(selected, role = Role.RadioButton, onClick = onClick).padding(vertical = 6.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
) {
    Box(Modifier.size(48.dp).border(2.dp, if (selected) Ink else Color.Transparent, CircleShape).padding(5.dp).clip(CircleShape).background(fill))
    Text(name, Modifier.padding(top = 4.dp), style = MaterialTheme.typography.labelMedium, color = if (selected) Ink else Sub, textAlign = TextAlign.Center, maxLines = 2)
}

@Composable
private fun Swatches(content: @Composable () -> Unit) =
    FlowRow(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) { content() }

private fun setPalette(i: Int) {
    auroraPalette = i
    App.it.prefs.auroraPalette = i
}

private fun setCustom(i: Int, c: Color) {
    auroraCustom = auroraCustom.toMutableList().also { it[i] = c }
    App.it.prefs.auroraCustom = auroraCustom.joinToString(",") { it.toArgb().toString() }
}

/** Each style has its own switch for the aurora: on in Classic, off in Liquid Glass until asked for. The rest is the same in both. */
private val auroraShown get() = if (isGlass) glassAurora.value else auroraOn.on

private val auroraDefault get() = auroraShown != isGlass && auroraDetails.all { it.on } && auroraMode == 0 && auroraPalette == 0 &&
    auroraBrightness == 1f && auroraCustom == auroraPalettes[0].second

private fun resetAurora() {
    if (isGlass) glassAurora.value = false else auroraOn.on = true
    auroraDetails.forEach { it.on = true }
    auroraMode = 0
    App.it.prefs.auroraColors = 0
    setPalette(0)
    auroraCustom = auroraPalettes[0].second
    App.it.prefs.auroraCustom = null
    auroraBrightness = 1f
    App.it.prefs.auroraBrightness = 100
}

/** Shown in a section's header while it differs from how the app ships. */
@Composable
private fun ResetButton(show: Boolean, onClick: () -> Unit) {
    if (show) TextButton(onClick) { Text("Reset", color = AccentInk) }
}

@Composable
private fun StyleRow(name: String, about: String, picked: Boolean, enabled: Boolean = true, onPick: () -> Unit) =
    Box(if (enabled) Modifier else Modifier.alpha(.45f)) {
        SettingRow(name, about, onPick, role = Role.RadioButton, on = picked, enabled = enabled) { Box(Modifier.clearAndSetSemantics {}) { RadioButton(picked, null) } }
    }

@Composable
fun AppearanceScreen() {
    val ctx = LocalContext.current
    val prefs = App.it.prefs
    val nav = LocalNav.current
    var icon by remember { mutableIntStateOf(currentIcon(ctx)) }
    // What the colour dialog is editing: the theme, or one of the custom aurora colours.
    var editing by remember { mutableStateOf<Pair<Color, (Color) -> Unit>?>(null) }
    var confirmReset by remember { mutableStateOf(false) }
    fun resetIcon() {
        icon = 0
        setIcon(ctx, 0)
    }
    SettingsPage("Appearance") {
        item {
            Section("Style") {
                StyleRow("Liquid Glass", if (glassSupported) "Panes that bend what's behind them" else "Liquid Glass needs Android 13 or later", isGlass, glassSupported) { isGlass = true; nav.reroot() }
                StyleRow("Classic", "Flat and dark, as it always was", !isGlass) { isGlass = false; nav.reroot() }
            }
        }
        if (isGlass) item { GlassLook { show, act -> ResetButton(show, act) } }
        item {
            val about = "Buttons, sliders and highlights"
            Section("Theme", about, action = { ResetButton(Accent != Blue) { setAccent(Blue) } }) {
                if (!isGlass) Text(about, Modifier.padding(start = 16.dp, top = 8.dp), style = MaterialTheme.typography.bodySmall)
                Swatches {
                    themes.forEach { (name, c) -> Swatch(name, SolidColor(c), !accentFromWallpaper && Accent == c) { setAccent(c) } }
                    wallpaperAccent(ctx)?.let { w ->
                        Swatch("Wallpaper", SolidColor(w), accentFromWallpaper) {
                            Accent = w
                            accentFromWallpaper = true
                            prefs.accentWallpaper = true
                        }
                    }
                    val custom = !accentFromWallpaper && themes.none { it.second == Accent }
                    Swatch("Custom", if (custom) SolidColor(Accent) else rainbow, custom) { editing = Accent to ::setAccent }
                }
            }
        }
        item {
            Section("Layout", action = { ResetButton(compactLists || nowPlayingStyle != 0 || largeControls) { setLayout(false, 0, false) } }) {
                ChoiceRow("List density", if (compactLists) 1 else 0, densities) { setLayout(compact = it == 1) }
                ChoiceRow("Now Playing style", nowPlayingStyle, playerStyles) { setLayout(style = it) }
                SwitchRow("Large controls", "Bigger buttons and text in Now Playing, for the car", largeControls) { setLayout(large = it) }
            }
        }
        item {
            val order = homeOrder(homeSaved, homeKeys)
            val about = "What Home shows, from the top. A section with nothing in it stays out."
            Section("Home", about, action = { ResetButton(order != homeKeys || homeHidden.isNotEmpty()) { setHome(emptyList(), emptySet()) } }) {
                if (!isGlass) Text(
                    about, Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 4.dp), style = MaterialTheme.typography.bodySmall,
                )
                order.forEachIndexed { i, key ->
                    val name = HOME_SECTIONS.first { it.first == key }.second
                    val shown = key !in homeHidden
                    fun move(to: Int) = setHome(order.toMutableList().apply { add(to, removeAt(i)) })
                    Row(Modifier.fillMaxWidth().rowRule().heightIn(min = if (isGlass) 52.dp else 0.dp).padding(start = 16.dp, end = if (isGlass) 16.dp else 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(name, Modifier.weight(1f).padding(vertical = if (isGlass) 8.dp else 0.dp), style = MaterialTheme.typography.bodyLarge, color = if (shown) Ink else Faint)
                        IconButton({ move(i - 1) }, enabled = i > 0) { Icon(Icons.Rounded.KeyboardArrowUp, "Move $name up", small) }
                        IconButton({ move(i + 1) }, enabled = i < order.lastIndex) { Icon(Icons.Rounded.KeyboardArrowDown, "Move $name down", small) }
                        Switch(shown, { setHome(hidden = if (it) homeHidden - key else homeHidden + key) }, Modifier.semantics { contentDescription = "Show $name" }, colors = SwitchDefaults.colors(checkedTrackColor = Accent))
                    }
                }
                SwitchRow("Listening now", "An icon at the top while something else plays from your server", LISTENING !in homeHidden) { setHome(hidden = if (it) homeHidden - LISTENING else homeHidden + LISTENING) }
            }
        }
        item {
            val about = "Your launcher may take a few seconds to show the new one."
            Section("App icon", about, action = { ResetButton(icon != 0, ::resetIcon) }) {
                FlowRow(Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    icons.forEachIndexed { i, ic ->
                        Column(
                            Modifier.width(84.dp).clip(RoundedCornerShape(12.dp)).selectable(i == icon, role = Role.RadioButton) { icon = i; setIcon(ctx, i) }.padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(Modifier.border(2.dp, if (i == icon) Accent else Color.Transparent, RoundedCornerShape(18.dp)).padding(5.dp)) { LauncherIcon(ic.res, 56.dp) }
                            Text(ic.name, Modifier.padding(top = 4.dp), style = MaterialTheme.typography.labelMedium, color = if (i == icon) Ink else Sub, textAlign = TextAlign.Center, maxLines = 2)
                        }
                    }
                }
                if (!isGlass) Text(
                    about, style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                )
            }
        }
        item {
            Section("Aurora", action = { ResetButton(!auroraDefault, ::resetAurora) }) {
                if (isGlass) SwitchRow(auroraOn.title, "${auroraOn.subtitle}, only in dark mode", glassAurora.value) { glassAurora.value = it } else AuroraSwitch(auroraOn)
                if (auroraShown) {
                    Text("Your palette", Modifier.fillMaxWidth().rowRule().padding(start = 16.dp, top = 8.dp), style = MaterialTheme.typography.bodyLarge)
                    Text("Shown when no cover is colouring the sky" + if (isGlass && !LocalPalette.current.dark) "" else ", like right now", Modifier.padding(horizontal = 16.dp), style = MaterialTheme.typography.bodySmall)
                    Swatches {
                        auroraPalettes.forEachIndexed { i, (name, colors) -> Swatch(name, Brush.sweepGradient(colors + colors[0]), auroraPalette == i) { setPalette(i) } }
                        Swatch("Custom", Brush.sweepGradient(auroraCustom + auroraCustom[0]), auroraPalette == auroraPalettes.size) { setPalette(auroraPalettes.size) }
                    }
                    if (auroraPalette == auroraPalettes.size) Row(
                        Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Tap to change", Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                        auroraCustom.forEachIndexed { i, c ->
                            Box(Modifier.size(40.dp).clip(CircleShape).background(c).clickable(onClickLabel = "Change") { editing = c to { setCustom(i, it) } }.semantics { contentDescription = "Colour ${i + 1}" })
                        }
                    }
                    if (Build.VERSION.SDK_INT >= 33) Column(Modifier.rowRule().padding(horizontal = 16.dp, vertical = if (isGlass) 10.dp else 4.dp)) {
                        Text("Brightness", style = MaterialTheme.typography.bodyLarge)
                        Slider(
                            auroraBrightness, { auroraBrightness = it }, valueRange = .4f..1.8f,
                            onValueChangeFinished = { prefs.auroraBrightness = (auroraBrightness * 100).toInt() },
                            colors = SliderDefaults.colors(thumbColor = Accent, activeTrackColor = Accent, inactiveTrackColor = Ink.copy(alpha = .15f)),
                        )
                    }
                    // Liquid Glass keeps the page's colour out of its background, so the sky doesn't take it either.
                    if (isGlass) ChoiceRow("Colours come from", if (auroraMode == 1) 0 else auroraMode, auroraModes.filter { it.first != 1 }) { auroraMode = it; prefs.auroraColors = it }
                    else ChoiceRow("Colours come from", auroraMode, auroraModes) { auroraMode = it; prefs.auroraColors = it }
                    auroraDetails.forEach { if (!isGlass || it !== auroraPage) AuroraSwitch(it) }
                }
            }
        }
        if (Accent != Blue || icon != 0 || !auroraDefault || !layoutDefault || isGlass && !glassDefault) item {
            if (isGlass) Section { SettingRow("Reset all to defaults", onClick = { confirmReset = true }, color = Danger) }
            else Box(SettingsWidth.padding(8.dp)) {
                TextButton({ confirmReset = true }) { Text("Reset all to defaults", color = Danger) }
            }
        }
    }
    editing?.let { (c, pick) -> ColorDialog(c, { editing = null }, pick) }
    if (confirmReset) AlertDialog(
        onDismissRequest = { confirmReset = false },
        containerColor = Elevated,
        title = { Text("Reset appearance?") },
        text = {
            Text(
                if (isGlass) "Back to the blue theme, the usual layout and Home, the ${icons[0].name} icon, light or dark as the phone, the glass as it came, a living background, haptics and no aurora. Your custom colours are cleared. The style stays."
                else "Back to the blue theme, the usual layout and Home, the ${icons[0].name} icon and the classic aurora with everything on. Your custom colours are cleared.",
            )
        },
        confirmButton = {
            TextButton({
                setAccent(Blue)
                setLayout(false, 0, false)
                setHome(emptyList(), emptySet())
                resetIcon()
                resetAurora()
                if (isGlass) resetGlass()
                confirmReset = false
            }) { Text("Reset", color = Danger) }
        },
        dismissButton = { TextButton({ confirmReset = false }) { Text("Cancel", color = Ink) } },
    )
}

@Composable
fun HiddenPlaylistsScreen() {
    val playlists = rememberLoad("playlists") { App.it.api.playlists() }
    val hidden = playlists.data.orEmpty().filter { it.id in Hidden.playlists }
    SettingsPage("Hidden playlists") {
        val none = hidden.isEmpty() && !playlists.loading
        val how = "To hide playlists, long-press them in your library and tap Hide."
        val about = "They stay on the server, just out of your home and library on this phone."
        if (!isGlass) item {
            Text(if (none) "Nothing hidden. $how" else about, SettingsWidth.padding(horizontal = 16.dp, vertical = 8.dp), style = MaterialTheme.typography.bodySmall)
        } else if (hidden.isEmpty()) item {
            if (!none) Waiting()
            else if (playlists.data == null && Hidden.playlists.isNotEmpty()) Empty("Couldn't load your playlists", playlists.error, GlassIcons.Offline) { OutlinedButton(playlists.refresh) { Text("Try again") } }
            else Empty("Nothing hidden", how, GlassIcons.Hide)
        } else item { Spacer(Modifier.height(16.dp)) }
        itemsIndexed(hidden, key = { _, it -> it.id }) { i, p ->
            val t = p.tile()
            Slice(i, hidden.size, 76.dp) { Row(SettingsWidth.padding(start = 16.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                TileCover(t.kind, t.id, t.coverArt, t.mix, Modifier.size(48.dp), 120)
                Box(Modifier.weight(1f)) {
                    SettingRow(t.title, if (p.mix != null) "Mix" else "Playlist • ${p.owner}", ruled = false) {
                        TextButton({ Hidden.set(listOf(p.id), false) }, flush) { Text("Unhide", color = AccentInk) }
                    }
                }
            } }
        }
        if (isGlass && hidden.isNotEmpty()) item { Footnote(about) }
    }
}

/** The figures on top of a cache page. */
@Composable
private fun CacheSummary(title: String, about: String) {
    Card(Modifier.clip(RoundedCornerShape(20.dp)).background(Ink.copy(alpha = .06f))) {
        Text(title, style = MaterialTheme.typography.titleLarge)
        Text(about, style = MaterialTheme.typography.bodySmall)
    }
    if (isGlass) Spacer(Modifier.height(16.dp))
}

@Composable
fun SongCacheScreen() {
    val songs by produceState<List<Streamed>?>(null) { value = withContext(Dispatchers.IO) { App.it.offline.streamed() } }
    SettingsPage("Song cache", wide = true) {
        if (isGlass && songs == null) item { Waiting() }
        songs?.let { list ->
            item {
                CacheSummary(
                    "${list.size} songs • ${formatBytes(list.sumOf { it.bytes })}",
                    "Last heard first. Songs you play stay here so replays cost no data, and the next ones are fetched ahead " +
                        "so they start at once; ${list.count { !it.whole }} are only that first bit. On Wi-Fi, songs above download quality " +
                        "are swapped for a copy at it, so more fit.",
                )
            }
            itemsIndexed(list, key = { _, it -> it.key }) { i, it -> Slice(i, list.size, 76.dp) { CachedSong(it) } }
        }
    }
}

@Composable
private fun CachedSong(c: Streamed) {
    // One small request per song; the answer is kept in saved info like any other.
    val song by produceState<Song?>(null, c.id) { value = runCatching { Song.from(App.it.api.call("getSong", "id" to c.id).getJSONObject("song")) }.getOrNull() }
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Cover(song?.coverArt, 120, Modifier.size(48.dp))
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(song?.title ?: c.id, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                listOfNotNull(song?.artist, (if (c.whole) "" else "First ") + formatBytes(c.bytes), quality(c.bitrate)).joinToString(" • "),
                style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ImageSummary(files: List<File>) = CacheSummary("${files.size} images • ${formatBytes(files.sumOf { it.length() })}", "Covers and artist photos, newest first, up to 512 MB.")

@Composable
fun ImageCacheScreen() {
    val ctx = LocalContext.current
    // Coil keeps each image as <key>.1 beside its headers in <key>.0; a cover's pointer to its picture has an empty .1.
    val files by produceState<List<File>?>(null) {
        value = withContext(Dispatchers.IO) {
            ctx.imageLoader.diskCache?.directory?.toFile()?.listFiles { f -> f.name.endsWith(".1") && f.length() > 0 }?.sortedByDescending { it.lastModified() }.orEmpty()
        }
    }
    if (isGlass) return SettingsColumn {
        val across = columns(96.dp)
        GlassPage("Image cache") {
            val list = files ?: return@GlassPage item { Waiting() }
            item { ImageSummary(list) }
            grid(list, across, { it.name }, gap = 8.dp, top = 8.dp) { f, m -> AsyncImage(f, null, m.aspectRatio(1f).clip(RoundedCornerShape(10.dp)).background(Tile), contentScale = ContentScale.Crop) }
        }
    }
    LazyVerticalGrid(
        GridCells.Adaptive(96.dp), Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) { BackTitle("Image cache") }
        files?.let { list ->
            item(span = { GridItemSpan(maxLineSpan) }) {
                Box(Modifier.padding(bottom = 8.dp)) { ImageSummary(list) }
            }
            items(list, key = { it.name }) { f ->
                AsyncImage(f, null, Modifier.aspectRatio(1f).clip(RoundedCornerShape(6.dp)).background(Tile), contentScale = ContentScale.Crop)
            }
        }
        item(span = { GridItemSpan(maxLineSpan) }) { BottomSpacer() }
    }
}

private val savedKinds = mapOf(
    "album" to "Album", "artist" to "Artist", "playlist" to "Playlist", "song" to "Song", "playlists" to "Your playlists",
    "albumList2" to "Album shelf", "artists" to "All artists", "starred2" to "Liked", "searchResult3" to "Search",
    "genres" to "Genres", "songsByGenre" to "Genre", "similarSongs2" to "Similar songs", "topSongs" to "Top songs",
    "artistInfo2" to "Artist info", "lyricsList" to "Lyrics", "randomSongs" to "Random songs", "mix" to "Today's mix",
)

/** What a saved server answer is about: its kind, and the name of the thing or a count of what's in it. */
private fun describeSaved(f: File): Pair<String, String?> = runCatching {
    val r = JSONObject(f.readText()).getJSONObject("subsonic-response")
    val k = r.keys().asSequence().first { r.opt(it) is JSONObject }
    val o = r.getJSONObject(k)
    (savedKinds[k] ?: k) to (o.s("name") ?: o.s("title")
        ?: o.keys().asSequence().mapNotNull { a -> o.optJSONArray(a)?.let { "${it.length()} × $a" } }.joinToString().ifEmpty { null })
}.getOrDefault("Unreadable" to null)

@Composable
fun SavedInfoScreen() {
    val files by produceState<List<File>?>(null) { value = withContext(Dispatchers.IO) { App.it.api.savedFiles() } }
    var open by remember { mutableStateOf<File?>(null) }
    SettingsPage("Saved info", wide = true) {
        if (isGlass && files == null) item { Waiting() }
        files?.let { list ->
            item {
                CacheSummary(
                    "${list.size} answers • ${formatBytes(list.sumOf { it.length() })}",
                    "The server's last answers, so pages open at once and work offline. Newest first; tap one to read it.",
                )
            }
            itemsIndexed(list, key = { _, it -> it.name }) { i, f ->
                val about by produceState<Pair<String, String?>?>(null, f) { value = withContext(Dispatchers.IO) { describeSaved(f) } }
                Slice(i, list.size) { SettingRow(
                    about?.let { it.second ?: it.first } ?: "…",
                    listOfNotNull(about?.first?.takeIf { about?.second != null }, formatBytes(f.length()), DateUtils.getRelativeTimeSpanString(f.lastModified()))
                        .joinToString(" • "),
                    { open = f },
                ) }
            }
        }
    }
    open?.let { f ->
        val text by produceState<String?>(null, f) {
            value = withContext(Dispatchers.IO) { runCatching { JSONObject(f.readText()).toString(2) }.getOrElse { "Couldn't read it" }.take(50_000) }
        }
        AlertDialog(
            onDismissRequest = { open = null },
            containerColor = Elevated,
            title = { Text(describeSaved(f).let { it.second ?: it.first }, maxLines = 2, overflow = TextOverflow.Ellipsis) },
            text = {
                Text(
                    text ?: "…", Modifier.heightIn(max = 480.dp).verticalScroll(rememberScrollState()),
                    fontFamily = FontFamily.Monospace, fontSize = 11.sp, lineHeight = 14.sp, color = Sub,
                )
            },
            confirmButton = { TextButton({ open = null }) { Text("Close", color = AccentInk) } },
        )
    }
}
