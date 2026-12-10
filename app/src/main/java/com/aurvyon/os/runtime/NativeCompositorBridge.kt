package com.aurvyon.os.runtime

/**
 * Verifies that the Android package contains and can load AURVYON's Rust
 * Smithay library. A successful check means only that the build-probe ABI is
 * present; it does not mean a Wayland compositor or socket is running.
 */
internal object NativeCompositorBridge {
    private const val EXPECTED_ABI_VERSION = 1

    enum class Status {
        BUILD_PROBE_LOADED,
        ABI_MISMATCH,
        LIBRARY_UNAVAILABLE
    }

    val status: Status by lazy {
        runCatching {
            System.loadLibrary("aurvyon_compositor")
            nativeAbiVersion()
        }.fold(
            onSuccess = { version ->
                if (version == EXPECTED_ABI_VERSION) Status.BUILD_PROBE_LOADED
                else Status.ABI_MISMATCH
            },
            onFailure = { Status.LIBRARY_UNAVAILABLE }
        )
    }

    private external fun nativeAbiVersion(): Int
}
