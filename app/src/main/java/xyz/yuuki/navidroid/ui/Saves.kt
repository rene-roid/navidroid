package xyz.yuuki.navidroid.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Refresh
import xyz.yuuki.navidroid.ui.glass.hasDiscover
import xyz.yuuki.navidroid.ui.glass.CircularProgressIndicator
import xyz.yuuki.navidroid.ui.glass.Icon
import xyz.yuuki.navidroid.ui.glass.IconButton
import xyz.yuuki.navidroid.ui.glass.LocalPalette
import xyz.yuuki.navidroid.ui.glass.isGlass
import xyz.yuuki.navidroid.ui.glass.readable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import xyz.yuuki.navidroid.Acquisition
import xyz.yuuki.navidroid.App
import xyz.yuuki.navidroid.LibraryState
import xyz.yuuki.navidroid.Song
import xyz.yuuki.navidroid.acquisitions
import xyz.yuuki.navidroid.libraryState
import xyz.yuuki.navidroid.nextAcquisition
import xyz.yuuki.navidroid.supportsDiscovery

val LibraryState.canSave get() = this == LibraryState.Streaming || this == LibraryState.Failed || this == LibraryState.Held
val LibraryState.action get() = when (this) {
    LibraryState.Streaming -> "Save to your library"
    LibraryState.Saving -> "Saving…"
    LibraryState.Saved -> "Saved to your library"
    LibraryState.Held -> "Save it anyway"
    LibraryState.Failed -> "Retry saving"
}

object Saves {
    private val jobs = mutableStateMapOf<String, Acquisition>()
    private val pending = mutableStateMapOf<String, Long>()
    private var generation = 0

    fun reset() {
        generation++
        jobs.clear()
        pending.clear()
    }

    fun state(song: Song) = if (song.isExternal) song.libraryState(jobs[song.id]) else LibraryState.Saved
    fun liked(song: Song) = !state(song).canSave

    fun save(song: Song) {
        val id = song.id
        val state = state(song)
        if (!state.canSave) return
        val held = jobs[id]?.takeIf { state == LibraryState.Held }
        if (held != null && held.keepKey == null) {
            toast("Couldn't confirm this version. Refresh and try again.")
            return
        }
        val account = generation
        jobs[id] = Acquisition(LibraryState.Saving, keepKey = held?.keepKey)
        pending[id] = Long.MAX_VALUE
        App.it.scope.launch(Dispatchers.Main) {
            val ok = runCatching {
                if (held != null) App.it.api.call("keepAcquisitionAnyway", "key" to held.keepKey)
                else App.it.api.setStarred(id, true)
            }.isSuccess
            if (account != generation) return@launch
            if (ok) pending[id] = android.os.SystemClock.elapsedRealtime()
            else {
                pending.remove(id)
                jobs[id] = held ?: Acquisition(LibraryState.Failed)
                if (held != null) toast("Couldn't confirm this version. Tap the heart to retry.")
                else toast("Couldn't save. Tap the circular arrow to retry.")
            }
        }
    }

    suspend fun refresh() {
        val remote = runCatching { acquisitions(App.it.api.call("getAcquisitions")) }.getOrNull() ?: return
        val now = android.os.SystemClock.elapsedRealtime()
        for (id in remote.keys + pending.keys + jobs.keys) {
            val old = jobs[id]?.state
            val start = pending[id]
            val row = remote[id]
            val next = nextAcquisition(jobs[id], row, start?.let { now - it }) ?: continue
            if (next != jobs[id] || row?.state == LibraryState.Saving && start != Long.MAX_VALUE) pending.remove(id)
            jobs[id] = next
            if (old == LibraryState.Saving && next.state == LibraryState.Saved) invalidate("starred", "c:Liked:liked")
            if (old == LibraryState.Saving && next.state == LibraryState.Failed) toast("Couldn't save. Tap the circular arrow to retry.")
        }
    }

    fun busy() = jobs.values.any { it.busy }
}

@Composable
fun ObserveDiscovery(nav: Nav) {
    val api = App.it.api
    val endpoint by api.endpoint.collectAsStateWithLifecycle()
    val online by api.online.collectAsStateWithLifecycle()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(endpoint, online) {
        if (!online || endpoint.isEmpty()) return@LaunchedEffect
        val enabled = runCatching { supportsDiscovery(api.call("getOpenSubsonicExtensions")) }.getOrElse {
            delay(3_000)
            runCatching { supportsDiscovery(api.call("getOpenSubsonicExtensions")) }.getOrDefault(false)
        }
        nav.discovery = enabled
        hasDiscover.value = enabled
        // Wherever it is: in Liquid Glass it's a page over Home.
        if (!enabled) if (nav.stack.first() == Route.Discover) nav.tab(Route.Search) else nav.stack.removeAll { it == Route.Discover }
    }
    LaunchedEffect(nav.discovery, online, lifecycle) {
        if (!nav.discovery || !online) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            snapshotFlow { Saves.busy() }.collectLatest { busy ->
                while (isActive) {
                    Saves.refresh()
                    delay(if (busy) 2_000 else 30_000)
                }
            }
        }
    }
}

private val HoldColor @Composable get() = Color(0xFFFFCF80).let { if (isGlass) readable(it, LocalPalette.current.dark) else it }

@Composable
fun SaveButton(song: Song, size: Dp = 22.dp) {
    val state = Saves.state(song)
    IconButton({ Saves.save(song) }, enabled = state.canSave) {
        when (state) {
            LibraryState.Saving -> CircularProgressIndicator(Modifier.size(size), Ink, 2.dp)
            LibraryState.Saved -> if (isGlass) Icon(Icons.Rounded.Favorite, state.action, Modifier.size(size), tint = AccentInk) else LikedHeart(Modifier.size(size), state.action)
            LibraryState.Streaming -> Icon(Icons.Rounded.FavoriteBorder, state.action, Modifier.size(size), tint = Ink)
            LibraryState.Held -> Icon(Icons.Rounded.FavoriteBorder, state.action, Modifier.size(size), tint = HoldColor)
            LibraryState.Failed -> Icon(Icons.Rounded.Refresh, state.action, Modifier.size(size), tint = MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
fun ServerMark(song: Song, full: Boolean = false) {
    if (!song.isExternal) return
    val state = Saves.state(song)
    if (state == LibraryState.Saved) return
    val label = when (state) {
        LibraryState.Streaming -> "Not in your library"
        LibraryState.Held -> "Couldn't verify this version"
        LibraryState.Failed -> "Save failed"
        else -> state.action
    }
    val tint = when (state) {
        LibraryState.Held -> HoldColor
        LibraryState.Failed -> MaterialTheme.colorScheme.error
        else -> Ink.copy(alpha = .85f)
    }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(end = 5.dp)) {
        Icon(Icons.Rounded.CloudQueue, if (state == LibraryState.Streaming && !full) label else null, Modifier.size(16.dp), tint)
        if (full || state != LibraryState.Streaming) Text(label, Modifier.padding(start = 5.dp), color = tint, style = MaterialTheme.typography.bodySmall)
    }
}
