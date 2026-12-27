package app.flameproject.recorder.data.ai

import android.content.Context
import app.flameproject.recorder.audio.AudioTranscoder
import app.flameproject.recorder.audio.EncoderUnavailableException
import app.flameproject.recorder.data.audio.RecordingRepository
import app.flameproject.recorder.data.local.AudioFormat
import app.flameproject.recorder.data.local.AiProviderType
import app.flameproject.recorder.data.local.RecordingItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

class AudioTooLargeException : IOException("Audio file exceeds inline upload limits")

/**
 * Prepares an upload copy sized and formatted for the selected provider.
 * The stored recording is never modified during preparation.
 */
class AudioUploadPreparer(context: Context) {

    private val appContext = context.applicationContext
    private val repository = RecordingRepository(appContext)

    suspend fun prepare(item: RecordingItem, provider: AiProviderType): UploadPayload =
        withContext(Dispatchers.IO) {
            val cacheDir = File(appContext.cacheDir, "ai_upload").apply { mkdirs() }
            val sourceCopy = File(cacheDir, "source_${item.mediaId}.${item.format.extension}")
            val wav16 = File(cacheDir, "mono16k_${item.mediaId}.wav")
            val encoded = File(cacheDir, "encoded_${item.mediaId}.mp3")
            val encodedM4a = File(cacheDir, "encoded_${item.mediaId}.m4a")
            val tempFiles = listOf(sourceCopy, wav16, encoded, encodedM4a)
            try {
                if (provider == AiProviderType.GOOGLE) {
                    prepareForGoogle(item, sourceCopy, wav16, encodedM4a)
                } else {
                    prepareForOpenAiCompatible(item, sourceCopy, wav16, encoded)
                }
            } finally {
                tempFiles.forEach { file -> runCatching { file.delete() } }
            }
        }

    private fun prepareForGoogle(
        item: RecordingItem,
        sourceCopy: File,
        wav16: File,
        encodedM4a: File
    ): UploadPayload {
        if (item.sizeBytes in 1..GOOGLE_LIMIT_BYTES) {
            val bytes = repository.copyUriToFile(item.uri, sourceCopy).readBytes()
            return UploadPayload(bytes, item.mimeType.ifBlank { item.format.mimeType }, openAiFormatFor(item.format))
        }
        repository.copyUriToFile(item.uri, sourceCopy)
        AudioTranscoder.decodeToWavMono16k(sourceCopy, wav16)
        if (wav16.length() in 1..GOOGLE_LIMIT_BYTES) {
            return UploadPayload(wav16.readBytes(), "audio/wav", "wav")
        }
        AudioTranscoder.transcodeWavToEncoded(wav16, encodedM4a, AudioFormat.M4A, UPLOAD_BITRATE_KBPS)
        if (encodedM4a.length() in 1..GOOGLE_LIMIT_BYTES) {
            return UploadPayload(encodedM4a.readBytes(), AudioFormat.M4A.mimeType, "wav")
        }
        throw AudioTooLargeException()
    }

    private fun prepareForOpenAiCompatible(
        item: RecordingItem,
        sourceCopy: File,
        wav16: File,
        encodedMp3: File
    ): UploadPayload {
        val originalOk = item.sizeBytes in 1..OPENAI_LIMIT_BYTES &&
            (item.format == AudioFormat.MP3 || item.format == AudioFormat.WAV)
        if (originalOk) {
            val bytes = repository.copyUriToFile(item.uri, sourceCopy).readBytes()
            return UploadPayload(bytes, item.mimeType.ifBlank { item.format.mimeType }, openAiFormatFor(item.format))
        }
        repository.copyUriToFile(item.uri, sourceCopy)
        AudioTranscoder.decodeToWavMono16k(sourceCopy, wav16)
        if (wav16.length() in 1..OPENAI_LIMIT_BYTES) {
            return UploadPayload(wav16.readBytes(), "audio/wav", "wav")
        }
        try {
            AudioTranscoder.transcodeWavToEncoded(wav16, encodedMp3, AudioFormat.MP3, UPLOAD_BITRATE_KBPS)
        } catch (_: EncoderUnavailableException) {
            throw AudioTooLargeException()
        }
        if (encodedMp3.length() in 1..OPENAI_LIMIT_BYTES) {
            return UploadPayload(encodedMp3.readBytes(), AudioFormat.MP3.mimeType, "mp3")
        }
        throw AudioTooLargeException()
    }

    private fun openAiFormatFor(format: AudioFormat): String = when (format) {
        AudioFormat.MP3 -> "mp3"
        AudioFormat.WAV -> "wav"
        AudioFormat.M4A -> "wav"
    }

    companion object {
        private const val GOOGLE_LIMIT_BYTES = 20_000_000L
        private const val OPENAI_LIMIT_BYTES = 25_000_000L
        private const val UPLOAD_BITRATE_KBPS = 64
    }
}
