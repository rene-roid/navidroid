package xyz.yuuki.navidroid

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import org.json.JSONObject

val Playlist.weekly get() = comment.startsWith(WEEKLY_PREFIX)
private const val WEEKLY_PREFIX = "hibiki:weekly"

val Collection.displayDescription get() = description?.takeUnless { kind == Kind.Playlist && it.startsWith(WEEKLY_PREFIX) }

fun supportsDiscovery(response: JSONObject) =
    response.list("openSubsonicExtensions").any { it.s("name") == "octoAcquisitions" }

enum class LibraryState { Streaming, Saving, Held, Saved, Failed }

data class Acquisition(val state: LibraryState, val libraryId: String? = null, val keepKey: String? = null) {
    val busy get() = state == LibraryState.Saving
}

/** Octo lists the most recent attempt first. Album jobs don't describe an individual song. */
fun acquisitions(response: JSONObject): Map<String, Acquisition> = buildMap {
    for (row in response.getJSONObject("acquisitions").list("acquisition")) {
        val id = row.s("id") ?: continue
        if (row.s("kind") == "album" || id in this) continue
        if (row.optBoolean("keepAnyway")) {
            put(id, Acquisition(LibraryState.Held, keepKey = row.s("key")?.takeIf { it.isNotBlank() }))
            continue
        }
        val state = when (row.s("state")) {
            "done" -> LibraryState.Saved
            "failed", "error", "held", "cancelled", "canceled" -> LibraryState.Failed
            else -> LibraryState.Saving
        }
        put(id, Acquisition(state, row.s("libraryId")?.takeIf { it.isNotBlank() }))
    }
}

fun Song.libraryState(job: Acquisition?) =
    if (!isExternal) LibraryState.Saved else job?.state ?: LibraryState.Streaming

fun outsideSongs(songs: List<Song>, exclude: Set<String>) =
    songs.filter { it.isExternal && it.id !in exclude }.distinctBy { it.id }

private const val NIGHTCORE = "Nightcore"

private fun String.hasNightcoreTag() = split(';', ',', '/', '|').any { it.trim().equals(NIGHTCORE, ignoreCase = true) }

private val nightcoreCredit = Regex("night[ -]?core", RegexOption.IGNORE_CASE)

val Song.hasNightcoreGenre get() = genre?.hasNightcoreTag() == true || genres.any { it.hasNightcoreTag() }
val Song.radioSeed get() = RadioSeed(id, hasNightcoreGenre, artist)

// Octo's outside tracks have no genre. A version credit can qualify a result, never a seed.
private fun Song.isNightcoreVersion() = if (isExternal) {
    nightcoreCredit.containsMatchIn(title) || nightcoreCredit.containsMatchIn(artist) ||
        artists.any { nightcoreCredit.containsMatchIn(it.second) }
} else hasNightcoreGenre

data class RadioSeed(val id: String, val nightcoreOnly: Boolean, val artist: String) {
    val requiredGenre get() = NIGHTCORE.takeIf { nightcoreOnly }

    fun related(songs: List<Song>) = if (nightcoreOnly) songs.filter { it.isNightcoreVersion() } else songs

    val versionQuery: String? get() {
        if (!nightcoreOnly) return null
        val name = artistNames(artist).firstOrNull { !nightcoreCredit.matches(it) && it != "Unknown artist" }
        return name?.let { "nightcore $it" }
    }

    suspend fun outsidePicks(similar: List<Song>, search: suspend (String) -> List<Song>): List<Song> {
        val matches = outsideSongs(related(similar), setOf(id))
        val query = versionQuery ?: return matches
        if (matches.size >= 25) return matches
        val results = try {
            search(query)
        } catch (e: Exception) {
            if (e is CancellationException || matches.isEmpty()) throw e
            return matches
        }
        val more = outsideSongs(related(results), matches.mapTo(mutableSetOf(id)) { it.id })
        return (matches + more).take(25)
    }
}

/** The current song governs the whole batch. Older songs constrain only their own contributions. */
suspend fun autoplayPicks(
    seeds: List<RadioSeed>,
    exclude: Set<String>,
    similar: suspend (String) -> List<Song>,
    random: suspend (String?) -> List<Song>,
): List<Song> = coroutineScope {
    val current = seeds.firstOrNull() ?: return@coroutineScope emptyList()
    fun eligible(songs: List<Song>) = current.related(songs).filter { it.id !in exclude }.distinctBy { it.id }
    val picks = seeds.map { seed ->
        async {
            val songs = runCatching { similar(seed.id) }.getOrElse {
                if (it is CancellationException) throw it
                emptyList()
            }
            seed.related(songs)
        }
    }.awaitAll().flatten()
    eligible(picks).ifEmpty { eligible(random(current.requiredGenre)) }
}

/** Only automatic transitions count. A manual skip or a failed stream must never change the seed. */
class DiscoveryRadio(first: RadioSeed) {
    private val nightcoreOnly = first.nightcoreOnly
    private var latest = first

    fun finished(seed: RadioSeed) { latest = seed }

    fun seed(remaining: Int): RadioSeed? {
        if (remaining !in 0..5) return null
        return latest.copy(nightcoreOnly = nightcoreOnly)
    }
}

/** Remove contiguous runs from the end so earlier timeline indices stay valid, even with shuffle. */
fun clearRanges(order: List<Int>, current: Int, include: (Int) -> Boolean = { true }): List<IntRange> {
    val at = order.indexOf(current)
    if (at < 0) return emptyList()
    val ranges = mutableListOf<IntRange>()
    for (i in order.drop(at + 1).filter(include).sortedDescending()) {
        val previous = ranges.lastOrNull()
        if (previous != null && previous.first == i + 1) ranges[ranges.lastIndex] = i..previous.last
        else ranges += i..i
    }
    return ranges
}

fun scrobbleDue(external: Boolean, durationMs: Long, heardMs: Long, ended: Boolean): Boolean =
    if (external) ended || durationMs > 0 && heardMs * 10 >= durationMs * 9
    else heardMs >= if (durationMs > 0) minOf(durationMs / 2, 240_000) else 240_000

/** A successful star can precede its job, and a retry can briefly show the previous failure. */
fun nextAcquisition(old: Acquisition?, row: Acquisition?, pendingMs: Long?): Acquisition? {
    if (pendingMs != null) {
        if (pendingMs < 0) return old
        // A poll started before confirmation can still contain the original hold.
        if (old?.keepKey != null && old.keepKey == row?.keepKey) return old
        if (pendingMs < 6_000 && (row == null || row.state == LibraryState.Failed)) return old
    }
    if (row != null) return row
    return if (old?.state == LibraryState.Saving) Acquisition(LibraryState.Failed) else old
}

fun recentSeeds(recent: List<Song>, played: List<Song>) =
    (recent + played).distinctBy { it.artistId ?: it.artist }.take(6)

enum class QueueMode {
    Standard, Discovery, Cleared;

    companion object {
        fun start(song: Song?) = if (song?.isExternal == true) Discovery else Standard
        fun restore(saved: String, song: Song?) = entries.firstOrNull { it.name == saved } ?: start(song)
    }
}

/** A station keeps its starting genre rule. A regular queue uses each song's own tags for autoplay. */
data class QueuePolicy(val mode: QueueMode, val nightcoreOnly: Boolean? = null) {
    fun seed(song: Song) = RadioSeed(song.id, nightcoreOnly ?: song.hasNightcoreGenre, song.artist)

    companion object {
        fun restore(saved: JSONObject, song: Song?): QueuePolicy {
            val mode = QueueMode.restore(saved.optString("mode"), song)
            return QueuePolicy(mode, if (saved.isNull("nightcoreOnly")) null else saved.optBoolean("nightcoreOnly"))
        }
    }
}
