package com.gal.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.provider.MediaStore
import android.widget.RemoteViews
import com.gal.MainActivity
import com.gal.R
import com.gal.model.Media
import com.gal.model.MediaType
import com.gal.util.Memories
import java.util.Date
import kotlin.random.Random

/**
 * Home-screen widget: today's "On this day" memory, or a random favourite if there is none.
 * Reads MediaStore only, which the app already has permission for, so no new permissions.
 */
class OnThisDayWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        val pending = goAsync()
        Thread {
            try {
                val content = readContent(context)
                appWidgetIds.forEach { id -> manager.updateAppWidget(id, views(context, content)) }
            } finally {
                pending.finish()
            }
        }.start()
    }

    private data class Content(val title: String, val detail: String)

    private fun views(context: Context, c: Content): RemoteViews =
        RemoteViews(context.packageName, R.layout.widget_on_this_day).apply {
            setTextViewText(R.id.widget_title, c.title)
            setTextViewText(R.id.widget_detail, c.detail)
            setOnClickPendingIntent(
                R.id.widget_root,
                PendingIntent.getActivity(
                    context, 0, Intent(context, MainActivity::class.java),
                    PendingIntent.FLAG_IMMUTABLE,
                ),
            )
        }

    private fun readContent(context: Context): Content = runCatching {
        val memory = Memories.build(queryImages(context)).firstOrNull()
        when {
            memory != null -> Content(memory.title, memory.subtitle)
            else -> randomFavourite(context)?.let { Content("Favourite", it) }
                ?: Content("On this day", "No memories for today yet")
        }
    }.getOrDefault(Content("On this day", "Open Gal to see your library"))

    private fun queryImages(context: Context): List<Media> {
        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.BUCKET_DISPLAY_NAME,
            MediaStore.Images.Media.DATE_ADDED,
            MediaStore.Images.Media.DATE_TAKEN,
        )
        val out = mutableListOf<Media>()
        context.contentResolver.query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI, projection, null, null, null,
        )?.use { c ->
            val idCol = c.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            val nameCol = c.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
            val bucketCol = c.getColumnIndexOrThrow(MediaStore.Images.Media.BUCKET_DISPLAY_NAME)
            val addedCol = c.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
            val takenCol = c.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_TAKEN)
            while (c.moveToNext()) {
                val id = c.getLong(idCol)
                val taken = c.getLong(takenCol)
                out += Media(
                    id = id,
                    uri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id),
                    type = MediaType.IMAGE,
                    mimeType = "image/*",
                    displayName = c.getString(nameCol),
                    albumId = 0,
                    albumName = c.getString(bucketCol).orEmpty(),
                    dateAdded = Date(c.getLong(addedCol) * 1000),
                    dateModified = Date(0),
                    width = 0,
                    height = 0,
                    orientation = 0,
                    sizeBytes = 0,
                    dateTaken = if (taken > 0) Date(taken) else null,
                )
            }
        }
        return out
    }

    private fun randomFavourite(context: Context): String? {
        val names = mutableListOf<String>()
        context.contentResolver.query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            arrayOf(MediaStore.Images.Media.DISPLAY_NAME),
            "${MediaStore.Images.Media.IS_FAVORITE} = 1",
            null,
            null,
        )?.use { c ->
            val col = c.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
            while (c.moveToNext()) c.getString(col)?.let { names += it }
        }
        return if (names.isEmpty()) null else names[Random.nextInt(names.size)]
    }
}
