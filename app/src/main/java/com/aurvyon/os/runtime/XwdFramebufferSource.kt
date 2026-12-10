package com.aurvyon.os.runtime

import java.io.File
import java.io.FileInputStream
import java.util.Arrays

/** Reads Xvfb's live, memory-mapped XWD screen file from the Debian rootfs. */
internal class XwdFramebufferSource(private val framebufferFile: File) {
    private var previousSnapshotHash: Int? = null
    private var snapshotBuffer: ByteArray? = null
    private var rgbaBuffer: ByteArray? = null

    @Synchronized
    fun readLatest(): XwdFrameDecoder.Frame? {
        if (!framebufferFile.isFile) return null
        val length = framebufferFile.length()
        if (length !in 100L..20_000_000L) return null
        return runCatching {
            val snapshot = FileInputStream(framebufferFile).use { input ->
                val bytes = snapshotBuffer?.takeIf { it.size == length.toInt() } ?: ByteArray(length.toInt())
                snapshotBuffer = bytes
                var offset = 0
                while (offset < bytes.size) {
                    val count = input.read(bytes, offset, bytes.size - offset)
                    if (count < 0) break
                    offset += count
                }
                if (offset != bytes.size) return null
                bytes
            }
            val snapshotHash = Arrays.hashCode(snapshot)
            if (previousSnapshotHash == snapshotHash) return null
            previousSnapshotHash = snapshotHash
            val frame = XwdFrameDecoder.decode(snapshot, rgbaBuffer)
            rgbaBuffer = frame.rgba
            frame
        }.getOrNull()
    }
}
