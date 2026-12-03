# Direct Linux desktop display

## Goal

AURVYON must show Debian 13 Linux applications directly inside its Android desktop view. The production path must not use VNC, noVNC, websockify, a browser, a TCP display port, or a VNC password.

VNC is not part of the product path. The legacy VNC manager has been removed from the application source.

## Verified reference architecture

The Local Desktop Android project demonstrates the same overall technical shape: PRoot guest userspace, an Android-hosted Rust/Smithay Wayland compositor, a private Wayland socket, and an Xfce Wayland session rendered into the Android app. Its developer documentation describes an Android event loop, compositor, GLES renderer, input handling, and a shared-memory fallback. This confirms the approach is feasible, but does not make its implementation a drop-in library.

**Licensing boundary:** Local Desktop is GPL-3.0. AURVYON has no repository LICENSE file at this point. Do not copy or adapt Local Desktop source files into AURVYON without an explicit project licensing decision and compliance review. Smithay itself is MIT-licensed and can be evaluated as a dependency; its transitive dependencies and selected features still require an Android/Bionic build check. The reference project currently uses Smithay 0.5.0 with a selected feature set and maintains patches to some dependencies, so a plain Cargo dependency declaration is not proof that it will compile unchanged for AURVYON.

## Correct process boundary

The Wayland compositor belongs to the Android application process, not inside the Debian PRoot guest. Android owns the real display surface and graphics context; the compositor owns a private Unix Wayland socket. Debian GUI processes connect to that socket as Wayland clients through PRoot.

This avoids trying to make the PRoot guest open Android's protected display devices.

## Target architecture

1. **Android host surface** — Compose hosts a lifecycle-aware `SurfaceView`. Kotlin forwards its `Surface`, size, touch, mouse, hardware-keyboard and IME events to the native host.
2. **In-process compositor** — an ARM64 Rust `cdylib` embeds a Wayland compositor using Smithay. It owns the Wayland display, compositor state, input seat, frame scheduling and EGL/GLES rendering directly to the Android `ANativeWindow`.
3. **Private socket** — the compositor creates a Unix socket in app-private storage. AURVYON binds that directory into the Debian PRoot session and sets `WAYLAND_DISPLAY` and `XDG_RUNTIME_DIR`. No network listener is opened.
4. **Debian GUI clients** — native Wayland applications connect directly to the socket. X11 applications use Xwayland connected to the compositor; the XFCE session is started with the required Wayland/Xwayland environment. Validate the exact XFCE session mode before making it the default.
5. **Input** — Android pointer/touch events map to Wayland pointer and touch protocol events; hardware keys map through xkbcommon; Android IME text is delivered through a supported text-input protocol. Clipboard integration is a later milestone.
6. **Lifecycle** — Android surface loss pauses or recreates the renderer without orphaning the guest. Stop, activity recreation and process death clean up the compositor, socket and PRoot processes.

## Rendering strategy

The compositor should render client buffers directly to the Android-owned EGL/GLES surface. Prefer shared-buffer or AHardwareBuffer/dma-buf paths when the device and guest graphics stack support them. Keep a bounded `wl_shm` CPU-copy fallback for compatibility.

The existing `DirectDisplaySurfaceView.submitRgbaFrame(ByteBuffer, width, height)` API is only a temporary frame-ingest prototype. It is not the final compositor architecture: copying a full RGBA frame through JNI on every update wastes memory bandwidth and adds latency. The production Smithay renderer should own the EGL context and present directly to the Android surface, or use a bounded shared-buffer bridge if EGL ownership must remain split. Do not build a second full-frame copy pipeline as the permanent solution.

## Build integration

- Keep Debian 13 ARM64 and the existing PRoot engine.
- Add a reproducible Rust Android cross-build for `aarch64-linux-android` and package the compositor `cdylib` as `libaurvyon_compositor.so`.
- Pin compositor and protocol dependencies; record their licenses and notices.
- Verify all transitive dependencies can build for Android/Bionic. Do not assume desktop Linux system libraries or device nodes exist in an Android app sandbox.
- Keep the C++ EGL renderer only as a temporary prototype/test surface until the compositor owns rendering.
- Preserve the configured non-root Debian user.
- Keep the socket in app-private storage with restrictive permissions.

## Migration stages

1. **Host surface smoke test** — render a test pattern on the Android SurfaceView and verify repeated create/destroy and rotation.
2. **Compositor build spike** — cross-compile the selected Rust compositor and load its ARM64 library from the app. Prove it can bind the Android surface and create a private Wayland socket.
3. **Wayland client test** — launch a minimal Wayland client inside Debian PRoot and render its window directly in the Android app.
4. **Input test** — verify touch, pointer, hardware keyboard and IME text input.
5. **XFCE compatibility** — start XFCE as the normal Linux user; use Xwayland for legacy X11 applications and validate terminal, file manager, panel and window management.
6. **Lifecycle and performance** — test rotation, resizing, background/foreground, repeated starts/stops, memory use and sustained rendering on the target Samsung tablet.
7. **Remove VNC** — only after every required direct-mode check passes, remove TigerVNC/noVNC/websockify dependencies and VNC credential setup from the normal install.

## Security requirements

- No VNC server or unauthenticated display listener in direct mode.
- No TCP display port; use a private Unix socket.
- Restrict the socket directory to the app and its PRoot guest.
- Run Debian GUI applications as the configured non-root Linux user.
- Do not log environment secrets or user credentials.

## Acceptance checks

- [ ] ARM64 APK packages and loads the native compositor library.
- [ ] A test Wayland client renders directly to the Android SurfaceView.
- [ ] Touch, mouse, hardware keyboard and Android IME work.
- [ ] Debian 13 XFCE starts as the configured non-root user.
- [ ] X11 applications render through Xwayland; native Wayland applications render directly.
- [ ] Rotation, resize, background/foreground and activity recreation recover cleanly.
- [ ] Repeated start/stop leaves no compositor, PRoot or socket resources behind.
- [ ] No VNC server, noVNC page, websockify process, VNC credential or localhost web page is needed in direct mode.
- [ ] Device validation succeeds on the supported Samsung tablet.

## Current status

The Android EGL/GLES proof-of-life renderer and RGBA JNI frame-ingest prototype exist in source. They are not a Wayland compositor and have not been verified by a successful CI build or device test. No Wayland socket, Linux client, input bridge or XFCE direct session is connected. The application now launches the Xvfb framebuffer direct-display path and no longer contains the legacy TigerVNC/noVNC manager. Direct mode is still incomplete: touch and keyboard forwarding, sustained rendering, lifecycle recovery, and device validation remain outstanding. The current framebuffer prototype is not a native Wayland compositor.
