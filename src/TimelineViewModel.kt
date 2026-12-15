package com.gal.ui.screens.timeline

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gal.data.repository.MediaRepository
import com.gal.model.DateGroup
import com.gal.model.Media
import com.gal.model.MediaType
import com.gal.model.mediaDateSelector
import com.gal.util.groupedByDay
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class SortOrder(val label: String) {
    DATE_ADDED_DESC("Newest first"),
    DATE_ADDED_ASC("Oldest first"),
    DATE_MODIFIED_DESC("Recently modified"),
    SIZE_DESC("Largest first"),
    NAME_ASC("Name A–Z"),
}

enum class FilterType(val label: String) {
    ALL("All"),
    PHOTOS("Photos"),
    VIDEOS("Videos"),
}

@HiltViewModel
class TimelineViewModel @Inject constructor(
    private val repository: MediaRepository,
    private val dataStore: DataStore<Preferences>,
    private val notes: com.gal.data.index.MediaNotes,
    private val collage: com.gal.data.collage.CollageMaker,
    private val gif: com.gal.data.collage.GifMaker,
) : ViewModel() {

    companion object {
        val KEY_GRID    = intPreferencesKey("grid_columns")
        val KEY_SORT    = intPreferencesKey("sort_order")
        val KEY_FILTER  = intPreferencesKey("filter_type")
        // MediaStore ids (as strings; DataStore has no Set<Long>). Hides from Timeline only.
        val KEY_USE_TAKEN = androidx.datastore.preferences.core.booleanPreferencesKey("timeline_use_date_taken")
        val KEY_HIDDEN  = stringSetPreferencesKey("timeline_hidden_ids")
        // MediaStore bucket (folder) ids hidden from the Timeline.
        val KEY_HIDDEN_ALBUMS = stringSetPreferencesKey("timeline_hidden_albums")
    }

    private val prefs = dataStore.data

    val gridColumns = prefs
        .map { it[KEY_GRID] ?: 3 }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 3)

    val sortOrder = prefs
        .map { SortOrder.entries.getOrElse(it[KEY_SORT] ?: 0) { SortOrder.DATE_ADDED_DESC } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SortOrder.DATE_ADDED_DESC)

    val filterType = prefs
        .map { FilterType.entries.getOrElse(it[KEY_FILTER] ?: 0) { FilterType.ALL } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FilterType.ALL)

    /** Ids hidden from the Timeline. Still visible in Albums, Search and Favourites. */
    val hiddenIds: StateFlow<Set<Long>> = prefs
        .map { p -> p[KEY_HIDDEN].orEmpty().mapNotNull { it.toLongOrNull() }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    /** Folders (albums) hidden from the Timeline. Shown again when "show hidden" is on. */
    val hiddenAlbums: StateFlow<Set<Long>> = prefs
        .map { p -> p[KEY_HIDDEN_ALBUMS].orEmpty().mapNotNull { it.toLongOrNull() }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    /** Session-only: reveals hidden items (so they can be un-hidden). Resets on app restart. */
    private val _showHidden = MutableStateFlow(false)
    val showHidden: StateFlow<Boolean> = _showHidden

    /** True when the Timeline should use the capture date instead of the date added. */
    private val useTaken = prefs
        .map { it[KEY_USE_TAKEN] ?: false }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    private val viewOptions = combine(sortOrder, filterType, useTaken) { s, f, t -> Triple(s, f, t) }

    val media = combine(
        repository.timeline(),
        viewOptions,
        hiddenIds,
        showHidden,
        hiddenAlbums,
    ) { list, (sort, filter, taken), hidden, reveal, hiddenFolders ->
        val dateOf = mediaDateSelector(taken)
        val visible = if (reveal) list else list.filter { it.id !in hidden && it.albumId !in hiddenFolders }
        val filtered = when (filter) {
            FilterType.ALL    -> visible
            FilterType.PHOTOS -> visible.filter { it.type == MediaType.IMAGE }
            FilterType.VIDEOS -> visible.filter { it.type == MediaType.VIDEO }
        }
        when (sort) {
            SortOrder.DATE_ADDED_DESC    -> filtered.sortedByDescending(dateOf)
            SortOrder.DATE_ADDED_ASC     -> filtered.sortedBy(dateOf)
            SortOrder.DATE_MODIFIED_DESC -> filtered.sortedByDescending { it.dateModified }
            SortOrder.SIZE_DESC          -> filtered.sortedByDescending { it.sizeBytes }
            SortOrder.NAME_ASC           -> filtered.sortedBy { it.displayName?.lowercase() }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Same data as [media] but grouped by day for header rendering. */
    val sectioned: kotlinx.coroutines.flow.StateFlow<List<DateGroup>> = combine(media, useTaken) { list, taken ->
        list.groupedByDay(pickDate = mediaDateSelector(taken))
    }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun toggleShowHidden() = _showHidden.update { !it }

    fun addTags(items: List<Media>, raw: String) = notes.addTags(items.map { it.id }, raw)

    fun setNote(item: Media, note: String) = notes.setNote(item.id, note)

    /** Makes a collage from 2 to 4 photos. Returns true if it was saved. */
    suspend fun makeCollage(items: List<Media>): Boolean = collage.make(items) != null

    /** Makes an animated GIF from 2 to 30 photos. Returns true if it was saved. */
    suspend fun makeGif(items: List<Media>): Boolean = gif.make(items) != null

    fun currentNote(item: Media): String = notes.entry(item.id)?.note.orEmpty()

    fun hide(items: List<Media>) = viewModelScope.launch {
        val ids = items.map { it.id.toString() }
        dataStore.edit { it[KEY_HIDDEN] = it[KEY_HIDDEN].orEmpty() + ids }
    }

    fun unhide(items: List<Media>) = viewModelScope.launch {
        val ids = items.map { it.id.toString() }.toSet()
        dataStore.edit { it[KEY_HIDDEN] = it[KEY_HIDDEN].orEmpty() - ids }
    }

    fun setGridColumns(columns: Int) = viewModelScope.launch {
        dataStore.edit { it[KEY_GRID] = columns.coerceIn(2, 6) }
    }

    fun setSortOrder(sort: SortOrder) = viewModelScope.launch {
        dataStore.edit { it[KEY_SORT] = sort.ordinal }
    }

    fun setFilterType(filter: FilterType) = viewModelScope.launch {
        dataStore.edit { it[KEY_FILTER] = filter.ordinal }
    }
}
