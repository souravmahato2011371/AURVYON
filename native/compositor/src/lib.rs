//! AURVYON's Android-target Smithay integration spike.
//!
//! This library currently proves that the selected Wayland protocol and GLES
//! compositor dependencies can be compiled for Android ARM64. It deliberately
//! does not claim to provide a running compositor, Wayland socket, or display.
//! Those require the Android ANativeWindow backend and compositor state machine.

use std::ffi::c_void;

const ABI_VERSION: u32 = 1;

/// Stable C ABI marker used by native diagnostics and future host integration.
#[no_mangle]
pub extern "C" fn aurvyon_compositor_abi_version() -> u32 {
    ABI_VERSION
}

/// JNI handshake: confirms that Android loaded the expected ARM64 library.
/// This is deliberately only a build/load probe, not a compositor-ready signal.
#[no_mangle]
pub extern "system" fn Java_com_aurvyon_os_runtime_NativeCompositorBridge_nativeAbiVersion(
    _env: *mut c_void,
    _receiver: *mut c_void,
) -> u32 {
    aurvyon_compositor_abi_version()
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn exports_the_expected_abi_version() {
        assert_eq!(aurvyon_compositor_abi_version(), 1);
    }
}
