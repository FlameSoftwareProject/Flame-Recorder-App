package app.flameproject.recorder.audio

import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import app.flameproject.recorder.data.local.AudioFormat
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.roundToInt

class EncoderUnavailableException(message: String) : IOException(message)

/**
 * Offline PCM conversion between WAV files and encoded audio files.
 * MP3 output depends on a system encoder and reports unavailability explicitly.
 */
object AudioTranscoder {

    private const val TIMEOUT_US = 10_000L

    fun transcodeWavToEncoded(
        wavFile: File,
        outputFile: File,
        format: AudioFormat,
        bitRateKbps: Int
    ) {
        require(format == AudioFormat.M4A || format == AudioFormat.MP3) { "Unsupported output format" }
        val info = WavFile.readInfo(wavFile)
        val mime = if (format == AudioFormat.M4A) MediaFormat.MIMETYPE_AUDIO_AAC else "audio/mp3"
        val codec = try {
            MediaCodec.createEncoderByType(mime)
        } catch (e: Exception) {
            if (format == AudioFormat.MP3) throw EncoderUnavailableException(e.message.orEmpty())
            throw e
        }
        val encodeFormat = MediaFormat.createAudioFormat(mime, info.sampleRate, info.channels)
        encodeFormat.setInteger(MediaFormat.KEY_BIT_RATE, bitRateKbps * 1000)
        encodeFormat.setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16 * 1024)
        if (format == AudioFormat.M4A) {
            encodeFormat.setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
        }
        var muxer: MediaMuxer? = null
        var rawOut: FileOutputStream? = null
        var raf: RandomAccessFile? = null
        var muxerStarted = false
        try {
            codec.configure(encodeFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            codec.start()
            if (format == AudioFormat.M4A) {
                outputFile.parentFile?.mkdirs()
                muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            } else {
                outputFile.parentFile?.mkdirs()
                rawOut = FileOutputStream(outputFile)
            }
            raf = RandomAccessFile(wavFile, "r")
            raf.seek(info.dataOffset)
            val bytesPerSecond = (info.sampleRate * info.channels * 2).toLong().coerceAtLeast(1L)
            var fedBytes = 0L
            var inputDone = false
            var outputDone = false
            var trackIndex = -1
            val bufferInfo = MediaCodec.BufferInfo()
            val scratch = ByteArray(16 * 1024)
            while (!outputDone) {
                if (!inputDone) {
                    val inputIndex = codec.dequeueInputBuffer(TIMEOUT_US)
                    if (inputIndex >= 0) {
                        val inputBuffer = codec.getInputBuffer(inputIndex)
                        if (inputBuffer != null) {
                            inputBuffer.clear()
                            val toRead = minOf(scratch.size, inputBuffer.remaining())
                            val read = if (toRead > 0) raf.read(scratch, 0, toRead) else -1
                            if (read < 0) {
                                codec.queueInputBuffer(inputIndex, 0, 0, fedBytes * 1_000_000L / bytesPerSecond, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                inputBuffer.put(scratch, 0, read)
                                val timestamp = fedBytes * 1_000_000L / bytesPerSecond
                                codec.queueInputBuffer(inputIndex, 0, read, timestamp, 0)
                                fedBytes += read
                            }
                        }
                    }
                }
                val outputIndex = codec.dequeueOutputBuffer(bufferInfo, TIMEOUT_US)
                when (outputIndex) {
                    MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        if (format == AudioFormat.M4A && muxer != null && !muxerStarted) {
                            trackIndex = muxer.addTrack(codec.outputFormat)
                            muxer.start()
                            muxerStarted = true
                        }
                    }
                    MediaCodec.INFO_TRY_AGAIN_LATER -> Unit
                    else -> {
                        if (outputIndex >= 0) {
                            val outputBuffer = codec.getOutputBuffer(outputIndex)
                            if (outputBuffer != null && bufferInfo.size > 0) {
                                val chunk = outputBuffer.duplicate()
                                chunk.position(bufferInfo.offset)
                                chunk.limit(bufferInfo.offset + bufferInfo.size)
                                val bytes = ByteArray(chunk.remaining())
                                chunk.get(bytes)
                                val isConfig = bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0
                                if (!isConfig) {
                                    if (format == AudioFormat.MP3) {
                                        rawOut?.write(bytes)
                                    } else if (muxerStarted && trackIndex >= 0 && muxer != null) {
                                        val sampleInfo = MediaCodec.BufferInfo().apply {
                                            offset = 0
                                            size = bytes.size
                                            presentationTimeUs = bufferInfo.presentationTimeUs
                                            flags = bufferInfo.flags
                                        }
                                        val muxBuffer = ByteBuffer.wrap(bytes)
                                        muxer.writeSampleData(trackIndex, muxBuffer, sampleInfo)
                                    }
                                }
                            }
                            val ended = bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0
                            codec.releaseOutputBuffer(outputIndex, false)
                            if (ended) outputDone = true
                        }
                    }
                }
            }
        } finally {
            runCatching { codec.stop() }
            runCatching { codec.release() }
            runCatching { if (muxerStarted) muxer?.stop() }
            runCatching { muxer?.release() }
            runCatching { rawOut?.close() }
            runCatching { raf?.close() }
        }
        if (!outputFile.exists() || outputFile.length() == 0L) {
            if (format == AudioFormat.MP3) throw EncoderUnavailableException("MP3 encoder produced no data")
            throw IOException("Encoded output is empty")
        }
    }

    /**
     * Decodes an audio file to 16 kHz mono WAV for providers that accept WAV input.
     */
    fun decodeToWavMono16k(inputFile: File, outputFile: File) {
        val extractor = MediaExtractor()
        var decoder: MediaCodec? = null
        var output: FileOutputStream? = null
        try {
            extractor.setDataSource(inputFile.absolutePath)
            var trackIndex = -1
            var sourceFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val candidate = extractor.getTrackFormat(i)
                val mime = candidate.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    trackIndex = i
                    sourceFormat = candidate
                    break
                }
            }
            require(trackIndex >= 0 && sourceFormat != null) { "No audio track found" }
            val format = sourceFormat
            extractor.selectTrack(trackIndex)
            val sourceRate = if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) format.getInteger(MediaFormat.KEY_SAMPLE_RATE) else 44100
            val sourceChannels = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) format.getInteger(MediaFormat.KEY_CHANNEL_COUNT) else 1
            val mime = format.getString(MediaFormat.KEY_MIME).orEmpty()
            val isFloatPcm = format.containsKey(MediaFormat.KEY_PCM_ENCODING) &&
                format.getInteger(MediaFormat.KEY_PCM_ENCODING) == android.media.AudioFormat.ENCODING_PCM_FLOAT
            decoder = MediaCodec.createDecoderByType(mime)
            decoder.configure(format, null, null, 0)
            decoder.start()

            outputFile.parentFile?.mkdirs()
            WavFile.writePlaceholderHeader(outputFile, 16000, 1)
            output = FileOutputStream(outputFile, true)
            val resampler = MonoResampler(sourceRate.coerceAtLeast(8000), sourceChannels.coerceIn(1, 2))
            var inputDone = false
            var outputDone = false
            val bufferInfo = MediaCodec.BufferInfo()
            while (!outputDone) {
                if (!inputDone) {
                    val inputIndex = decoder.dequeueInputBuffer(TIMEOUT_US)
                    if (inputIndex >= 0) {
                        val inputBuffer = decoder.getInputBuffer(inputIndex)
                        val sampleSize = if (inputBuffer == null) -1 else extractor.readSampleData(inputBuffer, 0)
                        if (sampleSize < 0) {
                            decoder.queueInputBuffer(inputIndex, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            decoder.queueInputBuffer(inputIndex, 0, sampleSize, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }
                val outputIndex = decoder.dequeueOutputBuffer(bufferInfo, TIMEOUT_US)
                when (outputIndex) {
                    MediaCodec.INFO_TRY_AGAIN_LATER -> Unit
                    MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> Unit
                    else -> {
                        if (outputIndex >= 0) {
                            val outputBuffer = decoder.getOutputBuffer(outputIndex)
                            if (outputBuffer != null && bufferInfo.size > 0) {
                                val chunk = outputBuffer.duplicate()
                                chunk.position(bufferInfo.offset)
                                chunk.limit(bufferInfo.offset + bufferInfo.size)
                                val bytes = ByteArray(chunk.remaining())
                                chunk.get(bytes)
                                val shorts = resampler.process(bytes, isFloatPcm)
                                if (shorts.isNotEmpty()) {
                                    output.write(shortsToBytes(shorts))
                                }
                            }
                            val ended = bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0
                            decoder.releaseOutputBuffer(outputIndex, false)
                            if (ended) outputDone = true
                        }
                    }
                }
            }
            val tail = resampler.finish()
            if (tail.isNotEmpty()) output.write(shortsToBytes(tail))
            output.flush()
        } finally {
            runCatching { output?.close() }
            runCatching { decoder?.stop() }
            runCatching { decoder?.release() }
            runCatching { extractor.release() }
        }
        WavFile.finalizeHeader(outputFile)
        if (!outputFile.exists() || outputFile.length() <= 44L) {
            throw IOException("Decoded output is empty")
        }
    }

    private fun shortsToBytes(shorts: ShortArray): ByteArray {
        val buffer = ByteBuffer.allocate(shorts.size * 2).order(ByteOrder.LITTLE_ENDIAN)
        buffer.asShortBuffer().put(shorts)
        return buffer.array()
    }

    /**
     * Downmixes interleaved PCM to mono and resamples linearly to 16 kHz.
     */
    private class MonoResampler(
        private val sourceRate: Int,
        private val channels: Int
    ) {
        private val pending = ArrayDeque<Float>()
        private var position = 0f
        private val step: Float = sourceRate.toFloat() / 16000f

        fun process(bytes: ByteArray, isFloatPcm: Boolean): ShortArray {
            val frameBytes = channels * if (isFloatPcm) 4 else 2
            val frames = bytes.size / frameBytes
            val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            var sum = 0f
            var count = 0
            for (frame in 0 until frames) {
                var mono = 0f
                for (channel in 0 until channels) {
                    mono += if (isFloatPcm) buffer.getFloat(frame * frameBytes + channel * 4) else buffer.getShort(frame * frameBytes + channel * 2) / 32768f
                }
                pending.addLast(mono / channels)
                sum += abs(mono / channels)
                count++
            }
            return drain(final = false)
        }

        fun finish(): ShortArray = drain(final = true)

        private fun drain(final: Boolean): ShortArray {
            val out = ArrayList<Short>()
            while (pending.size >= 2) {
                val index = position.toInt()
                if (index + 1 >= pending.size && !final) break
                if (index + 1 >= pending.size) break
                val fraction = position - index
                val a = pending.elementAt(index)
                val b = pending.elementAt(index + 1)
                val value = a + (b - a) * fraction
                out.add((value.coerceIn(-1f, 1f) * 32767f).roundToInt().toShort())
                position += step
                val consumed = position.toInt() - 1
                if (consumed > 0) {
                    repeat(consumed) { if (pending.isNotEmpty()) pending.removeFirst() }
                    position -= consumed
                }
                if (out.size > 65536) break
            }
            return out.toShortArray()
        }
    }
}
