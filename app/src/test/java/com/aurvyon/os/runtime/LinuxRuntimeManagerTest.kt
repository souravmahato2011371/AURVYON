package com.aurvyon.os.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class LinuxRuntimeManagerTest {
    @Test
    fun acceptsNormalLinuxUsernames() {
        assertTrue(LinuxRuntimeManager.validateUsername("sourav").isValid)
        assertTrue(LinuxRuntimeManager.validateUsername("linux_user").isValid)
        assertTrue(LinuxRuntimeManager.validateUsername("_workstation").isValid)
    }

    @Test
    fun rejectsRootAndReservedAccounts() {
        assertFalse(LinuxRuntimeManager.validateUsername("root").isValid)
        assertFalse(LinuxRuntimeManager.validateUsername("www-data").isValid)
        assertFalse(LinuxRuntimeManager.validateUsername("nobody").isValid)
    }

    @Test
    fun rejectsUnsafeUsernameFormats() {
        assertFalse(LinuxRuntimeManager.validateUsername("").isValid)
        assertFalse(LinuxRuntimeManager.validateUsername("UpperCase").isValid)
        assertFalse(LinuxRuntimeManager.validateUsername("name/../../tmp").isValid)
        assertFalse(LinuxRuntimeManager.validateUsername("1user").isValid)
        assertFalse(LinuxRuntimeManager.validateUsername("a".repeat(33)).isValid)
    }

    @Test
    fun emptyProotScaffoldingDoesNotBlockFreshInstall() {
        val files = Files.createTempDirectory("aurvyon-linux-empty").toFile()
        try {
            File(files, "linux/usr/var/lib/pr/containers").mkdirs()
            File(files, "linux/usr/var/lib/pr/dlcache").mkdirs()
            assertEquals(
                LinuxInstallStatus.NOT_INSTALLED,
                LinuxRuntimeManager.inspect(files).status
            )
        } finally {
            files.deleteRecursively()
        }
    }

    @Test
    fun incompleteDistroCanBeResetWithoutDeletingSharedRuntimeFiles() {
        val files = Files.createTempDirectory("aurvyon-linux-reset").toFile()
        try {
            val prefix = File(files, "linux/usr")
            val partialDistro = File(
                prefix,
                "var/lib/pr/containers/${AurvyonProotHost.DISTRO_ALIAS}/partial"
            )
            partialDistro.mkdirs()
            val sharedRuntime = File(prefix, "bin/pr-cli")
            sharedRuntime.parentFile?.mkdirs()
            sharedRuntime.writeText("shared runtime")
            File(prefix, "var/lib/pr/dlcache").mkdirs()

            assertEquals(
                LinuxInstallStatus.INCOMPLETE,
                LinuxRuntimeManager.inspect(files).status
            )
            LinuxRuntimeManager.resetIncompleteInstallation(files)

            assertEquals(
                LinuxInstallStatus.NOT_INSTALLED,
                LinuxRuntimeManager.inspect(files).status
            )
            assertTrue(sharedRuntime.isFile)
            assertTrue(File(prefix, "var/lib/pr/dlcache").isDirectory)
            assertFalse(partialDistro.exists())
        } finally {
            files.deleteRecursively()
        }
    }

    @Test
    fun resetIsRejectedWhenNoIncompleteInstallExists() {
        val files = Files.createTempDirectory("aurvyon-linux-no-reset").toFile()
        try {
            try {
                LinuxRuntimeManager.resetIncompleteInstallation(files)
                throw AssertionError("Expected reset to be rejected.")
            } catch (expected: IllegalArgumentException) {
                assertTrue(expected.message.orEmpty().contains("incomplete"))
            }
        } finally {
            files.deleteRecursively()
        }
    }
}
