package com.aurvyon.os.runtime

import java.nio.ByteOrder

/**
 * Decodes the live XWD framebuffer exported by Xvfb -fbdir into RGBA8888.
 *
 * This is the first transport-independent piece of AURVYON's no-VNC display
 * path: an Android SurfaceView can render the returned pixels directly.
 */
internal object XwdFrameDecoder {
    data class Frame(val width: Int, val height: Int, val rgba: ByteArray)

    private const val HEADER_BYTES = 100
    private const val MAX_WIDTH = 2560
    private const val MAX_HEIGHT = 1600
    private const val MAX_PIXELS = 4_096_000

    fun decode(file: ByteArray, reusableRgba: ByteArray? = null): Frame {
        require(file.size >= HEADER_BYTES) { "XWD framebuffer header is incomplete." }

        val littleVersion = intAt(file, 4, ByteOrder.LITTLE_ENDIAN)
        val order = when (littleVersion) {
            7 -> ByteOrder.LITTLE_ENDIAN
            else -> {
                require(intAt(file, 4, ByteOrder.BIG_ENDIAN) == 7) {
                    "Unsupported XWD file version."
                }
                ByteOrder.BIG_ENDIAN
            }
        }

        val headerSize = intAt(file, 0, order)
        val format = intAt(file, 8, order)
        val depth = intAt(file, 12, order)
        val width = intAt(file, 16, order)
        val height = intAt(file, 20, order)
        val byteOrder = intAt(file, 28, order)
        val bitsPerPixel = intAt(file, 44, order)
        val bytesPerLine = intAt(file, 48, order)
        val redMask = intAt(file, 56, order).toLong() and 0xffff_ffffL
        val greenMask = intAt(file, 60, order).toLong() and 0xffff_ffffL
        val blueMask = intAt(file, 64, order).toLong() and 0xffff_ffffL
        val colorCount = intAt(file, 76, order)

        require(format == 2) { "Only ZPixmap XWD framebuffers are supported." }
        require(depth in 15..32 && bitsPerPixel in setOf(16, 24, 32)) {
            "Unsupported XWD pixel format ($depth-bit depth, $bitsPerPixel bits per pixel)."
        }
        require(width in 1..MAX_WIDTH && height in 1..MAX_HEIGHT &&
            width.toLong() * height <= MAX_PIXELS) {
            "XWD framebuffer dimensions exceed the safe display limit."
        }
        require(byteOrder == 0 || byteOrder == 1) { "Invalid XWD pixel byte order." }
        require(headerSize in HEADER_BYTES..1_048_576 && colorCount in 0..65_536) {
            "Invalid XWD header or color table."
        }

        val bytesPerPixel = (bitsPerPixel + 7) / 8
        require(bytesPerLine >= width * bytesPerPixel) { "Invalid XWD scanline stride." }
        val pixelOffset = headerSize.toLong() + colorCount.toLong() * 12L
        val requiredEnd = pixelOffset + bytesPerLine.toLong() * height
        require(pixelOffset >= HEADER_BYTES && requiredEnd <= file.size.toLong()) {
            "XWD framebuffer pixel data is incomplete."
        }
        require(redMask != 0L && greenMask != 0L && blueMask != 0L) {
            "XWD framebuffer has no RGB visual masks."
        }

        val rgbaSize = width * height * 4
        val rgba = reusableRgba?.takeIf { it.size == rgbaSize } ?: ByteArray(rgbaSize)
        val pixelLittleEndian = byteOrder == 0
        var out = 0
        val base = pixelOffset.toInt()
        for (y in 0 until height) {
            var input = base + y * bytesPerLine
            for (x in 0 until width) {
                var pixel = 0L
                if (pixelLittleEndian) {
                    for (b in 0 until bytesPerPixel) {
                        pixel = pixel or ((file[input + b].toLong() and 0xffL) shl (8 * b))
                    }
                } else {
                    for (b in 0 until bytesPerPixel) {
                        pixel = (pixel shl 8) or (file[input + b].toLong() and 0xffL)
                    }
                }
                input += bytesPerPixel
                rgba[out++] = channel(pixel, redMask).toByte()
                rgba[out++] = channel(pixel, greenMask).toByte()
                rgba[out++] = channel(pixel, blueMask).toByte()
                rgba[out++] = 0xff.toByte()
            }
        }
        return Frame(width, height, rgba)
    }

    private fun channel(pixel: Long, mask: Long): Int {
        val shift = java.lang.Long.numberOfTrailingZeros(mask)
        val maximum = mask ushr shift
        val value = (pixel and mask) ushr shift
        return ((value * 255L + maximum / 2L) / maximum).toInt().coerceIn(0, 255)
    }

    private fun intAt(bytes: ByteArray, offset: Int, order: ByteOrder): Int {
        require(offset >= 0 && offset + 4 <= bytes.size) { "XWD header is truncated." }
        val a = bytes[offset].toInt() and 0xff
        val b = bytes[offset + 1].toInt() and 0xff
        val c = bytes[offset + 2].toInt() and 0xff
        val d = bytes[offset + 3].toInt() and 0xff
        return if (order == ByteOrder.LITTLE_ENDIAN) {
            a or (b shl 8) or (c shl 16) or (d shl 24)
        } else {
            (a shl 24) or (b shl 16) or (c shl 8) or d
        }
    }
}
