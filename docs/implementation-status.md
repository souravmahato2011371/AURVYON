# AURVYON Implementation Status

## Implemented in source

### Android host and desktop shell
- Native Kotlin / Jetpack Compose application.
- Responsive desktop-first layout and Android Home-role registration.
- Workspace, Applications, Linux System, Windows Apps, Files and Control screens.
- Android launcher-visible app discovery and native app launching.
- Device diagnostics and GPU/Vulkan probe.
- Google Fonts (Space Grotesk, IBM Plex Mono), Material icon SVG assets, VectorDrawable versions and license files.
- User-selected Storage Access Framework folder permissions.

### Debian and Linux userspace
- Android-specific PRoot engine pinned as a Git submodule.
- Debian 13 ARM64 OCI image installation through the engine's digest-verifying OCI pull path.
- App-private Linux prefix, rootfs and cache directories.
- First-run Linux user creation and password setting via PTY input.
- Guest identity check requiring the expected username and a nonzero UID.
- Re-verification of guest identity before terminal and graphical sessions.
- PTY-backed Linux command terminal.
- Optional XFCE, TigerVNC, noVNC and websockify package installation.
- Localhost-only graphical desktop bridge embedded in an Android WebView.
- Localhost-only cleartext network policy for that WebView.

### macOS application workspace
- Dedicated Mac Apps navigation and compatibility page.
- Local macOS execution explicitly marked unavailable.
- Remote Mac workspace and local compatibility research paths documented.
- No macOS runtime or app execution support is claimed.

### Windows capability assessment
- Android-reported Vulkan feature metadata and GL renderer/vendor probe.
- Windows compatibility page distinguishes the Wine + Box64, Proton and DXVK/VKD3D paths.
- The Windows runtime itself is not yet integrated.

## Not implemented or not yet verified

- Debian installation, PRoot execution, account verification and the terminal have not yet been tested on the target tablet.
- XFCE package installation, TigerVNC launch, noVNC WebView connection, keyboard/touch behavior, resize behavior and memory/performance have not yet been tested on the target tablet.
- Linux desktop-entry discovery and native Linux app launch into separate AURVYON windows are not yet integrated; XFCE's own application menu is the current GUI environment.
- Android-to-Linux Storage Access Framework folder bridge is not implemented.
- Floating Mode and background/session service continuity are not implemented.
- Wine, Box64, DXVK, VKD3D and Proton are not bundled or launchable from AURVYON.
- Windows compatibility is diagnostics only; no Windows executable is marked supported.
- macOS local execution is not implemented; remote Mac host pairing/streaming is not implemented.
- iOS/iPadOS compatibility is research-only.
- Play Store publication readiness (privacy/data safety, full QA, signing, accessibility, device testing and policy review) is not established.

## Build validation

A successful GitHub Actions run establishes that unit tests and APK assembly completed for that source revision. It does not prove device runtime behavior. The Debian install, account verification, terminal, VNC, WebView, touch/keyboard and graphics paths still require a physical-device test on the supported hardware.
