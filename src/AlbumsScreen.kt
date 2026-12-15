package com.gal.ui.screens.albums

import androidx.compose.foundation.lazy.grid.GridItemSpan
import com.gal.util.SmartAlbum

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil3.compose.AsyncImage
import com.gal.data.repository.MediaRepository
import com.gal.model.Album
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.background
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import javax.inject.Inject

@HiltViewModel
class AlbumsViewModel @Inject constructor(
    repository: MediaRepository,
    private val dataStore: DataStore<Preferences>,
) : ViewModel() {
    private val KEY_ALBUM_SORT = stringPreferencesKey("album_sort")

    val sort = dataStore.data
        .map { p -> AlbumSort.entries.firstOrNull { it.name == p[KEY_ALBUM_SORT] } ?: AlbumSort.DEFAULT }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AlbumSort.DEFAULT)

    private val KEY_PINNED = stringSetPreferencesKey("pinned_album_ids")

    val pinned = dataStore.data
        .map { p -> p[KEY_PINNED].orEmpty().mapNotNull { it.toLongOrNull() }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    val albums = combine(repository.albums(), sort, pinned) { list, order, pins ->
        val sorted = when (order) {
            AlbumSort.DEFAULT -> list
            AlbumSort.NAME    -> list.sortedBy { it.name.lowercase() }
            AlbumSort.COUNT   -> list.sortedByDescending { it.mediaCount }
        }
        // Stable partition: pinned albums first, each group keeping the chosen order.
        sorted.sortedBy { it.id !in pins }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList<Album>())

    fun togglePin(album: Album) = viewModelScope.launch {
        val id = album.id.toString()
        dataStore.edit {
            val current = it[KEY_PINNED].orEmpty()
            it[KEY_PINNED] = if (id in current) current - id else current + id
        }
    }

    fun setSort(order: AlbumSort) = viewModelScope.launch {
        dataStore.edit { it[KEY_ALBUM_SORT] = order.name }
    }
}

enum class AlbumSort(val label: String) {
    DEFAULT("Default"),
    NAME("Name (A–Z)"),
    COUNT("Most items"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlbumsScreen(
    onAlbumClick: (Album) -> Unit,
    onSmartClick: (SmartAlbum) -> Unit = {},
    onTrashClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    viewModel: AlbumsViewModel = hiltViewModel(),
    smartViewModel: SmartAlbumsViewModel = hiltViewModel(),
) {
    val albums by viewModel.albums.collectAsStateWithLifecycle()
    val smartAlbums by smartViewModel.albums.collectAsStateWithLifecycle()
    val sort by viewModel.sort.collectAsStateWithLifecycle()
    val pinned by viewModel.pinned.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(rememberTopAppBarState())

    var columns by remember { mutableIntStateOf(2) }
    var pinchAccum by remember { mutableFloatStateOf(1f) }
    var showMenu by remember { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = { Text("Albums") },
                actions = {
                    IconButton(onClick = { columns = if (columns >= 4) 1 else columns + 1 }) {
                        Icon(
                            if (columns <= 2) Icons.Outlined.GridView else Icons.AutoMirrored.Outlined.ViewList,
                            contentDescription = "Change grid size",
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Box {
                        IconButton(onClick = { showMenu = true }) {
                            Icon(Icons.Outlined.MoreVert, contentDescription = "More")
                        }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false },
                        ) {
                            AlbumSort.entries.forEach { option ->
                                DropdownMenuItem(
                                    text = {
                                        Text("Sort: ${option.label}" + if (option == sort) "  ✓" else "")
                                    },
                                    onClick = { showMenu = false; viewModel.setSort(option) },
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("Trash") },
                                leadingIcon = { Icon(Icons.Outlined.Delete, contentDescription = null) },
                                onClick = { showMenu = false; onTrashClick() },
                            )
                            DropdownMenuItem(
                                text = { Text("Settings") },
                                leadingIcon = { Icon(Icons.Outlined.Settings, contentDescription = null) },
                                onClick = { showMenu = false; onSettingsClick() },
                            )
                        }
                    }
                },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
    ) { padding ->
        if (albums.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "No albums found",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                contentPadding = PaddingValues(
                    start = 12.dp, end = 12.dp,
                    top = padding.calculateTopPadding() + 8.dp,
                    bottom = padding.calculateBottomPadding() + 8.dp +
                        com.gal.ui.navigation.LocalFloatingNavBarPadding.current,
                ),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTransformGestures { _, _, zoom, _ ->
                            pinchAccum *= zoom
                            when {
                                pinchAccum > 1.3f -> {
                                    columns = (columns - 1).coerceIn(1, 4)
                                    pinchAccum = 1f
                                }
                                pinchAccum < 0.75f -> {
                                    columns = (columns + 1).coerceIn(1, 4)
                                    pinchAccum = 1f
                                }
                            }
                        }
                    },
            ) {
                if (smartAlbums.isNotEmpty()) {
                    item(span = { GridItemSpan(columns) }) {
                        SmartAlbumRow(albums = smartAlbums, onClick = onSmartClick)
                    }
                }
                items(albums, key = { it.id }) { album ->
                    AlbumCard(
                        album = album,
                        compact = columns >= 3,
                        pinned = album.id in pinned,
                        onClick = { onAlbumClick(album) },
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            viewModel.togglePin(album)
                        },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AlbumCard(
    album: Album,
    compact: Boolean,
    pinned: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val shape = RoundedCornerShape(if (compact) 8.dp else 16.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        Box {
        AsyncImage(
            model = album.coverUri,
            contentDescription = album.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(shape),
        )
        if (pinned) {
            Icon(
                imageVector = Icons.Filled.PushPin,
                contentDescription = "Pinned",
                tint = Color.White,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
                    .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                    .padding(4.dp)
                    .size(14.dp),
            )
        }
        }
        Column(modifier = Modifier.padding(horizontal = 4.dp, vertical = if (compact) 4.dp else 8.dp)) {
            Text(
                text = album.name,
                style = if (compact) MaterialTheme.typography.bodyMedium
                        else MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${album.mediaCount}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
