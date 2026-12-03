package com.aurvyon.os.runtime

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.nio.ByteOrder

class XwdFrameDecoderTest {
    @Test
    fun decodesLittleEndianXvfbRgbaPixels() {
        val bytes = xwd(
            width = 2,
            height = 1,
            pixels = byteArrayOf(
                0x00, 0x00, 0xff.toByte(), 0x00, // red in 0x00RRGGBB layout
                0x00, 0xff.toByte(), 0x00, 0x00  // green
            )
        )
        val frame = XwdFrameDecoder.decode(bytes)
        assertEquals(2, frame.width)
        assertEquals(1, frame.height)
        assertArrayEquals(
            byteArrayOf(
                0xff.toByte(), 0x00, 0x00, 0xff.toByte(),
                0x00, 0xff.toByte(), 0x00, 0xff.toByte()
            ),
            frame.rgba
        )
    }

    @Test
    fun rejectsIncompleteFramebuffer() {
        assertThrows(IllegalArgumentException::class.java) {
            XwdFrameDecoder.decode(ByteArray(99))
        }
    }

    private fun xwd(width: Int, height: Int, pixels: ByteArray): ByteArray {
        val header = ByteArray(100)
        fun put(index: Int, value: Int) {
            val offset = index * 4
            header[offset] = value.toByte()
            header[offset + 1] = (value ushr 8).toByte()
            header[offset + 2] = (value ushr 16).toByte()
            header[offset + 3] = (value ushr 24).toByte()
        }
        put(0, 100) // header size
        put(1, 7) // XWD version
        put(2, 2) // ZPixmap
        put(3, 24) // depth
        put(4, width)
        put(5, height)
        put(7, 0) // x offset
        put(7, 0)
        put(8, 32) // bitmap unit
        put(9, 0)
        put(10, 32)
        put(11, 32) // bits per pixel
        put(12, width * 4)
        put(13, 4) // TrueColor
        put(14, 0x00ff0000)
        put(15, 0x0000ff00)
        put(16, 0x000000ff)
        put(17, 8)
        put(18, 256)
        put(19, 0)
        put(20, width)
        put(21, height)
        put(22, 0)
        put(23, 0)
        put(24, 0)
        return header + pixels
    }
}
