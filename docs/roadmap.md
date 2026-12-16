# AURVYON Desktop OS Roadmap

The active product target is a standalone x86_64 desktop operating system. Android-hosted development is stopped; the legacy Android code is retained without further feature work.

## Stage 0 — Reproducible bootable foundation

Deliverables:
- Debian 13 Trixie AMD64 live-build configuration.
- Hybrid bootable ISO build script.
- AURVYON OS identity and initial Wayland desktop session.
- A documented virtual-machine test procedure.

Acceptance:
- A clean Debian 13 AMD64 build host produces an ISO.
- The ISO boots in UEFI and legacy BIOS virtual machines.
- The live system reaches a usable Wayland session.
- Network, storage, audio and graphics capabilities are reported honestly.
- No installer or disk-writing action runs without explicit user selection.

## Stage 1 — AURVYON session and shell

Deliverables:
- Rust-based session supervisor and system-information service.
- Original AURVYON desktop shell and launcher.
- Window, workspace, notification, tray and power-session integration.
- User preferences and accessible keyboard navigation.

Acceptance:
- Login starts the AURVYON session reliably.
- Shell components restart independently where safe.
- Session shutdown closes user processes cleanly.
- Keyboard-only navigation and common display sizes are tested.

## Stage 2 — AURVYON Wayland compositor

Deliverables:
- AURVYON-owned compositor core and protocol lifecycle.
- Output, surface, seat, pointer, keyboard and touch management.
- Renderer abstraction with a software fallback.
- Xwayland compatibility for legacy X11 applications.

Acceptance:
- Wayland test clients configure, render, receive input and exit cleanly.
- Multiple windows, focus, resize, decorations and workspaces work.
- Renderer failure falls back safely or reports a clear error.
- Protocol conformance and lifecycle tests pass.

## Stage 3 — System services and settings

Deliverables:
- Settings center for display, audio, network, Bluetooth, input and accessibility.
- Network and audio service integration.
- Power profiles, battery and thermal status where hardware exposes them.
- System monitor, logs, permissions and notification service.

Acceptance:
- Settings modify actual system state through narrow privileged interfaces.
- Privileged operations are authenticated and audited.
- Unsupported hardware controls are clearly disabled rather than simulated.

## Stage 4 — Applications, packages and updates

Deliverables:
- AURVYON application center and curated package metadata.
- Debian package integration and signed repository policy.
- Atomic or rollback-capable system update strategy.
- Backup, restore and recovery environment.

Acceptance:
- Package operations show provenance, version and dependency changes.
- Updates verify signatures and recover from interrupted transactions.
- Recovery can restore a bootable system after a failed update.

## Stage 5 — Installer and hardware qualification

Deliverables:
- Guided installer with explicit target-disk selection.
- Partition preview, confirmation, encryption option and bootloader setup.
- Hardware compatibility matrix for laptops and desktops.
- Release images for supported hardware classes.

Acceptance:
- Destructive disk actions require a clear final confirmation.
- Installation and recovery are tested in UEFI and legacy BIOS environments.
- Suspend/resume, Wi-Fi, Bluetooth, audio, GPU acceleration and external displays are tested on named hardware.
- Release notes distinguish tested devices from unverified hardware.

## Development rule

A milestone is complete only after its acceptance criteria pass in automated tests and on representative hardware. A configuration file, UI mockup or successful compilation alone is not evidence that a system feature works.
