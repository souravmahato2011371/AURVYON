# AURVYON Desktop OS

**Status: architecture and developer foundation. Not yet a bootable operating-system image.**

AURVYON Desktop OS is the native PC operating-system track of the AURVYON project. It is separate from the existing Android application and its PRoot-based Debian guest.

## Product boundary

- Target: native desktop computers.
- First architecture: x86_64; aarch64 is a planned secondary target.
- Kernel: upstream Linux, initially using a supported distribution kernel.
- Architecture: hybrid — Linux provides hardware, scheduling, memory management and established kernel interfaces; AURVYON owns the user-space experience, service contracts, shell, applications and system integration.
- Core implementation language: Rust.
- Display protocol: Wayland.
- Compositor: a dedicated AURVYON compositor built on Smithay, subject to a backend and hardware feasibility spike.
- Initial service manager: retain the base distribution's supported init/service manager. Do not replace init until there is a concrete reliability and compatibility case.
- Initial packaging: build reproducibly on top of a well-supported Linux distribution. Select the image/build system after the first hardware and boot validation spike.

## Layer model

1. **Hardware and Linux kernel** — boot, CPU, memory, device drivers, DRM/KMS, input, networking and filesystems.
2. **Base operating-system userspace** — init, udev/device management, PAM/logind or equivalent session integration, system libraries and package tooling supplied by the selected base.
3. **AURVYON core** — Rust libraries and narrowly scoped system services with explicit D-Bus or Wayland-facing contracts where appropriate.
4. **AURVYON graphical platform** — Wayland compositor, shell, session manager, notifications, settings and portal integrations.
5. **Applications and developer platform** — native Linux apps first; documented AURVYON APIs only where they provide real value.

## Repository layout

- `desktop/`: native desktop OS workspace.
- `desktop/crates/aurvyon-core/`: shared, platform-neutral core types and identity.
- `desktop/crates/aurvyonctl/`: developer and system inspection CLI.
- `docs/desktop-os/`: architecture, decisions and implementation roadmap.

The Android application remains under `app/`. The two tracks may share product identity and selected portable libraries, but they must not be coupled at build time.

## Engineering rules

- Never claim a feature works until it has an executable test or a documented manual validation.
- Do not run the desktop installer or privileged system changes from the developer CLI.
- Keep system services least-privileged; isolate privileged operations behind small, audited interfaces.
- Prefer established Linux interfaces over inventing replacements.
- Keep the first boot target disposable and test in a VM before real hardware.
- Preserve upstream kernel updates and security fixes.
- Do not ship proprietary firmware or redistributable assets without verifying their licenses.

## Current implementation

The first commit creates a Rust workspace with a small core library and a read-only developer CLI. It is a foundation for subsequent service and compositor work, not a kernel, installer, desktop shell or bootable image.

## Next milestones

1. **M0 — Foundation:** workspace, formatting, linting, tests and architecture decisions.
2. **M1 — Bootable development image:** select a base distribution and reproducible image builder; boot in QEMU/VirtualBox.
3. **M2 — Session foundation:** graphical login/session integration and a minimal Wayland compositor prototype.
4. **M3 — AURVYON Shell:** panel, launcher, window controls, notifications and settings.
5. **M4 — Core services:** settings, updates, package integration, device state and diagnostics.
6. **M5 — Hardware validation:** graphics, audio, input, suspend/resume, networking and installer recovery.
7. **M6 — Release engineering:** signed images, update channels, recovery media and security response process.
