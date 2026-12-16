# AURVYON Implementation Status

## Active desktop OS direction

The active product is an Arch Linux-based x86_64 desktop OS.

## Implemented in the repository

- Initial Archiso profile at desktop/archiso/.
- x86_64 package manifest with Linux Zen and Linux LTS, Niri, Wayland utilities, GTK 4, gtk4-layer-shell, PipeWire, NetworkManager and BlueZ.
- Starter Niri configuration and temporary live-session account bootstrap.
- Initial Rust/GTK4 AURVYON panel source with a local clock/date and Neo-Constructivist Pop theme tokens.
- A session wrapper that starts the AURVYON panel and falls back to Waybar if it exits.
- Local Archiso build script that compiles and stages the panel before building the image.
- GitHub Actions workflow that builds the shell and attempts an Archiso build.
- Architecture, shell, design-system, device-profile and roadmap documentation.

These are committed source files. The shell has not yet been confirmed to compile or run, and the ISO has not yet been confirmed to build or boot.

## Not yet implemented or validated

- Successful clean Rust shell build and successful clean Archiso build.
- UEFI virtual-machine boot and live-session validation.
- Verified Niri configuration on real hardware.
- Functional launcher, contextual sidebar, quick controls and workspace overview.
- Real notification integration and Golden Ratio motion system.
- AURVYON Performance Manager and laptop/desktop profile controller.
- AURVYON Store, guided installer, update service and recovery workflow.
- Btrfs/Snapper integration and tested rollback.
- Hardware compatibility matrix and idle-memory benchmarks.

## Live-image security boundary

The current profile is a disposable live test environment. It uses a temporary root autologin to create an unprivileged aurvyon session account with a known live-only password. This arrangement must not be copied into an installed system or release image. A production installer and installed OS require a user-selected account and password, no root autologin, and a reviewed privilege policy.

## Legacy Android application

The existing Android/Kotlin application and its PRoot-based Linux runtime remain in the repository as historical source. They are not the active desktop OS product and should not be modified as part of the Arch desktop implementation.

## Superseded Debian scaffold

The old Debian 13 live-build package lists and labwc/Waybar configuration are historical. The legacy ISO script now forwards to the Archiso build script.

## Validation status

No Arch ISO build or shell runtime has yet been verified. GitHub Actions must be checked after each relevant run. No installer, final desktop shell, profile controller, idle-memory target or hardware compatibility claim is validated.

A successful compile or CI workflow is not proof of hardware behavior. Each feature requires relevant automated tests, VM validation and, where hardware-specific, physical-device testing.
