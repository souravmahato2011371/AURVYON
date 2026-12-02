package com.aurvyon.os.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LinuxDesktopUrlPolicyTest {
    @Test
    fun allowsOnlyTheExpectedLocalDesktopOrigin() {
        assertTrue(isAllowedLinuxDesktopUrl("http://localhost:16000/vnc.html"))
        assertTrue(isAllowedLinuxDesktopUrl("http://localhost:16000/app/ui.js"))
    }

    @Test
    fun rejectsExternalHostsSchemesAndPorts() {
        assertFalse(isAllowedLinuxDesktopUrl("https://localhost:16000/vnc.html"))
        assertFalse(isAllowedLinuxDesktopUrl("http://localhost:16001/vnc.html"))
        assertFalse(isAllowedLinuxDesktopUrl("http://127.0.0.1:16000/vnc.html"))
        assertFalse(isAllowedLinuxDesktopUrl("http://localhost.attacker.example:16000/vnc.html"))
        assertFalse(isAllowedLinuxDesktopUrl("http://example.com:16000/vnc.html"))
        assertFalse(isAllowedLinuxDesktopUrl("javascript:alert(1)"))
    }

    @Test
    fun rejectsUserInformationAndMalformedUris() {
        assertFalse(isAllowedLinuxDesktopUrl("http://user@localhost:16000/vnc.html"))
        assertFalse(isAllowedLinuxDesktopUrl("not a URL"))
    }
}
