# AURVYON OS

**A new dimension of computing.**

AURVYON is an Android-first computing environment that brings Android applications and a Debian ARM64 Linux userspace together in one original desktop experience.

The first implementation is a native Android application. Android remains the host operating system; AURVYON does not replace Android, install a new kernel, or require device root.

## Current implementation

The repository now contains the first native application code drop:

- Original Neo-Constructivist Pop desktop shell.
- Responsive desktop sidebar and compact navigation.
- Workspace, Android Applications, Linux System, Files, and Control surfaces.
- Android launcher-visible app discovery and native app launching.
- Device diagnostics for Android/API, ABI, memory, and app-volume storage.
- Explicit user-selected folder permission flow.
- Linux runtime status boundary and username validation tests.
- GitHub Actions test/build workflow with direct APK release assets.

See the implementation status document for the precise boundary between implemented source and planned runtime features.

## Product principles

- **Two app ecosystems:** Android-native and Linux ARM64 applications are first-class launcher entries, each running in its correct environment.
- **Linux starts as a normal user:** first-run setup must create a named, unprivileged Linux account. The default interactive session must never be root.
- **Desktop-first:** the first interface is AURVYON's original desktop mode. Floating mode follows later.
- **Original visual language:** Neo-Constructivist Pop, designed specifically for AURVYON.
- **Rootless by design:** no bootloader changes, custom kernel, system partition modifications, or Android root requirement.
- **Honest compatibility:** Windows, macOS, and Apple application compatibility are later engineering stages, never assumed.

## Initial platform

| Layer | Initial target |
|---|---|
| Host | Native Android application (Kotlin) |
| Device | Android 16 ARM64 tablet/phone |
| Linux userspace | Debian 13 ARM64 |
| Linux execution | PRoot, subject to device capability tests |
| Default Linux identity | Dedicated unprivileged user |
| Initial interface | Original AURVYON Desktop Mode |
| Android applications | Launched through Android |
| Linux applications | Launched inside Debian |
| Visual direction | Neo-Constructivist Pop |

## Build and test

Pushes to main trigger the Android APK workflow. The workflow runs unit tests, assembles a debug APK, and publishes a prerelease containing a directly downloadable .apk asset.

Open the GitHub Releases page and choose the newest development build. Download the .apk asset itself, not the source-code archive. Early builds use the development debug signing identity; production signing must be managed separately and must never be committed to this repository.

## Architecture and safety

- Debian rootfs data belongs in AURVYON's app-private storage.
- Shared documents require explicit Android Storage Access Framework grants.
- Android private application data must not be exposed to Linux.
- PRoot is a userspace compatibility mechanism, not a security boundary equivalent to a virtual machine or kernel container.
- Android and Linux userspace processes ultimately rely on the Android kernel.
- Rootfs manifests, signatures/hashes, extraction paths, process limits, and interruption recovery must be implemented before runtime installation is enabled.

## Development stages

1. Android native host and desktop-first shell foundation.
2. Debian ARM64 installation, normal-user provisioning, and PRoot runtime.
3. Unified launcher and Linux graphical application integration alongside Android apps.
4. Floating mode with session continuity.
5. Windows applications and games compatibility research.
6. macOS application compatibility research.
7. iOS/iPadOS application compatibility research, subject to platform and licensing restrictions.
