# AURVYON Implementation Status

## Android host foundation — first code drop

Implemented in source:
- Native Kotlin Android application using Jetpack Compose.
- Original Neo-Constructivist Pop palette, geometric brand mark, desktop sidebar, compact navigation, and responsive workspace.
- Workspace, Applications, Linux System, Files, and Control surfaces.
- Android launcher-visible package discovery through an explicit launcher-intent query.
- Native Android application launch routing through PackageManager.
- Device diagnostics for Android release/API, primary ABI, physical memory, and app-volume free space.
- User-selected folder permission through Android's Storage Access Framework; the current build records the grant but does not mount it into Linux.
- Linux runtime status boundary and Linux username format validation.
- Unit tests for username validation.
- GitHub Actions workflow intended to run unit tests, build a debug APK, and attach a direct .apk asset to a prerelease.

## Not implemented yet

- Debian 13 ARM64 root filesystem acquisition, signature/hash manifest, safe extraction, staging, recovery, and rollback.
- PRoot binary and runtime execution.
- Real Linux user creation, password handling, identity verification, and non-root session enforcement.
- Linux terminal, package manager integration, Linux desktop entries, and Linux GUI rendering.
- Unified Android/Linux app execution in a real display bridge.
- Floating Mode and process continuity.
- Windows, macOS, and iOS/iPadOS application compatibility layers.

## Validation status

A source commit is not a build result. The GitHub Actions workflow must complete successfully before this code drop is called build-verified. Installation, responsiveness, app discovery, and app launching still require a real-device test on the target tablet.
