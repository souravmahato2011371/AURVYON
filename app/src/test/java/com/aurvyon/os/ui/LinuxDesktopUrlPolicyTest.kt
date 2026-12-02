package com.aurvyon.os.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LinuxDesktopUrlPolicyTest {
    @Test
    fun allowsOnlyTheActiveLocalDesktopOrigin() {
        assertTrue(isAllowedLinuxDesktopUrl("http://localhost:16000/vnc.html", 16000))
        assertTrue(isAllowedLinuxDesktopUrl("http://localhost:53124/app/ui.js", 53124))
    }

    @Test
    fun rejectsOtherPortsHostsAndSchemes() {
        assertFalse(isAllowedLinuxDesktopUrl("https://localhost:16000/vnc.html", 16000))
        assertFalse(isAllowedLinuxDesktopUrl("http://localhost:16001/vnc.html", 16000))
        assertFalse(isAllowedLinuxDesktopUrl("http://127.0.0.1:16000/vnc.html", 16000))
        assertFalse(isAllowedLinuxDesktopUrl("http://localhost.attacker.example:16000/vnc.html", 16000))
        assertFalse(isAllowedLinuxDesktopUrl("http://example.com:16000/vnc.html", 16000))
        assertFalse(isAllowedLinuxDesktopUrl("javascript:alert(1)", 16000))
    }

    @Test
    fun rejectsInvalidExpectedPortsUserInformationAndMalformedUris() {
        assertFalse(isAllowedLinuxDesktopUrl("http://localhost:16000/vnc.html", -1))
        assertFalse(isAllowedLinuxDesktopUrl("http://localhost:16000/vnc.html", 80))
        assertFalse(isAllowedLinuxDesktopUrl("http://user@localhost:16000/vnc.html", 16000))
        assertFalse(isAllowedLinuxDesktopUrl("not a URL", 16000))
    }
}
