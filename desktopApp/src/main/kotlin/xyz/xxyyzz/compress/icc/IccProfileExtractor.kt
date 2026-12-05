package xyz.xxyyzz.compress.icc

import xyz.xxyyzz.compress.native.NativeBridge
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.InflaterInputStream

/**
 * Extract ICC profiles from common image containers (PNG iCCP / JPEG APP2 / WebP ICCP).
 */
class IccProfileExtractor {
    private val nativeBridge by lazy { NativeBridge }

    fun extract(file: File): ByteArray? {
        if (!file.isFile) return null
        val bytes = file.readBytes()
        return when (file.extension.lowercase()) {
            "webp" -> nativeBridge.extractWebpIcc(bytes)
            "png" -> extractPngIcc(bytes)
            "jpg", "jpeg" -> extractJpegIcc(bytes)
            else -> null
        }
    }

    private fun extractPngIcc(data: ByteArray): ByteArray? {
        if (data.size < 8) return null
        val sig = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
        if (!data.copyOfRange(0, 8).contentEquals(sig)) return null

        var offset = 8
        while (offset + 12 <= data.size) {
            val length = readInt32(data, offset)
            if (length < 0 || offset + 12 + length > data.size) return null
            val type = String(data, offset + 4, 4, Charsets.US_ASCII)
            val chunkStart = offset + 8
            if (type == "iCCP") {
                var nameEnd = chunkStart
                while (nameEnd < chunkStart + length && data[nameEnd] != 0.toByte()) {
                    nameEnd++
                }
                if (nameEnd >= chunkStart + length) return null
                val compression = data[nameEnd + 1].toInt() and 0xff
                if (compression != 0) return null
                val compressed = data.copyOfRange(nameEnd + 2, chunkStart + length)
                return inflate(compressed)
            }
            if (type == "IEND") return null
            offset += 12 + length
        }
        return null
    }

    private fun extractJpegIcc(data: ByteArray): ByteArray? {
        if (data.size < 4 || data[0] != 0xFF.toByte() || data[1] != 0xD8.toByte()) return null

        val parts = sortedMapOf<Int, ByteArray>()
        var totalChunks = -1
        var offset = 2
        while (offset + 4 <= data.size) {
            if (data[offset] != 0xFF.toByte()) break
            val marker = data[offset + 1].toInt() and 0xff
            if (marker == 0xD9 || marker == 0xDA) break
            if (marker == 0x00 || marker == 0x01 || marker in 0xD0..0xD7) {
                offset += 2
                continue
            }
            if (offset + 4 > data.size) break
            val segLen = ((data[offset + 2].toInt() and 0xff) shl 8) or (data[offset + 3].toInt() and 0xff)
            if (segLen < 2 || offset + 2 + segLen > data.size) break
            val segStart = offset + 4
            val segEnd = offset + 2 + segLen
            if (marker == 0xE2) {
                val header = "ICC_PROFILE"
                if (segEnd - segStart >= header.length + 2) {
                    val tag = String(data, segStart, header.length, Charsets.US_ASCII)
                    if (tag == header && data[segStart + header.length] == 0.toByte()) {
                        val seq = data[segStart + header.length + 1].toInt() and 0xff
                        val count = data[segStart + header.length + 2].toInt() and 0xff
                        if (totalChunks < 0) totalChunks = count
                        parts[seq] = data.copyOfRange(segStart + header.length + 3, segEnd)
                    }
                }
            }
            offset = segEnd
        }
        if (parts.isEmpty()) return null
        val out = ByteArrayOutputStream()
        for (i in 1..(if (totalChunks > 0) totalChunks else parts.keys.maxOrNull() ?: 0)) {
            out.write(parts[i] ?: return null)
        }
        return out.toByteArray()
    }

    private fun inflate(compressed: ByteArray): ByteArray? = runCatching {
        InflaterInputStream(ByteArrayInputStream(compressed)).use { it.readBytes() }
    }.getOrNull()

    private fun readInt32(data: ByteArray, offset: Int): Int =
        ((data[offset].toInt() and 0xff) shl 24) or
            ((data[offset + 1].toInt() and 0xff) shl 16) or
            ((data[offset + 2].toInt() and 0xff) shl 8) or
            (data[offset + 3].toInt() and 0xff)
}
