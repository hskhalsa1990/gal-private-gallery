package com.gal.data.passport

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.net.Uri
import android.provider.MediaStore
import android.util.Size
import com.gal.util.CropBox
import com.gal.util.IdPreset
import com.gal.util.PassportMath
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** Renders an ID photo and a 4x6 print sheet from a cropped source, and saves them to Pictures/Gal. */
@Singleton
class PassportExporter @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    companion object {
        const val FOLDER = "Pictures/Gal"
    }

    /** A decoded preview of the photo, large enough for 300 DPI prints at moderate zoom. */
    fun loadSource(uri: Uri): Bitmap? = runCatching {
        context.contentResolver.loadThumbnail(uri, Size(1600, 1600), null)
    }.getOrNull()

    /** The cropped photo scaled to the preset's size on a white background. */
    private fun renderPhoto(source: Bitmap, crop: CropBox, widthPx: Int, heightPx: Int): Bitmap {
        val out = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(Color.WHITE)
        val cropped = Bitmap.createBitmap(source, crop.left, crop.top, crop.width, crop.height)
        canvas.drawBitmap(
            cropped,
            Rect(0, 0, cropped.width, cropped.height),
            Rect(0, 0, widthPx, heightPx),
            Paint(Paint.FILTER_BITMAP_FLAG),
        )
        cropped.recycle()
        return out
    }

    fun exportPhoto(source: Bitmap, crop: CropBox, preset: IdPreset): Uri? = runCatching {
        val photo = renderPhoto(source, crop, PassportMath.pixels(preset.widthMm), PassportMath.pixels(preset.heightMm))
        val uri = save(photo, "Passport_${System.currentTimeMillis()}.jpg")
        photo.recycle()
        uri
    }.getOrNull()

    /** A 4x6-inch sheet with as many copies as fit, separated by a white gap. */
    fun exportSheet(source: Bitmap, crop: CropBox, preset: IdPreset): Uri? = runCatching {
        val w = PassportMath.pixels(preset.widthMm)
        val h = PassportMath.pixels(preset.heightMm)
        val photo = renderPhoto(source, crop, w, h)
        val sheet = Bitmap.createBitmap(PassportMath.SHEET_W, PassportMath.SHEET_H, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(sheet)
        canvas.drawColor(Color.WHITE)
        val (cols, rows) = PassportMath.sheetGrid(w, h)
        val gap = PassportMath.SHEET_GAP
        for (r in 0 until rows) for (c in 0 until cols) {
            canvas.drawBitmap(photo, (gap + c * (w + gap)).toFloat(), (gap + r * (h + gap)).toFloat(), null)
        }
        photo.recycle()
        val uri = save(sheet, "Passport_sheet_${System.currentTimeMillis()}.jpg")
        sheet.recycle()
        uri
    }.getOrNull()

    private fun save(bitmap: Bitmap, name: String): Uri? {
        val resolver = context.contentResolver
        val now = System.currentTimeMillis()
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, name)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            put(MediaStore.Images.Media.RELATIVE_PATH, FOLDER)
            put(MediaStore.Images.Media.DATE_TAKEN, now)
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return null
        val written = resolver.openOutputStream(uri)?.use { bitmap.compress(Bitmap.CompressFormat.JPEG, 95, it) } ?: false
        if (!written) {
            resolver.delete(uri, null, null)
            return null
        }
        resolver.update(uri, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null)
        return uri
    }
}
