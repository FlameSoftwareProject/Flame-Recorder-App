package app.flameproject.recorder.audio

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat as AndroidAudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import app.flameproject.recorder.data.local.AudioSourceOption
import app.flameproject.recorder.data.local.QualityPreset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sqrt

/**
 * Capture backend that produces one draft file per recording session.
 */
interface RecordingEngine {
    val amplitude: SharedFlow<Float>
    fun start()
    fun pause()
    fun resume()
    suspend fun stop(): File
    fun release()
}

/**
 * MediaRecorder backend used for AAC in an MP4 container.
 */
class MediaRecorderEngine(
    context: Context,
    private val outputFile: File,
    private val source: AudioSourceOption,
    private val preset: QualityPreset
) : RecordingEngine {

    private val recorder = MediaRecorder(context.applicationContext)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var amplitudeJob: Job? = null

    override val amplitude = MutableSharedFlow<Float>(extraBufferCapacity = 64)

    override fun start() {
        outputFile.parentFile?.mkdirs()
        recorder.setAudioSource(source.androidSource)
        recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
        recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
        recorder.setAudioChannels(preset.channels)
        recorder.setAudioSamplingRate(preset.sampleRate)
        recorder.setAudioEncodingBitRate(preset.bitRateKbps * 1000)
        recorder.setOutputFile(outputFile.absolutePath)
        recorder.prepare()
        recorder.start()
        amplitudeJob = scope.launch {
            while (isActive) {
                val level = runCatching { recorder.maxAmplitude }.getOrDefault(0)
                amplitude.tryEmit((level / 32768f).coerceIn(0f, 1f))
                delay(90L)
            }
        }
    }

    override fun pause() {
        runCatching { recorder.pause() }
    }

    override fun resume() {
        runCatching { recorder.resume() }
    }

    override suspend fun stop(): File {
        amplitudeJob?.cancel()
        amplitudeJob = null
        runCatching { recorder.stop() }
        runCatching { recorder.reset() }
        runCatching { recorder.release() }
        scope.cancel()
        return outputFile
    }

    override fun release() {
        amplitudeJob?.cancel()
        runCatching { recorder.release() }
        scope.cancel()
    }
}

/**
 * Linear PCM backend that writes a WAV draft and reports RMS levels.
 */
class WavEngine(
    private val outputFile: File,
    private val source: AudioSourceOption,
    private val preset: QualityPreset
) : RecordingEngine {

    override val amplitude = MutableSharedFlow<Float>(extraBufferCapacity = 64)

    private var audioRecord: AudioRecord? = null
    private var stream: FileOutputStream? = null
    private var captureThread: Thread? = null
    private var sampleRate: Int = preset.sampleRate
    private var channels: Int = preset.channels

    @Volatile
    private var capturing = false

    @Volatile
    private var released = false

    override fun start() {
        val record = createRecord()
        audioRecord = record
        outputFile.parentFile?.mkdirs()
        WavFile.writePlaceholderHeader(outputFile, sampleRate, channels)
        stream = FileOutputStream(outputFile, true)
        record.startRecording()
        capturing = true
        captureThread = Thread({ captureLoop(record) }, "wav-capture").apply { start() }
    }

    override fun pause() {
        capturing = false
        runCatching { audioRecord?.stop() }
    }

    override fun resume() {
        val record = audioRecord ?: return
        runCatching {
            record.startRecording()
            capturing = true
        }
    }

    override suspend fun stop(): File {
        capturing = false
        released = true
        runCatching { audioRecord?.stop() }
        runCatching { audioRecord?.release() }
        audioRecord = null
        captureThread?.join(600L)
        captureThread = null
        runCatching { stream?.flush() }
        runCatching { stream?.close() }
        stream = null
        WavFile.finalizeHeader(outputFile)
        return outputFile
    }

    override fun release() {
        released = true
        capturing = false
        runCatching { audioRecord?.stop() }
        runCatching { audioRecord?.release() }
        audioRecord = null
        runCatching { stream?.close() }
        stream = null
    }

    @SuppressLint("MissingPermission")
    private fun createRecord(): AudioRecord {
        val sampleRates = listOf(preset.sampleRate, 44100, 48000, 22050, 16000, 8000).distinct()
        val channelOptions = listOf(preset.channels, 1).distinct()
        var lastError: IllegalStateException? = null
        for (rate in sampleRates) {
            for (option in channelOptions) {
                val channelMask = if (option == 2) {
                    AndroidAudioFormat.CHANNEL_IN_STEREO
                } else {
                    AndroidAudioFormat.CHANNEL_IN_MONO
                }
                val minBuffer = AudioRecord.getMinBufferSize(
                    rate,
                    channelMask,
                    AndroidAudioFormat.ENCODING_PCM_16BIT
                )
                if (minBuffer <= 0) continue
                val candidate = try {
                    AudioRecord(
                        source.androidSource,
                        rate,
                        channelMask,
                        AndroidAudioFormat.ENCODING_PCM_16BIT,
                        minBuffer * 2
                    )
                } catch (e: IllegalStateException) {
                    lastError = e
                    continue
                }
                if (candidate.state == AudioRecord.STATE_INITIALIZED) {
                    sampleRate = rate
                    channels = option
                    return candidate
                }
                lastError = IllegalStateException("AudioRecord failed to initialize")
                runCatching { candidate.release() }
            }
        }
        throw lastError ?: IllegalStateException("No supported audio configuration")
    }

    private fun captureLoop(record: AudioRecord) {
        val buffer = ShortArray(1024)
        while (!released) {
            if (!capturing) {
                try {
                    Thread.sleep(40L)
                } catch (_: InterruptedException) {
                    break
                }
                continue
            }
            val read = try {
                record.read(buffer, 0, buffer.size)
            } catch (_: Exception) {
                -1
            }
            if (read > 0) {
                val outStream = stream
                if (outStream != null) {
                    val bytes = ByteBuffer.allocate(read * 2).order(ByteOrder.LITTLE_ENDIAN).apply {
                        asShortBuffer().put(buffer, 0, read)
                    }.array()
                    runCatching {
                        outStream.write(bytes)
                        outStream.flush()
                    }
                }
                var sumSquares = 0.0
                for (i in 0 until read) {
                    val value = buffer[i].toDouble() / 32768.0
                    sumSquares += value * value
                }
                val rms = sqrt(sumSquares / read).toFloat()
                amplitude.tryEmit(rms.coerceIn(0f, 1f))
            } else {
                try {
                    Thread.sleep(10L)
                } catch (_: InterruptedException) {
                    break
                }
            }
        }
    }
}
