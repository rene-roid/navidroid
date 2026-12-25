package xyz.yuuki.navidroid

import android.os.Looper
import kotlinx.coroutines.runBlocking
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import okio.Buffer
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.fail
import org.junit.Before
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import java.time.Duration
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList

/** What the app asked for: the Subsonic [method] and its parameters, whether they came in the address or in the body. */
class Req(val method: String, private val params: List<Pair<String, String>>, val http: RecordedRequest) {
    operator fun get(k: String) = params.firstOrNull { it.first == k }?.second
    fun all(k: String) = params.filter { it.first == k }.map { it.second }
    override fun toString() = method + params.filter { it.first.length > 1 }
}

/** The whole app, logged in to a server that answers whatever each test says, for the faults that take both sides to show. */
@RunWith(RobolectricTestRunner::class)
abstract class ServerTest {
    protected val server = MockWebServer()
    protected val app get() = App.it
    protected val asked = CopyOnWriteArrayList<Req>()
    private val answers = ConcurrentHashMap<String, (Req) -> MockResponse>()

    protected fun on(method: String, answer: (Req) -> MockResponse) = answers.set(method, answer)

    private fun json(s: String) = MockResponse().setBody(s).setHeader("Content-Type", "application/json")

    /** [fields]: what goes inside the envelope, like `"playlist":{…}`. */
    protected fun ok(fields: String = "") = json("""{"subsonic-response":{"status":"ok"${if (fields.isEmpty()) "" else ",$fields"}}}""")
    protected fun refused(why: String) = json("""{"subsonic-response":{"status":"failed","error":{"code":70,"message":"$why"}}}""")
    protected fun bytes(b: ByteArray) = MockResponse().setBody(Buffer().write(b)).setHeader("Content-Type", "audio/mpeg")

    protected fun songJson(id: String) = """{"id":"$id","title":"Song $id","artist":"Someone","coverArt":"c$id","duration":100,"bitRate":320}"""
    protected fun song(id: String) = Song.from(JSONObject(songJson(id)))
    protected fun playlistJson(id: String, vararg songs: String) =
        """"playlist":{"id":"$id","name":"List $id","owner":"demo","entry":[${songs.joinToString { songJson(it) }}]}"""
    protected fun playlist(id: String, vararg songs: String) = Collection(Kind.Playlist, id, "List $id", null, "demo", null, songs.map(::song))

    @Before
    fun logIn() {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val url = "http://x${request.path}".toHttpUrl()
                val body = "http://x/?${request.body.readUtf8()}".toHttpUrl()
                val r = Req(url.pathSegments.last(), listOf(url, body).flatMap { u -> (0 until u.querySize).map { u.queryParameterName(it) to u.queryParameterValue(it).orEmpty() } }, request)
                asked += r
                return answers[r.method]?.invoke(r) ?: ok()
            }
        }
        server.start()
        val at = server.url("/").toString().trimEnd('/')
        app.prefs.run {
            endpoints = listOf(at)
            active = at
            username = "demo"
            token = "secret-token"
            salt = "secret-salt"
        }
        app.api.endpoint.value = at
    }

    @After
    fun close() = server.shutdown()

    /** Runs the main thread, its clock ten times as fast, until [done], which must happen within a few seconds. */
    protected fun until(what: String, done: () -> Boolean) {
        val end = System.nanoTime() + 10_000_000_000
        while (!done()) {
            if (System.nanoTime() > end) fail("Never happened: $what. Asked: ${asked.takeLast(20)}")
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(50))
            Thread.sleep(5)
        }
    }

    /** [block] off the main thread, which goes on running meanwhile. */
    protected fun <T> run(block: suspend () -> T): T {
        var out: Result<T>? = null
        Thread { out = runCatching { runBlocking { block() } } }.start()
        until("the call to return") { out != null }
        return out!!.getOrThrow()
    }
}
