# AURVYON OS Roadmap

The active target is a standalone Arch-based desktop OS for x86_64 laptops and desktops. The Android application is legacy source and is not part of the active product.

## Stage 0 — Archiso live-image foundation (in progress)

- [x] Add initial Archiso profile and x86_64 package manifest.
- [x] Include Niri, Linux Zen/LTS and essential desktop services.
- [x] Add a starter Niri configuration and disposable live-session account flow.
- [x] Add local build script and GitHub Actions image-build workflow.
- [ ] Confirm clean Archiso build succeeds.
- [ ] Boot and validate the image in UEFI virtual machines.
- [ ] Verify session, networking, audio, graphics and both kernels.
- [ ] Review package provenance, image size and build reproducibility.

**Acceptance:** a clean supported build environment produces an Arch-based live ISO; the ISO boots in UEFI virtual machines; the image reaches a documented usable session; no disk installation runs automatically.

## Stage 1 — First usable desktop

- Boot Arch Linux with systemd, Wayland and Niri.
- Establish a reliable login/session lifecycle.
- Integrate PipeWire, NetworkManager and BlueZ.
- Provide a minimal initial application set and basic settings.
- Test keyboard, pointer, touchpad, display scaling and multi-monitor behavior.

**Acceptance:** repeated login/logout and reboot cycles succeed in a VM; basic network, audio and display behavior is documented; missing hardware support is reported honestly.

## Stage 2 — AURVYON visual system and shell

- Define the Neo-Constructivist Pop design tokens, typography, iconography and component states.
- Build the AURVYON launcher and contextual sidebar.
- Implement notifications, quick controls, workspace overview and settings entry points.
- Establish accessibility, keyboard navigation and reduced-motion behavior.
- Add Golden Ratio motion and visual-quality adaptation.

**Acceptance:** the shell is coherent across supported display sizes; animations communicate state and remain responsive; reduced motion works; inactive widgets do not continuously consume avoidable resources.

## Stage 3 — Performance Manager

- Detect CPU, GPU, RAM, battery/AC state and thermal capabilities.
- Implement device-aware resource policies with one authoritative controller.
- Support laptop presets: Eco-friendly, Balanced and Performance.
- Support desktop presets: Minimal and Performance.
- Keep Golden Ratio as an independent visual profile.
- Evaluate ZRAM and memory-pressure-aware background scheduling.

**Acceptance:** every exposed setting maps to a documented real control; thermal protections remain intact; unsupported controls are not simulated; benchmarks compare the same hardware and workloads.

## Stage 4 — Applications and system integration

- Build AURVYON Store as one clear interface for Flatpak and pacman-managed software.
- Display package source, permissions, version and update status.
- Integrate file management, search, clipboard, media and system monitoring.
- Investigate optional Wine/Proton and Waydroid compatibility as separate, clearly labelled capabilities.

**Acceptance:** install/update/remove flows are tested; permission and source information is visible; unsupported application types are not advertised as working.

## Stage 5 — Installer, filesystem and recovery

- Build a guided installer with laptop/desktop choice and hardware-informed recommendations.
- Offer the correct device profiles: laptop (Eco-friendly, Balanced, Performance, Golden Ratio); desktop (Minimal, Performance, Golden Ratio).
- Implement explicit disk selection, partition preview, optional encryption and bootloader setup.
- Integrate Btrfs compression and Snapper rollback after validating a safe subvolume layout.
- Keep user data protected from routine system rollback by default.

**Acceptance:** destructive actions require a final explicit confirmation; installation, rollback and recovery are tested in UEFI VMs; documentation distinguishes snapshots from backups.

## Stage 6 — Hardware qualification and release engineering

- Test representative Intel/AMD CPUs and integrated/discrete GPUs.
- Test Wi-Fi, Bluetooth, audio, suspend/resume, external displays and input devices.
- Publish memory, boot, app-launch, power and stability benchmarks with methodology.
- Establish signed update channels, rollback procedures and release notes.

**Acceptance:** each supported device has a reproducible test record; failures and limitations are published; no compatibility claim exceeds the evidence.

## Engineering rule

A milestone is complete only when its acceptance criteria pass. A design, generated configuration, successful compilation or AI-generated code is not proof that a system feature works. Review, test, measure and document every meaningful change.
