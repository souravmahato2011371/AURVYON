# AURVYON Implementation Status

## Active desktop OS direction

The active product is an Arch Linux-based x86_64 desktop OS. The repository documentation now records the current platform, architecture, design direction, device profiles and delivery roadmap.

### Planned, not yet implemented or validated
- Archiso profile and reproducible Arch-based ISO build.
- Linux Zen default and Linux LTS recovery boot path.
- Niri-based Wayland desktop session.
- AURVYON Shell, launcher, contextual sidebar and Golden Ratio motion system.
- AURVYON Performance Manager and device profile controller.
- AURVYON Store, installer, update and recovery workflows.
- Btrfs/Snapper integration and hardware qualification.

## Legacy Android application

The existing Android/Kotlin application and its PRoot-based Linux runtime remain in the repository as historical source. They are not the active desktop OS product and should not be extended as part of the current AURVYON OS roadmap.

The Android application source is retained; desktop OS work must not delete or rewrite it as part of the Arch migration.

## Superseded Debian desktop scaffold

The existing Debian 13 live-build scripts, package lists and labwc/Waybar configuration are historical scaffolding. They are not the active build system. The Archiso profile must replace them only after its package choices, boot flow and build process have been reviewed.

## Validation status

No Arch ISO has yet been established as a reproducible build. No installer, graphical session, profile controller, idle-memory target or hardware compatibility claim is validated.

A successful compile or CI workflow is not proof of working hardware behavior. Each feature requires the relevant automated tests, VM validation and, where hardware-specific, physical-device testing.
