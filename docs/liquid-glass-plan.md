# Liquid Glass: plan

Navidroid gets a second look, **Liquid Glass**, next to today's, now called **Classic**. Settings > Appearance >
Style picks one, it applies at once and is saved. Playback, network and download code does not change.

## Rules

- Default: Liquid Glass from Android 13 (API 33, the first with `RuntimeShader`), Classic below, where the selector
  explains why it's locked. minSdk stays at 28. Someone who already picked a style keeps it.
- Classic is pixel for pixel what `main` draws.
- Both styles reach every function. A setting works in both, or is hidden in one and the page says why.
- Liquid Glass follows the phone's light or dark mode, or is fixed to one of them. The user's accent colour rules in
  it too, darkened or lightened only as far as it takes to be read on white or on black.
- Nothing is drawn or animated while something else covers it whole. Reduced motion (system animations off) stops
  decoration, not scrolling.

## Shape of the code

Three layers, so that no screen is left half in Material and no logic is written twice:

1. **Tokens.** `Theme.kt`'s colours (`Bg`, `Surface`, `Elevated`, `Tile`, `Sub`, `Faint`) become style aware, and `Ink`
   replaces the hard-coded white of text and icons. In Classic they are the constants of today.
2. **Shims** (`ui/glass/Material.kt`). Functions with Material's names and parameters: `AlertDialog`, `ModalBottomSheet`,
   `DropdownMenu`, `Switch`, `Slider`, `Button`, `TextButton`, `IconButton`, `Icon`, `RadioButton`, `FilterChip`,
   `OutlinedTextField`, progress indicators... In Classic each one calls Material's with the same arguments; in Liquid
   Glass it draws ours. A screen changes its imports, and its dialogs, menus and sheets come along.
3. **Pages of its own** where the layout differs: shell, dock, Home, Search, Library, collections, artist and player.
   They call the same loaders, `PlayerState`, `Likes`, `Saves`, `Offline`, `Selection` as Classic's.

| File in `ui/glass/` | What it has | From Ondas |
|---|---|---|
| `Palette.kt` | semantic colours, Inter text styles, style preferences | Tema |
| `Physics.kt` | SwiftUI springs, UIScrollView fling and bounce | Fisica |
| `Glass.kt` | the material, press glow, merging drops, scroll edge | Cristal |
| `Liquid.kt` | lens, switch, slider, segmented control (attribution kept) | Liquido |
| `GlassIcons.kt` | generated from framework7-icons | Iconos |
| `Overlays.kt` | host for menus, dialogs and sheets above the page | Menu, Hoja |
| `Material.kt` | the shims | new |
| `Stack.kt` | interruptible push and pop over `Nav`'s own stack, a fade between tabs, swipe back, predictive back | Navegacion |
| `Dock.kt` | tab bar and mini player | Dock |
| `Rail.kt` | sidebar on wide screens | Casco |
| `GlassShell.kt`, `Bar.kt` | layers, top bar | Casco |
| `Fields.kt`, `FilterBar.kt` | search field and chips, Library's floating filters | new |
| `SettingsPanes.kt` | Settings as a list and a page where there's width | new |
| `Page.kt` | page scaffold, sections, carousels, rows, covers | Paginas, Piezas |
| `GlassPlayer.kt` | player, lyrics, queue | Sonando |
| `GlassHome.kt`, `GlassDiscover.kt`, `GlassSearch.kt`, `GlassLibrary.kt`, `GlassCollection.kt`, `GlassSettings.kt` | pages | Paginas |

## Screens

| Screen | Liquid Glass |
|---|---|
| Shell, phone portrait | four tabs in one capsule (Home, Search, Library, Playlists), mini player above, both shrink into a row on scroll |
| Shell, landscape and tablet | glass sidebar (rail on phones, labelled with the library on tablets), mini player floating at the bottom, player in two panes; where height is short, titles go on the line of the buttons |
| Home | large title with greeting, Downloads, Discover and the avatar in the bar, quick picks as a compact grid, Listening now, Home's sections in the chosen order |
| Discover, More, Stats, Jam, Downloads | page scaffold, rows and cards restyled |
| Search | field that rises into the bar, recents, genres and decades as coloured cards, results by kind |
| Library | everything but the user's own playlists: search, filters floating over the mini player, menu for order and layout, list (in two columns with room) or grid |
| Playlists | the ones the user made, and a row to make another |
| Album, playlist, mix, genre, decade, liked | cover, words and buttons on the app's own page (beside the songs in landscape), with what's known of it shown before it loads; a playlist is edited in a sheet |
| Artist | same head, popular, albums, similar |
| Player | one glass that grows from the mini, one flying cover, lyrics, queue, volume, output |
| Settings and its pages, login, widget setup | grouped cards, glass switches, sliders, sheets and dialogs; with width, an iPad's list and page |
| Song menu, share menu, multi-select | glass panel that grows from the button or the pressed row; floating glass bar |

## Settings in Liquid Glass

| Setting | Effect |
|---|---|
| Theme colour, wallpaper colour | accent everywhere |
| List density | row height and cover size |
| Now Playing style | cover, turning record, or lyrics open by themselves |
| Large controls | bigger transport and titles |
| Home order and hidden sections | same |
| App icon | same |
| Aurora | off by default in this style, own switch: when on, the sky is behind the pages in dark mode, with every aurora option but the two that take a page's colours, which pages here don't have |
| New: Appearance, Glass tint, Living background, Haptics | only here |

## Decided on the way

- Logic both styles need left the screens for holders with no drawing in them (`HomeState`, `DiscoverState`, `Hits`,
  `LibraryRows`, `PlaylistEdit`...). Classic draws from them what it drew before.
- A page is never the colour of a cover: it stays white or black, and the cover is its colour. What a page was opened from
  already tells its cover and title, so nothing grey is seen unless it takes a while.
- A held button lights up on dark glass, and on white glass takes a shade inside a bright rim: light added to white isn't seen.
- Glass has a limit to how light (dark mode) or dark (light mode) it gets, whatever is behind it.
- What moves by itself (bars, headers, aurora, spinners) stops while its page is covered. The dock never shrinks with
  a screen reader on.
- An overlay has a composition of its own, so that it hears what changes in its caller while it opens.
- A touch that Android takes away for a swipe home or back leaves everything as it was, so nothing acts on touch down.
- What a finger can do, a keyboard can too, and closing something open takes it back to where it was.
- A swipe from the left edge goes back whatever is under it, a song or a carousel, and the page under one that's leaving can be used at once.

## Order

1. Baseline: captures of Classic from `main`, phone and tablet, portrait and landscape.
2. Tokens, preferences and their test, palette, physics, glass, controls, icons, overlays, shims.
3. Shell, dock, stack, page scaffold. The app runs in Liquid Glass with Classic's pages inside.
4. Pages, in parallel, one owner per file; player.
5. Review in the emulator, both styles; adversarial review of the diff; fixes.
6. Release build, performance, README and credits.

## Risks and how each is checked

| Risk | Check |
|---|---|
| Classic changes by accident | same screens captured before and after, compared pixel by pixel where nothing moves |
| A shader fails only at run time | every glass screen opened in the R8 release build, `logcat -b crash` and `RuntimeShader` errors |
| A glass reads a layer that holds it (endless recording) | two layers only, page and whole; overlays read those below them |
| Slow on a phone | `gfxinfo` in release after `cmd package compile -m speed`: scrolling, opening the player, menus |
| Text unreadable on glass or on covers | tint floor for panels, luminance ceiling behind white text, light and dark captures, Clear end of the slider |
| Large font, 3-button navigation, cutouts | captures at font scale 1.3 with 3 buttons |
| Accessibility lost with hand-made controls | roles, states and custom actions; covered layers leave the semantics tree; hidden controls leave the composition |
| Stack saved and restored, shortcuts, links | `Nav` stays the only source of truth; the animated stack follows it |
