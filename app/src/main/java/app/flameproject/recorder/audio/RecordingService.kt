package app.flameproject.recorder.audio

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import app.flameproject.recorder.MainActivity
import app.flameproject.recorder.R
import app.flameproject.recorder.data.audio.RecordingRepository
import app.flameproject.recorder.data.local.AppLanguage
import app.flameproject.recorder.data.local.AudioFormat
import app.flameproject.recorder.data.local.AudioSourceOption
import app.flameproject.recorder.data.local.QualityPreset
import app.flameproject.recorder.data.local.SettingsRepository
import app.flameproject.recorder.ui.locale.localized
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.io.File

/**
 * Foreground service that owns capture so recording continues outside the activity.
 */
class RecordingService : Service() {

    private val localizedContext: Context by lazy {
        val language = runBlocking {
            runCatching { SettingsRepository(applicationContext).preferences.first().language }
                .getOrDefault(AppLanguage.SYSTEM)
        }
        applicationContext.localized(language)
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var engine: RecordingEngine? = null
    private var draftFile: File? = null
    private var elapsedJob: Job? = null
    private var amplitudeJob: Job? = null
    private var tickCount = 0

    private var accumulatedMs = 0L
    private var segmentStartRealtime = 0L
    private val allPeaks = mutableListOf<Float>()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
        RecorderStateHolder.reset()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> startSession(intent)
            ACTION_PAUSE -> pauseSession()
            ACTION_RESUME -> resumeSession()
            ACTION_STOP -> stopAndSave()
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        elapsedJob?.cancel()
        amplitudeJob?.cancel()
        runCatching { engine?.release() }
        engine = null
        scope.cancel()
        super.onDestroy()
    }

    private fun startSession(intent: Intent) {
        if (engine != null) return
        val format = runCatching {
            AudioFormat.valueOf(intent.getStringExtra(EXTRA_FORMAT).orEmpty())
        }.getOrDefault(AudioFormat.M4A)
        val quality = runCatching {
            QualityPreset.valueOf(intent.getStringExtra(EXTRA_QUALITY).orEmpty())
        }.getOrDefault(QualityPreset.MEDIUM)
        val source = runCatching {
            AudioSourceOption.valueOf(intent.getStringExtra(EXTRA_SOURCE).orEmpty())
        }.getOrDefault(AudioSourceOption.DEFAULT)

        allPeaks.clear()
        accumulatedMs = 0L
        tickCount = 0
        RecorderStateHolder.setElapsed(0L)
        RecorderStateHolder.setLivePeaks(emptyList())

        val draftDir = File(cacheDir, "recordings_draft").apply { mkdirs() }
        val stamp = System.currentTimeMillis()
        val draft = when (format) {
            AudioFormat.M4A -> File(draftDir, "draft_$stamp.m4a")
            AudioFormat.MP3 -> File(draftDir, "draft_$stamp.wav")
            AudioFormat.WAV -> File(draftDir, "draft_$stamp.wav")
        }
        draftFile = draft

        val activeEngine: RecordingEngine = if (format == AudioFormat.M4A) {
            MediaRecorderEngine(applicationContext, draft, source, quality)
        } else {
            WavEngine(draft, source, quality)
        }
        engine = activeEngine

        try {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                throw SecurityException(localizedContext.getString(R.string.permission_denied))
            }
            startForegroundWithNotification(RecorderStateHolder.SessionState.Recording)
            activeEngine.start()
        } catch (e: Exception) {
            runCatching { activeEngine.release() }
            engine = null
            RecorderStateHolder.fail(localizedContext.getString(R.string.error_recording_start, e.message.orEmpty()))
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return
        }

        segmentStartRealtime = SystemClock.elapsedRealtime()
        RecorderStateHolder.setState(RecorderStateHolder.SessionState.Recording)
        updateNotification(RecorderStateHolder.SessionState.Recording)

        amplitudeJob?.cancel()
        amplitudeJob = scope.launch {
            activeEngine.amplitude.collectLatest { level ->
                if (RecorderStateHolder.sessionState.value != RecorderStateHolder.SessionState.Recording) return@collectLatest
                allPeaks.add(level)
                if (allPeaks.size > 90) {
                    RecorderStateHolder.setLivePeaks(allPeaks.takeLast(90))
                } else {
                    RecorderStateHolder.setLivePeaks(allPeaks.toList())
                }
            }
        }
        startElapsedTicker()
    }

    private fun pauseSession() {
        val active = engine ?: return
        if (RecorderStateHolder.sessionState.value != RecorderStateHolder.SessionState.Recording) return
        accumulatedMs += (SystemClock.elapsedRealtime() - segmentStartRealtime).coerceAtLeast(0L)
        RecorderStateHolder.setElapsed(accumulatedMs)
        runCatching { active.pause() }
        RecorderStateHolder.setState(RecorderStateHolder.SessionState.Paused)
        updateNotification(RecorderStateHolder.SessionState.Paused)
    }

    private fun resumeSession() {
        val active = engine ?: return
        if (RecorderStateHolder.sessionState.value != RecorderStateHolder.SessionState.Paused) return
        runCatching { active.resume() }
        segmentStartRealtime = SystemClock.elapsedRealtime()
        RecorderStateHolder.setState(RecorderStateHolder.SessionState.Recording)
        updateNotification(RecorderStateHolder.SessionState.Recording)
    }

    private fun stopAndSave() {
        val active = engine ?: return
        val currentState = RecorderStateHolder.sessionState.value
        if (currentState == RecorderStateHolder.SessionState.Recording) {
            accumulatedMs += (SystemClock.elapsedRealtime() - segmentStartRealtime).coerceAtLeast(0L)
        }
        val finalDuration = accumulatedMs
        val format = runCatching {
            AudioFormat.valueOf(lastFormatName)
        }.getOrDefault(AudioFormat.M4A)
        val quality = runCatching {
            QualityPreset.valueOf(lastQualityName)
        }.getOrDefault(QualityPreset.MEDIUM)
        val source = runCatching {
            AudioSourceOption.valueOf(lastSourceName)
        }.getOrDefault(AudioSourceOption.DEFAULT)

        elapsedJob?.cancel()
        elapsedJob = null
        RecorderStateHolder.setElapsed(finalDuration)
        RecorderStateHolder.setState(RecorderStateHolder.SessionState.Processing)
        updateNotification(RecorderStateHolder.SessionState.Processing)

        scope.launch {
            var draft: File? = null
            try {
                draft = active.stop()
                if (draft == null || !draft.exists() || draft.length() == 0L) {
                    throw IllegalStateException(localizedContext.getString(R.string.error_recording_file))
                }
                val peaks = downsamplePeaks(allPeaks.toList(), 240)
                val repository = RecordingRepository(applicationContext)
                val result = repository.publishRecording(
                    draftFile = draft,
                    requestedFormat = format,
                    quality = quality,
                    source = source,
                    durationMs = finalDuration,
                    peaks = peaks
                )
                RecorderStateHolder.finish(
                    mediaId = result.item.mediaId,
                    title = result.item.title,
                    mp3Fallback = result.mp3Fallback
                )
            } catch (e: Exception) {
                runCatching { draft?.delete() }
                val message = if (e.message.isNullOrBlank()) {
                    localizedContext.getString(R.string.error_recording_file)
                } else {
                    localizedContext.getString(R.string.error_recording_generic, e.message.orEmpty())
                }
                RecorderStateHolder.fail(message)
            } finally {
                engine = null
                draftFile = null
                amplitudeJob?.cancel()
                amplitudeJob = null
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
    }

    private fun startElapsedTicker() {
        elapsedJob?.cancel()
        elapsedJob = scope.launch {
            while (isActive) {
                val state = RecorderStateHolder.sessionState.value
                val elapsed = if (state == RecorderStateHolder.SessionState.Recording) {
                    accumulatedMs + (SystemClock.elapsedRealtime() - segmentStartRealtime).coerceAtLeast(0L)
                } else {
                    accumulatedMs
                }
                RecorderStateHolder.setElapsed(elapsed)
                tickCount++
                if (tickCount % 10 == 0) {
                    updateNotification(state)
                }
                delay(100L)
            }
        }
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            localizedContext.getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = localizedContext.getString(R.string.notification_channel_name)
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    private fun startForegroundWithNotification(state: RecorderStateHolder.SessionState) {
        val notification = buildNotification(state)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun updateNotification(state: RecorderStateHolder.SessionState) {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        manager.notify(NOTIFICATION_ID, buildNotification(state))
    }

    private fun buildNotification(state: RecorderStateHolder.SessionState): Notification {
        val title = when (state) {
            RecorderStateHolder.SessionState.Paused -> localizedContext.getString(R.string.notification_title_paused)
            RecorderStateHolder.SessionState.Processing -> localizedContext.getString(R.string.notification_title_processing)
            else -> localizedContext.getString(R.string.notification_title_recording)
        }
        val elapsed = RecorderStateHolder.elapsedMs.value
        val contentIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            pendingFlags()
        )
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle(title)
            .setContentText(formatDurationHms(elapsed))
            .setContentIntent(contentIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
        when (state) {
            RecorderStateHolder.SessionState.Recording -> {
                builder.addAction(0, localizedContext.getString(R.string.action_pause), servicePendingIntent(ACTION_PAUSE, 1))
                builder.addAction(0, localizedContext.getString(R.string.action_stop), servicePendingIntent(ACTION_STOP, 2))
            }
            RecorderStateHolder.SessionState.Paused -> {
                builder.addAction(0, localizedContext.getString(R.string.action_resume), servicePendingIntent(ACTION_RESUME, 3))
                builder.addAction(0, localizedContext.getString(R.string.action_stop), servicePendingIntent(ACTION_STOP, 2))
            }
            RecorderStateHolder.SessionState.Processing -> Unit
            else -> Unit
        }
        return builder.build()
    }

    private fun servicePendingIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(this, RecordingService::class.java).setAction(action)
        return PendingIntent.getService(this, requestCode, intent, pendingFlags())
    }

    private fun pendingFlags(): Int =
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

    companion object {
        const val ACTION_START = "app.flameproject.recorder.action.START"
        const val ACTION_PAUSE = "app.flameproject.recorder.action.PAUSE"
        const val ACTION_RESUME = "app.flameproject.recorder.action.RESUME"
        const val ACTION_STOP = "app.flameproject.recorder.action.STOP"

        const val EXTRA_FORMAT = "extra_format"
        const val EXTRA_QUALITY = "extra_quality"
        const val EXTRA_SOURCE = "extra_source"

        private const val CHANNEL_ID = "recording_status"
        private const val NOTIFICATION_ID = 1001

        @Volatile
        var lastFormatName: String = AudioFormat.M4A.name

        @Volatile
        var lastQualityName: String = QualityPreset.MEDIUM.name

        @Volatile
        var lastSourceName: String = AudioSourceOption.DEFAULT.name

        fun startIntent(context: Context, format: AudioFormat, quality: QualityPreset, source: AudioSourceOption): Intent {
            lastFormatName = format.name
            lastQualityName = quality.name
            lastSourceName = source.name
            return Intent(context, RecordingService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_FORMAT, format.name)
                putExtra(EXTRA_QUALITY, quality.name)
                putExtra(EXTRA_SOURCE, source.name)
            }
        }

        fun actionIntent(context: Context, action: String): Intent =
            Intent(context, RecordingService::class.java).setAction(action)
    }
}
