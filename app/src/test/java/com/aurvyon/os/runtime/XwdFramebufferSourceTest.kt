package com.aurvyon.os.runtime

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.File

class XwdFramebufferSourceTest {
    @Test
    fun missingFramebufferReturnsNull() {
        val file = File.createTempFile("aurvyon-xwd", ".xwd")
        try {
            file.delete()
            assertNull(XwdFramebufferSource(file).readLatest())
        } finally {
            file.delete()
        }
    }

    @Test
    fun incompleteFramebufferIsIgnoredUntilNextFrame() {
        val file = File.createTempFile("aurvyon-xwd", ".xwd")
        try {
            file.writeBytes(ByteArray(99))
            assertNull(XwdFramebufferSource(file).readLatest())
        } finally {
            file.delete()
        }
    }
}
