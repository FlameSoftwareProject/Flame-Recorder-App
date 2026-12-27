package app.flameproject.recorder.audio

import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Minimal 16-bit PCM WAV header handling for captured and decoded audio.
 */
object WavFile {

    data class Info(
        val sampleRate: Int,
        val channels: Int,
        val dataOffset: Long,
        val dataBytes: Long
    )

    fun headerBytes(sampleRate: Int, channels: Int, dataSize: Long): ByteArray {
        val buffer = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        buffer.put("RIFF".toByteArray(Charsets.US_ASCII))
        buffer.putInt((36 + dataSize).toInt())
        buffer.put("WAVE".toByteArray(Charsets.US_ASCII))
        buffer.put("fmt ".toByteArray(Charsets.US_ASCII))
        buffer.putInt(16)
        buffer.putShort(1)
        buffer.putShort(channels.toShort())
        buffer.putInt(sampleRate)
        buffer.putInt(sampleRate * channels * 2)
        buffer.putShort((channels * 2).toShort())
        buffer.putShort(16)
        buffer.put("data".toByteArray(Charsets.US_ASCII))
        buffer.putInt(dataSize.toInt())
        return buffer.array()
    }

    /**
     * Writes a placeholder header that [finalizeHeader] patches after recording stops.
     */
    fun writePlaceholderHeader(file: File, sampleRate: Int, channels: Int) {
        file.parentFile?.mkdirs()
        file.outputStream().use { out ->
            out.write(headerBytes(sampleRate, channels, 0L))
        }
    }

    /**
     * Patches RIFF and data chunk sizes to match the finalized file length.
     */
    fun finalizeHeader(file: File) {
        if (!file.exists() || file.length() < 44L) return
        val dataSize = file.length() - 44L
        RandomAccessFile(file, "rw").use { raf ->
            raf.seek(4)
            raf.writeInt(Integer.reverseBytes((36 + dataSize).toInt()))
            raf.seek(40)
            raf.writeInt(Integer.reverseBytes(dataSize.toInt()))
        }
    }

    /**
     * Reads format fields and the data chunk location from a WAV file.
     */
    fun readInfo(file: File): Info {
        val bytes = file.readBytes()
        require(bytes.size >= 44) { "WAV file is too small" }
        val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        require(String(bytes, 0, 4, Charsets.US_ASCII) == "RIFF") { "Missing RIFF header" }
        var offset = 12
        var sampleRate = 44100
        var channels = 1
        var dataOffset = -1L
        var dataBytes = 0L
        while (offset + 8 <= bytes.size) {
            val chunkId = String(bytes, offset, 4, Charsets.US_ASCII)
            val chunkSize = buffer.getInt(offset + 4).toLong()
            when (chunkId) {
                "fmt " -> {
                    channels = buffer.getShort(offset + 10).toInt()
                    sampleRate = buffer.getInt(offset + 12)
                }
                "data" -> {
                    dataOffset = (offset + 8).toLong()
                    dataBytes = chunkSize
                }
            }
            if (dataOffset >= 0) break
            offset += (8L + chunkSize + (chunkSize % 2L)).toInt()
        }
        if (dataOffset < 0) {
            dataOffset = 44L
            dataBytes = (bytes.size - 44).toLong()
        }
        return Info(
            sampleRate = sampleRate.coerceAtLeast(8000),
            channels = channels.coerceIn(1, 2),
            dataOffset = dataOffset,
            dataBytes = dataBytes.coerceAtLeast(0L)
        )
    }
}
