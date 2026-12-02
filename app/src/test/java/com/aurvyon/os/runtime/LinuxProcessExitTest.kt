package com.aurvyon.os.runtime

import org.junit.Assert.assertEquals
import org.junit.Test

class LinuxProcessExitTest {
    @Test
    fun waitsForAsynchronousChildReaperResult() {
        var reads = 0
        val exitCode = awaitLinuxProcessExitCode(
            readExitCode = {
                reads += 1
                if (reads < 4) null else 7
            },
            timeoutMillis = 1_000L
        )

        assertEquals(7, exitCode)
        assertEquals(4, reads)
    }

    @Test
    fun returnsTimeoutCodeWhenChildNeverGetsReaped() {
        assertEquals(
            124,
            awaitLinuxProcessExitCode(readExitCode = { null }, timeoutMillis = 0L)
        )
    }

    @Test
    fun preservesSuccessfulZeroExitCode() {
        assertEquals(
            0,
            awaitLinuxProcessExitCode(readExitCode = { 0 }, timeoutMillis = 0L)
        )
    }
}
