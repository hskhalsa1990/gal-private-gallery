package com.gal.ui.screens.insights

import android.content.Context
import android.text.format.Formatter
import android.util.Size
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.gal.data.repository.MediaRepository
import com.gal.model.Media
import com.gal.model.MediaType
import com.gal.util.PhotoQuality
import com.gal.util.StorageStats
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class QualityHit(val media: Media, val issues: List<PhotoQuality.Issue>)

@HiltViewModel
class InsightsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: MediaRepository,
    private val index: com.gal.data.index.LibraryIndex,
) : ViewModel() {

    /** Photos the index marks as blurry or badly exposed. Unindexed photos are never included. */
    suspend fun lowQualityPhotos(): List<Media> = repository.timeline().first().filter {
        com.gal.util.QualityCleanup.isLowQuality(index.sharpness(it.id), index.exposure(it.id))
    }

    val report: StateFlow<StorageStats.Report?> = repository.timeline()
        .map<List<Media>, StorageStats.Report?> { StorageStats.build(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _scanning = MutableStateFlow(false)
    val scanning: StateFlow<Boolean> = _scanning.asStateFlow()

    /** (photos checked, photos total) during a scan. */
    private val _progress = MutableStateFlow(0 to 0)
    val progress: StateFlow<Pair<Int, Int>> = _progress.asStateFlow()

    /** null until a scan has run; then the flagged photos (possibly empty). */
    private val _hits = MutableStateFlow<List<QualityHit>?>(null)
    val hits: StateFlow<List<QualityHit>?> = _hits.asStateFlow()

    fun scanQuality() {
        if (_scanning.value) return
        viewModelScope.launch {
            _scanning.value = true
            val photos = repository.timeline().first().filter { it.type == MediaType.IMAGE }
            _progress.value = 0 to photos.size
            val found = mutableListOf<QualityHit>()
            photos.forEachIndexed { i, media ->
                val issues = withContext(Dispatchers.IO) { analyse(media) }
                if (issues.isNotEmpty()) found += QualityHit(media, issues)
                _progress.value = (i + 1) to photos.size
            }
            _hits.value = found
            _scanning.value = false
        }
    }

    /** Uses the system's thumbnail (no full decode), so the scan stays light on memory. */
    private fun analyse(media: Media): List<PhotoQuality.Issue> = runCatching {
        val thumb = context.contentResolver.loadThumbnail(media.uri, Size(256, 256), null)
        val w = thumb.width
        val h = thumb.height
        val pixels = IntArray(w * h)
        thumb.getPixels(pixels, 0, w, 0, 0, w, h)
        thumb.recycle()
        PhotoQuality.issues(PhotoQuality.luma(pixels), w, h)
    }.getOrDefault(emptyList())
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InsightsScreen(
    onBack: () -> Unit,
    onMediaClick: (Media) -> Unit,
    onPlacesClick: () -> Unit = {},
    onSimilarClick: () -> Unit = {},
    onRankClick: () -> Unit = {},
    viewModel: InsightsViewModel = hiltViewModel(),
    actions: com.gal.ui.actions.MediaActionsViewModel = hiltViewModel(),
) {
    val report by viewModel.report.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var cleanupCandidates by remember { mutableStateOf<List<Media>?>(null) }
    var pendingTrash by remember { mutableStateOf<List<Media>?>(null) }
    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) {}
    val trashLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        val trashed = pendingTrash
        pendingTrash = null
        if (result.resultCode == Activity.RESULT_OK && trashed != null) {
            scope.launch {
                val choice = snackbarHostState.showSnackbar(
                    message = "Moved ${trashed.size} to Trash",
                    actionLabel = "Undo",
                    duration = SnackbarDuration.Long,
                )
                if (choice == SnackbarResult.ActionPerformed) {
                    actions.restore(trashed) { req -> req?.let { restoreLauncher.launch(it) } }
                }
            }
        }
    }
    val scanning by viewModel.scanning.collectAsStateWithLifecycle()
    val progress by viewModel.progress.collectAsStateWithLifecycle()
    val hits by viewModel.hits.collectAsStateWithLifecycle()
    val context = LocalContext.current

    cleanupCandidates?.let { list ->
        AlertDialog(
            onDismissRequest = { cleanupCandidates = null },
            title = { Text("Move ${list.size} photos to Trash?") },
            text = {
                Text("These are blurry or badly exposed. You can restore them from Trash.")
            },
            confirmButton = {
                TextButton(onClick = {
                    cleanupCandidates = null
                    actions.trash(list) { req ->
                        if (req != null) {
                            pendingTrash = list
                            trashLauncher.launch(req)
                        } else {
                            scope.launch {
                                snackbarHostState.showSnackbar("Couldn't move photos to Trash")
                            }
                        }
                    }
                }) { Text("Move to Trash") }
            },
            dismissButton = {
                TextButton(onClick = { cleanupCandidates = null }) { Text("Cancel") }
            },
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Library insights") },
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
        val r = report
        if (r == null) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center,
            ) { CircularProgressIndicator() }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                item { Heading("Storage") }
                item {
                    Text(
                        text = "${bytes(context, r.totalBytes)} across ${r.count} items",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
                item { Heading("By type") }
                items(r.byType) { BucketRow(context, it, r.totalBytes) }
                item { Heading("By year") }
                items(r.byYear) { BucketRow(context, it, r.totalBytes) }
                item { Heading("Largest albums") }
                items(r.byAlbum) { BucketRow(context, it, r.totalBytes) }
                item { Heading("Largest files") }
                items(r.largest, key = { it.id }) { media ->
                    FileRow(
                        name = media.displayName ?: "Untitled",
                        detail = bytes(context, media.sizeBytes),
                        onClick = { onMediaClick(media) },
                    )
                }

                item { Heading("Find in your library") }
                item { Button(onClick = onPlacesClick) { Text("Places from GPS") } }
                item { Button(onClick = onSimilarClick) { Text("Similar photos") } }
                item { Button(onClick = onRankClick) { Text("Best photos first") } }
                item { Heading("Clean up") }
                item {
                    Text(
                        text = "Finds blurry or badly exposed photos and moves them to Trash. Restore them from Trash or undo right away.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                item {
                    Button(onClick = {
                        scope.launch {
                            val found = viewModel.lowQualityPhotos()
                            if (found.isEmpty()) {
                                snackbarHostState.showSnackbar("No low-quality photos found. Check photos first.")
                            } else {
                                cleanupCandidates = found
                            }
                        }
                    }) { Text("Review low-quality photos") }
                }
                item { Heading("Photo quality") }
                item {
                    Text(
                        text = "Finds photos that look too dark, overexposed, or blurry. Runs on this device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                item {
                    Button(onClick = { viewModel.scanQuality() }, enabled = !scanning) {
                        Text(
                            if (scanning) "Checking ${progress.first} of ${progress.second}"
                            else "Check photos"
                        )
                    }
                }
                hits?.let { list ->
                    item {
                        Text(
                            text = if (list.isEmpty()) "No issues found"
                            else "${list.size} photos may need attention",
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                    items(list, key = { it.media.id }) { hit ->
                        FileRow(
                            name = hit.media.displayName ?: "Untitled",
                            detail = hit.issues.joinToString { it.label },
                            onClick = { onMediaClick(hit.media) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Heading(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 12.dp),
    )
}

@Composable
private fun BucketRow(context: Context, bucket: StorageStats.Bucket, total: Long) {
    val fraction = if (total > 0) bucket.bytes.toFloat() / total.toFloat() else 0f
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "${bucket.label} · ${bucket.count}",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = bytes(context, bucket.bytes),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        LinearProgressIndicator(
            progress = { fraction },
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        )
    }
}

@Composable
private fun FileRow(name: String, detail: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = detail,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun bytes(context: Context, value: Long): String =
    Formatter.formatShortFileSize(context, value)
