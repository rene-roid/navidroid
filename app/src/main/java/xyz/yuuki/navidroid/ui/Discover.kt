package xyz.yuuki.navidroid.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Refresh
import xyz.yuuki.navidroid.ui.glass.CircularProgressIndicator
import xyz.yuuki.navidroid.ui.glass.GlassDiscover
import xyz.yuuki.navidroid.ui.glass.Icon
import xyz.yuuki.navidroid.ui.glass.IconButton
import xyz.yuuki.navidroid.ui.glass.isGlass
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import xyz.yuuki.navidroid.App
import xyz.yuuki.navidroid.Kind
import xyz.yuuki.navidroid.LibraryState
import xyz.yuuki.navidroid.Playlist
import xyz.yuuki.navidroid.Song
import xyz.yuuki.navidroid.hasNightcoreGenre
import xyz.yuuki.navidroid.radioSeed
import xyz.yuuki.navidroid.weekly

@Composable
fun WeeklyCard(playlist: Playlist) {
    val nav = LocalNav.current
    val color = rememberCoverColor(playlist.coverArt, HomeTint)
    Row(
        Modifier.padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp))
            .background(Brush.horizontalGradient(listOf(color, Elevated)))
            .clickable { nav.go(Route.Open(Kind.Playlist, playlist.id)) }.padding(12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Cover(playlist.coverArt, 300, Modifier.size(88.dp), RoundedCornerShape(8.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text("NEW THIS WEEK", style = MaterialTheme.typography.labelSmall, letterSpacing = 1.sp)
            Text(playlist.name, style = MaterialTheme.typography.headlineSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(if (playlist.songCount == 1) "1 song picked for you" else "${playlist.songCount} songs picked for you", style = MaterialTheme.typography.bodySmall, color = Ink.copy(alpha = .8f))
        }
        Icon(Icons.AutoMirrored.Rounded.ArrowForwardIos, null, Modifier.size(18.dp))
    }
}

/** What Discover shows in either style. [preview]: this week's songs, while no radio can be made; [picks]: the ones like [first], and whether they are still coming in [picking]; [starting]: the radio being fetched to play. */
internal class DiscoverState(
    val weekly: Playlist?, val preview: List<Song>, val radios: List<Song>, val first: Song?, val because: String, val picks: List<Song>, val picking: Boolean, val starting: Song?,
    val busy: Boolean, val waiting: Boolean, val failed: Boolean, val refresh: () -> Unit, val start: (Song) -> Unit, val play: (Song) -> Unit,
)

@Composable
internal fun rememberDiscover(): DiscoverState {
    val player = LocalPlayer.current
    val api = App.it.api
    val playlists = rememberLoad("playlists") { api.playlists() }
    val weekly = playlists.data?.firstOrNull { it.weekly && it.songCount > 0 && it.id !in Hidden.playlists }
    val seeds = rememberLoad("seeds") { api.discoverySeeds() }
    val radios = seeds.data.orEmpty()
    val first = radios.firstOrNull()
    val likedSeed = first?.starred == true && first.playCount == 0 && !first.isExternal
    val preview = weekly?.takeIf { first == null && !seeds.loading }?.let {
        rememberLoad("c:Playlist:${it.id}") { api.collection(Kind.Playlist, it.id) }
    }
    val picks = first?.let { rememberLoad("outside:${it.radioSeed}") { api.outsideRadio(it.radioSeed) } }
    val songs = picks?.data.orEmpty().filter { Saves.state(it) != LibraryState.Saved }
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    val seed = radios.find { it.id == selected }
    val station = if (seed != null && seed != first) rememberLoad("station:${seed.radioSeed}") { api.outsideRadio(seed.radioSeed) } else picks
    LaunchedEffect(seed, station?.loading) {
        if (seed == null || station == null || station.loading) return@LaunchedEffect
        val tracks = station.data.orEmpty().filter { Saves.state(it) != LibraryState.Saved }
        when {
            tracks.isNotEmpty() -> player?.play(tracks, from = "${seed.title} Radio", radioSeed = seed)
            seed.hasNightcoreGenre && station.error == null -> toast("No new Nightcore versions found.")
            else -> toast("Couldn't start this radio. Try again.")
        }
        selected = null
    }
    return DiscoverState(
        weekly, preview?.data?.songs.orEmpty().distinctBy { it.id }, radios, first, if (likedSeed) "Because you liked" else "Because you listened to", songs, picks?.loading == true, seed,
        busy = seeds.loading || playlists.loading || picks?.loading == true,
        waiting = seeds.loading && radios.isEmpty() || picks?.loading == true && songs.isEmpty(),
        failed = seeds.error != null || picks?.error != null || playlists.error != null || preview?.error != null,
        refresh = { playlists.refresh(); seeds.refresh(); picks?.refresh(); preview?.refresh() },
        start = { selected = it.id },
        play = { if (first?.hasNightcoreGenre == true) player?.play(listOf(it), from = "${first.title} Radio", radioSeed = first) else player?.playRadio(it) },
    )
}

@Composable
fun DiscoverScreen() {
    if (isGlass) return GlassDiscover()
    val nav = LocalNav.current
    val d = rememberDiscover()
    val list = rememberLazyListState()
    LaunchedEffect(nav.retap) { if (nav.retap > 0) list.animateScrollToItem(0) }
    LazyColumn(Modifier.fillMaxSize(), state = list) {
        item {
            Row(Modifier.statusBarsPadding().padding(start = 16.dp, end = 4.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Discover", Modifier.weight(1f), style = MaterialTheme.typography.headlineMedium)
                if (d.busy) {
                    Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(Modifier.size(22.dp), Accent, 2.dp) }
                } else IconButton(d.refresh) { Icon(Icons.Rounded.Refresh, "Refresh") }
            }
        }
        if (d.weekly != null) item { WeeklyCard(d.weekly) }
        if (d.preview.isNotEmpty()) {
            item { SectionHeader("From this week's picks") }
            items(d.preview, key = { it.id }) { song -> TrackRow(song, { d.play(song) }) }
        }
        if (d.radios.isNotEmpty()) item {
            SectionHeader("New music radio")
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                items(d.radios, key = { it.id }) { song -> RadioCard(song, song == d.starting) { d.start(song) } }
            }
        }
        if (d.first != null && (d.picks.isNotEmpty() || d.picking)) {
            item {
                Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 26.dp, bottom = 8.dp)) {
                    Text(d.because, style = MaterialTheme.typography.bodyMedium, color = Sub)
                    Text(d.first.title, style = MaterialTheme.typography.headlineSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            items(d.picks, key = { it.id }) { song -> TrackRow(song, { d.play(song) }) }
        }
        if (d.waiting) item { Loading() }
        else if (d.failed) item { ErrorText("Couldn't load all recommendations. Tap refresh to try again.") }
        else if (d.radios.isEmpty() && d.weekly == null) item { ErrorText("Play or like a song to start discovering music. You can also search outside your library.") }
        item { BottomSpacer() }
    }
}

@Composable
private fun RadioCard(song: Song, loading: Boolean, play: () -> Unit) {
    Column(Modifier.width(136.dp).clip(RoundedCornerShape(8.dp)).clickable(onClick = play)) {
        Box {
            Cover(song.coverArt, 300, Modifier.size(136.dp), RoundedCornerShape(8.dp))
            Box(Modifier.align(Alignment.BottomEnd).padding(8.dp).size(36.dp).background(Color.Black.copy(alpha = .78f), CircleShape),
                contentAlignment = Alignment.Center) {
                if (loading) CircularProgressIndicator(Modifier.size(18.dp), Ink, 2.dp)
                else Icon(Icons.Rounded.Radio, "Start radio", Modifier.size(21.dp))
            }
        }
        Text(song.title, Modifier.padding(top = 8.dp), style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(song.artist, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
