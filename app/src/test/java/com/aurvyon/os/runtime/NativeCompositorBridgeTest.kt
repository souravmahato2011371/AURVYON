package com.aurvyon.os.runtime

import org.junit.Assert.assertEquals
import org.junit.Test

class NativeCompositorBridgeTest {
    @Test
    fun statusNamesMakeTheBuildProbeLimitationExplicit() {
        assertEquals("BUILD_PROBE_LOADED", NativeCompositorBridge.Status.BUILD_PROBE_LOADED.name)
        assertEquals("ABI_MISMATCH", NativeCompositorBridge.Status.ABI_MISMATCH.name)
        assertEquals("LIBRARY_UNAVAILABLE", NativeCompositorBridge.Status.LIBRARY_UNAVAILABLE.name)
    }
}
