package com.aurvyon.os.runtime

import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DirectWaylandRuntimeTest {
    @Test
    fun preparesPrivateHostDirectoryAndDebianBindTarget() {
        val base = Files.createTempDirectory("aurvyon-wayland-test").toFile()
        try {
            val appFiles = File(base, "app-files").apply { mkdirs() }
            val rootfs = File(base, "rootfs").apply { mkdirs() }
            File(rootfs, "tmp").mkdirs()

            val paths = DirectWaylandRuntime.prepare(appFiles, rootfs, "aurvyon")

            assertTrue(paths.hostDirectory.isDirectory)
            assertTrue(paths.hostDirectory.canonicalPath.startsWith(appFiles.canonicalPath))
            assertTrue(File(rootfs, "tmp/aurvyon-wayland").isDirectory)
            assertEquals("/tmp/aurvyon-wayland", paths.guestDirectory)
            assertEquals("wayland-0", paths.waylandDisplay)
            assertEquals(
                listOf("--custom-bind", "${paths.hostDirectory.absolutePath}:/tmp/aurvyon-wayland"),
                paths.prootLoginArguments
            )
            assertEquals("/tmp/aurvyon-wayland", paths.guestEnvironment["XDG_RUNTIME_DIR"])
            assertEquals("wayland-0", paths.guestEnvironment["WAYLAND_DISPLAY"])
            assertEquals("wayland", paths.guestEnvironment["XDG_SESSION_TYPE"])
        } finally {
            base.deleteRecursively()
        }
    }

    @Test
    fun rejectsSymbolicLinkAsDebianTmp() {
        val base = Files.createTempDirectory("aurvyon-wayland-link-test").toFile()
        try {
            val appFiles = File(base, "app-files").apply { mkdirs() }
            val rootfs = File(base, "rootfs").apply { mkdirs() }
            val outside = File(base, "outside").apply { mkdirs() }
            Files.createSymbolicLink(File(rootfs, "tmp").toPath(), outside.toPath())

            val failure = runCatching {
                DirectWaylandRuntime.prepare(appFiles, rootfs, "aurvyon")
            }.exceptionOrNull()

            assertTrue(failure is IllegalArgumentException)
            assertFalse(File(outside, "aurvyon-wayland").exists())
        } finally {
            base.deleteRecursively()
        }
    }
}
