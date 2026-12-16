# AURVYON Implementation Status

## Active desktop OS direction

The active product is an Arch Linux-based x86_64 desktop OS.

## Implemented in the repository

- Initial Archiso profile at `desktop/archiso/`.
- x86_64 package manifest with Linux Zen and Linux LTS, Niri, Wayland utilities, PipeWire, NetworkManager and BlueZ.
- Starter Niri configuration and temporary live-session account bootstrap.
- Local Archiso build script at `desktop/scripts/build-archiso.sh`.
- Backwards-compatible `build-iso.sh` entry point redirected to Archiso.
- GitHub Actions workflow that attempts an Archiso build and uploads the ISO artifact.
- Architecture, design-system, device-profile and roadmap documentation.

These are committed source files. They do not yet prove that an ISO builds or boots.

## Not yet implemented or validated

- Successful clean Archiso build and boot test.
- Confirmed UEFI and legacy BIOS boot behavior.
- Verified Niri configuration on real hardware and in virtual machines.
- AURVYON Shell, launcher, contextual sidebar and Golden Ratio motion system.
- AURVYON Performance Manager and laptop/desktop profile controller.
- AURVYON Store, guided installer, update service and recovery workflow.
- Btrfs/Snapper integration and tested rollback.
- Hardware compatibility matrix and idle-memory benchmarks.

## Live-image security boundary

The current profile is a disposable live test environment. It uses a temporary root autologin to create an unprivileged `aurvyon` session account with a known live-only password. This arrangement must not be copied into an installed system or release image. A production installer and installed OS require a user-selected account and password, no root autologin, and a reviewed privilege policy.

## Legacy Android application

The existing Android/Kotlin application and its PRoot-based Linux runtime remain in the repository as historical source. They are not the active desktop OS product and should not be modified as part of the Arch desktop implementation.

## Superseded Debian scaffold

The old Debian 13 live-build package lists and labwc/Waybar configuration are historical. The legacy ISO script now forwards to the Archiso build script.

## Validation status

No Arch ISO build has yet been verified. The GitHub Actions workflow has been committed but its result must be checked after a run. No installer, final desktop shell, profile controller, idle-memory target or hardware compatibility claim is validated.

A successful compile or CI workflow is not proof of hardware behavior. Each feature requires relevant automated tests, VM validation and, where hardware-specific, physical-device testing.
