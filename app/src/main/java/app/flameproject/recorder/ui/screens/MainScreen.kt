package app.flameproject.recorder.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.flameproject.recorder.R
import app.flameproject.recorder.audio.RecorderStateHolder
import app.flameproject.recorder.ui.locale.aiReplyLanguageName
import app.flameproject.recorder.ui.motion.AppMotion
import app.flameproject.recorder.ui.motion.bounceClickable
import app.flameproject.recorder.ui.screens.library.LibraryScreen
import app.flameproject.recorder.ui.screens.record.RecordScreen
import app.flameproject.recorder.ui.screens.settings.SettingsScreen
import app.flameproject.recorder.ui.theme.RecorderThemeAccess
import app.flameproject.recorder.ui.theme.animatedUniformShape
import app.flameproject.recorder.ui.viewmodel.RecorderUiEvent
import app.flameproject.recorder.ui.viewmodel.RecorderViewModel
import kotlinx.coroutines.launch

/**
 * Top-level shell with pager navigation, permission flow, and snackbar events.
 */
@Composable
fun MainScreen(
    viewModel: RecorderViewModel,
    micGranted: Boolean,
    permissionDeniedEvents: Int,
    onPermissionRequest: () -> Unit,
    onChooseStorageFolder: () -> Unit,
    onResetStorage: () -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { 3 })
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val permissionDeniedText by rememberUpdatedState(stringResource(R.string.permission_denied))
    val recordingFailedText by rememberUpdatedState(stringResource(R.string.error_recording_failed))
    val copiedText by rememberUpdatedState(stringResource(R.string.ai_copied))
    val simpleTexts = mapOf(
        R.string.renamed_message to stringResource(R.string.renamed_message),
        R.string.deleted_message to stringResource(R.string.deleted_message),
        R.string.restored_message to stringResource(R.string.restored_message),
        R.string.permanent_deleted_message to stringResource(R.string.permanent_deleted_message),
        R.string.folder_moved_message to stringResource(R.string.folder_moved_message),
        R.string.folder_deleted_message to stringResource(R.string.folder_deleted_message),
        R.string.folder_renamed_message to stringResource(R.string.folder_renamed_message),
        R.string.moved_to_unfiled_message to stringResource(R.string.moved_to_unfiled_message),
        R.string.order_updated_message to stringResource(R.string.order_updated_message),
        R.string.ai_analysis_done_message to stringResource(R.string.ai_analysis_done_message),
        R.string.ai_analysis_failed_message to stringResource(R.string.ai_analysis_failed_message)
    )
    val updatedSimpleTexts by rememberUpdatedState(simpleTexts)

    val preferences by viewModel.preferences.collectAsState()
    val recordings by viewModel.recordings.collectAsState()
    val folders by viewModel.folders.collectAsState()
    val sessionState by viewModel.sessionState.collectAsState()
    val elapsedMs by viewModel.elapsedMs.collectAsState()
    val livePeaks by viewModel.livePeaks.collectAsState()
    val playbackState by viewModel.player.state.collectAsState()
    val aiStates by viewModel.aiStates.collectAsState()
    val testState by viewModel.testState.collectAsState()
    val permissionRequired by viewModel.permissionRequired.collectAsState()

    LaunchedEffect(permissionRequired) {
        if (permissionRequired) {
            viewModel.consumePermissionRequired()
            if (!micGranted) {
                onPermissionRequest()
            }
        }
    }

    LaunchedEffect(permissionDeniedEvents) {
        if (permissionDeniedEvents > 0) {
            snackbarHostState.showSnackbar(permissionDeniedText)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.event.collect { event ->
            when (event) {
                is RecorderUiEvent.Saved -> {
                    pagerState.animateScrollToPage(1)
                    viewModel.consumeEvent()
                }
                is RecorderUiEvent.RecordingFailed -> {
                    snackbarHostState.showSnackbar(recordingFailedText)
                    viewModel.consumeEvent()
                }
                is RecorderUiEvent.SimpleMessage -> {
                    updatedSimpleTexts[event.stringRes]?.let { snackbarHostState.showSnackbar(it) }
                    viewModel.consumeEvent()
                }
                null -> Unit
            }
        }
    }

    val isWideScreen = LocalConfiguration.current.screenWidthDp >= 600
    val savedItems = recordings.filter { !it.isTrashed }
    val binItems = recordings.filter { it.isTrashed }

    Scaffold(
        containerColor = RecorderThemeAccess.colors.bgBase,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (!isWideScreen) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(androidx.compose.foundation.shape.RoundedCornerShape(percent = 50))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .padding(6.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppNavigationBarItem(
                            icon = Icons.Filled.Mic,
                            outlinedIcon = Icons.Outlined.Mic,
                            label = stringResource(R.string.nav_record),
                            selected = pagerState.currentPage == 0,
                            onClick = { scope.launch { pagerState.animateScrollToPage(0) } },
                            modifier = Modifier.weight(1f)
                        )
                        AppNavigationBarItem(
                            icon = Icons.Filled.LibraryMusic,
                            outlinedIcon = Icons.Outlined.LibraryMusic,
                            label = stringResource(R.string.nav_library),
                            selected = pagerState.currentPage == 1,
                            onClick = { scope.launch { pagerState.animateScrollToPage(1) } },
                            modifier = Modifier.weight(1f)
                        )
                        AppNavigationBarItem(
                            icon = Icons.Filled.Settings,
                            outlinedIcon = Icons.Outlined.Settings,
                            label = stringResource(R.string.nav_settings),
                            selected = pagerState.currentPage == 2,
                            onClick = { scope.launch { pagerState.animateScrollToPage(2) } },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
        ) {
            if (isWideScreen) {
                NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                    Spacer(modifier = Modifier.height(12.dp))
                    NavigationRailItem(
                        selected = pagerState.currentPage == 0,
                        onClick = { scope.launch { pagerState.animateScrollToPage(0) } },
                        icon = {
                            Icon(
                                if (pagerState.currentPage == 0) Icons.Filled.Mic else Icons.Outlined.Mic,
                                contentDescription = null
                            )
                        },
                        label = { Text(stringResource(R.string.nav_record)) }
                    )
                    NavigationRailItem(
                        selected = pagerState.currentPage == 1,
                        onClick = { scope.launch { pagerState.animateScrollToPage(1) } },
                        icon = {
                            Icon(
                                if (pagerState.currentPage == 1) Icons.Filled.LibraryMusic else Icons.Outlined.LibraryMusic,
                                contentDescription = null
                            )
                        },
                        label = { Text(stringResource(R.string.nav_library)) }
                    )
                    NavigationRailItem(
                        selected = pagerState.currentPage == 2,
                        onClick = { scope.launch { pagerState.animateScrollToPage(2) } },
                        icon = {
                            Icon(
                                if (pagerState.currentPage == 2) Icons.Filled.Settings else Icons.Outlined.Settings,
                                contentDescription = null
                            )
                        },
                        label = { Text(stringResource(R.string.nav_settings)) }
                    )
                }
            }
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) { tab ->
                when (tab) {
                    0 -> RecordScreen(
                        preferences = preferences,
                        sessionState = sessionState,
                        elapsedMs = elapsedMs,
                        livePeaks = livePeaks,
                        micGranted = micGranted,
                        onPermissionRequest = onPermissionRequest,
                        onStart = { format, quality, source -> viewModel.startRecording(format, quality, source) },
                        onPause = { viewModel.pauseRecording() },
                        onResume = { viewModel.resumeRecording() },
                        onStop = { viewModel.stopRecording() },
                        onDismissError = { RecorderStateHolder.consumeFailed() }
                    )
                    1 -> LibraryScreen(
                        recordings = recordings,
                        preferences = preferences,
                        playbackState = playbackState,
                        aiStates = aiStates,
                        testState = testState,
                        onProviderChanged = { viewModel.setActiveAiProvider(it) },
                        onAiConfigChanged = { provider, config -> viewModel.updateAiConfig(provider, config) },
                        onTestConnection = { provider, config -> viewModel.testConnection(provider, config) },
                        onResetTestState = { viewModel.resetTestState() },
                        folders = folders,
                        onCreateFolder = { name -> viewModel.createFolder(name) },
                        onDeleteFolder = { name -> viewModel.deleteFolder(name) },
                        onRenameFolder = { oldName, newName -> viewModel.renameFolder(oldName, newName) },
                        onMoveRecordings = { items, folder -> viewModel.moveRecordings(items, folder) },
                        onReorderRecording = { item, folder, orderedIds -> viewModel.reorderRecording(item, folder, orderedIds) },
                        onDeleteRecordings = { items -> viewModel.deleteRecordings(items) },
                        onShareRecordings = { items -> viewModel.shareRecordings(items) },
                        onPlayToggle = { item -> viewModel.player.toggle(item) },
                        onSeek = { position -> viewModel.player.seekTo(position) },
                        onRename = { item, title -> viewModel.renameRecording(item, title) },
                        onShare = { item -> viewModel.shareRecording(item) },
                        onMoveToTrash = { item -> viewModel.moveToTrash(item) },
                        onRestore = { item -> viewModel.restoreRecording(item) },
                        onDeletePermanently = { item -> viewModel.deletePermanently(item) },
                        onEmptyTrash = { items -> viewModel.emptyTrash(items) },
                        onAnalyze = { item ->
                            viewModel.analyzeRecording(item, preferences.language.aiReplyLanguageName())
                        },
                        onOpenSettings = { scope.launch { pagerState.animateScrollToPage(2) } },
                        onShowMessageRes = {
                            scope.launch { snackbarHostState.showSnackbar(copiedText) }
                        }
                    )
                    else -> SettingsScreen(
                        preferences = preferences,
                        recordingsCount = savedItems.size,
                        recordingsSizeBytes = savedItems.sumOf { it.sizeBytes },
                        binCount = binItems.size,
                        testState = testState,
                        onDarkModeChanged = { viewModel.setDarkMode(it) },
                        onPureBlackChanged = { viewModel.setPureBlack(it) },
                        onPaletteSeedChanged = { viewModel.setPaletteSeed(it) },
                        onPaletteStyleChanged = { viewModel.setPaletteStyle(it) },
                        onCustomColorHexChanged = { viewModel.setCustomColorHex(it) },
                        onLanguageChanged = { viewModel.setLanguage(it) },
                        onDefaultFormatChanged = { viewModel.setDefaultFormat(it) },
                        onDefaultSourceChanged = { viewModel.setDefaultSource(it) },
                        onProviderChanged = { viewModel.setActiveAiProvider(it) },
                        onAiConfigChanged = { provider, config -> viewModel.updateAiConfig(provider, config) },
                        onTestConnection = { provider, config -> viewModel.testConnection(provider, config) },
                        onResetTestState = { viewModel.resetTestState() },
                        onChooseStorageFolder = onChooseStorageFolder,
                        onResetStorage = onResetStorage
                    )
                }
            }
        }
    }
}

@Composable
private fun AppNavigationBarItem(
    icon: ImageVector,
    outlinedIcon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val indicatorColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        animationSpec = AppMotion.spatialSpec(),
        label = "NavIndicator"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.08f else 1f,
        animationSpec = AppMotion.spatialSpec(),
        label = "NavIconScale"
    )
    val filledAlpha by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = AppMotion.fastSpec(),
        label = "NavIconFilled"
    )
    val indicatorShape = animatedUniformShape(if (selected) 24.dp else 12.dp, label = "NavIndicatorMorph")
    Row(
        modifier = modifier
            .clip(indicatorShape)
            .background(indicatorColor)
            .bounceClickable(minScale = 0.96f, onClick = onClick)
            .semantics(mergeDescendants = true) {
                contentDescription = label
                this.selected = selected
            }
            .padding(horizontal = 12.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(22.dp).scale(iconScale)) {
            Icon(
                imageVector = outlinedIcon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp).alpha(1f - filledAlpha)
            )
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(22.dp).alpha(filledAlpha)
            )
        }
        AnimatedVisibility(
            visible = selected,
            enter = fadeIn() + expandHorizontally(),
            exit = fadeOut() + shrinkHorizontally()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = label,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 1
                )
            }
        }
    }
}
