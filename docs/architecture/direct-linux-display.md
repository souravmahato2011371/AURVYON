# Direct Linux desktop display

## Decision

AURVYON's Linux desktop must render inside an Android view through an in-process native display backend. VNC, noVNC, websockify, browser rendering, and a VNC password are not part of the target desktop path.

The existing VNC implementation remains a temporary fallback until the direct renderer is built and passes device-level checks. It must not be presented as the new direct implementation.

## Target architecture

1. **Android presentation surface** — a dedicated Compose desktop page hosts an Android `SurfaceView`. The surface lifecycle and size are delivered to the native renderer.
2. **Embedded Wayland compositor** — an ARM64 native library owns a Wayland display and EGL/GLES renderer. It composites Linux client buffers directly into the Android surface; it does not expose a TCP display service.
3. **Frame bridge** — the Android native renderer accepts tightly packed RGBA8888 frames through a direct `ByteBuffer` JNI API and uploads them as GLES textures. A compositor backend must still provide these frames.
4. **Input bridge** — Android touch, mouse, stylus, hardware keyboard, and IME events are translated to Wayland seat events. Pointer capture and keyboard focus are scoped to the desktop surface.
5. **Debian session** — AURVYON starts the existing Debian 13 PRoot environment as the configured non-root Linux user. The guest receives a private runtime directory and the compositor's Wayland socket.
6. **Legacy X11 compatibility** — the guest runs Xwayland against the embedded compositor so the existing XFCE X11 session and ordinary X11 applications can continue to work. Native Wayland clients may connect directly.
7. **Lifecycle and recovery** — Android surface destruction pauses rendering without silently orphaning the guest session. Stop, activity recreation, process death, and startup failures must clean up the compositor and PRoot session.

## Implementation constraints

- Keep the existing Debian 13 ARM64 rootfs and PRoot engine; do not replace the distribution or account setup.
- Never run the desktop session as root.
- Keep the display socket in app-private storage with restrictive permissions; do not bind a network listener.
- Use Android's EGL/GLES surface path first. GPU-specific acceleration must be optional, with a tested software-rendering fallback if supported by the selected renderer.
- Keep the VNC implementation isolated as a fallback during migration. Do not delete it until direct mode passes the acceptance checks below.
- Do not claim direct display is working from a successful APK build alone. It requires a real-device test.

## Native integration direction

Use a small ARM64 Rust `cdylib` built for Android and loaded by the existing Kotlin application. The Kotlin/Compose layer owns the Android surface and lifecycle; the native layer owns the Wayland display, compositor state, EGL renderer, and input protocol bridge. Smithay is a candidate compositor framework, subject to an Android-target build spike and dependency/license review. The implementation must not copy GPL-licensed application code into AURVYON without an explicit project licensing decision.

The Android renderer now has a frame submission API: `DirectDisplaySurfaceView.submitRgbaFrame(ByteBuffer, width, height)`. The buffer must be direct, tightly packed RGBA8888, and contain at least width × height × 4 bytes. The native renderer copies submitted data and uploads it as a GLES texture. This is a transport endpoint only; no Wayland compositor currently calls it.

The next native milestone is to build the ARM64 Wayland compositor, bind its private socket, and connect its rendered output to the Android frame bridge. Only after a test Wayland client renders should the Debian/XFCE launch path be switched to Wayland/Xwayland.

## Acceptance checks

- [ ] APK builds for `arm64-v8a` with the native renderer packaged.
- [ ] A native test frame is submitted through the JNI API and appears correctly on the Android `SurfaceView`.
- [ ] The compositor starts and stops repeatedly without leaking processes, file descriptors, or sockets.
- [ ] A test Wayland client renders directly into the Android `SurfaceView`.
- [ ] Touch, mouse, hardware keyboard, and Android IME input reach the test client.
- [ ] Debian 13 XFCE starts as the configured non-root user through PRoot.
- [ ] X11 applications render through Xwayland; Wayland clients render directly.
- [ ] Rotation, resize, background/foreground, and Android activity recreation recover cleanly.
- [ ] No VNC server, noVNC page, websockify process, or VNC credential is required in direct mode.
- [ ] Real-device validation is completed on the supported Samsung tablet before direct mode becomes the default.

## Current status

The Android EGL/GLES renderer and RGBA frame-ingest API are implemented in source. They have not yet been verified by a successful CI build or device test. No Wayland compositor or Linux frame producer is connected, so XFCE still uses the existing TigerVNC/noVNC path. Direct rendering is not yet implemented end to end.
