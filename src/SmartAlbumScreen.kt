package com.gal.ui.screens.albums

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.gal.data.repository.MediaRepository
import com.gal.model.Media
import com.gal.model.takenOrAdded
import com.gal.ui.components.MediaGrid
import com.gal.ui.screens.settings.SettingsViewModel
import com.gal.util.Events
import com.gal.util.SmartAlbum
import com.gal.util.SmartAlbums
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** User-chosen names for smart albums, keyed by each album's start time. Stored as "start\u0001name". */
object AlbumNames {
    val KEY = stringSetPreferencesKey("smart_album_names")

    fun parse(entries: Set<String>): Map<Long, String> = entries.mapNotNull { e ->
        val i = e.indexOf('\u0001')
        if (i < 0) null else e.substring(0, i).toLongOrNull()?.let { it to e.substring(i + 1) }
    }.toMap()

    fun encode(names: Map<Long, String>): Set<String> =
        names.map { (k, v) -> "$k\u0001$v" }.toSet()
}

/** Smart albums shown on the Albums tab: trips (optional), years, and events, with custom names. */
@HiltViewModel
class SmartAlbumsViewModel @Inject constructor(
    repository: MediaRepository,
    dataStore: DataStore<Preferences>,
) : ViewModel() {
    val albums = combine(
        repository.timeline(),
        dataStore.data.map { p ->
            (p[SettingsViewModel.KEY_SHOW_TRIPS] ?: true) to AlbumNames.parse(p[AlbumNames.KEY] ?: emptySet())
        },
    ) { list, (showTrips, names) ->
        (SmartAlbums.build(list, includeTrips = showTrips) + Events.build(list, names))
            .map { a -> names[a.startMs]?.let { a.copy(title = it) } ?: a }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
}

/** The contents of one smart album: items whose capture time falls in its window, plus its name. */
@HiltViewModel
class SmartAlbumViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    repository: MediaRepository,
    private val dataStore: DataStore<Preferences>,
) : ViewModel() {
    private val startMs: Long = checkNotNull(savedStateHandle["startMs"])
    private val endMs: Long = checkNotNull(savedStateHandle["endMs"])

    val media = repository.timeline()
        .map { list -> list.filter { it.takenOrAdded().time in startMs..endMs } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val customName = dataStore.data
        .map { AlbumNames.parse(it[AlbumNames.KEY] ?: emptySet())[startMs] }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Blank clears the custom name and falls back to the default title. */
    fun rename(name: String) = viewModelScope.launch {
        dataStore.edit { p ->
            val names = AlbumNames.parse(p[AlbumNames.KEY] ?: emptySet()).toMutableMap()
            if (name.isBlank()) names.remove(startMs) else names[startMs] = name.trim()
            p[AlbumNames.KEY] = AlbumNames.encode(names)
        }
    }
}

/** Horizontal row of smart-album cards, placed as a full-width item in the Albums grid. */
@Composable
fun SmartAlbumRow(albums: List<SmartAlbum>, onClick: (SmartAlbum) -> Unit) {
    Column(modifier = Modifier.padding(bottom = 8.dp)) {
        Text(
            text = "Smart albums",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(albums, key = { "${it.startMs}-${it.endMs}" }) { album ->
                Surface(
                    onClick = { onClick(album) },
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.width(168.dp),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = album.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = album.subtitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartAlbumScreen(
    title: String,
    onBack: () -> Unit,
    onMediaClick: (Media) -> Unit,
    viewModel: SmartAlbumViewModel = hiltViewModel(),
    settingsViewModel: SettingsViewModel = hiltViewModel(),
) {
    val media by viewModel.media.collectAsStateWithLifecycle()
    val customName by viewModel.customName.collectAsStateWithLifecycle()
    val settings by settingsViewModel.state.collectAsStateWithLifecycle()
    var showRename by remember { mutableStateOf(false) }
    val shownTitle = customName ?: title

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = shownTitle, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { showRename = true }) {
                        Icon(Icons.Outlined.DriveFileRenameOutline, contentDescription = "Rename album")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
    ) { padding ->
        if (media.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "No items",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            MediaGrid(
                media = media,
                columns = 3,
                selectedIds = emptySet(),
                showVideoDuration = settings.showVideoDuration,
                hapticFeedback = settings.hapticFeedback,
                onMediaClick = onMediaClick,
                onMediaLongClick = { },
                onMediaDragSelect = { },
                modifier = Modifier.fillMaxSize().padding(padding),
            )
        }
    }

    if (showRename) {
        var draft by rememberSaveable { mutableStateOf(shownTitle) }
        AlertDialog(
            onDismissRequest = { showRename = false },
            title = { Text("Rename album") },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    singleLine = true,
                    label = { Text("Name (blank to reset)") },
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.rename(draft)
                    showRename = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showRename = false }) { Text("Cancel") }
            },
        )
    }
}
