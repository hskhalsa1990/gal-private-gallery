package com.gal.data.collage

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.net.Uri
import android.provider.MediaStore
import android.util.Size
import com.gal.model.Media
import com.gal.util.GifEncoder
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.min
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Turns 2 to 30 photos into an animated GIF in Pictures/Gal. Frames are letterboxed to a square. */
@Singleton
class GifMaker @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    companion object {
        const val SIDE = 320
        const val MIN_FRAMES = 2
        const val MAX_FRAMES = 30
        const val DEFAULT_DELAY_MS = 800
        const val FOLDER = "Pictures/Gal"
    }

    /** Returns the saved GIF's URI, or null if it could not be made. */
    suspend fun make(items: List<Media>, delayMs: Int = DEFAULT_DELAY_MS): Uri? = withContext(Dispatchers.IO) {
        if (items.size !in MIN_FRAMES..MAX_FRAMES) return@withContext null
        runCatching {
            val frames = items.map { GifEncoder.quantize(frame(it)) }
            save(GifEncoder.encode(SIDE, SIDE, delayMs, frames))
        }.getOrNull()
    }

    private fun frame(media: Media): IntArray {
        val thumb = context.contentResolver.loadThumbnail(media.uri, Size(SIDE, SIDE), null)
        val canvasBitmap = Bitmap.createBitmap(SIDE, SIDE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(canvasBitmap)
        canvas.drawColor(Color.BLACK)
        val scale = min(SIDE.toFloat() / thumb.width, SIDE.toFloat() / thumb.height)
        val dx = (SIDE - thumb.width * scale) / 2f
        val dy = (SIDE - thumb.height * scale) / 2f
        canvas.drawBitmap(thumb, Matrix().apply {
            postScale(scale, scale)
            postTranslate(dx, dy)
        }, null)
        val pixels = IntArray(SIDE * SIDE)
        canvasBitmap.getPixels(pixels, 0, SIDE, 0, 0, SIDE, SIDE)
        thumb.recycle()
        canvasBitmap.recycle()
        return pixels
    }

    private fun save(bytes: ByteArray): Uri? {
        val resolver = context.contentResolver
        val now = System.currentTimeMillis()
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "Animation_$now.gif")
            put(MediaStore.Images.Media.MIME_TYPE, "image/gif")
            put(MediaStore.Images.Media.RELATIVE_PATH, FOLDER)
            put(MediaStore.Images.Media.DATE_TAKEN, now)
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return null
        val written = resolver.openOutputStream(uri)?.use { it.write(bytes); true } ?: false
        if (!written) {
            resolver.delete(uri, null, null)
            return null
        }
        resolver.update(uri, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null)
        return uri
    }
}
