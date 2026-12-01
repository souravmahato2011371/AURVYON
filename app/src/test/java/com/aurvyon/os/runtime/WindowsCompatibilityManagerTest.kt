package com.aurvyon.os.runtime

import org.junit.Assert.assertEquals
import org.junit.Test

class WindowsCompatibilityManagerTest {
    @Test
    fun decodesVulkanVersionFields() {
        val encoded = (1 shl 22) or (3 shl 12) or 7
        assertEquals(Triple(1, 3, 7), WindowsCompatibilityManager.decodeVulkanVersion(encoded))
    }

    @Test
    fun decodesVulkanTwoPointZero() {
        val encoded = 2 shl 22
        assertEquals(Triple(2, 0, 0), WindowsCompatibilityManager.decodeVulkanVersion(encoded))
    }
}
