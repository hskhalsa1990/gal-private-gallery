package com.gal.data.index

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Your own tags and a short note per photo. Stored on the device only, keyed by MediaStore id. */
@Singleton
class MediaNotes @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    data class Entry(val tags: Set<String>, val note: String)

    private val map = ConcurrentHashMap<Long, Entry>()
    private val saveLock = Any()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val file = File(context.filesDir, "media_notes.tsv")

    private val _version = MutableStateFlow(0)
    val version: StateFlow<Int> = _version.asStateFlow()

    init {
        scope.launch {
            load()
            _version.value = _version.value + 1
        }
    }

    fun entry(id: Long): Entry? = map[id]

    /** Tags and note as one lower-cased string, for search. */
    fun searchText(id: Long): String? {
        val e = map[id] ?: return null
        return (e.tags.toList() + e.note).joinToString(" ").lowercase().ifEmpty { null }
    }

    /** Adds tags to every id. Tags are trimmed, lower-cased, and split on commas. */
    fun addTags(ids: Collection<Long>, raw: String) {
        val tags = parseTags(raw)
        if (tags.isEmpty()) return
        ids.forEach { id ->
            map.compute(id) { _, old -> Entry((old?.tags.orEmpty()) + tags, old?.note.orEmpty()) }
        }
        persist()
    }

    fun setNote(id: Long, note: String) {
        map.compute(id) { _, old -> Entry(old?.tags.orEmpty(), note.trim()) }
        persist()
    }

    private fun persist() {
        scope.launch {
            save()
            _version.value = _version.value + 1
        }
    }

    private fun load() {
        if (!file.exists()) return
        runCatching {
            file.useLines { lines ->
                lines.forEach { line ->
                    val f = line.split('\t', limit = 3)
                    if (f.size < 3) return@forEach
                    val id = f[0].toLongOrNull() ?: return@forEach
                    val tags = f[1].split(',').filter { it.isNotBlank() }.toSet()
                    map[id] = Entry(tags, f[2])
                }
            }
        }
    }

    private fun save() {
        synchronized(saveLock) {
            runCatching {
                val tmp = File(file.parentFile, file.name + ".tmp")
                tmp.bufferedWriter().use { w ->
                    for ((id, e) in map) {
                        w.write("$id\t${e.tags.joinToString(",")}\t${clean(e.note)}")
                        w.newLine()
                    }
                }
                tmp.renameTo(file)
            }
        }
    }

    private fun clean(s: String): String = s.replace(Regex("[\\t\\r\\n]"), " ")

    companion object {
        /** "Receipts, Mum " -> {"receipts", "mum"}. Commas and tabs are not allowed inside a tag. */
        fun parseTags(raw: String): Set<String> =
            raw.split(',')
                .map { it.trim().lowercase().replace(Regex("[\\t\\r\\n]"), " ").replace(',', ' ').trim() }
                .filter { it.isNotEmpty() }
                .toSet()
    }
}
