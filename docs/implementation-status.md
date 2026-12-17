# AURVYON Implementation Status

## Product scope

AURVYON is a standalone Arch Linux-based distribution for x86_64 UEFI desktop PCs and laptops. Optional Android application support is planned through Waydroid.

## Present in the repository

- Initial Archiso profile and x86_64 package manifest.
- Linux Zen and Linux LTS kernel entries.
- Niri/Wayland starter configuration.
- PipeWire, NetworkManager and BlueZ package foundation.
- Rust/GTK4 AURVYON panel prototype with a live-image installer action.
- Archinstall guided installer entry point with AURVYON defaults.
- Post-install setup for greetd/tuigreet, Niri and Waybar.
- Local Archiso build script and automated image-build workflow.
- Architecture, design-system, device-profile and roadmap documentation.
- Android-layer architecture decision and compatibility requirements documented in `docs/android-layer.md`.

These are source milestones, not proof of a successful ISO build or working hardware support.

## Not yet implemented or validated

- Successful clean shell and Archiso builds for the installer-enabled revision.
- UEFI virtual-machine boot and full install tests.
- Installed login/session and first-boot validation.
- Real desktop and laptop hardware testing.
- Complete AURVYON shell: launcher, contextual sidebar, quick controls, notifications and workspace overview.
- Golden Ratio motion system and reduced-motion behavior.
- Laptop and desktop profile controller.
- Finished graphical installer and safe dual-boot UX.
- AURVYON Store and application update experience.
- Btrfs/Snapper recovery integration.
- Secure system update and rollback workflow.
- Idle-memory, startup, power and application-launch benchmarks.
- Waydroid package integration, Binder prerequisite detection and Android lifecycle controls.
- Android desktop launcher discovery, multi-window, notification, clipboard and file-sharing integration.
- Android compatibility testing on supported GPUs and both kernel choices.
- Hardware compatibility matrix and release process.

## Live-image security boundary

The current image is a disposable development environment. Its temporary live-session account and permissions are not suitable for installed systems or public releases. Production installation must use a user-selected account, no root autologin, least privilege and no development credentials.

## Validation status

The previous cleaned-up base image built successfully in GitHub Actions. The installer-enabled revision is under validation. No installation, boot, installer safety, hardware compatibility, Android compatibility or performance claim is validated until repeatable tests have been recorded.
