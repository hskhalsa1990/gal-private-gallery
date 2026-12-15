package com.gal.ui.actions

import com.gal.model.MediaType
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.RectF
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import com.gal.util.ExportMath
import com.gal.util.ExportQuality
import com.gal.util.ExportSize
import java.io.File
import java.util.UUID
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

import android.content.Context
import android.content.Intent
import androidx.activity.result.IntentSenderRequest
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gal.data.repository.MediaRepository
import com.gal.model.Album
import com.gal.model.Media
import com.gal.security.ExifScrubber
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * Cross-screen helper for media operations. Inject in any screen that needs bulk or single-item actions.
 *
 * All operations that require user permission (trash/delete/restore/favorite/rename/rotate/move) return
 * an [IntentSenderRequest] via callback; the caller launches it through a registered
 * [androidx.activity.result.contract.ActivityResultContracts.StartIntentSenderForResult] launcher.
 */
@HiltViewModel
class MediaActionsViewModel @Inject constructor(
    private val repository: MediaRepository,
    private val exifScrubber: ExifScrubber,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    val albums: Flow<List<Album>> = repository.albums()

    // ── Trash / Delete / Restore / Favorite ─────────────────────────────────

    fun trash(items: List<Media>, onRequest: (IntentSenderRequest?) -> Unit) =
        viewModelScope.launch { onRequest(repository.moveToTrash(items)) }

    fun deleteForever(items: List<Media>, onRequest: (IntentSenderRequest?) -> Unit) =
        viewModelScope.launch { onRequest(repository.delete(items)) }

    fun restore(items: List<Media>, onRequest: (IntentSenderRequest?) -> Unit) =
        viewModelScope.launch { onRequest(repository.restoreFromTrash(items)) }

    fun setFavorite(items: List<Media>, favorite: Boolean, onRequest: (IntentSenderRequest?) -> Unit) =
        viewModelScope.launch { onRequest(repository.setFavourite(items, favorite)) }

    // ── Share (EXIF-scrubbed) ───────────────────────────────────────────────

    fun share(items: List<Media>, onIntent: (Intent) -> Unit) = viewModelScope.launch {
        if (items.isEmpty()) return@launch
        val mime = items.map { it.mimeType }.distinct().singleOrNull() ?: "*/*"
        val uris = withContext(Dispatchers.IO) {
            items.mapNotNull {
                runCatching { exifScrubber.scrubAndShare(context, it.uri) }.getOrNull()
                    ?: it.uri
            }
        }
        val intent = if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = mime
                putExtra(Intent.EXTRA_STREAM, uris.first())
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = mime
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        onIntent(Intent.createChooser(intent, "Share"))
    }

    // ── Copy / Move to album ────────────────────────────────────────────────

    fun copyToAlbum(items: List<Media>, albumName: String, onDone: (Int) -> Unit = {}) =
        viewModelScope.launch { onDone(repository.copyToAlbum(items, albumName)) }

    fun moveToAlbum(
        items: List<Media>, albumName: String,
        onRequest: (IntentSenderRequest?) -> Unit,
    ) = viewModelScope.launch {
        val (_, req) = repository.moveToAlbum(items, albumName)
        onRequest(req)
    }

    // ── Rename / Rotate (single-item, two-phase) ────────────────────────────

    /** Request write access. The caller invokes [applyRename] after the launcher reports OK. */
    fun requestWrite(items: List<Media>, onRequest: (IntentSenderRequest?) -> Unit) =
        viewModelScope.launch { onRequest(repository.requestWrite(items)) }

    fun applyRename(media: Media, newName: String, onDone: (Boolean) -> Unit) =
        viewModelScope.launch { onDone(repository.applyRename(media, newName)) }

    /**
     * Shares images re-encoded at [size] and [quality], with orientation applied and EXIF dropped
     * (re-encoding writes no EXIF). Videos use the same EXIF-scrubbing copy as plain share.
     * [onIntent] gets null if nothing could be prepared.
     */
    fun shareSized(
        items: List<Media>,
        size: ExportSize,
        quality: ExportQuality,
        onIntent: (Intent?) -> Unit,
    ) = viewModelScope.launch {
        if (items.isEmpty()) return@launch onIntent(null)
        val uris = withContext(Dispatchers.IO) {
            items.mapNotNull { m ->
                if (m.type == MediaType.IMAGE) resizeForShare(m, size, quality)
                else runCatching { exifScrubber.scrubAndShare(context, m.uri) }.getOrNull() ?: m.uri
            }
        }
        if (uris.isEmpty()) return@launch onIntent(null)
        val mime = if (items.all { it.type == MediaType.IMAGE }) "image/jpeg" else "*/*"
        onIntent(buildShareIntent(uris, mime))
    }

    private fun buildShareIntent(uris: List<Uri>, mime: String): Intent =
        if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = mime
                putExtra(Intent.EXTRA_STREAM, uris.first())
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = mime
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }

    /** Decodes, applies EXIF orientation, scales to the chosen size, and writes a JPEG into cache/share. */
    private fun resizeForShare(m: Media, size: ExportSize, quality: ExportQuality): Uri? = runCatching {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(m.uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        val srcW = bounds.outWidth
        val srcH = bounds.outHeight
        if (srcW <= 0 || srcH <= 0) return@runCatching null
        val orientation = resolver.openInputStream(m.uri)?.use {
            ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        } ?: ExifInterface.ORIENTATION_NORMAL
        val turned = orientation in setOf(
            ExifInterface.ORIENTATION_ROTATE_90, ExifInterface.ORIENTATION_ROTATE_270,
            ExifInterface.ORIENTATION_TRANSPOSE, ExifInterface.ORIENTATION_TRANSVERSE,
        )
        val (tw, th) = ExportMath.scaledSize(
            if (turned) srcH else srcW, if (turned) srcW else srcH, size.maxSide,
        )
        // Decode at a power-of-two sample so memory stays bounded; never below the target size.
        val ratio = max(srcW, srcH) / max(tw, th).coerceAtLeast(1)
        var sample = 1
        while (sample * 2 <= ratio) sample *= 2
        val decoded = resolver.openInputStream(m.uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: return@runCatching null
        val (matrix, outW, outH) = orientationMatrix(orientation, decoded.width, decoded.height)
        val upright = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        Canvas(upright).drawBitmap(decoded, matrix, null)
        decoded.recycle()
        val scaled = Bitmap.createScaledBitmap(upright, tw, th, true)
        if (scaled !== upright) upright.recycle()
        val dir = File(context.cacheDir, "share").apply { mkdirs() }
        val file = File(dir, "share_${UUID.randomUUID()}.jpg")
        file.outputStream().use { scaled.compress(Bitmap.CompressFormat.JPEG, quality.percent, it) }
        scaled.recycle()
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }.getOrNull()

    /**
     * Maps the EXIF orientation of a w x h bitmap onto an upright one. The matrix is shifted so the
     * result starts at (0, 0) and nothing is clipped off-canvas.
     */
    private fun orientationMatrix(o: Int, w: Int, h: Int): Triple<Matrix, Int, Int> {
        val m = Matrix()
        when (o) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> m.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_ROTATE_180 -> m.postRotate(180f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> m.preScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> { m.preScale(-1f, 1f); m.postRotate(90f) }
            ExifInterface.ORIENTATION_ROTATE_90 -> m.postRotate(90f)
            ExifInterface.ORIENTATION_TRANSVERSE -> { m.preScale(-1f, 1f); m.postRotate(270f) }
            ExifInterface.ORIENTATION_ROTATE_270 -> m.postRotate(270f)
            else -> Unit
        }
        val rect = RectF(0f, 0f, w.toFloat(), h.toFloat())
        m.mapRect(rect)
        m.postTranslate(-rect.left, -rect.top)
        return Triple(m, max(1, rect.width().roundToInt()), max(1, rect.height().roundToInt()))
    }

    /** Rotates every image in [items] by [degrees] (multiples of 90). Reports how many succeeded. */
    fun applyBatchRotate(items: List<Media>, degrees: Int, onDone: (Int) -> Unit) =
        viewModelScope.launch {
            var done = 0
            items.forEach { if (repository.applyRotate(it, degrees)) done++ }
            onDone(done)
        }

    /** Applies a planned batch of renames after write access has been granted. */
    fun applyBatchRename(plan: List<Pair<Media, String>>, onDone: (Int) -> Unit) =
        viewModelScope.launch {
            var renamed = 0
            plan.forEach { (media, name) -> if (repository.applyRename(media, name)) renamed++ }
            onDone(renamed)
        }

    fun applyRotate(media: Media, degrees: Int, onDone: (Boolean) -> Unit) =
        viewModelScope.launch { onDone(repository.applyRotate(media, degrees)) }

    // ── Open with ───────────────────────────────────────────────────────────

    fun openWith(media: Media) {
        val intent = repository.openWithIntent(media).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }
}
