package com.gal.ui.screens.passport

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.gal.data.passport.PassportExporter
import com.gal.data.repository.MediaRepository
import com.gal.util.CropBox
import com.gal.util.PassportMath
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@HiltViewModel
class PassportViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: MediaRepository,
    private val exporter: PassportExporter,
) : ViewModel() {
    private val mediaId: Long = checkNotNull(savedStateHandle["mediaId"])

    private val _source = MutableStateFlow<Bitmap?>(null)
    val source: StateFlow<Bitmap?> = _source.asStateFlow()

    init {
        viewModelScope.launch {
            val media = repository.timeline().first().firstOrNull { it.id == mediaId } ?: return@launch
            _source.value = withContext(Dispatchers.IO) { exporter.loadSource(media.uri) }
        }
    }

    suspend fun savePhoto(bitmap: Bitmap, crop: CropBox, preset: com.gal.util.IdPreset): Boolean =
        withContext(Dispatchers.IO) { exporter.exportPhoto(bitmap, crop, preset) != null }

    suspend fun saveSheet(bitmap: Bitmap, crop: CropBox, preset: com.gal.util.IdPreset): Boolean =
        withContext(Dispatchers.IO) { exporter.exportSheet(bitmap, crop, preset) != null }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PassportScreen(
    onBack: () -> Unit,
    viewModel: PassportViewModel = hiltViewModel(),
) {
    val bitmap by viewModel.source.collectAsStateWithLifecycle()
    var presetIndex by rememberSaveable { mutableIntStateOf(0) }
    var zoom by rememberSaveable { mutableFloatStateOf(1f) }
    var cx by rememberSaveable { mutableFloatStateOf(0.5f) }
    var cy by rememberSaveable { mutableFloatStateOf(0.5f) }
    var viewSize by remember { mutableFloatStateOf(0f) }
    var viewHeight by remember { mutableFloatStateOf(0f) }
    val preset = PassportMath.PRESETS[presetIndex]
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Passport photo") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        val b = bitmap
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(12.dp)) {
            if (b == null) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("Loading photo…")
                }
            } else {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clipToBounds()
                        .onSizeChanged { viewSize = it.width.toFloat(); viewHeight = it.height.toFloat() }
                        .pointerInput(b) {
                            detectTransformGestures { _, pan, gestureZoom, _ ->
                                zoom = (zoom * gestureZoom).coerceIn(1f, 4f)
                                // Dragging moves the frame over the photo, in photo-width fractions.
                                val fit = minOf(viewSize / b.width, viewHeight / b.height)
                                val dispW = b.width * fit
                                val dispH = b.height * fit
                                if (dispW > 0f && dispH > 0f) {
                                    cx = (cx - pan.x / dispW).coerceIn(0f, 1f)
                                    cy = (cy - pan.y / dispH).coerceIn(0f, 1f)
                                }
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        bitmap = b.asImageBitmap(),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit,
                    )
                    Canvas(Modifier.fillMaxSize()) {
                        val fit = minOf(size.width / b.width, size.height / b.height)
                        val dispW = b.width * fit
                        val dispH = b.height * fit
                        val ox = (size.width - dispW) / 2f
                        val oy = (size.height - dispH) / 2f
                        val r = PassportMath.cropRect(b.width, b.height, preset.aspect, zoom, cx, cy)
                        val left = ox + r.left * fit
                        val top = oy + r.top * fit
                        val w = r.width * fit
                        val h = r.height * fit
                        val dim = Color.Black.copy(alpha = 0.55f)
                        drawRect(dim, Offset(0f, 0f), Size(size.width, top))
                        drawRect(dim, Offset(0f, top + h), Size(size.width, size.height - top - h))
                        drawRect(dim, Offset(0f, top), Size(left, h))
                        drawRect(dim, Offset(left + w, top), Size(size.width - left - w, h))
                        drawRect(Color.White, Offset(left, top), Size(w, h), style = Stroke(width = 3f))
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PassportMath.PRESETS.forEachIndexed { i, p ->
                        FilterChip(
                            selected = i == presetIndex,
                            onClick = { presetIndex = i },
                            label = { Text(p.label) },
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Zoom", style = MaterialTheme.typography.bodyMedium)
                    Slider(
                        value = zoom,
                        onValueChange = { zoom = it },
                        valueRange = 1f..4f,
                        modifier = Modifier.padding(horizontal = 8.dp),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(onClick = {
                        scope.launch {
                            val ok = viewModel.savePhoto(b, PassportMath.cropRect(b.width, b.height, preset.aspect, zoom, cx, cy), preset)
                            snackbar.showSnackbar(if (ok) "Saved to Pictures/Gal" else "Couldn't save the photo")
                        }
                    }) { Text("Save photo") }
                    Button(onClick = {
                        scope.launch {
                            val ok = viewModel.saveSheet(b, PassportMath.cropRect(b.width, b.height, preset.aspect, zoom, cx, cy), preset)
                            snackbar.showSnackbar(if (ok) "Saved 4×6 sheet to Pictures/Gal" else "Couldn't save the sheet")
                        }
                    }) { Text("Save 4×6 sheet") }
                }
                Text(
                    "Drag to position the frame, pinch or use the slider to zoom. Check the size against the current official rules.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
}
