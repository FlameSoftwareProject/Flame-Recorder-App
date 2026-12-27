package app.flameproject.recorder.audio

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Shared recording session state between the foreground service and the interface.
 */
object RecorderStateHolder {

    sealed interface SessionState {
        data object Idle : SessionState
        data object Recording : SessionState
        data object Paused : SessionState
        data object Processing : SessionState
        data class Finished(
            val mediaId: Long,
            val title: String,
            val mp3Fallback: Boolean
        ) : SessionState
        data class Failed(val message: String) : SessionState
    }

    private val _sessionState = MutableStateFlow<SessionState>(SessionState.Idle)
    val sessionState: StateFlow<SessionState> = _sessionState.asStateFlow()

    private val _elapsedMs = MutableStateFlow(0L)
    val elapsedMs: StateFlow<Long> = _elapsedMs.asStateFlow()

    private val _livePeaks = MutableStateFlow<List<Float>>(emptyList())
    val livePeaks: StateFlow<List<Float>> = _livePeaks.asStateFlow()

    fun setState(state: SessionState) {
        _sessionState.value = state
    }

    fun setElapsed(ms: Long) {
        _elapsedMs.value = ms.coerceAtLeast(0L)
    }

    fun setLivePeaks(peaks: List<Float>) {
        _livePeaks.value = peaks
    }

    fun finish(mediaId: Long, title: String, mp3Fallback: Boolean) {
        _sessionState.value = SessionState.Finished(mediaId, title, mp3Fallback)
    }

    fun fail(message: String) {
        _sessionState.value = SessionState.Failed(message)
    }

    fun consumeFinished() {
        if (_sessionState.value is SessionState.Finished) {
            _sessionState.value = SessionState.Idle
            _elapsedMs.value = 0L
            _livePeaks.value = emptyList()
        }
    }

    fun consumeFailed() {
        if (_sessionState.value is SessionState.Failed) {
            _sessionState.value = SessionState.Idle
            _elapsedMs.value = 0L
            _livePeaks.value = emptyList()
        }
    }

    fun reset() {
        _sessionState.value = SessionState.Idle
        _elapsedMs.value = 0L
        _livePeaks.value = emptyList()
    }
}

/**
 * Reduces a level timeline to a bounded number of averaged buckets.
 */
fun downsamplePeaks(peaks: List<Float>, maxBuckets: Int = 240): List<Float> {
    if (peaks.isEmpty()) return emptyList()
    if (peaks.size <= maxBuckets) return peaks.toList()
    val result = ArrayList<Float>(maxBuckets)
    val bucketSize = peaks.size.toFloat() / maxBuckets.toFloat()
    for (bucket in 0 until maxBuckets) {
        val start = (bucket * bucketSize).toInt()
        val end = ((bucket + 1) * bucketSize).toInt().coerceAtLeast(start + 1).coerceAtMost(peaks.size)
        var sum = 0f
        for (index in start until end) sum += peaks[index]
        val count = (end - start).coerceAtLeast(1)
        result.add(sum / count)
    }
    return result
}

/**
 * Formats a millisecond value as HH:MM:SS for timers and metadata lines.
 */
fun formatDurationHms(durationMs: Long): String {
    val totalSeconds = (durationMs.coerceAtLeast(0L) / 1000L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return "%02d:%02d:%02d".format(hours, minutes, seconds)
}

/**
 * Formats a millisecond value as MM:SS, switching to HH:MM:SS beyond one hour.
 */
fun formatDurationShort(durationMs: Long): String {
    val totalSeconds = (durationMs.coerceAtLeast(0L) / 1000L)
    return if (totalSeconds >= 3600L) {
        formatDurationHms(durationMs)
    } else {
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L
        "%02d:%02d".format(minutes, seconds)
    }
}
