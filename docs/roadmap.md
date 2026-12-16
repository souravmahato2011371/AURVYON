# AURVYON OS Roadmap

The only product target is a standalone Arch Linux distribution for x86_64 desktop PCs and laptops.

## Stage 0 — Bootable development image

- [x] Create an initial Archiso profile and x86_64 package manifest.
- [x] Include Linux Zen/LTS, Niri, Wayland utilities and essential system services.
- [x] Add a starter Niri session configuration.
- [x] Add a local build script and automated image-build workflow.
- [ ] Confirm a clean Archiso build.
- [ ] Boot in UEFI virtual machines and validate both kernels.
- [ ] Verify display, input, networking, audio and Bluetooth.
- [ ] Remove development-only credentials and harden the live session.

**Acceptance:** a reproducible live ISO boots to a usable session in supported virtual machines and has no automatic disk-install behavior.

## Stage 1 — Reliable base desktop

- Establish login, logout, suspend and shutdown behavior.
- Integrate graphics, audio, networking, Bluetooth and removable storage.
- Validate keyboard, pointer, touchpad, display scaling and multi-monitor behavior.
- Establish a minimal default application set.

**Acceptance:** repeated boot and session cycles work reliably, with documented results across virtual machines and representative hardware.

## Stage 2 — AURVYON shell and visual identity

- Complete the Neo-Constructivist Pop design system.
- Build the launcher, contextual sidebar, quick controls and notifications.
- Integrate spatial workspaces and window management.
- Add Golden Ratio motion, adaptive visual quality and reduced-motion accessibility.

**Acceptance:** the shell is usable with keyboard and pointer, adapts to different displays and remains responsive under load.

## Stage 3 — Installer and device profiles

- Detect desktop/laptop hardware and let users confirm the device type.
- Implement laptop profiles: Eco-friendly, Balanced and Performance.
- Implement desktop profiles: Minimal and Performance.
- Keep Golden Ratio as an independent visual profile.
- Add guided disk selection, partitioning, optional encryption, user creation and bootloader setup.

**Acceptance:** installation is safe, recoverable and tested in virtual machines before physical-hardware release.

## Stage 4 — Performance, updates and recovery

- Measure idle memory, boot time, power use and app launch behavior.
- Implement resource policies using supported kernel and hardware interfaces.
- Integrate Btrfs snapshots and tested rollback.
- Add signed update workflow, recovery tools and diagnostics.

**Acceptance:** benchmarks are reproducible, updates are recoverable and unsupported hardware controls are never presented as working.

## Stage 5 — Applications and release

- Build AURVYON Store around pacman and Flatpak.
- Review application permissions, provenance and update status.
- Establish release signing, package validation, security response and hardware qualification.
- Publish installation media only after installer, update and recovery testing.
