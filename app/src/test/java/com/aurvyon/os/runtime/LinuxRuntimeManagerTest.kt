package com.aurvyon.os.runtime

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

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
}
