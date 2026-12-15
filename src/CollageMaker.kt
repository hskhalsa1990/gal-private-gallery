package com.gal.data.collage

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Rect
import android.provider.MediaStore
import android.util.Size
import com.gal.model.Media
import com.gal.util.Box
import com.gal.util.CollageLayout
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Combines 2 to 4 photos into one square JPEG saved to Pictures/Gal. Uses the system thumbnail
 * decoder and writes only a new file the app owns, so no extra permission is needed.
 */
@Singleton
class CollageMaker @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    companion object {
        const val SIDE = 2048
        const val GAP = 12
        const val FOLDER = "Pictures/Gal"
    }

    /** Returns the saved image's URI, or null if it could not be made. */
    suspend fun make(items: List<Media>): android.net.Uri? = withContext(Dispatchers.IO) {
        if (items.size !in CollageLayout.MIN_ITEMS..CollageLayout.MAX_ITEMS) return@withContext null
        runCatching {
            val out = Bitmap.createBitmap(SIDE, SIDE, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            canvas.drawColor(Color.BLACK)
            val boxes = CollageLayout.boxes(items.size, SIDE, SIDE, GAP)
            items.zip(boxes).forEach { (media, box) ->
                val src = decode(media, box)
                if (src != null) {
                    drawCover(canvas, src, box)
                    src.recycle()
                }
            }
            val uri = save(out)
            out.recycle()
            uri
        }.getOrNull()
    }

    private fun decode(media: Media, box: Box): Bitmap? = runCatching {
        val side = max(box.width, box.height).coerceAtLeast(1)
        context.contentResolver.loadThumbnail(media.uri, Size(side, side), null)
    }.getOrNull()

    /** Scales [src] to cover [box] and crops the overflow, so photos keep their proportions. */
    private fun drawCover(canvas: Canvas, src: Bitmap, box: Box) {
        val scale = max(box.width.toFloat() / src.width, box.height.toFloat() / src.height)
        val dx = box.left + (box.width - src.width * scale) / 2f
        val dy = box.top + (box.height - src.height * scale) / 2f
        val matrix = Matrix().apply {
            postScale(scale, scale)
            postTranslate(dx, dy)
        }
        canvas.save()
        canvas.clipRect(Rect(box.left, box.top, box.right, box.bottom))
        canvas.drawBitmap(src, matrix, null)
        canvas.restore()
    }

    private fun save(bitmap: Bitmap): android.net.Uri? {
        val resolver = context.contentResolver
        val now = System.currentTimeMillis()
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "Collage_$now.jpg")
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            put(MediaStore.Images.Media.RELATIVE_PATH, FOLDER)
            put(MediaStore.Images.Media.DATE_TAKEN, now)
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return null
        val written = resolver.openOutputStream(uri)?.use { bitmap.compress(Bitmap.CompressFormat.JPEG, 92, it) } ?: false
        if (!written) {
            resolver.delete(uri, null, null)
            return null
        }
        resolver.update(uri, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null)
        return uri
    }
}
