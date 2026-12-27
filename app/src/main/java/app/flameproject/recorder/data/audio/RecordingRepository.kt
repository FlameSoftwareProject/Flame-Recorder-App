package app.flameproject.recorder.data.audio

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.MediaStore
import androidx.documentfile.provider.DocumentFile
import app.flameproject.recorder.data.local.AudioFormat
import app.flameproject.recorder.data.local.AudioSourceOption
import app.flameproject.recorder.data.local.AiProviderType
import app.flameproject.recorder.data.local.QualityPreset
import app.flameproject.recorder.data.local.RecordingItem
import app.flameproject.recorder.data.local.RecordingMetadata
import app.flameproject.recorder.data.local.RecordingMetadataStore
import app.flameproject.recorder.data.local.SettingsRepository
import app.flameproject.recorder.audio.AudioTranscoder
import app.flameproject.recorder.audio.EncoderUnavailableException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import java.io.IOException
import java.nio.ByteBuffer
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Storage backed by MediaStore in Music/FlameRecorder, or by a user-selected
 * document tree when a custom location is configured. Local metadata tracks
 * titles, folders, recycle state, waveform peaks, and AI results.
 */
class RecordingRepository(context: Context) {

    private val appContext = context.applicationContext
    private val resolver = appContext.contentResolver
    private val metadataStore = RecordingMetadataStore(appContext)
    private val settingsRepository = SettingsRepository(appContext)

    data class PublishResult(
        val item: RecordingItem,
        val mp3Fallback: Boolean
    )

    private data class MediaRow(
        val mediaId: Long,
        val uri: Uri,
        val displayName: String,
        val durationMs: Long,
        val sizeBytes: Long,
        val mimeType: String,
        val dateAddedSeconds: Long,
        val relativePath: String
    )

    suspend fun loadAll(): List<RecordingItem> = withContext(Dispatchers.IO) {
        val metadataById = metadataStore.readAll().associateBy { it.mediaId }
        val customTree = customTreeDocument()
        if (customTree != null) {
            return@withContext loadSafItems(customTree, metadataById)
        }
        val rows = queryRows()
        rows.map { row -> row.toItem(metadataById[row.mediaId]) }
    }

    private suspend fun customTreeDocument(): DocumentFile? {
        val uriString = runCatching { settingsRepository.preferences.first().customTreeUri }.getOrNull()
            ?: return null
        return runCatching { DocumentFile.fromTreeUri(appContext, Uri.parse(uriString)) }.getOrNull()
    }

    private fun stableIdForUri(uri: Uri): Long {
        val digest = MessageDigest.getInstance("SHA-256").digest(uri.toString().toByteArray(Charsets.UTF_8))
        return ByteBuffer.wrap(digest, 0, 8).long
    }

    private fun safDurationMs(uri: Uri): Long {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(appContext, uri)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        } catch (_: Exception) {
            0L
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun loadSafItems(
        tree: DocumentFile,
        metadataById: Map<Long, RecordingMetadata>
    ): List<RecordingItem> {
        val result = mutableListOf<RecordingItem>()
        fun scan(dir: DocumentFile, folderName: String?, inTrash: Boolean) {
            dir.listFiles().forEach { child ->
                val childName = child.name.orEmpty()
                if (childName.startsWith(".")) return@forEach
                if (child.isDirectory) {
                    val name = childName
                    if (name.equals("RecycleBin", ignoreCase = true)) {
                        scan(child, folderName, true)
                    } else {
                        scan(child, name, false)
                    }
                } else if (child.isFile) {
                    val lowerName = childName.lowercase()
                    val isAudioFile = lowerName.endsWith(".m4a") || lowerName.endsWith(".mp3") || lowerName.endsWith(".wav")
                    if (!isAudioFile) return@forEach
                    val uri = child.uri
                    val mediaId = stableIdForUri(uri)
                    val metadata = metadataById[mediaId]
                    val displayName = child.name.orEmpty()
                    val mimeType = child.type ?: resolver.getType(uri) ?: ""
                    val format = metadata?.formatName?.let { runCatching { AudioFormat.valueOf(it) }.getOrNull() }
                        ?: AudioFormat.fromMimeOrExtension(mimeType, displayName)
                    val deletedAt = metadata?.deletedAtMillis
                        ?: if (inTrash) child.lastModified().takeIf { it > 0L } else null
                    result += RecordingItem(
                        mediaId = mediaId,
                        uri = uri,
                        title = metadata?.title?.takeIf { it.isNotBlank() }
                            ?: displayName.substringBeforeLast('.', displayName),
                        durationMs = metadata?.durationMs?.takeIf { it > 0L } ?: safDurationMs(uri),
                        sizeBytes = child.length(),
                        mimeType = mimeType.ifBlank { format.mimeType },
                        format = format,
                        quality = metadata?.qualityName?.let { runCatching { QualityPreset.valueOf(it) }.getOrNull() },
                        source = metadata?.sourceName?.let { runCatching { AudioSourceOption.valueOf(it) }.getOrNull() },
                        createdAtMillis = metadata?.createdAtMillis?.takeIf { it > 0L } ?: child.lastModified(),
                        deletedAtMillis = deletedAt,
                        peaks = metadata?.peaks.orEmpty(),
                        transcript = metadata?.transcript,
                        summary = metadata?.summary,
                        aiProvider = metadata?.aiProviderName?.let { runCatching { AiProviderType.valueOf(it) }.getOrNull() },
                        aiModel = metadata?.aiModelName,
                        analyzedAtMillis = metadata?.analyzedAtMillis,
                        mp3Fallback = metadata?.mp3Fallback ?: false,
                        folderName = metadata?.folderName ?: folderName,
                        sortOrder = metadata?.sortOrder ?: 0L
                    )
                }
            }
        }
        scan(tree, null, false)
        return result.sortedByDescending { it.createdAtMillis }
    }

    private fun findOrCreateDirectory(parent: DocumentFile, name: String): DocumentFile? {
        val existing = parent.listFiles().firstOrNull { child ->
            child.isDirectory && child.name.equals(name, ignoreCase = true)
        }
        return existing ?: parent.createDirectory(name)
    }

    private fun findFileByName(dir: DocumentFile, name: String): DocumentFile? {
        dir.listFiles().forEach { child ->
            if (child.isDirectory) {
                findFileByName(child, name)?.let { return it }
            } else if (child.isFile && child.name == name) {
                return child
            }
        }
        return null
    }

    suspend fun purgeExpiredTrash(nowMillis: Long = System.currentTimeMillis()): Int =
        withContext(Dispatchers.IO) {
            val threshold = nowMillis - TRASH_RETENTION_MS
            val expired = loadItemsInternal().filter { item ->
                item.deletedAtMillis != null && item.deletedAtMillis < threshold
            }
            expired.forEach { item -> deletePermanentlyInternal(item) }
            expired.size
        }

    suspend fun publishRecording(
        draftFile: File,
        requestedFormat: AudioFormat,
        quality: QualityPreset,
        source: AudioSourceOption,
        durationMs: Long,
        peaks: List<Float>,
        folderName: String? = null
    ): PublishResult = withContext(Dispatchers.IO) {
        val createdAt = System.currentTimeMillis()
        var workingFile = draftFile
        var outputFormat = requestedFormat
        var mp3Fallback = false
        val intermediates = mutableListOf<File>()

        if (requestedFormat == AudioFormat.MP3) {
            val mp3File = File(draftFile.parentFile, "encoded_${createdAt}.mp3")
            intermediates += mp3File
            try {
                AudioTranscoder.transcodeWavToEncoded(draftFile, mp3File, AudioFormat.MP3, quality.bitRateKbps)
                workingFile = mp3File
            } catch (_: EncoderUnavailableException) {
                val m4aFile = File(draftFile.parentFile, "encoded_${createdAt}.m4a")
                intermediates += m4aFile
                AudioTranscoder.transcodeWavToEncoded(draftFile, m4aFile, AudioFormat.M4A, quality.bitRateKbps)
                workingFile = m4aFile
                outputFormat = AudioFormat.M4A
                mp3Fallback = true
            }
        }

        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date(createdAt))
        val baseName = "rec_$stamp"
        val displayName = "$baseName.${outputFormat.extension}"
        val customTree = customTreeDocument()
        if (customTree != null) {
            return@withContext publishToSaf(
                tree = customTree,
                workingFile = workingFile,
                draftFile = draftFile,
                intermediates = intermediates,
                displayName = displayName,
                outputFormat = outputFormat,
                quality = quality,
                source = source,
                durationMs = durationMs,
                peaks = peaks,
                folderName = folderName,
                createdAt = createdAt,
                mp3Fallback = mp3Fallback
            )
        }

        val collection = collectionUri()
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
            put(MediaStore.MediaColumns.MIME_TYPE, outputFormat.mimeType)
            put(MediaStore.MediaColumns.RELATIVE_PATH, relativePathForFolder(folderName))
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val uri = resolver.insert(collection, values) ?: throw IOException("MediaStore insert failed")
        val sizeBytes = workingFile.length()
        try {
            resolver.openOutputStream(uri, "w")?.use { out ->
                workingFile.inputStream().use { input -> input.copyTo(out) }
            } ?: throw IOException("MediaStore output stream unavailable")
            val clearPending = ContentValues().apply {
                put(MediaStore.MediaColumns.IS_PENDING, 0)
                put(MediaStore.MediaColumns.DURATION, durationMs)
            }
            resolver.update(uri, clearPending, null, null)
        } catch (e: Exception) {
            runCatching { resolver.delete(uri, null, null) }
            intermediates.forEach { runCatching { it.delete() } }
            runCatching { if (workingFile != draftFile) workingFile.delete() }
            runCatching { draftFile.delete() }
            throw e
        }

        val mediaId = ContentUris.parseId(uri)
        val metadata = RecordingMetadata(
            mediaId = mediaId,
            title = baseName,
            formatName = outputFormat.name,
            qualityName = quality.name,
            sourceName = source.name,
            createdAtMillis = createdAt,
            durationMs = durationMs,
            deletedAtMillis = null,
            peaks = peaks,
            transcript = null,
            summary = null,
            aiProviderName = null,
            aiModelName = null,
            analyzedAtMillis = null,
            mp3Fallback = mp3Fallback,
            folderName = folderName?.takeIf { it.isNotBlank() }
        )
        updateMetadata { list -> list.filter { it.mediaId != mediaId } + metadata }
        intermediates.forEach { runCatching { it.delete() } }
        runCatching { if (workingFile != draftFile) workingFile.delete() }
        runCatching { draftFile.delete() }

        val row = queryRowById(mediaId)
        val item = if (row != null) {
            row.toItem(metadata)
        } else {
            RecordingItem(
                mediaId = mediaId,
                uri = uri,
                title = baseName,
                durationMs = durationMs,
                sizeBytes = sizeBytes,
                mimeType = outputFormat.mimeType,
                format = outputFormat,
                quality = quality,
                source = source,
                createdAtMillis = createdAt,
                deletedAtMillis = null,
                peaks = peaks,
                transcript = null,
                summary = null,
                aiProvider = null,
                aiModel = null,
                analyzedAtMillis = null,
                mp3Fallback = mp3Fallback,
                folderName = folderName?.takeIf { it.isNotBlank() }
            )
        }
        PublishResult(item = item, mp3Fallback = mp3Fallback)
    }

    private fun publishToSaf(
        tree: DocumentFile,
        workingFile: File,
        draftFile: File,
        intermediates: List<File>,
        displayName: String,
        outputFormat: AudioFormat,
        quality: QualityPreset,
        source: AudioSourceOption,
        durationMs: Long,
        peaks: List<Float>,
        folderName: String?,
        createdAt: Long,
        mp3Fallback: Boolean
    ): PublishResult {
        val cleanedFolder = folderName?.trim()?.takeIf { it.isNotBlank() }
        val parent = if (cleanedFolder == null) {
            tree
        } else {
            findOrCreateDirectory(tree, cleanedFolder) ?: tree
        }
        val createdFile = parent.createFile(outputFormat.mimeType, displayName)
            ?: throw IOException("Document create failed")
        val sizeBytes = workingFile.length()
        try {
            resolver.openOutputStream(createdFile.uri, "w")?.use { out ->
                workingFile.inputStream().use { input -> input.copyTo(out) }
            } ?: throw IOException("Document output stream unavailable")
        } catch (e: Exception) {
            runCatching { createdFile.delete() }
            intermediates.forEach { runCatching { it.delete() } }
            runCatching { if (workingFile != draftFile) workingFile.delete() }
            runCatching { draftFile.delete() }
            throw e
        }
        val mediaId = stableIdForUri(createdFile.uri)
        val baseName = displayName.substringBeforeLast('.', displayName)
        val metadata = RecordingMetadata(
            mediaId = mediaId,
            title = baseName,
            formatName = outputFormat.name,
            qualityName = quality.name,
            sourceName = source.name,
            createdAtMillis = createdAt,
            durationMs = durationMs,
            deletedAtMillis = null,
            peaks = peaks,
            transcript = null,
            summary = null,
            aiProviderName = null,
            aiModelName = null,
            analyzedAtMillis = null,
            mp3Fallback = mp3Fallback,
            folderName = cleanedFolder
        )
        updateMetadata { list -> list.filter { it.mediaId != mediaId } + metadata }
        intermediates.forEach { runCatching { it.delete() } }
        runCatching { if (workingFile != draftFile) workingFile.delete() }
        runCatching { draftFile.delete() }
        val item = RecordingItem(
            mediaId = mediaId,
            uri = createdFile.uri,
            title = baseName,
            durationMs = durationMs,
            sizeBytes = sizeBytes,
            mimeType = outputFormat.mimeType,
            format = outputFormat,
            quality = quality,
            source = source,
            createdAtMillis = createdAt,
            deletedAtMillis = null,
            peaks = peaks,
            transcript = null,
            summary = null,
            aiProvider = null,
            aiModel = null,
            analyzedAtMillis = null,
            mp3Fallback = mp3Fallback,
            folderName = cleanedFolder
        )
        return PublishResult(item = item, mp3Fallback = mp3Fallback)
    }

    private fun moveSafDocument(
        item: RecordingItem,
        targetDir: DocumentFile,
        newFolderName: String?,
        deletedAtMillis: Long?,
        applyDeletedAt: Boolean
    ): RecordingItem {
        val source = DocumentFile.fromSingleUri(appContext, item.uri) ?: return item
        val displayName = "${item.title}.${item.format.extension}"
        val dest = targetDir.createFile(item.mimeType.ifBlank { item.format.mimeType }, displayName) ?: return item
        try {
            resolver.openInputStream(item.uri)?.use { input ->
                resolver.openOutputStream(dest.uri, "w")?.use { output -> input.copyTo(output) }
                    ?: throw IOException("Document output stream unavailable")
            } ?: throw IOException("Document input stream unavailable")
        } catch (_: Exception) {
            runCatching { dest.delete() }
            return item
        }
        source.delete()
        val newId = stableIdForUri(dest.uri)
        updateMetadata { list ->
            val existing = list.firstOrNull { it.mediaId == item.mediaId }
            val updated = (existing ?: RecordingMetadata(mediaId = item.mediaId, title = item.title))
                .copy(
                    mediaId = newId,
                    folderName = newFolderName,
                    deletedAtMillis = if (applyDeletedAt) deletedAtMillis else existing?.deletedAtMillis
                )
            list.filter { it.mediaId != item.mediaId } + updated
        }
        return item.copy(
            mediaId = newId,
            uri = dest.uri,
            folderName = newFolderName,
            deletedAtMillis = if (applyDeletedAt) deletedAtMillis else item.deletedAtMillis
        )
    }

    suspend fun rename(item: RecordingItem, newTitle: String): RecordingItem = withContext(Dispatchers.IO) {
        val trimmed = newTitle.trim()
        val suffix = ".${item.format.extension}"
        val cleaned = (if (trimmed.endsWith(suffix, ignoreCase = true)) trimmed.dropLast(suffix.length) else trimmed)
            .ifBlank { item.title }
        val displayName = "$cleaned.${item.format.extension}"
        val customTree = customTreeDocument()
        if (customTree != null) {
            val doc = DocumentFile.fromSingleUri(appContext, item.uri)
            if (doc != null && doc.renameTo(displayName)) {
                val newUri = findFileByName(customTree, displayName)?.uri ?: doc.uri
                val newId = stableIdForUri(newUri)
                updateMetadata { list ->
                    list.map { entry ->
                        if (entry.mediaId == item.mediaId) entry.copy(mediaId = newId, title = cleaned) else entry
                    }
                }
                return@withContext loadAll().firstOrNull { it.mediaId == newId }
                    ?: item.copy(mediaId = newId, uri = newUri, title = cleaned)
            }
        }
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
        }
        runCatching { resolver.update(item.uri, values, null, null) }
        updateMetadata { list ->
            list.map { entry ->
                if (entry.mediaId == item.mediaId) entry.copy(title = cleaned) else entry
            }
        }
        loadAll().firstOrNull { it.mediaId == item.mediaId } ?: item.copy(title = cleaned)
    }

    suspend fun moveToTrash(item: RecordingItem): RecordingItem = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val customTree = customTreeDocument()
        if (customTree != null) {
            val bin = findOrCreateDirectory(customTree, "RecycleBin")
            if (bin != null) {
                return@withContext moveSafDocument(item, bin, item.folderName, now, true)
            }
        }
        moveRelativePath(item.uri, TRASH_RELATIVE_PATH)
        updateMetadata { list ->
            val existing = list.firstOrNull { it.mediaId == item.mediaId }
            val updated = (existing ?: RecordingMetadata(mediaId = item.mediaId, title = item.title))
                .copy(deletedAtMillis = now, title = item.title.ifBlank { existing?.title.orEmpty() })
            list.filter { it.mediaId != item.mediaId } + updated
        }
        item.copy(deletedAtMillis = now)
    }

    suspend fun restore(item: RecordingItem): RecordingItem = withContext(Dispatchers.IO) {
        val customTree = customTreeDocument()
        if (customTree != null) {
            val dir = if (item.folderName.isNullOrBlank()) {
                customTree
            } else {
                findOrCreateDirectory(customTree, item.folderName!!) ?: customTree
            }
            return@withContext moveSafDocument(item, dir, item.folderName, null, true)
        }
        moveRelativePath(item.uri, relativePathForFolder(item.folderName))
        updateMetadata { list ->
            list.map { entry ->
                if (entry.mediaId == item.mediaId) entry.copy(deletedAtMillis = null) else entry
            }
        }
        item.copy(deletedAtMillis = null)
    }

    suspend fun listFolders(): List<String> = withContext(Dispatchers.IO) {
        val stored = metadataStore.readFolders()
        val derived = loadAll().mapNotNull { it.folderName }
        (stored + derived)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
            .sortedBy { it.lowercase() }
    }

    suspend fun createFolder(name: String) = withContext(Dispatchers.IO) {
        metadataStore.addFolder(name)
    }

    suspend fun deleteFolder(name: String) = withContext(Dispatchers.IO) {
        loadAll()
            .filter { it.folderName.equals(name, ignoreCase = true) }
            .forEach { item -> moveToFolder(item, null) }
        metadataStore.removeFolder(name)
    }

    suspend fun renameFolder(oldName: String, newName: String) = withContext(Dispatchers.IO) {
        val cleaned = newName.trim()
        if (cleaned.isBlank() || cleaned.equals(oldName, ignoreCase = true)) return@withContext
        loadAll()
            .filter { it.folderName.equals(oldName, ignoreCase = true) }
            .forEach { item -> moveToFolder(item, cleaned) }
        metadataStore.renameFolder(oldName, cleaned)
        metadataStore.addFolder(cleaned)
    }

    suspend fun moveToFolder(item: RecordingItem, folderName: String?): RecordingItem =
        withContext(Dispatchers.IO) {
            val cleaned = folderName?.trim()?.takeIf { it.isNotBlank() }
            val targetMaxOrder = loadAll()
                .filter { other ->
                    other.mediaId != item.mediaId && if (cleaned == null) {
                        other.folderName.isNullOrBlank()
                    } else {
                        other.folderName.equals(cleaned, ignoreCase = true)
                    }
                }
                .maxOfOrNull { it.sortOrder } ?: 0L
            val appendOrder = targetMaxOrder + 1024L
            val customTree = customTreeDocument()
            if (customTree != null) {
                val dir = if (cleaned == null) {
                    customTree
                } else {
                    findOrCreateDirectory(customTree, cleaned) ?: customTree
                }
                val moved = moveSafDocument(item, dir, cleaned, null, false)
                updateMetadata { list ->
                    list.map { meta ->
                        if (meta.mediaId == item.mediaId) meta.copy(sortOrder = appendOrder) else meta
                    }
                }
                return@withContext moved.copy(sortOrder = appendOrder)
            }
            moveRelativePath(item.uri, relativePathForFolder(cleaned))
            updateMetadata { list ->
                val existing = list.firstOrNull { it.mediaId == item.mediaId }
                val updated = (existing ?: RecordingMetadata(mediaId = item.mediaId, title = item.title))
                    .copy(folderName = cleaned, sortOrder = appendOrder)
                list.filter { it.mediaId != item.mediaId } + updated
            }
            item.copy(folderName = cleaned, sortOrder = appendOrder)
        }

    suspend fun moveAndReorder(
        item: RecordingItem,
        folderName: String?,
        orderedIds: List<Long>
    ): RecordingItem = withContext(Dispatchers.IO) {
        val moved = moveToFolder(item, folderName)
        updateMetadata { list ->
            list.map { meta ->
                val index = orderedIds.indexOf(meta.mediaId)
                if (index >= 0) meta.copy(sortOrder = (index + 1) * 1024L) else meta
            }
        }
        val movedIndex = orderedIds.indexOf(item.mediaId).coerceAtLeast(0)
        moved.copy(sortOrder = (movedIndex + 1) * 1024L)
    }

    suspend fun deletePermanently(item: RecordingItem) = withContext(Dispatchers.IO) {
        deletePermanentlyInternal(item)
    }

    suspend fun emptyTrash(items: List<RecordingItem>) = withContext(Dispatchers.IO) {
        items.filter { it.isTrashed }.forEach { item -> deletePermanentlyInternal(item) }
    }

    suspend fun saveAiResult(
        mediaId: Long,
        provider: AiProviderType,
        model: String,
        transcript: String,
        summary: String,
        analyzedAtMillis: Long
    ) = withContext(Dispatchers.IO) {
        updateMetadata { list ->
            list.map { entry ->
                if (entry.mediaId == mediaId) {
                    entry.copy(
                        transcript = transcript,
                        summary = summary,
                        aiProviderName = provider.name,
                        aiModelName = model,
                        analyzedAtMillis = analyzedAtMillis
                    )
                } else entry
            }
        }
    }

    fun readBytes(uri: Uri): ByteArray {
        return resolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IOException("Input stream unavailable")
    }

    fun copyUriToFile(uri: Uri, destination: File): File {
        destination.parentFile?.mkdirs()
        resolver.openInputStream(uri)?.use { input ->
            destination.outputStream().use { output -> input.copyTo(output) }
        } ?: throw IOException("Input stream unavailable")
        return destination
    }

    fun shareIntent(item: RecordingItem): Intent {
        return Intent(Intent.ACTION_SEND).apply {
            type = item.mimeType.ifBlank { "audio/*" }
            putExtra(Intent.EXTRA_STREAM, item.uri)
            putExtra(Intent.EXTRA_SUBJECT, item.title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    suspend fun createBatchZip(items: List<RecordingItem>): File = withContext(Dispatchers.IO) {
        val dir = File(appContext.cacheDir, "shared").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date(System.currentTimeMillis()))
        val zipFile = File(dir, "FlameRecorderBatch_$stamp.zip")
        val usedNames = mutableSetOf<String>()
        ZipOutputStream(zipFile.outputStream()).use { zip ->
            items.forEach { item ->
                val baseName = item.title
                    .replace(Regex("[/\\\\:*?\"<>|]"), "_")
                    .trim()
                    .ifBlank { "recording" }
                val extension = item.extension.lowercase()
                var entryName = if (baseName.endsWith(".$extension", ignoreCase = true)) {
                    baseName
                } else {
                    "$baseName.$extension"
                }
                var suffix = 1
                while (!usedNames.add(entryName.lowercase())) {
                    entryName = "${baseName}_$suffix.$extension"
                    suffix++
                }
                zip.putNextEntry(ZipEntry(entryName))
                resolver.openInputStream(item.uri)?.use { input -> input.copyTo(zip) }
                zip.closeEntry()
            }
        }
        zipFile
    }

    private suspend fun loadItemsInternal(): List<RecordingItem> = loadAll()

    private suspend fun deletePermanentlyInternal(item: RecordingItem) {
        if (customTreeDocument() != null) {
            runCatching { DocumentFile.fromSingleUri(appContext, item.uri)?.delete() }
        } else {
            runCatching { resolver.delete(item.uri, null, null) }
        }
        updateMetadataBlocking { list -> list.filter { it.mediaId != item.mediaId } }
    }

    private fun moveRelativePath(uri: Uri, path: String) {
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.RELATIVE_PATH, path)
        }
        runCatching { resolver.update(uri, values, null, null) }
    }

    private fun updateMetadata(transform: (List<RecordingMetadata>) -> List<RecordingMetadata>) {
        val current = metadataStore.readAll()
        metadataStore.writeAll(transform(current))
    }

    private fun updateMetadataBlocking(transform: (List<RecordingMetadata>) -> List<RecordingMetadata>) {
        updateMetadata(transform)
    }

    private fun collectionUri(): Uri =
        MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)

    private fun queryRows(): List<MediaRow> {
        val projection = arrayOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.MediaColumns.DURATION,
            MediaStore.MediaColumns.SIZE,
            MediaStore.MediaColumns.MIME_TYPE,
            MediaStore.MediaColumns.DATE_ADDED,
            MediaStore.MediaColumns.RELATIVE_PATH
        )
        val rows = mutableListOf<MediaRow>()
        resolver.query(
            collectionUri(),
            projection,
            "${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?",
            arrayOf("$MUSIC_RELATIVE_PATH%"),
            "${MediaStore.MediaColumns.DATE_ADDED} DESC"
        )?.use { cursor ->
            val idIndex = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
            val nameIndex = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
            val durationIndex = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DURATION)
            val sizeIndex = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)
            val mimeIndex = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.MIME_TYPE)
            val dateIndex = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_ADDED)
            val pathIndex = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.RELATIVE_PATH)
            while (cursor.moveToNext()) {
                val id = cursor.getLong(idIndex)
                val relativePath = cursor.getString(pathIndex).orEmpty()
                if (!relativePath.startsWith(MUSIC_RELATIVE_PATH)) continue
                rows.add(
                    MediaRow(
                        mediaId = id,
                        uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id),
                        displayName = cursor.getString(nameIndex).orEmpty(),
                        durationMs = cursor.getLong(durationIndex),
                        sizeBytes = cursor.getLong(sizeIndex),
                        mimeType = cursor.getString(mimeIndex).orEmpty(),
                        dateAddedSeconds = cursor.getLong(dateIndex),
                        relativePath = relativePath
                    )
                )
            }
        }
        return rows
    }

    private fun queryRowById(mediaId: Long): MediaRow? {
        val projection = arrayOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.MediaColumns.DURATION,
            MediaStore.MediaColumns.SIZE,
            MediaStore.MediaColumns.MIME_TYPE,
            MediaStore.MediaColumns.DATE_ADDED,
            MediaStore.MediaColumns.RELATIVE_PATH
        )
        resolver.query(
            ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, mediaId),
            projection,
            null,
            null,
            null
        )?.use { cursor ->
            if (!cursor.moveToFirst()) return null
            val nameIndex = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
            val durationIndex = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DURATION)
            val sizeIndex = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)
            val mimeIndex = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.MIME_TYPE)
            val dateIndex = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_ADDED)
            val pathIndex = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.RELATIVE_PATH)
            return MediaRow(
                mediaId = mediaId,
                uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, mediaId),
                displayName = cursor.getString(nameIndex).orEmpty(),
                durationMs = cursor.getLong(durationIndex),
                sizeBytes = cursor.getLong(sizeIndex),
                mimeType = cursor.getString(mimeIndex).orEmpty(),
                dateAddedSeconds = cursor.getLong(dateIndex),
                relativePath = cursor.getString(pathIndex).orEmpty()
            )
        }
        return null
    }

    private fun MediaRow.toItem(metadata: RecordingMetadata?): RecordingItem {
        val format = metadata?.formatName?.let { runCatching { AudioFormat.valueOf(it) }.getOrNull() }
            ?: AudioFormat.fromMimeOrExtension(mimeType, displayName)
        val baseTitle = displayName.substringBeforeLast('.', displayName)
        return RecordingItem(
            mediaId = mediaId,
            uri = uri,
            title = metadata?.title?.takeIf { it.isNotBlank() } ?: baseTitle,
            durationMs = if (durationMs > 0L) durationMs else (metadata?.durationMs ?: 0L),
            sizeBytes = sizeBytes,
            mimeType = mimeType.ifBlank { format.mimeType },
            format = format,
            quality = metadata?.qualityName?.let { runCatching { QualityPreset.valueOf(it) }.getOrNull() },
            source = metadata?.sourceName?.let { runCatching { AudioSourceOption.valueOf(it) }.getOrNull() },
            createdAtMillis = metadata?.createdAtMillis?.takeIf { it > 0L } ?: (dateAddedSeconds * 1000L),
            deletedAtMillis = metadata?.deletedAtMillis,
            peaks = metadata?.peaks.orEmpty(),
            transcript = metadata?.transcript,
            summary = metadata?.summary,
            aiProvider = metadata?.aiProviderName?.let { runCatching { AiProviderType.valueOf(it) }.getOrNull() },
            aiModel = metadata?.aiModelName,
            analyzedAtMillis = metadata?.analyzedAtMillis,
            mp3Fallback = metadata?.mp3Fallback ?: false,
            folderName = metadata?.folderName ?: deriveFolderName(relativePath),
            sortOrder = metadata?.sortOrder ?: 0L
        )
    }

    private fun relativePathForFolder(folderName: String?): String {
        val cleaned = folderName?.trim()?.takeIf { it.isNotBlank() } ?: return MUSIC_RELATIVE_PATH
        return "$MUSIC_RELATIVE_PATH/$cleaned"
    }

    private fun deriveFolderName(relativePath: String): String? {
        val prefix = "$MUSIC_RELATIVE_PATH/"
        if (!relativePath.startsWith(prefix)) return null
        val remainder = relativePath.removePrefix(prefix)
        val segment = remainder.substringBefore("/").trim()
        if (segment.isBlank() || segment.equals("RecycleBin", ignoreCase = true)) return null
        return segment
    }

    companion object {
        const val MUSIC_RELATIVE_PATH = "Music/FlameRecorder"
        const val TRASH_RELATIVE_PATH = "Music/FlameRecorder/RecycleBin"
        const val TRASH_RETENTION_MS = 30L * 24L * 60L * 60L * 1000L
    }
}
