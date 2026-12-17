# AURVYON OS Roadmap

The only product target is a standalone Arch Linux distribution for x86_64 UEFI desktop PCs and laptops.

## Stage 0 — Bootable development image

- [x] Add initial Archiso profile and x86_64 package manifest.
- [x] Include Linux Zen/LTS, Niri, Wayland utilities and essential services.
- [x] Add starter Niri session and disposable live account flow.
- [x] Add Rust/GTK panel prototype and build workflow.
- [x] Add Archinstall-based guided installation entry point and AURVYON defaults.
- [ ] Confirm clean Archiso build with the installer additions.
- [ ] Boot in UEFI virtual machines and validate both kernels.
- [ ] Complete a test installation to a disposable VM disk.
- [ ] Verify installed login, Niri session, networking and audio.
- [ ] Harden live-session security and remove development credentials before public release.

**Acceptance:** a reproducible live ISO boots to a usable session; guided installation completes safely in a disposable VM; the installed system starts a usable desktop.

## Stage 1 — Reliable base desktop

- Integrate graphics, audio, networking, Bluetooth and removable storage.
- Validate keyboard, pointer, touchpad, display scaling and multiple monitors.
- Establish reliable login, logout, suspend and shutdown.
- Establish a minimal default application set.

## Stage 2 — AURVYON shell and visual identity

- Complete the Neo-Constructivist Pop design system.
- Build the launcher, contextual sidebar, quick controls and notifications.
- Integrate spatial workspaces and window management.
- Add Golden Ratio motion, adaptive visual quality and reduced-motion accessibility.

## Stage 3 — Installer and device profiles

- Detect desktop/laptop hardware and let users confirm the device type.
- Implement laptop profiles: Eco-friendly, Balanced and Performance.
- Implement desktop profiles: Minimal and Performance.
- Keep Golden Ratio as an independent visual profile.
- Develop an original guided installer with safe partition preview, optional encryption, user creation and bootloader setup.

## Stage 4 — Performance, updates and recovery

- Measure idle memory, boot time, power use and app launch behavior.
- Implement resource policies using supported kernel and hardware interfaces.
- Integrate Btrfs snapshots and tested rollback.
- Add signed update workflow, recovery tools and diagnostics.

## Stage 5 — Applications and release

- Build AURVYON Store around pacman and Flatpak.
- Review application permissions, provenance and update status.
- Establish release signing, package validation, security response and hardware qualification.
- Publish installation media only after installer, update and recovery testing.

## Stage 6 — Optional Android application layer

- [x] Select Waydroid as the integration foundation and document its constraints.
- [ ] Add an optional Waydroid package/install action to AURVYON Store.
- [ ] Implement Binder, Wayland, GPU and storage prerequisite checks.
- [ ] Add user-controlled Android initialization and image selection.
- [ ] Add start, stop, status, update, reset and uninstall controls.
- [ ] Integrate Android app entries and multi-window mode with the AURVYON launcher and Niri.
- [ ] Add opt-in notification, clipboard and file-sharing bridges.
- [ ] Test Android lifecycle, networking, suspend/resume and resource use on Zen and LTS kernels.

**Acceptance:** Android is opt-in, does not affect idle use when disabled, respects host sharing/firewall policy and has a documented hardware compatibility matrix.
