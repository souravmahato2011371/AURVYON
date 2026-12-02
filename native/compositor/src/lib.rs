//! AURVYON's Android-target Smithay integration spike.
//!
//! This library currently proves that the selected Wayland protocol and GLES
//! compositor dependencies can be compiled for Android ARM64. It deliberately
//! does not claim to provide a running compositor, Wayland socket, or display.
//! Those require the Android ANativeWindow backend and compositor state machine.

use std::ffi::c_char;

const ABI_VERSION: u32 = 1;

/// Stable ABI marker used by the Android host to reject incompatible libraries.
#[no_mangle]
pub extern "C" fn aurvyon_compositor_abi_version() -> u32 {
    ABI_VERSION
}

/// Returns a static status string for diagnostics; this is a build probe only.
#[no_mangle]
pub extern "C" fn aurvyon_compositor_build_status() -> *const c_char {
    b"AURVYON_SMITHAY_ANDROID_BUILD_PROBE_ONLY\0".as_ptr().cast()
}
