package com.gal.ui.screens.insights

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.gal.data.index.LibraryIndex
import com.gal.data.repository.MediaRepository
import com.gal.model.DateGroup
import com.gal.model.Media
import com.gal.ui.components.MediaGrid
import com.gal.ui.components.MediaSectionedGrid
import com.gal.util.Places
import com.gal.util.SimilarPhotos
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Shared prompt: explains that a feature needs the library index, and runs it with progress. */
@Composable
fun IndexPrompt(indexed: Boolean, running: Boolean, progress: Pair<Int, Int>, onIndex: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = when {
                running -> "Reading photos on this device: ${progress.first} of ${progress.second}"
                indexed -> "Library indexed. Index again to pick up new photos."
                else -> "This needs a quick on-device pass over your photos. Nothing leaves the device."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (running) {
            LinearProgressIndicator(
                progress = {
                    if (progress.second == 0) 0f else progress.first / progress.second.toFloat()
                },
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            Button(onClick = onIndex) { Text(if (indexed) "Index new photos" else "Index library") }
        }
    }
}

// ── Places from GPS ────────────────────────────────────────────────────────

@HiltViewModel
class PlacesViewModel @Inject constructor(
    private val repository: MediaRepository,
    val index: LibraryIndex,
) : ViewModel() {
    val media: StateFlow<List<Media>> = repository.timeline()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val clusters: StateFlow<List<Places.Cluster>> = combine(media, index.version) { list, _ ->
        Places.cluster(list.mapNotNull { index.geo(it.id) })
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun indexLibrary() = viewModelScope.launch { index.index(media.value) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlacesScreen(
    onBack: () -> Unit,
    onMediaClick: (Media) -> Unit,
    viewModel: PlacesViewModel = hiltViewModel(),
) {
    val media by viewModel.media.collectAsStateWithLifecycle()
    val clusters by viewModel.clusters.collectAsStateWithLifecycle()
    val running by viewModel.index.running.collectAsStateWithLifecycle()
    val progress by viewModel.index.progress.collectAsStateWithLifecycle()
    var open by remember { mutableStateOf<Places.Cluster?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(open?.label ?: "Places from GPS") },
                navigationIcon = {
                    IconButton(onClick = { if (open != null) open = null else onBack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
    ) { padding ->
        val current = open
        if (current != null) {
            val ids = remember(current) { current.ids.toSet() }
            val items = media.filter { it.id in ids }
            MediaGrid(
                media = items,
                columns = 3,
                showVideoDuration = true,
                hapticFeedback = false,
                onMediaClick = onMediaClick,
                onMediaLongClick = { },
                modifier = Modifier.fillMaxSize().padding(padding),
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    IndexPrompt(
                        indexed = clusters.isNotEmpty(),
                        running = running,
                        progress = progress,
                        onIndex = { viewModel.indexLibrary() },
                    )
                }
                if (clusters.isEmpty() && !running) {
                    item {
                        Text(
                            text = "No geotagged photos found yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                items(clusters, key = { it.label }) { cluster ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { open = cluster }
                            .padding(vertical = 10.dp),
                    ) {
                        Text(cluster.label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        Text(
                            "${cluster.ids.size} photos",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

// ── Similar photos ─────────────────────────────────────────────────────────

@HiltViewModel
class SimilarViewModel @Inject constructor(
    private val repository: MediaRepository,
    val index: LibraryIndex,
) : ViewModel() {
    val media: StateFlow<List<Media>> = repository.timeline()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val indexed: StateFlow<Boolean> = combine(media, index.version) { list, _ ->
        list.any { index.isIndexed(it.id) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val groups: StateFlow<List<List<Media>>> = combine(media, index.version) { list, _ ->
        val byId = list.associateBy { it.id }
        val hashes = list.mapNotNull { m -> index.hash(m.id)?.let { m.id to it } }
        SimilarPhotos.groups(hashes).map { ids -> ids.mapNotNull { byId[it] } }
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun indexLibrary() = viewModelScope.launch { index.index(media.value) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SimilarScreen(
    onBack: () -> Unit,
    onMediaClick: (Media) -> Unit,
    viewModel: SimilarViewModel = hiltViewModel(),
) {
    val groups by viewModel.groups.collectAsStateWithLifecycle()
    val running by viewModel.index.running.collectAsStateWithLifecycle()
    val progress by viewModel.index.progress.collectAsStateWithLifecycle()
    val indexed by viewModel.indexed.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Similar photos") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            IndexPrompt(
                indexed = indexed,
                running = running,
                progress = progress,
                onIndex = { viewModel.indexLibrary() },
            )
            if (groups.isEmpty()) {
                if (indexed && !running) {
                    Text(
                        text = "No similar photos found.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            } else {
                val sections = groups.mapIndexed { i, g ->
                    DateGroup("Group ${i + 1} · ${g.size} similar", g)
                }
                MediaSectionedGrid(
                    sections = sections,
                    columns = 3,
                    selectedIds = emptySet(),
                    showVideoDuration = true,
                    hapticFeedback = false,
                    onMediaClick = onMediaClick,
                    onMediaLongClick = { },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

// ── Best photos first ──────────────────────────────────────────────────────

@HiltViewModel
class RankViewModel @Inject constructor(
    private val repository: MediaRepository,
    val index: LibraryIndex,
) : ViewModel() {
    val media: StateFlow<List<Media>> = repository.timeline()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Scored photos, best first. Flat list on purpose: day headers would override the order. */
    val ranked: StateFlow<List<Media>> = combine(media, index.version) { list, _ ->
        list.filter { index.quality(it.id) != null }
            .sortedByDescending { index.quality(it.id) }
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun indexLibrary() = viewModelScope.launch { index.index(media.value) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RankScreen(
    onBack: () -> Unit,
    onMediaClick: (Media) -> Unit,
    viewModel: RankViewModel = hiltViewModel(),
) {
    val ranked by viewModel.ranked.collectAsStateWithLifecycle()
    val running by viewModel.index.running.collectAsStateWithLifecycle()
    val progress by viewModel.index.progress.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Best photos first") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            IndexPrompt(
                indexed = ranked.isNotEmpty(),
                running = running,
                progress = progress,
                onIndex = { viewModel.indexLibrary() },
            )
            MediaGrid(
                media = ranked,
                columns = 3,
                showVideoDuration = true,
                hapticFeedback = false,
                onMediaClick = onMediaClick,
                onMediaLongClick = { },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
