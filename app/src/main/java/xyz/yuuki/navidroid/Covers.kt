package xyz.yuuki.navidroid

import android.content.ContentProvider
import android.content.ContentValues
import android.graphics.Bitmap
import android.net.Uri
import android.os.ParcelFileDescriptor
import coil3.imageLoader
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import xyz.yuuki.navidroid.ui.coverRequest
import java.io.FileNotFoundException
import java.util.concurrent.TimeUnit

/**
 * Covers by id, as `content://<package>.covers/<id>`: the artwork address handed to everything outside the app, such as
 * Android Auto, the lock screen and whatever else connects to the player. The server's own cover address carries the login,
 * so it must never leave the app. Pictures come out of the same caches the app draws from, so they also show offline.
 */
class CoverProvider : ContentProvider() {
    override fun onCreate() = true

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        // Android lets others in before the app has started, when it is their question that starts it.
        if (!App.started.await(5, TimeUnit.SECONDS)) throw FileNotFoundException("$uri")
        val app = App.it
        val id = coverId(uri)
        if (id == null || mode != "r") throw FileNotFoundException("$uri")
        app.offline.coverFile(id).takeIf { it.isFile }?.let { return ParcelFileDescriptor.open(it, ParcelFileDescriptor.MODE_READ_ONLY) }
        val (read, write) = ParcelFileDescriptor.createReliablePipe()
        // Handed over at once: there are few threads to answer other apps with, and a slow server would soon hold them all.
        app.scope.launch(Dispatchers.IO) {
            loading.withPermit {
                val art = app.imageLoader.execute(coverRequest(app, id, 300).allowHardware(false).build()) as? SuccessResult
                // The reader may hang up halfway.
                runCatching {
                    if (art == null) write.closeWithError("No cover")
                    else ParcelFileDescriptor.AutoCloseOutputStream(write).use { art.image.toBitmap().compress(Bitmap.CompressFormat.JPEG, 90, it) }
                }
            }
        }
        return read
    }

    /** A few at a time: another app asking for hundreds would leave no threads for the app's own requests. */
    private val loading = Semaphore(8)

    override fun getType(uri: Uri) = "image/*"
    override fun query(uri: Uri, projection: Array<out String>?, selection: String?, selectionArgs: Array<out String>?, sortOrder: String?) = null
    override fun insert(uri: Uri, values: ContentValues?) = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?) = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?) = 0

    companion object {
        private val authority get() = App.it.packageName + ".covers"

        fun uri(coverId: String): Uri = Uri.Builder().scheme("content").authority(authority).appendPath(coverId).build()

        /** The cover [uri] names, null when it isn't one of these. */
        fun coverId(uri: Uri) = uri.lastPathSegment?.takeIf { uri.scheme == "content" && uri.authority == authority }
    }
}
