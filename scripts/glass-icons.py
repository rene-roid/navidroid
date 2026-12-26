#!/usr/bin/env python3
"""Writes GlassIcons.kt from the SVGs of framework7-icons (MIT). Usage: glass-icons.py <svg folder> <GlassIcons.kt>"""
import re, sys

src, out = sys.argv[1:3]
# Ours: (SVG, the Material icons it stands in for in the shared screens).
ICONS = dict(
    Home=("house_fill", "Home"), Discover=("compass_fill", "Explore"), Search=("search", "Search"),
    Library=("square_stack_fill", "LibraryMusic"), Play=("play_fill", "PlayArrow"), Pause=("pause_fill", "Pause"),
    Next=("forward_fill", "SkipNext"), Previous=("backward_fill", "SkipPrevious"), More=("ellipsis", "MoreVert MoreHoriz"),
    Back=("chevron_left", "ArrowBack"), Forward=("chevron_right", "KeyboardArrowRight ArrowForwardIos"),
    Up=("chevron_up", "KeyboardArrowUp"), Down=("chevron_down", "KeyboardArrowDown"), UpDown=("chevron_up_chevron_down", "UnfoldMore"),
    Heart=("heart", "FavoriteBorder"), HeartFill=("heart_fill", "Favorite"), Add=("plus", "Add"), Check=("checkmark_alt", "Check"),
    Lyrics=("quote_bubble", ""), LyricsFill=("quote_bubble_fill", ""), Queue=("list_bullet", ""), Shuffle=("shuffle", "Shuffle"),
    Repeat=("repeat", "Repeat"), RepeatOne=("repeat_1", "RepeatOne"), Endless=("infinite", "AllInclusive"),
    VolumeLow=("speaker_fill", ""), VolumeHigh=("speaker_3_fill", "VolumeUp"), Close=("xmark", "Close"), Clear=("xmark_circle_fill", ""),
    Person=("person_fill", "Person"), PlayNext=("text_insert", "PlaylistPlay"), PlayLast=("text_append", "QueueMusic"),
    AddToPlaylist=("text_badge_plus", "PlaylistAdd"), Artist=("music_mic", ""), Album=("square_stack", "Album"),
    Playlist=("music_note_list", ""), Note=("music_note", ""), Trash=("trash", ""), History=("clock", "History"),
    Sun=("sun_max_fill", ""), Moon=("moon_fill", ""), SleepTimer=("moon_zzz_fill", "Bedtime"), Auto=("circle_lefthalf_fill", ""),
    Drop=("drop_fill", ""), Radio=("dot_radiowaves_left_right", "Radio"), Settings=("gear_alt_fill", "Settings"),
    Download=("arrow_down_circle", ""), Downloaded=("arrow_down_circle_fill", "ArrowCircleDown DownloadForOffline"),
    Refresh=("arrow_clockwise", "Refresh"), Sync=("arrow_2_circlepath", "Sync"), Share=("square_arrow_up", "Share"), Link=("link", "Link"),
    Copy=("doc_on_doc", "ContentCopy"), Wifi=("wifi", "Wifi"), Cellular=("antenna_radiowaves_left_right", "SignalCellularAlt"),
    Server=("rectangle_stack_fill", "Dns"), Storage=("tray_2_fill", "Storage"), Hide=("eye_slash", "VisibilityOff"), Show=("eye", "Visibility"),
    People=("person_2_fill", "Groups"), Drag=("line_horizontal_3", "DragHandle"), Offline=("wifi_slash", "CloudOff"), Cloud=("cloud", "CloudQueue"),
    Tune=("slider_horizontal_3", "Tune"), Swap=("arrow_right_arrow_left", "SwapHoriz"), Speed=("speedometer", "Speed"),
    Palette=("paintbrush_fill", "Palette"), New=("burst_fill", "NewReleases"), Lock=("lock_fill", "Lock"), Info=("info_circle_fill", "Info"),
    Quality=("hifispeaker_fill", "HighQuality"), Equalizer=("waveform", "GraphicEq"), Licenses=("doc_text_fill", "Gavel"),
    Error=("exclamationmark_circle", "ErrorOutline"), Edit=("pencil", "Edit"), Code=("chevron_left_slash_chevron_right", "Code"),
    Bug=("ant_fill", "BugReport"), Stats=("chart_bar_alt_fill", "BarChart"), Sparkles=("sparkles", "AutoAwesome"),
    Logout=("square_arrow_right", "Logout"), Grid=("square_grid_2x2_fill", ""), List=("list_bullet", ""), Pin=("pin_fill", ""), Folder=("folder_fill", ""),
    Phone=("device_phone_portrait", ""), Headphones=("headphones", ""), Tv=("tv", ""),
)
# Audio output: not in the set, drawn by hand on its 56 grid.
OUTPUT = ("M 28 33.5 L 41.5 48.6 C 42.6 49.9 41.9 51.4 40.3 51.4 L 15.7 51.4 C 14.1 51.4 13.4 49.9 14.5 48.6 Z "
    "M 28 5 C 15.3 5 5 15.3 5 28 C 5 35.3 8.4 41.8 13.7 46 L 16.2 43.2 C 11.7 39.6 8.8 34.1 8.8 28 C 8.8 17.4 17.4 8.8 28 8.8 C 38.6 8.8 47.2 17.4 47.2 28 C 47.2 34.1 44.3 39.6 39.8 43.2 L 42.3 46 C 47.6 41.8 51 35.3 51 28 C 51 15.3 40.7 5 28 5 Z "
    "M 28 13.5 C 20 13.5 13.5 20 13.5 28 C 13.5 32.7 15.7 36.9 19.2 39.6 L 21.7 36.8 C 19 34.8 17.3 31.6 17.3 28 C 17.3 22.1 22.1 17.3 28 17.3 C 33.9 17.3 38.7 22.1 38.7 28 C 38.7 31.6 37 34.8 34.3 36.8 L 36.8 39.6 C 40.3 36.9 42.5 32.7 42.5 28 C 42.5 20 36 13.5 28 13.5 Z")
lines, material = [f'    val Output by icon("{OUTPUT}")'], []
for name, (f, stands) in ICONS.items():
    svg = open(f"{src}/{f}.svg").read()
    ds = re.findall(r'<path[^>]*? d="([^"]+)"', svg)
    assert ds and svg.count("<path") == len(ds) and not re.search(r"<(circle|rect|polygon|g )", svg), f
    moved = re.findall(r'transform="([^"]+)"', svg)
    assert len(moved) in (0, len(ds)) and len(set(moved)) <= 1, f
    x, y = 0, 0
    if moved:
        n = re.fullmatch(r"translate\(([\d.]+)[ ,]?([\d.]+)?\)", moved[0])
        x, y = n[1], n[2] or 0
    d = re.sub(r"\s+", " ", " ".join(ds))
    lines.append(f'    val {name} by icon("{d}", {x}f, {y}f{", true" if "evenodd" in svg else ""})')
    material += [f'    "{m}" to {{ GlassIcons.{name} }},' for m in stands.split()]
open(out, "w").write('''// Written by scripts/glass-icons.py from framework7-icons (MIT, © Vladimir Kharlampidi). Don't edit by hand.
package xyz.yuuki.navidroid.ui.glass

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

private fun icon(d: String, x: Float = 0f, y: Float = 0f, evenOdd: Boolean = false) = lazy {
    ImageVector.Builder(defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 56f, viewportHeight = 56f)
        .addGroup(translationX = x, translationY = y)
        .addPath(addPathNodes(d), if (evenOdd) PathFillType.EvenOdd else PathFillType.NonZero, fill = SolidColor(Color.Black))
        .clearGroup().build()
}

object GlassIcons {
''' + "\n".join(lines) + '''
}

/** What stands in for each Material icon, by its name without the family, in screens both styles share. */
private val material: Map<String, () -> ImageVector> = mapOf(
''' + "\n".join(material) + '''
)

fun glassIcon(i: ImageVector) = material[i.name.substringAfterLast('.')]?.invoke() ?: i
''')
print(len(lines), "icons")
