package xyz.yuuki.navidroid

enum class LibType { Playlists, Radios, Mixes, Albums, Artists }
enum class Facet { ByYou, ByOthers, Saved, Downloaded }
enum class LibSort { Default, Alphabetical, Creator }

data class LibFilter(val type: LibType? = null, val facets: Set<Facet> = emptySet()) {
    val active get() = type != null || facets.isNotEmpty()

    /** Picking a type keeps only the facets it offers. */
    fun pick(t: LibType?) = LibFilter(t, facets intersect FACETS.getValue(t).toSet())

    /** ByYou and ByOthers exclude each other. */
    fun toggle(f: Facet) = copy(
        facets = if (f in facets) facets - f else facets - (if (f == Facet.ByYou) Facet.ByOthers else if (f == Facet.ByOthers) Facet.ByYou else f) + f,
    )

    fun encode() = "${type?.name.orEmpty()}|${facets.joinToString(",") { it.name }}"

    companion object {
        fun decode(s: String): LibFilter {
            val p = s.split('|')
            return LibFilter(
                LibType.entries.firstOrNull { it.name == p[0] },
                p.getOrElse(1) { "" }.split(',').mapNotNull { n -> Facet.entries.firstOrNull { it.name == n } }.toSet(),
            )
        }
    }
}

/** Saved and Downloaded lead the chips under every type, so they never move. */
val ALWAYS = listOf(Facet.Saved, Facet.Downloaded)

/** The facet chips each type offers, in chip order; null is the unfiltered view. */
val FACETS: Map<LibType?, List<Facet>> = (listOf(null) + LibType.entries).associateWith { if (it == LibType.Playlists) ALWAYS + Facet.ByYou + Facet.ByOthers else ALWAYS }

private val RADIO_KINDS = setOf("artistradio", "genreradio", "artist-radio")

/** Which type filter a library row is under; downloaded genres only show with none picked. */
fun libType(t: Tile): LibType? = when {
    t.kind == Kind.Liked || t.kind == Kind.Playlist && t.mix == null -> LibType.Playlists
    t.kind == Kind.ArtistRadio || t.mix?.kind in RADIO_KINDS -> LibType.Radios
    t.mix != null -> LibType.Mixes
    t.kind == Kind.Album -> LibType.Albums
    t.kind == Kind.Artist -> LibType.Artists
    else -> null
}

/** Radios and Mixes chips only when there is something under them. */
fun visibleTypes(tiles: List<Tile>) = LibType.entries.filter { it != LibType.Radios && it != LibType.Mixes || tiles.any { t -> libType(t) == it } }

/** The type choices for Library when user-made playlists have their own tab: Playlists only if other people's, smart or offline ones are there. */
fun libraryTypes(tiles: List<Tile>): List<LibType> = listOf(LibType.Albums, LibType.Artists, LibType.Mixes, LibType.Radios, LibType.Playlists).filter {
    when (it) {
        LibType.Albums, LibType.Artists -> true
        LibType.Playlists -> tiles.any { t -> t.kind == Kind.Playlist && t.mix == null }
        else -> tiles.any { t -> libType(t) == it }
    }
}

/**
 * Splits what the library holds into the Playlists tab ([own] true), the rest of the library (false) or both (null).
 * Known playlist ids are split before [downloaded] is merged in, so a copy stays on its side and isn't shown twice;
 * one whose owner isn't known stays in Library.
 */
fun libraryPartition(
    playlists: List<Playlist>, rest: List<Tile>, downloaded: List<Tile>, user: String, hidden: Set<String>, own: Boolean?,
): List<Tile> {
    val shown = playlists.filter { it.id !in hidden }
    val (mine, others) = shown.partition { it.editableBy(user) && !it.weekly }
    val mineIds = mine.map { it.id }.toSet()
    val picked = when (own) {
        true -> mine.map(::libraryPlaylist)
        false -> others.map(::libraryPlaylist) + rest
        null -> shown.map(::libraryPlaylist) + rest
    }
    val keys = picked.mapTo(HashSet()) { "${it.kind}:${it.id}" }
    val extra = if (own == true) emptyList() else downloaded.filter { t ->
        val skip = t.kind == Kind.Playlist && (t.id in hidden || own == false && t.id in mineIds)
        !skip && keys.add("${t.kind}:${t.id}")
    }
    return picked + extra
}

/** Who made a row, as the library's subtitles spell it ("Playlist • owner", "Album • artist"). */
/** "Radio • NaviBeat", "Mix • NaviBeat": what a generated row is, by whom. */
fun generatedSubtitle(t: Tile) = "${if (libType(t) == LibType.Radios) "Radio" else "Mix"} • ${t.mix?.by}"

/** A playlist's row: generated ones say what they are, the rest "Playlist • owner" ("Smart playlist" for .nsp ones). */
fun libraryPlaylist(p: Playlist) = p.tile().let { it.copy(subtitle = if (p.mix != null) generatedSubtitle(it) else "${if (p.smart) "Smart playlist" else "Playlist"} • ${p.owner}") }

fun creator(t: Tile, user: String) = if (t.kind == Kind.Liked) user else t.mix?.by ?: t.subtitle.substringAfter(" • ", "")

/**
 * The rows the library shows, in order: Liked Songs first, then everything else, then (unfiltered only, when [showMixes])
 * every generated mix and radio, grouped at the end. [hit] is the search box.
 */
fun libraryRows(
    tiles: List<Tile>, f: LibFilter, sort: LibSort, user: String, showMixes: Boolean,
    saved: (Tile) -> Boolean, pinned: (Tile) -> Boolean, hit: (Tile) -> Boolean = { true },
): List<Tile> {
    val facets = f.facets intersect FACETS.getValue(f.type).toSet()
    val kept = tiles.filter { t ->
        (f.type == null || libType(t) == f.type) && hit(t) && facets.all {
            when (it) {
                Facet.ByYou -> creator(t, user) == user
                Facet.ByOthers -> creator(t, user) != user
                Facet.Saved -> saved(t)
                Facet.Downloaded -> pinned(t)
            }
        }
    }
    val ci = String.CASE_INSENSITIVE_ORDER
    val order = when (sort) {
        LibSort.Default -> compareBy<Tile> { !saved(it) }
        LibSort.Alphabetical -> compareBy(ci) { it.title }
        LibSort.Creator -> compareBy<Tile, String>(ci) { creator(it, user) }.thenBy(ci) { it.title }
    }
    val sorted = kept.sortedWith(compareBy<Tile> { it.kind != Kind.Liked }.then(order))
    if (f.type != null) return sorted
    fun generated(t: Tile) = libType(t).let { it == LibType.Radios || it == LibType.Mixes }
    return sorted.filterNot(::generated) + if (showMixes) sorted.filter(::generated) else emptyList()
}
