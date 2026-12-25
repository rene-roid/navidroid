package xyz.yuuki.navidroid

import android.app.Notification
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import androidx.media3.common.C
import androidx.media3.database.DatabaseProvider
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.TransferListener
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.CacheWriter
import androidx.media3.datasource.cache.ContentMetadata
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.NoOpCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadManager
import androidx.media3.exoplayer.offline.DownloadNotificationHelper
import androidx.media3.exoplayer.offline.DownloadRequest
import androidx.media3.exoplayer.offline.DownloadService
import androidx.media3.exoplayer.scheduler.Requirements
import androidx.media3.exoplayer.scheduler.Scheduler
import coil3.imageLoader
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.Request
import okio.ByteString.Companion.toByteString
import org.json.JSONObject
import java.io.File
import java.io.InterruptedIOException
import java.nio.file.Files
import xyz.yuuki.navidroid.ui.coverRequest
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/** Song URIs are resolved against whichever endpoint is active when the bytes are actually fetched. */
fun songUri(id: String, downloadBitrate: Int? = null, external: Boolean = false): Uri =
    Uri.parse("navidroid://song/$id" + (downloadBitrate?.let { "?dl=$it" } ?: if (external) "?external=1" else ""))

data class Pin(val kind: Kind, val id: String) {
    override fun toString() = "$kind:$id"

    companion object {
        fun parse(s: String) = s.split(':', limit = 2).let { Pin(Kind.valueOf(it[0]), it[1]) }
    }
}

/**
 * Downloads live in one Media3 cache keyed by song id, so the player reads a downloaded song
 * from disk no matter which endpoint it was fetched from. Pinned collections (playlists, albums,
 * Liked Songs) are re-fetched on [sync]: new songs get downloaded and dropped ones get removed,
 * which keeps the rotating NaviBeat/Explo mixes current.
 */
/** The mix kinds "Keep your daily mixes downloaded" covers. */
val DAILY_MIX_KINDS = setOf("dailymix", "discovery", "onrepeat")

/** What lists show of a pinned collection, kept in memory: its snapshot holds every song in full, a megabyte for a long playlist. */
class Kept(val tile: Tile, val artistId: String?, val songs: List<String>)

/**
 * Pins after the automatic-download switches [want] them: adds what is missing and drops what an earlier run added
 * that is no longer wanted. [tracked] are the pins automation added, so a pin the user made by hand is never dropped.
 * Returns the new pins and the new tracked list.
 */
fun autoPinPlan(pins: List<Pin>, tracked: List<Pin>, want: List<Pin>): Pair<List<Pin>, List<Pin>> =
    ((pins - tracked.filter { it !in want }.toSet() + want).distinct()) to (tracked.filter { it in want } + want.filter { it !in pins }).distinct()

/** The bitrate in a stream cache [key], "<song id>@<bitrate>mp3" or "…opus"; 0 is the original file. Null for a song from outside the library, which has just the one. */
fun keyBitrate(key: String): Int? = key.substringAfterLast('@').removeSuffix("mp3").removeSuffix("opus").toIntOrNull()

/**
 * Which of the copies of a song kept [whole], by their keys, plays instead of a stream at [wanted] kbps: [compact], the one
 * the cache swapped in, or else the best there is. One below [wanted] only does when the server is out of reach.
 */
fun copyToPlay(whole: List<String>, compact: String, wanted: Int, online: Boolean): String? {
    fun rate(br: Int) = if (br == 0) Int.MAX_VALUE else br
    return compact.takeIf { it in whole }
        ?: whole.mapNotNull { k -> keyBitrate(k)?.let { k to rate(it) } }.filter { !online || it.second >= rate(wanted) }.maxByOrNull { it.second }?.first
}

class Offline(private val app: App) {
    // Media3's database has one list of downloads for the whole app, so every account but the first gets a database of its own.
    private val db: DatabaseProvider = if (app.account == DEFAULT_ACCOUNT) StandaloneDatabaseProvider(app) else
        object : SQLiteOpenHelper(app, accountDb(app.account), null, 1), DatabaseProvider {
            override fun onCreate(db: SQLiteDatabase) {}
            override fun onUpgrade(db: SQLiteDatabase, old: Int, new: Int) {}
        }
    val cache = SimpleCache(app.dir("media"), NoOpCacheEvictor(), db)
    /** Songs heard or preloaded while streaming; the oldest go first. */
    private val streamCache = SimpleCache(app.cacheDir("stream"), LeastRecentlyUsedCacheEvictor(1L shl 30), db)
    /** A link per cover id, into [coverBlobs], which holds each distinct picture once by its SHA-256. */
    private val covers = app.dir("covers").apply { mkdirs() }
    private val coverBlobs = File(covers, "blobs").apply { mkdirs() }
    private val snapshots = app.dir("collections").apply { mkdirs() }

    private val upstream = ResolvingDataSource.Factory(
        // The API's client: songs reuse its warm connections instead of a fresh TCP and TLS handshake each.
        OkHttpDataSource.Factory(app.api.http).setContentTypePredicate { type ->
            // Subsonic can return a JSON or XML error with HTTP 200. Never cache it as audio.
            type == null || !type.contains("json", true) && !type.contains("xml", true) && !type.startsWith("text/", true)
        },
    ) { spec ->
        val u = spec.uri
        if (u.scheme != "navidroid") spec
        else spec.withUri(Uri.parse(
            u.getQueryParameter("dl")?.let { app.api.downloadUrl(u.lastPathSegment!!, it.toInt()) }
                ?: app.api.streamUrl(u.lastPathSegment!!, u.getQueryParameter("br")?.toInt() ?: app.streamBitrate),
        ))
    }

    /** Songs kept while streaming, by the key and address of a [Copy]. */
    private val streamed = CacheDataSource.Factory()
        .setCache(streamCache)
        .setFlags(CacheDataSource.FLAG_BLOCK_ON_CACHE)
        .setUpstreamDataSourceFactory(upstream)

    /** Downloaded songs. Nothing to fall back on: should one go while it plays, the player starts it over from another copy. */
    private val downloaded = CacheDataSource.Factory().setCache(cache).setCacheWriteDataSinkFactory(null)

    private val compacted = CacheDataSource.Factory().setCache(streamCache).setUpstreamDataSourceFactory(upstream)
    private val compacting = AtomicBoolean()

    private fun compactKey(id: String) = "$id@${app.prefs.downloadBitrate}opus"

    private fun isWhole(key: String, cache: SimpleCache = streamCache) =
        ContentMetadata.getContentLength(cache.getContentMetadata(key)).let { it > 0 && cache.isCached(key, 0, it) }

    /** Where all the bytes of a song come from: [from], under [key], and for the missing ones the server at [uri]. */
    private class Copy(val from: CacheDataSource.Factory, val key: String, val uri: Uri) {
        fun spec(like: DataSpec) = like.buildUpon().setUri(uri).setKey(key).build()
    }

    /**
     * The copy of a song to play right now: the download, one already heard whole, or a stream at the quality for this network.
     * Streams are kept by bitrate, so a song heard on mobile data doesn't stick at that quality on Wi-Fi; "mp3" leaves
     * behind the entries cut short by the old length estimates.
     */
    private fun copyOf(id: String, uri: Uri): Copy {
        if (uri.getQueryParameter("external") != null) return Copy(streamed, "$id@stream", uri)
        // Asked of the files and not of [states]: half a download is no use, as the rest would come in another format.
        if (isWhole(id, cache)) return Copy(downloaded, id, uri)
        val br = app.streamBitrate
        val whole = streamCache.keys.filter { it.startsWith("$id@") && isWhole(it) }
        val key = copyToPlay(whole, compactKey(id), br, app.api.online.value) ?: "$id@${br}mp3"
        // Asked for as [key] says: whole or not, it can be cleared or make room for others while it plays.
        return Copy(streamed, key, uri.buildUpon().appendQueryParameter(if (key.endsWith("opus")) "dl" else "br", "${keyBitrate(key)}").build())
    }

    /**
     * One song as the player reads it, from the same [Copy] first to last. The player opens it again after a seek or a
     * dropped connection, by then maybe on another network, and another copy has other bytes in the same place.
     */
    private inner class SongSource : DataSource {
        private val listeners = mutableListOf<TransferListener>()
        private var copy: Copy? = null
        private var source: DataSource? = null

        override fun open(spec: DataSpec): Long {
            val c = copy ?: copyOf(spec.key ?: spec.uri.lastPathSegment!!, spec.uri).also { copy = it }
            val s = source ?: c.from.createDataSource().also { s -> source = s; listeners.forEach(s::addTransferListener) }
            return s.open(c.spec(spec))
        }

        override fun addTransferListener(l: TransferListener) {
            listeners += l
            source?.addTransferListener(l)
        }

        override fun read(buffer: ByteArray, offset: Int, length: Int) = source!!.read(buffer, offset, length)
        override fun getUri() = source?.uri
        override fun getResponseHeaders() = source?.responseHeaders.orEmpty()
        override fun close() { source?.close() }
    }

    /**
     * Swaps whole songs in the stream cache that sit above download quality for an Opus copy at it, a
     * fraction of the size, so the cache holds several times more. Leaves [keep] (playing and up next)
     * alone, and only runs on Wi-Fi, as each song is fetched again.
     */
    fun compact(keep: Set<String>) {
        val target = app.prefs.downloadBitrate
        if (target == 0 || app.metered || !compacting.compareAndSet(false, true)) return
        app.scope.launch(Dispatchers.IO) {
            try {
                for (key in streamCache.keys.toList()) {
                    if (app.metered) break
                    val id = key.substringBeforeLast('@')
                    val br = key.substringAfterLast('@').takeIf { it.endsWith("mp3") }?.removeSuffix("mp3")?.toIntOrNull() ?: continue
                    // Same rule as downloads: re-encoding a song that is already small costs quality and saves little.
                    if (id in keep || br in 1..target * 5 / 4 || !isWhole(key)) continue
                    val copy = compactKey(id)
                    runCatching { CacheWriter(compacted.createDataSource(), DataSpec.Builder().setUri(songUri(id, target)).setKey(copy).build(), null, null).cache() }
                    streamCache.removeResource(if (isWhole(copy)) key else copy)
                }
            } finally {
                compacting.set(false)
            }
        }
    }

    private val allowedStreams = MutableStateFlow<Set<String>>(emptySet())

    // Media3 can buffer several short tracks inside its five-minute window. Wait on its loader
    // thread before taking a cache lock, so skipping can cancel the wait and the next preload can run.
    val playback = ResolvingDataSource.Factory({ SongSource() }) { spec ->
        val uri = spec.uri
        if (uri.getQueryParameter("external") != null) {
            val id = uri.lastPathSegment
            try {
                runBlocking { allowedStreams.first { id in it } }
            } catch (_: InterruptedException) {
                throw InterruptedIOException("Playback changed")
            }
        }
        spec
    }

    /** Reads [song] ahead into the stream cache, all of it or its first [bytes], the same copy the player would pick. */
    private inner class Ahead(val song: Song, val bytes: Long = C.LENGTH_UNSET.toLong()) {
        @Volatile private var stopped = false
        @Volatile private var writer: CacheWriter? = null

        fun run() {
            val copy = copyOf(song.id, songUri(song.id, external = song.isExternal))
            val w = CacheWriter(copy.from.createDataSource(), DataSpec.Builder().setUri(copy.uri).setKey(copy.key).setLength(bytes).build(), null, null)
            writer = w
            if (!stopped) runCatching { w.cache() }
        }

        fun stop() {
            stopped = true
            writer?.cancel()
        }
    }

    private var preloading: Ahead? = null

    /** Fetches [song] into the stream cache in the background, so skipping to it starts instantly, even offline. */
    fun preload(currentId: String?, song: Song?) {
        allowedStreams.value = setOfNotNull(currentId, song?.id)
        if (song != null && song.id == preloading?.song?.id) return
        preloading?.stop()
        preloading = null
        if (song == null || isDownloaded(song.id)) return
        val ahead = Ahead(song)
        preloading = ahead
        app.scope.launch(Dispatchers.IO) { ahead.run() }
        // The notification, mini player and full player covers.
        for (size in listOf(120, 600)) song.coverArt?.let { app.imageLoader.enqueue(coverRequest(app, it, size).build()) }
    }

    private var warming = emptyList<Ahead>()

    /**
     * Caches the opening of the first few [songs] of a screen the user just opened, so tapping one
     * plays at once while the rest streams in behind it.
     */
    // ponytail: first 5 songs, 512 KB each (~30 s at 128 kbps); warm around the scroll position if people tap deeper.
    fun warm(songs: List<Song>) {
        warming.forEach(Ahead::stop)
        val todo = songs.take(5).filterNot { it.isExternal || isDownloaded(it.id) }.map { Ahead(it, 512 * 1024) }
        warming = todo
        app.scope.launch(Dispatchers.IO) { todo.forEach(Ahead::run) }
    }

    val manager = DownloadManager(app, db, cache, upstream, Executors.newFixedThreadPool(4)).apply {
        maxParallelDownloads = 4
        requirements = requirementsFor(app.prefs.wifiOnlyDownloads)
    }
    val notifications by lazy { DownloadNotificationHelper(app, CHANNEL) }

    /** Download state per song id. */
    val states = MutableStateFlow<Map<String, Int>>(emptyMap())
    val pins = MutableStateFlow(app.prefs.pins.map(Pin::parse))
    val syncing = MutableStateFlow(false)
    private val ready = CompletableDeferred<Unit>()

    init {
        manager.addListener(object : DownloadManager.Listener {
            override fun onInitialized(m: DownloadManager) = reload()
            override fun onDownloadChanged(m: DownloadManager, d: Download, e: Exception?) = states.update { it + (d.request.id to d.state) }
            override fun onDownloadRemoved(m: DownloadManager, d: Download) = states.update { it - d.request.id }
        })
        // Off the main thread, as when another app's request for a cover is what gets here first, it may have been ready before anyone listened.
        Handler(Looper.getMainLooper()).post { if (manager.isInitialized) reload() }
    }

    private fun reload() {
        val map = HashMap<String, Int>()
        manager.downloadIndex.getDownloads().use { while (it.moveToNext()) map[it.download.request.id] = it.download.state }
        states.value = map
        ready.complete(Unit)
    }

    fun isDownloaded(id: String) = states.value[id] == Download.STATE_COMPLETED

    fun setWifiOnly(on: Boolean) {
        app.prefs.wifiOnlyDownloads = on
        manager.requirements = requirementsFor(on)
    }

    private fun requirementsFor(wifiOnly: Boolean) = Requirements(if (wifiOnly) Requirements.NETWORK_UNMETERED else Requirements.NETWORK)

    // ---- pins ----

    fun isPinned(kind: Kind, id: String) = pins.value.contains(Pin(kind, id))

    fun pin(vararg cs: Collection) {
        // Writing out a long playlist takes a moment, and this is called by a tap.
        app.scope.launch(Dispatchers.IO) {
            cs.forEach { snapshotFile(it.kind, it.id).save(it.toJson().toString()); keep(it) }
            setPins { pins -> pins + cs.map { Pin(it.kind, it.id) } }
            sync()
        }
    }

    fun unpin(kind: Kind, id: String) {
        setPins { it - Pin(kind, id) }
        snapshotFile(kind, id).delete()
        sync()
    }

    fun unpinAll() {
        setPins { emptyList() }
        snapshots.listFiles()?.forEach { it.delete() }
        app.scope.launch(Dispatchers.IO) { dropCovers(emptyList()) }
        DownloadService.sendRemoveAllDownloads(app, DownloadSvc::class.java, false)
    }

    private fun setPins(change: (List<Pin>) -> List<Pin>) = synchronized(pins) {
        pins.value = change(pins.value).distinct()
        app.prefs.pins = pins.value.map { it.toString() }
    }

    private val kept = ConcurrentHashMap<Pin, Kept>()

    private fun brief(c: Collection) = Kept(Tile(c.kind, c.id, c.title, "${c.songs.size} songs", c.coverArt, c.mix), c.artistId, c.songs.map { it.id })

    private fun keep(c: Collection) = kept.set(Pin(c.kind, c.id), brief(c))

    /** The pinned collections as lists show them, for when the server is unreachable. Reads each from disk the first time, so not for the main thread. */
    fun kept(pins: List<Pin>): List<Kept> = pins.mapNotNull { p ->
        // A sync may have brought a newer one meanwhile.
        kept[p] ?: snapshot(p.kind, p.id)?.let(::brief)?.let { kept.putIfAbsent(p, it) ?: it }
    }

    /** Those of [kept] already read, at once. */
    fun keptSoFar(pins: List<Pin>): List<Kept> = pins.mapNotNull(kept::get)

    private fun snapshotFile(kind: Kind, id: String) = File(snapshots, "$kind-$id.json")

    fun snapshot(kind: Kind, id: String): Collection? =
        snapshotFile(kind, id).takeIf { it.exists() }?.let { runCatching { Collection.from(JSONObject(it.readText())) }.getOrNull() }

    /** Brings the snapshot of a pinned collection up to date. */
    private fun saveSnapshot(c: Collection) {
        val f = snapshotFile(c.kind, c.id)
        f.save(c.toJson().toString())
        keep(c)
        // Unpinned while this was on its way, which deleted the one before.
        if (!isPinned(c.kind, c.id)) f.delete()
    }

    fun pause() = DownloadService.sendPauseDownloads(app, DownloadSvc::class.java, false)
    fun resume() = DownloadService.sendResumeDownloads(app, DownloadSvc::class.java, false)

    // ---- sync ----

    /** Only call while the app is in the foreground: it starts the download service. */
    fun syncIfStale() {
        if (System.currentTimeMillis() - app.prefs.lastSync > 30 * 60_000) sync()
        // Picks up downloads left queued when the app was last closed.
        else startDownloads()
    }

    /** Android won't start a service for an app that left the screen a while ago; the downloads are queued and go on when it's back. */
    private fun startDownloads() = try {
        DownloadService.start(app, DownloadSvc::class.java)
    } catch (e: IllegalStateException) {
        Log.w("navidroid", "downloads wait for the app", e)
    }

    /** Something was pinned, unpinned or set differently since the sync now running looked, so another has to follow it. */
    @Volatile private var again = false

    fun sync() {
        synchronized(syncing) {
            again = true
            if (syncing.value) return
            syncing.value = true
        }
        app.scope.launch {
            while (nextSync()) runCatching { doSync() }.onFailure { Log.w("navidroid", "sync", it) }
        }
    }

    private fun nextSync() = synchronized(syncing) {
        again.also {
            syncing.value = it
            again = false
        }
    }

    /** Re-evaluated at every sync, so new daily mixes get kept and ones that went away stop being. */
    private suspend fun applyAutoPins() {
        val prefs = app.prefs
        val want = mutableListOf<Pin>()
        if (prefs.keepLiked) want += Pin(Kind.Liked, "liked")
        // Unreachable server: leave the pins as they are rather than drop every mix.
        if (prefs.keepMixes) want += (runCatching { app.api.playlists() }.getOrNull() ?: return).filter { it.mix?.kind in DAILY_MIX_KINDS }.map { Pin(Kind.Playlist, it.id) }
        val tracked = prefs.autoPins.map(Pin::parse)
        setPins { pins ->
            val (next, nextTracked) = autoPinPlan(pins, tracked, want)
            (pins - next.toSet()).forEach { snapshotFile(it.kind, it.id).delete() }
            prefs.autoPins = nextTracked.map { it.toString() }
            next
        }
    }

    private suspend fun doSync() {
        applyAutoPins()
        val want = LinkedHashMap<String, Song>()
        var complete = true
        val gate = Semaphore(4)
        val collections = coroutineScope {
            pins.value.map { p -> async { p to gate.withPermit { runCatching { app.api.collection(p.kind, p.id) } } } }.awaitAll()
        }.filter { (p, _) -> p in pins.value }.mapNotNull { (p, got) ->
            // One that came without some of its albums would cost them their downloads.
            got.getOrNull()?.takeUnless { it.partial }?.let { c -> return@mapNotNull c.also(::saveSnapshot) }
            // Deleted on the server, or no longer shared: what is on the phone stays as it was, and doesn't hold up the rest.
            snapshot(p.kind, p.id).also { if (it == null || (got.exceptionOrNull() as? ApiException)?.gone != true) complete = false }
        }
        collections.forEach { c -> c.songs.filterNot { it.isExternal }.forEach { want.putIfAbsent(it.id, it) } }

        ready.await()
        val pref = app.prefs.downloadBitrate
        // Re-encoding a song that is already small costs quality and saves little: keep those as they are.
        // ponytail: 1.25x the target; a 192 kbps MP3 stays, a 256 kbps AAC or any lossless file becomes Opus.
        fun br(s: Song) = if (s.bitRate in 1..pref * 5 / 4) 0 else pref
        // Downloaded at another quality: fetch again so the setting applies to songs already on the phone.
        val stale = want.keys.filter { id ->
            manager.downloadIndex.getDownload(id)?.takeIf { it.state == Download.STATE_COMPLETED }
                ?.let { JSONObject(String(it.request.data)).optInt("br") != br(want.getValue(id)) } == true
        }.toSet()
        // Straight to the manager this service runs, then one start, rather than a service intent per song.
        withContext(Dispatchers.Main) {
            // Everything was removed while the server was answering.
            if (pins.value.isEmpty()) want.clear()
            val have = states.value
            var changed = false
            for (song in want.values) {
                val s = have[song.id]
                // One on its way out, as after unpinning and pinning again, downloads anew once it is gone.
                if (s == null || s == Download.STATE_FAILED || s == Download.STATE_REMOVING || song.id in stale) {
                    // Removing first makes the manager wipe the old bytes before downloading again.
                    if (song.id in stale) manager.removeDownload(song.id)
                    val req = DownloadRequest.Builder(song.id, songUri(song.id, br(song)))
                        .setCustomCacheKey(song.id)
                        .setData(song.toJson().put("br", br(song)).toString().toByteArray())
                        .build()
                    manager.addDownload(req)
                    changed = true
                }
            }
            // Never delete on a partial picture: an unreachable playlist would look empty.
            val gone = if (complete) have.keys - want.keys else emptySet()
            gone.forEach(manager::removeDownload)
            // The ones the app was closed on wait for this too.
            if (changed || gone.isNotEmpty() || have.values.any { it == Download.STATE_QUEUED || it == Download.STATE_DOWNLOADING }) startDownloads()
        }
        if (!complete) return

        val coverIds = (collections.map { it.coverArt } + want.values.map { it.coverArt }).filterNotNull().distinct()
        coroutineScope {
            coverIds.filter { !coverFile(it).exists() }.map { id ->
                // Songs waiting for the next sync go before the covers of this one.
                async(Dispatchers.IO) { gate.withPermit { if (!again && pins.value.isNotEmpty()) runCatching { fetchCover(id) } } }
            }.awaitAll()
        }
        if (again) return
        // All of them when everything was removed meanwhile.
        withContext(Dispatchers.IO) { dropCovers(coverIds.takeIf { pins.value.isNotEmpty() }.orEmpty()) }
        if (app.api.online.value) app.prefs.lastSync = System.currentTimeMillis()
    }

    fun coverFile(id: String) = File(covers, id.replace('/', '_'))

    private fun fetchCover(id: String) {
        val bytes = app.imageHttp.newCall(Request.Builder().url(app.api.coverUrl(id, 600)).build()).execute().use { r ->
            if (!r.isSuccessful) return
            r.body!!.bytes()
        }
        val blob = File(coverBlobs, bytes.toByteString().sha256().hex())
        if (!blob.exists()) File(coverBlobs, "${blob.name}.part").apply { writeBytes(bytes) }.renameTo(blob)
        // A link left dangling by a missing blob blocks a new one.
        coverFile(id).delete()
        Files.createSymbolicLink(coverFile(id).toPath(), blob.toPath())
    }

    /** Deletes the covers no download uses any more, then the pictures no cover points at. */
    private fun dropCovers(keep: List<String>) {
        val names = keep.mapTo(HashSet()) { coverFile(it).name }
        val (used, unused) = covers.listFiles().orEmpty().filter { it != coverBlobs }.partition { it.name in names }
        unused.forEach { it.delete() }
        val blobs = used.map { it.toPath() }.filter(Files::isSymbolicLink).mapTo(HashSet()) { Files.readSymbolicLink(it).fileName.toString() }
        coverBlobs.listFiles().orEmpty().filter { it.name !in blobs }.forEach { it.delete() }
    }

    /** Bytes used by downloaded songs and their covers; links take no space, and older covers are plain files. */
    fun bytesUsed() = cache.cacheSpace + covers.walk().filter { it.isFile && !Files.isSymbolicLink(it.toPath()) }.sumOf { it.length() }

    /** Bytes used by songs kept from streaming and preloading. */
    fun streamBytes() = streamCache.cacheSpace

    fun clearStreamCache() = streamCache.keys.toList().forEach(streamCache::removeResource)

    /** What the stream cache holds, last heard first. */
    fun streamed() = streamCache.keys.map { key ->
        val spans = streamCache.getCachedSpans(key)
        val bytes = spans.sumOf { it.length }
        Streamed(
            key,
            key.substringBeforeLast('@'),
            keyBitrate(key) ?: 0,
            bytes,
            ContentMetadata.getContentLength(streamCache.getContentMetadata(key)).let { it > 0 && bytes >= it },
            spans.maxOfOrNull { it.lastTouchTimestamp } ?: 0,
        )
    }.sortedByDescending { it.touched }

    companion object {
        const val CHANNEL = "downloads"
    }
}

/** A song in the stream cache; [bitrate] 0 is the original file, and it isn't [whole] when only its start was fetched ahead. */
class Streamed(val key: String, val id: String, val bitrate: Int, val bytes: Long, val whole: Boolean, val touched: Long)

class DownloadSvc : DownloadService(1, DEFAULT_FOREGROUND_NOTIFICATION_UPDATE_INTERVAL, Offline.CHANNEL, R.string.downloads, 0) {
    private val offline get() = (application as App).offline

    override fun getDownloadManager() = offline.manager

    override fun getScheduler(): Scheduler? = null

    override fun getForegroundNotification(downloads: MutableList<Download>, notMetRequirements: Int): Notification =
        offline.notifications.buildProgressNotification(this, R.drawable.ic_download, null, null, downloads, notMetRequirements)
}
