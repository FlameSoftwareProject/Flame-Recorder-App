package app.flameproject.recorder.data.local

import android.net.Uri

/**
 * Merged view of a MediaStore audio row and its local metadata entry.
 */
data class RecordingItem(
    val mediaId: Long,
    val uri: Uri,
    val title: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val mimeType: String,
    val format: AudioFormat,
    val quality: QualityPreset?,
    val source: AudioSourceOption?,
    val createdAtMillis: Long,
    val deletedAtMillis: Long?,
    val peaks: List<Float>,
    val transcript: String?,
    val summary: String?,
    val aiProvider: AiProviderType?,
    val aiModel: String?,
    val analyzedAtMillis: Long?,
    val mp3Fallback: Boolean = false,
    val folderName: String? = null,
    val sortOrder: Long = 0L
) {
    val isTrashed: Boolean get() = deletedAtMillis != null

    val extension: String get() = format.extension
}
