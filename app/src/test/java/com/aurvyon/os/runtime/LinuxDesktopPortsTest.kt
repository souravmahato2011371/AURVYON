package com.aurvyon.os.runtime

import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LinuxDesktopPortsTest {
    @Test
    fun allocatesDistinctValidLocalPorts() {
        val ports = chooseLinuxDesktopPorts()
        assertTrue(ports.vncPort in 1..65535)
        assertTrue(ports.webPort in 1..65535)
        assertNotEquals(ports.vncPort, ports.webPort)
    }
}
