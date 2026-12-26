package xyz.yuuki.navidroid

import android.Manifest
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.focusGroup
import androidx.compose.runtime.LaunchedEffect
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay
import com.google.common.util.concurrent.ListenableFuture
import xyz.yuuki.navidroid.ui.ArtistScreen
import xyz.yuuki.navidroid.ui.Aurora
import xyz.yuuki.navidroid.ui.Bg
import xyz.yuuki.navidroid.ui.CollectionScreen
import xyz.yuuki.navidroid.ui.DockedPlayer
import xyz.yuuki.navidroid.ui.DownloadsScreen
import xyz.yuuki.navidroid.ui.HomeTint
import xyz.yuuki.navidroid.ui.HomeScreen
import xyz.yuuki.navidroid.ui.DiscoverScreen
import xyz.yuuki.navidroid.ui.ObserveDiscovery
import xyz.yuuki.navidroid.ui.JamScreen
import xyz.yuuki.navidroid.ui.LibraryScreen
import xyz.yuuki.navidroid.ui.LocalNav
import xyz.yuuki.navidroid.ui.LocalPlayer
import xyz.yuuki.navidroid.ui.LoginScreen
import xyz.yuuki.navidroid.ui.MiniPlayer
import xyz.yuuki.navidroid.ui.MoreScreen
import xyz.yuuki.navidroid.ui.Nav
import xyz.yuuki.navidroid.ui.NavidroidTheme
import xyz.yuuki.navidroid.ui.NowPlaying
import xyz.yuuki.navidroid.ui.PlayerState
import xyz.yuuki.navidroid.ui.Route
import xyz.yuuki.navidroid.ui.SearchScreen
import xyz.yuuki.navidroid.ui.Selection
import xyz.yuuki.navidroid.ui.SelectionBar
import xyz.yuuki.navidroid.ui.SettingsScreen
import xyz.yuuki.navidroid.ui.AppearanceScreen
import xyz.yuuki.navidroid.ui.HiddenPlaylistsScreen
import xyz.yuuki.navidroid.ui.SongCacheScreen
import xyz.yuuki.navidroid.ui.ImageCacheScreen
import xyz.yuuki.navidroid.ui.SavedInfoScreen
import xyz.yuuki.navidroid.ui.PlaybackSettingsScreen
import xyz.yuuki.navidroid.ui.DownloadSettingsScreen
import xyz.yuuki.navidroid.ui.ServerScreen
import xyz.yuuki.navidroid.ui.StorageScreen
import xyz.yuuki.navidroid.ui.AboutScreen
import xyz.yuuki.navidroid.ui.StatsScreen
import xyz.yuuki.navidroid.ui.forgetAccount
import androidx.glance.appwidget.updateAll
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.launch
import xyz.yuuki.navidroid.ui.migrateIcon
import xyz.yuuki.navidroid.ui.Sub
import xyz.yuuki.navidroid.ui.isTablet
import xyz.yuuki.navidroid.ui.isWide
import xyz.yuuki.navidroid.ui.PlayerBar
import xyz.yuuki.navidroid.ui.glass.GlassShell
import xyz.yuuki.navidroid.ui.glass.isGlass
import xyz.yuuki.navidroid.ui.glass.placedWhile
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.platform.LocalConfiguration

class MainActivity : ComponentActivity() {
    private var future: ListenableFuture<MediaController>? = null
    private var player by mutableStateOf<PlayerState?>(null)
    private var loggedIn by mutableStateOf(false)
    /** A Jam link the app was opened with, until the shell has gone there. */
    private var jamLink by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(SystemBarStyle.dark(AndroidColor.TRANSPARENT), SystemBarStyle.dark(AndroidColor.TRANSPARENT))
        migrateIcon(this)
        loggedIn = App.it.prefs.loggedIn
        if (savedInstanceState == null) {
            jamLink = intent?.dataString?.let(::jamBase)
            // A restored activity would run the shortcut that started it again.
            intent.shortcut()?.let { PendingShortcut.action = it }
        }
        if (loggedIn) connect()
        // The widgets still show the account the last process ran as.
        if (intent.getBooleanExtra(EXTRA_SWITCHED, false)) App.it.scope.launch { NowPlayingWidget().updateAll(App.it) }
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            registerForActivityResult(ActivityResultContracts.RequestPermission()) {}.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        setContent {
            NavidroidTheme {
                if (!loggedIn) LoginScreen {
                    loggedIn = true
                    connect()
                    App.it.offline.sync()
                } else CompositionLocalProvider(LocalPlayer provides player) {
                    Shell(::logout, jamLink) { jamLink = null }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.dataString?.let(::jamBase)?.let { jamLink = it }
        intent.shortcut()?.let { PendingShortcut.action = it }
    }

    override fun onStart() {
        super.onStart()
        Levels.visible = true
        if (loggedIn) App.it.offline.syncIfStale()
    }

    override fun onStop() {
        super.onStop()
        Levels.visible = false
    }

    private fun connect() {
        if (future != null) return
        val f = MediaController.Builder(this, SessionToken(this, ComponentName(this, PlaybackService::class.java))).buildAsync()
        future = f
        // Cancelled when the activity goes before the service answers, as when the phone turns dark mode on while the app opens.
        f.addListener({ runCatching { f.get() }.onSuccess { player = PlayerState(it) }.onFailure { Log.w("navidroid", "no player", it) } }, mainExecutor)
    }

    private fun logout() {
        val app = App.it
        val left = app.accounts.without(app.account)
        // Any other account is wiped whole by the next process, which finds its folder without an account.
        if (app.account != DEFAULT_ACCOUNT) return app.restartAs(left)
        player?.c?.run {
            stop()
            clearMediaItems()
        }
        val prefs = app.prefs
        prefs.token = null
        prefs.salt = null
        prefs.endpoints = emptyList()
        prefs.username = null
        prefs.active = null
        prefs.pendingScrobbles = emptyList()
        prefs.discoveryHistory = emptyList()
        forgetAccount()
        app.dir("queue.json").delete()
        app.dir("queue_place.json").delete()
        app.api.clearSaved()
        if (left.list.isNotEmpty()) return app.restartAs(left)
        app.accounts = left
        loggedIn = false
    }

    override fun onDestroy() {
        future?.let(MediaController::releaseFuture)
        super.onDestroy()
    }
}

@Composable
private fun Shell(onLogout: () -> Unit, jamLink: String?, onJamOpened: () -> Unit) {
    val nav = rememberSaveable(saver = Nav.Saver) { Nav() }
    val player = LocalPlayer.current
    ObserveDiscovery(nav)
    ShortcutHandler(nav, player)
    var nowPlaying by rememberSaveable { mutableStateOf(false) }
    var addingAccount by rememberSaveable { mutableStateOf(false) }
    val wide = isWide()
    val tablet = isTablet()
    // A tablet in portrait has the rail but not the width for the player card, so the player is a bar under the page instead.
    val bar = wide && LocalConfiguration.current.run { screenWidthDp <= screenHeightDp }
    // A tablet in landscape has the width for the library as a column beside the page, in place of the rail.
    val column = wide && !bar && tablet
    val docked = wide && !bar && player?.song != null

    LaunchedEffect(jamLink) {
        if (jamLink == null) return@LaunchedEffect
        nowPlaying = false
        if (nav.stack.last() != Route.Jam(jamLink)) nav.go(Route.Jam(jamLink))
        onJamOpened()
    }

    // What each route shows, in either style.
    val page: @Composable (Route) -> Unit = { r ->
        when (r) {
            Route.Home -> HomeScreen()
            Route.Discover -> DiscoverScreen()
            Route.Search -> SearchScreen()
            Route.Library -> LibraryScreen()
            Route.Settings -> SettingsScreen(onLogout) { addingAccount = true }
            Route.Downloads -> DownloadsScreen()
            Route.Appearance -> AppearanceScreen()
            Route.HiddenPlaylists -> HiddenPlaylistsScreen()
            Route.SongCache -> SongCacheScreen()
            Route.ImageCache -> ImageCacheScreen()
            Route.SavedInfo -> SavedInfoScreen()
            Route.Playback -> PlaybackSettingsScreen()
            Route.DownloadSettings -> DownloadSettingsScreen()
            Route.Server -> ServerScreen()
            Route.Storage -> StorageScreen()
            Route.About -> AboutScreen()
            is Route.More -> MoreScreen(r.section)
            is Route.Jam -> JamScreen(r.base)
            Route.Stats -> StatsScreen()
            is Route.Open -> if (r.kind == Kind.Artist) ArtistScreen(r.id) else CollectionScreen(r.kind, r.id)
        }
    }

    CompositionLocalProvider(LocalNav provides nav) {
        if (isGlass) return@CompositionLocalProvider Box(Modifier.fillMaxSize()) {
            val focus = LocalFocusManager.current
            LaunchedEffect(addingAccount) { if (addingAccount) focus.clearFocus() }
            // Covered by the login, it's not for TalkBack nor for a keyboard either.
            Box((if (addingAccount) Modifier.clearAndSetSemantics {}.focusProperties { onEnter = { cancelFocusChange() } }.focusGroup() else Modifier).placedWhile { !addingAccount }) { GlassShell(nowPlaying, { nowPlaying = it }, page) }
            if (addingAccount) Box(Modifier.fillMaxSize().pointerInput(Unit) {}) { LoginScreen({ addingAccount = false }) {} }
        }
        // Liquid Glass can have Downloads for a tab; here it's a page over Home.
        LaunchedEffect(Unit) { if (nav.stack.first() == Route.Downloads) nav.stack.add(0, Route.Home) }
        // The rail, the page and the player card share one sky tinted by the page, so it runs edge to edge.
        val top = nav.stack.last()
        Box(Modifier.fillMaxSize()) {
            val listening = player != null && (player.isPlaying || player.loading)
            // On the appearance page the sky shows your own palette, so you see what you pick.
            val editing = top == Route.Appearance
            Aurora(player?.song?.coverArt?.takeIf { listening && !editing }, nav.tints[top], nav.arts[top], Modifier.fillMaxSize(), plain = nav.tints[top] ?: HomeTint.takeIf { top == Route.Home })
            // Landscape has its own layout: an icon rail, the page, and while something plays the player as a card on the right.
            Row(Modifier.fillMaxSize()) {
                if (column) Column(
                    Modifier.fillMaxHeight().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Start + WindowInsetsSides.Vertical))
                        .width(300.dp).padding(start = 8.dp, top = 8.dp, bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val tab = nav.stack.first()
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.Black.copy(alpha = .35f)).padding(6.dp)) {
                        ColumnItem("Home", if (tab == Route.Home) Icons.Rounded.Home else Icons.Outlined.Home, tab == Route.Home) { nav.tab(Route.Home) }
                        if (nav.discovery) ColumnItem("Discover", Icons.Rounded.Explore, tab == Route.Discover) { nav.tab(Route.Discover) }
                        ColumnItem("Search", Icons.Rounded.Search, tab == Route.Search) { nav.tab(Route.Search) }
                    }
                    Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.Black.copy(alpha = .35f)).padding(top = 8.dp)) {
                        LibraryScreen(column = true)
                    }
                } else if (wide) Column(
                    Modifier.fillMaxHeight().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Start + WindowInsetsSides.Vertical))
                        .width(if (tablet) 88.dp else 76.dp).padding(top = 10.dp, bottom = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Tabs line up with the page header, downloads and settings with the bottom of the player card.
                    Tabs(nav, Modifier, rail = true)
                    Spacer(Modifier.weight(1f))
                    RailItem("Downloads", Icons.Rounded.DownloadForOffline, top == Route.Downloads) { if (top != Route.Downloads) nav.go(Route.Downloads) }
                    RailItem("Settings", Icons.Rounded.Settings, top == Route.Settings) { if (top != Route.Settings) nav.go(Route.Settings) }
                }
                Column(Modifier.weight(1f).then(if (docked) Modifier else Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.End)))) {
                Box(Modifier.weight(1f)) {
                    NavDisplay(
                        backStack = nav.stack,
                        onBack = { nav.back() },
                        transitionSpec = { (slideInHorizontally(tween(260)) { it / 5 } + fadeIn(tween(260))) togetherWith fadeOut(tween(160)) },
                        popTransitionSpec = { fadeIn(tween(200)) togetherWith (slideOutHorizontally(tween(220)) { it / 5 } + fadeOut(tween(220))) },
                        predictivePopTransitionSpec = { fadeIn(tween(200)) togetherWith (slideOutHorizontally(tween(220)) { it / 5 } + fadeOut(tween(220))) },
                        entryProvider = { r -> NavEntry(r) { page(it) } },
                    )

                    if (!wide) Column(
                        Modifier.align(Alignment.BottomCenter).fillMaxWidth().drawBehind {
                            // Eases in from well above the bar, so over the aurora it reads as a shadow rather than a black band;
                            // a fade the bar's own height turned into an edge whenever there was no mini player to stretch it.
                            val fade = 56.dp.toPx()
                            val h = size.height + fade
                            drawRect(
                                Brush.verticalGradient(
                                    0f to Color.Transparent, fade * .4f / h to Color.Black.copy(alpha = .25f), fade / h to Color.Black,
                                    1f to Color.Black, startY = -fade, endY = size.height,
                                ),
                                topLeft = Offset(0f, -fade), size = Size(size.width, h),
                            )
                        },
                    ) {
                        Spacer(Modifier.height(16.dp))
                        player?.let { MiniPlayer(it) { nowPlaying = true } }
                        Row(Modifier.fillMaxWidth().navigationBarsPadding().height(60.dp)) { Tabs(nav, Modifier.weight(1f)) }
                    }
                    // Over the mini player and tabs while picking, and gone when the page changes.
                    SelectionBar(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 8.dp))
                    LaunchedEffect(top) { Selection.clear() }
                    BackHandler(Selection.active) { Selection.clear() }
                }
                if (bar && player != null) PlayerBar(player, { nowPlaying = true }, Modifier.navigationBarsPadding().padding(end = 12.dp, bottom = 10.dp).fillMaxWidth())
                }
                if (docked) DockedPlayer(
                    player,
                    Modifier.width(360.dp).fillMaxHeight().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.End + WindowInsetsSides.Vertical))
                        .padding(top = 8.dp, bottom = 8.dp, end = 8.dp),
                )
            }

            AnimatedVisibility(
                nowPlaying && (!wide || bar) && player?.song != null,
                enter = slideInVertically(tween(320)) { it },
                exit = slideOutVertically(tween(260)) { it },
            ) {
                player?.let { NowPlaying(it) { nowPlaying = false } }
            }
            BackHandler(nowPlaying && (!wide || bar)) { nowPlaying = false }
            // Over the whole shell, which stays as it is underneath for when this is cancelled; the empty pointerInput keeps touches off it.
            if (addingAccount) Box(Modifier.fillMaxSize().pointerInput(Unit) {}) { LoginScreen({ addingAccount = false }) {} }
        }
    }
}

@Composable
private fun Tabs(nav: Nav, item: Modifier, rail: Boolean = false) {
    val tab = nav.stack.first()
    @Composable
    fun tab(label: String, icon: ImageVector, selected: Boolean, onClick: () -> Unit) =
        if (rail) RailItem(label, icon, selected, onClick) else TabItem(label, icon, selected, item, onClick)
    tab("Home", if (tab == Route.Home) Icons.Rounded.Home else Icons.Outlined.Home, tab == Route.Home) { nav.tab(Route.Home) }
    if (nav.discovery) tab("Discover", Icons.Rounded.Explore, tab == Route.Discover) { nav.tab(Route.Discover) }
    tab("Search", Icons.Rounded.Search, tab == Route.Search) { nav.tab(Route.Search) }
    tab("Your Library", if (tab == Route.Library) Icons.Rounded.LibraryMusic else Icons.Outlined.LibraryMusic, tab == Route.Library) { nav.tab(Route.Library) }
}

/** Tab for the rail; the selected one sits in a pill. Icon-only on a phone, labelled on a tablet, which has the room. */
@Composable
private fun RailItem(label: String, icon: ImageVector, selected: Boolean, onClick: () -> Unit) {
    val tint = if (selected) Color.White else Sub
    val pill = if (selected) Color.White.copy(alpha = .16f) else Color.Transparent
    if (isTablet()) Column(
        Modifier.width(76.dp).selectable(selected, remember { MutableInteractionSource() }, null, role = Role.Tab, onClick = onClick).padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(56.dp, 32.dp).clip(RoundedCornerShape(16.dp)).background(pill), contentAlignment = Alignment.Center) {
            Icon(icon, null, Modifier.size(24.dp), tint = tint)
        }
        Text(label, style = MaterialTheme.typography.labelMedium, color = tint, modifier = Modifier.padding(top = 4.dp), maxLines = 1)
    } else Box(
        Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)).background(pill).selectable(selected, role = Role.Tab, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, label, Modifier.size(26.dp), tint = tint)
    }
}

/** Home and Search above the library column of a landscape tablet. */
@Composable
private fun ColumnItem(label: String, icon: ImageVector, selected: Boolean, onClick: () -> Unit) = Row(
    Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(12.dp)).selectable(selected, role = Role.Tab, onClick = onClick).padding(horizontal = 14.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    val tint = if (selected) Color.White else Sub
    Icon(icon, null, Modifier.size(26.dp), tint = tint)
    Spacer(Modifier.width(16.dp))
    Text(label, style = MaterialTheme.typography.titleMedium, fontWeight = androidx.compose.ui.text.font.FontWeight.W700, color = tint)
}

@Composable
private fun TabItem(label: String, icon: ImageVector, selected: Boolean, modifier: Modifier, onClick: () -> Unit) = Column(
    modifier.heightIn(min = 60.dp).selectable(selected, remember { MutableInteractionSource() }, null, role = Role.Tab, onClick = onClick).padding(top = 8.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
) {
    val tint = if (selected) Color.White else Sub
    Icon(icon, null, Modifier.size(26.dp), tint = tint)
    Text(label, style = MaterialTheme.typography.labelSmall, color = tint, textAlign = TextAlign.Center)
}
