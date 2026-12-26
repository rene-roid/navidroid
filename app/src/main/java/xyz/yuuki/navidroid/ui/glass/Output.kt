package xyz.yuuki.navidroid.ui.glass

import android.Manifest.permission.BLUETOOTH_CONNECT
import android.Manifest.permission.BLUETOOTH_SCAN
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.MediaRoute2Info
import android.media.MediaRouter2
import android.media.RouteDiscoveryPreference
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import xyz.yuuki.navidroid.ui.OnAccent
import xyz.yuuki.navidroid.ui.SheetHead
import kotlin.math.roundToInt

// Where the music comes out: the phone's own list of speakers and headphones, in this style.

/** Media volume, following the buttons while no [hand] is on it. */
@Stable
class MediaVolume(private val audio: AudioManager) {
    val fixed = audio.isVolumeFixed
    val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
    val hand = mutableStateOf<Float?>(null)
    var level by mutableFloatStateOf(0f)
        private set

    init { read() }

    fun read() { level = audio.getStreamVolume(AudioManager.STREAM_MUSIC) / max.toFloat() }
    fun write(at: Float) {
        val step = (at * max).roundToInt()
        if (step != audio.getStreamVolume(AudioManager.STREAM_MUSIC)) runCatching { audio.setStreamVolume(AudioManager.STREAM_MUSIC, step, 0) } // refused in Do Not Disturb
        read()
    }
}

@Composable
fun rememberVolume(): MediaVolume {
    val ctx = LocalContext.current
    val volume = remember { MediaVolume(ctx.getSystemService(AudioManager::class.java)) }
    DisposableEffect(Unit) {
        // The volume moved, or the music did to an output with its own. Not in the SDK by name, but sent by every Android there is; without it the bar just wouldn't follow the buttons.
        val follow = object : BroadcastReceiver() { override fun onReceive(c: Context, i: Intent) { if (volume.hand.value == null) volume.read() } }
        ctx.registerReceiver(follow, IntentFilter("android.media.VOLUME_CHANGED_ACTION").apply { addAction("android.media.STREAM_DEVICES_CHANGED_ACTION") }, Context.RECEIVER_NOT_EXPORTED)
        onDispose { ctx.unregisterReceiver(follow) }
    }
    return volume
}

/** [route] is null for what the app only knows is plugged in, not how to switch to. */
private class Output(val id: String, val type: Int, val name: String, val on: Boolean, val route: MediaRoute2Info?)

/** What an [AudioDeviceInfo] type is to whoever listens; the routes' types are the same numbers, and null is for what music doesn't come out of. */
internal enum class OutputKind(val icon: ImageVector, val label: String) {
    Phone(GlassIcons.Phone, "Speaker"), Wired(GlassIcons.Headphones, "Wired"), Bluetooth(GlassIcons.Headphones, "Bluetooth"),
    Usb(GlassIcons.Quality, "USB"), Screen(GlassIcons.Tv, "HDMI"), Line(GlassIcons.Quality, "Line out"), Other(GlassIcons.Quality, "Speaker");

    companion object {
        fun of(type: Int) = when (type) {
            AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> Phone
            AudioDeviceInfo.TYPE_WIRED_HEADSET, AudioDeviceInfo.TYPE_WIRED_HEADPHONES -> Wired
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_BLE_HEADSET, AudioDeviceInfo.TYPE_BLE_SPEAKER, AudioDeviceInfo.TYPE_HEARING_AID -> Bluetooth
            AudioDeviceInfo.TYPE_USB_DEVICE, AudioDeviceInfo.TYPE_USB_HEADSET, AudioDeviceInfo.TYPE_USB_ACCESSORY -> Usb
            AudioDeviceInfo.TYPE_HDMI, AudioDeviceInfo.TYPE_HDMI_ARC, AudioDeviceInfo.TYPE_HDMI_EARC -> Screen
            AudioDeviceInfo.TYPE_LINE_ANALOG, AudioDeviceInfo.TYPE_LINE_DIGITAL, AudioDeviceInfo.TYPE_AUX_LINE, AudioDeviceInfo.TYPE_DOCK -> Line
            else -> null
        }
    }
}

private val MUSIC = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()

/** Every output connected if [allowed] to know them all, else those Android tells anyone about. */
@RequiresApi(34)
@Composable
private fun rememberOutputs(router: MediaRouter2, allowed: Boolean): List<Output> {
    val ctx = LocalContext.current
    val audio = remember { ctx.getSystemService(AudioManager::class.java) }
    fun plugged(): List<Output> {
        val on = audio.getAudioDevicesForAttributes(MUSIC).map { it.type }
        return audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS).filter { OutputKind.of(it.type) != null }.distinctBy { it.type }
            .map { Output("${it.id}", it.type, it.productName.toString(), it.type in on, null) }
    }
    fun routes(): List<Output> {
        val on = router.systemController.selectedRoutes
        return (on + router.routes.filter { it.isSystemRoute }).distinctBy { it.id }.map { r -> Output(r.id, r.type, r.name.toString(), on.any { it.id == r.id }, r) }
    }
    // In one order whatever is chosen: the phone, then the rest by name.
    fun read() = (if (allowed) routes().ifEmpty { plugged() } else plugged()).sortedWith(compareBy({ it.type != AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }, { it.name }))
    var outputs by remember(allowed) { mutableStateOf(read()) }
    DisposableEffect(allowed) {
        val main = ctx.mainExecutor
        val found = object : MediaRouter2.RouteCallback() { override fun onRoutesUpdated(routes: List<MediaRoute2Info>) { outputs = read() } }
        val chosen = object : MediaRouter2.ControllerCallback() { override fun onControllerUpdated(controller: MediaRouter2.RoutingController) { outputs = read() } }
        val devices = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(added: Array<out AudioDeviceInfo>?) { outputs = read() }
            override fun onAudioDevicesRemoved(removed: Array<out AudioDeviceInfo>?) { outputs = read() }
        }
        // Registering again after being allowed is what makes the list whole. It looks at what's connected, not around.
        router.registerRouteCallback(main, found, RouteDiscoveryPreference.Builder(listOf(MediaRoute2Info.FEATURE_LIVE_AUDIO), false).build())
        router.registerControllerCallback(main, chosen)
        audio.registerAudioDeviceCallback(devices, null)
        outputs = read()
        onDispose {
            router.unregisterRouteCallback(found)
            router.unregisterControllerCallback(chosen)
            audio.unregisterAudioDeviceCallback(devices)
        }
    }
    return outputs
}

@RequiresApi(34)
@Composable
fun OutputSheet(onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val router = remember { MediaRouter2.getInstance(ctx) }
    fun may() = ctx.checkSelfPermission(BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED && ctx.checkSelfPermission(BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED
    var allowed by remember { mutableStateOf(may()) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { allowed = may() }
    // Android itself stops asking after two refusals.
    LaunchedEffect(Unit) { if (!allowed) ask.launch(arrayOf(BLUETOOTH_CONNECT, BLUETOOTH_SCAN)) }
    val outputs = rememberOutputs(router, allowed)
    var going by remember { mutableStateOf<String?>(null) }
    // What this can't switch to, the phone's own picker may.
    fun handOver() { going = null; router.showSystemOutputSwitcher() }
    val on = outputs.firstOrNull { it.on }?.id
    LaunchedEffect(going, on) {
        if (going == on) going = null
        else if (going != null) { delay(6000); handOver() }
    }
    DisposableEffect(Unit) {
        val failed = object : MediaRouter2.TransferCallback() { override fun onTransferFailure(requestedRoute: MediaRoute2Info) = handOver() }
        router.registerTransferCallback(ctx.mainExecutor, failed)
        onDispose { router.unregisterTransferCallback(failed) }
    }
    val volume = rememberVolume()
    val phone = if (LocalConfiguration.current.smallestScreenWidthDp >= 600) "This tablet" else "This phone"
    GlassSheet(onDismiss) {
        val p = LocalPalette.current
        SheetHead("Audio output", onDismiss)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 22.dp).padding(bottom = 22.dp), Arrangement.spacedBy(18.dp)) {
            Column(Modifier.clip(RoundedCornerShape(24.dp)).background(p.fill)) {
                outputs.forEachIndexed { i, o ->
                    val kind = OutputKind.of(o.type) ?: OutputKind.Other
                    if (i > 0) Rule(68.dp)
                    OutputRow(
                        kind.icon, if (kind == OutputKind.Phone) phone else o.name, kind.label, if (o.on) p.accent else null,
                        Modifier.selectable(o.on, role = Role.RadioButton) { if (!o.on) { if (o.route == null) handOver() else { going = o.id; router.transferTo(o.route) } } },
                    ) {
                        if (going == o.id) Spinner(size = 20.dp) else if (o.on) Glyph(GlassIcons.Check, 18.dp, p.accent)
                    }
                }
                if (outputs.isNotEmpty()) Rule(68.dp)
                OutputRow(GlassIcons.Add, "Connect a device", "In the phone's Bluetooth settings", null, Modifier.tap { runCatching { ctx.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) } }) {
                    Glyph(GlassIcons.Forward, 14.dp, p.text3)
                }
            }
            if (!volume.fixed) Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
                Glyph(GlassIcons.VolumeLow, 16.dp, p.text2)
                GlassSlider(
                    volume.hand.value ?: volume.level, { volume.hand.value = it; volume.write(it) },
                    Modifier.weight(1f).semantics { stateDescription = "${(volume.level * 100).roundToInt()}%" }, steps = volume.max - 1, onDone = { volume.hand.value = null; volume.read() }, label = "Volume",
                )
                Glyph(GlassIcons.VolumeHigh, 19.dp, p.text2)
            }
        }
    }
}

@Composable
private fun OutputRow(icon: ImageVector, name: String, note: String, mark: Color?, modifier: Modifier, trailing: @Composable () -> Unit) = Row(
    modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 14.dp, vertical = 10.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically,
) {
    val p = LocalPalette.current
    Box(Modifier.size(40.dp).background(mark ?: p.fill, CircleShape), Alignment.Center) { Glyph(icon, 20.dp, if (mark != null) OnAccent else p.text) }
    Column(Modifier.weight(1f)) {
        Text(name, style = glassText(17f, 600), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(note, style = glassText(14f, color = p.text2), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
    trailing()
}
