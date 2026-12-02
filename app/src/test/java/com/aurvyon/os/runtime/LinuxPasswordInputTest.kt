package com.aurvyon.os.runtime

import org.junit.Assert.assertEquals
import org.junit.Test
import java.nio.charset.StandardCharsets

class LinuxPasswordInputTest {
    @Test
    fun passwordInputEndsWithTerminalEof() {
        val input = chpasswdInput("aurvyon_test", "Sample1234")
        assertEquals(
            "aurvyon_test:Sample1234\n\u0004",
            String(input, StandardCharsets.UTF_8)
        )
    }
}
