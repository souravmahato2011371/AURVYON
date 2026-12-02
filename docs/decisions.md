# AURVYON OS — Product Decisions

This file records decisions that should not silently change during implementation.

| ID | Decision | Status |
|---|---|---|
| D-001 | Android is the first and primary platform. | Accepted |
| D-002 | Linux is hosted in userspace using PRoot as the current plan, subject to device tests. | Accepted, validate |
| D-003 | The initial Linux distribution is Debian 13 ARM64. | Accepted |
| D-004 | The first Linux interactive session must use a created normal user, never root by default. | Mandatory |
| D-005 | Android-native and Linux applications are first-build product requirements; supported Windows apps/games are the third platform milestone. | Mandatory |
| D-006 | Desktop Mode is the first interface to implement. | Accepted |
| D-007 | Floating Mode follows later and should preserve the same session. | Planned |
| D-008 | Visual direction is original Neo-Constructivist Pop, not a clone or mixture of other OS identities. | Accepted |
| D-009 | The Android host requires no device root and must not modify bootloader, kernel, recovery, or system partitions. | Mandatory |
| D-010 | Complete Android native, Linux, and Windows application support before considering macOS or iOS/iPadOS. macOS and iOS/iPadOS are postponed. | Mandatory |
| D-011 | Device testing is APK-first: build installable APKs through GitHub Actions and distribute direct APK artifacts/releases; do not require repository ZIP downloads for normal testing. | Mandatory |
| D-012 | The Android desktop shell is implemented as a native Kotlin + Jetpack Compose application. | Accepted |
| D-013 | Android app discovery uses launcher-intent package visibility rather than requesting unrestricted package visibility. | Accepted |
| D-014 | User-selected folder access is granted through Android's Storage Access Framework; a grant is not treated as a Linux mount. | Mandatory |

## Technical cautions

- PRoot is not a virtual machine and does not create a kernel-level security boundary.
- Android and Linux userspace processes ultimately rely on the Android kernel.
- The Android host sandbox, app-private storage, explicit document grants, verification, and resource controls are essential.
- Android multi-window behavior and Linux graphical acceleration vary by device and Android release.
- Any technology choice that depends on ptrace, graphics APIs, binary translation, or background execution must be tested on the actual device before it becomes a hard dependency.
- No blanket promise that every third-party app will run. Compatibility is explicit, per app, runtime version, and device/GPU profile; unsupported apps fail safely without taking down AURVYON.
- A user interface that describes a feature is not evidence that its runtime is implemented.

## Development signing

Development APKs use the Gradle debug signing identity. CI caches that development keystore to make sequential test APKs update-compatible in normal runs. This is not a production signing arrangement. Production signing credentials must remain outside the repository and be managed as protected CI secrets.
