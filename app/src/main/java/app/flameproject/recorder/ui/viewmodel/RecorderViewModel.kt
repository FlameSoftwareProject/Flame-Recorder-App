package app.flameproject.recorder.ui.viewmodel

import android.Manifest
import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.flameproject.recorder.R
import app.flameproject.recorder.audio.RecorderStateHolder
import app.flameproject.recorder.audio.RecordingService
import app.flameproject.recorder.data.ai.AiRepository
import app.flameproject.recorder.data.ai.AudioTooLargeException
import app.flameproject.recorder.data.ai.AudioUploadPreparer
import app.flameproject.recorder.data.audio.RecordingRepository
import app.flameproject.recorder.data.local.AiProviderConfig
import app.flameproject.recorder.data.local.AiProviderType
import app.flameproject.recorder.data.local.AudioFormat
import app.flameproject.recorder.data.local.AudioSourceOption
import app.flameproject.recorder.data.local.QualityPreset
import app.flameproject.recorder.data.local.RecordingItem
import app.flameproject.recorder.data.local.SettingsRepository
import app.flameproject.recorder.data.local.UserPreferences
import app.flameproject.recorder.ui.player.PlaybackController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface AiAnalysisUiState {
    data object Loading : AiAnalysisUiState
    data object MissingKey : AiAnalysisUiState
    data object TooLarge : AiAnalysisUiState
    data class Failed(val message: String) : AiAnalysisUiState
}

sealed interface AiTestUiState {
    data object Idle : AiTestUiState
    data object Testing : AiTestUiState
    data class Success(val latencyMs: Long) : AiTestUiState
    data class Failed(val message: String) : AiTestUiState
}

sealed interface RecorderUiEvent {
    data class Saved(val mediaId: Long, val title: String, val mp3Fallback: Boolean) : RecorderUiEvent
    data class RecordingFailed(val message: String) : RecorderUiEvent
    data class SimpleMessage(val stringRes: Int) : RecorderUiEvent
}

/**
 * Coordinates settings, the recording library, playback, and AI analysis.
 */
class RecorderViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val settingsRepository = SettingsRepository(appContext)
    private val recordingRepository = RecordingRepository(appContext)
    private val aiRepository = AiRepository()
    private val uploadPreparer = AudioUploadPreparer(appContext)

    val player = PlaybackController(appContext)

    val preferences: StateFlow<UserPreferences> = settingsRepository.preferences.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UserPreferences()
    )

    private val _recordings = MutableStateFlow<List<RecordingItem>>(emptyList())
    val recordings: StateFlow<List<RecordingItem>> = _recordings.asStateFlow()

    private val _folders = MutableStateFlow<List<String>>(emptyList())
    val folders: StateFlow<List<String>> = _folders.asStateFlow()

    private val _aiStates = MutableStateFlow<Map<Long, AiAnalysisUiState>>(emptyMap())
    val aiStates: StateFlow<Map<Long, AiAnalysisUiState>> = _aiStates.asStateFlow()

    private val _testState = MutableStateFlow<AiTestUiState>(AiTestUiState.Idle)
    val testState: StateFlow<AiTestUiState> = _testState.asStateFlow()

    private val _event = MutableStateFlow<RecorderUiEvent?>(null)
    val event: StateFlow<RecorderUiEvent?> = _event.asStateFlow()

    private val _permissionRequired = MutableStateFlow(false)
    val permissionRequired: StateFlow<Boolean> = _permissionRequired.asStateFlow()

    val sessionState: StateFlow<RecorderStateHolder.SessionState> = RecorderStateHolder.sessionState
    val elapsedMs: StateFlow<Long> = RecorderStateHolder.elapsedMs
    val livePeaks: StateFlow<List<Float>> = RecorderStateHolder.livePeaks

    init {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { recordingRepository.purgeExpiredTrash() }
            refreshLibraryInternal()
        }
        viewModelScope.launch {
            sessionState.collect { state ->
                when (state) {
                    is RecorderStateHolder.SessionState.Finished -> {
                        refreshLibrary()
                        _event.value = RecorderUiEvent.Saved(state.mediaId, state.title, state.mp3Fallback)
                    }
                    is RecorderStateHolder.SessionState.Failed -> {
                        _event.value = RecorderUiEvent.RecordingFailed(state.message)
                    }
                    else -> Unit
                }
            }
        }
    }

    override fun onCleared() {
        player.release()
        super.onCleared()
    }

    fun consumeEvent() {
        _event.value = null
        RecorderStateHolder.consumeFinished()
        RecorderStateHolder.consumeFailed()
    }

    fun consumePermissionRequired() {
        _permissionRequired.value = false
    }

    fun refreshLibrary() {
        viewModelScope.launch(Dispatchers.IO) {
            refreshLibraryInternal()
        }
    }

    private suspend fun refreshLibraryInternal() {
        val items = recordingRepository.loadAll()
        val folderList = recordingRepository.listFolders()
        withContext(Dispatchers.Main) {
            _recordings.value = items
            _folders.value = folderList
        }
    }

    fun hasRecordPermission(): Boolean =
        ContextCompat.checkSelfPermission(appContext, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    fun startRecording(format: AudioFormat, quality: QualityPreset, source: AudioSourceOption) {
        if (!hasRecordPermission()) {
            _permissionRequired.value = true
            return
        }
        val intent = RecordingService.startIntent(appContext, format, quality, source)
        ContextCompat.startForegroundService(appContext, intent)
    }

    fun pauseRecording() {
        appContext.startService(RecordingService.actionIntent(appContext, RecordingService.ACTION_PAUSE))
    }

    fun resumeRecording() {
        appContext.startService(RecordingService.actionIntent(appContext, RecordingService.ACTION_RESUME))
    }

    fun stopRecording() {
        appContext.startService(RecordingService.actionIntent(appContext, RecordingService.ACTION_STOP))
    }

    fun renameRecording(item: RecordingItem, newTitle: String) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { recordingRepository.rename(item, newTitle) }
            refreshLibraryInternal()
            _event.value = RecorderUiEvent.SimpleMessage(R.string.renamed_message)
        }
    }

    fun moveToTrash(item: RecordingItem) {
        viewModelScope.launch(Dispatchers.IO) {
            if (player.state.value.itemId == item.mediaId) player.stop()
            runCatching { recordingRepository.moveToTrash(item) }
            refreshLibraryInternal()
            _event.value = RecorderUiEvent.SimpleMessage(R.string.deleted_message)
        }
    }

    fun restoreRecording(item: RecordingItem) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { recordingRepository.restore(item) }
            refreshLibraryInternal()
            _event.value = RecorderUiEvent.SimpleMessage(R.string.restored_message)
        }
    }

    fun deletePermanently(item: RecordingItem) {
        viewModelScope.launch(Dispatchers.IO) {
            if (player.state.value.itemId == item.mediaId) player.stop()
            runCatching { recordingRepository.deletePermanently(item) }
            refreshLibraryInternal()
            _event.value = RecorderUiEvent.SimpleMessage(R.string.permanent_deleted_message)
        }
    }

    fun emptyTrash(items: List<RecordingItem>) {
        viewModelScope.launch(Dispatchers.IO) {
            if (items.any { player.state.value.itemId == it.mediaId }) player.stop()
            runCatching { recordingRepository.emptyTrash(items) }
            refreshLibraryInternal()
            _event.value = RecorderUiEvent.SimpleMessage(R.string.permanent_deleted_message)
        }
    }

    fun createFolder(name: String) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { recordingRepository.createFolder(name) }
            refreshLibraryInternal()
        }
    }

    fun deleteFolder(name: String) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { recordingRepository.deleteFolder(name) }
            refreshLibraryInternal()
            _event.value = RecorderUiEvent.SimpleMessage(R.string.folder_deleted_message)
        }
    }

    fun renameFolder(oldName: String, newName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { recordingRepository.renameFolder(oldName, newName) }
            refreshLibraryInternal()
            _event.value = RecorderUiEvent.SimpleMessage(R.string.folder_renamed_message)
        }
    }

    fun moveRecordings(items: List<RecordingItem>, folderName: String?) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                items.forEach { item -> recordingRepository.moveToFolder(item, folderName) }
            }
            refreshLibraryInternal()
            _event.value = RecorderUiEvent.SimpleMessage(
                if (folderName == null) R.string.moved_to_unfiled_message else R.string.folder_moved_message
            )
        }
    }

    fun reorderRecording(item: RecordingItem, folderName: String?, orderedIds: List<Long>) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { recordingRepository.moveAndReorder(item, folderName, orderedIds) }
            refreshLibraryInternal()
            val sourceFolder = item.folderName?.takeIf { it.isNotBlank() }
            val sameGroup = (sourceFolder == null && folderName == null) ||
                (sourceFolder != null && folderName != null && sourceFolder.equals(folderName, ignoreCase = true))
            _event.value = RecorderUiEvent.SimpleMessage(
                when {
                    sameGroup -> R.string.order_updated_message
                    folderName == null -> R.string.moved_to_unfiled_message
                    else -> R.string.folder_moved_message
                }
            )
        }
    }

    fun deleteRecordings(items: List<RecordingItem>) {
        viewModelScope.launch(Dispatchers.IO) {
            if (items.any { player.state.value.itemId == it.mediaId }) player.stop()
            runCatching {
                items.forEach { item -> recordingRepository.moveToTrash(item) }
            }
            refreshLibraryInternal()
            _event.value = RecorderUiEvent.SimpleMessage(R.string.deleted_message)
        }
    }

    fun shareRecordings(items: List<RecordingItem>) {
        if (items.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val zipFile = runCatching { recordingRepository.createBatchZip(items) }.getOrNull() ?: return@launch
            val zipUri = FileProvider.getUriForFile(
                appContext,
                appContext.packageName + ".fileprovider",
                zipFile
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/zip"
                putExtra(Intent.EXTRA_STREAM, zipUri)
                putExtra(Intent.EXTRA_SUBJECT, zipFile.name)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, appContext.getString(R.string.share_title)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            appContext.startActivity(chooser)
        }
    }

    fun shareRecording(item: RecordingItem) {
        val intent = Intent.createChooser(recordingRepository.shareIntent(item), appContext.getString(R.string.share_title)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        appContext.startActivity(intent)
    }

    fun analyzeRecording(item: RecordingItem, replyLanguageName: String) {
        val prefs = preferences.value
        val provider = prefs.activeAiProvider
        val config = prefs.aiConfig(provider)
        if (config.apiKey.isBlank()) {
            _aiStates.value = _aiStates.value + (item.mediaId to AiAnalysisUiState.MissingKey)
            return
        }
        _aiStates.value = _aiStates.value + (item.mediaId to AiAnalysisUiState.Loading)
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val payload = uploadPreparer.prepare(item, provider)
                val result = aiRepository.analyzeAudio(provider, config, payload, replyLanguageName)
                val modelName = config.model.ifBlank { aiRepository.getDefaultModel(provider) }
                recordingRepository.saveAiResult(
                    mediaId = item.mediaId,
                    provider = provider,
                    model = modelName,
                    transcript = result.transcript,
                    summary = result.summary,
                    analyzedAtMillis = System.currentTimeMillis()
                )
                refreshLibraryInternal()
                _aiStates.value = _aiStates.value - item.mediaId
                _event.value = RecorderUiEvent.SimpleMessage(R.string.ai_analysis_done_message)
            } catch (e: AudioTooLargeException) {
                _aiStates.value = _aiStates.value + (item.mediaId to AiAnalysisUiState.TooLarge)
                _event.value = RecorderUiEvent.SimpleMessage(R.string.ai_analysis_failed_message)
            } catch (e: Exception) {
                val message = e.message?.takeIf { it.isNotBlank() } ?: "analysis_failed"
                _aiStates.value = _aiStates.value + (item.mediaId to AiAnalysisUiState.Failed(message))
                _event.value = RecorderUiEvent.SimpleMessage(R.string.ai_analysis_failed_message)
            }
        }
    }

    fun testConnection(provider: AiProviderType, config: AiProviderConfig) {
        _testState.value = AiTestUiState.Testing
        viewModelScope.launch(Dispatchers.IO) {
            val result = aiRepository.testConnection(provider, config)
            _testState.value = if (result.success) {
                AiTestUiState.Success(result.latencyMs)
            } else {
                AiTestUiState.Failed(result.errorMessage ?: "connection_failed")
            }
        }
    }

    fun resetTestState() {
        _testState.value = AiTestUiState.Idle
    }

    fun setDarkMode(value: app.flameproject.recorder.data.local.DarkModePreference) {
        viewModelScope.launch { settingsRepository.setDarkMode(value) }
    }

    fun setPureBlack(value: Boolean) {
        viewModelScope.launch { settingsRepository.setPureBlack(value) }
    }

    fun setPaletteSeed(value: app.flameproject.recorder.data.local.PaletteSeed) {
        viewModelScope.launch { settingsRepository.setPaletteSeed(value) }
    }

    fun setPaletteStyle(value: app.flameproject.recorder.data.local.PaletteStyle) {
        viewModelScope.launch { settingsRepository.setPaletteStyle(value) }
    }

    fun setCustomColorHex(value: String) {
        viewModelScope.launch { settingsRepository.setCustomColorHex(value) }
    }

    fun setLanguage(value: app.flameproject.recorder.data.local.AppLanguage) {
        viewModelScope.launch { settingsRepository.setLanguage(value) }
    }

    fun setDefaultFormat(value: AudioFormat) {
        viewModelScope.launch { settingsRepository.setDefaultFormat(value) }
    }

    fun setDefaultQuality(value: QualityPreset) {
        viewModelScope.launch { settingsRepository.setDefaultQuality(value) }
    }

    fun setDefaultSource(value: AudioSourceOption) {
        viewModelScope.launch { settingsRepository.setDefaultSource(value) }
    }

    fun setCustomStorage(uriString: String?) {
        viewModelScope.launch {
            settingsRepository.setCustomTreeUri(uriString)
            refreshLibraryInternal()
        }
    }

    fun setActiveAiProvider(value: AiProviderType) {
        viewModelScope.launch { settingsRepository.setActiveAiProvider(value) }
    }

    fun updateAiConfig(provider: AiProviderType, config: AiProviderConfig) {
        viewModelScope.launch { settingsRepository.updateAiConfig(provider, config) }
    }
}
