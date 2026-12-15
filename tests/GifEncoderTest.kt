package com.gal.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import kotlin.random.Random

class GifEncoderTest {

    /** Test-only LZW decoder, used to check that the encoder's output round-trips. */
    private fun lzwDecode(data: ByteArray, minCodeSize: Int = 8): ByteArray {
        val clear = 1 shl minCodeSize
        val eoi = clear + 1
        var codeSize = minCodeSize + 1
        var table = ArrayList<ByteArray>()
        fun reset() {
            table = ArrayList()
            for (i in 0 until clear) table.add(byteArrayOf(i.toByte()))
            table.add(ByteArray(0))
            table.add(ByteArray(0))
        }
        reset()
        var bitPos = 0
        fun read(): Int {
            var code = 0
            for (b in 0 until codeSize) {
                val byteIndex = bitPos shr 3
                if (byteIndex >= data.size) return eoi
                val bit = (data[byteIndex].toInt() shr (bitPos and 7)) and 1
                code = code or (bit shl b)
                bitPos++
            }
            return code
        }
        val out = ByteArrayOutputStream()
        var prev: ByteArray? = null
        while (true) {
            val code = read()
            if (code == eoi) break
            if (code == clear) {
                reset()
                codeSize = minCodeSize + 1
                prev = null
                continue
            }
            val entry = when {
                code < table.size -> table[code]
                prev != null -> prev + prev[0]
                else -> error("bad code $code")
            }
            out.write(entry)
            if (prev != null) {
                table.add(prev + entry[0])
                if (table.size + 1 >= (1 shl codeSize) && codeSize < 12) codeSize++
            }
            prev = entry
        }
        return out.toByteArray()
    }

    @Test fun lzwRoundTripsShortInput() {
        val input = byteArrayOf(1, 2, 3, 1, 2, 3, 1, 2, 3, 3, 3, 3)
        assertEquals(input.toList(), lzwDecode(GifEncoder.lzw(input)).toList())
    }

    @Test fun lzwRoundTripsLongInputThatForcesTableReset() {
        val rnd = Random(42)
        val input = ByteArray(40_000) { rnd.nextInt(8).toByte() }
        assertEquals(input.toList(), lzwDecode(GifEncoder.lzw(input)).toList())
    }

    @Test fun fileHasGifHeaderSizeAndTrailer() {
        val frame = ByteArray(4 * 3) { (it % 8).toByte() }
        val gif = GifEncoder.encode(4, 3, 500, listOf(frame))
        assertEquals("GIF89a", String(gif, 0, 6, Charsets.US_ASCII))
        assertEquals(4, gif[6].toInt() and 0xFF)
        assertEquals(0, gif[7].toInt())
        assertEquals(3, gif[8].toInt() and 0xFF)
        assertEquals(0x3B.toByte(), gif.last())
    }

    @Test fun moreFramesMakeALargerFile() {
        val frame = ByteArray(16 * 16) { (it % 8).toByte() }
        val one = GifEncoder.encode(16, 16, 500, listOf(frame))
        val three = GifEncoder.encode(16, 16, 500, listOf(frame, frame, frame))
        assertTrue(three.size > one.size)
    }

    @Test fun paletteIndexCoversPrimaryColours() {
        assertEquals(0b11100000.toByte(), GifEncoder.index(0xFFFF0000.toInt()))
        assertEquals(0b00011100.toByte(), GifEncoder.index(0xFF00FF00.toInt()))
        assertEquals(0b00000011.toByte(), GifEncoder.index(0xFF0000FF.toInt()))
    }
}
