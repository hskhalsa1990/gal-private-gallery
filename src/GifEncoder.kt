package com.gal.util

import java.io.ByteArrayOutputStream

/**
 * Minimal animated GIF89a encoder. Pixels map to a fixed 256-colour 3-3-2 RGB palette, so there
 * is no per-image palette analysis. Expect visible banding in smooth gradients; no dithering.
 */
object GifEncoder {
    private const val MIN_CODE_SIZE = 8
    private const val CLEAR = 1 shl MIN_CODE_SIZE
    private const val EOI = CLEAR + 1
    private const val MAX_CODE = 4096

    /** Maps an ARGB pixel to a palette index: 3 bits red, 3 bits green, 2 bits blue. */
    fun index(argb: Int): Byte {
        val r = (argb shr 16) and 0xFF
        val g = (argb shr 8) and 0xFF
        val b = argb and 0xFF
        return (((r shr 5) shl 5) or ((g shr 5) shl 2) or (b shr 6)).toByte()
    }

    fun quantize(argb: IntArray): ByteArray = ByteArray(argb.size) { index(argb[it]) }

    private fun palette(): ByteArray = ByteArray(256 * 3) { i ->
        val entry = i / 3
        val channel = i % 3
        val level = when (channel) {
            0 -> ((entry shr 5) and 7) * 255 / 7
            1 -> ((entry shr 2) and 7) * 255 / 7
            else -> (entry and 3) * 255 / 3
        }
        level.toByte()
    }

    /**
     * @param frames each frame as palette indices, width*height bytes, row by row.
     * @param delayMs time each frame is shown, rounded to 10 ms.
     */
    fun encode(width: Int, height: Int, delayMs: Int, frames: List<ByteArray>): ByteArray {
        require(width in 1..0xFFFF && height in 1..0xFFFF) { "bad size" }
        require(frames.isNotEmpty()) { "no frames" }
        val out = ByteArrayOutputStream()
        out.write("GIF89a".toByteArray(Charsets.US_ASCII))
        le16(out, width)
        le16(out, height)
        out.write(0xF7) // global colour table present, 256 entries
        out.write(0)    // background colour index
        out.write(0)    // pixel aspect ratio
        out.write(palette())

        // NETSCAPE2.0 extension: loop forever.
        out.write(byteArrayOf(0x21, 0xFF.toByte(), 0x0B))
        out.write("NETSCAPE2.0".toByteArray(Charsets.US_ASCII))
        out.write(byteArrayOf(0x03, 0x01, 0x00, 0x00, 0x00))

        val delay = (delayMs / 10).coerceIn(1, 0xFFFF)
        for (frame in frames) {
            require(frame.size == width * height) { "frame size mismatch" }
            // Graphic control extension: delay, no disposal, no transparency.
            out.write(byteArrayOf(0x21, 0xF9.toByte(), 0x04, 0x00))
            le16(out, delay)
            out.write(byteArrayOf(0x00, 0x00))
            // Image descriptor covering the whole canvas.
            out.write(0x2C)
            le16(out, 0); le16(out, 0)
            le16(out, width); le16(out, height)
            out.write(0)
            out.write(MIN_CODE_SIZE)
            writeSubBlocks(out, lzw(frame))
        }
        out.write(0x3B)
        return out.toByteArray()
    }

    private fun le16(out: ByteArrayOutputStream, v: Int) {
        out.write(v and 0xFF)
        out.write((v shr 8) and 0xFF)
    }

    private fun writeSubBlocks(out: ByteArrayOutputStream, data: ByteArray) {
        var pos = 0
        while (pos < data.size) {
            val n = minOf(255, data.size - pos)
            out.write(n)
            out.write(data, pos, n)
            pos += n
        }
        out.write(0)
    }

    /** GIF-flavoured LZW: codes are packed least-significant bit first. */
    internal fun lzw(indices: ByteArray): ByteArray {
        val w = BitWriter()
        val dict = HashMap<Int, Int>()
        var codeSize = MIN_CODE_SIZE + 1
        var next = EOI + 1
        w.write(CLEAR, codeSize)
        if (indices.isEmpty()) {
            w.write(EOI, codeSize)
            return w.finish()
        }
        var prefix = indices[0].toInt() and 0xFF
        for (i in 1 until indices.size) {
            val k = indices[i].toInt() and 0xFF
            val key = (prefix shl 8) or k
            val found = dict[key]
            if (found != null) {
                prefix = found
                continue
            }
            w.write(prefix, codeSize)
            if (next < MAX_CODE) {
                dict[key] = next
                next++
                if (next > (1 shl codeSize) - 1 && codeSize < 12) codeSize++
            } else {
                w.write(CLEAR, codeSize)
                dict.clear()
                next = EOI + 1
                codeSize = MIN_CODE_SIZE + 1
            }
            prefix = k
        }
        w.write(prefix, codeSize)
        w.write(EOI, codeSize)
        return w.finish()
    }

    private class BitWriter {
        private val out = ByteArrayOutputStream()
        private var buffer = 0
        private var bits = 0

        fun write(code: Int, size: Int) {
            buffer = buffer or (code shl bits)
            bits += size
            while (bits >= 8) {
                out.write(buffer and 0xFF)
                buffer = buffer ushr 8
                bits -= 8
            }
        }

        fun finish(): ByteArray {
            if (bits > 0) out.write(buffer and 0xFF)
            buffer = 0
            bits = 0
            return out.toByteArray()
        }
    }
}
