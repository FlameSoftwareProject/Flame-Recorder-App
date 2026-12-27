package app.flameproject.recorder.ui.screens.library

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.flameproject.recorder.R
import app.flameproject.recorder.audio.formatDurationShort
import app.flameproject.recorder.data.ai.AiProviderDefaults
import app.flameproject.recorder.data.local.AiProviderConfig
import app.flameproject.recorder.data.audio.RecordingRepository
import app.flameproject.recorder.data.local.AiProviderType
import app.flameproject.recorder.data.local.RecordingItem
import app.flameproject.recorder.data.local.UserPreferences
import app.flameproject.recorder.ui.formatDateTime
import app.flameproject.recorder.ui.motion.AppMotion
import app.flameproject.recorder.ui.formatSizeBytes
import app.flameproject.recorder.ui.components.StaggeredEnter
import app.flameproject.recorder.ui.components.providerDisplayName
import app.flameproject.recorder.ui.components.WaveformView
import app.flameproject.recorder.ui.player.PlaybackState
import app.flameproject.recorder.ui.screens.record.qualityLabel
import app.flameproject.recorder.ui.theme.AppShapes
import app.flameproject.recorder.ui.theme.RecorderThemeAccess
import app.flameproject.recorder.ui.viewmodel.AiAnalysisUiState
import app.flameproject.recorder.ui.viewmodel.AiTestUiState
import java.util.Locale
import kotlin.math.ceil
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    recordings: List<RecordingItem>,
    preferences: UserPreferences,
    playbackState: PlaybackState,
    aiStates: Map<Long, AiAnalysisUiState>,
    testState: AiTestUiState,
    folders: List<String>,
    onCreateFolder: (String) -> Unit,
    onDeleteFolder: (String) -> Unit,
    onRenameFolder: (String, String) -> Unit,
    onMoveRecordings: (List<RecordingItem>, String?) -> Unit,
    onReorderRecording: (RecordingItem, String?, List<Long>) -> Unit,
    onDeleteRecordings: (List<RecordingItem>) -> Unit,
    onShareRecordings: (List<RecordingItem>) -> Unit,
    onProviderChanged: (AiProviderType) -> Unit,
    onAiConfigChanged: (AiProviderType, AiProviderConfig) -> Unit,
    onTestConnection: (AiProviderType, AiProviderConfig) -> Unit,
    onResetTestState: () -> Unit,
    onPlayToggle: (RecordingItem) -> Unit,
    onSeek: (Long) -> Unit,
    onRename: (RecordingItem, String) -> Unit,
    onShare: (RecordingItem) -> Unit,
    onMoveToTrash: (RecordingItem) -> Unit,
    onRestore: (RecordingItem) -> Unit,
    onDeletePermanently: (RecordingItem) -> Unit,
    onEmptyTrash: (List<RecordingItem>) -> Unit,
    onAnalyze: (RecordingItem) -> Unit,
    onOpenSettings: () -> Unit,
    onShowMessageRes: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var binTab by remember { mutableStateOf(false) }
    var selectedId by remember { mutableStateOf<Long?>(null) }
    var aiSheetId by remember { mutableStateOf<Long?>(null) }
    var renameTarget by remember { mutableStateOf<RecordingItem?>(null) }
    var deleteTarget by remember { mutableStateOf<RecordingItem?>(null) }
    var permanentTarget by remember { mutableStateOf<RecordingItem?>(null) }
    var aiConfirmTarget by remember { mutableStateOf<RecordingItem?>(null) }
    var emptyBinConfirm by remember { mutableStateOf(false) }
    var folderFilter by remember { mutableStateOf<String?>(null) }
    var expandedId by remember { mutableStateOf<Long?>(null) }
    var sortAscending by remember { mutableStateOf(true) }
    var grabOffset by remember { mutableStateOf(Offset.Zero) }
    var expandedFolders by remember { mutableStateOf<Set<String>>(emptySet()) }
    val hapticView = androidx.compose.ui.platform.LocalView.current
    var batchMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var createFolderOpen by remember { mutableStateOf(false) }
    var manageFoldersOpen by remember { mutableStateOf(false) }
    var folderDeleteTarget by remember { mutableStateOf<String?>(null) }
    var folderRenameTarget by remember { mutableStateOf<String?>(null) }
    var movePickerItems by remember { mutableStateOf<List<RecordingItem>?>(null) }
    var batchDeleteConfirm by remember { mutableStateOf(false) }
    var dragItem by remember { mutableStateOf<RecordingItem?>(null) }
    var dragPos by remember { mutableStateOf(Offset.Zero) }
    var rootOrigin by remember { mutableStateOf(Offset.Zero) }
    var dropTarget by remember { mutableStateOf<Pair<Boolean, String?>?>(null) }
    var dragExpandedBackup by remember { mutableStateOf<Set<String>?>(null) }
    var dragCardHeightPx by remember { mutableStateOf(0f) }
    var placeholderKey by remember { mutableStateOf<String?>(null) }
    var placeholderIndex by remember { mutableStateOf(-1) }
    val dragSpacingPx = with(androidx.compose.ui.platform.LocalDensity.current) { 12.dp.toPx() }
    val itemRects = remember { mutableStateMapOf<Long, Rect>() }
    val itemCoords = remember { mutableStateMapOf<Long, androidx.compose.ui.layout.LayoutCoordinates>() }
    val chipRects = remember { mutableStateMapOf<String, Rect>() }

    fun updateDropTarget() {
        val direct = chipRects.entries
            .firstOrNull { entry -> entry.key != "__all__" && entry.value.contains(dragPos) }
            ?.let { entry -> true to entry.key.takeIf { it.isNotBlank() } }
        val onItem = itemRects.entries
            .firstOrNull { entry -> entry.value.contains(dragPos) }
            ?.let { entry -> recordings.firstOrNull { it.mediaId == entry.key } }
        val folderItemsBottom = recordings
            .filter { !it.folderName.isNullOrBlank() }
            .mapNotNull { itemRects[it.mediaId]?.bottom }
            .maxOrNull()
        val lastBottom = maxOf(
            chipRects.values.maxOfOrNull { it.bottom } ?: 0f,
            folderItemsBottom ?: 0f
        ).takeIf { it > 0f }
        val desiredTarget = direct ?: onItem?.let { item ->
            true to item.folderName?.takeIf { it.isNotBlank() }
        } ?: if (
            dragItem != null && lastBottom != null && dragPos.y > lastBottom
        ) {
            true to null
        } else {
            null
        }
        val previousTarget = dropTarget
        dropTarget = if (desiredTarget?.first == true || previousTarget == null) {
            desiredTarget
        } else if (previousTarget.second != null) {
            val folder = previousTarget.second
            val margin = dragSpacingPx * 2
            val inHeader = chipRects[folder]?.let { rect ->
                Rect(rect.left - margin, rect.top - margin, rect.right + margin, rect.bottom + margin).contains(dragPos)
            } == true
            val inItems = recordings.any { item ->
                item.folderName.equals(folder, ignoreCase = true) &&
                    itemRects[item.mediaId]?.let { rect ->
                        Rect(rect.left - margin, rect.top - margin, rect.right + margin, rect.bottom + margin).contains(dragPos)
                    } == true
            }
            if (inHeader || inItems) previousTarget else desiredTarget
        } else if (lastBottom != null && dragPos.y > lastBottom - dragSpacingPx * 2) {
            previousTarget
        } else {
            desiredTarget
        }
        if (dragItem != null) {
            if (dragExpandedBackup == null) {
                dragExpandedBackup = expandedFolders
            }
            val targetFolder = dropTarget?.second
            if (targetFolder != null && targetFolder !in expandedFolders) {
                expandedFolders = expandedFolders + targetFolder
            }
        }
    }

    fun adjustedCenterY(item: RecordingItem, visibleIndex: Int, targetKey: String?): Float? {
        val rect = itemRects[item.mediaId] ?: return null
        val displacement = if (placeholderKey != null && placeholderKey == targetKey) {
            dragCardHeightPx + dragSpacingPx
        } else {
            0f
        }
        return rect.center.y - if (visibleIndex >= placeholderIndex) displacement else 0f
    }

    fun dragInsertionIndex(items: List<RecordingItem>, targetKey: String?): Int {
        val visibleItems = items.filter { it.mediaId != dragItem?.mediaId }
        for ((index, item) in visibleItems.withIndex()) {
            val centerY = adjustedCenterY(item, index, targetKey) ?: continue
            if (dragPos.y < centerY) return index
        }
        return visibleItems.size
    }


    fun finishDrag() {
        val dragged = dragItem
        val target = dropTarget
        val moved = dragged != null && target?.first == true
        if (moved) {
            val draggedItem = dragged
            val targetFolder = target?.second
            val allTarget = recordings.filter { item ->
                !item.isTrashed && if (targetFolder == null) {
                    item.folderName.isNullOrBlank()
                } else {
                    item.folderName.equals(targetFolder, ignoreCase = true)
                }
            }
            val withoutDragged = orderedForDisplay(allTarget).filter { it.mediaId != draggedItem.mediaId }
            val targetKey = targetFolder ?: "__unfiled__"
            val insertIndex = dragInsertionIndex(allTarget, targetKey).coerceIn(0, withoutDragged.size)
            val orderedIds = withoutDragged.map { it.mediaId }.toMutableList().apply {
                add(insertIndex, draggedItem.mediaId)
            }
            onReorderRecording(draggedItem, targetFolder, orderedIds)
            hapticView.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
        }
        val sourceFolder = dragged?.folderName?.takeIf { it.isNotBlank() }
        val targetFolder = target?.second
        expandedFolders = when {
            !moved -> dragExpandedBackup ?: expandedFolders
            targetFolder != null -> {
                val base = dragExpandedBackup ?: expandedFolders
                val withoutSource = if (sourceFolder != null &&
                    !targetFolder.equals(sourceFolder, ignoreCase = true)
                ) {
                    base.filterNot { it.equals(sourceFolder, ignoreCase = true) }.toSet()
                } else {
                    base
                }
                withoutSource + targetFolder
            }
            sourceFolder != null -> {
                (dragExpandedBackup ?: expandedFolders)
                    .filterNot { it.equals(sourceFolder, ignoreCase = true) }
                    .toSet()
            }
            else -> dragExpandedBackup ?: expandedFolders
        }
        dragExpandedBackup = null
        dragItem = null
        dropTarget = null
    }

    fun cancelDrag() {
        dragExpandedBackup?.let { expandedFolders = it }
        dragExpandedBackup = null
        dragItem = null
        dropTarget = null
    }

    val savedItems = recordings.filter { !it.isTrashed }
    val binItems = recordings.filter { it.isTrashed }
    val folderFilteredSaved = when (folderFilter) {
        null -> savedItems
        "" -> savedItems.filter { it.folderName.isNullOrBlank() }
        else -> savedItems.filter { it.folderName.equals(folderFilter, ignoreCase = true) }
    }
    val visibleItems = if (binTab) binItems else folderFilteredSaved
    val unfiledItems = orderedForDisplay(savedItems.filter { it.folderName.isNullOrBlank() })
    val activePlaceholderKey = when {
        dragItem == null || dropTarget?.first != true -> null
        dropTarget?.second != null -> dropTarget?.second
        else -> "__unfiled__"
    }
    val placeholderHysteresisPx = with(androidx.compose.ui.platform.LocalDensity.current) { 16.dp.toPx() }
    LaunchedEffect(activePlaceholderKey) {
        val key = activePlaceholderKey
        if (key == null) {
            placeholderKey = null
            placeholderIndex = -1
            return@LaunchedEffect
        }
        var lastAppliedAt = 0L
        while (true) {
            val targetItems = if (key == "__unfiled__") {
                unfiledItems
            } else {
                orderedForDisplay(savedItems.filter { it.folderName.equals(key, ignoreCase = true) })
            }
            val visibleItems = targetItems.filter { it.mediaId != dragItem?.mediaId }
            val candidate = dragInsertionIndex(targetItems, key)
            val now = System.currentTimeMillis()
            val shouldApply = when {
                placeholderKey != key -> true
                candidate == placeholderIndex -> false
                now - lastAppliedAt < 60L -> false
                candidate > placeholderIndex -> {
                    val boundaryIndex = candidate - 1
                    val boundary = visibleItems.getOrNull(boundaryIndex)
                    val center = boundary?.let { adjustedCenterY(it, boundaryIndex, key) }
                    center == null || dragPos.y > center + placeholderHysteresisPx
                }
                else -> {
                    val boundary = visibleItems.getOrNull(candidate)
                    val center = boundary?.let { adjustedCenterY(it, candidate, key) }
                    center == null || dragPos.y < center - placeholderHysteresisPx
                }
            }
            if (shouldApply) {
                placeholderKey = key
                placeholderIndex = candidate
                lastAppliedAt = now
            }
            delay(30L)
        }
    }
    val selectedItemsList = recordings.filter { it.mediaId in selectedIds }
    val selectedItem = recordings.firstOrNull { it.mediaId == selectedId }
    val aiSheetItem = recordings.firstOrNull { it.mediaId == aiSheetId }

        val recordingCard: @Composable (RecordingItem, Boolean) -> Unit = { item, reportPosition ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { coordinates ->
                        if (reportPosition) {
                            val rect = coordinates.boundsInRoot()
                            if (rect.width > 0) {
                                itemRects[item.mediaId] = rect
                                itemCoords[item.mediaId] = coordinates
                            }
                        }
                    }
                    .pointerInput(item.mediaId, batchMode, reportPosition) {
                        if (reportPosition && !batchMode && !item.isTrashed) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = { startPosition ->
                                    hapticView.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
                                    grabOffset = startPosition
                                    dragItem = item
                                    val rect = itemRects[item.mediaId]
                                    dragCardHeightPx = if (rect != null && rect.height > 0) rect.height else 0f
                                    dragPos = itemCoords[item.mediaId]?.localToRoot(startPosition)
                                        ?: ((rect?.topLeft ?: Offset.Zero) + startPosition)
                                    updateDropTarget()
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    dragPos = itemCoords[item.mediaId]?.localToRoot(change.position)
                                        ?: ((itemRects[item.mediaId]?.topLeft ?: Offset.Zero) + change.position)
                                    updateDropTarget()
                                },
                                onDragEnd = { finishDrag() },
                                onDragCancel = { cancelDrag() }
                            )
                        }
                    }
            ) {
            if (reportPosition && dragItem?.mediaId == item.mediaId) {
                Box(modifier = Modifier.fillMaxWidth().height(0.dp))
            } else {
            RecordingCard(
                item = item,
                isPlayingThis = playbackState.itemId == item.mediaId && playbackState.isPlaying,
                expanded = expandedId == item.mediaId && !batchMode,
                onToggleExpand = {
                    expandedId = if (expandedId == item.mediaId) null else item.mediaId
                },
                onOpenDetail = { selectedId = item.mediaId },
                batchMode = batchMode,
                selected = item.mediaId in selectedIds,
                onToggleSelect = {
                    selectedIds = if (item.mediaId in selectedIds) {
                        selectedIds - item.mediaId
                    } else {
                        selectedIds + item.mediaId
                    }
                },
                onPlayToggle = { onPlayToggle(item) },
                onOpen = {
                    if (batchMode) {
                        selectedIds = if (item.mediaId in selectedIds) {
                            selectedIds - item.mediaId
                        } else {
                            selectedIds + item.mediaId
                        }
                    } else {
                        expandedId = if (expandedId == item.mediaId) null else item.mediaId
                    }
                },
                onOpenAi = { aiSheetId = item.mediaId },
                onMoveRequest = { movePickerItems = listOf(item) },
                onRename = { renameTarget = item },
                onShare = { onShare(item) },
                onDelete = { deleteTarget = item },
                onRestore = { onRestore(item) },
                onDeletePermanently = { permanentTarget = item },
                onPositioned = { rect ->
                    if (reportPosition && rect.width > 0) itemRects[item.mediaId] = rect
                }
            )
            }
        }
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { coordinates -> rootOrigin = coordinates.boundsInRoot().topLeft }
    ) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.nav_library),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { sortAscending = !sortAscending }) {
                Icon(Icons.Filled.SwapVert, contentDescription = stringResource(R.string.sort_folders))
            }
            IconButton(onClick = { createFolderOpen = true }) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.folder_create))
            }
            if (folders.isNotEmpty()) {
                IconButton(onClick = { manageFoldersOpen = true }) {
                    Icon(Icons.Filled.Folder, contentDescription = stringResource(R.string.folder_manage))
                }
            }
            if (batchMode) {
                TextButton(onClick = {
                    batchMode = false
                    selectedIds = emptySet()
                }) {
                    Text(stringResource(R.string.batch_exit))
                }
            } else {
                TextButton(onClick = { batchMode = true }) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.batch_manage))
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(AppShapes.Pill)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            LibraryTabButton(
                text = stringResource(R.string.library_saved_tab, savedItems.size),
                selected = !binTab,
                modifier = Modifier.weight(1f),
                onClick = { binTab = false }
            )
            LibraryTabButton(
                text = stringResource(R.string.library_bin_tab, binItems.size),
                selected = binTab,
                modifier = Modifier.weight(1f),
                onClick = { binTab = true }
            )
        }
        if (batchMode) {
            Surface(
                shape = AppShapes.Pill,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.batch_selected_count, selectedIds.size),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 12.dp)
                    )
                    IconButton(
                        onClick = { movePickerItems = selectedItemsList },
                        enabled = selectedIds.isNotEmpty()
                    ) {
                        Icon(Icons.Filled.Folder, contentDescription = stringResource(R.string.folder_move_to), tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                    IconButton(
                        onClick = { onShareRecordings(selectedItemsList) },
                        enabled = selectedIds.isNotEmpty()
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = stringResource(R.string.action_share), tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier
                            .size(44.dp)
                            .alpha(if (selectedIds.isNotEmpty()) 1f else 0.38f)
                    ) {
                        IconButton(
                            onClick = { batchDeleteConfirm = true },
                            enabled = selectedIds.isNotEmpty()
                        ) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = stringResource(R.string.action_delete), tint = MaterialTheme.colorScheme.onError)
                        }
                    }
                }
            }
        }
        if (binTab && binItems.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.bin_count, binItems.size),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(onClick = { emptyBinConfirm = true }) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.action_empty_bin))
                }
            }
        }
        AnimatedContent(
            targetState = binTab,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            transitionSpec = {
                if (targetState) {
                    (slideInHorizontally(AppMotion.spatialSpec()) { it / 3 } + fadeIn(AppMotion.fastSpec())) togetherWith
                        (slideOutHorizontally(AppMotion.spatialSpec()) { -it / 3 } + fadeOut(AppMotion.fastSpec()))
                } else {
                    (slideInHorizontally(AppMotion.spatialSpec()) { -it / 3 } + fadeIn(AppMotion.fastSpec())) togetherWith
                        (slideOutHorizontally(AppMotion.spatialSpec()) { it / 3 } + fadeOut(AppMotion.fastSpec()))
                }
            },
            label = "LibraryTabSwitch"
        ) { bin ->
            if (bin) {
                if (binItems.isEmpty()) {
                    EmptyLibraryState(isBin = true)
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 20.dp)
                    ) {
                        itemsIndexed(binItems, key = { _, item -> item.mediaId }) { index, item ->
                            StaggeredEnter(index = index.coerceAtMost(6), modifier = Modifier.animateItem()) {
                                recordingCard(item, true)
                            }
                        }
                    }
                }
            } else {
                if (savedItems.isEmpty()) {
                    EmptyLibraryState(isBin = false)
                } else {
                    val sortedFolders = if (sortAscending) {
                        folders.sortedBy { it.lowercase() }
                    } else {
                        folders.sortedByDescending { it.lowercase() }
                    }
                    val unfiledPlaceholderHeight = with(androidx.compose.ui.platform.LocalDensity.current) {
                        if (dragCardHeightPx > 0) dragCardHeightPx.toDp() else 86.dp
                    }
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 20.dp)
                    ) {
                        sortedFolders.forEach { folderName ->
                            item(key = "folder-$folderName") {
                                Column {
                                    FolderHeaderRow(
                                        label = folderName,
                                        count = savedItems.count { it.folderName.equals(folderName, ignoreCase = true) },
                                        expanded = folderName in expandedFolders,
                                        dropActive = dropTarget?.first == true && dropTarget?.second.equals(folderName, ignoreCase = true),
                                        onToggle = {
                                            expandedFolders = if (folderName in expandedFolders) {
                                                expandedFolders - folderName
                                            } else {
                                                expandedFolders + folderName
                                            }
                                        },
                                        onBounds = { rect -> chipRects[folderName] = rect }
                                    )
                                    AnimatedVisibility(
                                        visible = folderName in expandedFolders,
                                        enter = expandVertically(AppMotion.spatialSpec()) + fadeIn(AppMotion.fastSpec()),
                                        exit = shrinkVertically(AppMotion.spatialSpec()) + fadeOut(AppMotion.fastSpec())
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(start = 20.dp, top = 12.dp),
                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            val folderItems = orderedForDisplay(
                                                savedItems.filter {
                                                    it.folderName.equals(folderName, ignoreCase = true)
                                                }
                                            )
                                            val showPlaceholder = dragItem != null &&
                                                placeholderKey.equals(folderName, ignoreCase = true)
                                            val folderPlaceholderIndex = if (showPlaceholder) {
                                                placeholderIndex
                                            } else {
                                                -1
                                            }
                                            val placeholderHeight = with(androidx.compose.ui.platform.LocalDensity.current) {
                                                if (dragCardHeightPx > 0) dragCardHeightPx.toDp() else 86.dp
                                            }
                                            var displayIndex = 0
                                            folderItems.forEach { item ->
                                                if (item.mediaId != dragItem?.mediaId) {
                                                    if (showPlaceholder && displayIndex == folderPlaceholderIndex) {
                                                        DragPlaceholder(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            height = placeholderHeight
                                                        )
                                                    }
                                                    displayIndex++
                                                }
                                                Box(modifier = Modifier.fillMaxWidth()) {
                                                    recordingCard(item, true)
                                                }
                                            }
                                            if (showPlaceholder && displayIndex == folderPlaceholderIndex) {
                                                DragPlaceholder(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    height = placeholderHeight
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        val showUnfiledPlaceholder = dragItem != null &&
                            placeholderKey == "__unfiled__"
                        val unfiledPlaceholderIndex = if (showUnfiledPlaceholder) {
                            placeholderIndex
                        } else {
                            -1
                        }
                        var unfiledDisplayIndex = 0
                        unfiledItems.forEach { item ->
                            if (item.mediaId != dragItem?.mediaId) {
                                if (showUnfiledPlaceholder && unfiledDisplayIndex == unfiledPlaceholderIndex) {
                                    item(key = "__drag_placeholder__") {
                                        Box(modifier = Modifier.animateItem()) {
                                            DragPlaceholder(
                                                modifier = Modifier.fillMaxWidth(),
                                                height = unfiledPlaceholderHeight
                                            )
                                        }
                                    }
                                }
                                unfiledDisplayIndex++
                            }
                            item(key = item.mediaId) {
                                Box(modifier = Modifier.animateItem()) {
                                    recordingCard(item, true)
                                }
                            }
                        }
                        if (showUnfiledPlaceholder && unfiledDisplayIndex == unfiledPlaceholderIndex) {
                            item(key = "__drag_placeholder__") {
                                Box(modifier = Modifier.animateItem()) {
                                    DragPlaceholder(
                                        modifier = Modifier.fillMaxWidth(),
                                        height = unfiledPlaceholderHeight
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }


    if (selectedItem != null) {
        RecordingDetailSheet(
            item = selectedItem,
            playbackState = playbackState,
            onPlayToggle = { onPlayToggle(selectedItem) },
            onSeek = onSeek,
            onRename = { renameTarget = selectedItem },
            onShare = { onShare(selectedItem) },
            onDelete = { deleteTarget = selectedItem },
            onRestore = { onRestore(selectedItem) },
            onDeletePermanently = { permanentTarget = selectedItem },
            onOpenAi = {
                selectedId = null
                aiSheetId = selectedItem.mediaId
            },
            onDismiss = { selectedId = null }
        )
    }

    if (aiSheetItem != null) {
        AiAnalysisSheet(
            item = aiSheetItem,
            preferences = preferences,
            testState = testState,
            aiState = aiStates[aiSheetItem.mediaId],
            onProviderChanged = onProviderChanged,
            onAiConfigChanged = onAiConfigChanged,
            onTestConnection = onTestConnection,
            onResetTestState = onResetTestState,
            onAnalyzeRequest = { aiConfirmTarget = aiSheetItem },
            onOpenSettings = {
                aiSheetId = null
                onOpenSettings()
            },
            onShowMessageRes = onShowMessageRes,
            onDismiss = { aiSheetId = null }
        )
    }

    renameTarget?.let { target ->
        RenameDialog(
            item = target,
            onDismiss = { renameTarget = null },
            onConfirm = { newTitle ->
                onRename(target, newTitle)
                renameTarget = null
            }
        )
    }

    deleteTarget?.let { target ->
        ConfirmDialog(
            title = stringResource(R.string.dialog_delete_title, target.title),
            body = stringResource(R.string.dialog_delete_body),
            confirmText = stringResource(R.string.action_delete),
            onDismiss = { deleteTarget = null },
            onConfirm = {
                onMoveToTrash(target)
                deleteTarget = null
                if (selectedId == target.mediaId) selectedId = null
            }
        )
    }

    permanentTarget?.let { target ->
        ConfirmDialog(
            title = stringResource(R.string.dialog_delete_permanent_title, target.title),
            body = stringResource(R.string.dialog_delete_permanent_body),
            confirmText = stringResource(R.string.action_delete_permanently),
            onDismiss = { permanentTarget = null },
            onConfirm = {
                onDeletePermanently(target)
                permanentTarget = null
                if (selectedId == target.mediaId) selectedId = null
            }
        )
    }

    if (emptyBinConfirm) {
        ConfirmDialog(
            title = stringResource(R.string.dialog_empty_bin_title),
            body = stringResource(R.string.dialog_empty_bin_body),
            confirmText = stringResource(R.string.action_empty_bin),
            onDismiss = { emptyBinConfirm = false },
            onConfirm = {
                onEmptyTrash(binItems)
                emptyBinConfirm = false
                selectedId = null
            }
        )
    }

    aiConfirmTarget?.let { target ->
        val provider = preferences.activeAiProvider
        val config = preferences.aiConfig(provider)
        val model = config.model.ifBlank { AiProviderDefaults.model(provider) }
        ConfirmDialog(
            title = stringResource(R.string.dialog_ai_confirm_title),
            body = stringResource(R.string.dialog_ai_confirm_body, providerDisplayName(provider), model),
            confirmText = stringResource(R.string.ai_analyze),
            onDismiss = { aiConfirmTarget = null },
            onConfirm = {
                onAnalyze(target)
                aiConfirmTarget = null
            }
        )
    }

    if (createFolderOpen) {
        CreateFolderDialog(
            folders = folders,
            onDismiss = { createFolderOpen = false },
            onConfirm = { name ->
                onCreateFolder(name)
                createFolderOpen = false
            }
        )
    }

    if (manageFoldersOpen) {
        ManageFoldersDialog(
            folders = folders,
            onDismiss = { manageFoldersOpen = false },
            onDeleteRequest = { name -> folderDeleteTarget = name },
            onRenameRequest = { name -> folderRenameTarget = name }
        )
    }

    folderRenameTarget?.let { oldName ->
        RenameFolderDialog(
            oldName = oldName,
            folders = folders,
            onDismiss = { folderRenameTarget = null },
            onConfirm = { newName ->
                onRenameFolder(oldName, newName)
                if (oldName in expandedFolders) {
                    expandedFolders = (expandedFolders - oldName) + newName
                }
                if (folderFilter.equals(oldName, ignoreCase = true)) {
                    folderFilter = newName
                }
                folderRenameTarget = null
            }
        )
    }

    folderDeleteTarget?.let { name ->
        ConfirmDialog(
            title = stringResource(R.string.folder_delete_title, name),
            body = stringResource(R.string.folder_delete_body),
            confirmText = stringResource(R.string.folder_delete),
            onDismiss = { folderDeleteTarget = null },
            onConfirm = {
                onDeleteFolder(name)
                if (folderFilter.equals(name, ignoreCase = true)) {
                    folderFilter = null
                }
                folderDeleteTarget = null
            }
        )
    }

    movePickerItems?.let { items ->
        FolderPickerDialog(
            folders = folders,
            currentFolder = items.firstOrNull()?.folderName,
            onDismiss = { movePickerItems = null },
            onPick = { folder ->
                onMoveRecordings(items, folder)
                movePickerItems = null
            }
        )
    }

    if (batchDeleteConfirm) {
        ConfirmDialog(
            title = stringResource(R.string.recordings_count, selectedItemsList.size),
            body = stringResource(R.string.dialog_delete_body),
            confirmText = stringResource(R.string.action_delete),
            onDismiss = { batchDeleteConfirm = false },
            onConfirm = {
                onDeleteRecordings(selectedItemsList)
                batchDeleteConfirm = false
                batchMode = false
                selectedIds = emptySet()
            }
        )
    }

    dragItem?.let { dragged ->
        val draggedRect = itemRects[dragged.mediaId]
        val ghostWidth = if (draggedRect != null && draggedRect.width > 0) {
            with(androidx.compose.ui.platform.LocalDensity.current) { draggedRect.width.toDp() }
        } else {
            240.dp
        }
        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        (dragPos.x - rootOrigin.x - grabOffset.x).toInt(),
                        (dragPos.y - rootOrigin.y - grabOffset.y).toInt()
                    )
                }
                .width(ghostWidth)
                .graphicsLayer {
                    scaleX = 1.03f
                    scaleY = 1.03f
                }
        ) {
            recordingCard(dragged, false)
        }
    }
    }
}


@Composable
private fun EmptyLibraryState(isBin: Boolean) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(
                imageVector = if (isBin) Icons.Filled.DeleteOutline else Icons.Filled.LibraryMusic,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.size(52.dp)
            )
            Text(
                text = stringResource(if (isBin) R.string.library_empty_bin_title else R.string.library_empty_saved_title),
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = stringResource(if (isBin) R.string.library_empty_bin_body else R.string.library_empty_saved_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 24.dp)
            )
        }
    }
}

@Composable
private fun LibraryTabButton(
    text: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = AppShapes.Pill,
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier.clip(AppShapes.Pill).clickable(onClick = onClick)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 11.dp),
            maxLines = 1
        )
    }
}

@Composable
private fun RecordingCard(
    item: RecordingItem,
    isPlayingThis: Boolean,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onOpenDetail: () -> Unit,
    batchMode: Boolean,
    selected: Boolean,
    onToggleSelect: () -> Unit,
    onPlayToggle: () -> Unit,
    onOpen: () -> Unit,
    onOpenAi: () -> Unit,
    onMoveRequest: () -> Unit,
    onRename: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    onRestore: () -> Unit,
    onDeletePermanently: () -> Unit,
    onPositioned: (Rect) -> Unit
) {
    val locale = LocalLocale.current.platformLocale
    var menuExpanded by remember { mutableStateOf(false) }
    Card(
        shape = AppShapes.Card,
        colors = CardDefaults.cardColors(containerColor = RecorderThemeAccess.colors.cardBg),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f), AppShapes.Card)
            .clip(AppShapes.Card)
            .onGloballyPositioned { coordinates -> onPositioned(coordinates.boundsInRoot()) }
            .clickable(onClick = onOpen)
    ) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (batchMode) {
                    Checkbox(checked = selected, onCheckedChange = { onToggleSelect() })
                }
                FilledIconButton(
                    onClick = {
                        onPlayToggle()
                        if (!batchMode) onToggleExpand()
                    },
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier.size(46.dp)
                ) {
                    Icon(
                        imageVector = if (isPlayingThis) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = stringResource(R.string.action_play),
                        modifier = Modifier.size(24.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (expanded) {
                    val qualityText = item.quality?.let { qualityLabel(it) } ?: item.format.name
                    Text(
                        text = "${formatDateTime(item.createdAtMillis, locale)} · ${formatDurationShort(item.durationMs)} · ${formatSizeBytes(item.sizeBytes)} · $qualityText",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    }
                    if (expanded && item.isTrashed && item.deletedAtMillis != null) {
                        val now = System.currentTimeMillis()
                        val remainingDays = ceil(((item.deletedAtMillis + RecordingRepository.TRASH_RETENTION_MS - now).coerceAtLeast(0L)).toDouble() / 86_400_000.0).toInt()
                        Text(
                            text = "${stringResource(R.string.deleted_on, formatDateTime(item.deletedAtMillis, locale))} · ${stringResource(R.string.days_remaining, remainingDays)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
                if (!batchMode && expanded) {
                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = null)
                    }
                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_details)) },
                            leadingIcon = { Icon(Icons.Filled.Info, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onOpenDetail()
                            }
                        )
                        if (!item.isTrashed) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.ai_title)) },
                                leadingIcon = { Icon(Icons.Outlined.AutoAwesome, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onOpenAi()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.folder_move_to), maxLines = 1) },
                                leadingIcon = { Icon(Icons.Filled.Folder, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onMoveRequest()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_rename), maxLines = 1) },
                                leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onRename()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_share), maxLines = 1) },
                                leadingIcon = { Icon(Icons.Filled.Share, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onShare()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_delete), maxLines = 1) },
                                leadingIcon = { Icon(Icons.Filled.DeleteOutline, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onDelete()
                                }
                            )
                        } else {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_restore), maxLines = 1) },
                                leadingIcon = { Icon(Icons.Filled.RestoreFromTrash, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onRestore()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_delete_permanently), maxLines = 1) },
                                leadingIcon = { Icon(Icons.Filled.DeleteOutline, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onDeletePermanently()
                                }
                            )
                        }
                    }
                }
                }
            }
            if (expanded) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(shape = AppShapes.Pill, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                    Text(
                        text = item.format.name,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
                if (item.mp3Fallback) {
                    Surface(shape = AppShapes.Pill, color = MaterialTheme.colorScheme.tertiaryContainer) {
                        Text(
                            text = stringResource(R.string.format_chip_mp3_fallback),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
                item.folderName?.let { folderName ->
                    Surface(shape = AppShapes.Pill, color = MaterialTheme.colorScheme.tertiaryContainer) {
                        Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Folder, contentDescription = null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.onTertiaryContainer)
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = folderName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                maxLines = 1
                            )
                        }
                    }
                }
                if (item.summary != null || item.transcript != null) {
                    Surface(shape = AppShapes.Pill, color = MaterialTheme.colorScheme.primaryContainer) {
                        Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.ai_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }
            WaveformView(
                peaks = item.peaks,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp),
                color = MaterialTheme.colorScheme.primary
            )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecordingDetailSheet(
    item: RecordingItem,
    playbackState: PlaybackState,
    onPlayToggle: () -> Unit,
    onSeek: (Long) -> Unit,
    onRename: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    onRestore: () -> Unit,
    onDeletePermanently: () -> Unit,
    onOpenAi: () -> Unit,
    onDismiss: () -> Unit
) {
    val locale = LocalLocale.current.platformLocale
    val isThisPlaying = playbackState.itemId == item.mediaId && playbackState.isPlaying
    val positionMs = if (playbackState.itemId == item.mediaId) playbackState.positionMs else 0L
    val durationMs = if (playbackState.itemId == item.mediaId && playbackState.durationMs > 0L) playbackState.durationMs else item.durationMs

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            WaveformView(
                peaks = item.peaks,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp),
                color = MaterialTheme.colorScheme.primary
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FilledIconButton(
                    onClick = onPlayToggle,
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier.size(56.dp)
                ) {
                    Icon(
                        imageVector = if (isThisPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = stringResource(R.string.action_play),
                        modifier = Modifier.size(28.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Slider(
                        value = positionMs.toFloat(),
                        onValueChange = { value -> onSeek(value.toLong()) },
                        valueRange = 0f..durationMs.toFloat().coerceAtLeast(1f),
                        enabled = durationMs > 0L
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(formatDurationShort(positionMs), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(formatDurationShort(durationMs), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                InfoRow(stringResource(R.string.label_created), formatDateTime(item.createdAtMillis, locale))
                InfoRow(stringResource(R.string.label_duration), formatDurationShort(item.durationMs))
                InfoRow(stringResource(R.string.label_size), formatSizeBytes(item.sizeBytes))
                InfoRow(stringResource(R.string.label_format), item.format.name)
                item.folderName?.let { folderName ->
                    InfoRow(stringResource(R.string.label_folder), folderName)
                }
                item.quality?.let { quality ->
                    InfoRow(stringResource(R.string.label_quality), qualityLabel(quality))
                }
                item.deletedAtMillis?.let { deleted ->
                    InfoRow(stringResource(R.string.label_deleted_at), formatDateTime(deleted, locale))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!item.isTrashed) {
                    OutlinedButton(onClick = onShare, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 8.dp)) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.action_share), maxLines = 1)
                    }
                    OutlinedButton(onClick = onRename, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 8.dp)) {
                        Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.action_rename), maxLines = 1)
                    }
                    Button(
                        onClick = onDelete,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                        )
                    ) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.action_delete), maxLines = 1)
                    }
                } else {
                    OutlinedButton(onClick = onRestore, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 8.dp)) {
                        Icon(Icons.Filled.RestoreFromTrash, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.action_restore), maxLines = 1)
                    }
                    Button(
                        onClick = onDeletePermanently,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                        )
                    ) {
                        Text(stringResource(R.string.action_delete_permanently), maxLines = 1)
                    }
                }
            }
            if (!item.isTrashed) {
                FilledTonalButton(
                    onClick = onOpenAi,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.ai_title))
                }
            }
            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun RenameDialog(
    item: RecordingItem,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var fieldValue by remember(item.mediaId) {
        mutableStateOf(
            androidx.compose.ui.text.input.TextFieldValue(
                text = item.title,
                selection = androidx.compose.ui.text.TextRange(0, item.title.length)
            )
        )
    }
    val focusRequester = remember { androidx.compose.ui.focus.FocusRequester() }
    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = AppShapes.Dialog,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Text(
                    text = stringResource(R.string.dialog_rename_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                androidx.compose.material3.TextField(
                    value = fieldValue,
                    onValueChange = { fieldValue = it },
                    label = { Text(stringResource(R.string.field_name)) },
                    singleLine = true,
                    shape = AppShapes.Pill,
                    colors = androidx.compose.material3.TextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                        unfocusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.action_cancel))
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { onConfirm(fieldValue.text) },
                        enabled = fieldValue.text.isNotBlank()
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.action_rename), maxLines = 1)
                    }
                }
            }
        }
    }
}

private fun orderedForDisplay(items: List<RecordingItem>): List<RecordingItem> =
    items.sortedWith(
        compareBy<RecordingItem> { if (it.sortOrder > 0L) 1 else 0 }
            .thenBy { it.sortOrder }
            .thenByDescending { it.createdAtMillis }
    )

@Composable
private fun DragPlaceholder(
    modifier: Modifier = Modifier,
    height: androidx.compose.ui.unit.Dp
) {
    val color = MaterialTheme.colorScheme.primary
    val strokeWidth = 2.dp
    Box(
        modifier = modifier
            .height(height)
            .drawBehind {
                val inset = strokeWidth.toPx() / 2f
                drawRoundRect(
                    color = color,
                    topLeft = Offset(inset, inset),
                    size = androidx.compose.ui.geometry.Size(
                        width = size.width - inset * 2,
                        height = size.height - inset * 2
                    ),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(24.dp.toPx(), 24.dp.toPx()),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(
                        width = strokeWidth.toPx(),
                        pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(
                            floatArrayOf(10.dp.toPx(), 8.dp.toPx())
                        )
                    )
                )
            }
    )
}

@Composable
private fun FolderHeaderRow(
    label: String,
    count: Int,
    expanded: Boolean,
    dropActive: Boolean,
    onToggle: () -> Unit,
    onBounds: (Rect) -> Unit
) {
    val rotation by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = AppMotion.fastSpec(),
        label = "FolderChevron"
    )
    val dropScale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (dropActive) 1.03f else 1f,
        animationSpec = AppMotion.spatialSpec(),
        label = "FolderDropScale"
    )
    Surface(
        shape = AppShapes.Card,
        color = if (dropActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = dropScale
                scaleY = dropScale
            }
            .onGloballyPositioned { coordinates ->
                val rect = coordinates.boundsInRoot()
                if (rect.width > 0) onBounds(rect)
            }
            .clickable(onClick = onToggle)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Filled.Folder,
                contentDescription = null,
                tint = if (dropActive) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = label,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = if (dropActive) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Surface(
                shape = AppShapes.Pill,
                color = if (dropActive) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainerHighest
            ) {
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (dropActive) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                )
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                Icons.Filled.KeyboardArrowDown,
                contentDescription = null,
                tint = if (dropActive) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .size(20.dp)
                    .graphicsLayer { rotationZ = rotation }
            )
        }
    }
}

private fun folderNameErrorRes(name: String, folders: List<String>): Int? {
    val trimmed = name.trim()
    val invalidChars = trimmed.any { it in "/\\:*?\"<>|" }
    if (trimmed.isBlank() || trimmed.length > 40 || invalidChars || trimmed.startsWith(".") || trimmed.endsWith(".")) {
        return R.string.folder_invalid_name
    }
    if (trimmed.equals("RecycleBin", ignoreCase = true)) {
        return R.string.folder_reserved
    }
    if (folders.any { it.equals(trimmed, ignoreCase = true) }) {
        return R.string.folder_exists
    }
    return null
}

@Composable
private fun CreateFolderDialog(
    folders: List<String>,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var errorRes by remember { mutableStateOf<Int?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = AppShapes.Dialog,
        title = { Text(stringResource(R.string.folder_create)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                androidx.compose.material3.OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        errorRes = null
                    },
                    label = { Text(stringResource(R.string.field_name)) },
                    singleLine = true,
                    shape = AppShapes.Card,
                    modifier = Modifier.fillMaxWidth()
                )
                errorRes?.let { resId ->
                    Text(
                        text = stringResource(resId),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val error = folderNameErrorRes(name, folders)
                    if (error != null) {
                        errorRes = error
                    } else {
                        onConfirm(name.trim())
                    }
                },
                enabled = name.isNotBlank()
            ) {
                Text(stringResource(R.string.folder_create))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Composable
private fun RenameFolderDialog(
    oldName: String,
    folders: List<String>,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var name by remember(oldName) { mutableStateOf(oldName) }
    var errorRes by remember { mutableStateOf<Int?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = AppShapes.Dialog,
        title = { Text(stringResource(R.string.action_rename)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                androidx.compose.material3.OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        errorRes = null
                    },
                    label = { Text(stringResource(R.string.field_name)) },
                    singleLine = true,
                    shape = AppShapes.Card,
                    modifier = Modifier.fillMaxWidth()
                )
                errorRes?.let { resId ->
                    Text(
                        text = stringResource(resId),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.equals(oldName, ignoreCase = true)) {
                        onDismiss()
                    } else {
                        val error = folderNameErrorRes(trimmed, folders)
                        if (error != null) {
                            errorRes = error
                        } else {
                            onConfirm(trimmed)
                        }
                    }
                },
                enabled = name.isNotBlank()
            ) {
                Text(stringResource(R.string.action_rename))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Composable
private fun ManageFoldersDialog(
    folders: List<String>,
    onDismiss: () -> Unit,
    onDeleteRequest: (String) -> Unit,
    onRenameRequest: (String) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = AppShapes.Dialog,
        title = { Text(stringResource(R.string.folder_manage)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                folders.forEach { folderName ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = folderName,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        IconButton(onClick = { onRenameRequest(folderName) }) {
                            Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.action_rename), tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = { onDeleteRequest(folderName) }) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = stringResource(R.string.folder_delete), tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_got_it))
            }
        }
    )
}

@Composable
private fun FolderPickerDialog(
    folders: List<String>,
    currentFolder: String?,
    onDismiss: () -> Unit,
    onPick: (String?) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = AppShapes.Dialog,
        title = { Text(stringResource(R.string.folder_move_to)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                FolderPickerRow(
                    label = stringResource(R.string.folder_unfiled),
                    selected = currentFolder.isNullOrBlank(),
                    icon = Icons.Filled.LibraryMusic,
                    onClick = { onPick(null) }
                )
                folders.forEach { folderName ->
                    FolderPickerRow(
                        label = folderName,
                        selected = currentFolder.equals(folderName, ignoreCase = true),
                        onClick = { onPick(folderName) }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Composable
private fun FolderPickerRow(
    label: String,
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector = Icons.Filled.Folder,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) MaterialTheme.colorScheme.primaryContainer else androidx.compose.ui.graphics.Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Text(
            text = label,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (selected) {
            Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun ConfirmDialog(
    title: String,
    body: String,
    confirmText: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = AppShapes.Dialog,
        title = { Text(title) },
        text = { Text(body) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(confirmText)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
