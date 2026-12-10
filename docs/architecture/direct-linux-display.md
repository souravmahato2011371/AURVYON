# Direct Linux desktop display

## Goal

AURVYON shows Debian 13 Linux applications directly inside its Android desktop view. The production path must not use VNC, noVNC, websockify, a browser, a TCP display port, or a VNC password.

VNC is not part of the product path. The legacy VNC manager has been removed from the application source.

## Independent implementation policy

AURVYON will build and maintain its own native Wayland compositor. Local Desktop was reviewed only as external research; no source code from it is part of the AURVYON implementation. AURVYON will not depend on Smithay or another full compositor framework.

The implementation may use focused, independently licensed libraries for Wayland protocol primitives, Android NDK access and EGL/GLES. The compositor state machine, surface lifecycle, rendering policy, input routing, scheduling and Android integration must be designed and implemented in AURVYON. Every dependency must be reviewed for license compatibility and Android/Bionic support before adoption.

## Correct process boundary

The compositor belongs to the Android application process, not inside the Debian PRoot guest. Android owns the real display surface and graphics context; AURVYON's compositor owns a private Unix Wayland socket. Debian GUI processes connect to that socket as Wayland clients through PRoot.

This avoids asking the PRoot guest to open Android's protected display devices.

## Target architecture

1. **Android host surface** — Compose hosts a lifecycle-aware SurfaceView. Kotlin forwards its Surface, size, touch, mouse, hardware-keyboard and IME events across a small documented JNI boundary.
2. **AURVYON compositor core** — an ARM64 native library implements Wayland display/client lifecycle, compositor and xdg-shell state, outputs, seats, surface commits, damage and frame callbacks.
3. **Renderer** — AURVYON creates an Android-compatible EGL/GLES context and composes client buffers directly to the Android ANativeWindow. A bounded shared-memory path is the initial compatibility fallback; accelerated buffer imports are optional capabilities, not assumptions.
4. **Private socket** — the compositor creates a Unix socket in app-private storage. AURVYON binds only that directory into Debian PRoot and sets WAYLAND_DISPLAY and XDG_RUNTIME_DIR. No network listener is opened.
5. **Debian GUI clients** — native Wayland applications connect to the socket. X11 applications may use Xwayland after the base compositor and native clients are stable. XFCE session compatibility must be tested rather than assumed.
6. **Input** — Android touch/mouse events map to Wayland pointer and touch events; hardware keys map through a verified keymap; Android IME text uses a supported text-input protocol. Clipboard integration follows the base input milestone.
7. **Lifecycle** — surface loss pauses or recreates rendering without orphaning the guest. Stop, activity recreation and process death clean up the compositor, socket and PRoot processes.

## Rendering strategy

The compositor owns presentation to the Android surface. Prefer damage-based rendering and supported shared-buffer imports, with a bounded wl_shm upload fallback. Hardware-buffer or dma-buf paths must be enabled only after checking device extensions, format compatibility, ownership and synchronization.

The existing DirectDisplaySurfaceView.submitRgbaFrame(ByteBuffer, width, height) API is a temporary frame-ingest prototype, not the final compositor architecture. Copying full RGBA frames through JNI for every update is not the permanent rendering design.

## Build integration

- Keep Debian 13 ARM64 and the existing PRoot engine.
- Build an AURVYON-owned Android ARM64 native library.
- Add only focused Wayland protocol and platform dependencies after license and Android/Bionic review.
- Keep the JNI ABI small, versioned and lifecycle-safe.
- Preserve the configured non-root Debian user.
- Keep the Wayland socket in app-private storage with restrictive permissions.
- Retain the existing Xvfb display path as a temporary fallback until native Wayland passes device validation.

## Migration stages

1. **Host surface smoke test** — render a test pattern and verify repeated create/destroy, resize and rotation.
2. **Wayland transport** — create the private socket and dispatch a minimal protocol connection.
3. **First client** — launch a minimal Wayland client inside Debian PRoot and present its surface.
4. **Surface composition** — implement damage, frame callbacks, output state and multiple surfaces.
5. **Input** — verify touch, pointer, hardware keyboard and IME text input.
6. **XFCE compatibility** — start XFCE as the normal Linux user; validate the panel, terminal, file manager, window management and Xwayland applications individually.
7. **Lifecycle and performance** — test rotation, background/foreground, repeated starts/stops, memory use and sustained rendering on target Android hardware.
8. **Retire fallback** — remove the Xvfb framebuffer path only after all required direct-mode checks pass.

## Security requirements

- No VNC server or unauthenticated display listener in direct mode.
- No TCP display port; use a private Unix socket.
- Restrict the socket directory to the app and its PRoot guest.
- Run Debian GUI applications as the configured non-root Linux user.
- Do not log environment secrets or user credentials.

## Acceptance checks

- [ ] Android ARM64 native library builds and loads.
- [ ] A test Wayland client renders directly to the Android SurfaceView.
- [ ] Touch, mouse, hardware keyboard and Android IME work.
- [ ] Debian 13 XFCE starts as the configured non-root user.
- [ ] X11 applications render through Xwayland; native Wayland applications render directly.
- [ ] Rotation, resize, background/foreground and activity recreation recover cleanly.
- [ ] Repeated start/stop leaves no compositor, PRoot or socket resources behind.
- [ ] No VNC server, noVNC page, websockify process, VNC credential or localhost web page is needed in direct mode.
- [ ] Device validation succeeds on supported Android hardware.

## Current status

The Android EGL/GLES proof-of-life renderer and RGBA JNI frame-ingest prototype exist in source. They are not a Wayland compositor and have not been verified by a successful CI build or device test. No Wayland socket, Linux client, input bridge or XFCE direct session is connected. The application still uses the Xvfb framebuffer direct-display path. The native AURVYON compositor is a future implementation milestone, not a completed feature.
