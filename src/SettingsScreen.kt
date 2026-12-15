package com.gal.ui.screens.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.activity.result.PickVisualMediaRequest
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.gal.data.repository.MediaRepository
import com.gal.ui.theme.AppFont
import com.gal.ui.theme.CatppuccinMocha
import com.gal.ui.theme.DraculaColors
import com.gal.ui.theme.ptyxisEntries
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.roundToInt

data class SettingsState(
    val gridColumns: Int = 3,
    val timelineDateTaken: Boolean = false,
    val stripExifOnShare: Boolean = true,
    val biometricLock: Boolean = false,
    val secureDelete: Boolean = true,
    val secureThumbnailCache: Boolean = false,
    val showVideoDuration: Boolean = true,
    val showTrips: Boolean = true,
    val hapticFeedback: Boolean = true,
    val keepScreenOn: Boolean = false,
    val viewerMaxBrightness: Boolean = false,
    val slideshowIntervalSec: Int = 4,
    val slideshowLoop: Boolean = true,
    val trashSoonDays: Int = 7,
    val blockScreenshots: Boolean = false,
    val filterTouches: Boolean = true,
    val themeMode: String = "system",
    val catppuccinAccent: String = "mauve",
    val draculaAccent: String = "purple",
    val ptyxisPalette: String = "nord",
    val appFont: String = "dotgothic16",
    val isLoaded: Boolean = false,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val dataStore: DataStore<androidx.datastore.preferences.core.Preferences>,
    private val mediaRepository: MediaRepository,
) : ViewModel() {
    companion object {
        val KEY_GRID                   = intPreferencesKey("grid_columns")
        val KEY_EXIF                   = booleanPreferencesKey("strip_exif")
        val KEY_BIOMETRIC              = booleanPreferencesKey("biometric_lock")
        val KEY_SECURE_DELETE          = booleanPreferencesKey("secure_delete")
        val KEY_SECURE_THUMBNAIL_CACHE = booleanPreferencesKey("secure_thumbnail_cache")
        val KEY_SHOW_VIDEO_DURATION    = booleanPreferencesKey("show_video_duration")
        val KEY_SHOW_TRIPS             = booleanPreferencesKey("show_trips")
        val KEY_HIDDEN_FOLDERS         = androidx.datastore.preferences.core.stringSetPreferencesKey("timeline_hidden_albums")
        val KEY_HAPTIC_FEEDBACK        = booleanPreferencesKey("haptic_feedback")
        val KEY_KEEP_SCREEN_ON         = booleanPreferencesKey("keep_screen_on")
        val KEY_SLIDESHOW_INTERVAL     = intPreferencesKey("slideshow_interval_sec")
        val KEY_TRASH_SOON_DAYS        = intPreferencesKey("trash_soon_days")
        val KEY_VIEWER_BRIGHTNESS      = booleanPreferencesKey("viewer_max_brightness")
        val KEY_TIMELINE_DATE_TAKEN    = booleanPreferencesKey("timeline_use_date_taken")
        val KEY_SLIDESHOW_LOOP         = booleanPreferencesKey("slideshow_loop")
        val KEY_BLOCK_SCREENSHOTS      = booleanPreferencesKey("block_screenshots")
        val KEY_FILTER_TOUCHES         = booleanPreferencesKey("filter_touches")
        val KEY_THEME_MODE             = stringPreferencesKey("theme_mode")
        val KEY_CATPPUCCIN_ACCENT      = stringPreferencesKey("catppuccin_accent")
        val KEY_DRACULA_ACCENT         = stringPreferencesKey("dracula_accent")
        val KEY_PTYXIS_PALETTE         = stringPreferencesKey("ptyxis_palette")
        val KEY_APP_FONT               = stringPreferencesKey("app_font")
    }

    val state = dataStore.data.map { p ->
        SettingsState(
            gridColumns          = p[KEY_GRID]                   ?: 3,
            timelineDateTaken    = p[KEY_TIMELINE_DATE_TAKEN]    ?: false,
            stripExifOnShare     = p[KEY_EXIF]                   ?: true,
            biometricLock        = p[KEY_BIOMETRIC]              ?: false,
            secureDelete         = p[KEY_SECURE_DELETE]          ?: true,
            secureThumbnailCache = p[KEY_SECURE_THUMBNAIL_CACHE] ?: false,
            showVideoDuration    = p[KEY_SHOW_VIDEO_DURATION]    ?: true,
            showTrips            = p[KEY_SHOW_TRIPS]             ?: true,
            hapticFeedback       = p[KEY_HAPTIC_FEEDBACK]        ?: true,
            keepScreenOn         = p[KEY_KEEP_SCREEN_ON]         ?: false,
            viewerMaxBrightness  = p[KEY_VIEWER_BRIGHTNESS]      ?: false,
            slideshowIntervalSec = (p[KEY_SLIDESHOW_INTERVAL] ?: 4).coerceIn(2, 10),
            slideshowLoop        = p[KEY_SLIDESHOW_LOOP]         ?: true,
            trashSoonDays        = (p[KEY_TRASH_SOON_DAYS] ?: 7).coerceIn(1, 14),
            blockScreenshots     = p[KEY_BLOCK_SCREENSHOTS]      ?: false,
            filterTouches        = p[KEY_FILTER_TOUCHES]         ?: true,
            themeMode            = p[KEY_THEME_MODE]             ?: "system",
            catppuccinAccent     = p[KEY_CATPPUCCIN_ACCENT]      ?: "mauve",
            draculaAccent        = p[KEY_DRACULA_ACCENT]         ?: "purple",
            ptyxisPalette        = p[KEY_PTYXIS_PALETTE]         ?: "nord",
            appFont              = p[KEY_APP_FONT]               ?: "dotgothic16",
            isLoaded             = true,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsState())

    fun setGridColumns(v: Int)           = viewModelScope.launch { dataStore.edit { it[KEY_GRID]                   = v } }
    fun setStripExif(v: Boolean)         = viewModelScope.launch { dataStore.edit { it[KEY_EXIF]                   = v } }
    fun setBiometric(v: Boolean)         = viewModelScope.launch { dataStore.edit { it[KEY_BIOMETRIC]              = v } }
    fun setSecureDelete(v: Boolean)      = viewModelScope.launch { dataStore.edit { it[KEY_SECURE_DELETE]          = v } }
    fun setSecureThumbnailCache(v: Boolean) = viewModelScope.launch { dataStore.edit { it[KEY_SECURE_THUMBNAIL_CACHE] = v } }
    fun setShowVideoDuration(v: Boolean) = viewModelScope.launch { dataStore.edit { it[KEY_SHOW_VIDEO_DURATION]    = v } }
    fun setShowTrips(v: Boolean)         = viewModelScope.launch { dataStore.edit { it[KEY_SHOW_TRIPS]             = v } }

    /** Folders for the "Hidden folders" section. */
    val folders = mediaRepository.albums()
        .stateIn(viewModelScope, kotlinx.coroutines.flow.SharingStarted.WhileSubscribed(5_000), emptyList())

    val hiddenFolders = dataStore.data
        .map { p -> p[KEY_HIDDEN_FOLDERS].orEmpty().mapNotNull { it.toLongOrNull() }.toSet() }
        .stateIn(viewModelScope, kotlinx.coroutines.flow.SharingStarted.WhileSubscribed(5_000), emptySet())

    fun setFolderHidden(id: Long, hidden: Boolean) = viewModelScope.launch {
        dataStore.edit { p ->
            val current = p[KEY_HIDDEN_FOLDERS].orEmpty()
            p[KEY_HIDDEN_FOLDERS] = if (hidden) current + id.toString() else current - id.toString()
        }
    }
    fun setHapticFeedback(v: Boolean)    = viewModelScope.launch { dataStore.edit { it[KEY_HAPTIC_FEEDBACK]        = v } }
    fun setKeepScreenOn(v: Boolean)      = viewModelScope.launch { dataStore.edit { it[KEY_KEEP_SCREEN_ON]         = v } }
    fun setSlideshowInterval(v: Int)     = viewModelScope.launch { dataStore.edit { it[KEY_SLIDESHOW_INTERVAL]     = v.coerceIn(2, 10) } }
    fun setTrashSoonDays(v: Int)         = viewModelScope.launch { dataStore.edit { it[KEY_TRASH_SOON_DAYS]        = v.coerceIn(1, 14) } }
    fun setViewerMaxBrightness(v: Boolean) = viewModelScope.launch { dataStore.edit { it[KEY_VIEWER_BRIGHTNESS]      = v } }
    fun setTimelineDateTaken(v: Boolean) = viewModelScope.launch { dataStore.edit { it[KEY_TIMELINE_DATE_TAKEN]    = v } }
    fun setSlideshowLoop(v: Boolean)     = viewModelScope.launch { dataStore.edit { it[KEY_SLIDESHOW_LOOP]         = v } }
    fun setBlockScreenshots(v: Boolean)  = viewModelScope.launch { dataStore.edit { it[KEY_BLOCK_SCREENSHOTS]      = v } }
    fun setFilterTouches(v: Boolean)     = viewModelScope.launch { dataStore.edit { it[KEY_FILTER_TOUCHES]         = v } }
    fun setThemeMode(v: String)          = viewModelScope.launch { dataStore.edit { it[KEY_THEME_MODE]             = v } }
    fun setCatppuccinAccent(v: String)   = viewModelScope.launch { dataStore.edit { it[KEY_CATPPUCCIN_ACCENT]      = v } }
    fun setDraculaAccent(v: String)      = viewModelScope.launch { dataStore.edit { it[KEY_DRACULA_ACCENT]         = v } }
    fun setPtyxisPalette(v: String)      = viewModelScope.launch { dataStore.edit { it[KEY_PTYXIS_PALETTE]         = v } }
    fun setAppFont(v: String)            = viewModelScope.launch { dataStore.edit { it[KEY_APP_FONT]               = v } }

    /** Writes the allow-listed settings (see [com.gal.util.SettingsBackup]) as JSON to [dest]. */
    suspend fun exportSettings(dest: Uri, resolver: android.content.ContentResolver): Boolean =
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching {
                val prefs = dataStore.data.first().asMap()
                val values = org.json.JSONObject()
                prefs.forEach { (key, value) ->
                    val spec = com.gal.util.SettingsBackup.schema[key.name] ?: return@forEach
                    when {
                        value is Int && spec is com.gal.util.SettingsBackup.IntSpec -> values.put(key.name, value)
                        value is Boolean && spec is com.gal.util.SettingsBackup.BoolSpec -> values.put(key.name, value)
                        value is String && spec is com.gal.util.SettingsBackup.StringSpec -> values.put(key.name, value)
                        value is Set<*> && spec is com.gal.util.SettingsBackup.IdSetSpec ->
                            values.put(key.name, org.json.JSONArray(value.map { it.toString() }))
                    }
                }
                val root = org.json.JSONObject()
                    .put("app", "gal")
                    .put("version", com.gal.util.SettingsBackup.FORMAT_VERSION)
                    .put("settings", values)
                resolver.openOutputStream(dest, "wt")!!.use { it.write(root.toString(2).toByteArray()) }
            }.isSuccess
        }

    /** Restores settings from a file made by [exportSettings]. Returns how many were applied, or -1 if the file is invalid. */
    suspend fun importSettings(src: Uri, resolver: android.content.ContentResolver): Int =
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching {
                val text = resolver.openInputStream(src)!!.use { it.readBytes() }
                    .also { require(it.size <= 2_000_000) }
                    .toString(Charsets.UTF_8)
                val root = org.json.JSONObject(text)
                require(root.optString("app") == "gal")
                val values = root.getJSONObject("settings")
                var applied = 0
                dataStore.edit { prefs ->
                    values.keys().forEach { name ->
                        val raw = values.get(name)
                        val ok = when {
                            raw is Int -> com.gal.util.SettingsBackup.cleanInt(name, raw)?.also {
                                prefs[androidx.datastore.preferences.core.intPreferencesKey(name)] = it
                            }
                            raw is Boolean && com.gal.util.SettingsBackup.isBool(name) -> raw.also {
                                prefs[androidx.datastore.preferences.core.booleanPreferencesKey(name)] = it
                            }
                            raw is String -> com.gal.util.SettingsBackup.cleanString(name, raw)?.also {
                                prefs[androidx.datastore.preferences.core.stringPreferencesKey(name)] = it
                            }
                            raw is org.json.JSONArray -> com.gal.util.SettingsBackup.cleanIdSet(
                                name, (0 until raw.length()).map { raw.optString(it) },
                            )?.also {
                                prefs[androidx.datastore.preferences.core.stringSetPreferencesKey(name)] = it
                            }
                            else -> null
                        }
                        if (ok != null) applied++
                    }
                }
                applied
            }.getOrDefault(-1)
        }

    suspend fun importFiles(uris: List<Uri>): Int = mediaRepository.importFiles(uris)

    /** Backs up the whole (non-trashed) library into the SAF folder the user picked. */
    suspend fun exportLibrary(destTreeUri: Uri, onProgress: (Int, Int) -> Unit): Int =
        mediaRepository.exportLibrary(destTreeUri, mediaRepository.timeline().first(), onProgress)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onFindDuplicates: () -> Unit = {},
    onInsightsClick: () -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var importing by remember { mutableStateOf(false) }
    val context = LocalContext.current

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                importing = true
                val count = viewModel.importFiles(uris)
                importing = false
                snackbarHostState.showSnackbar(
                    if (count > 0) "Imported $count item${if (count == 1) "" else "s"} into Gal"
                    else "Nothing imported"
                )
            }
        }
    }

    val exportSettingsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) scope.launch {
            val ok = viewModel.exportSettings(uri, context.contentResolver)
            snackbarHostState.showSnackbar(if (ok) "Settings exported" else "Export failed")
        }
    }
    val importSettingsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) scope.launch {
            val n = viewModel.importSettings(uri, context.contentResolver)
            snackbarHostState.showSnackbar(
                if (n >= 0) "Restored $n setting${if (n == 1) "" else "s"}" else "Not a valid Gal settings file"
            )
        }
    }

    // (copied, total) while a backup is running; null when idle.
    var backupProgress by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    val backupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            context.contentResolver.takePersistableUriPermission(
                treeUri,
                android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
            )
            scope.launch {
                backupProgress = 0 to 0
                val count = viewModel.exportLibrary(treeUri) { copied, total ->
                    backupProgress = copied to total
                }
                backupProgress = null
                snackbarHostState.showSnackbar(
                    if (count > 0) "Backed up $count item${if (count == 1) "" else "s"} to folder"
                    else "Nothing to back up"
                )
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState()),
        ) {
            SectionHeader("Grid")
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Columns", style = MaterialTheme.typography.bodyLarge)
                    Text("${state.gridColumns}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                }
                Slider(
                    value = state.gridColumns.toFloat(),
                    onValueChange = { viewModel.setGridColumns(it.roundToInt()) },
                    valueRange = 2f..6f,
                    steps = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            SettingsToggle(
                title = "Group by date taken",
                subtitle = "Use the photo's own capture date instead of when it was added to this device",
                checked = state.timelineDateTaken,
                onCheckedChange = { viewModel.setTimelineDateTaken(it) },
            )
            SettingsToggle(
                title = "Video duration badge",
                subtitle = "Show clip length on video thumbnails",
                checked = state.showVideoDuration,
                onCheckedChange = { viewModel.setShowVideoDuration(it) },
            )
            SettingsToggle(
                title = "Trips in Albums",
                subtitle = "Show automatically detected trips above your albums. Years stay visible either way.",
                checked = state.showTrips,
                onCheckedChange = { viewModel.setShowTrips(it) },
            )
            val folders by viewModel.folders.collectAsStateWithLifecycle()
            val hiddenFolders by viewModel.hiddenFolders.collectAsStateWithLifecycle()
            if (folders.isNotEmpty()) {
                Text(
                    "Hidden folders",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
                folders.forEach { folder ->
                    SettingsToggle(
                        title = folder.name,
                        subtitle = "Hide photos in this folder from the Timeline",
                        checked = folder.id in hiddenFolders,
                        onCheckedChange = { viewModel.setFolderHidden(folder.id, it) },
                    )
                }
            }
            SettingsToggle(
                title = "Haptic feedback",
                subtitle = "Vibrate when long-pressing to select media",
                checked = state.hapticFeedback,
                onCheckedChange = { viewModel.setHapticFeedback(it) },
            )
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Slideshow interval", style = MaterialTheme.typography.bodyLarge)
                    Text("${state.slideshowIntervalSec} s", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                }
                Slider(
                    value = state.slideshowIntervalSec.toFloat(),
                    onValueChange = { viewModel.setSlideshowInterval(it.roundToInt()) },
                    valueRange = 2f..10f,
                    steps = 7,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            SettingsToggle(
                title = "Loop slideshow",
                subtitle = "Start over after the last item instead of stopping",
                checked = state.slideshowLoop,
                onCheckedChange = { viewModel.setSlideshowLoop(it) },
            )
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Trash: \"expiring soon\" window", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "Used by Trash → Restore expiring soon",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text("${state.trashSoonDays} d", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                }
                Slider(
                    value = state.trashSoonDays.toFloat(),
                    onValueChange = { viewModel.setTrashSoonDays(it.roundToInt()) },
                    valueRange = 1f..14f,
                    steps = 12,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            SectionHeader("Library")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = !importing) {
                        importLauncher.launch(PickVisualMediaRequest(PickVisualMedia.ImageAndVideo))
                    }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Import media", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        "Copy photos or videos from anywhere into your gallery",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (importing) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                } else {
                    Icon(
                        Icons.Outlined.AddPhotoAlternate,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onInsightsClick)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Library insights", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        "Storage by year and type, and photos that look too dark, bright or blurry",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    Icons.Outlined.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onFindDuplicates)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Find duplicates", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        "Scan your library for exact-copy photos and videos",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    Icons.Outlined.ContentCopy,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = backupProgress == null) { backupLauncher.launch(null) }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Backup to folder", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        "Copy your library to a folder you choose — stays fully offline",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (backupProgress != null) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                } else {
                    Icon(
                        Icons.Outlined.Save,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { exportSettingsLauncher.launch("gal-settings.json") }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Export settings", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        "Save display and gallery preferences to a file. Security options are not included.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { importSettingsLauncher.launch(arrayOf("application/json", "text/plain")) }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Import settings", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        "Restore preferences, pinned albums and hidden items from an exported file",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            SectionHeader("Privacy")
            SettingsToggle(
                title = "Biometric Lock",
                subtitle = "Require biometric authentication to open the app",
                checked = state.biometricLock,
                onCheckedChange = { viewModel.setBiometric(it) },
            )
            SettingsToggle(
                title = "Strip metadata on share",
                subtitle = "Removes GPS, device info and timestamps before sharing",
                checked = state.stripExifOnShare,
                onCheckedChange = { viewModel.setStripExif(it) },
            )
            SettingsToggle(
                title = "Secure delete",
                subtitle = "Overwrite file contents before deletion to reduce recovery risk",
                checked = state.secureDelete,
                onCheckedChange = { viewModel.setSecureDelete(it) },
            )
            SettingsToggle(
                title = "Memory-only thumbnails",
                subtitle = "Disable thumbnail disk cache — previews are not stored on device. Takes effect on next launch.",
                checked = state.secureThumbnailCache,
                onCheckedChange = { viewModel.setSecureThumbnailCache(it) },
            )
            SettingsToggle(
                title = "Block screenshots",
                subtitle = "Prevent screenshots and screen recording throughout the entire app",
                checked = state.blockScreenshots,
                onCheckedChange = { viewModel.setBlockScreenshots(it) },
            )
            SettingsToggle(
                title = "Tapjacking protection",
                subtitle = "Ignore taps when another window overlays this app",
                checked = state.filterTouches,
                onCheckedChange = { viewModel.setFilterTouches(it) },
            )
            SettingsToggle(
                title = "Boost brightness in viewer",
                subtitle = "Raise screen brightness to maximum while viewing a photo or video; restored when you leave",
                checked = state.viewerMaxBrightness,
                onCheckedChange = { viewModel.setViewerMaxBrightness(it) },
            )
            SettingsToggle(
                title = "Keep screen on",
                subtitle = "Prevent the screen from sleeping while viewing media",
                checked = state.keepScreenOn,
                onCheckedChange = { viewModel.setKeepScreenOn(it) },
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            SectionHeader("Display")
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                val themeOptions = listOf(
                    "system"     to "System",
                    "wallpaper"  to "Wallpaper",
                    "catppuccin" to "Catppuccin",
                    "dracula"    to "Dracula",
                    "ptyxis"     to "Ptyxis",
                )
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                ) {
                    themeOptions.forEachIndexed { i, (key, label) ->
                        SegmentedButton(
                            selected = state.themeMode == key,
                            onClick  = { viewModel.setThemeMode(key) },
                            shape    = SegmentedButtonDefaults.itemShape(index = i, count = themeOptions.size),
                        ) { Text(label, fontSize = 11.sp) }
                    }
                }
                if (state.themeMode == "catppuccin" || state.themeMode == "dracula") {
                    val context = LocalContext.current
                    val dynamicPrimary = androidx.compose.material3.dynamicDarkColorScheme(context).primary
                    val accentEntries: List<Pair<String, Color>>
                    val currentAccentKey: String
                    val onAccentPicked: (String) -> Unit
                    if (state.themeMode == "catppuccin") {
                        accentEntries    = listOf("dynamic" to dynamicPrimary) + CatppuccinMocha.accents.map { (k, v) -> k to v.second }
                        currentAccentKey = state.catppuccinAccent
                        onAccentPicked   = { viewModel.setCatppuccinAccent(it) }
                    } else {
                        accentEntries    = listOf("dynamic" to dynamicPrimary) + DraculaColors.accents.map { (k, v) -> k to v.second }
                        currentAccentKey = state.draculaAccent
                        onAccentPicked   = { viewModel.setDraculaAccent(it) }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(top = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        accentEntries.forEach { (key, color) ->
                            val isSelected = key == currentAccentKey
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .then(
                                        if (isSelected) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                        else Modifier
                                    )
                                    .clickable { onAccentPicked(key) },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (key == "dynamic") {
                                    Icon(
                                        Icons.Outlined.AutoAwesome,
                                        contentDescription = "Wallpaper color",
                                        tint = if (isSelected) Color.White else Color.White.copy(alpha = 0.7f),
                                        modifier = Modifier.size(16.dp),
                                    )
                                } else if (isSelected) {
                                    Icon(
                                        Icons.Default.Check,
                                        contentDescription = null,
                                        tint = Color.Black.copy(alpha = 0.6f),
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                }
                if (state.themeMode == "ptyxis") {
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        items(ptyxisEntries, key = { it.key }) { entry ->
                            val isSelected = entry.key == state.ptyxisPalette
                            Column(
                                modifier = Modifier
                                    .width(56.dp)
                                    .clickable { viewModel.setPtyxisPalette(entry.key) },
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(entry.swatch)
                                        .then(
                                            if (isSelected) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                            else Modifier
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            Icons.Default.Check,
                                            contentDescription = null,
                                            tint = Color.Black.copy(alpha = 0.6f),
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                                Text(
                                    entry.displayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(top = 4.dp),
                                )
                            }
                        }
                    }
                }
                Text(
                    "Font",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 16.dp),
                )
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(AppFont.entries, key = { it.key }) { font ->
                        val isSelected = font.key == state.appFont
                        Column(
                            modifier = Modifier
                                .width(84.dp)
                                .clip(MaterialTheme.shapes.medium)
                                .then(
                                    if (isSelected) Modifier.background(MaterialTheme.colorScheme.primaryContainer)
                                    else Modifier.background(MaterialTheme.colorScheme.surfaceVariant)
                                )
                                .clickable { viewModel.setAppFont(font.key) }
                                .padding(vertical = 10.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                "Aa",
                                fontFamily = font.family,
                                fontSize = 20.sp,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                font.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                    }
                }
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            var aboutExpanded by remember { mutableStateOf(false) }
            val uriHandler = LocalUriHandler.current
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { aboutExpanded = !aboutExpanded }
                    .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "About",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Icon(
                    if (aboutExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            AnimatedVisibility(visible = aboutExpanded) {
                Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
                    Text("Gallery", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        "Zero network · EXIF stripped on share · No cloud · No tracking",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    Text("Dev — Jegly", style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "github.com/jegly",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clickable { uriHandler.openUri("https://github.com/jegly") },
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "jegly.xyz",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clickable { uriHandler.openUri("https://www.jegly.xyz") },
                    )
                }
            }
        }
    }

    backupProgress?.let { (copied, total) ->
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Backing up…") },
            text = {
                Column {
                    Text(if (total > 0) "$copied / $total items" else "Preparing…")
                    Spacer(Modifier.height(12.dp))
                    if (total > 0) {
                        LinearProgressIndicator(
                            progress = { copied.toFloat() / total },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }
            },
            confirmButton = {},
        )
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp),
    )
}

@Composable
private fun SettingsToggle(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
