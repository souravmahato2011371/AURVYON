# AURVYON OS Roadmap

## Stage 1 — Android Native Foundation

Build the native Android host and original desktop-first shell foundation.

Deliverables:
- Kotlin Android application skeleton.
- App lifecycle and diagnostics.
- Neo-Constructivist Pop design tokens and reusable UI components.
- Desktop Mode home/workspace shell.
- Android application discovery and native launching.
- Runtime/storage interfaces prepared for Linux integration.

Acceptance:
- App installs and launches on the target Android device.
- Desktop shell adapts to the target tablet dimensions and orientation.
- Android app entries launch through Android, not through Linux.
- No root permission or privileged system modification is requested.
- Lifecycle and error states are observable.

## Stage 2 — Debian and PRoot Runtime

Deliverables:
- Debian 13 ARM64 rootfs manifest and verified installer.
- Staged extraction and interrupted-install recovery.
- PRoot capability/performance test on target Android.
- Linux normal-user provisioning and home directory.
- Runtime start, stop, status, and diagnostics.
- Default interactive session verified as non-root.

Acceptance:
- Rootfs integrity verified before activation.
- A normal Linux user is created on first initialization.
- Interactive shell and processes run as that user by default.
- Runtime starts and stops without Android root.
- Installation can recover from interruption.
- Offline startup works after installation.
- PRoot limitations and resource costs are measured and documented.

## Stage 3 — Two App Ecosystems in One Desktop

Deliverables:
- Unified launcher with Android and Linux app categories.
- Android package discovery and launching.
- Linux application metadata and launch routing.
- Linux graphical display bridge selected and tested on target device.
- Terminal with optional automatic Fastfetch startup.
- Clear errors for unsupported architectures, missing libraries, and display failures.

Acceptance:
- A native Android app and a Linux ARM64 app can both be launched from AURVYON's desktop.
- Each app runs in its correct environment.
- Linux GUI rendering, input, and process shutdown are verified.
- Fastfetch is optional and runs only in interactive terminal sessions.

## Stage 4 — Floating Mode

Deliverables:
- Android multi-window integration where supported.
- Internal floating-window fallback where appropriate.
- Desktop/Floating mode switch.
- Session and process continuity across mode changes.

Acceptance:
- Mode switching does not unintentionally terminate Linux processes.
- Unsupported device behavior is clearly communicated.

## Stage 5 — Windows Applications and Games Research

Investigate Wine, ARM translation, graphics translation, input, and per-application compatibility. Publish a tested compatibility matrix before making support claims.

## Stage 6 — macOS Application Support

Deliverables:
- Dedicated Mac Apps workspace with explicit compatibility status.
- macOS application package metadata inspection for supported file types, without pretending that an imported package is executable.
- Remote Mac workspace architecture for a user-owned Mac host, including authenticated pairing, encrypted transport, display/input streaming, session lifecycle, and clear host ownership.
- Local compatibility feasibility research covering Mach-O formats, Apple Silicon ARM64, required macOS frameworks/services, signing, licensing, and runtime constraints.
- Per-application compatibility records and a deny-by-default launch policy.

Acceptance:
- AURVYON never labels a Mac app locally launchable without a working local runtime and a recorded device test.
- Remote execution is clearly labeled as remote and requires explicit pairing with a user-controlled Mac.
- No macOS system files, frameworks, or proprietary components are redistributed without authorization.
- Compatibility claims are limited to individually tested applications.

## Stage 7 — iOS/iPadOS Application Research

Investigate technical, signing, runtime, hardware, and licensing restrictions. Do not imply that iOS applications can generally run on Android.

## Development rule

A stage is complete only when its acceptance criteria pass on the target Android hardware and the test evidence is recorded. Do not mark a feature complete because its UI exists.
