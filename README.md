# AURVYON OS

**A new dimension of computing.**

AURVYON is an Android-first computing environment with an original Neo-Constructivist Pop desktop shell. It brings native Android applications and a Debian 13 ARM64 userspace into one workspace while Android remains the host operating system.

## Current application

The native Android application currently includes:
- Responsive desktop-first shell and Android Home-app role handoff.
- Bundled Google Fonts: Space Grotesk and IBM Plex Mono.
- Google Material SVG source assets and Android VectorDrawable icon equivalents.
- Android launcher-visible application discovery and native Android app launching.
- Device diagnostics and an Android graphics/Vulkan compatibility probe.
- Explicit Storage Access Framework folder grants.
- A Debian 13 ARM64 installer using the pinned Android-native PRoot engine and OCI image digest verification.
- First-run Debian account creation and password setup.
- Guest identity verification requiring a nonzero UID and expected username before terminal or desktop sessions.
- PTY-backed Linux command terminal.
- Optional XFCE package installation and an embedded localhost-only VNC/noVNC desktop viewer.
- Windows compatibility assessment UI is informational only; Windows runtime support is deferred and is not part of the current release scope.

See the implementation status, Linux runtime, Linux desktop, Windows compatibility and release readiness documents for exact capability and validation boundaries.

## Product principles

- **Two current application ecosystems:** Android-native and Debian Linux are the immediate product scope. Windows apps/games are a future, separately gated capability.
- **Normal Linux user by default:** AURVYON creates a named account and verifies the guest UID/username before enabling terminal or desktop sessions. It refuses UID 0.
- **Desktop first:** the initial interface is AURVYON Desktop Mode. Floating Mode with session continuity is a later milestone.
- **Original visual language:** Neo-Constructivist Pop, designed for AURVYON rather than copied from another OS.
- **Rootless host:** no bootloader, recovery, kernel or system-partition changes.
- **Permission-led file access:** only user-selected Android folders may be shared.
- **Honest compatibility:** Windows applications and games are not marked supported without per-device and per-app tests.

## Initial platform

| Layer | Initial target |
|---|---|
| Host | Native Android app (Kotlin / Jetpack Compose) |
| Linux userspace | Debian 13 Trixie ARM64 |
| Linux execution | Android-native PRoot |
| Linux GUI | Optional XFCE via TigerVNC + noVNC on localhost |
| Default Linux identity | Named, verified unprivileged guest user |
| Android apps | Native Android PackageManager / Activity launch |
| Windows runtime | Deferred; diagnostics only, not supported in the current release |
| Initial interface | Original AURVYON Desktop Mode |

## Build and test

Pushes to main run the Android CI workflow, unit tests and debug APK assembly. Successful builds attach a directly downloadable APK asset to a GitHub prerelease.

Open AURVYON Releases, choose the latest successful development build, and download the APK asset itself—not the source archive. Development APKs are debug-signed and are not production Play Store releases.

## Security and system boundaries

- Android remains the host OS; Debian processes share the Android kernel.
- PRoot is a userspace compatibility mechanism, not a VM or a kernel security boundary.
- Debian rootfs, account data and VNC credentials stay in AURVYON private app storage.
- The Linux desktop VNC and WebSocket bridge bind to loopback only. Android cleartext traffic is permitted only for localhost.
- Android private app data is not bound into the Linux guest.
- A user-selected folder grant is not represented as a Linux mount until an explicit, validated file bridge exists.
- PRoot's emulated identity is not Android root.

## Delivery priorities

1. **Android native applications:** deliver reliable launcher discovery, safe launching, lifecycle handling, tablet UI, and crash diagnostics.
2. **Linux applications:** deliver reliable Debian installation/recovery, normal-user sessions, desktop launch and viewing, Linux App Store, terminal, file access, and resource controls.
3. **Windows applications and games (future):** do not block the Android/Linux release on this work. Reconsider only after a legally distributable Wine and CPU-translation stack, graphics support, and a per-device/per-app test matrix demonstrate stable results. Never advertise universal compatibility.

macOS and iOS/iPadOS are explicitly postponed. Floating Mode follows after the three application ecosystems are stable.
