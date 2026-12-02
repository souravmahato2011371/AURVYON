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

## Stage 3 — Windows Applications and Games

Deliverables:
- Windows runtime architecture and a device capability gate for the target Android tablet.
- Legally distributable Wine runtime and ARM64-to-x86/x86-64 translation components, with pinned versions and license notices.
- Isolated per-application Windows prefixes, profiles, environment variables, and install/uninstall/backup flows.
- Windows executable and installer import with format validation, safe extraction, and explicit user consent.
- Optional DXVK/VKD3D graphics translation only when the detected driver and required extensions pass capability checks.
- A separate game profile and input mapping; Proton is evaluated as an optional game-focused route, not assumed to be a drop-in Android runtime.
- Compatibility database recording app version, runtime version, device/GPU profile, settings, launch result, stability, and known limitations.
- Process supervision, bounded logs, timeouts, clean shutdown, and rollback after failed setup.
- Clear unsupported-app messages and a safe fallback to the desktop.

Acceptance:
- The Windows runtime installs and launches only on devices that pass its minimum capability checks.
- A known-good Windows test application installs, launches, renders, receives input, and exits cleanly on the target tablet.
- A known-good game is tested separately; no game compatibility is inferred from a successful desktop app.
- Each application is marked supported only after a repeatable test on the exact runtime and graphics profile.
- A failed Windows process cannot crash the AURVYON host or corrupt another app's prefix.
- Runtime downloads are checksum-verified, version-pinned, license-audited, and recoverable.
- Unsupported graphics paths are disabled rather than silently selected.

## Stage 4 — Cross-ecosystem stability and Floating Mode

Deliverables:
- Android/Linux/Windows app lifecycle supervision and crash isolation.
- Per-app resource limits, process termination, storage accounting, and diagnostics.
- Android multi-window integration where supported and an internal floating-window fallback.
- Desktop/Floating mode switch with explicit session continuity behavior.
- Automated regression, interruption, low-memory, rotation, screen-off, and recovery tests.

Acceptance:
- One app's crash does not terminate the desktop or unrelated apps.
- Mode switching does not unexpectedly terminate supported Linux or Windows sessions.
- Unsupported device behavior is clearly communicated.

## Deferred platforms

macOS and iOS/iPadOS are postponed. No navigation, runtime, or compatibility claims for those platforms are part of the current delivery scope.

## Development rule

A stage is complete only when its acceptance criteria pass on the target Android hardware and the test evidence is recorded. Do not mark a feature complete because its UI exists.
