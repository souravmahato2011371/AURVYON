# AURVYON Native Wayland Compositor Roadmap

## Direction

AURVYON will implement and own its compositor. Local Desktop is no longer an implementation template or dependency. No Local Desktop source is to be copied or adapted, and AURVYON will not depend on Smithay.

We will build the compositor around the Wayland protocol itself, using narrowly scoped protocol, socket, EGL and Android NDK libraries where useful. Those libraries provide protocol and platform primitives; the compositor state machine, surface lifecycle, rendering policy, input routing, scheduling and Android integration remain AURVYON-owned.

## Current verified state

- The product desktop remains Debian 13 ARM64 + XFCE under the existing PRoot runtime.
- The current direct-display path is Xvfb with XWD framebuffer polling and Android SurfaceView/OpenGL rendering.
- The Android surface does not yet provide a complete Linux pointer, touch, keyboard and IME bridge.
- There is no active native Wayland compositor in the application.
- The previous Smithay build probe and its CI integration have been removed. No native compositor build or device validation is claimed.

## AURVYON-owned target architecture

Android Activity and lifecycle-aware SurfaceView
  -> AURVYON JNI boundary
  -> AURVYON compositor core and Wayland protocol objects
  -> AURVYON output, surface and seat state
  -> Android EGL/GLES presentation to ANativeWindow
  -> Debian Wayland clients through a private Unix socket

The compositor runs in the Android app process. Debian GUI processes connect to its private socket through a narrowly scoped PRoot bind mount. The compositor must not require a TCP listener, VNC server, browser, or external display.

## Core modules to implement

1. **Host lifecycle** — safe ANativeWindow acquire/release, attach/detach, resize, suspend/resume and shutdown.
2. **Wayland transport** — create the display and private socket, accept clients, dispatch requests, flush events and cleanly disconnect clients.
3. **Protocol state** — implement compositor, shm, xdg-shell, output, seat, pointer, keyboard, touch, data-device and frame-callback behavior in small independently tested modules.
4. **Surface management** — track client surfaces, pending/current state, buffer attachment, damage, scale, transform, configure/ack lifecycle and frame callbacks.
5. **Renderer** — create an Android-compatible EGL/GLES context, import supported client buffers, provide a bounded shared-memory fallback, compose surfaces and present damage.
6. **Input** — route Android touch, mouse, hardware keyboard and IME events through the Wayland seat; define focus and coordinate transforms.
7. **Guest bridge** — bind only AURVYON's private socket directory into Debian and set XDG_RUNTIME_DIR, WAYLAND_DISPLAY and XDG_SESSION_TYPE for the guest session.
8. **Diagnostics** — expose protocol errors, renderer capabilities, frame timing and client lifecycle without logging secrets.

Use stable, narrowly scoped crates for Wayland protocol encoding/server primitives and Android/EGL FFI only after verifying their licenses, Android/Bionic support and maintenance status. Do not add a full compositor framework as a hidden dependency.

## Implementation milestones

### Milestone 1 — Android host surface

- Add a small native library with a documented JNI ABI.
- Attach an Android SurfaceView/ANativeWindow and draw a test pattern.
- Validate repeated create, resize, detach, reattach and destroy operations.
- Keep the current Xvfb path available as a fallback while this milestone is tested.

### Milestone 2 — Wayland transport and core protocol

- Create a private Wayland display and Unix socket.
- Implement the minimum compositor, shm, output and xdg-shell protocol lifecycle.
- Add a minimal native Wayland test client inside Debian PRoot.
- Verify configure, buffer attach, commit, damage and frame callbacks.

### Milestone 3 — AURVYON renderer

- Render client surfaces to the Android-owned EGL/GLES target.
- Add shared-memory buffer upload first; add hardware-buffer import only behind capability and synchronization checks.
- Bound memory use and avoid unbounded frame queues or full-frame copies where damage-based updates are possible.

### Milestone 4 — input and desktop compatibility

- Implement pointer, touch, keyboard, focus and Android IME routing.
- Test a minimal Wayland client before adding desktop components.
- Validate XFCE components individually. Use Xwayland for legacy X11 applications only after the base Wayland session is stable.

### Milestone 5 — production lifecycle

- Handle orientation, resize, app background/foreground, renderer recreation and guest process recovery.
- Test repeated session start/stop and cleanup.
- Measure CPU, memory, frame pacing, thermal behavior and long-session stability on target Android hardware.

## Validation requirements

Build success alone does not establish compositor functionality. Before enabling the native path by default:

1. Repeatedly create and destroy the native display without leaked threads, sockets or native windows.
2. Start a Wayland test client and render changing frames.
3. Verify touch, drag, scroll, multi-touch, hardware keyboard and Android IME.
4. Rotate and resize without stale output dimensions or crashes.
5. Suspend/resume and recover a stopped compositor.
6. Verify memory, CPU, frame pacing, thermal behavior and long-session stability.
7. Confirm the session works offline and without VNC-related processes.

## Non-goals

- Do not copy or adapt Local Desktop source or architecture-specific implementation details.
- Do not add Smithay.
- Do not replace Debian with Arch Linux or change the existing PRoot distribution.
- Do not add external-display or phone-as-trackpad modes.
- Do not claim general XFCE or Linux application compatibility before application-by-application testing.
