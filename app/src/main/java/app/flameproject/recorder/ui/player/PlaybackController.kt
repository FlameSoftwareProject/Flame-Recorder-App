package app.flameproject.recorder.ui.player

import android.content.Context
import android.media.MediaPlayer
import app.flameproject.recorder.data.local.RecordingItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class PlaybackState(
    val itemId: Long? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L
)

/**
 * Single MediaPlayer instance shared by list rows and the detail sheet.
 */
class PlaybackController(private val appContext: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var player: MediaPlayer? = null
    private var ticker: Job? = null
    private var currentItem: RecordingItem? = null

    private val _state = MutableStateFlow(PlaybackState())
    val state: StateFlow<PlaybackState> = _state.asStateFlow()

    fun toggle(item: RecordingItem) {
        val activePlayer = player
        if (currentItem?.mediaId == item.mediaId && activePlayer != null) {
            if (activePlayer.isPlaying) {
                activePlayer.pause()
                stopTicker()
                _state.value = _state.value.copy(isPlaying = false)
            } else {
                activePlayer.start()
                startTicker()
                _state.value = _state.value.copy(isPlaying = true)
            }
            return
        }
        stopInternal(resetState = true)
        currentItem = item.copy()
        val created = MediaPlayer()
        player = created
        runCatching {
            created.setDataSource(appContext, item.uri)
            created.setOnCompletionListener {
                stopTicker()
                _state.value = PlaybackState(itemId = item.mediaId, isPlaying = false, positionMs = 0L, durationMs = created.duration.toLong().coerceAtLeast(0L))
            }
            created.setOnErrorListener { _, _, _ ->
                stopTicker()
                _state.value = PlaybackState(itemId = item.mediaId, isPlaying = false, positionMs = 0L, durationMs = item.durationMs)
                true
            }
            created.prepare()
            created.start()
            _state.value = PlaybackState(
                itemId = item.mediaId,
                isPlaying = true,
                positionMs = 0L,
                durationMs = created.duration.toLong().coerceAtLeast(0L).takeIf { it > 0L } ?: item.durationMs
            )
            startTicker()
        }.onFailure {
            stopInternal(resetState = true)
        }
    }

    fun seekTo(positionMs: Long) {
        val activePlayer = player ?: return
        val target = positionMs.coerceIn(0L, _state.value.durationMs.coerceAtLeast(0L))
        runCatching { activePlayer.seekTo(target.toInt()) }
        _state.value = _state.value.copy(positionMs = target)
    }

    fun stop() {
        stopInternal(resetState = true)
    }

    fun release() {
        stop()
        scope.cancel()
    }

    private fun startTicker() {
        ticker?.cancel()
        ticker = scope.launch {
            while (isActive) {
                val activePlayer = player
                if (activePlayer != null) {
                    val position = runCatching { activePlayer.currentPosition.toLong() }.getOrDefault(0L)
                    _state.value = _state.value.copy(positionMs = position.coerceAtLeast(0L))
                }
                delay(250L)
            }
        }
    }

    private fun stopTicker() {
        ticker?.cancel()
        ticker = null
    }

    private fun stopInternal(resetState: Boolean) {
        stopTicker()
        runCatching { player?.stop() }
        runCatching { player?.release() }
        player = null
        currentItem = null
        if (resetState) {
            _state.value = PlaybackState()
        }
    }
}
