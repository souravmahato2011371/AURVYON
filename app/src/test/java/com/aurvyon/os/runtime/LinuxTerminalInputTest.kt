package com.aurvyon.os.runtime

import org.junit.Assert.assertArrayEquals
import org.junit.Test
import java.nio.charset.StandardCharsets

class LinuxTerminalInputTest {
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
