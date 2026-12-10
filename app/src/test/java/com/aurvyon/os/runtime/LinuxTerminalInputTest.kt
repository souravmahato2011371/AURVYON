package com.aurvyon.os.runtime

import org.junit.Assert.assertArrayEquals
import org.junit.Test
import java.nio.charset.StandardCharsets

class LinuxTerminalInputTest {
    @Test
    fun encodesDesktopKeysWithARealLineFeed() {
        assertArrayEquals(
            "K ctrl+c\n".toByteArray(StandardCharsets.UTF_8),
            linuxDesktopKeyInput("ctrl+c")
        )
    }

    @Test
    fun rejectsDesktopKeyInputWithLineBreaks() {
        try {
            linuxDesktopKeyInput("ctrl+c\necho unsafe")
            throw AssertionError("Expected invalid key input to be rejected")
        } catch (_: IllegalArgumentException) {
            // Expected: key events cannot inject additional PTY commands.
        }
    }

    @Test
    fun appendsOneRealLineFeedToCommand() {
        assertArrayEquals(
            "printf 'AURVYON_OK'\n".toByteArray(StandardCharsets.UTF_8),
            linuxTerminalInput("printf 'AURVYON_OK'")
        )
    }

    @Test
    fun doesNotDuplicateExistingTrailingLineFeed() {
        assertArrayEquals(
            "echo ready\n\n".toByteArray(StandardCharsets.UTF_8),
            linuxTerminalInput("echo ready\n")
        )
    }
}
