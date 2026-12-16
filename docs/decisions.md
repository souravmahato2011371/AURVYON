# AURVYON OS — Architecture Decisions

This file records the active direction for the standalone desktop operating system. Earlier Android and Debian decisions remain in Git history but are superseded where noted.

| ID | Decision | Status |
|---|---|---|
| D-001 | AURVYON is a standalone desktop OS for PCs and laptops. | Accepted |
| D-002 | x86_64 is the first supported architecture; ARM64 is future work. | Accepted |
| D-003 | Arch Linux is the distribution base. | Accepted |
| D-004 | Linux is the kernel foundation; AURVYON owns the desktop experience and system integration. | Accepted |
| D-005 | Linux Zen is the planned default kernel; Linux LTS is the fallback/recovery option. | Accepted; validate on hardware |
| D-006 | systemd is the service manager. | Accepted |
| D-007 | Wayland is the native display protocol; XWayland supports legacy X11 applications. | Accepted |
| D-008 | Niri is the initial compositor/window manager. | Accepted |
| D-009 | A Rust + Smithay compositor is a future option, not an MVP dependency. | Accepted |
| D-010 | PipeWire provides audio; NetworkManager provides network management; BlueZ provides Bluetooth. | Accepted |
| D-011 | Flatpak/Flathub is the primary graphical application channel; pacman manages core/system packages. | Accepted |
| D-012 | One AURVYON Store should present package sources and permissions clearly. | Planned |
| D-013 | Btrfs with compression and Snapper snapshots/rollback is the planned filesystem/recovery foundation. | Planned; installer design required |
| D-014 | Privacy-respecting defaults: no telemetry by default, opt-in diagnostics and least privilege. | Accepted |
| D-015 | The first release target is a reproducible Archiso live image. | Accepted |
| D-016 | Destructive installation and partition operations require explicit informed confirmation. | Mandatory |
| D-017 | Hardware and application compatibility claims require repeatable tests. | Mandatory |
| D-018 | The legacy Android application remains in the repository but is not the active product. | Accepted |
| D-019 | The visual identity is Neo-Constructivist Pop; do not copy Pond/Cutefish assets or branding. | Accepted |
| D-020 | Golden Ratio is a visual/animation profile, independent from resource and power policy. | Accepted |

## Device and experience profiles

- Laptop profiles: Eco-friendly, Balanced, Performance, Golden Ratio.
- Desktop profiles: Minimal, Performance, Golden Ratio.
- There is no Normal profile.
- Golden Ratio selects the signature visual experience. It must not silently force maximum CPU usage or override a user's battery policy.
- Resource policy and visual quality are separate controls internally; visual effects adapt to load and respect reduced-motion accessibility.

## Superseded direction

The previous Debian 13 Trixie base, Debian live-build workflow, labwc-first desktop, Android-hosted PRoot architecture and Android-first product scope are not the active direction. Existing source files are retained until the Archiso migration is implemented and reviewed. Do not describe the old Debian build script as the current AURVYON build.

## Technical principles

- Prefer upstream Linux drivers and interfaces over maintaining hardware drivers ourselves.
- Keep the system bootable and useful at every milestone.
- Separate the compositor, shell, session supervisor and privileged system services.
- Keep privileged interfaces narrow, authenticated and auditable.
- Build reproducibly and pin release inputs where possible.
- Benchmark real hardware; do not assume a kernel, scheduler, compiler or animation setting is universally faster.
- Treat snapshots as rollback aids, not backups.
- Never claim a feature works solely because its configuration file exists or its code compiles.
