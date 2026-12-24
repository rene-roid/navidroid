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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
            Text(if (playlist.songCount == 1) "1 song picked for you" else "${playlist.songCount} songs picked for you", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = .8f))
        }
        Icon(Icons.AutoMirrored.Rounded.ArrowForwardIos, null, Modifier.size(18.dp))
    }
}

@Composable
fun DiscoverScreen() {
    val nav = LocalNav.current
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
    val list = rememberLazyListState()
    LaunchedEffect(nav.retap) { if (nav.retap > 0) list.animateScrollToItem(0) }
    LazyColumn(Modifier.fillMaxSize(), state = list) {
        item {
            Row(Modifier.statusBarsPadding().padding(start = 16.dp, end = 4.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Discover", Modifier.weight(1f), style = MaterialTheme.typography.headlineMedium)
                if (seeds.loading || playlists.loading || picks?.loading == true) {
                    Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(Modifier.size(22.dp), Accent, 2.dp) }
                } else IconButton({ playlists.refresh(); seeds.refresh(); picks?.refresh(); preview?.refresh() }) { Icon(Icons.Rounded.Refresh, "Refresh") }
            }
        }
        if (weekly != null) item { WeeklyCard(weekly) }
        preview?.data?.songs?.let { tracks ->
            if (tracks.isNotEmpty()) {
                item { SectionHeader("From this week's picks") }
                items(tracks.distinctBy { it.id }, key = { it.id }) { song -> TrackRow(song, { player?.playRadio(song) }) }
            }
        }
        if (radios.isNotEmpty()) item {
            SectionHeader("New music radio")
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                items(radios, key = { it.id }) { song ->
                    RadioCard(song, song == seed) { selected = song.id }
                }
            }
        }
        if (first != null && (songs.isNotEmpty() || picks?.loading == true)) {
            item {
                Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 26.dp, bottom = 8.dp)) {
                    Text(if (likedSeed) "Because you liked" else "Because you listened to", style = MaterialTheme.typography.bodyMedium, color = Sub)
                    Text(first.title, style = MaterialTheme.typography.headlineSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            items(songs, key = { it.id }) { song ->
                TrackRow(song, {
                    if (first.hasNightcoreGenre) player?.play(listOf(song), from = "${first.title} Radio", radioSeed = first)
                    else player?.playRadio(song)
                })
            }
        }
        if (seeds.loading && radios.isEmpty() || picks?.loading == true && songs.isEmpty()) item { Loading() }
        else if (seeds.error != null || picks?.error != null || playlists.error != null || preview?.error != null) item { ErrorText("Couldn't load all recommendations. Tap refresh to try again.") }
        else if (radios.isEmpty() && weekly == null) item { ErrorText("Play or like a song to start discovering music. You can also search outside your library.") }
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
                if (loading) CircularProgressIndicator(Modifier.size(18.dp), Color.White, 2.dp)
                else Icon(Icons.Rounded.Radio, "Start radio", Modifier.size(21.dp))
            }
        }
        Text(song.title, Modifier.padding(top = 8.dp), style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(song.artist, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
