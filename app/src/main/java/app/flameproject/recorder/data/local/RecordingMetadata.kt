package app.flameproject.recorder.data.local

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Local metadata stored beside each MediaStore entry in application storage.
 */
@Serializable
data class RecordingMetadata(
    val mediaId: Long,
    val title: String = "",
    val formatName: String = AudioFormat.M4A.name,
    val qualityName: String? = null,
    val sourceName: String? = null,
    val createdAtMillis: Long = 0L,
    val durationMs: Long = 0L,
    val deletedAtMillis: Long? = null,
    val peaks: List<Float> = emptyList(),
    val transcript: String? = null,
    val summary: String? = null,
    val aiProviderName: String? = null,
    val aiModelName: String? = null,
    val analyzedAtMillis: Long? = null,
    val mp3Fallback: Boolean = false,
    val folderName: String? = null,
    val sortOrder: Long = 0L
)

@Serializable
private data class MetadataFile(
    val items: List<RecordingMetadata> = emptyList(),
    val folders: List<String> = emptyList()
)

/**
 * Reads and writes the metadata sidecar file in application storage.
 */
class RecordingMetadataStore(context: Context) {

    private val file: File = File(context.applicationContext.filesDir, "recording_metadata.json")
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun readAll(): List<RecordingMetadata> = readFileData().items

    fun readFolders(): List<String> = readFileData().folders

    fun addFolder(name: String) {
        val current = readFileData()
        val trimmed = name.trim()
        if (trimmed.isBlank()) return
        if (current.folders.any { it.equals(trimmed, ignoreCase = true) }) return
        writeFileData(MetadataFile(current.items, current.folders + trimmed))
    }

    fun removeFolder(name: String) {
        val current = readFileData()
        writeFileData(
            MetadataFile(
                items = current.items,
                folders = current.folders.filterNot { it.equals(name, ignoreCase = true) }
            )
        )
    }

    fun renameFolder(oldName: String, newName: String) {
        val current = readFileData()
        val trimmed = newName.trim()
        if (trimmed.isBlank()) return
        val renamed = current.folders.map { existing ->
            if (existing.equals(oldName, ignoreCase = true)) trimmed else existing
        }
        writeFileData(
            MetadataFile(
                items = current.items,
                folders = renamed.distinctBy { it.lowercase() }
            )
        )
    }

    fun writeAll(items: List<RecordingMetadata>) {
        writeFileData(MetadataFile(items, readFolders()))
    }

    private fun readFileData(): MetadataFile {
        if (!file.exists()) return MetadataFile()
        return runCatching {
            json.decodeFromString<MetadataFile>(file.readText())
        }.getOrDefault(MetadataFile())
    }

    private fun writeFileData(data: MetadataFile) {
        runCatching {
            file.parentFile?.mkdirs()
            val temp = File(file.parentFile, "recording_metadata.tmp")
            temp.writeText(json.encodeToString(data))
            if (!temp.renameTo(file)) {
                file.writeText(temp.readText())
                temp.delete()
            }
        }
    }
}
