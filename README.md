<div align="center">

<img src="docs/icon.png" width="128" alt="navidroid" />

# navidroid

**An Android client for Navidrome, in Liquid Glass or styled after its Spotify-like web UI.**

Point it at your [Navidrome](https://www.navidrome.org/) server and get your library, mixes and
playlists in your pocket, online or off. There's an aurora behind it that moves with the music, and
layouts for phones and tablets in either orientation. Start a song and it keeps the music going with a
radio, put widgets on your home screen, or share a link and let friends pick the songs with you.

[![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7f52ff?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack_Compose-Material_3-4285f4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![Media3](https://img.shields.io/badge/Media3-ExoPlayer-3ddc84?logo=android&logoColor=white)](https://developer.android.com/media/media3)
[![Android](https://img.shields.io/badge/Android-9%2B-3ddc84?logo=android&logoColor=white)](https://www.android.com)
[![Navidrome](https://img.shields.io/badge/server-Navidrome-0084ff)](https://www.navidrome.org)

</div>

---

## Screenshots

<table>
<tr>
<td width="25%">

**Home: Liked Songs, your mixes, what others are listening to and recently played**
<img src="docs/screenshots/home.png" alt="Home" />

</td>
<td width="25%">

**Mix: a cover flow of its albums, in the mix's own colour**
<img src="docs/screenshots/mix.png" alt="Mix" />

</td>
<td width="25%">

**Album: the record slides out of its sleeve and turns while it plays**
<img src="docs/screenshots/album.png" alt="Album" />

</td>
<td width="25%">

**Player: synced lyrics under the controls**
<img src="docs/screenshots/player.png" alt="Player" />

</td>
</tr>
<tr>
<td width="25%">

**Search: recent searches, albums you haven't played, decades and genre cards**
<img src="docs/screenshots/search.png" alt="Search" />

</td>
<td width="25%">

**Your Library: filters you can combine, with radios kept apart from your playlists**
<img src="docs/screenshots/library.png" alt="Your Library" />

</td>
<td width="25%">

**Settings: your account and server, then a page for each topic**
<img src="docs/screenshots/settings.png" alt="Settings" />

</td>
<td width="25%">

**Appearance: wallpaper colours, density, player style and the layout of Home**
<img src="docs/screenshots/look.png" alt="Appearance" />

</td>
</tr>
<tr>
<td width="25%">

**Queue: song radio keeps going with similar songs; drag to reorder, or see what played**
<img src="docs/screenshots/queue.png" alt="Queue" />

</td>
<td width="25%">

**Stats: your top artists, albums and songs, and the time you listened**
<img src="docs/screenshots/stats.png" alt="Your stats" />

</td>
<td width="25%">

**Jam: share a link so friends can add songs, with the rules set by you**
<img src="docs/screenshots/jam.png" alt="Jam" />

</td>
<td width="25%">

**Widgets: now playing and your playlists on the home screen**
<img src="docs/screenshots/widgets.png" alt="Widgets" />

</td>
</tr>
<tr>
<td colspan="4">

**Landscape**: an icon rail, the page, and a docked player with lyrics and the queue
<img src="docs/screenshots/landscape.png" alt="Landscape layout" />

</td>
</tr>
</table>

## Features

- 🏠 **Home & Library**: home, playlists, albums, artists, search and library, with the NaviBeat and Explo mixes sorted into the same sections as the web UI ("Made For you", "Your top mixes", ...). In Liquid Glass it opens with other big cards and shelves each time
- 🗂 **Library Filters**: Spotify-style chips you can combine, with an X to clear them and Saved and Downloaded always first. Playlists, radios, mixes, albums and artists each have their own sub-filters, radios stay apart from your playlists, and you can sort, switch to a grid or hide mixes and radios
- 📻 **Song Radio & Autoplay**: tap a song and it starts at once, with similar songs queued behind it. When a queue runs out it keeps going the same way, or with downloaded songs when you're offline, and songs you haven't played come first
- 🔎 **Discovery**: shelves of albums you haven't played, ones like what you just heard, "released 20 years ago" and "jump back in"; "Fans also like" on artist pages; decades and genre radios; radios of the artists you play and playlists to explore in Search; recent searches and a shuffle of your whole library
- 👥 **Jams**: start a Jam from the player and share the link. Friends open it in a browser, or in the app, to add songs and vote to skip. You choose whether they can add, how many songs each can have waiting, how many votes skip, and whether their songs play in turns or at the end. It works on your Wi-Fi and over Tailscale
- 🎧 **Listening Now**: an icon on Home when someone else, or you on another app, is playing from your server
- 🔊 **Audio Output**: in Liquid Glass on Android 14 and newer, pick the speaker or headphones and set the volume from the player
- 🧩 **Widgets & Shortcuts**: a resizable now-playing widget and a playlist widget, both customizable and working with the app closed; long-press the icon for Liked Songs, a shuffle of your library and Search
- 🗓 **Queue Controls**: drag songs to reorder them, see what already played, set a sleep timer that fades out, change the speed, and shuffle without the same artist twice in a row
- 🚗 **Android Auto & Notification**: browse Liked Songs, playlists, mixes and downloads from the car, and like the current song from the notification
- 💧 **Two Styles**: Liquid Glass (Android 13 and newer) redraws the whole app after iOS 27: panes that refract what's behind them, a dock that shrinks as you scroll, menus that grow out of what you hold and a player that grows out of the mini one, in light and dark. Classic is the app as it was. Pick one in Settings > Appearance; it changes at once
- 🌌 **Aurora**: an animated night sky behind the app, with drifting and shooting stars. It takes its colours from the song or the page you're on, and its curtains rise and flash with the music, timed to what the speaker is playing
- 🎞 **Animated Headers**: albums slide their record out of the sleeve, playlists show a drifting wall of covers, mixes show a swipeable cover flow, artists get a photo ring over their releases, and genres fan their covers out like a hand of cards
- 📱 **Phones & Tablets**: a docked player in landscape, a labelled rail on tablets, a library column beside the page on landscape tablets and a player bar on portrait ones
- 👤 **Accounts & Servers**: sign in to several Navidrome servers and switch between them, each with its own downloads and library. Each server can have several addresses (LAN and public), pinged in parallel with the fastest one used and failover when one goes down; the address is checked as you type
- ⬇️ **Offline Downloads**: download playlists, albums or Liked Songs as Opus at the bitrate you pick. Pinned collections re-sync on launch, so rotating mixes pick up new songs and drop removed ones. Turn on automatic downloads to keep Liked Songs and your daily mixes on the phone
- 💾 **Instant Screens**: server answers are saved on disk, so screens open straight away and still work offline. Songs you're about to play are cached ahead of time so they start instantly. After Android closes the app you come back to the page you were on
- 📡 **Offline Scrobbling**: plays of downloaded songs are still reported to Navidrome. Scrobbles made offline are queued and sent with their original time
- ✅ **Playlists & Multi-select**: edit your own playlists in place (reorder, remove, rename, make public, delete), swipe a song right to play it next or left to queue it, and press and hold songs, playlists, albums or artists to play, queue, like, download, hide or add several to a playlist at once
- 📊 **Your Stats & Sharing**: your top artists, albums, songs, genre and decade, and the time you listened. Share a song, album or playlist as a public link through the server
- 🎤 **Synced Lyrics**: follow along line by line in the player
- 👤 **Artist Pages**: albums, singles and EPs, and appearances in their own sections; songs with several artists let you pick which one to open
- 🎨 **Look & Feel**: seven theme colours, your own, or the colours of your wallpaper; aurora palettes you can mix yourself; compact lists; a Vinyl or lyrics-first player and large controls; choose what Home shows and in which order; ten launcher icons, from glass notes over an aurora to the classic discs
- 👆 **Gestures & Buttons**: swipe the artwork or mini player to skip, swipe down to close the player; headset buttons play/pause, skip and go back
- ⏯ **Persistent Queue**: picks up where you left off
- 📶 **Quality Settings**: separate streaming quality for Wi-Fi and mobile data, ReplayGain, and a monthly data usage readout

## Nightcore radio

Start a radio from a song tagged **Nightcore** and each batch stays Nightcore, even after
you reopen the app. Library tracks need the genre tag. For outside tracks, Navidroid
looks for a Nightcore credit in the title or artist. If it runs out of matches, the radio
ends instead of filling the queue with originals. A title alone never turns on this rule.

## Discover with Octo

If your server runs Octo in front of Navidrome, use the Octo address for every connection
to that account. The app checks for `octoAcquisitions` automatically. With a direct Navidrome
connection, the familiar discovery shelves stay in Search.

In **Discover**, open the weekly playlist, start a radio based on a song you play, or tap
a recommendation. Search also groups songs outside your library under their own heading.
The cloud means you can stream the song. Tap its heart to save it to the server. If the
save fails, tap the retry arrow. The circled download arrow still means a copy on your phone.

If Octo can't verify a recording, the heart turns amber and the song shows “Couldn't
verify this version”. To keep that recording, tap its heart or choose **Save it anyway**
from the song menu. Liking a selection skips tracks waiting for this decision.

Servers running hibiki can also save a song after three listens. For an outside song,
navidroid reports a play at 90% or when playback finishes. Browsing a list won't start
streaming its outside songs.

[See the phone and tablet screenshots](docs/screenshots/discover/README.md)

## Tech Stack

| Layer | Choice |
|---|---|
| Language | Kotlin 2.4 |
| UI | Jetpack Compose, Material 3, Navigation 3, AGSL shaders (aurora, glass), Backdrop |
| Playback | Media3 (ExoPlayer + MediaLibraryService), OkHttp data source |
| Widgets | Jetpack Glance |
| Images | Coil 3, Palette |
| Server API | Navidrome (Subsonic / OpenSubsonic) |
| Build | Gradle (AGP 9), JDK 17+ |

## Quick Start

Grab the APK from [Releases](https://github.com/rene-roid/navidroid/releases) and sign in with your
Navidrome address, username and password. You can add more addresses (say, a LAN one) and more
accounts in Settings afterwards. Runs on Android 9 (API 28) and newer. Releases from 1.2.0 on update
in place.

> v1.0.0 and v1.1.0 install as `com.netease.cloudmusic`. Releases after that are
> `xyz.yuuki.navidroid` and won't update the old build in place, so install them fresh.

## Development

Needs **JDK 17+** and the Android SDK (compileSdk 37).

```sh
./gradlew assembleGithubRelease      # app/build/outputs/apk/github/release/app-github-release.apk
./gradlew installGithubDebug         # build and install on a connected device
./gradlew testGithubDebugUnitTest    # unit tests (library filters, mixes, jams, accounts, radio, search ranking, ...)
./gradlew lintGithubDebug            # lint
scripts/check-release-ctors.sh app/build/outputs/apk/github/release/app-github-release.apk
```

Every pull request runs the tests, the release build with that script, and lint on GitHub, for both flavors
(`.github/workflows/checks.yml`).

Run the release build on a device before shipping it, not just the debug one. R8 can strip classes that
Room and WorkManager create by reflection, which crashes the release build at launch; the keep rules are in
`app/keep-rules.pro` and the script above checks an APK for it.

There are two product flavors. `github` is the one to ship, as `xyz.yuuki.navidroid`. `xiaomi` installs
as `com.netease.cloudmusic`, a music app's package, because the Xiaomi 17 Pro's rear screen only plays
along with a fixed list of those.

## Project Structure

```
navidroid/
├── app/src/
│   ├── main/java/xyz/yuuki/navidroid/
│   │   ├── Api.kt              # Navidrome/Subsonic client, models, prefs, server racing, disk cache
│   │   ├── App.kt              # Application setup, network change handling, per-account paths
│   │   ├── Accounts.kt         # Account registry and path naming
│   │   ├── MainActivity.kt     # Entry point
│   │   ├── Library.kt          # Library filters, facets and sorting
│   │   ├── Mixes.kt            # NaviBeat / Explo mix grouping, Home shelves
│   │   ├── Discovery.kt        # Octo capabilities, server saves and radio rules
│   │   ├── Offline.kt          # Downloads, pinned collection sync, automatic pins
│   │   ├── PlaybackService.kt  # Media3 library service, scrobbling, autoplay, sleep timer
│   │   ├── Browse.kt           # Browse tree for Android Auto and other media browsers
│   │   ├── Covers.kt           # Covers by id for cars, the lock screen and other media browsers
│   │   ├── Jam.kt              # Jams: the host's local server, rules and guests
│   │   ├── Widget.kt           # Now playing widget (Glance)
│   │   ├── PlaylistWidget.kt   # Playlist widget and its configuration
│   │   ├── Shortcuts.kt        # Launcher shortcuts
│   │   ├── Stats.kt            # Your stats
│   │   ├── Levels.kt           # Loudness and beat detection for the aurora
│   │   └── ui/                 # Screens, headers, player, aurora, settings, theme
│   │       └── glass/          # Liquid Glass: material, controls, menus and sheets, shell, pages, player
│   └── test/                   # JUnit tests; the ones on ServerTest run the whole app against a mock server
├── design/                     # Landscape and tablet mockups
├── scripts/                    # check-release-ctors.sh, glass-icons.py
└── docs/                       # ROADMAP.md, how Liquid Glass is built and screenshots
```

## Credits

Liquid Glass stands on [Backdrop](https://github.com/Kyant0/AndroidLiquidGlass) by Kyant (Apache 2.0), which refracts
what's behind a pane, and on [ai-usage-companion](https://gitlab.com/896kb/ai-usage-companion) by 896kb (MIT), where the
feel of its lens and controls comes from. Its icons are [Framework7 Icons](https://github.com/framework7io/framework7-icons)
(MIT) and its typeface is [Inter](https://rsms.me/inter/) (OFL). Their notices are in [THIRD_PARTY.md](THIRD_PARTY.md).
