package com.gal.ui.components

import android.graphics.Bitmap
import android.util.Size as ThumbnailSize
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.core.animateFloatAsState
import com.gal.ui.theme.Motion
import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.State
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.withTimeoutOrNull
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import com.gal.ui.navigation.LocalFloatingNavBarPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gal.util.daysUntilExpiry
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.unit.Dp
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalDensity
import coil3.compose.AsyncImage
import com.gal.model.DateGroup
import com.gal.model.Media
import com.gal.model.MediaType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun MediaGrid(
    media: List<Media>,
    columns: Int = 3,
    selectedIds: Set<Long> = emptySet(),
    showVideoDuration: Boolean = true,
    hapticFeedback: Boolean = true,
    onMediaClick: (Media) -> Unit,
    onMediaLongClick: (Media) -> Unit,
    modifier: Modifier = Modifier,
    /** Long-press a thumbnail, then slide over others to add them to the selection. */
    onMediaDragSelect: ((Long) -> Unit)? = null,
) {
    val haptic = LocalHapticFeedback.current
    val gridState = rememberLazyGridState()
    val currentDragSelect = rememberUpdatedState(onMediaDragSelect)
    // Leave room at the bottom for the floating nav pill on tab screens; zero elsewhere.
    val bottomInset = LocalFloatingNavBarPadding.current
    LazyVerticalGrid(
        state = gridState,
        columns = GridCells.Fixed(columns),
        contentPadding = PaddingValues(bottom = bottomInset),
        modifier = modifier.dragToSelect(gridState, currentDragSelect),
    ) {
        items(media, key = { it.id }) { item ->
            MediaCell(
                media = item,
                isSelected = item.id in selectedIds,
                showVideoDuration = showVideoDuration,
                onClick = { onMediaClick(item) },
                onLongClick = {
                    if (hapticFeedback) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onMediaLongClick(item)
                },
            )
        }
    }
}

/** Grouped variant: renders a sticky section header above each group's row. */
@Composable
fun MediaSectionedGrid(
    sections: List<DateGroup>,
    columns: Int,
    selectedIds: Set<Long>,
    showVideoDuration: Boolean = true,
    hapticFeedback: Boolean = true,
    onMediaClick: (Media) -> Unit,
    onMediaLongClick: (Media) -> Unit,
    modifier: Modifier = Modifier,
    /** When set, a two-finger pinch changes the column count (pinch out = bigger thumbnails). */
    onColumnsChange: ((Int) -> Unit)? = null,
    /** Long-press a thumbnail, then slide over others to add them to the selection. */
    onMediaDragSelect: ((Long) -> Unit)? = null,
    /** When set, tapping a date header reports that day's items (select / deselect the day). */
    onSectionClick: ((List<Media>) -> Unit)? = null,
    /** Local epoch-millis of a day to scroll to (nearest section wins); null = no request. */
    jumpToMillis: Long? = null,
    onJumpHandled: () -> Unit = {},
    /** Which date the sections were grouped by; must match what built [sections]. */
    sectionDate: (Media) -> java.util.Date = { it.dateAdded },
) {
    val haptic = LocalHapticFeedback.current
    val currentColumns = rememberUpdatedState(columns)
    val currentOnChange = rememberUpdatedState(onColumnsChange)
    val gridState = rememberLazyGridState()
    val currentDragSelect = rememberUpdatedState(onMediaDragSelect)

    // "Go to date": scroll to the section whose day is closest to the requested one. Closest
    // (rather than first-on-or-before) keeps this correct for both newest- and oldest-first sort.
    LaunchedEffect(jumpToMillis) {
        val target = jumpToMillis ?: return@LaunchedEffect
        var index = 0
        var bestIndex = 0
        var bestDiff = Long.MAX_VALUE
        sections.forEach { section ->
            val day = section.items.firstOrNull()?.let(sectionDate)?.time
            if (day != null) {
                val diff = kotlin.math.abs(day - target)
                if (diff < bestDiff) { bestDiff = diff; bestIndex = index }
            }
            index += 1 + section.items.size // header + cells
        }
        gridState.scrollToItem(bestIndex)
        onJumpHandled()
    }
    val bottomInset = LocalFloatingNavBarPadding.current
    Box(modifier = modifier) {
    LazyVerticalGrid(
        state = gridState,
        columns = GridCells.Fixed(columns),
        contentPadding = PaddingValues(bottom = bottomInset),
        modifier = Modifier
            .fillMaxSize()
            .pinchToChangeColumns(currentColumns, currentOnChange)
            .dragToSelect(gridState, currentDragSelect),
    ) {
        sections.forEach { section ->
            item(span = { GridItemSpan(maxLineSpan) }, key = "h_${section.label}") {
                val allSelected = section.items.isNotEmpty() &&
                    section.items.all { it.id in selectedIds }
                Text(
                    section.label + if (allSelected) "  ✓" else "",
                    style = MaterialTheme.typography.titleSmall,
                    color = if (allSelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (onSectionClick != null)
                                Modifier.clickable { onSectionClick(section.items) }
                            else Modifier
                        )
                        .padding(start = 8.dp, top = 14.dp, bottom = 6.dp, end = 8.dp),
                )
            }
            items(section.items, key = { it.id }) { item ->
                MediaCell(
                    media = item,
                    isSelected = item.id in selectedIds,
                    showVideoDuration = showVideoDuration,
                    onClick = { onMediaClick(item) },
                    onLongClick = {
                        if (hapticFeedback) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onMediaLongClick(item)
                    },
                )
            }
        }
    }
    FastScrollThumb(gridState, sections, bottomInset)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MediaCell(
    media: Media,
    isSelected: Boolean,
    showVideoDuration: Boolean = true,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val videoThumbnail: Bitmap? by produceState<Bitmap?>(null, media.id) {
        if (media.type == MediaType.VIDEO) {
            value = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.loadThumbnail(
                        media.uri,
                        ThumbnailSize(512, 512),
                        null,
                    )
                }.getOrNull()
            }
        }
    }

    val shape = MaterialTheme.shapes.small

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed || isSelected) 0.93f else 1f,
        animationSpec = Motion.fastSpatial(),
        label = "cellScale",
    )

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .padding(1.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(shape)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick,
            )
    ) {
        AsyncImage(
            model = if (media.type == MediaType.VIDEO) videoThumbnail else media.uri,
            contentDescription = media.displayName,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        // Video indicator - semi-transparent background for better visibility on any image
        if (media.type == MediaType.VIDEO) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp)
                    .background(Color.Black.copy(alpha = 0.4f), CircleShape)
                    .padding(2.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayCircle,
                    contentDescription = "Video",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
            }
            if (showVideoDuration && media.duration != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                        .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = formatDuration(media.duration),
                        color = Color.White,
                        fontSize = 10.sp,
                        lineHeight = 12.sp,
                    )
                }
            }
        }

        // Trash: days left before the system deletes the item for good.
        if (media.isTrashed) {
            daysUntilExpiry(media.expiresAt)?.let { days ->
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .background(
                            if (days <= 2) Color(0xCCB3261E) else Color.Black.copy(alpha = 0.55f),
                            RoundedCornerShape(4.dp),
                        )
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                ) {
                    Text(text = "${days}d", color = Color.White, fontSize = 10.sp, lineHeight = 12.sp)
                }
            }
        }

        // Selection overlay (keep last so it renders on top)
        AnimatedVisibility(
            visible = isSelected,
            enter = fadeIn(Motion.fastEffects()) +
                scaleIn(initialScale = 0.85f, animationSpec = Motion.fastSpatial()),
            exit = fadeOut(Motion.fastEffects()) +
                scaleOut(targetScale = 0.85f, animationSpec = Motion.fastSpatial()),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                )
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = "Selected",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(24.dp)
                        .background(MaterialTheme.colorScheme.surface, CircleShape),
                )
            }
        }
    }
}

private fun formatDuration(ms: Long): String {
    val s = ms / 1000; val m = s / 60; val h = m / 60
    return if (h > 0) "%d:%02d:%02d".format(h, m % 60, s % 60)
    else "%d:%02d".format(m, s % 60)
}


/**
 * Observes two-finger pinches without consuming events, so normal scrolling and taps are
 * untouched. Pinch out (zoom > 1) shows fewer, larger columns; pinch in shows more.
 * One column step per gesture keeps it predictable.
 */
private fun Modifier.pinchToChangeColumns(
    columns: androidx.compose.runtime.State<Int>,
    onChange: androidx.compose.runtime.State<((Int) -> Unit)?>,
): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        var scale = 1f
        var fired = false
        do {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            if (!fired && event.changes.size >= 2) {
                scale *= event.calculateZoom()
                val step = when {
                    scale > 1.25f -> -1
                    scale < 0.8f -> 1
                    else -> 0
                }
                if (step != 0) {
                    val next = (columns.value + step).coerceIn(MIN_COLUMNS, MAX_COLUMNS)
                    if (next != columns.value) onChange.value?.invoke(next)
                    fired = true
                }
            }
        } while (event.changes.any { it.pressed })
    }
}

private const val MIN_COLUMNS = 2
private const val MAX_COLUMNS = 6


/**
 * Drag-to-select. After a long press (without moving), sliding over other thumbnails reports
 * each newly touched media id once. The long-pressed item itself is selected by the cell's own
 * long-click, so it is deliberately not reported here (avoids a double toggle). Dragging near
 * the top/bottom edge auto-scrolls. Runs on the Initial pass so the grid does not scroll
 * while selecting; plain taps and normal scrolling are never consumed.
 */
private fun Modifier.dragToSelect(
    state: LazyGridState,
    onDragSelect: State<((Long) -> Unit)?>,
): Modifier = pointerInput(state) {
    awaitEachGesture {
        if (onDragSelect.value == null) return@awaitEachGesture
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        val slop = viewConfiguration.touchSlop

        val stillHeld = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
            while (true) {
                val e = awaitPointerEvent(PointerEventPass.Initial)
                val c = e.changes.firstOrNull { it.id == down.id } ?: return@withTimeoutOrNull Unit
                if (!c.pressed || e.changes.size > 1 ||
                    (c.position - down.position).getDistance() > slop
                ) return@withTimeoutOrNull Unit
            }
        }
        // null = timeout elapsed with the finger still down and not moved = long press.
        if (stillHeld != null) return@awaitEachGesture

        fun idAt(x: Float, y: Float): Long? = state.layoutInfo.visibleItemsInfo.firstOrNull {
            x >= it.offset.x && x < it.offset.x + it.size.width &&
                y >= it.offset.y && y < it.offset.y + it.size.height
        }?.key as? Long

        val edge = 72.dp.toPx()
        var last: Long? = idAt(down.position.x, down.position.y)
        do {
            val e = awaitPointerEvent(PointerEventPass.Initial)
            val c = e.changes.firstOrNull { it.id == down.id } ?: break
            val id = idAt(c.position.x, c.position.y)
            if (id != null && id != last) {
                last = id
                onDragSelect.value?.invoke(id)
            }
            when {
                c.position.y < edge -> state.dispatchRawDelta(-24f)
                c.position.y > size.height - edge -> state.dispatchRawDelta(24f)
            }
            if (c.positionChanged()) c.consume()
        } while (e.changes.any { it.pressed })
    }
}


/**
 * Fast-scroll thumb with a date bubble. Appears while the list is scrolling (or being dragged)
 * and is only composed then, so it never blocks taps on the right-hand column when idle.
 * Skipped for short lists where it would add nothing.
 */
@Composable
private fun BoxScope.FastScrollThumb(
    state: LazyGridState,
    sections: List<DateGroup>,
    bottomInset: Dp,
) {
    val total = state.layoutInfo.totalItemsCount
    if (total < 60) return

    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    var trackPx by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    val thumbHeight = 48.dp
    val thumbPx = with(LocalDensity.current) { thumbHeight.roundToPx() }
    val bottomPx = with(LocalDensity.current) { bottomInset.roundToPx() }

    val active = dragging || state.isScrollInProgress
    val alpha by animateFloatAsState(if (active) 1f else 0f, label = "fastScrollAlpha")

    Box(
        modifier = Modifier
            .align(Alignment.CenterEnd)
            .fillMaxHeight()
            .width(1.dp)
            .onSizeChanged { trackPx = it.height },
    )
    if (alpha <= 0.01f && !dragging) return

    val travel = (trackPx - bottomPx - thumbPx).coerceAtLeast(1)
    val scrollFraction = (state.firstVisibleItemIndex.toFloat() / (total - 1)).coerceIn(0f, 1f)
    val fraction = if (dragging) dragFraction else scrollFraction
    val index = (fraction * (total - 1)).roundToInt()

    // Date label for the bubble: the section that contains [index].
    var label = ""
    var cursor = 0
    for (section in sections) {
        label = section.label
        cursor += 1 + section.items.size
        if (index < cursor) break
    }

    Box(
        modifier = Modifier
            .align(Alignment.TopEnd)
            .offset { IntOffset(0, (fraction * travel).roundToInt()) }
            .alpha(alpha),
    ) {
        if (dragging) {
            Text(
                text = label,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = (-112).dp)
                    .width(104.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
            )
        }
        Box(
            modifier = Modifier
                .width(28.dp)
                .height(thumbHeight)
                .pointerInput(total, travel) {
                    detectVerticalDragGestures(
                        onDragStart = { dragFraction = scrollFraction; dragging = true },
                        onDragEnd = { dragging = false },
                        onDragCancel = { dragging = false },
                    ) { change, dy ->
                        change.consume()
                        dragFraction = (dragFraction + dy / travel).coerceIn(0f, 1f)
                        val target = (dragFraction * (total - 1)).roundToInt()
                        scope.launch { state.scrollToItem(target) }
                    }
                },
            contentAlignment = Alignment.CenterEnd,
        ) {
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .height(thumbHeight)
                    .background(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.75f),
                        RoundedCornerShape(3.dp),
                    ),
            )
        }
    }
}
