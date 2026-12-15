package com.gal.data.index

import com.gal.util.ImageScores
import android.content.Context
import android.provider.MediaStore
import android.util.Size
import androidx.exifinterface.media.ExifInterface
import com.gal.model.Media
import com.gal.model.MediaType
import com.gal.util.ImageStats
import com.gal.util.PhotoQuality
import com.gal.util.Places
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * On-device cache of EXIF (GPS, camera, lens), quality scores and perceptual hashes.
 * Saved to app-private storage so it survives restarts. Nothing leaves the device.
 */
@Singleton
class LibraryIndex @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    data class Info(
        val lat: Double?,
        val lon: Double?,
        val make: String?,
        val model: String?,
        val lens: String?,
    )

    private val exifMap = ConcurrentHashMap<Long, Info>()
    private val qualityMap = ConcurrentHashMap<Long, Int>()
    private val hashMap = ConcurrentHashMap<Long, Long>()
    private val sharpMap = ConcurrentHashMap<Long, Int>()
    private val exposureMap = ConcurrentHashMap<Long, Int>()
    private val busy = AtomicBoolean(false)
    private val saveLock = Any()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val file = File(context.filesDir, "library_index.tsv")

    private val _running = MutableStateFlow(false)
    val running: StateFlow<Boolean> = _running.asStateFlow()

    /** (photos done, photos to do) during an index run. */
    private val _progress = MutableStateFlow(0 to 0)
    val progress: StateFlow<Pair<Int, Int>> = _progress.asStateFlow()

    /** Bumps when the index changes (loaded from disk, or a run finished). */
    private val _version = MutableStateFlow(0)
    val version: StateFlow<Int> = _version.asStateFlow()

    init {
        scope.launch {
            load()
            _version.value = _version.value + 1
        }
    }

    fun isIndexed(id: Long): Boolean = exifMap.containsKey(id)
    fun info(id: Long): Info? = exifMap[id]
    fun quality(id: Long): Int? = qualityMap[id]
    fun hash(id: Long): Long? = hashMap[id]
    fun sharpness(id: Long): Int? = sharpMap[id]
    fun exposure(id: Long): Int? = exposureMap[id]

    fun geo(id: Long): Places.Geo? {
        val i = exifMap[id] ?: return null
        val lat = i.lat ?: return null
        val lon = i.lon ?: return null
        return Places.Geo(id, lat, lon)
    }

    /** Extra searchable text for a photo: camera make, model, lens and place label. */
    fun metadataFor(id: Long): String? {
        val i = exifMap[id] ?: return null
        val parts = listOfNotNull(i.make, i.model, i.lens).toMutableList()
        if (i.lat != null && i.lon != null) parts += Places.labelFor(i.lat, i.lon)
        return parts.joinToString(" ").lowercase(Locale.ROOT).ifEmpty { null }
    }

    /** Indexes photos not yet indexed, saving progress as it goes. A call during a run does nothing. */
    suspend fun index(media: List<Media>) {
        if (!busy.compareAndSet(false, true)) return
        _running.value = true
        try {
            val todo = media.filter { it.type == MediaType.IMAGE && !exifMap.containsKey(it.id) }
            _progress.value = 0 to todo.size
            withContext(Dispatchers.IO) {
                todo.forEachIndexed { i, m ->
                    analyse(m)
                    _progress.value = (i + 1) to todo.size
                    if ((i + 1) % 200 == 0) save()
                }
                save()
            }
            _version.value = _version.value + 1
        } finally {
            _running.value = false
            busy.set(false)
        }
    }

    private fun analyse(m: Media) {
        exifMap[m.id] = readExif(m) ?: Info(null, null, null, null, null)
        runCatching {
            val thumb = context.contentResolver.loadThumbnail(m.uri, Size(256, 256), null)
            val w = thumb.width
            val h = thumb.height
            val pixels = IntArray(w * h)
            thumb.getPixels(pixels, 0, w, 0, 0, w, h)
            thumb.recycle()
            val luma = PhotoQuality.luma(pixels)
            qualityMap[m.id] = ImageStats.quality(luma, w, h)
            sharpMap[m.id] = ImageScores.sharpness(luma, w, h)
            exposureMap[m.id] = ImageScores.exposure(luma)
            hashMap[m.id] = ImageStats.dHash(luma, w, h)
        }
    }

    /** GPS needs the original file, so ask MediaStore for it (ACCESS_MEDIA_LOCATION is declared). */
    private fun readExif(m: Media): Info? = runCatching {
        val uri = MediaStore.setRequireOriginal(m.uri)
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val exif = ExifInterface(stream)
            val ll = FloatArray(2)
            val hasGeo = exif.getLatLong(ll)
            Info(
                lat = if (hasGeo) ll[0].toDouble() else null,
                lon = if (hasGeo) ll[1].toDouble() else null,
                make = exif.getAttribute(ExifInterface.TAG_MAKE)?.trim()?.ifEmpty { null },
                model = exif.getAttribute(ExifInterface.TAG_MODEL)?.trim()?.ifEmpty { null },
                lens = exif.getAttribute(ExifInterface.TAG_LENS_MODEL)?.trim()?.ifEmpty { null },
            )
        }
    }.getOrNull()

    // ── Persistence: one tab-separated line per photo ──────────────────────

    private fun load() {
        if (!file.exists()) return
        runCatching {
            file.useLines { lines ->
                lines.forEach { line ->
                    val f = line.split('\t')
                    if (f.size < 8) return@forEach
                    val id = f[0].toLongOrNull() ?: return@forEach
                    exifMap[id] = Info(
                        lat = f[1].toDoubleOrNull(),
                        lon = f[2].toDoubleOrNull(),
                        make = f[3].ifEmpty { null },
                        model = f[4].ifEmpty { null },
                        lens = f[5].ifEmpty { null },
                    )
                    f[6].toIntOrNull()?.let { qualityMap[id] = it }
                    f[7].toLongOrNull()?.let { hashMap[id] = it }
                    f.getOrNull(8)?.toIntOrNull()?.let { sharpMap[id] = it }
                    f.getOrNull(9)?.toIntOrNull()?.let { exposureMap[id] = it }
                }
            }
        }
    }

    private fun save() {
        synchronized(saveLock) {
            runCatching {
                val tmp = File(file.parentFile, file.name + ".tmp")
                tmp.bufferedWriter().use { w ->
                    for (id in (exifMap.keys + qualityMap.keys + hashMap.keys)) {
                        val i = exifMap[id]
                        w.write(
                            listOf(
                                id.toString(),
                                i?.lat?.toString().orEmpty(),
                                i?.lon?.toString().orEmpty(),
                                clean(i?.make),
                                clean(i?.model),
                                clean(i?.lens),
                                qualityMap[id]?.toString().orEmpty(),
                                hashMap[id]?.toString().orEmpty(),
                                sharpMap[id]?.toString().orEmpty(),
                                exposureMap[id]?.toString().orEmpty(),
                            ).joinToString("\t"),
                        )
                        w.newLine()
                    }
                }
                tmp.renameTo(file)
            }
        }
    }

    private fun clean(s: String?): String = s.orEmpty().replace(Regex("[\\t\\r\\n]"), " ")
}
