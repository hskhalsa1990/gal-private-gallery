package com.gal.ui.screens.timeline

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DriveFileMove
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gal.R
import androidx.compose.material.icons.outlined.Person
import com.gal.ui.components.ShareOptionsDialog
import com.gal.util.ExportQuality
import com.gal.util.ExportSize
import androidx.compose.material.icons.outlined.Slideshow
import androidx.compose.material.icons.outlined.Dashboard
import androidx.activity.compose.BackHandler
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material.icons.outlined.Label
import com.gal.ui.components.TagDialog
import kotlinx.coroutines.launch
import android.app.Activity
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import com.gal.ui.components.BatchRenameDialog
import com.gal.util.RenamePattern
import com.gal.model.Media
import com.gal.model.mediaDateSelector
import com.gal.ui.actions.MediaActionsViewModel
import com.gal.ui.components.AlbumPickerSheet
import com.gal.ui.components.MediaSectionedGrid
import com.gal.ui.components.SelectionAppBar
import com.gal.ui.components.rememberSelectionState
import com.gal.ui.screens.settings.SettingsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimelineScreen(
    onMediaClick: (Media) -> Unit,
    onSettingsClick: () -> Unit,
    onMemoryClick: (com.gal.util.SmartAlbum) -> Unit = {},
    onPassportClick: (com.gal.model.Media) -> Unit = {},
    memoriesViewModel: MemoriesViewModel = hiltViewModel(),
    viewModel: TimelineViewModel = hiltViewModel(),
    settingsViewModel: SettingsViewModel = hiltViewModel(),
    actions: MediaActionsViewModel = hiltViewModel(),
) {
    val media       by viewModel.media.collectAsStateWithLifecycle()
    val memories    by memoriesViewModel.memories.collectAsStateWithLifecycle()
    val sectioned   by viewModel.sectioned.collectAsStateWithLifecycle()
    val gridColumns by viewModel.gridColumns.collectAsStateWithLifecycle()
    val sortOrder   by viewModel.sortOrder.collectAsStateWithLifecycle()
    val filterType  by viewModel.filterType.collectAsStateWithLifecycle()
    val hiddenIds   by viewModel.hiddenIds.collectAsStateWithLifecycle()
    val showHidden  by viewModel.showHidden.collectAsStateWithLifecycle()
    val settings    by settingsViewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(rememberTopAppBarState())
    var showSortMenu   by remember { mutableStateOf(false) }
    var showFilterMenu by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var jumpToMillis by remember { mutableStateOf<Long?>(null) }

    val selection = rememberSelectionState()
    // Back clears the selection first (predictive back), then leaves the screen as usual.
    BackHandler(enabled = selection.isActive) { selection.clear() }
    // Tablets and unfolded Fold screens get more columns, with a cap so cells stay usable.
    val wideScreen = LocalConfiguration.current.screenWidthDp >= 600
    // Batch rename waits for write access; a plan is kept until the system answers.
    var pendingRename by remember { mutableStateOf<List<Pair<Media, String>>?>(null) }
    var showRename by remember { mutableStateOf(false) }
    var pendingRotate by remember { mutableStateOf<Pair<List<Media>, Int>?>(null) }
    var pendingUndo by remember { mutableStateOf<Pair<List<Media>, Int>?>(null) }
    var tagTargets by remember { mutableStateOf<List<Media>>(emptyList()) }
    var shareTargets by remember { mutableStateOf<List<Media>>(emptyList()) }
    var pendingTrash by remember { mutableStateOf<List<Media>?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        val undo = pendingUndo
        pendingUndo = null
        if (undo != null && result.resultCode == Activity.RESULT_OK) {
            actions.applyBatchRotate(undo.first, undo.second) { }
        }
    }

    // Rotates a batch and offers Undo, which reverses the rotation.
    fun rotateSelection(items: List<Media>, degrees: Int) {
        actions.applyBatchRotate(items, degrees) { done ->
            selection.clear()
            scope.launch {
                val r = snackbarHostState.showSnackbar(
                    message = "Rotated $done",
                    actionLabel = "Undo",
                    duration = SnackbarDuration.Long,
                )
                if (r == SnackbarResult.ActionPerformed) {
                    actions.requestWrite(items) { req ->
                        if (req != null) {
                            pendingUndo = items to -degrees
                            restoreLauncher.launch(req)
                        } else {
                            actions.applyBatchRotate(items, -degrees) { }
                        }
                    }
                }
            }
        }
    }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        val ok = result.resultCode == Activity.RESULT_OK
        val plan = pendingRename
        pendingRename = null
        val trashed = pendingTrash
        pendingTrash = null
        val rotated = pendingRotate
        pendingRotate = null
        when {
            plan != null && ok -> actions.applyBatchRename(plan) { selection.clear() }
            rotated != null && ok -> rotateSelection(rotated.first, rotated.second)
            trashed != null && ok -> {
                selection.clear()
                scope.launch {
                    val r = snackbarHostState.showSnackbar(
                        message = "Moved ${trashed.size} to Trash",
                        actionLabel = "Undo",
                        duration = SnackbarDuration.Long,
                    )
                    if (r == SnackbarResult.ActionPerformed) {
                        actions.restore(trashed) { req -> if (req != null) restoreLauncher.launch(req) }
                    }
                }
            }
            else -> selection.clear()
        }
    }
    val launch: (IntentSenderRequest?) -> Unit = { req ->
        if (req != null) launcher.launch(req) else selection.clear()
    }

    var pickerMode by remember { mutableStateOf<PickerMode?>(null) }

    if (showRename) {
        val toRename = media.filter { it.id in selection.selected }
        BatchRenameDialog(
            count = toRename.size,
            onDismiss = { showRename = false },
            onConfirm = { pattern ->
                showRename = false
                val plan = toRename.mapIndexed { i, m ->
                    m to RenamePattern.render(pattern, m, i + 1, toRename.size)
                }
                actions.requestWrite(toRename) { req ->
                    if (req != null) {
                        pendingRename = plan
                        launcher.launch(req)
                    } else {
                        actions.applyBatchRename(plan) { selection.clear() }
                    }
                }
            },
        )
    }

    if (tagTargets.isNotEmpty()) {
        val targets = tagTargets
        TagDialog(
            count = targets.size,
            initialNote = if (targets.size == 1) viewModel.currentNote(targets[0]) else "",
            onDismiss = { tagTargets = emptyList() },
            onConfirm = { tags, note ->
                viewModel.addTags(targets, tags)
                if (targets.size == 1 && note != null) viewModel.setNote(targets[0], note)
                tagTargets = emptyList()
            },
        )
    }

    if (shareTargets.isNotEmpty()) {
        val targets = shareTargets
        ShareOptionsDialog(
            onDismiss = { shareTargets = emptyList() },
            onConfirm = { size, quality ->
                shareTargets = emptyList()
                if (size == ExportSize.ORIGINAL) {
                    actions.share(targets) { intent ->
                        context.startActivity(intent)
                        selection.clear()
                    }
                } else {
                    actions.shareSized(targets, size, quality) { intent ->
                        if (intent != null) {
                            context.startActivity(intent)
                            selection.clear()
                        } else {
                            scope.launch {
                                snackbarHostState.showSnackbar("Couldn't prepare photos for sharing")
                            }
                        }
                    }
                }
            },
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            if (selection.isActive) {
                val selectedItems = media.filter { it.id in selection.selected }
                SelectionAppBar(
                    selection = selection,
                    allIds = media.map { it.id },
                    actions = {
                        IconButton(onClick = {
                            shareTargets = selectedItems
                        }) { Icon(Icons.Outlined.Share, contentDescription = "Share") }
                        IconButton(onClick = {
                            actions.setFavorite(selectedItems, true, launch)
                        }) { Icon(Icons.Outlined.FavoriteBorder, contentDescription = "Favorite") }
                        IconButton(onClick = { pickerMode = PickerMode.COPY }) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy to album")
                        }
                        IconButton(onClick = {
                            actions.requestWrite(selectedItems) { req ->
                                if (req != null) {
                                    pendingRotate = selectedItems to 90
                                    launcher.launch(req)
                                } else {
                                    rotateSelection(selectedItems, 90)
                                }
                            }
                        }) {
                            Icon(Icons.Outlined.Refresh, contentDescription = "Rotate selected 90°")
                        }
                        if (selectedItems.size == 1) {
                            IconButton(onClick = { onPassportClick(selectedItems.first()) }) {
                                Icon(Icons.Outlined.Person, contentDescription = "Passport photo")
                            }
                        }
                        if (selectedItems.size in 2..30) {
                            IconButton(onClick = {
                                val items = selectedItems
                                scope.launch {
                                    val ok = viewModel.makeGif(items)
                                    selection.clear()
                                    snackbarHostState.showSnackbar(
                                        message = if (ok) "Saved an animated GIF to Pictures/Gal" else "Couldn't make a GIF",
                                        duration = SnackbarDuration.Short,
                                    )
                                }
                            }) {
                                Icon(Icons.Outlined.Slideshow, contentDescription = "Make an animated GIF")
                            }
                        }
                        if (selectedItems.size in 2..4) {
                            IconButton(onClick = {
                                val items = selectedItems
                                scope.launch {
                                    val ok = viewModel.makeCollage(items)
                                    selection.clear()
                                    snackbarHostState.showSnackbar(
                                        message = if (ok) "Saved a collage to Pictures/Gal" else "Couldn't make a collage",
                                        duration = SnackbarDuration.Short,
                                    )
                                }
                            }) {
                                Icon(Icons.Outlined.Dashboard, contentDescription = "Make a collage")
                            }
                        }
                        IconButton(onClick = { tagTargets = selectedItems }) {
                            Icon(Icons.Outlined.Label, contentDescription = "Tags and notes")
                        }
                        IconButton(onClick = { showRename = true }) {
                            Icon(Icons.Outlined.DriveFileRenameOutline, contentDescription = "Rename selected")
                        }
                        IconButton(onClick = { pickerMode = PickerMode.MOVE }) {
                            Icon(Icons.AutoMirrored.Outlined.DriveFileMove, contentDescription = "Move to album")
                        }
                        // While hidden items are revealed the action un-hides; otherwise it hides.
                        IconButton(onClick = {
                            if (showHidden) viewModel.unhide(selectedItems)
                            else viewModel.hide(selectedItems)
                            selection.clear()
                        }) {
                            Icon(
                                if (showHidden) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                                contentDescription = if (showHidden) "Unhide" else "Hide from timeline",
                            )
                        }
                        IconButton(onClick = {
                            actions.trash(selectedItems) { req ->
                                if (req != null) {
                                    pendingTrash = selectedItems
                                    launcher.launch(req)
                                } else {
                                    selection.clear()
                                }
                            }
                        }) { Icon(Icons.Outlined.Delete, contentDescription = "Trash") }
                    },
                )
            } else {
                TopAppBar(
                    title = {},
                    actions = {
                        SortMenu(sortOrder, viewModel::setSortOrder, showSortMenu) { showSortMenu = it }
                        IconButton(onClick = { showDatePicker = true }) {
                            Icon(Icons.Outlined.CalendarMonth, contentDescription = "Go to date")
                        }
                        FilterMenu(filterType, viewModel::setFilterType, showFilterMenu) { showFilterMenu = it }
                        if (hiddenIds.isNotEmpty()) {
                            IconButton(onClick = { viewModel.toggleShowHidden() }) {
                                Icon(
                                    if (showHidden) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                                    contentDescription = if (showHidden) "Hide hidden items" else "Show hidden items",
                                    tint = if (showHidden) MaterialTheme.colorScheme.primary
                                           else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                        TooltipBox(
                            positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                            tooltip = { PlainTooltip { Text("Settings") } },
                            state = rememberTooltipState(),
                        ) {
                            IconButton(onClick = onSettingsClick) {
                                Icon(Icons.Outlined.Settings, contentDescription = "Settings")
                            }
                        }
                    },
                    scrollBehavior = scrollBehavior,
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ),
                )
            }
        },
    ) { padding ->
        if (media.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.empty_timeline),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            Column(modifier = Modifier.padding(padding)) {
                if (memories.isNotEmpty()) MemoriesRow(memories, onMemoryClick)
                MediaSectionedGrid(
                    modifier = Modifier.weight(1f),
                    sections = sectioned,
                    columns = if (wideScreen) (gridColumns + 2).coerceAtMost(8) else gridColumns,
                    selectedIds = selection.selected,
                    showVideoDuration = settings.showVideoDuration,
                    hapticFeedback = settings.hapticFeedback,
                    onMediaClick = { item ->
                        if (selection.isActive) selection.toggle(item.id)
                        else onMediaClick(item)
                    },
                    onMediaLongClick = { item -> selection.toggle(item.id) },
                    modifier = Modifier.fillMaxSize(),
                    onColumnsChange = { viewModel.setGridColumns(it) },
                    onMediaDragSelect = { selection.add(it) },
                    jumpToMillis = jumpToMillis,
                    sectionDate = mediaDateSelector(settings.timelineDateTaken),
                    onJumpHandled = { jumpToMillis = null },
                    onSectionClick = { items ->
                        val ids = items.map { it.id }
                        if (ids.all { it in selection.selected }) selection.removeAll(ids)
                        else selection.addAll(ids)
                    },
                )
            }
        }

        if (showDatePicker) {
            val pickerState = rememberDatePickerState()
            DatePickerDialog(
                onDismissRequest = { showDatePicker = false },
                confirmButton = {
                    TextButton(onClick = {
                        pickerState.selectedDateMillis?.let { utcMillis ->
                            // The picker returns midnight UTC of the chosen day; rebuild it as
                            // local midnight so it compares correctly with local dates.
                            val utc = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"))
                                .apply { timeInMillis = utcMillis }
                            jumpToMillis = java.util.Calendar.getInstance().apply {
                                clear()
                                set(utc.get(java.util.Calendar.YEAR), utc.get(java.util.Calendar.MONTH),
                                    utc.get(java.util.Calendar.DAY_OF_MONTH), 12, 0)
                            }.timeInMillis
                        }
                        showDatePicker = false
                    }) { Text("Go") }
                },
                dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } },
            ) { DatePicker(state = pickerState) }
        }

        pickerMode?.let { mode ->
            val selectedItems = media.filter { it.id in selection.selected }
            AlbumPickerSheet(
                albumsFlow = actions.albums,
                title = if (mode == PickerMode.COPY) "Copy to album" else "Move to album",
                onDismiss = { pickerMode = null },
                onAlbumPicked = { album ->
                    if (mode == PickerMode.COPY) {
                        actions.copyToAlbum(selectedItems, album) { selection.clear() }
                    } else {
                        actions.moveToAlbum(selectedItems, album, launch)
                    }
                    pickerMode = null
                },
            )
        }
    }
}

private enum class PickerMode { COPY, MOVE }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SortMenu(
    current: SortOrder,
    onPick: (SortOrder) -> Unit,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
) {
    Box {
        TooltipBox(
            positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
            tooltip = { PlainTooltip { Text("Sort") } },
            state = rememberTooltipState(),
        ) {
            IconButton(onClick = { onExpandedChange(true) }) {
                Icon(Icons.AutoMirrored.Outlined.Sort, contentDescription = "Sort")
            }
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { onExpandedChange(false) }) {
            SortOrder.entries.forEach { sort ->
                DropdownMenuItem(
                    text = {
                        Text(
                            sort.label,
                            color = if (sort == current) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurface,
                        )
                    },
                    onClick = { onPick(sort); onExpandedChange(false) },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterMenu(
    current: FilterType,
    onPick: (FilterType) -> Unit,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
) {
    Box {
        TooltipBox(
            positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
            tooltip = { PlainTooltip { Text("Filter") } },
            state = rememberTooltipState(),
        ) {
            IconButton(onClick = { onExpandedChange(true) }) {
                Icon(
                    Icons.Outlined.FilterList,
                    contentDescription = "Filter",
                    tint = if (current != FilterType.ALL) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurface,
                )
            }
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { onExpandedChange(false) }) {
            FilterType.entries.forEach { filter ->
                DropdownMenuItem(
                    text = {
                        Text(
                            filter.label,
                            color = if (filter == current) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurface,
                        )
                    },
                    onClick = { onPick(filter); onExpandedChange(false) },
                )
            }
        }
    }
}
