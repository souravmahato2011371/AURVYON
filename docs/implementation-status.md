# AURVYON Implementation Status

## Product scope

AURVYON is a standalone Arch Linux-based distribution for x86_64 desktop PCs and laptops. Browser simulations, Android applications and mobile Linux guests are not part of this project.

## Present in the repository

- Initial Archiso profile and x86_64 package manifest.
- Linux Zen and Linux LTS kernel entries.
- Niri/Wayland starter configuration.
- PipeWire, NetworkManager and BlueZ package foundation.
- Rust/GTK4 AURVYON panel prototype.
- Local Archiso build script.
- GitHub Actions workflow for building and uploading a development ISO.
- Architecture, design-system, device-profile and roadmap documentation.

These are source-level milestones, not proof of a successful ISO build or working hardware support.

## Not yet implemented or validated

- Successful clean shell and Archiso builds.
- UEFI virtual-machine boot tests.
- Real desktop and laptop hardware testing.
- Complete AURVYON shell: launcher, contextual sidebar, quick controls, notifications and workspace overview.
- Golden Ratio motion system and reduced-motion behavior.
- Laptop and desktop profile controller.
- Guided installer with safe partitioning and optional full-disk encryption.
- AURVYON Store and application update experience.
- Btrfs/Snapper recovery integration.
- Secure system update and rollback workflow.
- Idle-memory, startup, power and application-launch benchmarks.
- Hardware compatibility matrix and release process.

## Live-image security boundary

The current image is a disposable development environment. Its temporary live-session account and permissions are not suitable for an installed operating system or public release. A production system must create a user-selected account, avoid root autologin, apply least privilege and remove all development credentials.

## Validation status

No ISO build, boot, installer or hardware compatibility claim is validated until a successful build and repeatable tests have been recorded.
