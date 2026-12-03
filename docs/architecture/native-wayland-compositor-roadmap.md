# Native Wayland Compositor Roadmap

## Current verified state

- Android APK workflow cross-compiles `native/compositor` for `aarch64-linux-android` and packages `libaurvyon_compositor.so` into the ARM64 JNI library directory.
- The Rust crate pins Smithay 0.5.0 with Wayland frontend and GLES renderer features.
- `native/compositor/src/lib.rs` currently exports only an ABI version and a diagnostic string identifying the library as a build probe.
- It does not create a Wayland display, socket, compositor state, output, seat, input devices, or client surfaces.
- The current product desktop remains XFCE on Xvfb, with XWD framebuffer polling and Android SurfaceView/OpenGL rendering.
- The current Android surface does not forward pointer or keyboard input into Linux. The installed `xdotool` binary is not itself an input bridge.

## Target architecture

Android UI / Activity
  -> Android SurfaceView + ANativeWindow
  -> native compositor host (Rust / Smithay)
  -> Wayland display socket and compositor state
  -> GLES renderer backed by Android-compatible EGL
  -> Linux Wayland clients
  -> XWayland for legacy X11 applications

Input must flow in the opposite direction from Android touch, mouse, keyboard and stylus events into a Wayland seat. The host must also handle surface lifecycle, display size changes, orientation, focus, clipboard and orderly shutdown.

## Implementation gates

### Gate 1 — Android native window lifecycle

- Add a JNI ABI with explicit create, attach-window, resize, dispatch, detach and destroy operations.
- Retain and release `ANativeWindow` references safely across Activity and SurfaceView lifecycle changes.
- Verify EGL initialization and GLES rendering on Android ARM64 before starting clients.
- Keep the existing Xvfb path available as a temporary diagnostic fallback, not as a hidden dependency of the native path.

### Gate 2 — Wayland compositor core

- Create and destroy a Smithay display and compositor state on a dedicated native thread.
- Expose a private Wayland socket inside the Debian rootfs and set `WAYLAND_DISPLAY` for the guest session.
- Implement output globals and advertise the actual Android surface dimensions and scale.
- Implement seat, pointer, keyboard and touch protocols with explicit focus and event routing.
- Use a documented, bounded IPC boundary between Kotlin and the native compositor; do not execute shell commands for every pointer movement.

### Gate 3 — Linux application compatibility

- Launch native Wayland clients first.
- Add XWayland only after native Wayland clients can create and present surfaces.
- Validate common desktop shell components and applications individually; do not assume all XFCE components are Wayland-native.
- Provide clipboard and keyboard mapping only after the base input protocol is stable.

### Gate 4 — product integration

- Add desktop modes only when their behavior is implemented and tested.
- Add resize, orientation, multi-window/floating behavior, suspend/resume and process recovery.
- Keep VNC/remote streaming optional and separate. A local direct session must not require a VNC server, password, browser or network connection.

## Validation requirements

Build success proves only that the native library and APK compile. Before marking the compositor usable, test on the target Android device:

1. Create and destroy the native display repeatedly without leaked threads or native windows.
2. Start a Wayland client and render changing frames continuously.
3. Verify tap, drag, scroll, multi-touch, hardware keyboard and on-screen keyboard behavior.
4. Rotate and resize the Android surface without stale dimensions or crashes.
5. Suspend/resume the app and recover a stopped compositor cleanly.
6. Verify memory, CPU, frame pacing, thermal behavior and long-session stability.
7. Confirm the session works offline and with no VNC-related process or prompt.

## Non-goals

- Do not copy Breadstick's proprietary implementation. Recreate independently the user-visible workflows documented in `breadstick-reference-analysis.md`.
- Do not describe the current Smithay build probe as a compositor.
- Do not claim universal Linux desktop or application compatibility before application-by-application validation.